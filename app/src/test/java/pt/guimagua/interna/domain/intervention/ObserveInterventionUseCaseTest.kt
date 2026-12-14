package pt.guimagua.interna.domain.intervention

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.agenda.FakeAppointmentRepository
import pt.guimagua.interna.domain.agenda.FakeClientRepository
import pt.guimagua.interna.domain.agenda.FakePoolRepository
import pt.guimagua.interna.domain.agenda.FakeServiceRepository
import pt.guimagua.interna.domain.agenda.appointment
import pt.guimagua.interna.domain.agenda.client
import pt.guimagua.interna.domain.agenda.pool
import pt.guimagua.interna.domain.agenda.service
import pt.guimagua.interna.domain.model.DataError

class ObserveInterventionUseCaseTest {

    private val appointments = FakeAppointmentRepository()

    private fun useCase(pools: FakePoolRepository = FakePoolRepository(listOf(pool()))) = ObserveInterventionUseCase(
        appointments,
        pools,
        FakeClientRepository(listOf(client())),
        FakeServiceRepository(listOf(service().copy(checklistTemplate = listOf("Inspeção visual", "Limpeza do fundo")))),
    )

    @Test
    fun joinsPoolClientServiceAndChecklist() = runBlocking {
        appointments.single.emit(appointment("a", checklistResults = mapOf("Inspeção visual" to true)))

        val details = useCase()("a").first()!!

        assertEquals("Piscina Exterior", details.pool?.name)
        assertEquals("Quinta da Penha", details.client?.name)
        assertEquals("Manutenção semanal", details.service?.name)
        assertEquals(listOf(ChecklistItem("Inspeção visual", true), ChecklistItem("Limpeza do fundo", false)), details.checklist)
        assertFalse(details.detailsUnavailable)
    }

    @Test
    fun deletedAppointmentEmitsNull() = runBlocking {
        appointments.single.emit(null)
        assertNull(useCase()("a").first())
    }

    @Test
    fun lookupFailureIsFlagged() = runBlocking {
        appointments.single.emit(appointment("a"))
        val details = useCase(FakePoolRepository(error = DataError.PERMISSION_DENIED))("a").first()!!
        assertNull(details.pool)
        assertTrue(details.detailsUnavailable)
    }
}
