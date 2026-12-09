package pt.guimagua.interna.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.agenda.appointment
import pt.guimagua.interna.domain.model.AppointmentStatus
import java.time.Instant

class ReportAnomalyUseCaseTest {

    private val repository = FakeAnomalyRepository()
    private val useCase = ReportAnomalyUseCase(repository)
    private val visit = appointment("a1", status = AppointmentStatus.IN_PROGRESS)
    private val now = Instant.parse("2026-12-09T15:00:00Z")
    private val draft = AnomalyDraft(
        equipment = Equipment.HEATING,
        description = " Bomba de calor com erro E3 ",
        priority = AnomalyPriority.HIGH,
        photoLocalPaths = listOf("/cache/p1.jpg", "/cache/p2.jpg"),
    )

    @Test
    fun `creates a ticket when the pool has none open`() {
        val result = useCase(visit, openTicket = null, draft = draft, now = now)

        assertEquals(ReportAnomalyResult.Reported("new-ticket", createdTicket = true), result)
        val write = repository.writes.single()
        assertTrue(write.createsTicket)
        assertEquals("new-ticket", write.ticketId)
        assertEquals("pool-1", write.poolId)
        assertEquals("client-1", write.clientId)
        assertEquals("uid-1", write.techId)
        assertEquals("Aquecimento: Bomba de calor com erro E3", write.description)
        assertEquals(AnomalyPriority.HIGH, write.priority)
        val epoch = now.toEpochMilli()
        val paths = listOf("tickets/new-ticket/anomaly_$epoch.jpg", "tickets/new-ticket/anomaly_${epoch + 1}.jpg")
        assertEquals(paths, write.photos.map { it.storagePath })
        val anomaly = write.newAnomalies.single()
        assertEquals(paths, anomaly.photoPaths)
        assertEquals("Bomba de calor com erro E3", anomaly.description)
        assertEquals(ReporterRole.TECHNICIAN, anomaly.reporterRole)
        assertEquals("a1", anomaly.appointmentId)
    }

    @Test
    fun `adds to the open ticket of the pool`() {
        val open = ticket(
            id = "t9",
            anomalies = listOf(anomaly(equipment = null, description = "Luz apagada", role = ReporterRole.CLIENT, appointmentId = null)),
            priority = AnomalyPriority.LOW,
        )

        val result = useCase(visit, openTicket = open, draft = draft.copy(photoLocalPaths = emptyList()), now = now)

        assertEquals(ReportAnomalyResult.Reported("t9", createdTicket = false), result)
        val write = repository.writes.single()
        assertFalse(write.createsTicket)
        assertEquals("t9", write.ticketId)
        assertEquals(1, write.newAnomalies.size)
        assertEquals("Luz apagada\nAquecimento: Bomba de calor com erro E3", write.description)
        assertEquals(AnomalyPriority.HIGH, write.priority)
    }

    @Test
    fun `an old ticket keeps its text as an anomaly when the first one is added`() {
        val old = ticket(id = "t2", description = "Robot não limpa o fundo")

        useCase(visit, openTicket = old, draft = draft, now = now)

        val write = repository.writes.single()
        assertEquals(listOf("Robot não limpa o fundo", "Bomba de calor com erro E3"), write.newAnomalies.map { it.description })
        assertEquals("Robot não limpa o fundo\nAquecimento: Bomba de calor com erro E3", write.description)
    }

    @Test
    fun `a ticket that no longer accepts anomalies is not reused`() {
        useCase(visit, openTicket = ticket(id = "t3", quoteStatus = "ready"), draft = draft, now = now)

        assertTrue(repository.writes.single().createsTicket)
        assertEquals("new-ticket", repository.writes.single().ticketId)
    }

    @Test
    fun `invalid reports write nothing`() {
        val notStarted = useCase(appointment("a1", status = AppointmentStatus.SCHEDULED), null, draft, now)
        val full = useCase(visit, ticket(anomalies = List(AnomalyRules.MAX_PER_VISIT) { anomaly() }), draft, now)

        assertEquals(ReportAnomalyResult.Rejected(setOf(AnomalyError.NOT_IN_PROGRESS)), notStarted)
        assertEquals(ReportAnomalyResult.Rejected(setOf(AnomalyError.LIMIT_REACHED)), full)
        assertTrue(repository.writes.isEmpty())
    }
}
