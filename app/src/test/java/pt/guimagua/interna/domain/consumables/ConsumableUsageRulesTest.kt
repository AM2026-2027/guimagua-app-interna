package pt.guimagua.interna.domain.consumables

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.ConsumableQuantity
import pt.guimagua.interna.domain.model.ConsumableUsage

class ConsumableUsageRulesTest {

    private fun consumable(
        id: String,
        name: String = id,
        stock: Double = 10.0,
        active: Boolean = true,
        sku: String? = null,
        category: String? = null,
    ) = Consumable(
        id = id,
        name = name,
        unit = "L",
        stockQuantity = stock,
        projectedStock = stock,
        minStock = 0.0,
        sku = sku,
        category = category,
        isActive = active,
    )

    @Test
    fun `fromUsage merges duplicates and drops invalid quantities`() {
        val draft = ConsumableUsageRules.fromUsage(
            listOf(
                ConsumableUsage("a", 2.0),
                ConsumableUsage("b", 0.0),
                ConsumableUsage("a", 1.0),
                ConsumableUsage("", 3.0),
                ConsumableUsage("c", -1.0),
            ),
        )
        assertEquals(listOf(DraftItem("a", 3)), draft)
    }

    @Test
    fun `toUsage keeps only positive quantities`() {
        val usage = ConsumableUsageRules.toUsage(listOf(DraftItem("a", 2), DraftItem("b", 0)))
        assertEquals(listOf(ConsumableUsage("a", 2.0)), usage)
    }

    @Test
    fun `maxQuantity floors stock and never goes negative`() {
        assertEquals(4, ConsumableUsageRules.maxQuantity(consumable("a", stock = 4.7)))
        assertEquals(0, ConsumableUsageRules.maxQuantity(consumable("a", stock = -2.0)))
        assertNull(ConsumableUsageRules.maxQuantity(null))
    }

    @Test
    fun `add appends a new item and sums an existing one`() {
        val first = ConsumableUsageRules.add(emptyList(), "a", 1, max = 10)
        assertEquals(listOf(DraftItem("a", 1)), first.items)
        val second = ConsumableUsageRules.add(first.items, "a", 2, max = 10)
        assertEquals(listOf(DraftItem("a", 3)), second.items)
        assertFalse(second.hitStockLimit)
    }

    @Test
    fun `add stops at the warehouse stock`() {
        val change = ConsumableUsageRules.add(listOf(DraftItem("a", 2)), "a", 5, max = 3)
        assertEquals(listOf(DraftItem("a", 3)), change.items)
        assertTrue(change.hitStockLimit)
    }

    @Test
    fun `add does nothing when there is no stock`() {
        val change = ConsumableUsageRules.add(emptyList(), "a", 1, max = 0)
        assertTrue(change.items.isEmpty())
        assertTrue(change.hitStockLimit)
    }

    @Test
    fun `add without known stock is not limited`() {
        val change = ConsumableUsageRules.add(emptyList(), "a", 50, max = null)
        assertEquals(listOf(DraftItem("a", 50)), change.items)
        assertFalse(change.hitStockLimit)
    }

    @Test
    fun `change keeps the minimum at one`() {
        val change = ConsumableUsageRules.change(listOf(DraftItem("a", 1)), "a", -1, max = 10)
        assertEquals(listOf(DraftItem("a", 1)), change.items)
        assertFalse(change.hitStockLimit)
    }

    @Test
    fun `change caps the increase at the stock`() {
        val change = ConsumableUsageRules.change(listOf(DraftItem("a", 3), DraftItem("b", 1)), "a", 1, max = 3)
        assertEquals(listOf(DraftItem("a", 3), DraftItem("b", 1)), change.items)
        assertTrue(change.hitStockLimit)
    }

    @Test
    fun `remove and totals`() {
        val items = listOf(DraftItem("a", 2), DraftItem("b", 5))
        assertEquals(listOf(DraftItem("b", 5)), ConsumableUsageRules.remove(items, "a"))
        assertEquals(DraftTotals(products = 2, units = 7), ConsumableUsageRules.totals(items))
    }

    @Test
    fun `search ignores case and accents and only returns active items`() {
        val catalog = listOf(
            consumable("1", name = "Cloro granulado"),
            consumable("2", name = "Pastilhas de cloro", category = "Químicos"),
            consumable("3", name = "Cloro líquido", active = false),
            consumable("4", name = "Floculante", sku = "FLC-01"),
        )
        assertEquals(listOf("1", "2"), ConsumableUsageRules.search(catalog, "CLORO").map { it.id })
        assertEquals(listOf("2"), ConsumableUsageRules.search(catalog, "quimicos").map { it.id })
        assertEquals(listOf("4"), ConsumableUsageRules.search(catalog, "flc").map { it.id })
        assertTrue(ConsumableUsageRules.search(catalog, "   ").isEmpty())
    }

    @Test
    fun `search respects the limit`() {
        val catalog = (1..30).map { consumable("id$it", name = "Produto $it") }
        assertEquals(ConsumableUsageRules.SEARCH_LIMIT, ConsumableUsageRules.search(catalog, "produto").size)
    }

    @Test
    fun `suggestions round up and skip inactive or unknown items`() {
        val catalog = mapOf(
            "a" to consumable("a"),
            "b" to consumable("b", active = false),
        )
        val suggestions = ConsumableUsageRules.suggestions(
            listOf(
                ConsumableQuantity("a", 1.2),
                ConsumableQuantity("b", 1.0),
                ConsumableQuantity("x", 1.0),
                ConsumableQuantity("a", 3.0),
            ),
            catalog,
        )
        assertEquals(listOf(DraftItem("a", 2)), suggestions)
    }

    @Test
    fun `formatQuantity uses a comma and drops trailing zeros`() {
        assertEquals("45", ConsumableUsageRules.formatQuantity(45.0))
        assertEquals("2,5", ConsumableUsageRules.formatQuantity(2.5))
    }
}
