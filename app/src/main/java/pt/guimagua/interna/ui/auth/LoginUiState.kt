package pt.guimagua.interna.ui.auth

import pt.guimagua.interna.domain.auth.AccessFailure
import pt.guimagua.interna.domain.auth.UsernameError

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val usernameError: UsernameError? = null,
    val isPasswordMissing: Boolean = false,
    /** Erro geral do formulário ou aviso vindo de outro ecrã (ex.: conta inativa). */
    val failure: AccessFailure? = null,
    val isSubmitting: Boolean = false,
    /** Evento de navegação, consumido pelo ecrã com `onNavigationHandled`. */
    val destination: SessionDestination? = null,
)
