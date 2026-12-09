package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.diagnosis.QuoteItem
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.model.DataError

/** Tudo o que o registo do diagnóstico grava no ticket, de uma só vez (D-20, passos 3a–3c). */
data class DiagnosisWrite(
    val ticketId: String,
    val appointmentId: String,
    val techId: String,
    val confirmed: Boolean,
    val notes: String,
    val items: List<QuoteItem>,
    /** `not_confirmed`, `ready` ou `awaiting_supplier_prices`. */
    val quoteStatus: QuoteStatus,
)

/**
 * Diagnóstico da avaria na visita marcada a partir do ticket (`appointments.ticket_id`).
 * O registo é uma escrita única (funciona offline); uma recusa do servidor chega por [writeFailures].
 */
interface DiagnosisRepository {
    /** O ticket da visita, em tempo real; `null` se não existir. */
    fun observeTicket(ticketId: String): Flow<AnomalyTicket?>

    fun register(write: DiagnosisWrite)

    fun writeFailures(): Flow<DataError>
}
