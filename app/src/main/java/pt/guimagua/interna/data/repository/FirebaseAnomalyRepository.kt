package pt.guimagua.interna.data.repository

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.toDataException
import pt.guimagua.interna.data.media.DeviceLocation
import pt.guimagua.interna.data.media.EvidenceFiles
import pt.guimagua.interna.data.media.PhotoCompressor
import pt.guimagua.interna.data.storage.toStorageError
import pt.guimagua.interna.domain.intervention.Anomaly
import pt.guimagua.interna.domain.intervention.AnomalyPriority
import pt.guimagua.interna.domain.intervention.AnomalyRules
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.Equipment
import pt.guimagua.interna.domain.intervention.QuoteStatus
import pt.guimagua.interna.domain.intervention.ReporterRole
import pt.guimagua.interna.domain.intervention.TicketStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.DataException
import pt.guimagua.interna.domain.repository.AnomalyPhoto
import pt.guimagua.interna.domain.repository.AnomalyReportWrite
import pt.guimagua.interna.domain.repository.AnomalyRepository
import pt.guimagua.interna.domain.repository.EvidenceUpload
import pt.guimagua.interna.domain.repository.UploadPhase
import java.io.File
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Tickets de avaria e fotografias das avarias (RF-TEC04, D-20).
 *
 * O reporte é uma `WriteBatch` (ticket + `appointments.anomaly_reported`): não lê nada, por isso funciona
 * offline e segue quando a rede voltar. Os caminhos das fotos entram logo no ticket; os ficheiros são
 * enviados à parte, num âmbito da aplicação, e um envio falhado pode ser repetido ("Tentar de novo").
 */
