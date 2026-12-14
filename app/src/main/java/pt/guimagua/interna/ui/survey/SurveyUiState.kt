package pt.guimagua.interna.ui.survey

import pt.guimagua.interna.domain.intervention.InterventionDetails
import pt.guimagua.interna.domain.intervention.StartBlocker
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.EvidenceUpload
import pt.guimagua.interna.domain.survey.SimulationBlocker
import pt.guimagua.interna.domain.survey.SimulationError
import pt.guimagua.interna.domain.survey.Survey
import pt.guimagua.interna.domain.survey.SurveyBlocker
import pt.guimagua.interna.domain.survey.SurveyForm
import pt.guimagua.interna.domain.survey.SurveyRules
import pt.guimagua.interna.ui.intervention.LocalPreview
import pt.guimagua.interna.ui.intervention.PhotoSlot

/** Mensagens de uma só vez (snackbar). */
enum class SurveyMessage { WRITE_REJECTED, START_FAILED, COMPLETED, CAPTURE_FAILED, CAMERA_UNAVAILABLE, SIMULATION_SAVING }

/** Imagem mostrada na secção da simulação. */
sealed interface SimulationView {
    /** Simulação gerada agora, ainda por guardar ([index] de [total], para navegar entre elas). */
    data class Candidate(val preview: LocalPreview, val index: Int, val total: Int) : SimulationView

    /** A simulação guardada na vistoria (a cópia local pode não existir se foi gerada noutro telemóvel). */
    data class Saved(val preview: LocalPreview?) : SimulationView
}

data class SurveyUiState(
    val appointmentId: String = "",
    val isLoading: Boolean = true,
    val details: InterventionDetails? = null,
    val notFound: Boolean = false,
    val failure: DataError? = null,
    /** A visita é de hoje (a vistoria só se inicia no próprio dia). */
    val isToday: Boolean = false,
    val isStarting: Boolean = false,
    val startBlocker: StartBlocker? = null,
    val otherClientName: String? = null,
    /** Dados guardados no Firestore (map `survey`). */
    val survey: Survey = Survey(),
    /** Campos de texto como estão no ecrã (gravados quando o comercial pára de escrever). */
    val lengthInput: String = "",
    val widthInput: String = "",
    val clientWishes: String = "",
    val uploads: Map<String, EvidenceUpload> = emptyMap(),
    val previews: Map<String, LocalPreview> = emptyMap(),
    /** Simulações geradas nesta visita e ainda não guardadas (ficheiros locais). */
    val candidates: List<LocalPreview> = emptyList(),
    val selectedCandidate: Int = 0,
    /** Simulação escolhida enquanto é enviada (mostrada até a cópia local final existir). */
    val savingCandidate: LocalPreview? = null,
    val isGenerating: Boolean = false,
    val simulationError: SimulationError? = null,
    /** "Antes" mostra a foto do local no lugar da simulação, para comparar. */
    val showingBefore: Boolean = false,
    val fullScreen: Boolean = false,
    val completionAttempted: Boolean = false,
    val confirmingCompletion: Boolean = false,
    val message: SurveyMessage? = null,
) {
    val status: AppointmentStatus? get() = details?.appointment?.status
    val isEditable: Boolean get() = SurveyRules.isEditable(status)
    val canStart: Boolean get() = status == AppointmentStatus.SCHEDULED && isToday && !isStarting
    val photoPaths: List<String> get() = details?.appointment?.photoPaths.orEmpty()

    val form: SurveyForm get() = SurveyForm(survey, lengthInput, widthInput, clientWishes)

    val siteSlot: PhotoSlot get() = slotFor(SurveyRules.sitePhotoPath(appointmentId))

    val simulationSlot: PhotoSlot get() = slotFor(SurveyRules.simulationPath(appointmentId))

    val blockers: List<SurveyBlocker>
        get() = SurveyRules.blockers(appointmentId, status, survey, photoPaths, lengthInput, widthInput)

    val simulationBlocker: SimulationBlocker?
        get() = SurveyRules.simulationBlocker(appointmentId, status, photoPaths, survey.simulationsGenerated)

    val remainingSimulations: Int get() = SurveyRules.remainingSimulations(survey.simulationsGenerated)

    val canGenerate: Boolean get() = simulationBlocker == null && !isGenerating && !siteSlot.isUploading

    /** O que mostrar: a simulação gerada selecionada, a que está a ser guardada, ou a guardada. */
    val simulationView: SimulationView?
        get() {
            candidates.getOrNull(selectedCandidate)?.let { return SimulationView.Candidate(it, selectedCandidate, candidates.size) }
            val slot = simulationSlot
            return when {
                savingCandidate != null && (slot.isUploading || slot.hasFailed || slot.preview == null) ->
                    SimulationView.Saved(savingCandidate)
                slot.attached || slot.preview != null -> SimulationView.Saved(slot.preview)
                else -> null
            }
        }

    fun lengthValid(): Boolean = SurveyRules.isDimensionValid(lengthInput)

    fun widthValid(): Boolean = SurveyRules.isDimensionValid(widthInput)

    private fun slotFor(path: String) =
        PhotoSlot(storagePath = path, attached = path in photoPaths, upload = uploads[path], preview = previews[path])
}
