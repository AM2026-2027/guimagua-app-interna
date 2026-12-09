package pt.guimagua.interna.data.repository

import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import pt.guimagua.interna.data.media.DeviceLocation
import pt.guimagua.interna.data.media.EvidenceFiles
import pt.guimagua.interna.data.media.PhotoCompressor
import pt.guimagua.interna.data.media.SignatureRenderer
import pt.guimagua.interna.data.storage.toStorageError
import pt.guimagua.interna.domain.intervention.PhotoRules
import pt.guimagua.interna.domain.intervention.Signature
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.CaptureTarget
import pt.guimagua.interna.domain.repository.EvidenceRepository
import pt.guimagua.interna.domain.repository.EvidenceUpload
import pt.guimagua.interna.domain.repository.UploadPhase
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Envio das fotografias e da assinatura para o Storage (D-09). Corre num âmbito da aplicação, não do ecrã:
 * se o técnico voltar à agenda, o envio continua. Quando termina, grava o caminho no agendamento.
 * O Storage não guarda envios em fila como o Firestore: sem rede, o envio falha e fica "Tentar de novo".
 */
@Singleton
class FirebaseEvidenceRepository @Inject constructor(
    private val storage: FirebaseStorage,
    private val appointmentRepository: AppointmentRepository,
    private val files: EvidenceFiles,
    private val compressor: PhotoCompressor,
    private val signatureRenderer: SignatureRenderer,
    private val location: DeviceLocation,
) : EvidenceRepository {

    private sealed interface Request {
        val appointmentId: String

        data class Photo(override val appointmentId: String, val source: File) : Request

        data class SignatureImage(override val appointmentId: String, val signature: Signature) : Request
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val state = MutableStateFlow<Map<String, EvidenceUpload>>(emptyMap())
    private val requests = ConcurrentHashMap<String, Request>()
    private val jobs = ConcurrentHashMap<String, Job>()

    override fun newCaptureTarget(): Result<CaptureTarget> = runCatching {
        val (file, uri) = files.newCapture()
        CaptureTarget(localPath = file.path, uri = uri)
    }

    override fun discardCapture(localPath: String) {
        File(localPath).delete()
    }

    override fun uploadPhoto(appointmentId: String, storagePath: String, sourceLocalPath: String) {
        start(storagePath, Request.Photo(appointmentId, File(sourceLocalPath)))
    }

    override fun uploadSignature(appointmentId: String, signature: Signature) {
        start(PhotoRules.signaturePath(appointmentId), Request.SignatureImage(appointmentId, signature))
    }

    override fun retry(storagePath: String) {
        requests[storagePath]?.let { start(storagePath, it) }
    }

    override fun removePhoto(appointmentId: String, storagePath: String) {
        jobs.remove(storagePath)?.cancel()
        (requests.remove(storagePath) as? Request.Photo)?.source?.delete()
        state.update { it - storagePath }
        // Primeiro o agendamento (funciona offline); o ficheiro apaga-se quando houver rede.
        appointmentRepository.removePhotoPath(appointmentId, storagePath)
        scope.launch {
            runCatching { storage.reference.child(storagePath).delete().await() }
            files.preview(storagePath).delete()
        }
    }

    // Inclui as fotos da intervenção (`photos/`) e as da vistoria comercial (`survey/`), D-09.
    override fun uploads(appointmentId: String): Flow<List<EvidenceUpload>> {
        val prefix = "appointments/$appointmentId/"
        return state.map { uploads -> uploads.values.filter { it.storagePath.startsWith(prefix) } }
    }

    override fun localPreview(storagePath: String): String? =
        files.preview(storagePath).takeIf { it.exists() && it.length() > 0 }?.path

    private fun start(storagePath: String, request: Request) {
        requests[storagePath] = request
        jobs.remove(storagePath)?.cancel()
        state.update { it + (storagePath to EvidenceUpload(storagePath, UploadPhase.UPLOADING)) }
        jobs[storagePath] = scope.launch {
            try {
                run(storagePath, request)
                requests.remove(storagePath, request)
                state.update { it - storagePath }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                state.update { it + (storagePath to EvidenceUpload(storagePath, UploadPhase.FAILED, error.toStorageError())) }
            }
        }
    }

    private suspend fun run(storagePath: String, request: Request) {
        // Prepara numa cópia temporária, para não estragar a miniatura da foto anterior se algo falhar.
        val preview = files.preview(storagePath)
        val prepared = File(preview.path + ".tmp")
        when (request) {
            is Request.Photo -> compressor.compress(request.source, prepared, location.current())
            is Request.SignatureImage -> signatureRenderer.render(request.signature, prepared)
        }
        val contentType = if (request is Request.Photo) JPEG else PNG
        val metadata = StorageMetadata.Builder().setContentType(contentType).build()
        storage.reference.child(storagePath).putFile(Uri.fromFile(prepared), metadata).await()
        preview.delete()
        prepared.renameTo(preview)
        when (request) {
            is Request.Photo -> {
                appointmentRepository.addPhotoPath(request.appointmentId, storagePath)
                request.source.delete()
            }
            is Request.SignatureImage -> appointmentRepository.setSignaturePath(request.appointmentId, storagePath)
        }
    }

    private companion object {
        const val JPEG = "image/jpeg"
        const val PNG = "image/png"
    }
}
