package pt.guimagua.interna.domain.usecase

import pt.guimagua.interna.domain.error.InvalidCredentialsException
import pt.guimagua.interna.domain.model.User
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.domain.repository.AuthRepository
import pt.guimagua.interna.domain.repository.UserRepository
import javax.inject.Inject

sealed interface SignInResult {
    data class Success(val user: User, val role: UserRole) : SignInResult
    object InvalidCredentials : SignInResult

    /** Conta inexistente em users/, inativa, ou com perfil admin/client. A sessão é terminada. */
    object AccessDenied : SignInResult
    data class Failure(val cause: Throwable) : SignInResult
}

/**
 * Autentica no Firebase Auth e valida o acesso (RBAC) lendo users/{uid}.
 * Custa 1 leitura de Firestore por login.
 */
class SignInUseCase @Inject constructor(
    private val auth: AuthRepository,
    private val users: UserRepository
) {
    suspend operator fun invoke(email: String, password: String): SignInResult {
        val uid = auth.signIn(email.trim(), password).getOrElse { error ->
            return if (error is InvalidCredentialsException) SignInResult.InvalidCredentials
            else SignInResult.Failure(error)
        }

        val user = try {
            users.getUser(uid)
        } catch (e: Exception) {
            auth.signOut()
            return SignInResult.Failure(e)
        }

        val role = user?.role
        if (user == null || !user.canUseApp || role == null) {
            auth.signOut()
            return SignInResult.AccessDenied
        }
        return SignInResult.Success(user, role)
    }
}
