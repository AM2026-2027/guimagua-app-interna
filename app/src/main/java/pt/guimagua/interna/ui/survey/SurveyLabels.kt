package pt.guimagua.interna.ui.survey

import androidx.annotation.StringRes
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.intervention.StartBlocker
import pt.guimagua.interna.domain.survey.PoolShape
import pt.guimagua.interna.domain.survey.ProjectType
import pt.guimagua.interna.domain.survey.SimulationError
import pt.guimagua.interna.domain.survey.SurveyBlocker

@StringRes
fun ProjectType.labelRes(): Int = when (this) {
    ProjectType.NEW_BUILD -> R.string.survey_project_new_build
    ProjectType.RENOVATION -> R.string.survey_project_renovation
    ProjectType.NEW_CLIENT -> R.string.survey_project_new_client
}

@StringRes
fun PoolShape.labelRes(): Int = when (this) {
    PoolShape.RECTANGULAR -> R.string.survey_shape_rectangular
    PoolShape.FREEFORM -> R.string.survey_shape_freeform
    PoolShape.ROMAN_STEPS -> R.string.survey_shape_roman_steps
}

@StringRes
fun SurveyBlocker.messageRes(): Int = when (this) {
    SurveyBlocker.NOT_IN_PROGRESS -> R.string.survey_blocker_not_in_progress
    SurveyBlocker.PROJECT_TYPE_MISSING -> R.string.survey_blocker_project_type
    SurveyBlocker.SITE_PHOTO_MISSING -> R.string.survey_blocker_site_photo
    SurveyBlocker.DIMENSIONS_INVALID -> R.string.survey_blocker_dimensions
}

@StringRes
fun SimulationError.messageRes(): Int = when (this) {
    SimulationError.OFFLINE -> R.string.survey_simulation_error_offline
    SimulationError.QUOTA -> R.string.survey_simulation_error_quota
    SimulationError.NO_IMAGE -> R.string.survey_simulation_error_no_image
    SimulationError.SERVICE_UNAVAILABLE -> R.string.survey_simulation_error_service
    SimulationError.PHOTO_UNAVAILABLE -> R.string.survey_simulation_error_photo
    SimulationError.UNKNOWN -> R.string.survey_simulation_error_unknown
}

@StringRes
fun SurveyMessage.messageRes(): Int = when (this) {
    SurveyMessage.WRITE_REJECTED -> R.string.intervention_write_rejected
    SurveyMessage.START_FAILED -> R.string.survey_start_failed
    SurveyMessage.COMPLETED -> R.string.survey_done
    SurveyMessage.CAPTURE_FAILED -> R.string.evidence_capture_failed
    SurveyMessage.CAMERA_UNAVAILABLE -> R.string.evidence_camera_unavailable
    SurveyMessage.SIMULATION_SAVING -> R.string.survey_simulation_saving
}

/** Os textos da intervenção falam em "check-in"; na vistoria fala-se em "iniciar". */
@StringRes
fun StartBlocker.surveyMessageRes(): Int = when (this) {
    StartBlocker.NOT_SCHEDULED -> R.string.intervention_blocked_not_scheduled
    StartBlocker.NOT_TODAY -> R.string.survey_blocked_not_today
    StartBlocker.ANOTHER_IN_PROGRESS -> R.string.survey_blocked_another
}
