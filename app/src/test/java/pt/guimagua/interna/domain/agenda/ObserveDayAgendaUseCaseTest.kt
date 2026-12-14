package pt.guimagua.interna.domain.agenda

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.domain.repository.DayAppointments
import java.time.Instant

class ObserveDayAgendaUseCaseTest {

    private val start = Instant.parse("2026-10-23T23:00:00Z")
    private val end = Instant.parse("2026-10-24T23:00:00Z")

    private fun useCase(
        appointments: FakeAppointmentRepository,
        pools: FakePoolRepository = FakePoolRepository(listOf(pool())),
        clients: FakeClientRepository = FakeClientRepository(listOf(client())),
        services: FakeServiceRepository = FakeServiceRepository(listOf(service())),
    ) = ObserveDayAgendaUseCase(appointments, pools, clients, services)

    @Test
    fun queriesTheStaffMemberAndDay() = runBlocking {
        val appointments = FakeAppointmentRepository()
        appointments.snapshots.emit(DayAppointments(emptyList(), fromCache = false))
        useCase(appointments)("uid-1", start, end).first()
        assertEquals(Triple("uid-1", start, end), appointments.lastQuery)
    }

    @Test
    fun buildsVisitsWithPoolClientAndService() = runBlocking {
        val appointments = FakeAppointmentRepository()
        appointments.snapshots.emit(DayAppointments(listOf(appointment("a", notes = "  Trocar areia.  ")), fromCache = false))

        val agenda = useCase(appointments)("uid-1", start, end).first()

        val visit = agenda.visits.single()
        assertEquals("Quinta da Penha", visit.clientName)
        assertEquals("912345678", visit.clientPhone)
        assertEquals("Piscina Exterior", visit.poolName)
        // A morada é a da piscina, não a de faturação do cliente.
        assertEquals("Estrada da Penha, Guimarães", visit.address)
        assertEquals(ServiceType.MAINTENANCE, visit.serviceType)
        assertEquals(Instant.parse("2026-10-24T10:15:00Z"), visit.end)
        assertEquals("Trocar areia.", visit.notes)
        assertFalse(agenda.detailsUnavailable)
    }

    @Test
    fun ordersVisitsAndSummarizesWithoutCancelled() = runBlocking {
        val appointments = FakeAppointmentRepository()
        appointments.snapshots.emit(
            DayAppointments(
                listOf(
                    appointment("late", date = "2026-10-24T15:00:00Z", status = AppointmentStatus.CANCELLED),
                    appointment("early", date = "2026-10-24T08:00:00Z", status = AppointmentStatus.COMPLETED),
                    appointment("noon", date = "2026-10-24T12:00:00Z"),
                    appointment("undated", date = null),
                ),
                fromCache = true,
            ),
        )

        val agenda = useCase(appointments)("uid-1", start, end).first()

        assertEquals(listOf("early", "noon", "late"), agenda.visits.map { it.appointmentId })
        assertEquals(DaySummary(total = 2, completed = 1, inProgress = 0, pending = 1), agenda.summary)
        assertTrue(agenda.fromCache)
    }

    @Test
    fun usesThePoolClientWhenAppointmentHasNone() = runBlocking {
        val appointments = FakeAppointmentRepository()
        appointments.snapshots.emit(DayAppointments(listOf(appointment("a", clientId = "")), fromCache = false))
        val clients = FakeClientRepository(listOf(client()))

        val agenda = useCase(appointments, clients = clients)("uid-1", start, end).first()

        assertEquals(setOf("client-1"), clients.requested.single())
        assertEquals("Quinta da Penha", agenda.visits.single().clientName)
    }

    @Test
    fun missingDocumentsLeaveFieldsEmpty() = runBlocking {
        val appointments = FakeAppointmentRepository()
        appointments.snapshots.emit(DayAppointments(listOf(appointment("a", poolId = "gone", clientId = "gone")), fromCache = false))

        val agenda = useCase(appointments)("uid-1", start, end).first()

        val visit = agenda.visits.single()
        assertNull(visit.clientName)
        assertNull(visit.address)
        assertFalse(agenda.detailsUnavailable)
    }

    @Test
    fun lookupFailureIsFlaggedButVisitsStillShow() = runBlocking {
        val appointments = FakeAppointmentRepository()
        appointments.snapshots.emit(DayAppointments(listOf(appointment("a")), fromCache = false))

        val agenda = useCase(appointments, pools = FakePoolRepository(error = DataError.PERMISSION_DENIED))("uid-1", start, end).first()

        assertEquals(1, agenda.visits.size)
        assertNull(agenda.visits.single().poolName)
        assertTrue(agenda.detailsUnavailable)
    }

    @Test
    fun emptyDayDoesNotReadTheCatalog() = runBlocking {
        val appointments = FakeAppointmentRepository()
        appointments.snapshots.emit(DayAppointments(emptyList(), fromCache = false))
        val services = FakeServiceRepository(listOf(service()))

        val agenda = useCase(appointments, services = services)("uid-1", start, end).first()

        assertTrue(agenda.visits.isEmpty())
        assertEquals(0, services.calls)
    }
}
