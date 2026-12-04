package pt.guimagua.interna.ui.auth

import pt.guimagua.interna.domain.auth.AccessFailure
import pt.guimagua.interna.domain.auth.NewPasswordError

data class ChangePasswordUiState(
    val newPassword: String = "",
    val confirmation: String = "",
    val isPasswordVisible: Boolean = false,
    val error: NewPasswordError? = null,
    val failure: AccessFailure? = null,
    val isSubmitting: Boolean = false,
    val destination: SessionDestination? = null,
) {
    /** A falta de coincidência aparece no campo de confirmação; os outros erros no campo da palavra-passe. */
    val newPasswordError: NewPasswordError?
        get() = error?.takeIf { it != NewPasswordError.CONFIRMATION_MISMATCH }

    val confirmationError: NewPasswordError?
        get() = error?.takeIf { it == NewPasswordError.CONFIRMATION_MISMATCH }
}
