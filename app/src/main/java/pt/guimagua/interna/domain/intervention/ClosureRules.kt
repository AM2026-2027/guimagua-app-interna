package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.ConsumableQuantity
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.ConsumableUsageRecord

/** Motivos para não deixar concluir a intervenção. */
enum class ClosureBlocker {
    NOT_IN_PROGRESS,
    READINGS_INVALID,
    MISSING_BEFORE_PHOTO,
    MISSING_AFTER_PHOTO,
    MISSING_SIGNATURE,

    /** Visita de diagnóstico (D-20) com a avaria ainda por diagnosticar. */
    MISSING_DIAGNOSIS,
}

/** Leituras validadas, prontas a gravar em `pool_readings`. */
data class ClosureReadings(
    val ph: Double,
    val chlorine: Double,
    val temperature: Double,
    val salinity: Double?,
)

/** Variação de stock de um consumível no fecho (valores a somar com `increment`). */
data class StockChange(val consumableId: String, val physicalDelta: Double, val projectedDelta: Double)

/** Saída de stock registada em `stock_movements`, no formato do backoffice. */
data class StockMovement(
    val consumableId: String,
    val name: String?,
    val sku: String?,
    val unit: String?,
    val quantity: Double,
    /** Stock físico conhecido pela app (cache); o valor real pode ter mudado entretanto. */
    val stockBefore: Double?,
    val stockAfter: Double?,
)

/**
 * Fecho da intervenção (card #101, D-10, RNF-TEC02).
 * - Stock físico: desce o que foi gasto.
 * - Stock projetado (= físico − comprometido): o agendamento deixa de comprometer os produtos previstos no
 *   serviço, que a agenda reservou ao criá-lo; por isso sobe o previsto e desce o gasto (previsto − gasto).
 */
object ClosureRules {

    /** Leituras obrigatórias válidas (pH, cloro e temperatura); a salinidade é opcional mas, se escrita, válida. */
    fun parseReadings(input: ReadingsInput): ClosureReadings? {
        if (ReadingKind.entries.any { ReadingRules.validate(it, input.valueOf(it), requireValue = true) != null }) return null
        return ClosureReadings(
            ph = ReadingRules.parse(input.ph) ?: return null,
            chlorine = ReadingRules.parse(input.chlorine) ?: return null,
            temperature = ReadingRules.parse(input.temperature) ?: return null,
            salinity = ReadingRules.parse(input.salinity),
        )
    }

    /** Tudo o que falta para concluir, pela ordem em que aparece no ecrã. */
    fun blockers(
        status: AppointmentStatus?,
        readings: ReadingsInput,
        photoPaths: List<String>,
        clientPresent: Boolean,
        signaturePath: String?,
        diagnosisPending: Boolean = false,
    ): List<ClosureBlocker> = buildList {
        if (status != AppointmentStatus.IN_PROGRESS) add(ClosureBlocker.NOT_IN_PROGRESS)
        if (parseReadings(readings) == null) add(ClosureBlocker.READINGS_INVALID)
        if (!PhotoRules.has(photoPaths, PhotoKind.BEFORE)) add(ClosureBlocker.MISSING_BEFORE_PHOTO)
        if (!PhotoRules.has(photoPaths, PhotoKind.AFTER)) add(ClosureBlocker.MISSING_AFTER_PHOTO)
        if (clientPresent && signaturePath.isNullOrBlank()) add(ClosureBlocker.MISSING_SIGNATURE)
        if (diagnosisPending) add(ClosureBlocker.MISSING_DIAGNOSIS)
    }

    /** Tarefas da checklist por fazer: não impedem concluir, mas pedem confirmação. */
    fun pendingTasks(checklist: List<ChecklistItem>): Int = checklist.count { !it.done }

    /** Produtos gastos, juntando repetidos e ignorando quantidades inválidas. */
    fun usedTotals(used: List<ConsumableUsage>): Map<String, Double> = sumById(used.map { it.consumableId to it.quantityUsed })

    /**
     * Variações de stock. Os previstos só entram se o artigo for conhecido ([knownIds]): a agenda só reservou
     * os que existiam, e atualizar um documento que não existe faria falhar o fecho inteiro.
     */
    fun stockChanges(
        used: List<ConsumableUsage>,
        base: List<ConsumableQuantity>,
        knownIds: Set<String>,
    ): List<StockChange> {
        val usedById = usedTotals(used)
        val baseById = sumById(base.filter { it.consumableId in knownIds }.map { it.consumableId to it.quantity })
        return (usedById.keys + baseById.keys).mapNotNull { id ->
            val spent = usedById[id] ?: 0.0
            val planned = baseById[id] ?: 0.0
            // 0.0 - spent evita o -0.0 quando nada foi gasto (só o previsto volta ao projetado).
            val change = StockChange(id, physicalDelta = 0.0 - spent, projectedDelta = planned - spent)
            change.takeIf { it.physicalDelta != 0.0 || it.projectedDelta != 0.0 }
        }
    }

    /** Produtos gastos com o nome, a unidade e o preço do catálogo no momento do fecho (RF-CLI03). */
    fun usageRecords(used: List<ConsumableUsage>, catalog: Map<String, Consumable>): List<ConsumableUsageRecord> =
        used.map { usage ->
            val consumable = catalog[usage.consumableId]
            ConsumableUsageRecord(
                consumableId = usage.consumableId,
                quantityUsed = usage.quantityUsed,
                name = consumable?.name?.takeIf { it.isNotBlank() },
                unit = consumable?.unit?.takeIf { it.isNotBlank() },
                unitPrice = consumable?.unitPrice?.takeIf { it.isFinite() && it >= 0 },
            )
        }

    /** Um movimento de saída por produto gasto, com os dados do artigo no momento (como no backoffice). */
    fun movements(used: List<ConsumableUsage>, catalog: Map<String, Consumable>): List<StockMovement> =
        usedTotals(used).map { (id, quantity) ->
            val consumable = catalog[id]
            StockMovement(
                consumableId = id,
                name = consumable?.name,
                sku = consumable?.sku,
                unit = consumable?.unit,
                quantity = quantity,
                stockBefore = consumable?.stockQuantity,
                stockAfter = consumable?.stockQuantity?.minus(quantity),
            )
        }

    private fun sumById(items: List<Pair<String, Double>>): Map<String, Double> {
        val totals = LinkedHashMap<String, Double>()
        items.forEach { (id, quantity) ->
            if (id.isNotBlank() && quantity > 0 && quantity.isFinite()) totals[id] = (totals[id] ?: 0.0) + quantity
        }
        return totals
    }
}
