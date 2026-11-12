package pt.guimagua.interna.domain.model

import java.time.Instant

enum class AppointmentStatus(val value: String) {
    SCHEDULED("scheduled"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromValue(value: String?): AppointmentStatus? = entries.firstOrNull { it.value == value }
    }
}

/** Porque foi a visita concluída (campo novo appointments.outcome). */
enum class AppointmentOutcome(val value: String) {
    INTERVENTION_DONE("intervention_done"),
    BUDGET_ISSUED("budget_issued"),
    CLIENT_DECLINED("client_declined");

    companion object {
        fun fromValue(value: String?): AppointmentOutcome? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Visita agendada pelo backoffice. Modelo de domínio puro (sem Firebase).
 * assignedUserId é o utilizador atribuído, técnico ou comercial.
 */
data class Appointment(
    val id: String,
    val poolId: String,
    val assignedUserId: String,
    val serviceId: String,
    val clientId: String,
    val clientName: String?,
    val techName: String?,
    val ticketId: String?,
    val date: Instant,
    val endDate: Instant?,
    val status: AppointmentStatus,
    val checkinAt: Instant?,
    val checklistResults: Map<String, Boolean>,
    val notes: String,
    val anomalyReported: Boolean,
    /** Caminhos no Storage (nunca URLs). */
    val photoPaths: List<String>,
    val reportPdfPath: String?,
    val consumablesUsed: List<ConsumableUsed>,
    val checkoutAt: Instant?,
    val outcome: AppointmentOutcome?,
    val completedBy: String?,
    val declineReason: String?,
    val budgetId: String?,
    val survey: SiteSurvey?
)
