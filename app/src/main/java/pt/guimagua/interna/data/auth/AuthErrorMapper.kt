package pt.guimagua.interna.data.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import pt.guimagua.interna.domain.auth.AuthError
import pt.guimagua.interna.domain.auth.AuthException

/** Converte as exceções do Firebase em erros do domínio, para a UI não depender do Firebase. */
internal object AuthErrorMapper {

    fun toAuthException(error: Throwable): AuthException = when (error) {
        is AuthException -> error
        else -> AuthException(toAuthError(error), error)
    }

    private fun toAuthError(error: Throwable): AuthError = when (error) {
        // A palavra-passe fraca é uma subclasse das credenciais inválidas: tem de vir primeiro.
        is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
        is FirebaseAuthInvalidCredentialsException -> AuthError.INVALID_CREDENTIALS
        is FirebaseAuthInvalidUserException ->
            if (error.errorCode == "ERROR_USER_DISABLED") AuthError.ACCOUNT_DISABLED else AuthError.INVALID_CREDENTIALS
        is FirebaseAuthRecentLoginRequiredException -> AuthError.REQUIRES_RECENT_LOGIN
        is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_ATTEMPTS
        is FirebaseNetworkException -> AuthError.NETWORK
        is FirebaseFirestoreException -> when (error.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> AuthError.PERMISSION_DENIED
            FirebaseFirestoreException.Code.UNAVAILABLE -> AuthError.NETWORK
            else -> AuthError.UNKNOWN
        }
        else -> AuthError.UNKNOWN
    }
}
