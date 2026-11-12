package pt.guimagua.interna.domain.usecase

import pt.guimagua.interna.domain.error.BusinessRuleException
import pt.guimagua.interna.domain.error.NotFoundException
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.repository.AppointmentRepository
import javax.inject.Inject

/** Check-in partilhado por técnicos e comerciais: scheduled -> in_progress. */
class CheckInUseCase @Inject constructor(
    private val appointments: AppointmentRepository
) {
    suspend operator fun invoke(appointmentId: String, userId: String): Result<Unit> {
        val appointment = appointments.getAppointment(appointmentId)
            ?: return Result.failure(NotFoundException("Visita não encontrada."))

        if (appointment.assignedUserId != userId) {
            return Result.failure(BusinessRuleException("Esta visita não lhe está atribuída."))
        }
        if (appointment.status != AppointmentStatus.SCHEDULED) {
            return Result.failure(BusinessRuleException("Só é possível fazer check-in em visitas agendadas."))
        }
        return appointments.checkIn(appointmentId, userId)
    }
}
