package pt.guimagua.interna.domain.diagnosis

import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.intervention.TicketStatus
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.Service
import kotlin.math.roundToLong

/**
 * Diagnóstico e orçamento técnico na visita (D-20, passos 3a–3c). Todos os valores são com IVA incluído.
 * - Avaria não confirmada → `not_confirmed` (o ticket fecha logo).
 * - Confirmada e tudo com preço → `ready`.
 * - Confirmada com algum artigo sem preço → `awaiting_supplier_prices` (segue para o backoffice).
 */
object DiagnosisRules {
    const val NOTES_MIN_LENGTH = 10
    const val NOTES_MAX_LENGTH = 1000
    const val LINE_DESCRIPTION_MIN_LENGTH = 5
    const val LINE_DESCRIPTION_MAX_LENGTH = 500
    const val MAX_ITEMS = 30
    const val MAX_QUANTITY = 999

    /** Teto de segurança para um valor escrito à mão (evita zeros a mais por engano). */
    const val MAX_MANUAL_PRICE = 100_000.0

    private const val MAX_PRICE_INPUT = 9

    /** Ticket de avaria ainda por diagnosticar (os tickets antigos sem `quote_status` contam como tal). */
    fun isAwaitingDiagnosis(ticket: AnomalyTicket?): Boolean {
        if (ticket == null || ticket.category != BREAKDOWN) return false
        if (ticket.status == TicketStatus.RESPONDED || ticket.diagnosis != null) return false
        return ticket.quoteStatus == QuoteStatus.AWAITING_DIAGNOSIS || ticket.rawQuoteStatus == null
    }

    /** Peça do inventário: com preço tabelado é `part`; sem preço segue como `unpriced` (D-20, 3c). */
    fun partItem(consumable: Consumable, quantity: Int = 1): QuoteItem = QuoteItem(
        kind = if (consumable.unitPrice != null) QuoteItemKind.PART else QuoteItemKind.UNPRICED,
        description = consumable.name,
        quantity = quantity.toDouble(),
        unitPrice = consumable.unitPrice,
        consumableId = consumable.id,
    )

    /** Serviço do catálogo: com preço tabelado é `service`; sem preço segue como `unpriced`. */
    fun serviceItem(service: Service): QuoteItem = QuoteItem(
        kind = if (service.basePrice != null) QuoteItemKind.SERVICE else QuoteItemKind.UNPRICED,
        description = service.name,
        quantity = 1.0,
        unitPrice = service.basePrice,
        serviceId = service.id,
    )

    /** Serviços que fazem sentido num orçamento: ativos e com nome. */
    fun quotableServices(services: List<Service>): List<Service> =
        services.filter { it.isActive && it.name.isNotBlank() }.sortedBy { it.name.lowercase() }

    /** Mão de obra escrita pelo técnico: descrição do trabalho e o valor total (quantidade 1). */
    fun labourItem(description: String, priceInput: String): Result<QuoteItem> {
        val errors = buildList {
            descriptionError(description)?.let(::add)
            val price = parsePrice(priceInput)
            if (price == null || price <= 0 || price > MAX_MANUAL_PRICE) add(QuoteLineError.PRICE_INVALID)
        }
        if (errors.isNotEmpty()) return Result.failure(QuoteLineException(errors))
        return Result.success(
            QuoteItem(QuoteItemKind.LABOUR, description.trim(), 1.0, parsePrice(priceInput)),
        )
    }

    /** Artigo sem preço, fora do inventário (o backoffice pede o valor ao fornecedor). */
    fun unpricedItem(description: String, quantity: Int): Result<QuoteItem> {
        val errors = buildList {
            descriptionError(description)?.let(::add)
            if (quantity !in 1..MAX_QUANTITY) add(QuoteLineError.QUANTITY_INVALID)
        }
        if (errors.isNotEmpty()) return Result.failure(QuoteLineException(errors))
        return Result.success(QuoteItem(QuoteItemKind.UNPRICED, description.trim(), quantity.toDouble(), null))
    }

    fun descriptionError(description: String): QuoteLineError? {
        val length = description.trim().length
        return when {
            length < LINE_DESCRIPTION_MIN_LENGTH -> QuoteLineError.DESCRIPTION_TOO_SHORT
            length > LINE_DESCRIPTION_MAX_LENGTH -> QuoteLineError.DESCRIPTION_TOO_LONG
            else -> null
        }
    }

