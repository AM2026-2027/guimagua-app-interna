package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.repository.AnomalyPhoto
import pt.guimagua.interna.domain.repository.AnomalyReportWrite
import pt.guimagua.interna.domain.repository.AnomalyRepository
import java.time.Instant
import javax.inject.Inject

sealed interface ReportAnomalyResult {
    data class Reported(val ticketId: String, val createdTicket: Boolean) : ReportAnomalyResult

    data class Rejected(val errors: Set<AnomalyError>) : ReportAnomalyResult
}

/**
 * Reporta uma avaria (RF-TEC04, D-20). Se a piscina já tiver um ticket de avaria à espera de diagnóstico,
 * a avaria junta-se a esse ticket; senão, cria-se um. O backoffice recebe tudo num só ticket.
 */
class ReportAnomalyUseCase @Inject constructor(
    private val repository: AnomalyRepository,
) {
    operator fun invoke(
        appointment: Appointment,
        openTicket: AnomalyTicket?,
        draft: AnomalyDraft,
        now: Instant,
    ): ReportAnomalyResult {
        val target = openTicket?.takeIf(AnomalyRules::acceptsAnomalies)
        val errors = AnomalyRules.validate(draft, appointment.status, AnomalyRules.reportedInVisit(target, appointment.id))
        val equipment = draft.equipment
        if (errors.isNotEmpty() || equipment == null) return ReportAnomalyResult.Rejected(errors)

        val ticketId = target?.id ?: repository.newTicketId()
        val photos = draft.photoLocalPaths.zip(AnomalyRules.photoEpochs(now.toEpochMilli(), draft.photoLocalPaths.size)) { local, epoch ->
            AnomalyPhoto(localPath = local, storagePath = AnomalyRules.photoPath(ticketId, epoch))
        }
        val anomaly = Anomaly(
            equipment = equipment,
            description = draft.description.trim(),
            priority = draft.priority,
            reportedBy = appointment.techId,
            reporterRole = ReporterRole.TECHNICIAN,
            appointmentId = appointment.id,
            photoPaths = photos.map { it.storagePath },
            reportedAt = now,
        )
        val newAnomalies = listOfNotNull(target?.let(AnomalyRules::legacyAnomaly), anomaly)
        val all = target?.anomalies.orEmpty() + newAnomalies
        repository.report(
            AnomalyReportWrite(
                ticketId = ticketId,
                createsTicket = target == null,
                appointmentId = appointment.id,
                clientId = target?.clientId ?: appointment.clientId,
                poolId = target?.poolId ?: appointment.poolId,
                techId = appointment.techId,
                newAnomalies = newAnomalies,
                description = AnomalyRules.summary(all),
                priority = AnomalyRules.highestPriority(all),
                photos = photos,
            ),
        )
        return ReportAnomalyResult.Reported(ticketId, createdTicket = target == null)
    }
}
