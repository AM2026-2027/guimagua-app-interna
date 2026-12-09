package pt.guimagua.interna.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus

class AnomalyRulesTest {

    private val valid = AnomalyDraft(equipment = Equipment.FILTRATION_PUMP, description = "  Bomba faz ruído e não arranca  ")

    @Test
    fun `a complete draft during the visit is valid`() {
        assertTrue(AnomalyRules.validate(valid, AppointmentStatus.IN_PROGRESS, reportedInVisit = 0).isEmpty())
    }

    @Test
    fun `missing fields and limits are reported`() {
        val errors = AnomalyRules.validate(
            AnomalyDraft(equipment = null, description = " curta ", photoLocalPaths = List(4) { "p$it" }),
            AppointmentStatus.SCHEDULED,
            reportedInVisit = AnomalyRules.MAX_PER_VISIT,
        )
        assertEquals(
            setOf(
                AnomalyError.NOT_IN_PROGRESS,
                AnomalyError.LIMIT_REACHED,
                AnomalyError.EQUIPMENT_MISSING,
                AnomalyError.DESCRIPTION_TOO_SHORT,
                AnomalyError.TOO_MANY_PHOTOS,
            ),
            errors,
        )
        val tooLong = valid.copy(description = "a".repeat(AnomalyRules.MAX_DESCRIPTION + 1))
        assertEquals(setOf(AnomalyError.DESCRIPTION_TOO_LONG), AnomalyRules.validate(tooLong, AppointmentStatus.IN_PROGRESS, 0))
    }

    @Test
    fun `only tickets awaiting diagnosis and not responded take new anomalies`() {
        assertTrue(AnomalyRules.acceptsAnomalies(ticket()))
        assertTrue(AnomalyRules.acceptsAnomalies(ticket(status = TicketStatus.IN_ANALYSIS)))
        // Tickets antigos, sem quote_status, contam como à espera de diagnóstico.
        assertTrue(AnomalyRules.acceptsAnomalies(ticket(quoteStatus = null)))
        assertFalse(AnomalyRules.acceptsAnomalies(ticket(status = TicketStatus.RESPONDED)))
        assertFalse(AnomalyRules.acceptsAnomalies(ticket(quoteStatus = "ready")))
        assertFalse(AnomalyRules.acceptsAnomalies(ticket(quoteStatus = "unexpected_value")))
    }

    @Test
    fun `the open ticket is the oldest one that still accepts anomalies`() {
        val open = AnomalyRules.openTicket(
            listOf(
                ticket(id = "newer", createdAt = "2026-12-05T09:00:00Z"),
                ticket(id = "responded", status = TicketStatus.RESPONDED, createdAt = "2026-11-01T09:00:00Z"),
                ticket(id = "older", createdAt = "2026-12-02T09:00:00Z"),
            ),
        )
        assertEquals("older", open?.id)
        assertNull(AnomalyRules.openTicket(emptyList()))
    }

    @Test
    fun `the summary has one line per anomaly and the priority is the highest`() {
        val anomalies = listOf(
            anomaly(equipment = Equipment.FILTER, description = " Fuga no filtro ", priority = AnomalyPriority.LOW),
            anomaly(equipment = null, description = "Água turva há uma semana", priority = AnomalyPriority.HIGH, role = ReporterRole.CLIENT),
        )
        assertEquals("Filtro: Fuga no filtro\nÁgua turva há uma semana", AnomalyRules.summary(anomalies))
        assertEquals(AnomalyPriority.HIGH, AnomalyRules.highestPriority(anomalies))
        assertEquals(AnomalyPriority.NORMAL, AnomalyRules.highestPriority(emptyList()))
    }

    @Test
    fun `an old ticket without anomalies keeps its text as the first anomaly`() {
        val old = ticket(description = " A bomba deixou de funcionar ", priority = AnomalyPriority.HIGH)
        val legacy = AnomalyRules.legacyAnomaly(old)
        assertEquals("A bomba deixou de funcionar", legacy?.description)
        assertEquals(ReporterRole.CLIENT, legacy?.reporterRole)
        assertEquals(AnomalyPriority.HIGH, legacy?.priority)
        assertEquals(listOf(legacy), AnomalyRules.visibleAnomalies(old))
        assertNull(AnomalyRules.legacyAnomaly(ticket(anomalies = listOf(anomaly()), description = "Filtro: x")))
    }

    @Test
    fun `only the technician's anomalies of this visit count for the limit`() {
        val grouped = ticket(
            anomalies = listOf(
                anomaly(appointmentId = "a1"),
                anomaly(appointmentId = "a1"),
                anomaly(appointmentId = "other"),
                anomaly(role = ReporterRole.CLIENT, appointmentId = null),
            ),
        )
        assertEquals(2, AnomalyRules.reportedInVisit(grouped, "a1"))
        assertEquals(0, AnomalyRules.reportedInVisit(null, "a1"))
    }

    @Test
    fun `photo paths follow the ticket folder and never repeat`() {
        assertEquals("tickets/t1/anomaly_1000.jpg", AnomalyRules.photoPath("t1", 1000))
        assertEquals(listOf(1000L, 1001L, 1002L), AnomalyRules.photoEpochs(1000, 3))
    }
}
