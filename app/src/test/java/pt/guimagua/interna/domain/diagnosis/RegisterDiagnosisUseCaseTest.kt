package pt.guimagua.interna.domain.diagnosis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.agenda.appointment
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.model.AppointmentStatus

class RegisterDiagnosisUseCaseTest {

    private val repository = FakeDiagnosisRepository()
    private val useCase = RegisterDiagnosisUseCase(repository)
    private val visit = appointment("a1", status = AppointmentStatus.IN_PROGRESS)
    private val notes = "Rolamento da bomba gasto, faz ruído."
    private val labour = QuoteItem(QuoteItemKind.LABOUR, "Substituir o rolamento", 1.0, 60.0)

    @Test
    fun `not confirmed registers without quote lines`() {
        val result = useCase(visit, breakdownTicket(), DiagnosisDraft(false, notes, listOf(labour)))
        assertEquals(RegisterDiagnosisResult.Registered(QuoteStatus.NOT_CONFIRMED), result)
        val write = repository.writes.single()
        assertEquals("t1", write.ticketId)
        assertEquals("a1", write.appointmentId)
        assertEquals("uid-1", write.techId)
        assertEquals(false, write.confirmed)
        assertTrue(write.items.isEmpty())
    }

    @Test
    fun `confirmed with unpriced line awaits supplier prices`() {
        val items = listOf(labour, QuoteItem(QuoteItemKind.UNPRICED, "Motor 1 CV", 1.0, null))
        val result = useCase(visit, breakdownTicket(), DiagnosisDraft(true, "  $notes  ", items))
        assertEquals(RegisterDiagnosisResult.Registered(QuoteStatus.AWAITING_SUPPLIER_PRICES), result)
        assertEquals(notes, repository.writes.single().notes)
        assertEquals(items, repository.writes.single().items)
    }

    @Test
    fun `rejects and writes nothing when the ticket was already diagnosed`() {
        val result = useCase(visit, breakdownTicket("ready"), DiagnosisDraft(true, notes, listOf(labour)))
        assertEquals(RegisterDiagnosisResult.Rejected(listOf(DiagnosisError.NOT_AWAITING)), result)
        assertTrue(repository.writes.isEmpty())
    }

    @Test
    fun `rejects without a ticket`() {
        val result = useCase(visit, null, DiagnosisDraft(false, notes))
        assertEquals(RegisterDiagnosisResult.Rejected(listOf(DiagnosisError.NOT_AWAITING)), result)
        assertTrue(repository.writes.isEmpty())
    }
}
