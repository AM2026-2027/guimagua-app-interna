package pt.guimagua.interna.domain.intervention

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.Client
import pt.guimagua.interna.domain.model.Pool
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.ClientRepository
import pt.guimagua.interna.domain.repository.PoolRepository
import pt.guimagua.interna.domain.repository.ServiceRepository
import javax.inject.Inject

/** Intervenção pronta a mostrar: o agendamento com a piscina, o cliente, o serviço e a checklist. */
data class InterventionDetails(
    val appointment: Appointment,
    val pool: Pool?,
    val client: Client?,
    val service: Service?,
    val checklist: List<ChecklistItem>,
    /** Não foi possível ler a piscina, o cliente ou o serviço. */
    val detailsUnavailable: Boolean,
)

/** Intervenção em tempo real. Emite `null` quando o agendamento não existe (ex.: apagado). */
class ObserveInterventionUseCase @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val poolRepository: PoolRepository,
    private val clientRepository: ClientRepository,
    private val serviceRepository: ServiceRepository,
) {
    operator fun invoke(appointmentId: String): Flow<InterventionDetails?> =
        appointmentRepository.observeAppointment(appointmentId).map { appointment ->
            if (appointment == null) return@map null

            // As três leituras vêm normalmente das caches em memória (já lidas pela agenda).
            val poolResult = poolRepository.getByIds(setOfNotBlank(appointment.poolId))
            val pool = poolResult.getOrNull()?.firstOrNull()
            val clientId = appointment.clientId.ifBlank { pool?.clientId.orEmpty() }
            val clientResult = clientRepository.getByIds(setOfNotBlank(clientId))
            val servicesResult = serviceRepository.getAll()
            val service = servicesResult.getOrNull()?.firstOrNull { it.id == appointment.serviceId }

            InterventionDetails(
                appointment = appointment,
                pool = pool,
                client = clientResult.getOrNull()?.firstOrNull(),
                service = service,
                checklist = InterventionRules.checklist(service?.checklistTemplate.orEmpty(), appointment.checklistResults),
                detailsUnavailable = poolResult.isFailure || clientResult.isFailure || servicesResult.isFailure,
            )
        }

    private fun setOfNotBlank(id: String): Set<String> = if (id.isBlank()) emptySet() else setOf(id)
}
