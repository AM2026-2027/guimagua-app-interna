package pt.guimagua.interna.ui.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.domain.auth.AccessFailure
import pt.guimagua.interna.domain.auth.SignInResult
import pt.guimagua.interna.domain.auth.SignInUseCase
import pt.guimagua.interna.ui.navigation.Routes
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val signIn: SignInUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(failure = noticeFrom(savedStateHandle.get<String>(Routes.LOGIN_NOTICE_ARG))),
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, usernameError = null, failure = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, isPasswordMissing = false, failure = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, failure = null) }
        viewModelScope.launch {
            val result = signIn(state.username, state.password)
            // Em caso de falha, os dados preenchidos ficam no formulário (RNF-GLB03).
            _uiState.update {
                when (result) {
                    is SignInResult.InvalidInput -> it.copy(
                        isSubmitting = false,
                        usernameError = result.usernameError,
                        isPasswordMissing = result.passwordMissing,
                    )
                    is SignInResult.Denied -> it.copy(isSubmitting = false, failure = result.failure)
                    is SignInResult.Allowed -> it.copy(
                        isSubmitting = false,
                        password = "",
                        destination = result.session.toDestination(),
                    )
                }
            }
        }
    }

    fun onNavigationHandled() {
        _uiState.update { it.copy(destination = null) }
    }

    private fun noticeFrom(value: String?): AccessFailure? =
        AccessFailure.entries.firstOrNull { it.name == value }
}
