package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.toDataError
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.ClientRepository
import java.time.LocalDate
import javax.inject.Inject

sealed interface StartResult {
    data object Started : StartResult

    /** [otherClientName] identifica a intervenção já em curso, quando é esse o motivo. */
    data class Blocked(val blocker: StartBlocker, val otherClientName: String? = null) : StartResult

    data class Failed(val error: DataError) : StartResult
}

/**
 * Check-in (RF-TEC01): a visita passa a `in_progress` com a hora de início. Só no dia da visita e sem
 * outra intervenção em curso. A escrita não espera pela rede; as regras do Firestore recusam-na se a visita
 * tiver sido cancelada entretanto, e o listener repõe o estado.
 */
class StartInterventionUseCase @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val clientRepository: ClientRepository,
) {
    suspend operator fun invoke(appointment: Appointment, visitDay: LocalDate, today: LocalDate): StartResult {
        InterventionRules.startBlocker(appointment.status, visitDay, today, otherInProgress = false)
            ?.let { return StartResult.Blocked(it) }

        // Sem rede, a consulta responde com a cache do dispositivo.
        val inProgress = appointmentRepository.findInProgress(appointment.techId)
            .getOrElse { return StartResult.Failed(it.toDataError()) }
            .filter { it.id != appointment.id }
        if (inProgress.isNotEmpty()) {
            val other = inProgress.first()
            val name = other.clientName.ifBlank {
                clientRepository.getByIds(setOf(other.clientId).filter(String::isNotBlank).toSet())
                    .getOrNull()?.firstOrNull()?.name.orEmpty()
            }
            return StartResult.Blocked(StartBlocker.ANOTHER_IN_PROGRESS, name.takeIf(String::isNotBlank))
        }

        appointmentRepository.startIntervention(appointment.id)
        return StartResult.Started
    }
}
