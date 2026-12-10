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
import pt.guimagua.interna.domain.consumables.ConsumableUsageRules
import pt.guimagua.interna.domain.intervention.CompleteInterventionUseCase
import pt.guimagua.interna.domain.intervention.CompleteResult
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
import pt.guimagua.interna.domain.repository.ClosureRepository
import pt.guimagua.interna.domain.repository.ConsumableRepository
import pt.guimagua.interna.domain.repository.PoolReadingRepository
import pt.guimagua.interna.domain.repository.SettingsRepository
import pt.guimagua.interna.domain.repository.TelemetryRepository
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
    private val telemetryRepository: TelemetryRepository,
    private val consumableRepository: ConsumableRepository,
    private val completeIntervention: CompleteInterventionUseCase,
    closureRepository: ClosureRepository,
) : ViewModel() {

    private val appointmentId: String = checkNotNull(savedStateHandle[Routes.INTERVENTION_ID_ARG])

    // As leituras só vão para o Firestore no fecho (cada pool_reading conta para os alertas, D-12).
    // Até lá ficam no SavedStateHandle, que sobrevive a rodar o ecrã e à app em segundo plano.
    private val _uiState = MutableStateFlow(InterventionUiState(readings = restoreReadings()))
    val uiState: StateFlow<InterventionUiState> = _uiState.asStateFlow()

    private var notesInitialized = false
    private var lastReadingRequested = false
    private var telemetryRequested = false
    private var pendingNotes: String? = null
    private var notesJob: Job? = null
    private val requestedConsumables = mutableSetOf<String>()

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
            consumableRepository.activeCatalog().fold(
                onSuccess = { list -> _uiState.update { it.copy(catalog = it.catalog + list.associateBy { c -> c.id }) } },
                onFailure = { error -> _uiState.update { it.copy(catalogFailure = error.toDataError()) } },
            )
        }
        viewModelScope.launch {
            appointmentRepository.writeFailures().collect {
                _uiState.update { it.copy(message = InterventionMessage.WRITE_REJECTED) }
            }
        }
        viewModelScope.launch {
            closureRepository.writeFailures().collect {
                _uiState.update { it.copy(message = InterventionMessage.COMPLETE_REJECTED) }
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
        // Também os previstos no serviço: o fecho só repõe o stock projetado dos artigos conhecidos.
        loadMissingConsumables(
            appointment.consumablesUsed.map { it.consumableId } + details.service?.baseConsumables.orEmpty().map { it.consumableId },
        )
        if (!lastReadingRequested && appointment.poolId.isNotBlank()) {
            lastReadingRequested = true
            viewModelScope.launch {
                val reading = poolReadingRepository.latestForPool(appointment.poolId).getOrNull()
                _uiState.update { it.copy(lastReading = reading) }
            }
        }
        if (!telemetryRequested && appointment.poolId.isNotBlank()) {
            telemetryRequested = true
            observeTelemetry(appointment.poolId)
        }
    }

    /**
     * Valor do sensor em tempo real (D-22), para a comparação com as leituras manuais. Se falhar (ex.: sem
     * permissão), o ecrã mostra "Sensor sem dados recentes" e o fecho grava `unavailable`.
     */
    private fun observeTelemetry(poolId: String) {
        viewModelScope.launch {
            telemetryRepository.observe(poolId)
                .catch { _uiState.update { it.copy(telemetry = null) } }
                .collect { telemetry -> _uiState.update { it.copy(telemetry = telemetry) } }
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

    // --- Registo de consumo (card #100) ---

    fun onOpenConsumables() {
        val state = _uiState.value
        if (!state.isEditable) return
        val items = ConsumableUsageRules.fromUsage(state.details?.appointment?.consumablesUsed.orEmpty())
        _uiState.update { it.copy(consumablesSheet = ConsumablesSheetState(items)) }
    }

    fun onConsumablesQueryChange(query: String) {
        updateSheet { it.copy(query = query.take(MAX_QUERY_LENGTH)) }
    }

    fun onAddConsumable(consumableId: String, quantity: Int = 1) {
        val max = ConsumableUsageRules.maxQuantity(_uiState.value.catalog[consumableId])
        updateSheet { sheet ->
            val change = ConsumableUsageRules.add(sheet.items, consumableId, quantity, max)
            sheet.copy(items = change.items, stockLimitFor = consumableId.takeIf { change.hitStockLimit })
        }
    }

    fun onChangeConsumable(consumableId: String, delta: Int) {
        val max = ConsumableUsageRules.maxQuantity(_uiState.value.catalog[consumableId])
        updateSheet { sheet ->
            val change = ConsumableUsageRules.change(sheet.items, consumableId, delta, max)
            sheet.copy(items = change.items, stockLimitFor = consumableId.takeIf { change.hitStockLimit })
        }
    }

    fun onRemoveConsumable(consumableId: String) {
        updateSheet { it.copy(items = ConsumableUsageRules.remove(it.items, consumableId), stockLimitFor = null) }
    }

    fun onDismissConsumables() {
        _uiState.update { it.copy(consumablesSheet = null) }
    }

    fun onSaveConsumables() {
        val state = _uiState.value
        val sheet = state.consumablesSheet ?: return
        if (state.isEditable) {
            appointmentRepository.setConsumablesUsed(appointmentId, ConsumableUsageRules.toUsage(sheet.items))
        }
        _uiState.update { it.copy(consumablesSheet = null) }
    }

    private fun updateSheet(transform: (ConsumablesSheetState) -> ConsumablesSheetState) {
        _uiState.update { state -> state.consumablesSheet?.let { state.copy(consumablesSheet = transform(it)) } ?: state }
    }

    /** Produtos já registados que não estão no catálogo de ativos (ex.: inativados entretanto). */
    private fun loadMissingConsumables(ids: List<String>) {
        val missing = ids.filter { it.isNotBlank() && it !in _uiState.value.catalog && it !in requestedConsumables }.toSet()
        if (missing.isEmpty()) return
        requestedConsumables += missing
        viewModelScope.launch {
            consumableRepository.getByIds(missing).getOrNull()?.let { found ->
                _uiState.update { it.copy(catalog = it.catalog + found.associateBy { c -> c.id }) }
            }
        }
    }

    // --- Fecho da intervenção (card #101) ---

    fun onCompleteRequested(clientPresent: Boolean, diagnosisPending: Boolean) {
        val state = _uiState.value
        if (state.details == null) return
        val blockers = state.closureBlockers(clientPresent, diagnosisPending)
        _uiState.update { it.copy(closureAttempted = true, confirmingCompletion = blockers.isEmpty()) }
    }

    fun onDismissCompletion() {
        _uiState.update { it.copy(confirmingCompletion = false) }
    }

    fun onConfirmCompletion(clientPresent: Boolean, diagnosisPending: Boolean) {
        val state = _uiState.value
        val details = state.details ?: return
        val result = completeIntervention(
            details = details,
            readings = state.readings,
            techNotes = state.notes,
            clientPresent = clientPresent,
            catalog = state.catalog,
            diagnosisPending = diagnosisPending,
            telemetry = state.telemetry,
            tolerances = state.tolerances,
        )
        if (result is CompleteResult.Completed) {
            // As notas vão no fecho; não é preciso a gravação pendente.
            notesJob?.cancel()
            pendingNotes = null
        }
        _uiState.update {
            it.copy(
                confirmingCompletion = false,
                closureAttempted = result !is CompleteResult.Completed,
                message = if (result is CompleteResult.Completed) InterventionMessage.COMPLETED else it.message,
            )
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
        const val MAX_QUERY_LENGTH = 60
    }
}
