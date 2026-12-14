package pt.guimagua.interna.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.ConsumableQuantity
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.ConsumableUsageRecord

class ClosureRulesTest {

    private val validReadings = ReadingsInput(ph = "7,4", chlorine = "1,2", temperature = "26")
    private val bothPhotos = listOf("appointments/a1/photos/before.jpg", "appointments/a1/photos/after.jpg")

    private fun consumable(id: String, stock: Double) = Consumable(
        id = id, name = "Produto $id", unit = "kg", stockQuantity = stock, projectedStock = stock,
        minStock = 0.0, sku = "SKU-$id", category = null, isActive = true,
    )

    @Test
    fun `parseReadings accepts commas and optional salinity`() {
        val readings = ClosureRules.parseReadings(validReadings)
        assertEquals(ClosureReadings(7.4, 1.2, 26.0, null), readings)
        assertEquals(3.5, ClosureRules.parseReadings(validReadings.copy(salinity = "3,5"))?.salinity)
    }

    @Test
    fun `parseReadings rejects missing or out of range values`() {
        assertNull(ClosureRules.parseReadings(validReadings.copy(chlorine = "")))
        assertNull(ClosureRules.parseReadings(validReadings.copy(ph = "9")))
        assertNull(ClosureRules.parseReadings(validReadings.copy(salinity = "abc")))
    }

    @Test
    fun `no blockers when everything is ready`() {
        val blockers = ClosureRules.blockers(AppointmentStatus.IN_PROGRESS, validReadings, bothPhotos, clientPresent = false, null)
        assertTrue(blockers.isEmpty())
    }

    @Test
    fun `lists every blocker in screen order`() {
        val blockers = ClosureRules.blockers(AppointmentStatus.SCHEDULED, ReadingsInput(), emptyList(), clientPresent = true, null)
        assertEquals(
            listOf(
                ClosureBlocker.NOT_IN_PROGRESS,
                ClosureBlocker.READINGS_INVALID,
                ClosureBlocker.MISSING_BEFORE_PHOTO,
                ClosureBlocker.MISSING_AFTER_PHOTO,
                ClosureBlocker.MISSING_SIGNATURE,
            ),
            blockers,
        )
    }

    @Test
    fun `pending diagnosis blocks the closure`() {
        val blockers = ClosureRules.blockers(
            AppointmentStatus.IN_PROGRESS, validReadings, bothPhotos, clientPresent = false, null, diagnosisPending = true,
        )
        assertEquals(listOf(ClosureBlocker.MISSING_DIAGNOSIS), blockers)
    }

    @Test
    fun `signature only required when the client is present`() {
        val signed = ClosureRules.blockers(
            AppointmentStatus.IN_PROGRESS, validReadings, bothPhotos, clientPresent = true, "appointments/a1/photos/signature.png",
        )
        assertTrue(signed.isEmpty())
    }

    @Test
    fun `pending tasks count`() {
        val checklist = listOf(ChecklistItem("A", true), ChecklistItem("B", false), ChecklistItem("C", false))
        assertEquals(2, ClosureRules.pendingTasks(checklist))
    }

    @Test
    fun `stock changes lower physical by used and projected by planned minus used`() {
        val changes = ClosureRules.stockChanges(
            used = listOf(ConsumableUsage("chlorine", 3.0), ConsumableUsage("salt", 50.0)),
            base = listOf(ConsumableQuantity("chlorine", 2.0), ConsumableQuantity("ph-minus", 1.0)),
            knownIds = setOf("chlorine", "salt", "ph-minus"),
        )
        assertEquals(
            listOf(
                StockChange("chlorine", physicalDelta = -3.0, projectedDelta = -1.0),
                StockChange("salt", physicalDelta = -50.0, projectedDelta = -50.0),
                StockChange("ph-minus", physicalDelta = 0.0, projectedDelta = 1.0),
            ),
            changes,
        )
    }

    @Test
    fun `planned and used equal changes only physical stock`() {
        val changes = ClosureRules.stockChanges(
            used = listOf(ConsumableUsage("chlorine", 2.0)),
            base = listOf(ConsumableQuantity("chlorine", 2.0)),
            knownIds = setOf("chlorine"),
        )
        assertEquals(listOf(StockChange("chlorine", -2.0, 0.0)), changes)
    }

    @Test
    fun `unknown planned items are skipped and duplicates merged`() {
        val changes = ClosureRules.stockChanges(
            used = listOf(ConsumableUsage("a", 1.0), ConsumableUsage("a", 2.0), ConsumableUsage("b", 0.0)),
            base = listOf(ConsumableQuantity("ghost", 5.0)),
            knownIds = setOf("a"),
        )
        assertEquals(listOf(StockChange("a", -3.0, -3.0)), changes)
    }

    @Test
    fun `movements carry the item data and stock before and after`() {
        val movements = ClosureRules.movements(
            used = listOf(ConsumableUsage("a", 2.0), ConsumableUsage("x", 1.0)),
            catalog = mapOf("a" to consumable("a", 10.0)),
        )
        assertEquals(StockMovement("a", "Produto a", "SKU-a", "kg", 2.0, 10.0, 8.0), movements[0])
        assertEquals(StockMovement("x", null, null, null, 1.0, null, null), movements[1])
    }

    @Test
    fun `usage records keep the product name, unit and price of the moment`() {
        val records = ClosureRules.usageRecords(
            used = listOf(ConsumableUsage("a", 2.0), ConsumableUsage("b", 1.0), ConsumableUsage("x", 0.5)),
            catalog = mapOf(
                "a" to consumable("a", 10.0).copy(unitPrice = 12.5),
                "b" to consumable("b", 5.0).copy(unitPrice = Double.NaN),
            ),
        )
        assertEquals(ConsumableUsageRecord("a", 2.0, "Produto a", "kg", 12.5), records[0])
        assertEquals(ConsumableUsageRecord("b", 1.0, "Produto b", "kg", null), records[1])
        assertEquals(ConsumableUsageRecord("x", 0.5, null, null, null), records[2])
    }
}
