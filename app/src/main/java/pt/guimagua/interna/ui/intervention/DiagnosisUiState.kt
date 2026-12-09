package pt.guimagua.interna.ui.intervention

import pt.guimagua.interna.domain.consumables.ConsumableUsageRules
import pt.guimagua.interna.domain.diagnosis.DiagnosisDraft
import pt.guimagua.interna.domain.diagnosis.DiagnosisError
import pt.guimagua.interna.domain.diagnosis.DiagnosisRules
import pt.guimagua.interna.domain.diagnosis.QuoteLineError
import pt.guimagua.interna.domain.diagnosis.QuoteLineException
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.Service

enum class DiagnosisMessage { REGISTERED, WRITE_DENIED, WRITE_FAILED, CATALOG_FAILED }

/** Painel para acrescentar uma linha ao orçamento. */
enum class QuoteSheetMode { PART, SERVICE, LABOUR, UNPRICED }

data class QuoteSheetState(
    val mode: QuoteSheetMode,
    val query: String = "",
    val description: String = "",
    val price: String = "",
    val quantity: Int = 1,
    /** Depois de tentar acrescentar, os erros passam a aparecer. */
    val attempted: Boolean = false,
)

data class DiagnosisUiState(
    val appointmentId: String,
    val status: AppointmentStatus? = null,
    /** `appointments.ticket_id`: a visita foi marcada a partir de um pedido. */
    val ticketId: String? = null,
    val ticket: AnomalyTicket? = null,
    /** Não foi possível ler o ticket (sem permissão ou sem cache); o fecho não fica bloqueado. */
    val ticketUnavailable: Boolean = false,
    val draft: DiagnosisDraft = DiagnosisDraft(),
    /** Depois de tocar em "Registar diagnóstico", os erros passam a aparecer. */
    val attempted: Boolean = false,
    val confirming: Boolean = false,
    val consumables: List<Consumable> = emptyList(),
    val services: List<Service> = emptyList(),
    val catalogLoading: Boolean = false,
    val sheet: QuoteSheetState? = null,
    val message: DiagnosisMessage? = null,
) {
    /** Só nas visitas ligadas a um pedido de avaria: por diagnosticar, ou diagnosticado nesta visita. */
    val isVisible: Boolean
        get() {
            val current = ticket ?: return false
            if (current.category != BREAKDOWN) return false
            val diagnosis = current.diagnosis ?: return DiagnosisRules.isAwaitingDiagnosis(current)
            return diagnosis.appointmentId == appointmentId
        }

    val isAwaiting: Boolean get() = DiagnosisRules.isAwaitingDiagnosis(ticket)

    val canEdit: Boolean get() = status == AppointmentStatus.IN_PROGRESS && isAwaiting

    /** Bloqueia "Concluir intervenção" enquanto o diagnóstico não estiver registado. */
    val pending: Boolean get() = isVisible && isAwaiting

    val total: Double get() = DiagnosisRules.total(draft.items)
    val unpriced: Int get() = DiagnosisRules.unpricedCount(draft.items)
    val outcome: QuoteStatus? get() = DiagnosisRules.outcome(draft)

    val errors: List<DiagnosisError>
        get() = if (attempted) DiagnosisRules.validate(status, ticket, draft) else emptyList()

    val partResults: List<Consumable>
        get() = sheet?.takeIf { it.mode == QuoteSheetMode.PART }
            ?.let { ConsumableUsageRules.search(consumables, it.query) }
            .orEmpty()

    val serviceResults: List<Service>
        get() = sheet?.takeIf { it.mode == QuoteSheetMode.SERVICE }?.let { current ->
            val query = current.query.trim().lowercase()
            DiagnosisRules.quotableServices(services).filter { query.isEmpty() || it.name.lowercase().contains(query) }
        }.orEmpty()

    val sheetErrors: List<QuoteLineError>
        get() {
            val current = sheet?.takeIf { it.attempted } ?: return emptyList()
            val result = when (current.mode) {
                QuoteSheetMode.LABOUR -> DiagnosisRules.labourItem(current.description, current.price)
                QuoteSheetMode.UNPRICED -> DiagnosisRules.unpricedItem(current.description, current.quantity)
                else -> return emptyList()
            }
            return (result.exceptionOrNull() as? QuoteLineException)?.errors.orEmpty()
        }

    private companion object {
        const val BREAKDOWN = "breakdown"
    }
}
