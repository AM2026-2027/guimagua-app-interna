package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.intervention.Signature
import pt.guimagua.interna.domain.model.DataError

/** Ficheiro temporário onde a câmara do sistema grava a foto ([uri] é o `content://` a passar à câmara). */
data class CaptureTarget(val localPath: String, val uri: String)

enum class UploadPhase { UPLOADING, FAILED }

/** Envio em curso ou falhado de um ficheiro da intervenção. */
data class EvidenceUpload(val storagePath: String, val phase: UploadPhase, val error: DataError? = null)

/**
 * Fotografias e assinatura da intervenção (D-09). Os envios continuam mesmo que o técnico saia do ecrã;
 * quando terminam, o caminho é acrescentado ao agendamento (`photo_paths` ou `signature_path`).
 */
interface EvidenceRepository {
    fun newCaptureTarget(): Result<CaptureTarget>

    /** Apaga uma foto tirada que não vai ser usada (ex.: a câmara foi cancelada). */
    fun discardCapture(localPath: String)

    /** Comprime (≤ 1,5 MB, RNF-COM01), junta a localização se houver permissão e envia. */
    fun uploadPhoto(appointmentId: String, storagePath: String, sourceLocalPath: String)

    fun uploadSignature(appointmentId: String, signature: Signature)

    fun retry(storagePath: String)

    /** Retira a foto do agendamento e apaga o ficheiro do Storage. */
    fun removePhoto(appointmentId: String, storagePath: String)

    fun uploads(appointmentId: String): Flow<List<EvidenceUpload>>

    /** Cópia comprimida guardada neste dispositivo (para a miniatura), se existir. */
    fun localPreview(storagePath: String): String?
}
