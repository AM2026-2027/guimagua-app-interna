package pt.guimagua.interna.domain.auth

import pt.guimagua.interna.domain.repository.AuthRepository
import javax.inject.Inject

sealed interface ChangePasswordResult {
    data class Invalid(val error: NewPasswordError) : ChangePasswordResult
    data class Failed(val failure: AccessFailure) : ChangePasswordResult
    /** A sessão terminou (ex.: o Firebase pediu um início de sessão recente); voltar ao login. */
    data class SignedOut(val failure: AccessFailure) : ChangePasswordResult
    data class Changed(val session: StaffSession) : ChangePasswordResult
}

/** Palavra-passe obrigatória no primeiro acesso ou depois de uma reposição pelo admin (D-16). */
class ChangePasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(newPassword: String, confirmation: String): ChangePasswordResult {
        PasswordRules.validate(newPassword, confirmation)?.let { return ChangePasswordResult.Invalid(it) }

        authRepository.changePassword(newPassword).onFailure { error ->
            val failure = error.toAuthError().toAccessFailure()
            if (failure == AccessFailure.SESSION_EXPIRED) {
                authRepository.signOut()
                return ChangePasswordResult.SignedOut(failure)
            }
            return ChangePasswordResult.Failed(failure)
        }

        // Relê o perfil para saber para que início seguir; o campo já foi posto a false.
        val user = authRepository.currentStaffUser().getOrElse { error ->
            return ChangePasswordResult.Failed(error.toAuthError().toAccessFailure())
        }
        return when (val decision = decideAccess(user)) {
            is AccessDecision.Allowed -> ChangePasswordResult.Changed(decision.session.copy(mustChangePassword = false))
            is AccessDecision.Denied -> {
                authRepository.signOut()
                ChangePasswordResult.SignedOut(decision.failure)
            }
        }
    }
}
