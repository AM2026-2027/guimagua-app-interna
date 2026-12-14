package pt.guimagua.interna.domain.auth

/** Erros que a camada data devolve ao domínio (sem tipos do Firebase). */
enum class AuthError {
    INVALID_CREDENTIALS,
    ACCOUNT_DISABLED,
    NETWORK,
    TOO_MANY_ATTEMPTS,
    WEAK_PASSWORD,
    REQUIRES_RECENT_LOGIN,
    PERMISSION_DENIED,
    UNKNOWN,
}

/** Exceção com que os repositórios falham os `Result`. */
class AuthException(val error: AuthError, cause: Throwable? = null) : Exception(error.name, cause)

/** Lê o `AuthError` de uma falha; qualquer outra exceção conta como desconhecida. */
fun Throwable.toAuthError(): AuthError = (this as? AuthException)?.error ?: AuthError.UNKNOWN
