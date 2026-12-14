package pt.guimagua.interna.ui.intervention

import androidx.annotation.StringRes
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.ClosureBlocker
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.intervention.StartBlocker
import pt.guimagua.interna.domain.model.DataError

@StringRes
fun ReadingKind.labelRes(): Int = when (this) {
    ReadingKind.PH -> R.string.reading_ph
    ReadingKind.CHLORINE -> R.string.reading_chlorine
    ReadingKind.TEMPERATURE -> R.string.reading_temperature
    ReadingKind.SALINITY -> R.string.reading_salinity
}

/** Unidade mostrada no campo (o pH não tem unidade). */
@StringRes
fun ReadingKind.unitRes(): Int? = when (this) {
    ReadingKind.PH -> null
    ReadingKind.CHLORINE -> R.string.unit_ppm
    ReadingKind.TEMPERATURE -> R.string.unit_celsius
    ReadingKind.SALINITY -> R.string.unit_grams_per_litre
}

@StringRes
fun StartBlocker.messageRes(): Int = when (this) {
    StartBlocker.NOT_SCHEDULED -> R.string.intervention_blocked_not_scheduled
    StartBlocker.NOT_TODAY -> R.string.intervention_blocked_not_today
    StartBlocker.ANOTHER_IN_PROGRESS -> R.string.intervention_blocked_another
}

@StringRes
fun InterventionMessage.messageRes(): Int = when (this) {
    InterventionMessage.WRITE_REJECTED -> R.string.intervention_write_rejected
    InterventionMessage.START_FAILED -> R.string.intervention_start_failed
    InterventionMessage.COMPLETED -> R.string.complete_done
    InterventionMessage.COMPLETE_REJECTED -> R.string.complete_rejected
}

@StringRes
fun EvidenceMessage.messageRes(): Int = when (this) {
    EvidenceMessage.CAPTURE_FAILED -> R.string.evidence_capture_failed
    EvidenceMessage.CAMERA_UNAVAILABLE -> R.string.evidence_camera_unavailable
    EvidenceMessage.SIGNATURE_TOO_SHORT -> R.string.signature_too_short
}

@StringRes
fun ClosureBlocker.messageRes(): Int = when (this) {
    ClosureBlocker.NOT_IN_PROGRESS -> R.string.complete_blocker_not_in_progress
    ClosureBlocker.READINGS_INVALID -> R.string.complete_blocker_readings
    ClosureBlocker.MISSING_BEFORE_PHOTO -> R.string.complete_blocker_before
    ClosureBlocker.MISSING_AFTER_PHOTO -> R.string.complete_blocker_after
    ClosureBlocker.MISSING_SIGNATURE -> R.string.complete_blocker_signature
    ClosureBlocker.MISSING_DIAGNOSIS -> R.string.complete_blocker_diagnosis
}

/** Erro de envio de uma foto ou da assinatura. */
@StringRes
fun DataError?.uploadErrorRes(): Int = when (this) {
    DataError.PERMISSION_DENIED -> R.string.evidence_error_permission
    DataError.UNAVAILABLE -> R.string.evidence_error_offline
    else -> R.string.evidence_error_unknown
}

@StringRes
fun DataError.interventionMessageRes(): Int = when (this) {
    DataError.PERMISSION_DENIED -> R.string.intervention_error_permission_denied
    DataError.UNAVAILABLE -> R.string.intervention_error_unavailable
    DataError.MISSING_INDEX, DataError.UNKNOWN -> R.string.intervention_error_unknown
}
