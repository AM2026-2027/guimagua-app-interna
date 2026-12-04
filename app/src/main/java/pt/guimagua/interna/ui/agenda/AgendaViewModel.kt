package pt.guimagua.interna.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.core.time.LisbonTime
import pt.guimagua.interna.domain.agenda.DayAgenda
import pt.guimagua.interna.domain.agenda.ObserveDayAgendaUseCase
import pt.guimagua.interna.domain.auth.AuthError
import pt.guimagua.interna.domain.auth.toAuthError
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.toDataError
import pt.guimagua.interna.domain.repository.AuthRepository
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AgendaViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val observeDayAgenda: ObserveDayAgendaUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AgendaUiState(today = LisbonTime.today()))
    val uiState: StateFlow<AgendaUiState> = _uiState.asStateFlow()

    private val staffId = MutableStateFlow<String?>(null)
    private val selectedDay = MutableStateFlow(_uiState.value.today)
    private val retries = MutableStateFlow(0)

    init {
        loadStaff()
        viewModelScope.launch {
            // Mudar de dia (ou tentar de novo) troca o listener: o anterior é removido pelo flatMapLatest.
            combine(staffId.filterNotNull(), selectedDay, retries) { id, day, _ -> id to day }
                .flatMapLatest { (id, day) -> observe(id, day) }
                .collect { load -> _uiState.update { it.applying(load) } }
        }
    }

    fun onDaySelected(day: LocalDate) {
        if (day == selectedDay.value) return
        selectedDay.value = day
        _uiState.update { it.copy(selectedDay = day) }
    }

    fun onRetry() {
        if (staffId.value == null) loadStaff() else retries.update { it + 1 }
    }

    private fun loadStaff() {
        _uiState.update { it.copy(isLoading = true, failure = null) }
        viewModelScope.launch {
            // O perfil já foi lido no início de sessão: esta leitura vem normalmente da cache.
            authRepository.currentStaffUser().fold(
                onSuccess = { user ->
                    if (user == null) {
                        _uiState.update { it.copy(isLoading = false, failure = DataError.UNKNOWN) }
                    } else {
                        _uiState.update { it.copy(staffName = user.name.takeIf(String::isNotBlank)) }
                        staffId.value = user.id
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isLoading = false, failure = error.toAuthError().toDataError()) }
                },
            )
        }
    }

    private fun observe(staffId: String, day: LocalDate): Flow<AgendaLoad> {
        val range = LisbonTime.dayRange(day)
        return observeDayAgenda(staffId, range.start, range.endExclusive)
            .map<DayAgenda, AgendaLoad> { AgendaLoad.Loaded(it) }
            .onStart { emit(AgendaLoad.Loading) }
            .catch { error -> emit(AgendaLoad.Failed(error.toDataError())) }
    }
}

private sealed interface AgendaLoad {
    data object Loading : AgendaLoad
    data class Loaded(val agenda: DayAgenda) : AgendaLoad
    data class Failed(val error: DataError) : AgendaLoad
}

private fun AgendaUiState.applying(load: AgendaLoad): AgendaUiState = when (load) {
    AgendaLoad.Loading -> copy(isLoading = true, agenda = null, failure = null)
    is AgendaLoad.Loaded -> copy(isLoading = false, agenda = load.agenda, failure = null)
    is AgendaLoad.Failed -> copy(isLoading = false, agenda = null, failure = load.error)
}

private fun AuthError.toDataError(): DataError = when (this) {
    AuthError.PERMISSION_DENIED -> DataError.PERMISSION_DENIED
    AuthError.NETWORK -> DataError.UNAVAILABLE
    else -> DataError.UNKNOWN
}
