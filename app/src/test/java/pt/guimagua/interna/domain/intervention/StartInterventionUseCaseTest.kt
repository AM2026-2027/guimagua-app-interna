package pt.guimagua.interna.domain.intervention

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.agenda.FakeAppointmentRepository
import pt.guimagua.interna.domain.agenda.FakeClientRepository
import pt.guimagua.interna.domain.agenda.appointment
import pt.guimagua.interna.domain.agenda.client
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import java.time.LocalDate

class StartInterventionUseCaseTest {

    private val today = LocalDate.of(2026, 10, 24)
    private val appointments = FakeAppointmentRepository()
    private val useCase = StartInterventionUseCase(appointments, FakeClientRepository(listOf(client())))

    @Test
    fun startsAScheduledVisitToday() = runBlocking {
        val result = useCase(appointment("a"), visitDay = today, today = today)
        assertEquals(StartResult.Started, result)
        assertEquals(listOf("a"), appointments.started)
    }

    @Test
    fun refusesAnotherDay() = runBlocking {
        val result = useCase(appointment("a"), visitDay = today.plusDays(1), today = today)
        assertEquals(StartResult.Blocked(StartBlocker.NOT_TODAY), result)
        assertTrue(appointments.started.isEmpty())
    }

    @Test
    fun refusesAVisitThatIsNoLongerScheduled() = runBlocking {
        val result = useCase(appointment("a", status = AppointmentStatus.CANCELLED), visitDay = today, today = today)
        assertEquals(StartResult.Blocked(StartBlocker.NOT_SCHEDULED), result)
    }

    @Test
    fun refusesWhileAnotherInterventionIsInProgress() = runBlocking {
        appointments.inProgress = listOf(appointment("other", status = AppointmentStatus.IN_PROGRESS))
        val result = useCase(appointment("a"), visitDay = today, today = today)
        assertEquals(StartResult.Blocked(StartBlocker.ANOTHER_IN_PROGRESS, "Quinta da Penha"), result)
        assertTrue(appointments.started.isEmpty())
    }

    @Test
    fun ignoresItselfInTheInProgressList() = runBlocking {
        appointments.inProgress = listOf(appointment("a", status = AppointmentStatus.IN_PROGRESS))
        assertEquals(StartResult.Started, useCase(appointment("a"), visitDay = today, today = today))
    }

    @Test
    fun reportsReadFailures() = runBlocking {
        appointments.inProgressError = DataError.PERMISSION_DENIED
        assertEquals(StartResult.Failed(DataError.PERMISSION_DENIED), useCase(appointment("a"), visitDay = today, today = today))
    }
}
