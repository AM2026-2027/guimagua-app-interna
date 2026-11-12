package pt.guimagua.interna.domain.rules

import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.AppointmentOutcome
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.domain.model.UserRole

/**
 * Regras para concluir (check-out) uma visita agendada pelo backoffice.
 * A conclusão só é possível com uma destas saídas:
 *  - TECHNICIAN -> INTERVENTION_DONE (intervenção finalizada)
 *  - COMMERCIAL -> BUDGET_ISSUED     (orçamento emitido)
 *  - COMMERCIAL -> CLIENT_DECLINED   (vistoria submetida + motivo obrigatório)
 *
 * Funções puras, sem Android nem Firebase: testáveis com testes unitários JVM.
 * As Firestore Rules devem repetir esta validação (o backoffice partilha a base de dados).
 */
object CompletionRules {

    sealed interface Result {
        object Allowed : Result
        data class Blocked(val reason: String) : Result
    }

    /** Evidências que justificam o fecho, calculadas pelos casos de uso. */
    data class Evidence(
        val interventionFinalized: Boolean = false,
        val budgetIssued: Boolean = false,
        val surveySubmitted: Boolean = false,
        val declineReason: String? = null
    )

    fun validate(
        role: UserRole,
        serviceType: ServiceType,
        appointment: Appointment,
        outcome: AppointmentOutcome,
        evidence: Evidence
    ): Result {
        if (appointment.status != AppointmentStatus.IN_PROGRESS) {
            return Result.Blocked("Faça check-in antes de concluir a visita.")
        }

        return when (outcome) {
            AppointmentOutcome.INTERVENTION_DONE -> when {
                role != UserRole.TECHNICIAN ->
                    Result.Blocked("Só o técnico pode concluir por intervenção.")
                serviceType == ServiceType.COMMERCIAL_SURVEY ->
                    Result.Blocked("Uma vistoria comercial não se conclui por intervenção.")
                !evidence.interventionFinalized ->
                    Result.Blocked("Finalize a intervenção para concluir a visita.")
                else -> Result.Allowed
            }

            AppointmentOutcome.BUDGET_ISSUED -> when {
                role != UserRole.COMMERCIAL ->
                    Result.Blocked("Só o comercial pode concluir com orçamento.")
                !evidence.budgetIssued ->
                    Result.Blocked("Emita o orçamento para concluir a visita.")
                else -> Result.Allowed
            }

            AppointmentOutcome.CLIENT_DECLINED -> when {
                role != UserRole.COMMERCIAL ->
                    Result.Blocked("Só o comercial pode registar a desistência do cliente.")
                !evidence.surveySubmitted ->
                    Result.Blocked("Submeta a vistoria antes de registar a desistência.")
                evidence.declineReason.isNullOrBlank() ->
                    Result.Blocked("Indique o motivo da desistência.")
                else -> Result.Allowed
            }
        }
    }
}
