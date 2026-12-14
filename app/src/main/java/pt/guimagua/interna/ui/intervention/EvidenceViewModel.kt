package pt.guimagua.interna.ui.intervention

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.domain.intervention.PhotoKind
import pt.guimagua.interna.domain.intervention.PhotoRules
import pt.guimagua.interna.domain.intervention.Signature
import pt.guimagua.interna.domain.intervention.SignaturePoint
import pt.guimagua.interna.domain.intervention.SignatureRules
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.EvidenceRepository
import pt.guimagua.interna.ui.navigation.Routes
import java.io.File
import javax.inject.Inject

/**
 * Fotografias "Antes/Depois", fotos extra e assinatura do cliente (cards #101 e #111).
 * O fecho fica no [InterventionViewModel], que tem as leituras; este só trata das evidências.
 */
@HiltViewModel
class EvidenceViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    appointmentRepository: AppointmentRepository,
    private val evidenceRepository: EvidenceRepository,
) : ViewModel() {

    private val appointmentId: String = checkNotNull(savedStateHandle[Routes.INTERVENTION_ID_ARG])

    private val _uiState = MutableStateFlow(
        EvidenceUiState(appointmentId = appointmentId, clientPresent = savedStateHandle[CLIENT_PRESENT_KEY] ?: false),
    )
    val uiState: StateFlow<EvidenceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            appointmentRepository.observeAppointment(appointmentId)
                // Os erros de leitura já aparecem no ecrã da intervenção.
                .catch { }
                .collect { appointment ->
                    _uiState.update {
                        it.copy(
                            status = appointment?.status,
                            photoPaths = appointment?.photoPaths.orEmpty(),
                            signaturePath = appointment?.signaturePath,
                        ).withPreviews()
                    }
                }
        }
        viewModelScope.launch {
            evidenceRepository.uploads(appointmentId).collect { uploads ->
                _uiState.update { state ->
                    // A assinatura acabou de ser enviada: o quadro fecha e mostra a assinatura guardada.
                    val signatureDone = state.signatureSlot.upload != null &&
                        uploads.none { it.storagePath == state.signatureSlot.storagePath }
                    state.copy(
                        uploads = uploads.associateBy { it.storagePath },
                        resigning = if (signatureDone) false else state.resigning,
                        strokes = if (signatureDone) emptyList() else state.strokes,
                    ).withPreviews()
                }
            }
        }
    }

    /** Prepara o ficheiro para a câmara e devolve o `content://` a passar-lhe, ou `null` se não for possível. */
    fun onCaptureRequested(kind: PhotoKind): String? {
        val state = _uiState.value
        if (!state.isEditable) return null
        if (kind == PhotoKind.EXTRA && !state.canAddExtra) return null
        if (kind != PhotoKind.EXTRA && state.slot(kind).isUploading) return null
        val target = evidenceRepository.newCaptureTarget().getOrElse {
            _uiState.update { it.copy(message = EvidenceMessage.CAPTURE_FAILED) }
            return null
        }
        // A câmara pode fechar a app em segundo plano: o pedido fica no SavedStateHandle.
        savedStateHandle[PENDING_KIND_KEY] = kind.name
        savedStateHandle[PENDING_PATH_KEY] = target.localPath
        return target.uri
    }

    fun onCaptureResult(success: Boolean) {
        val kind = savedStateHandle.get<String>(PENDING_KIND_KEY)?.let { name -> PhotoKind.entries.firstOrNull { it.name == name } }
        val localPath = savedStateHandle.get<String>(PENDING_PATH_KEY)
        savedStateHandle.remove<String>(PENDING_KIND_KEY)
        savedStateHandle.remove<String>(PENDING_PATH_KEY)
        if (kind == null || localPath == null) return
        if (!success || !File(localPath).let { it.exists() && it.length() > 0 }) {
            evidenceRepository.discardCapture(localPath)
            return
        }
        val storagePath = PhotoRules.storagePath(appointmentId, kind, System.currentTimeMillis())
        evidenceRepository.uploadPhoto(appointmentId, storagePath, localPath)
    }

    fun onCameraUnavailable() {
        onCaptureResult(success = false)
        _uiState.update { it.copy(message = EvidenceMessage.CAMERA_UNAVAILABLE) }
    }

    fun onRetry(storagePath: String) {
        evidenceRepository.retry(storagePath)
    }

    fun onRemoveExtra(storagePath: String) {
        if (!_uiState.value.isEditable || PhotoRules.kindOf(storagePath) != PhotoKind.EXTRA) return
        evidenceRepository.removePhoto(appointmentId, storagePath)
    }

    fun onClientPresentChange(present: Boolean) {
        savedStateHandle[CLIENT_PRESENT_KEY] = present
        _uiState.update { it.copy(clientPresent = present) }
    }

    fun onStrokeStart(point: SignaturePoint) {
        if (!_uiState.value.showSignaturePad) return
        _uiState.update { it.copy(strokes = it.strokes + listOf(listOf(point))) }
    }

    fun onStrokeMove(point: SignaturePoint) {
        _uiState.update { state ->
            if (state.strokes.isEmpty()) return@update state
            state.copy(strokes = state.strokes.dropLast(1) + listOf(state.strokes.last() + point))
        }
    }

    fun onPadSizeChanged(width: Int, height: Int) {
        _uiState.update { it.copy(padWidth = width, padHeight = height) }
    }

    fun onClearSignature() {
        _uiState.update { it.copy(strokes = emptyList()) }
    }

    fun onResign() {
        _uiState.update { it.copy(resigning = true, strokes = emptyList()) }
    }

    fun onConfirmSignature() {
        val state = _uiState.value
        if (!state.isEditable || state.signatureSlot.isUploading) return
        val signature = Signature(state.strokes, state.padWidth, state.padHeight)
        if (!SignatureRules.isValid(signature)) {
            _uiState.update { it.copy(message = EvidenceMessage.SIGNATURE_TOO_SHORT) }
            return
        }
        evidenceRepository.uploadSignature(appointmentId, signature)
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    /** Miniaturas: cópias locais dos ficheiros já enviados a partir deste dispositivo. */
    private fun EvidenceUiState.withPreviews(): EvidenceUiState {
        val paths = PhotoRules.evidence(photoPaths).map { it.path } +
            uploads.keys + listOfNotNull(signaturePath, PhotoRules.signaturePath(appointmentId))
        val previews = paths.distinct().mapNotNull { path ->
            evidenceRepository.localPreview(path)?.let { local -> path to LocalPreview(local, File(local).lastModified()) }
        }.toMap()
        return copy(previews = previews)
    }

    private companion object {
        const val CLIENT_PRESENT_KEY = "client_present"
        const val PENDING_KIND_KEY = "pending_capture_kind"
        const val PENDING_PATH_KEY = "pending_capture_path"
    }
}
