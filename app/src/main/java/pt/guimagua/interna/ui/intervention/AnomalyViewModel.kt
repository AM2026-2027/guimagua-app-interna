package pt.guimagua.interna.ui.intervention

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.domain.intervention.AnomalyError
import pt.guimagua.interna.domain.intervention.AnomalyPriority
import pt.guimagua.interna.domain.intervention.AnomalyRules
import pt.guimagua.interna.domain.intervention.Equipment
import pt.guimagua.interna.domain.intervention.ReportAnomalyResult
import pt.guimagua.interna.domain.intervention.ReportAnomalyUseCase
import pt.guimagua.interna.domain.model.Appointment
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.toDataError
import pt.guimagua.interna.domain.repository.AnomalyRepository
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.EvidenceRepository
import pt.guimagua.interna.ui.navigation.Routes
import java.io.File
import java.time.Instant
import javax.inject.Inject

/**
 * Anomalias da intervenção (RF-TEC04, D-20): mostra o ticket de avaria aberto da piscina e reporta avarias
 * novas, que se juntam a esse ticket. O rascunho fica no SavedStateHandle, porque a câmara pode fechar a app.
 */
@HiltViewModel
class AnomalyViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    appointmentRepository: AppointmentRepository,
    private val anomalyRepository: AnomalyRepository,
    private val evidenceRepository: EvidenceRepository,
    private val reportAnomaly: ReportAnomalyUseCase,
) : ViewModel() {

    private val appointmentId: String = checkNotNull(savedStateHandle[Routes.INTERVENTION_ID_ARG])

    private val _uiState = MutableStateFlow(AnomalyUiState(appointmentId = appointmentId, sheet = restoreSheet()))
    val uiState: StateFlow<AnomalyUiState> = _uiState.asStateFlow()

    private var appointment: Appointment? = null
    private var observedPool: String? = null
    private var ticketsJob: Job? = null
    private var observedTicket: String? = null
    private var uploadsJob: Job? = null
    private val downloading = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            appointmentRepository.observeAppointment(appointmentId)
                // Os erros de leitura já aparecem no ecrã da intervenção.
                .catch { }
                .collect { current ->
                    appointment = current
                    _uiState.update { it.copy(status = current?.status) }
                    current?.poolId?.takeIf { it.isNotBlank() }?.let(::observeTickets)
                }
        }
        viewModelScope.launch {
            anomalyRepository.writeFailures().collect { error ->
                val message = if (error == DataError.PERMISSION_DENIED) AnomalyMessage.WRITE_DENIED else AnomalyMessage.WRITE_FAILED
                _uiState.update { it.copy(message = message) }
            }
        }
    }

    fun onOpenSheet() {
        val state = _uiState.value
        if (!state.canReport) {
            _uiState.update { it.copy(message = if (state.limitReached) AnomalyMessage.LIMIT_REACHED else AnomalyMessage.NOT_IN_PROGRESS) }
            return
        }
        updateSheet { it ?: AnomalySheetState() }
    }

    fun onEquipmentChange(equipment: Equipment) = updateSheet { it?.copy(equipment = equipment) }

    fun onDescriptionChange(description: String) =
        updateSheet { it?.copy(description = description.take(AnomalyRules.MAX_DESCRIPTION + EXTRA_TYPING)) }

    fun onPriorityChange(priority: AnomalyPriority) = updateSheet { it?.copy(priority = priority) }

    /** Prepara o ficheiro para a câmara e devolve o `content://` a passar-lhe, ou `null` se não for possível. */
    fun onCaptureRequested(): String? {
        val sheet = _uiState.value.sheet ?: return null
        if (!sheet.canAddPhoto) return null
        val target = evidenceRepository.newCaptureTarget().getOrElse {
            _uiState.update { it.copy(message = AnomalyMessage.CAPTURE_FAILED) }
            return null
        }
        savedStateHandle[PENDING_PATH_KEY] = target.localPath
        return target.uri
    }

    fun onCaptureResult(success: Boolean) {
        val localPath = savedStateHandle.get<String>(PENDING_PATH_KEY) ?: return
        savedStateHandle.remove<String>(PENDING_PATH_KEY)
        val file = File(localPath)
        val sheet = _uiState.value.sheet
        if (!success || sheet == null || !sheet.canAddPhoto || !file.exists() || file.length() == 0L) {
            evidenceRepository.discardCapture(localPath)
            return
        }
        updateSheet { it?.copy(photos = it.photos + LocalPreview(localPath, file.lastModified())) }
    }

    fun onCameraUnavailable() {
        onCaptureResult(success = false)
        _uiState.update { it.copy(message = AnomalyMessage.CAMERA_UNAVAILABLE) }
    }

    fun onRemoveDraftPhoto(localPath: String) {
        evidenceRepository.discardCapture(localPath)
        updateSheet { it?.copy(photos = it.photos.filterNot { photo -> photo.path == localPath }) }
    }

    fun onDismissSheet() {
        _uiState.value.sheet?.photos?.forEach { evidenceRepository.discardCapture(it.path) }
        updateSheet { null }
    }

    fun onSubmit() {
        val state = _uiState.value
        val sheet = state.sheet ?: return
        val current = appointment ?: return
        when (val result = reportAnomaly(current, state.ticket, sheet.toDraft(), Instant.now())) {
            is ReportAnomalyResult.Reported -> {
                // As fotos passam para o envio; não se apagam aqui.
                updateSheet { null }
                _uiState.update { it.copy(message = AnomalyMessage.SENT) }
            }
            is ReportAnomalyResult.Rejected -> {
                updateSheet { it?.copy(attempted = true) }
                val blocking = when {
                    AnomalyError.NOT_IN_PROGRESS in result.errors -> AnomalyMessage.NOT_IN_PROGRESS
                    AnomalyError.LIMIT_REACHED in result.errors -> AnomalyMessage.LIMIT_REACHED
                    else -> null
                }
                if (blocking != null) _uiState.update { it.copy(message = blocking) }
            }
        }
    }

    fun onRetryUpload(storagePath: String) {
        anomalyRepository.retry(storagePath)
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    private fun observeTickets(poolId: String) {
        if (poolId == observedPool) return
        observedPool = poolId
        ticketsJob?.cancel()
        ticketsJob = viewModelScope.launch {
            anomalyRepository.observeAwaitingDiagnosis(poolId)
                .catch { error -> _uiState.update { it.copy(loadError = error.toDataError()) } }
                .collect { tickets ->
                    val open = AnomalyRules.openTicket(tickets)
                    _uiState.update { it.copy(ticket = open, loadError = null) }
                    open?.id?.let(::observeUploads)
                    refreshPhotos()
                }
        }
    }

    private fun observeUploads(ticketId: String) {
        if (ticketId == observedTicket) return
        observedTicket = ticketId
        uploadsJob?.cancel()
        uploadsJob = viewModelScope.launch {
            anomalyRepository.uploads(ticketId).collect { uploads ->
                _uiState.update { it.copy(uploads = uploads.associateBy { upload -> upload.storagePath }) }
                refreshPhotos()
            }
        }
    }

    /** Miniaturas: cópia local se existir; senão descarrega do Storage (fotos do cliente ou de outro técnico). */
    private fun refreshPhotos() {
        val state = _uiState.value
        val paths = state.ticket?.let(AnomalyRules::visibleAnomalies).orEmpty().flatMap { it.photoPaths }.distinct()
        val previews = paths.mapNotNull { path ->
            anomalyRepository.localPreview(path)?.let { local -> path to LocalPreview(local, File(local).lastModified()) }
        }.toMap()
        _uiState.update { it.copy(previews = previews) }
        paths.filter { it !in previews && it !in state.uploads && it !in state.unavailable && downloading.add(it) }
            .forEach(::download)
    }

    private fun download(storagePath: String) {
        viewModelScope.launch {
            anomalyRepository.download(storagePath)
                .onSuccess { local ->
                    _uiState.update { it.copy(previews = it.previews + (storagePath to LocalPreview(local, File(local).lastModified()))) }
                }
                // Ainda não enviada (ou sem rede): fica "Foto indisponível" até o ecrã voltar a abrir.
                .onFailure { _uiState.update { it.copy(unavailable = it.unavailable + storagePath) } }
            downloading.remove(storagePath)
        }
    }

    private fun updateSheet(transform: (AnomalySheetState?) -> AnomalySheetState?) {
        _uiState.update { it.copy(sheet = transform(it.sheet)) }
        persistSheet(_uiState.value.sheet)
    }

    private fun persistSheet(sheet: AnomalySheetState?) {
        savedStateHandle[SHEET_OPEN_KEY] = sheet != null
        savedStateHandle[EQUIPMENT_KEY] = sheet?.equipment?.name
        savedStateHandle[DESCRIPTION_KEY] = sheet?.description
        savedStateHandle[PRIORITY_KEY] = sheet?.priority?.name
        savedStateHandle[PHOTOS_KEY] = sheet?.photos?.map { it.path }?.let(::ArrayList)
        savedStateHandle[ATTEMPTED_KEY] = sheet?.attempted ?: false
    }

    private fun restoreSheet(): AnomalySheetState? {
        if (savedStateHandle.get<Boolean>(SHEET_OPEN_KEY) != true) return null
        return AnomalySheetState(
            equipment = savedStateHandle.get<String>(EQUIPMENT_KEY)?.let { name -> Equipment.entries.firstOrNull { it.name == name } },
            description = savedStateHandle.get<String>(DESCRIPTION_KEY).orEmpty(),
            priority = savedStateHandle.get<String>(PRIORITY_KEY)
                ?.let { name -> AnomalyPriority.entries.firstOrNull { it.name == name } } ?: AnomalyPriority.NORMAL,
            photos = savedStateHandle.get<ArrayList<String>>(PHOTOS_KEY).orEmpty()
                .map(::File).filter { it.exists() }.map { LocalPreview(it.path, it.lastModified()) },
            attempted = savedStateHandle.get<Boolean>(ATTEMPTED_KEY) ?: false,
        )
    }

    private companion object {
        /** Deixa escrever um pouco além do máximo, para o aviso aparecer em vez de cortar o texto. */
        const val EXTRA_TYPING = 50
        const val PENDING_PATH_KEY = "anomaly_pending_capture"
        const val SHEET_OPEN_KEY = "anomaly_sheet_open"
        const val EQUIPMENT_KEY = "anomaly_equipment"
        const val DESCRIPTION_KEY = "anomaly_description"
        const val PRIORITY_KEY = "anomaly_priority"
        const val PHOTOS_KEY = "anomaly_photos"
        const val ATTEMPTED_KEY = "anomaly_attempted"
    }
}
