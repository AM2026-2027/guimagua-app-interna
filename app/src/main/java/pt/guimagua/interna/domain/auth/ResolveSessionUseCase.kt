package pt.guimagua.interna.domain.auth

import pt.guimagua.interna.domain.repository.AuthRepository
import javax.inject.Inject

sealed interface SessionResult {
    data object SignedOut : SessionResult
    data class Denied(val failure: AccessFailure) : SessionResult
    data class Allowed(val session: StaffSession) : SessionResult
}

/**
 * Ao abrir a app: se houver sessão guardada, volta a ler o perfil e a aplicar as regras de acesso.
 * Assim, uma conta desativada ou com o perfil alterado no backoffice deixa de entrar.
 * Sem rede, o Firestore responde com a cache (RNF-TEC01); se nem isso der, a sessão fica guardada
 * e a pessoa vê o login com o aviso de falta de ligação.
 */
class ResolveSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(): SessionResult {
        if (!authRepository.isSignedIn) return SessionResult.SignedOut

        val user = authRepository.currentStaffUser().getOrElse { error ->
            val failure = error.toAuthError().toAccessFailure()
            if (failure != AccessFailure.NETWORK) authRepository.signOut()
            return SessionResult.Denied(failure)
        }

        return when (val decision = decideAccess(user)) {
            is AccessDecision.Allowed -> SessionResult.Allowed(decision.session)
            is AccessDecision.Denied -> {
                authRepository.signOut()
                SessionResult.Denied(decision.failure)
            }
        }
    }
}
