package pt.guimagua.interna.domain.agenda

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pt.guimagua.interna.domain.model.AgendaVisit
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.ClientRepository
import pt.guimagua.interna.domain.repository.PoolRepository
import pt.guimagua.interna.domain.repository.ServiceRepository
import java.time.Instant
import javax.inject.Inject

/** Agenda de um dia, pronta a mostrar. */
data class DayAgenda(
    val visits: List<AgendaVisit>,
    val summary: DaySummary,
    /** Os agendamentos vieram da cache do dispositivo (sem ligação). */
    val fromCache: Boolean,
    /** Não foi possível ler piscinas, clientes ou serviços: algumas visitas aparecem sem esses dados. */
    val detailsUnavailable: Boolean,
)

/**
 * Agenda do técnico num dia (RF-TEC01): junta os agendamentos, em tempo real, com a piscina, o cliente
 * e o serviço de cada um. O backoffice não grava o nome do cliente no agendamento, por isso é lido em `clients`.
 */
class ObserveDayAgendaUseCase @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val poolRepository: PoolRepository,
    private val clientRepository: ClientRepository,
    private val serviceRepository: ServiceRepository,
) {
    operator fun invoke(staffId: String, start: Instant, endExclusive: Instant): Flow<DayAgenda> =
        appointmentRepository.observeStaffAppointments(staffId, start, endExclusive).map { snapshot ->
            // Sem data de início não há lugar na lista cronológica (a consulta por dia também os exclui).
            val appointments = snapshot.appointments.filter { it.date != null }

            val poolsResult = poolRepository.getByIds(appointments.idsOf { it.poolId })
            val poolsById = poolsResult.getOrDefault(emptyList()).associateBy { it.id }

            // O client_id do agendamento é desnormalizado; quando falta, usa-se o da piscina.
            fun clientIdOf(poolId: String, clientId: String) = clientId.ifBlank { poolsById[poolId]?.clientId.orEmpty() }
            val clientsResult = clientRepository.getByIds(appointments.idsOf { clientIdOf(it.poolId, it.clientId) })
            val clientsById = clientsResult.getOrDefault(emptyList()).associateBy { it.id }

            val servicesResult = if (appointments.isEmpty()) Result.success(emptyList()) else serviceRepository.getAll()
            val servicesById = servicesResult.getOrDefault(emptyList()).associateBy { it.id }

            val visits = appointments.map { appointment ->
                val start = requireNotNull(appointment.date)
                val pool = poolsById[appointment.poolId]
                val client = clientsById[clientIdOf(appointment.poolId, appointment.clientId)]
                val service = servicesById[appointment.serviceId]
                AgendaVisit(
                    appointmentId = appointment.id,
                    start = start,
                    end = AgendaRules.expectedEnd(start, appointment.endDate, service?.defaultDurationMin),
                    status = appointment.status,
                    serviceType = service?.type,
                    serviceName = service?.name?.takeIf { it.isNotBlank() },
                    clientName = (client?.name ?: appointment.clientName).takeIf { it.isNotBlank() },
                    clientPhone = client?.phone?.takeIf { it.isNotBlank() },
                    poolName = pool?.name?.takeIf { it.isNotBlank() },
                    poolVolumeM3 = pool?.volumeM3?.takeIf { it > 0 },
                    treatmentType = pool?.treatmentType?.takeIf { it.isNotBlank() },
                    address = pool?.localAddress?.takeIf { it.isNotBlank() },
                    notes = appointment.notes.trim(),
                )
            }.let(AgendaRules::chronological)

            DayAgenda(
                visits = visits,
                summary = AgendaRules.summarize(visits),
                fromCache = snapshot.fromCache,
                detailsUnavailable = poolsResult.isFailure || clientsResult.isFailure || servicesResult.isFailure,
            )
        }

    private inline fun <T> List<T>.idsOf(selector: (T) -> String): Set<String> =
        mapNotNull { selector(it).takeIf(String::isNotBlank) }.toSet()
}
