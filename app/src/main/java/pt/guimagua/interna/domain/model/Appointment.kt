package pt.guimagua.interna.domain.model

import java.time.Instant

/** Agendamento ou intervenção (`appointments`). */
data class Appointment(
    val id: String,
    val poolId: String,
    val clientId: String,
    val techId: String,
    val serviceId: String,
    /** Início previsto. */
    val date: Instant?,
    /** Fim previsto; quando falta, usa-se `date + services.default_duration_min`. */
    val endDate: Instant?,
    val checkinTimestamp: Instant?,
    /** `null` quando o valor guardado não é um estado conhecido. */
    val status: AppointmentStatus?,
    val checklistResults: Map<String, Boolean>,
    val notes: String,
    val anomalyReported: Boolean,
    /** Caminhos no Storage (D-09), não URLs. */
    val photoPaths: List<String>,
    val reportPdfPath: String?,
    val consumablesUsed: List<ConsumableUsage>,
    val ticketId: String?,
    val clientName: String,
    val techName: String,
    /** Notas do técnico para o relatório. O `notes` é do backoffice (notas do agendamento). */
    val techNotes: String,
    /** Campo novo (finalizacao-evidencias): caminho da assinatura do cliente no Storage. */
    val signaturePath: String? = null,
    /** Campo novo (finalizacao-evidencias): hora em que a intervenção foi concluída. */
    val checkoutTimestamp: Instant? = null,
)

/** Quantidade de um consumível gasta na intervenção (`appointments.consumables_used`). */
data class ConsumableUsage(
    val consumableId: String,
    val quantityUsed: Double,
)
