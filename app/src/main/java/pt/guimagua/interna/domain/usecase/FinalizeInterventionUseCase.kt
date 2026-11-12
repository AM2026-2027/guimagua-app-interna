package pt.guimagua.interna.domain.usecase

import pt.guimagua.interna.domain.error.BusinessRuleException
import pt.guimagua.interna.domain.error.NotFoundException
import pt.guimagua.interna.domain.model.AppointmentOutcome
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.CompleteInterventionCommand
import pt.guimagua.interna.domain.repository.ServiceRepository
import pt.guimagua.interna.domain.rules.CompletionRules
import javax.inject.Inject

/**
 * Conclui a visita do técnico. Intervenção "finalizada" = checklist toda cumprida
 * e pelo menos uma leitura da água (a confirmar com a equipa).
 */
class FinalizeInterventionUseCase @Inject constructor(
    private val appointments: AppointmentRepository,
    private val services: ServiceRepository
) {
    suspend operator fun invoke(role: UserRole, command: CompleteInterventionCommand): Result<Unit> {
        val appointment = appointments.getAppointment(command.appointmentId)
            ?: return Result.failure(NotFoundException("Visita não encontrada."))
        if (appointment.assignedUserId != command.userId) {
            return Result.failure(BusinessRuleException("Esta visita não lhe está atribuída."))
        }
        val service = services.getService(appointment.serviceId)
            ?: return Result.failure(NotFoundException("Serviço da visita não encontrado."))

        val evidence = CompletionRules.Evidence(
            interventionFinalized = command.readings.isNotEmpty() &&
                command.checklistResults.isNotEmpty() &&
                command.checklistResults.values.all { it }
        )

        return when (
            val check = CompletionRules.validate(
                role, service.type, appointment, AppointmentOutcome.INTERVENTION_DONE, evidence
            )
        ) {
            is CompletionRules.Result.Blocked -> Result.failure(BusinessRuleException(check.reason))
            CompletionRules.Result.Allowed -> appointments.completeIntervention(command)
        }
    }
}
