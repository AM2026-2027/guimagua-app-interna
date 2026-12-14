package pt.guimagua.interna.ui.intervention

import pt.guimagua.interna.domain.intervention.Anomaly
import pt.guimagua.interna.domain.intervention.AnomalyDraft
import pt.guimagua.interna.domain.intervention.AnomalyError
import pt.guimagua.interna.domain.intervention.AnomalyPriority
import pt.guimagua.interna.domain.intervention.AnomalyRules
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.Equipment
import pt.guimagua.interna.domain.intervention.ReporterRole
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.EvidenceUpload
import pt.guimagua.interna.domain.repository.UploadPhase

enum class AnomalyMessage { SENT, NOT_IN_PROGRESS, LIMIT_REACHED, WRITE_DENIED, WRITE_FAILED, CAPTURE_FAILED, CAMERA_UNAVAILABLE }

/** De onde veio a avaria, para o técnico perceber o que já estava no pedido. */
enum class AnomalyOrigin { THIS_VISIT, OTHER_VISIT, CLIENT }

/** Foto de uma avaria: cópia local (ou descarregada), envio em curso, ou indisponível. */
data class AnomalyPhotoView(
    val storagePath: String,
    val preview: LocalPreview?,
    val upload: EvidenceUpload?,
    val unavailable: Boolean,
) {
    val isUploading get() = upload?.phase == UploadPhase.UPLOADING
    val hasFailed get() = upload?.phase == UploadPhase.FAILED
}

data class AnomalyItemView(val anomaly: Anomaly, val origin: AnomalyOrigin, val photos: List<AnomalyPhotoView>)

/** Painel "Reportar anomalia". As fotos ainda estão só neste dispositivo. */
data class AnomalySheetState(
    val equipment: Equipment? = null,
    val description: String = "",
    val priority: AnomalyPriority = AnomalyPriority.NORMAL,
    val photos: List<LocalPreview> = emptyList(),
    /** Depois de tentar enviar, os erros passam a aparecer. */
    val attempted: Boolean = false,
) {
    val canAddPhoto get() = photos.size < AnomalyRules.MAX_PHOTOS

    fun toDraft() = AnomalyDraft(equipment, description, priority, photos.map { it.path })
}

data class AnomalyUiState(
    val appointmentId: String,
    val status: AppointmentStatus? = null,
    /** Ticket de avaria da piscina à espera de diagnóstico (D-20), se existir. */
    val ticket: AnomalyTicket? = null,
    val loadError: DataError? = null,
    val previews: Map<String, LocalPreview> = emptyMap(),
    val uploads: Map<String, EvidenceUpload> = emptyMap(),
    val unavailable: Set<String> = emptySet(),
    val sheet: AnomalySheetState? = null,
    val message: AnomalyMessage? = null,
) {
    val reportedInVisit get() = AnomalyRules.reportedInVisit(ticket, appointmentId)
    val limitReached get() = reportedInVisit >= AnomalyRules.MAX_PER_VISIT
    val canReport get() = status == AppointmentStatus.IN_PROGRESS && !limitReached

    val items: List<AnomalyItemView>
        get() = ticket?.let(AnomalyRules::visibleAnomalies).orEmpty().map { anomaly ->
            AnomalyItemView(
                anomaly = anomaly,
                origin = when {
                    anomaly.reporterRole != ReporterRole.TECHNICIAN -> AnomalyOrigin.CLIENT
                    anomaly.appointmentId == appointmentId -> AnomalyOrigin.THIS_VISIT
                    else -> AnomalyOrigin.OTHER_VISIT
                },
                photos = anomaly.photoPaths.map { path ->
                    AnomalyPhotoView(path, previews[path], uploads[path], unavailable = path in unavailable)
                },
            )
        }

    val sheetErrors: Set<AnomalyError>
        get() = sheet?.takeIf { it.attempted }
            ?.let { AnomalyRules.validate(it.toDraft(), status, reportedInVisit) }
            .orEmpty()
}
