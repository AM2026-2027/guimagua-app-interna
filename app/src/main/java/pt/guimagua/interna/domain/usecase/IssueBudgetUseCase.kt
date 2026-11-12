package pt.guimagua.interna.domain.usecase

import pt.guimagua.interna.domain.error.BusinessRuleException
import pt.guimagua.interna.domain.error.NotFoundException
import pt.guimagua.interna.domain.model.AppointmentOutcome
import pt.guimagua.interna.domain.model.BudgetStatus
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.IssueBudgetCommand
import pt.guimagua.interna.domain.repository.ServiceRepository
import pt.guimagua.interna.domain.rules.CompletionRules
import javax.inject.Inject

/** Emite o orçamento e conclui a visita comercial no mesmo passo atómico. */
class IssueBudgetUseCase @Inject constructor(
    private val appointments: AppointmentRepository,
    private val services: ServiceRepository
) {
    suspend operator fun invoke(role: UserRole, command: IssueBudgetCommand): Result<Unit> {
        val appointment = appointments.getAppointment(command.appointmentId)
            ?: return Result.failure(NotFoundException("Visita não encontrada."))
        if (appointment.assignedUserId != command.userId) {
            return Result.failure(BusinessRuleException("Esta visita não lhe está atribuída."))
        }
        val budget = command.budget
        if (budget.appointmentId != command.appointmentId) {
            return Result.failure(BusinessRuleException("O orçamento não pertence a esta visita."))
        }
        val service = services.getService(appointment.serviceId)
            ?: return Result.failure(NotFoundException("Serviço da visita não encontrado."))

        val evidence = CompletionRules.Evidence(
            budgetIssued = budget.status == BudgetStatus.ISSUED &&
                budget.items.isNotEmpty() && budget.total > 0.0
        )

        return when (
            val check = CompletionRules.validate(
                role, service.type, appointment, AppointmentOutcome.BUDGET_ISSUED, evidence
            )
        ) {
            is CompletionRules.Result.Blocked -> Result.failure(BusinessRuleException(check.reason))
            CompletionRules.Result.Allowed -> appointments.completeWithBudget(command)
        }
    }
}
