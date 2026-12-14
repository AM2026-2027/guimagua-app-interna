package pt.guimagua.interna.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import pt.guimagua.interna.data.firestore.AppointmentDto
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.runCatchingData
import pt.guimagua.interna.data.firestore.toDataException
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.DayAppointments
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreAppointmentRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : AppointmentRepository {

    private val appointments get() = firestore.collection(FirestoreCollections.APPOINTMENTS)
    private val failures = MutableSharedFlow<DataError>(extraBufferCapacity = 8)

    /**
     * Consulta sempre filtrada pelo colaborador e pelo dia (quotas gratuitas, D-14).
     * Precisa do índice composto `appointments (tech_id ↑, date ↑)`.
     */
    override fun observeStaffAppointments(staffId: String, start: Instant, endExclusive: Instant): Flow<DayAppointments> =
        callbackFlow {
            val registration = appointments
                .whereEqualTo(TECH_ID, staffId)
                .whereGreaterThanOrEqualTo(DATE, Timestamp(start))
                .whereLessThan(DATE, Timestamp(endExclusive))
                .orderBy(DATE)
                .limit(MAX_PER_DAY)
                // Inclui as mudanças de metadados para saber quando os dados passam da cache para o servidor.
                .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        close(error.toDataException())
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    val items = snapshot.documents.mapNotNull { it.toObjectOrNull<AppointmentDto>()?.toDomain() }
                    trySend(DayAppointments(items, fromCache = snapshot.metadata.isFromCache))
                }
            awaitClose { registration.remove() }
        }

    override fun observeAppointment(id: String): Flow<Appointment?> = callbackFlow {
        val registration = appointments.document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error.toDataException())
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            trySend(if (snapshot.exists()) snapshot.toObjectOrNull<AppointmentDto>()?.toDomain() else null)
        }
        awaitClose { registration.remove() }
    }

    // Igualdade em dois campos: o Firestore junta os índices simples, não precisa de índice composto.
    override suspend fun findInProgress(staffId: String): Result<List<Appointment>> = runCatchingData {
        appointments
            .whereEqualTo(TECH_ID, staffId)
            .whereEqualTo(STATUS, AppointmentStatus.IN_PROGRESS.firestoreValue)
            .limit(MAX_IN_PROGRESS)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObjectOrNull<AppointmentDto>()?.toDomain() }
    }

    override fun startIntervention(id: String) {
        appointments.document(id).update(
            mapOf(
                STATUS to AppointmentStatus.IN_PROGRESS.firestoreValue,
                CHECKIN_TIMESTAMP to FieldValue.serverTimestamp(),
                UPDATED_AT to FieldValue.serverTimestamp(),
            ),
        ).reportFailures()
    }

    // FieldPath.of trata a tarefa como um único nome, mesmo com pontos ou acentos no texto.
    override fun setChecklistItem(id: String, task: String, done: Boolean) {
        appointments.document(id).update(
            FieldPath.of(CHECKLIST_RESULTS, task),
            done,
            FieldPath.of(UPDATED_AT),
            FieldValue.serverTimestamp(),
        ).reportFailures()
    }

    override fun updateTechNotes(id: String, notes: String) {
        appointments.document(id).update(
            mapOf(TECH_NOTES to notes, UPDATED_AT to FieldValue.serverTimestamp()),
        ).reportFailures()
    }

    // Grava a lista inteira: é um rascunho editado no painel e guardado de uma vez.
    override fun setConsumablesUsed(id: String, items: List<ConsumableUsage>) {
        val value = items.map { usage ->
            mapOf(
                CONSUMABLE_ID to usage.consumableId,
                // Quantidades inteiras ficam como inteiros no Firestore (o stock físico é Integer, D-10).
                QUANTITY_USED to usage.quantityUsed.let { if (it % 1.0 == 0.0) it.toLong() else it },
            )
        }
        appointments.document(id).update(
            mapOf(CONSUMABLES_USED to value, UPDATED_AT to FieldValue.serverTimestamp()),
        ).reportFailures()
    }

    // arrayUnion não repete caminhos: substituir a foto "Antes" (mesmo caminho) não cria um segundo elemento.
    override fun addPhotoPath(id: String, path: String) {
        appointments.document(id).update(
            mapOf(PHOTO_PATHS to FieldValue.arrayUnion(path), UPDATED_AT to FieldValue.serverTimestamp()),
        ).reportFailures()
    }

    override fun removePhotoPath(id: String, path: String) {
        appointments.document(id).update(
            mapOf(PHOTO_PATHS to FieldValue.arrayRemove(path), UPDATED_AT to FieldValue.serverTimestamp()),
        ).reportFailures()
    }

    override fun setSignaturePath(id: String, path: String) {
        appointments.document(id).update(
            mapOf(SIGNATURE_PATH to path, UPDATED_AT to FieldValue.serverTimestamp()),
        ).reportFailures()
    }

    override fun writeFailures(): Flow<DataError> = failures.asSharedFlow()

    /** Não espera pela rede (RNF-TEC01); só avisa quando o servidor recusa a escrita. */
    private fun Task<Void>.reportFailures() {
        addOnFailureListener { error -> failures.tryEmit(error.toDataException().error) }
    }

    private companion object {
        const val TECH_ID = "tech_id"
        const val DATE = "date"
        const val STATUS = "status"
        const val CHECKIN_TIMESTAMP = "checkin_timestamp"
        const val CHECKLIST_RESULTS = "checklist_results"
        const val TECH_NOTES = "tech_notes"
        const val CONSUMABLES_USED = "consumables_used"
        const val CONSUMABLE_ID = "consumable_id"
        const val QUANTITY_USED = "quantity_used"
        const val PHOTO_PATHS = "photo_paths"
        const val SIGNATURE_PATH = "signature_path"
        const val UPDATED_AT = "updated_at"

        /** Um dia de trabalho (08:00–19:00) nunca chega perto disto; é só um limite de segurança. */
        const val MAX_PER_DAY = 50L
        const val MAX_IN_PROGRESS = 5L
    }
}
