package pt.guimagua.interna.domain.diagnosis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.intervention.TicketStatus
import pt.guimagua.interna.domain.model.AppointmentStatus
import java.time.Instant

class DiagnosisRulesTest {

    private val notes = "Rolamento da bomba gasto, faz ruído."

    @Test
    fun `awaiting diagnosis only for open breakdown tickets`() {
        assertTrue(DiagnosisRules.isAwaitingDiagnosis(breakdownTicket()))
        // Tickets antigos sem quote_status contam como à espera.
        assertTrue(DiagnosisRules.isAwaitingDiagnosis(breakdownTicket(quoteStatus = null)))
        assertFalse(DiagnosisRules.isAwaitingDiagnosis(breakdownTicket(quoteStatus = "ready")))
        assertFalse(DiagnosisRules.isAwaitingDiagnosis(breakdownTicket().copy(category = "quote")))
        assertFalse(DiagnosisRules.isAwaitingDiagnosis(breakdownTicket().copy(status = TicketStatus.RESPONDED)))
        val diagnosed = breakdownTicket().copy(diagnosis = Diagnosis(true, notes, "a1", "uid-1", Instant.EPOCH))
        assertFalse(DiagnosisRules.isAwaitingDiagnosis(diagnosed))
        assertFalse(DiagnosisRules.isAwaitingDiagnosis(null))
    }

    @Test
    fun `parts and services without price become unpriced lines`() {
        assertEquals(QuoteItemKind.PART, DiagnosisRules.partItem(part()).kind)
        val unpricedPart = DiagnosisRules.partItem(part(price = null))
        assertEquals(QuoteItemKind.UNPRICED, unpricedPart.kind)
        assertEquals("c1", unpricedPart.consumableId)
        assertEquals(QuoteItemKind.SERVICE, DiagnosisRules.serviceItem(catalogService()).kind)
        val unpricedService = DiagnosisRules.serviceItem(catalogService(price = null))
        assertEquals(QuoteItemKind.UNPRICED, unpricedService.kind)
        assertEquals("s1", unpricedService.serviceId)
    }

    @Test
    fun `quotable services are active and sorted by name`() {
        val services = listOf(catalogService("s2", "Manutenção preventiva"), catalogService("s1", "limpeza"), catalogService("s3", "Antigo", active = false))
        assertEquals(listOf("s1", "s2"), DiagnosisRules.quotableServices(services).map { it.id })
    }

    @Test
    fun `labour line needs a detailed description and a positive value`() {
        val line = DiagnosisRules.labourItem("  Substituir o rolamento e testar  ", "45,5").getOrThrow()
        assertEquals(QuoteItemKind.LABOUR, line.kind)
        assertEquals("Substituir o rolamento e testar", line.description)
        assertEquals(45.5, line.unitPrice!!, 0.0)
        assertEquals(1.0, line.quantity, 0.0)

        val errors = (DiagnosisRules.labourItem("abc", "0").exceptionOrNull() as QuoteLineException).errors
        assertEquals(listOf(QuoteLineError.DESCRIPTION_TOO_SHORT, QuoteLineError.PRICE_INVALID), errors)
        assertTrue(DiagnosisRules.labourItem("Trabalho longo", "").isFailure)
        assertTrue(DiagnosisRules.labourItem("Trabalho longo", "100001").isFailure)
    }

    @Test
    fun `unpriced line needs a description and a valid quantity`() {
        val line = DiagnosisRules.unpricedItem("Motor da bomba 1 CV", 2).getOrThrow()
        assertNull(line.unitPrice)
        assertEquals(2.0, line.quantity, 0.0)
        assertTrue(DiagnosisRules.unpricedItem("Motor", 0).isFailure)
    }

    @Test
    fun `same part adds to the existing line and labour keeps quantity one`() {
        var items = DiagnosisRules.add(emptyList(), DiagnosisRules.partItem(part()))
        items = DiagnosisRules.add(items, DiagnosisRules.partItem(part()))
        assertEquals(1, items.size)
        assertEquals(2.0, items[0].quantity, 0.0)

        items = DiagnosisRules.add(items, DiagnosisRules.labourItem("Mão de obra da reparação", "60").getOrThrow())
        assertEquals(items, DiagnosisRules.changeQuantity(items, 1, 1))
        assertEquals(1.0, DiagnosisRules.changeQuantity(items, 0, -5)[0].quantity, 0.0)
        assertEquals(1, DiagnosisRules.remove(items, 0).size)
    }

    @Test
    fun `total rounds to the cent and ignores unpriced lines`() {
        val items = listOf(
            QuoteItem(QuoteItemKind.PART, "Peça", 3.0, 0.1),
            QuoteItem(QuoteItemKind.LABOUR, "Mão de obra", 1.0, 45.5),
            QuoteItem(QuoteItemKind.UNPRICED, "Motor", 1.0, null),
        )
        assertEquals(45.8, DiagnosisRules.total(items), 0.0)
        assertEquals(1, DiagnosisRules.unpricedCount(items))
        assertEquals(0.3, DiagnosisRules.lineTotal(items[0])!!, 0.0)
        assertNull(DiagnosisRules.lineTotal(items[2]))
    }

    @Test
    fun `outcome follows the confirmation and the missing prices`() {
        val priced = listOf(QuoteItem(QuoteItemKind.LABOUR, "Mão de obra", 1.0, 30.0))
        val unpriced = priced + QuoteItem(QuoteItemKind.UNPRICED, "Motor", 1.0, null)
        assertNull(DiagnosisRules.outcome(DiagnosisDraft()))
        assertEquals(QuoteStatus.NOT_CONFIRMED, DiagnosisRules.outcome(DiagnosisDraft(confirmed = false)))
        assertEquals(QuoteStatus.READY, DiagnosisRules.outcome(DiagnosisDraft(true, notes, priced)))
        assertEquals(QuoteStatus.AWAITING_SUPPLIER_PRICES, DiagnosisRules.outcome(DiagnosisDraft(true, notes, unpriced)))
    }

    @Test
    fun `validate lists every problem in screen order`() {
        val errors = DiagnosisRules.validate(AppointmentStatus.SCHEDULED, breakdownTicket("ready"), DiagnosisDraft(notes = "curto"))
        assertEquals(
            listOf(
                DiagnosisError.NOT_IN_PROGRESS,
                DiagnosisError.NOT_AWAITING,
                DiagnosisError.CONFIRMATION_MISSING,
                DiagnosisError.NOTES_TOO_SHORT,
            ),
            errors,
        )
        val noItems = DiagnosisRules.validate(AppointmentStatus.IN_PROGRESS, breakdownTicket(), DiagnosisDraft(true, notes))
        assertEquals(listOf(DiagnosisError.ITEMS_MISSING), noItems)
        assertTrue(DiagnosisRules.validate(AppointmentStatus.IN_PROGRESS, breakdownTicket(), DiagnosisDraft(false, notes)).isEmpty())
    }

    @Test
    fun `price input keeps digits and two decimals`() {
        assertEquals("45,50", DiagnosisRules.sanitizePrice("45.50"))
        assertEquals("12,34", DiagnosisRules.sanitizePrice("12,3,4"))
        assertEquals("100", DiagnosisRules.sanitizePrice("1a0b0 €"))
        assertEquals(45.5, DiagnosisRules.parsePrice("45,5")!!, 0.0)
        assertEquals(45.0, DiagnosisRules.parsePrice("45,")!!, 0.0)
        assertNull(DiagnosisRules.parsePrice(""))
    }
}
