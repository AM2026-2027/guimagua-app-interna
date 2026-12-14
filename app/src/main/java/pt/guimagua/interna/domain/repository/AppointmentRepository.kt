package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.DataError
import java.time.Instant

/** Agendamentos de um dia, com a indicação de que vieram da cache (sem ligação). */
data class DayAppointments(
    val appointments: List<Appointment>,
    val fromCache: Boolean,
)

/**
 * Agendamentos do colaborador. As escritas não esperam pela rede (RNF-TEC01): ficam na fila do Firestore,
 * o listener mostra-as logo e, se o servidor as recusar, a mudança é desfeita e chega um erro a [writeFailures].
 */
interface AppointmentRepository {
    /**
     * Agendamentos do colaborador com início em [start, endExclusive), atualizados em tempo real.
     * Termina com [pt.guimagua.interna.domain.model.DataException] quando a leitura falha.
     */
    fun observeStaffAppointments(staffId: String, start: Instant, endExclusive: Instant): Flow<DayAppointments>

    /** Um agendamento em tempo real; `null` se não existir. */
    fun observeAppointment(id: String): Flow<Appointment?>

    /** Intervenções em curso do colaborador (para não haver duas ao mesmo tempo). */
    suspend fun findInProgress(staffId: String): Result<List<Appointment>>

    /** Check-in: passa a `in_progress` e regista a hora de início. */
    fun startIntervention(id: String)

    fun setChecklistItem(id: String, task: String, done: Boolean)

    fun updateTechNotes(id: String, notes: String)

    /** Produtos gastos na intervenção (`consumables_used`). O stock só é abatido ao concluir (D-10). */
    fun setConsumablesUsed(id: String, items: List<ConsumableUsage>)

    /** Escritas recusadas pelo servidor (ex.: visita cancelada entretanto no backoffice). */
    /** Acrescenta uma foto a `photo_paths` (sem repetidos). */
    fun addPhotoPath(id: String, path: String)

    fun removePhotoPath(id: String, path: String)

    /** Caminho da assinatura do cliente no Storage (campo novo `signature_path`). */
    fun setSignaturePath(id: String, path: String)

    fun writeFailures(): Flow<DataError>
}
