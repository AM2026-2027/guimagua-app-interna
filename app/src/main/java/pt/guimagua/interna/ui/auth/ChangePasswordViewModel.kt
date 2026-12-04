package pt.guimagua.interna.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.domain.auth.ChangePasswordResult
import pt.guimagua.interna.domain.auth.ChangePasswordUseCase
import pt.guimagua.interna.domain.repository.AuthRepository
import javax.inject.Inject

@HiltViewModel
class ChangePasswordViewModel @Inject constructor(
    private val changePassword: ChangePasswordUseCase,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, error = null, failure = null) }
    }

    fun onConfirmationChange(value: String) {
        _uiState.update { it.copy(confirmation = value, error = null, failure = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, error = null, failure = null) }
        viewModelScope.launch {
            val result = changePassword(state.newPassword, state.confirmation)
            _uiState.update {
                when (result) {
                    is ChangePasswordResult.Invalid -> it.copy(isSubmitting = false, error = result.error)
                    is ChangePasswordResult.Failed -> it.copy(isSubmitting = false, failure = result.failure)
                    is ChangePasswordResult.SignedOut -> it.copy(
                        isSubmitting = false,
                        destination = SessionDestination.Login(result.failure),
                    )
                    is ChangePasswordResult.Changed -> it.copy(
                        isSubmitting = false,
                        newPassword = "",
                        confirmation = "",
                        destination = SessionDestination.Home(result.session.role),
                    )
                }
            }
        }
    }

    /** Quem não quiser mudar agora pode sair; volta a ser pedido no próximo início de sessão. */
    fun onSignOut() {
        authRepository.signOut()
        _uiState.update { it.copy(destination = SessionDestination.Login()) }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }
}
