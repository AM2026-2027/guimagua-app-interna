package pt.guimagua.interna.ui.auth

import androidx.annotation.StringRes
import pt.guimagua.interna.R
import pt.guimagua.interna.domain.auth.AccessFailure
import pt.guimagua.interna.domain.auth.NewPasswordError
import pt.guimagua.interna.domain.auth.UsernameError
import pt.guimagua.interna.domain.model.UserRole

/** Mensagens PT-PT dos erros do domínio. */
@StringRes
fun AccessFailure.messageRes(): Int = when (this) {
    AccessFailure.EMAIL_BASE_MISSING -> R.string.failure_email_base_missing
    AccessFailure.INVALID_CREDENTIALS -> R.string.failure_invalid_credentials
    AccessFailure.ACCOUNT_DISABLED -> R.string.failure_account_disabled
    AccessFailure.NETWORK -> R.string.failure_network
    AccessFailure.TOO_MANY_ATTEMPTS -> R.string.failure_too_many_attempts
    AccessFailure.PERMISSION_DENIED -> R.string.failure_permission_denied
    AccessFailure.PROFILE_NOT_FOUND -> R.string.failure_profile_not_found
    AccessFailure.INACTIVE -> R.string.failure_inactive
    AccessFailure.ROLE_NOT_ALLOWED -> R.string.failure_role_not_allowed
    AccessFailure.SESSION_EXPIRED -> R.string.failure_session_expired
    AccessFailure.WEAK_PASSWORD -> R.string.failure_weak_password
    AccessFailure.UNKNOWN -> R.string.failure_unknown
}

@StringRes
fun UsernameError.messageRes(): Int = when (this) {
    UsernameError.REQUIRED -> R.string.error_username_required
    UsernameError.CONTAINS_AT -> R.string.error_username_contains_at
    UsernameError.INVALID -> R.string.error_username_invalid
}

@StringRes
fun NewPasswordError.messageRes(): Int = when (this) {
    NewPasswordError.TOO_SHORT -> R.string.error_password_too_short
    NewPasswordError.MISSING_LETTER -> R.string.error_password_missing_letter
    NewPasswordError.MISSING_DIGIT -> R.string.error_password_missing_digit
    NewPasswordError.CONFIRMATION_MISMATCH -> R.string.error_password_mismatch
}

/** Rótulo PT-PT do perfil (D-07). */
@StringRes
fun UserRole?.labelRes(): Int = when (this) {
    UserRole.TECHNICIAN -> R.string.role_technician
    UserRole.COMMERCIAL -> R.string.role_commercial
    UserRole.ADMIN -> R.string.role_admin
    UserRole.CLIENT -> R.string.role_client
    null -> R.string.role_unknown
}