    /** Acrescenta a linha; a mesma peça ou o mesmo serviço soma à linha que já existe. */
    fun add(items: List<QuoteItem>, item: QuoteItem): List<QuoteItem> {
        val index = items.indexOfFirst { existing ->
            existing.kind == item.kind &&
                (item.consumableId != null && existing.consumableId == item.consumableId ||
                    item.serviceId != null && existing.serviceId == item.serviceId)
        }
        if (index < 0) return if (items.size >= MAX_ITEMS) items else items + item
        val existing = items[index]
        val quantity = (existing.quantity + item.quantity).coerceAtMost(MAX_QUANTITY.toDouble())
        return items.toMutableList().also { it[index] = existing.copy(quantity = quantity) }.toList()
    }

    /** Muda a quantidade (1 a 999). A mão de obra tem sempre quantidade 1: o valor já é o total. */
    fun changeQuantity(items: List<QuoteItem>, index: Int, delta: Int): List<QuoteItem> {
        val item = items.getOrNull(index) ?: return items
        if (item.kind == QuoteItemKind.LABOUR) return items
        val quantity = (item.quantity + delta).coerceIn(1.0, MAX_QUANTITY.toDouble())
        return items.toMutableList().also { it[index] = item.copy(quantity = quantity) }.toList()
    }

    fun remove(items: List<QuoteItem>, index: Int): List<QuoteItem> =
        if (index in items.indices) items.filterIndexed { i, _ -> i != index } else items

    /** Total das linhas com preço, arredondado ao cêntimo. */
    fun total(items: List<QuoteItem>): Double {
        val cents = items.sumOf { item -> item.unitPrice?.let { (it * item.quantity * 100).roundToLong() } ?: 0L }
        return cents / 100.0
    }

    fun lineTotal(item: QuoteItem): Double? = item.unitPrice?.let { (it * item.quantity * 100).roundToLong() / 100.0 }

    fun unpricedCount(items: List<QuoteItem>): Int = items.count { it.unitPrice == null }

    /** Estado do orçamento que resulta do diagnóstico, ou `null` se ainda não foi escolhido. */
    fun outcome(draft: DiagnosisDraft): QuoteStatus? = when (draft.confirmed) {
        null -> null
        false -> QuoteStatus.NOT_CONFIRMED
        true -> if (unpricedCount(draft.items) > 0) QuoteStatus.AWAITING_SUPPLIER_PRICES else QuoteStatus.READY
    }

    /** Tudo o que impede registar, pela ordem do ecrã. */
    fun validate(status: AppointmentStatus?, ticket: AnomalyTicket?, draft: DiagnosisDraft): List<DiagnosisError> = buildList {
        if (status != AppointmentStatus.IN_PROGRESS) add(DiagnosisError.NOT_IN_PROGRESS)
        if (!isAwaitingDiagnosis(ticket)) add(DiagnosisError.NOT_AWAITING)
        if (draft.confirmed == null) add(DiagnosisError.CONFIRMATION_MISSING)
        val notes = draft.notes.trim().length
        if (notes < NOTES_MIN_LENGTH) add(DiagnosisError.NOTES_TOO_SHORT)
        if (notes > NOTES_MAX_LENGTH) add(DiagnosisError.NOTES_TOO_LONG)
        if (draft.confirmed == true && draft.items.isEmpty()) add(DiagnosisError.ITEMS_MISSING)
        if (draft.items.size > MAX_ITEMS) add(DiagnosisError.TOO_MANY_ITEMS)
    }

    /** Deixa algarismos e uma vírgula com duas casas decimais (ex.: "45,50"). */
    fun sanitizePrice(input: String): String {
        val normalized = input.replace('.', ',').filter { it.isDigit() || it == ',' }
        val integer = normalized.substringBefore(',').take(MAX_PRICE_INPUT)
        if (!normalized.contains(',')) return integer
        return "$integer,${normalized.substringAfter(',').replace(",", "").take(2)}"
    }

    fun parsePrice(input: String): Double? =
        input.trim().trimEnd(',').replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.takeIf { it.isFinite() }

    private const val BREAKDOWN = "breakdown"
}

class QuoteLineException(val errors: List<QuoteLineError>) : Exception(errors.joinToString())
