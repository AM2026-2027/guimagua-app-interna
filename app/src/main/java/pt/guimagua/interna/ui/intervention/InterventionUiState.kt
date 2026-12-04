package pt.guimagua.interna.ui.intervention

import pt.guimagua.interna.domain.intervention.InterventionDetails
import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.intervention.ReadingError
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.intervention.ReadingRules
import pt.guimagua.interna.domain.intervention.ReadingsInput
import pt.guimagua.interna.domain.intervention.StartBlocker
import pt.guimagua.interna.domain.model.AlertThresholds
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.PoolReading

/** Mensagens de uma só vez (snackbar). */
enum class InterventionMessage { WRITE_REJECTED, START_FAILED }

data class InterventionUiState(
    val isLoading: Boolean = true,
    val details: InterventionDetails? = null,
    /** O agendamento já não existe. */
    val notFound: Boolean = false,
    val failure: DataError? = null,
    /** A visita é de hoje (o check-in só se faz no próprio dia). */
    val isToday: Boolean = false,
    val isStarting: Boolean = false,
    val startBlocker: StartBlocker? = null,
    val otherClientName: String? = null,
    val readings: ReadingsInput = ReadingsInput(),
    val lastReading: PoolReading? = null,
    val thresholds: AlertThresholds? = null,
    val notes: String = "",
    val message: InterventionMessage? = null,
) {
    val status: AppointmentStatus? get() = details?.appointment?.status
    val isEditable: Boolean get() = InterventionRules.isEditable(status)
    val canStart: Boolean get() = status == AppointmentStatus.SCHEDULED && isToday && !isStarting

    fun readingError(kind: ReadingKind): ReadingError? = ReadingRules.validate(kind, readings.valueOf(kind))

    fun isOutsideIdeal(kind: ReadingKind): Boolean = ReadingRules.isOutsideIdeal(kind, readings.valueOf(kind), thresholds)
}
