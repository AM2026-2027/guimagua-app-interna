package pt.guimagua.interna.ui.intervention

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.domain.diagnosis.DiagnosisDraft
import pt.guimagua.interna.domain.diagnosis.DiagnosisRules
import pt.guimagua.interna.domain.diagnosis.QuoteItem
import pt.guimagua.interna.domain.diagnosis.QuoteItemKind
import pt.guimagua.interna.domain.diagnosis.RegisterDiagnosisResult
import pt.guimagua.interna.domain.diagnosis.RegisterDiagnosisUseCase
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.ConsumableRepository
import pt.guimagua.interna.domain.repository.DiagnosisRepository
import pt.guimagua.interna.domain.repository.ServiceRepository
import pt.guimagua.interna.ui.navigation.Routes
import javax.inject.Inject

/**
 * Diagnóstico da avaria e orçamento técnico (D-20, passos 3a–3c), na visita marcada a partir do pedido.
 * O rascunho fica no SavedStateHandle: as fotografias da intervenção abrem a câmara, que pode fechar a app.
 */
@HiltViewModel
class DiagnosisViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    appointmentRepository: AppointmentRepository,
    private val diagnosisRepository: DiagnosisRepository,
    private val consumableRepository: ConsumableRepository,
    private val serviceRepository: ServiceRepository,
    private val registerDiagnosis: RegisterDiagnosisUseCase,
) : ViewModel() {

    private val appointmentId: String = checkNotNull(savedStateHandle[Routes.INTERVENTION_ID_ARG])

    private val _uiState = MutableStateFlow(DiagnosisUiState(appointmentId = appointmentId, draft = restoreDraft()))
    val uiState: StateFlow<DiagnosisUiState> = _uiState.asStateFlow()

    private var appointment: Appointment? = null
    private var observedTicket: String? = null
    private var ticketJob: Job? = null
    private var catalogLoaded = false

    init {
        viewModelScope.launch {
            appointmentRepository.observeAppointment(appointmentId)
                // Os erros de leitura já aparecem no ecrã da intervenção.
                .catch { }
                .collect { current ->
                    appointment = current
                    _uiState.update { it.copy(status = current?.status, ticketId = current?.ticketId) }
                    observeTicket(current?.ticketId?.takeIf { it.isNotBlank() })
                }
        }
        viewModelScope.launch {
            diagnosisRepository.writeFailures().collect { error ->
                val message = if (error == DataError.PERMISSION_DENIED) DiagnosisMessage.WRITE_DENIED else DiagnosisMessage.WRITE_FAILED
                _uiState.update { it.copy(message = message) }
            }
        }
    }

    private fun observeTicket(ticketId: String?) {
        if (ticketId == observedTicket) return
        observedTicket = ticketId
        ticketJob?.cancel()
        _uiState.update { it.copy(ticket = null, ticketUnavailable = false) }
        if (ticketId == null) return
        ticketJob = viewModelScope.launch {
            diagnosisRepository.observeTicket(ticketId)
                .catch { _uiState.update { it.copy(ticket = null, ticketUnavailable = true) } }
                .collect { ticket -> _uiState.update { it.copy(ticket = ticket, ticketUnavailable = false) } }
        }
    }

    // --- Diagnóstico ---

    fun onConfirmedChange(confirmed: Boolean) = updateDraft { it.copy(confirmed = confirmed) }

    fun onNotesChange(notes: String) =
        updateDraft { it.copy(notes = notes.take(DiagnosisRules.NOTES_MAX_LENGTH + EXTRA_TYPING)) }

    fun onChangeQuantity(index: Int, delta: Int) =
        updateDraft { it.copy(items = DiagnosisRules.changeQuantity(it.items, index, delta)) }

    fun onRemoveItem(index: Int) = updateDraft { it.copy(items = DiagnosisRules.remove(it.items, index)) }

    fun onRegisterRequested() {
        val state = _uiState.value
        val errors = DiagnosisRules.validate(state.status, state.ticket, state.draft)
        _uiState.update { it.copy(attempted = true, confirming = errors.isEmpty()) }
    }

    fun onDismissConfirm() {
        _uiState.update { it.copy(confirming = false) }
    }

    fun onConfirmRegister() {
        val state = _uiState.value
        val current = appointment ?: return
        when (val result = registerDiagnosis(current, state.ticket, state.draft)) {
            is RegisterDiagnosisResult.Registered -> {
                clearDraft()
                _uiState.update {
                    it.copy(draft = DiagnosisDraft(), attempted = false, confirming = false, message = DiagnosisMessage.REGISTERED)
                }
            }
            is RegisterDiagnosisResult.Rejected -> _uiState.update { it.copy(attempted = true, confirming = false) }
        }
    }

    // --- Linhas do orçamento ---

    fun onOpenSheet(mode: QuoteSheetMode) {
        if (!_uiState.value.canEdit) return
        _uiState.update { it.copy(sheet = QuoteSheetState(mode)) }
        if (mode == QuoteSheetMode.PART || mode == QuoteSheetMode.SERVICE) loadCatalog()
    }

    fun onSheetQueryChange(query: String) = updateSheet { it.copy(query = query.take(MAX_QUERY)) }

    fun onSheetDescriptionChange(description: String) =
        updateSheet { it.copy(description = description.replace(SEPARATOR, ' ').take(DiagnosisRules.LINE_DESCRIPTION_MAX_LENGTH + EXTRA_TYPING)) }

    fun onSheetPriceChange(price: String) = updateSheet { it.copy(price = DiagnosisRules.sanitizePrice(price)) }

    fun onSheetQuantityChange(delta: Int) =
        updateSheet { it.copy(quantity = (it.quantity + delta).coerceIn(1, DiagnosisRules.MAX_QUANTITY)) }

    fun onPickPart(consumableId: String) {
        val consumable = _uiState.value.consumables.firstOrNull { it.id == consumableId } ?: return
        addItem(DiagnosisRules.partItem(consumable))
    }

    fun onPickService(serviceId: String) {
        val service = _uiState.value.services.firstOrNull { it.id == serviceId } ?: return
        addItem(DiagnosisRules.serviceItem(service))
    }

    /** Mão de obra ou artigo sem preço, escritos pelo técnico. */
    fun onAddManualLine() {
        val sheet = _uiState.value.sheet ?: return
        val result = when (sheet.mode) {
            QuoteSheetMode.LABOUR -> DiagnosisRules.labourItem(sheet.description, sheet.price)
            QuoteSheetMode.UNPRICED -> DiagnosisRules.unpricedItem(sheet.description, sheet.quantity)
            else -> return
        }
        result.fold(onSuccess = ::addItem, onFailure = { updateSheet { it.copy(attempted = true) } })
    }

    fun onDismissSheet() {
        _uiState.update { it.copy(sheet = null) }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun addItem(item: QuoteItem) {
        updateDraft { it.copy(items = DiagnosisRules.add(it.items, item)) }
        _uiState.update { it.copy(sheet = null) }
    }

    /** Catálogos pequenos, lidos uma vez quando o técnico abre o painel. */
    private fun loadCatalog() {
        if (catalogLoaded || _uiState.value.catalogLoading) return
        _uiState.update { it.copy(catalogLoading = true) }
        viewModelScope.launch {
            val consumables = async { consumableRepository.activeCatalog() }
            val services = async { serviceRepository.getAll() }
            val consumableResult = consumables.await()
            val serviceResult = services.await()
            catalogLoaded = consumableResult.isSuccess && serviceResult.isSuccess
            _uiState.update {
                it.copy(
                    consumables = consumableResult.getOrDefault(it.consumables),
                    services = serviceResult.getOrDefault(it.services),
                    catalogLoading = false,
                    message = if (catalogLoaded) it.message else DiagnosisMessage.CATALOG_FAILED,
                )
            }
        }
    }

    private fun updateSheet(transform: (QuoteSheetState) -> QuoteSheetState) {
        _uiState.update { state -> state.sheet?.let { state.copy(sheet = transform(it)) } ?: state }
    }

    private fun updateDraft(transform: (DiagnosisDraft) -> DiagnosisDraft) {
        if (!_uiState.value.canEdit) return
        _uiState.update { it.copy(draft = transform(it.draft)) }
        saveDraft(_uiState.value.draft)
    }

    // --- Rascunho no SavedStateHandle (só tipos simples) ---

    private fun saveDraft(draft: DiagnosisDraft) {
        savedStateHandle[CONFIRMED_KEY] = when (draft.confirmed) {
            null -> UNSET
            true -> YES
            false -> NO
        }
        savedStateHandle[NOTES_KEY] = draft.notes
        savedStateHandle[ITEMS_KEY] = ArrayList(draft.items.map(::encode))
    }

    private fun restoreDraft(): DiagnosisDraft = DiagnosisDraft(
        confirmed = when (savedStateHandle.get<Int>(CONFIRMED_KEY)) {
            YES -> true
            NO -> false
            else -> null
        },
        notes = savedStateHandle.get<String>(NOTES_KEY).orEmpty(),
        items = savedStateHandle.get<ArrayList<String>>(ITEMS_KEY).orEmpty().mapNotNull(::decode),
    )

    private fun clearDraft() {
        listOf(CONFIRMED_KEY, NOTES_KEY, ITEMS_KEY).forEach { savedStateHandle.remove<Any>(it) }
    }

    private fun encode(item: QuoteItem): String = listOf(
        item.kind.firestoreValue,
        item.description,
        item.quantity.toString(),
        item.unitPrice?.toString().orEmpty(),
        item.consumableId.orEmpty(),
        item.serviceId.orEmpty(),
    ).joinToString(SEPARATOR.toString())

    private fun decode(value: String): QuoteItem? {
        val parts = value.split(SEPARATOR)
        if (parts.size != ENCODED_FIELDS) return null
        return QuoteItem(
            kind = QuoteItemKind.fromFirestore(parts[0]) ?: return null,
            description = parts[1],
            quantity = parts[2].toDoubleOrNull() ?: return null,
            unitPrice = parts[3].toDoubleOrNull(),
            consumableId = parts[4].ifEmpty { null },
            serviceId = parts[5].ifEmpty { null },
        )
    }

    private companion object {
        const val CONFIRMED_KEY = "diagnosis_confirmed"
        const val NOTES_KEY = "diagnosis_notes"
        const val ITEMS_KEY = "diagnosis_items"
        const val UNSET = -1
        const val NO = 0
        const val YES = 1
        const val SEPARATOR = '\u001F'
        const val ENCODED_FIELDS = 6
        const val EXTRA_TYPING = 20
        const val MAX_QUERY = 60
    }
}