@Singleton
class FirebaseAnomalyRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
    private val files: EvidenceFiles,
    private val compressor: PhotoCompressor,
    private val location: DeviceLocation,
) : AnomalyRepository {

    private val tickets get() = firestore.collection(FirestoreCollections.TICKETS)
    private val failures = MutableSharedFlow<DataError>(extraBufferCapacity = 4)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val state = MutableStateFlow<Map<String, EvidenceUpload>>(emptyMap())
    private val pending = ConcurrentHashMap<String, AnomalyPhoto>()
    private val jobs = ConcurrentHashMap<String, Job>()

    // Só igualdades: o Firestore serve a consulta sem índice composto.
    override fun observeAwaitingDiagnosis(poolId: String): Flow<List<AnomalyTicket>> = callbackFlow {
        val registration = tickets
            .whereEqualTo(POOL_ID, poolId)
            .whereEqualTo(CATEGORY, BREAKDOWN)
            .whereEqualTo(QUOTE_STATUS, QuoteStatus.AWAITING_DIAGNOSIS.firestoreValue)
            .limit(MAX_OPEN)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error.toDataException())
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                trySend(snapshot.documents.mapNotNull { it.toTicket() })
            }
        awaitClose { registration.remove() }
    }

    override fun newTicketId(): String = tickets.document().id

    override fun report(write: AnomalyReportWrite) {
        val batch = firestore.batch()
        val now = FieldValue.serverTimestamp()
        val ticket = tickets.document(write.ticketId)
        val newAnomalies = write.newAnomalies.map { it.toFirestore() }
        val photoPaths = write.photos.map { it.storagePath }

        if (write.createsTicket) {
            batch.set(
                ticket,
                mapOf(
                    "client_id" to write.clientId,
                    POOL_ID to write.poolId,
                    CATEGORY to BREAKDOWN,
                    "status" to TicketStatus.PENDING.firestoreValue,
                    QUOTE_STATUS to QuoteStatus.AWAITING_DIAGNOSIS.firestoreValue,
                    PRIORITY to write.priority.firestoreValue,
                    DESCRIPTION to write.description,
                    PHOTO_PATHS to photoPaths,
                    ANOMALIES to newAnomalies,
                    // Campos novos da D-20: a visita onde o ticket nasceu e o técnico que o criou.
                    "source_appointment_id" to write.appointmentId,
                    "reported_by" to write.techId,
                    "created_at" to now,
                    UPDATED_AT to now,
                ),
            )
        } else {
            val updates = mutableMapOf<String, Any>(
                ANOMALIES to FieldValue.arrayUnion(*newAnomalies.toTypedArray()),
                DESCRIPTION to write.description,
                PRIORITY to write.priority.firestoreValue,
                UPDATED_AT to now,
            )
            if (photoPaths.isNotEmpty()) updates[PHOTO_PATHS] = FieldValue.arrayUnion(*photoPaths.toTypedArray())
            batch.update(ticket, updates)
        }

        batch.update(
            firestore.collection(FirestoreCollections.APPOINTMENTS).document(write.appointmentId),
            mapOf("anomaly_reported" to true, UPDATED_AT to now),
        )
        batch.commit().addOnFailureListener { error -> failures.tryEmit(error.toDataException().error) }

        write.photos.forEach(::startUpload)
    }

    override fun writeFailures(): Flow<DataError> = failures.asSharedFlow()

    override fun uploads(ticketId: String): Flow<List<EvidenceUpload>> {
        val prefix = AnomalyRules.folder(ticketId) + "/"
        return state.map { uploads -> uploads.values.filter { it.storagePath.startsWith(prefix) } }
    }

    override fun retry(storagePath: String) {
        pending[storagePath]?.let(::startUpload)
    }

    // Enquanto a foto não é enviada, a miniatura vem do ficheiro tirado pela câmara.
    override fun localPreview(storagePath: String): String? =
        files.preview(storagePath).takeIf { it.exists() && it.length() > 0 }?.path
            ?: pending[storagePath]?.localPath?.takeIf { File(it).exists() }

    override suspend fun download(storagePath: String): Result<String> = withContext(Dispatchers.IO) {
        val target = files.preview(storagePath)
        val partial = File(target.path + ".part")
        try {
            storage.reference.child(storagePath).getFile(partial).await()
            target.delete()
            partial.renameTo(target)
            Result.success(target.path)
        } catch (error: CancellationException) {
            partial.delete()
            throw error
        } catch (error: Throwable) {
            partial.delete()
            Result.failure(DataException(error.toStorageError(), error))
        }
    }

    private fun startUpload(photo: AnomalyPhoto) {
        val path = photo.storagePath
        pending[path] = photo
        jobs.remove(path)?.cancel()
        state.update { it + (path to EvidenceUpload(path, UploadPhase.UPLOADING)) }
        jobs[path] = scope.launch {
            try {
                upload(photo)
                pending.remove(path, photo)
                state.update { it - path }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.update { it + (path to EvidenceUpload(path, UploadPhase.FAILED, error.toStorageError())) }
            }
        }
    }

    private suspend fun upload(photo: AnomalyPhoto) {
        // Comprime numa cópia temporária (≤ 1,5 MB, RNF-COM01); a original só se apaga depois do envio.
        val preview = files.preview(photo.storagePath)
        val prepared = File(preview.path + ".tmp")
        compressor.compress(File(photo.localPath), prepared, location.current())
        val metadata = StorageMetadata.Builder().setContentType(JPEG).build()
        storage.reference.child(photo.storagePath).putFile(Uri.fromFile(prepared), metadata).await()
        preview.delete()
        prepared.renameTo(preview)
        File(photo.localPath).delete()
    }

    private fun Anomaly.toFirestore(): Map<String, Any?> = mapOf(
        "equipment" to equipment?.firestoreValue,
        "description" to description,
        "priority" to priority.firestoreValue,
        "reported_by" to reportedBy,
        "reported_by_role" to reporterRole?.firestoreValue,
        "appointment_id" to appointmentId,
        "photo_paths" to photoPaths,
        // Hora do dispositivo: o serverTimestamp não é aceite dentro de uma lista.
        "reported_at" to reportedAt?.let { Timestamp(Date.from(it)) },
    )

    /** Mapeamento manual: `anomalies` é uma lista de mapas e os tickets antigos não a têm. */
    private fun DocumentSnapshot.toTicket(): AnomalyTicket? = runCatching {
        val rawQuoteStatus = getString(QUOTE_STATUS)
        AnomalyTicket(
            id = id,
            clientId = getString("client_id").orEmpty(),
            poolId = getString(POOL_ID).orEmpty(),
            status = TicketStatus.fromFirestore(getString("status")),
            quoteStatus = QuoteStatus.fromFirestore(rawQuoteStatus),
            rawQuoteStatus = rawQuoteStatus,
            priority = AnomalyPriority.fromFirestore(getString(PRIORITY)),
            description = getString(DESCRIPTION).orEmpty(),
            anomalies = (get(ANOMALIES) as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toAnomaly() },
            photoPaths = (get(PHOTO_PATHS) as? List<*>).orEmpty().filterIsInstance<String>(),
            createdAt = getTimestamp("created_at")?.toDate()?.toInstant(),
        )
    }.getOrNull()

    private fun Map<*, *>.toAnomaly(): Anomaly? {
        val description = (this["description"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return Anomaly(
            equipment = Equipment.fromFirestore(this["equipment"] as? String),
            description = description,
            priority = AnomalyPriority.fromFirestore(this["priority"] as? String) ?: AnomalyPriority.NORMAL,
            reportedBy = this["reported_by"] as? String,
            reporterRole = ReporterRole.fromFirestore(this["reported_by_role"] as? String),
            appointmentId = this["appointment_id"] as? String,
            photoPaths = (this["photo_paths"] as? List<*>).orEmpty().filterIsInstance<String>(),
            reportedAt = (this["reported_at"] as? Timestamp)?.toDate()?.toInstant(),
        )
    }

    private companion object {
        const val POOL_ID = "pool_id"
        const val CATEGORY = "category"
        const val BREAKDOWN = "breakdown"
        const val QUOTE_STATUS = "quote_status"
        const val PRIORITY = "priority"
        const val DESCRIPTION = "description"
        const val PHOTO_PATHS = "photo_paths"
        const val ANOMALIES = "anomalies"
        const val UPDATED_AT = "updated_at"
        const val JPEG = "image/jpeg"
        const val MAX_OPEN = 3L
    }
}
