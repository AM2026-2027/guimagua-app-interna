package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.AppointmentStatus
import java.time.Instant

/** O que o técnico preencheu no painel "Reportar anomalia". */
data class AnomalyDraft(
    val equipment: Equipment?,
    val description: String,
    val priority: AnomalyPriority = AnomalyPriority.NORMAL,
    /** Fotos tiradas com a câmara, ainda neste dispositivo. */
    val photoLocalPaths: List<String> = emptyList(),
)

enum class AnomalyError {
    NOT_IN_PROGRESS,
    LIMIT_REACHED,
    EQUIPMENT_MISSING,
    DESCRIPTION_TOO_SHORT,
    DESCRIPTION_TOO_LONG,
    TOO_MANY_PHOTOS,
}

/**
 * Regras do reporte de anomalias (RF-TEC04, D-20): validação, agrupamento num só ticket por piscina,
 * texto do resumo e prioridade do ticket.
 */
object AnomalyRules {
    /** Igual à validação dos pedidos do backoffice (`ticketValidation.js`). */
    const val MIN_DESCRIPTION = 10
    const val MAX_DESCRIPTION = 1000
    const val MAX_PHOTOS = 3

    /** Por visita, para não encher o ticket por engano. */
    const val MAX_PER_VISIT = 5

    fun folder(ticketId: String): String = "tickets/$ticketId"

    /** `tickets/{id}/anomaly_<epoch>.jpg` (D-09, D-20). */
    fun photoPath(ticketId: String, epochMillis: Long): String = "${folder(ticketId)}/anomaly_$epochMillis.jpg"

    /**
     * O ticket ainda recebe avarias enquanto espera pelo diagnóstico e não foi respondido.
     * Sem `quote_status` (tickets antigos) conta como `awaiting_diagnosis`; um valor desconhecido não.
     */
    fun acceptsAnomalies(ticket: AnomalyTicket): Boolean {
        val awaiting = ticket.quoteStatus == QuoteStatus.AWAITING_DIAGNOSIS ||
            (ticket.quoteStatus == null && ticket.rawQuoteStatus == null)
        return awaiting && ticket.status != TicketStatus.RESPONDED
    }

    /** Ticket aberto da piscina: o mais antigo que ainda aceita avarias. */
    fun openTicket(tickets: List<AnomalyTicket>): AnomalyTicket? =
        tickets.filter(::acceptsAnomalies).minByOrNull { it.createdAt ?: Instant.MAX }

    fun reportedInVisit(ticket: AnomalyTicket?, appointmentId: String): Int =
        ticket?.anomalies?.count { it.reporterRole == ReporterRole.TECHNICIAN && it.appointmentId == appointmentId } ?: 0

    fun validate(
        draft: AnomalyDraft,
        status: AppointmentStatus?,
        reportedInVisit: Int,
    ): Set<AnomalyError> = buildSet {
        if (status != AppointmentStatus.IN_PROGRESS) add(AnomalyError.NOT_IN_PROGRESS)
        if (reportedInVisit >= MAX_PER_VISIT) add(AnomalyError.LIMIT_REACHED)
        if (draft.equipment == null) add(AnomalyError.EQUIPMENT_MISSING)
        val length = draft.description.trim().length
        if (length < MIN_DESCRIPTION) add(AnomalyError.DESCRIPTION_TOO_SHORT)
        if (length > MAX_DESCRIPTION) add(AnomalyError.DESCRIPTION_TOO_LONG)
        if (draft.photoLocalPaths.size > MAX_PHOTOS) add(AnomalyError.TOO_MANY_PHOTOS)
    }

    /**
     * Pedido antigo, sem `anomalies` (criado antes do agrupamento): o texto passa a ser a primeira avaria,
     * para não se perder quando o resumo for reescrito.
     */
    fun legacyAnomaly(ticket: AnomalyTicket): Anomaly? {
        if (ticket.anomalies.isNotEmpty() || ticket.description.isBlank()) return null
        return Anomaly(
            equipment = null,
            description = ticket.description.trim(),
            priority = ticket.priority ?: AnomalyPriority.NORMAL,
            reportedBy = null,
            reporterRole = ReporterRole.CLIENT,
            appointmentId = null,
            photoPaths = emptyList(),
            reportedAt = ticket.createdAt,
        )
    }

    /** Avarias como o técnico as vê: as guardadas ou, num pedido antigo, o texto do pedido. */
    fun visibleAnomalies(ticket: AnomalyTicket): List<Anomaly> = ticket.anomalies.ifEmpty { listOfNotNull(legacyAnomaly(ticket)) }

    /** Resumo para `tickets.description`: uma linha por avaria ("Equipamento: descrição"). */
    fun summary(anomalies: List<Anomaly>): String = anomalies.joinToString("\n") { anomaly ->
        val text = anomaly.description.trim()
        anomaly.equipment?.let { "${it.summaryLabel}: $text" } ?: text
    }

    /** A prioridade do ticket é a mais alta das avarias. */
    fun highestPriority(anomalies: List<Anomaly>): AnomalyPriority =
        anomalies.maxOfOrNull { it.priority } ?: AnomalyPriority.NORMAL

    /** Epochs distintos para as fotos tiradas no mesmo envio. */
    fun photoEpochs(nowMillis: Long, count: Int): List<Long> = List(count) { index -> nowMillis + index }
}
