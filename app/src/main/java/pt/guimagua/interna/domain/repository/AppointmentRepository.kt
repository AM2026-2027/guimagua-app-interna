package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.Budget
import pt.guimagua.interna.domain.model.ConsumableUsed
import pt.guimagua.interna.domain.model.PoolReading
import pt.guimagua.interna.domain.model.SiteSurvey
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Dados para concluir uma visita por intervenção finalizada. */
data class CompleteInterventionCommand(
    val appointmentId: String,
    val userId: String,
    val checklistResults: Map<String, Boolean>,
    val notes: String,
    val anomalyReported: Boolean,
    val photoPaths: List<String>,
    val reportPdfPath: String?,
    val consumablesUsed: List<ConsumableUsed>,
    val readings: List<PoolReading>
)

/** Dados para concluir uma visita com orçamento emitido. */
data class IssueBudgetCommand(
    val appointmentId: String,
    val userId: String,
    val budget: Budget
)

/** Dados para concluir uma visita comercial por desistência do cliente. */
data class DeclineCommand(
    val appointmentId: String,
    val userId: String,
    val reason: String
)

/**
 * Os métodos "complete*" são unidades de trabalho atómicas: a implementação grava tudo
 * num único WriteBatch (ou nada). O domínio não sabe como, só exige a atomicidade.
 */
interface AppointmentRepository {

    /** Visitas atribuídas ao utilizador num intervalo (where tech_id + date). Cancelar o Flow limpa o listener. */
    fun observeAppointments(userId: String, from: Instant, to: Instant): Flow<List<Appointment>>

    suspend fun getAppointment(id: String): Appointment?

    /** scheduled -> in_progress, com checkin_timestamp do servidor. */
    suspend fun checkIn(appointmentId: String, userId: String): Result<Unit>

    /** Guarda a vistoria e os caminhos das fotos, sem concluir a visita. */
    suspend fun saveSurvey(appointmentId: String, survey: SiteSurvey, photoPaths: List<String>): Result<Unit>

    /**
     * Atómico: visita -> completed (outcome = intervention_done), grava as leituras em pool_readings
     * e desconta consumables.stock_quantity com increment(-quantity_used).
     */
    suspend fun completeIntervention(command: CompleteInterventionCommand): Result<Unit>

    /** Atómico: cria o orçamento (issued) e conclui a visita (outcome = budget_issued, budget_id). */
    suspend fun completeWithBudget(command: IssueBudgetCommand): Result<Unit>

    /** Atómico: conclui a visita (outcome = client_declined, decline_reason). */
    suspend fun completeAsClientDeclined(command: DeclineCommand): Result<Unit>
}
