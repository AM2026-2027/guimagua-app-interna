package pt.guimagua.interna.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pt.guimagua.interna.domain.auth.toAccessFailure
import pt.guimagua.interna.domain.auth.toAuthError
import pt.guimagua.interna.domain.repository.AuthRepository
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // O perfil já foi lido no início de sessão: esta leitura vem normalmente da cache.
            val result = authRepository.currentStaffUser()
            _uiState.update {
                result.fold(
                    onSuccess = { user -> it.copy(isLoading = false, user = user) },
                    onFailure = { error -> it.copy(isLoading = false, failure = error.toAuthError().toAccessFailure()) },
                )
            }
        }
    }

    fun onSignOut() {
        authRepository.signOut()
        _uiState.update { it.copy(isSignedOut = true) }
    }
}
