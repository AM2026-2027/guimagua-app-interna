package pt.guimagua.interna.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pt.guimagua.interna.domain.auth.ResolveSessionUseCase
import pt.guimagua.interna.domain.auth.SessionResult
import javax.inject.Inject

/** Decide o primeiro ecrã ao abrir a app (login, palavra-passe nova ou início). */
@HiltViewModel
class StartViewModel @Inject constructor(
    private val resolveSession: ResolveSessionUseCase,
) : ViewModel() {

    private val _destination = MutableStateFlow<SessionDestination?>(null)
    val destination: StateFlow<SessionDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            _destination.value = when (val result = resolveSession()) {
                SessionResult.SignedOut -> SessionDestination.Login()
                is SessionResult.Denied -> SessionDestination.Login(result.failure)
                is SessionResult.Allowed -> result.session.toDestination()
            }
        }
    }
}
