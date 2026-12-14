package pt.guimagua.interna.domain.auth

import pt.guimagua.interna.domain.repository.AuthRepository
import javax.inject.Inject

sealed interface SignInResult {
    data class InvalidInput(val usernameError: UsernameError?, val passwordMissing: Boolean) : SignInResult
    data class Denied(val failure: AccessFailure) : SignInResult
    data class Allowed(val session: StaffSession) : SignInResult
}

/**
 * Início de sessão com `username` (D-16): valida o formulário, monta o email, autentica,
 * lê o perfil e aplica as regras de acesso (D-18). Se a conta não puder entrar, a sessão
 * do Firebase é terminada logo, para não ficar uma sessão a meio.
 */
class SignInUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val appConfig: AppConfig,
) {
    suspend operator fun invoke(usernameInput: String, password: String): SignInResult {
        val username = StaffCredentials.normalizeUsername(usernameInput)
        val usernameError = StaffCredentials.validateUsername(username)
        val passwordMissing = password.isEmpty()
        if (usernameError != null || passwordMissing) {
            return SignInResult.InvalidInput(usernameError, passwordMissing)
        }

        val email = StaffCredentials.staffEmailFor(username, appConfig.staffEmailBase)
            ?: return SignInResult.Denied(AccessFailure.EMAIL_BASE_MISSING)

        authRepository.signIn(email, password).onFailure { error ->
            return SignInResult.Denied(error.toAuthError().toAccessFailure())
        }

        val user = authRepository.currentStaffUser().getOrElse { error ->
            authRepository.signOut()
            return SignInResult.Denied(error.toAuthError().toAccessFailure())
        }

        return when (val decision = decideAccess(user)) {
            is AccessDecision.Allowed -> SignInResult.Allowed(decision.session)
            is AccessDecision.Denied -> {
                authRepository.signOut()
                SignInResult.Denied(decision.failure)
            }
        }
    }
}
