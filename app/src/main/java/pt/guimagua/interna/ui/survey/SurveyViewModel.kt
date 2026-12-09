package pt.guimagua.interna.ui.survey

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.core.time.LisbonTime
import pt.guimagua.interna.domain.intervention.InterventionDetails
import pt.guimagua.interna.domain.intervention.ObserveInterventionUseCase
import pt.guimagua.interna.domain.intervention.StartInterventionUseCase
import pt.guimagua.interna.domain.intervention.StartResult
import pt.guimagua.interna.domain.model.toDataError
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.EvidenceRepository
import pt.guimagua.interna.domain.repository.SimulationGenerator
import pt.guimagua.interna.domain.repository.SurveyRepository
import pt.guimagua.interna.domain.survey.CompleteSurveyResult
import pt.guimagua.interna.domain.survey.CompleteSurveyUseCase
import pt.guimagua.interna.domain.survey.GenerateSimulationUseCase
import pt.guimagua.interna.domain.survey.PoolShape
import pt.guimagua.interna.domain.survey.ProjectType
import pt.guimagua.interna.domain.survey.SimulationResult
import pt.guimagua.interna.domain.survey.Survey
import pt.guimagua.interna.domain.survey.SurveyRules
import pt.guimagua.interna.domain.survey.toSurvey
import pt.guimagua.interna.ui.intervention.LocalPreview
import pt.guimagua.interna.ui.navigation.Routes
import java.io.File
import javax.inject.Inject

/**
 * Vistoria comercial (RF-COM01–03, D-21): início, tipo de projeto, checklist, foto do local, piscina pretendida,
 * simulação por IA e conclusão. Os dados vão para o Firestore à medida que se preenchem (funciona sem rede);
 * só a simulação precisa de ligação.
 */
