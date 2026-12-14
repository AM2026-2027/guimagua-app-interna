package pt.guimagua.interna.domain.diagnosis

import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.repository.DiagnosisRepository
import pt.guimagua.interna.domain.repository.DiagnosisWrite
import javax.inject.Inject

sealed interface RegisterDiagnosisResult {
    data class Registered(val quoteStatus: QuoteStatus) : RegisterDiagnosisResult

    data class Rejected(val errors: List<DiagnosisError>) : RegisterDiagnosisResult
}

/**
 * Regista o diagnóstico da avaria (D-20, passos 3a–3c). Avaria não confirmada: o ticket fecha logo, sem
 * orçamento. Confirmada: grava as linhas do orçamento e o estado que resulta delas.
 */
class RegisterDiagnosisUseCase @Inject constructor(
    private val repository: DiagnosisRepository,
) {
    operator fun invoke(appointment: Appointment, ticket: AnomalyTicket?, draft: DiagnosisDraft): RegisterDiagnosisResult {
        val errors = DiagnosisRules.validate(appointment.status, ticket, draft)
        val outcome = DiagnosisRules.outcome(draft)
        if (errors.isNotEmpty() || ticket == null || outcome == null) {
            return RegisterDiagnosisResult.Rejected(errors.ifEmpty { listOf(DiagnosisError.NOT_AWAITING) })
        }
        val confirmed = draft.confirmed == true
        repository.register(
            DiagnosisWrite(
                ticketId = ticket.id,
                appointmentId = appointment.id,
                techId = appointment.techId,
                confirmed = confirmed,
                notes = draft.notes.trim(),
                // Sem avaria não há orçamento.
                items = if (confirmed) draft.items else emptyList(),
                quoteStatus = outcome,
            ),
        )
        return RegisterDiagnosisResult.Registered(outcome)
    }
}
