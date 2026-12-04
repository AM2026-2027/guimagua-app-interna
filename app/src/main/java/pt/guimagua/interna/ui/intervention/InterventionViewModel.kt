package pt.guimagua.interna.ui.intervention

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
import pt.guimagua.interna.domain.intervention.InterventionRules
import pt.guimagua.interna.domain.intervention.ObserveInterventionUseCase
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.intervention.ReadingRules
import pt.guimagua.interna.domain.intervention.ReadingsInput
import pt.guimagua.interna.domain.intervention.StartInterventionUseCase
import pt.guimagua.interna.domain.intervention.StartResult
import pt.guimagua.interna.domain.model.toDataError
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.PoolReadingRepository
import pt.guimagua.interna.domain.repository.SettingsRepository
import pt.guimagua.interna.ui.navigation.Routes
import javax.inject.Inject

@HiltViewModel
class InterventionViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val observeIntervention: ObserveInterventionUseCase,
    private val startIntervention: StartInterventionUseCase,
    private val appointmentRepository: AppointmentRepository,
    private val poolReadingRepository: PoolReadingRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val appointmentId: String = checkNotNull(savedStateHandle[Routes.INTERVENTION_ID_ARG])

    // As leituras só vão para o Firestore no fecho (cada pool_reading conta para os alertas, D-12).
    // Até lá ficam no SavedStateHandle, que sobrevive a rodar o ecrã e à app em segundo plano.
    private val _uiState = MutableStateFlow(InterventionUiState(readings = restoreReadings()))
    val uiState: StateFlow<InterventionUiState> = _uiState.asStateFlow()

    private var notesInitialized = false
    private var lastReadingRequested = false
    private var pendingNotes: String? = null
    private var notesJob: Job? = null

    init {
        viewModelScope.launch {
            observeIntervention(appointmentId)
                .catch { error -> _uiState.update { it.copy(isLoading = false, failure = error.toDataError()) } }
                .collect(::onDetails)
        }
        viewModelScope.launch {
            val thresholds = settingsRepository.alertThresholds().getOrNull()
            _uiState.update { it.copy(thresholds = thresholds) }
        }
        viewModelScope.launch {
            appointmentRepository.writeFailures().collect {
                _uiState.update { it.copy(message = InterventionMessage.WRITE_REJECTED) }
            }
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
                // As notas vêm do Firestore só na primeira vez, para não apagar o que o técnico está a escrever.
                notes = if (notesInitialized) state.notes else appointment.techNotes,
                startBlocker = if (state.status != appointment.status) null else state.startBlocker,
            )
        }
        notesInitialized = true
        if (!lastReadingRequested && appointment.poolId.isNotBlank()) {
            lastReadingRequested = true
            viewModelScope.launch {
                val reading = poolReadingRepository.latestForPool(appointment.poolId).getOrNull()
                _uiState.update { it.copy(lastReading = reading) }
            }
        }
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
                    is StartResult.Blocked -> it.copy(
                        isStarting = false,
                        startBlocker = result.blocker,
                        otherClientName = result.otherClientName,
                    )
                    is StartResult.Failed -> it.copy(isStarting = false, message = InterventionMessage.START_FAILED)
                }
            }
        }
    }

    fun onChecklistToggle(task: String, done: Boolean) {
        if (!_uiState.value.isEditable) return
        appointmentRepository.setChecklistItem(appointmentId, task, done)
    }

    fun onReadingChange(kind: ReadingKind, input: String) {
        setReading(kind, ReadingRules.sanitize(input))
    }

    fun onPhStep(steps: Int) {
        setReading(ReadingKind.PH, ReadingRules.stepPh(_uiState.value.readings.ph, steps))
    }

    fun onNotesChange(notes: String) {
        val limited = notes.take(InterventionRules.NOTES_MAX_LENGTH)
        _uiState.update { it.copy(notes = limited) }
        if (!_uiState.value.isEditable) return
        // Grava quando o técnico pára de escrever, para não gastar uma escrita por letra.
        pendingNotes = limited
        notesJob?.cancel()
        notesJob = viewModelScope.launch {
            delay(NOTES_DEBOUNCE_MS)
            flushNotes()
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        // A escrita não espera pela rede, por isso pode ser feita depois de o ViewModel acabar.
        flushNotes()
    }

    private fun flushNotes() {
        val notes = pendingNotes ?: return
        pendingNotes = null
        appointmentRepository.updateTechNotes(appointmentId, notes)
    }

    private fun setReading(kind: ReadingKind, value: String) {
        savedStateHandle[readingKey(kind)] = value
        _uiState.update { it.copy(readings = it.readings.with(kind, value)) }
    }

    private fun restoreReadings(): ReadingsInput =
        ReadingKind.entries.fold(ReadingsInput()) { input, kind ->
            input.with(kind, savedStateHandle.get<String>(readingKey(kind)).orEmpty())
        }

    private fun readingKey(kind: ReadingKind) = "reading_${kind.name.lowercase()}"

    private companion object {
        const val NOTES_DEBOUNCE_MS = 1_500L
    }
}