@HiltViewModel
class SurveyViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val observeIntervention: ObserveInterventionUseCase,
    private val startIntervention: StartInterventionUseCase,
    private val appointmentRepository: AppointmentRepository,
    private val surveyRepository: SurveyRepository,
    private val evidenceRepository: EvidenceRepository,
    private val simulationGenerator: SimulationGenerator,
    private val completeSurvey: CompleteSurveyUseCase,
    private val generateSimulation: GenerateSimulationUseCase,
) : ViewModel() {

    private val appointmentId: String = checkNotNull(savedStateHandle[Routes.SURVEY_ID_ARG])

    private val _uiState = MutableStateFlow(
        SurveyUiState(appointmentId = appointmentId, candidates = restoreCandidates()),
    )
    val uiState: StateFlow<SurveyUiState> = _uiState.asStateFlow()

    private var formInitialized = false
    private var detailsPending = false
    private var detailsJob: Job? = null

    init {
        viewModelScope.launch {
            observeIntervention(appointmentId)
                .catch { error -> _uiState.update { it.copy(isLoading = false, failure = error.toDataError()) } }
                .collect(::onDetails)
        }
        viewModelScope.launch {
            surveyRepository.observeSurvey(appointmentId)
                // Os erros de leitura já aparecem pelo agendamento.
                .catch { }
                .collect(::onSurvey)
        }
        viewModelScope.launch {
            evidenceRepository.uploads(appointmentId).collect { uploads ->
                _uiState.update { state ->
                    val map = uploads.associateBy { it.storagePath }
                    // A simulação escolhida acabou de ser enviada: passa a mostrar-se a cópia final.
                    val savingDone = state.savingCandidate != null && SurveyRules.simulationPath(appointmentId) !in map
                    state.copy(uploads = map, savingCandidate = if (savingDone) null else state.savingCandidate).withPreviews()
                }
            }
        }
        viewModelScope.launch {
            appointmentRepository.writeFailures().collect { _uiState.update { it.copy(message = SurveyMessage.WRITE_REJECTED) } }
        }
        viewModelScope.launch {
            surveyRepository.writeFailures().collect { _uiState.update { it.copy(message = SurveyMessage.WRITE_REJECTED) } }
        }
    }

    private fun onDetails(details: InterventionDetails?) {
        if (details == null) {
            _uiState.update { it.copy(isLoading = false, details = null, notFound = true) }
            return
        }
        val appointment = details.appointment
        val isToday = appointment.date?.let { LisbonTime.today(it) == LisbonTime.today() } ?: false
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                details = details,
                notFound = false,
                failure = null,
                isToday = isToday,
                startBlocker = if (state.status != appointment.status) null else state.startBlocker,
            ).withPreviews()
        }
    }

    private fun onSurvey(survey: Survey) {
        _uiState.update { state ->
            // Os campos de texto vêm do Firestore só na primeira vez, para não apagar o que se está a escrever.
            if (formInitialized) {
                state.copy(survey = survey)
            } else {
                state.copy(
                    survey = survey,
                    lengthInput = SurveyRules.formatDimension(survey.lengthM),
                    widthInput = SurveyRules.formatDimension(survey.widthM),
                    clientWishes = survey.clientWishes,
                )
            }
        }
        formInitialized = true
    }

    fun onStart() {
        val state = _uiState.value
        val appointment = state.details?.appointment ?: return
        if (!state.canStart) return
        val visitDay = appointment.date?.let(LisbonTime::today) ?: return
        _uiState.update { it.copy(isStarting = true, startBlocker = null, otherClientName = null) }
        viewModelScope.launch {
            val result = startIntervention(appointment, visitDay, LisbonTime.today())
            _uiState.update {
                when (result) {
                    StartResult.Started -> it.copy(isStarting = false)
                    is StartResult.Blocked -> it.copy(isStarting = false, startBlocker = result.blocker, otherClientName = result.otherClientName)
                    is StartResult.Failed -> it.copy(isStarting = false, message = SurveyMessage.START_FAILED)
                }
            }
        }
    }

    fun onChecklistToggle(task: String, done: Boolean) {
        if (!_uiState.value.isEditable) return
        appointmentRepository.setChecklistItem(appointmentId, task, done)
    }

    fun onProjectTypeChange(type: ProjectType) {
        if (!_uiState.value.isEditable) return
        _uiState.update { it.copy(survey = it.survey.copy(projectType = type)) }
        surveyRepository.setProjectType(appointmentId, type)
    }

    fun onPoolShapeChange(shape: PoolShape) {
        if (!_uiState.value.isEditable) return
        _uiState.update { it.copy(survey = it.survey.copy(poolShape = shape)) }
        surveyRepository.setPoolShape(appointmentId, shape)
    }

    fun onLengthChange(input: String) = updateDetails { it.copy(lengthInput = SurveyRules.sanitizeDimension(input)) }

    fun onWidthChange(input: String) = updateDetails { it.copy(widthInput = SurveyRules.sanitizeDimension(input)) }

    fun onClientWishesChange(input: String) =
        updateDetails { it.copy(clientWishes = input.take(SurveyRules.CLIENT_WISHES_MAX_LENGTH)) }

    // --- Foto do local ---

    /** Prepara o ficheiro para a câmara e devolve o `content://` a passar-lhe, ou `null` se não for possível. */
    fun onCaptureRequested(): String? {
        val state = _uiState.value
        if (!state.isEditable || state.siteSlot.isUploading) return null
        val target = evidenceRepository.newCaptureTarget().getOrElse {
            _uiState.update { it.copy(message = SurveyMessage.CAPTURE_FAILED) }
            return null
        }
        // A câmara pode fechar a app em segundo plano: o pedido fica no SavedStateHandle.
        savedStateHandle[PENDING_CAPTURE_KEY] = target.localPath
        return target.uri
    }

    fun onCaptureResult(success: Boolean) {
        val localPath = savedStateHandle.get<String>(PENDING_CAPTURE_KEY) ?: return
        savedStateHandle.remove<String>(PENDING_CAPTURE_KEY)
        if (!success || !File(localPath).let { it.exists() && it.length() > 0 }) {
            evidenceRepository.discardCapture(localPath)
            return
        }
        evidenceRepository.uploadPhoto(appointmentId, SurveyRules.sitePhotoPath(appointmentId), localPath)
    }

    fun onCameraUnavailable() {
        onCaptureResult(success = false)
        _uiState.update { it.copy(message = SurveyMessage.CAMERA_UNAVAILABLE) }
    }

    fun onRetryUpload(storagePath: String) {
        evidenceRepository.retry(storagePath)
    }

    // --- Simulação (D-21) ---

    fun onGenerateSimulation() {
        val state = _uiState.value
        if (!state.canGenerate) return
        _uiState.update { it.copy(isGenerating = true, simulationError = null, showingBefore = false) }
        viewModelScope.launch {
            val result = generateSimulation(appointmentId, state.status, state.photoPaths, state.form)
            _uiState.update { current ->
                when (result) {
                    is SimulationResult.Generated -> {
                        val candidates = current.candidates + LocalPreview(result.localPath, File(result.localPath).lastModified())
                        current.copy(isGenerating = false, candidates = candidates, selectedCandidate = candidates.lastIndex)
                    }
                    is SimulationResult.Failed -> current.copy(isGenerating = false, simulationError = result.error)
                    // O botão já está desativado nestes casos; só acontece se o estado mudou entretanto.
                    is SimulationResult.Blocked -> current.copy(isGenerating = false)
                }
            }
            saveCandidates()
        }
    }

    fun onSelectCandidate(index: Int) {
        _uiState.update { state ->
            if (index !in state.candidates.indices) state else state.copy(selectedCandidate = index, showingBefore = false)
        }
    }

    /** Guarda a simulação mostrada na vistoria (substitui a anterior). */
    fun onSaveSimulation() {
        val state = _uiState.value
        val candidate = state.candidates.getOrNull(state.selectedCandidate) ?: return
        if (!state.isEditable || state.simulationSlot.isUploading) return
        evidenceRepository.uploadPhoto(appointmentId, SurveyRules.simulationPath(appointmentId), candidate.path)
        // As outras simulações geradas deixam de ser precisas (o ficheiro da escolhida é apagado pelo envio).
        (state.candidates - candidate).forEach { simulationGenerator.discard(it.path) }
        _uiState.update {
            it.copy(
                candidates = emptyList(),
                selectedCandidate = 0,
                savingCandidate = candidate,
                showingBefore = false,
                message = SurveyMessage.SIMULATION_SAVING,
            )
        }
        saveCandidates()
    }

    fun onShowBefore(before: Boolean) {
        _uiState.update { it.copy(showingBefore = before) }
    }

    fun onFullScreen(show: Boolean) {
        _uiState.update { it.copy(fullScreen = show) }
    }

    // --- Conclusão ---

    fun onCompleteRequested() {
        val state = _uiState.value
        if (state.details == null) return
        _uiState.update { it.copy(completionAttempted = true, confirmingCompletion = state.blockers.isEmpty()) }
    }

    fun onDismissCompletion() {
        _uiState.update { it.copy(confirmingCompletion = false) }
    }

    fun onConfirmCompletion() {
        val state = _uiState.value
        val result = completeSurvey(appointmentId, state.status, state.photoPaths, state.form)
        if (result is CompleteSurveyResult.Completed) {
            // Os dados vão na conclusão; não é preciso a gravação pendente.
            detailsJob?.cancel()
            detailsPending = false
        }
        _uiState.update {
            it.copy(
                confirmingCompletion = false,
                completionAttempted = result !is CompleteSurveyResult.Completed,
                message = if (result is CompleteSurveyResult.Completed) SurveyMessage.COMPLETED else it.message,
            )
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        // A escrita não espera pela rede, por isso pode ser feita depois de o ViewModel acabar.
        flushDetails()
        // As simulações não guardadas são ficheiros temporários; o envio da escolhida usa o seu próprio ficheiro.
        _uiState.value.candidates.forEach { simulationGenerator.discard(it.path) }
    }

    private fun updateDetails(transform: (SurveyUiState) -> SurveyUiState) {
        _uiState.update(transform)
        if (!_uiState.value.isEditable) return
        // Grava quando o comercial pára de escrever, para não gastar uma escrita por letra.
        detailsPending = true
        detailsJob?.cancel()
        detailsJob = viewModelScope.launch {
            delay(DETAILS_DEBOUNCE_MS)
            flushDetails()
        }
    }

    private fun flushDetails() {
        if (!detailsPending) return
        detailsPending = false
        val survey = _uiState.value.form.toSurvey()
        surveyRepository.saveDetails(appointmentId, survey.lengthM, survey.widthM, survey.clientWishes)
    }

    /** Miniaturas: cópias locais da foto do local e da simulação enviadas a partir deste dispositivo. */
    private fun SurveyUiState.withPreviews(): SurveyUiState {
        val paths = listOf(SurveyRules.sitePhotoPath(appointmentId), SurveyRules.simulationPath(appointmentId))
        val previews = paths.mapNotNull { path ->
            evidenceRepository.localPreview(path)?.let { local -> path to LocalPreview(local, File(local).lastModified()) }
        }.toMap()
        return copy(previews = previews)
    }

    // As simulações geradas sobrevivem a rodar o ecrã e à app em segundo plano (cada uma tem custo).
    private fun saveCandidates() {
        savedStateHandle[CANDIDATES_KEY] = ArrayList(_uiState.value.candidates.map { it.path })
    }

    private fun restoreCandidates(): List<LocalPreview> =
        savedStateHandle.get<ArrayList<String>>(CANDIDATES_KEY).orEmpty()
            .map(::File)
            .filter { it.exists() && it.length() > 0 }
            .map { LocalPreview(it.path, it.lastModified()) }

    private companion object {
        const val DETAILS_DEBOUNCE_MS = 1_500L
        const val PENDING_CAPTURE_KEY = "survey_pending_capture"
        const val CANDIDATES_KEY = "survey_candidates"
    }
}
