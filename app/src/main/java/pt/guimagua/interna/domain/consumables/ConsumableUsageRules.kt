package pt.guimagua.interna.domain.consumables

import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.ConsumableQuantity
import pt.guimagua.interna.domain.model.ConsumableUsage
import java.math.BigDecimal
import java.text.Normalizer
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Produto no rascunho do registo de consumo, em unidades inteiras do artigo. */
data class DraftItem(val consumableId: String, val quantity: Int)

/** Resultado de uma alteração ao rascunho; [hitStockLimit] indica que a quantidade parou no stock em armazém. */
data class DraftChange(val items: List<DraftItem>, val hitStockLimit: Boolean = false)

data class DraftTotals(val products: Int, val units: Int)

/**
 * Registo dos produtos gastos na intervenção (card #100). As quantidades são inteiras porque o stock físico
 * é Integer ≥ 0 (dicionário de dados). O stock só é abatido ao concluir a intervenção (D-10).
 */
object ConsumableUsageRules {
    /** Máximo de resultados da pesquisa no catálogo. */
    const val SEARCH_LIMIT = 20

    /** Lista guardada no agendamento → rascunho, juntando repetidos e ignorando quantidades inválidas. */
    fun fromUsage(used: List<ConsumableUsage>): List<DraftItem> {
        val merged = LinkedHashMap<String, Int>()
        used.forEach { usage ->
            val quantity = usage.quantityUsed.roundToInt()
            if (usage.consumableId.isNotBlank() && quantity > 0) {
                merged[usage.consumableId] = (merged[usage.consumableId] ?: 0) + quantity
            }
        }
        return merged.map { (id, quantity) -> DraftItem(id, quantity) }
    }

    fun toUsage(items: List<DraftItem>): List<ConsumableUsage> =
        items.filter { it.quantity > 0 }.map { ConsumableUsage(it.consumableId, it.quantity.toDouble()) }

    /** Quantidade máxima pelo stock em armazém (o stock não pode ficar negativo); `null` se o artigo não é conhecido. */
    fun maxQuantity(consumable: Consumable?): Int? =
        consumable?.let { floor(it.stockQuantity).toInt().coerceAtLeast(0) }

    /** Acrescenta (ou soma a um produto já na lista), sem passar o stock em armazém. */
    fun add(items: List<DraftItem>, consumableId: String, quantity: Int, max: Int?): DraftChange {
        val current = items.firstOrNull { it.consumableId == consumableId }?.quantity ?: 0
        val wanted = current + quantity.coerceAtLeast(1)
        val allowed = if (max == null) wanted else minOf(wanted, max)
        val limited = allowed < wanted
        if (allowed <= 0) return DraftChange(items, hitStockLimit = limited)
        val updated = if (current == 0) {
            items + DraftItem(consumableId, allowed)
        } else {
            items.map { if (it.consumableId == consumableId) it.copy(quantity = allowed) else it }
        }
        return DraftChange(updated, hitStockLimit = limited)
    }

    /** Botões −/+: o mínimo é 1 (para tirar da lista usa-se o botão de apagar) e o máximo é o stock. */
    fun change(items: List<DraftItem>, consumableId: String, delta: Int, max: Int?): DraftChange {
        var limited = false
        val updated = items.map { item ->
            if (item.consumableId != consumableId) return@map item
            val wanted = (item.quantity + delta).coerceAtLeast(1)
            val allowed = if (max == null) wanted else minOf(wanted, max).coerceAtLeast(1)
            limited = delta > 0 && allowed < wanted
            item.copy(quantity = allowed)
        }
        return DraftChange(updated, hitStockLimit = limited)
    }

    fun remove(items: List<DraftItem>, consumableId: String): List<DraftItem> =
        items.filterNot { it.consumableId == consumableId }

    fun totals(items: List<DraftItem>): DraftTotals = DraftTotals(products = items.size, units = items.sumOf { it.quantity })

    /** Pesquisa nos artigos ativos por nome, SKU ou categoria, sem distinguir maiúsculas nem acentos. */
    fun search(catalog: Collection<Consumable>, query: String, limit: Int = SEARCH_LIMIT): List<Consumable> {
        val needle = normalize(query)
        if (needle.isEmpty()) return emptyList()
        return catalog
            .filter { it.isActive }
            .filter { consumable ->
                listOfNotNull(consumable.name, consumable.sku, consumable.category).any { normalize(it).contains(needle) }
            }
            .sortedBy { normalize(it.name) }
            .take(limit)
    }

    /**
     * "Adicionar rápido": os produtos previstos para o serviço (`services.base_consumables`), só os ativos,
     * com a quantidade prevista arredondada para cima (unidades inteiras).
     */
    fun suggestions(base: List<ConsumableQuantity>, catalog: Map<String, Consumable>): List<DraftItem> =
        base.mapNotNull { item ->
            val consumable = catalog[item.consumableId]?.takeIf { it.isActive } ?: return@mapNotNull null
            if (item.quantity <= 0) return@mapNotNull null
            DraftItem(consumable.id, ceil(item.quantity).toInt().coerceAtLeast(1))
        }.distinctBy { it.consumableId }

    /** Ex.: 45.0 → "45"; 2.5 → "2,5". */
    fun formatQuantity(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString().replace('.', ',')

    private fun normalize(text: String): String =
        Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD).replace(DIACRITICS, "")

    private val DIACRITICS = Regex("""\p{M}+""")
}
