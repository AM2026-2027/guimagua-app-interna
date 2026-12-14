package pt.guimagua.interna.ui.agenda

import androidx.annotation.StringRes
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.ServiceType

/** Rótulos iguais aos do backoffice (`src/features/agenda/utils/labels.js`). */
@StringRes
fun ServiceType?.labelRes(): Int = when (this) {
    ServiceType.MAINTENANCE -> R.string.service_type_maintenance
    ServiceType.REPAIR -> R.string.service_type_repair
    ServiceType.COMMERCIAL_SURVEY -> R.string.service_type_commercial_survey
    null -> R.string.service_type_unknown
}

@StringRes
fun AppointmentStatus?.labelRes(): Int = when (this) {
    AppointmentStatus.SCHEDULED -> R.string.status_scheduled
    AppointmentStatus.IN_PROGRESS -> R.string.status_in_progress
    AppointmentStatus.COMPLETED -> R.string.status_completed
    AppointmentStatus.CANCELLED -> R.string.status_cancelled
    null -> R.string.status_unknown
}

@StringRes
fun DataError.messageRes(): Int = when (this) {
    DataError.PERMISSION_DENIED -> R.string.agenda_error_permission_denied
    DataError.MISSING_INDEX -> R.string.agenda_error_missing_index
    DataError.UNAVAILABLE -> R.string.agenda_error_unavailable
    DataError.UNKNOWN -> R.string.agenda_error_unknown
}
