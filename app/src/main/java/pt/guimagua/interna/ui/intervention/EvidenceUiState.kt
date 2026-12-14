package pt.guimagua.interna.ui.intervention

import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.intervention.PhotoKind
import pt.guimagua.interna.domain.intervention.PhotoRules
import pt.guimagua.interna.domain.intervention.SignaturePoint
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.repository.EvidenceUpload
import pt.guimagua.interna.domain.repository.UploadPhase

/** Cópia local de um ficheiro enviado; [version] muda quando o ficheiro é substituído (para recarregar a miniatura). */
data class LocalPreview(val path: String, val version: Long)

/** Estado de uma foto "Antes" ou "Depois", ou de uma foto extra. */
data class PhotoSlot(
    val storagePath: String,
    val attached: Boolean,
    val upload: EvidenceUpload?,
    val preview: LocalPreview?,
) {
    val isUploading: Boolean get() = upload?.phase == UploadPhase.UPLOADING
    val hasFailed: Boolean get() = upload?.phase == UploadPhase.FAILED
}

enum class EvidenceMessage { CAPTURE_FAILED, CAMERA_UNAVAILABLE, SIGNATURE_TOO_SHORT }

data class EvidenceUiState(
    val appointmentId: String = "",
    val status: AppointmentStatus? = null,
    val photoPaths: List<String> = emptyList(),
    val signaturePath: String? = null,
    val uploads: Map<String, EvidenceUpload> = emptyMap(),
    val previews: Map<String, LocalPreview> = emptyMap(),
    val clientPresent: Boolean = false,
    val strokes: List<List<SignaturePoint>> = emptyList(),
    val padWidth: Int = 0,
    val padHeight: Int = 0,
    /** O técnico pediu para assinar de novo (a assinatura já guardada é substituída ao confirmar). */
    val resigning: Boolean = false,
    val message: EvidenceMessage? = null,
) {
    val isEditable: Boolean get() = InterventionRules.isEditable(status)

    fun slot(kind: PhotoKind): PhotoSlot {
        val path = PhotoRules.storagePath(appointmentId, kind, 0)
        return slotFor(path, attached = PhotoRules.has(photoPaths, kind))
    }

    /** Fotos extra já guardadas e as que ainda estão a ser enviadas. */
    val extras: List<PhotoSlot>
        get() {
            val saved = PhotoRules.extras(photoPaths)
            val pending = uploads.keys.filter { PhotoRules.kindOf(it) == PhotoKind.EXTRA && it !in saved }.sorted()
            return saved.map { slotFor(it, attached = true) } + pending.map { slotFor(it, attached = false) }
        }

    val requiredAttached: Int get() = PhotoRules.requiredAttached(photoPaths)

    val canAddExtra: Boolean get() = isEditable && extras.size < PhotoRules.MAX_EXTRAS

    val signatureSlot: PhotoSlot
        get() = slotFor(PhotoRules.signaturePath(appointmentId), attached = !signaturePath.isNullOrBlank())

    /** Mostra o quadro para assinar (cliente presente, ainda sem assinatura ou a assinar de novo). */
    val showSignaturePad: Boolean
        get() = clientPresent && isEditable && (signaturePath.isNullOrBlank() || resigning)

    private fun slotFor(path: String, attached: Boolean) =
        PhotoSlot(storagePath = path, attached = attached, upload = uploads[path], preview = previews[path])
}
