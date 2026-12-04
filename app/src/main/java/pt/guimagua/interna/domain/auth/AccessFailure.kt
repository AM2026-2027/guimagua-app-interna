package pt.guimagua.interna.domain.auth

/** Motivo por que a pessoa não entrou (ou saiu) da app. A UI mostra a mensagem PT-PT de cada um. */
enum class AccessFailure {
    /** Falta `staffEmailBase` no local.properties (D-16). */
    EMAIL_BASE_MISSING,
    INVALID_CREDENTIALS,
    /** Conta desativada no Firebase Auth. */
    ACCOUNT_DISABLED,
    NETWORK,
    TOO_MANY_ATTEMPTS,
    /** As regras do Firestore não deixam ler ou atualizar o perfil. */
    PERMISSION_DENIED,
    /** Não existe `users/{uid}` para a conta. */
    PROFILE_NOT_FOUND,
    /** `is_active: false`. */
    INACTIVE,
    /** Perfil que não é técnico nem comercial (D-18). */
    ROLE_NOT_ALLOWED,
    /** O Firebase pede um início de sessão recente para mudar a palavra-passe. */
    SESSION_EXPIRED,
    WEAK_PASSWORD,
    UNKNOWN,
}

fun AuthError.toAccessFailure(): AccessFailure = when (this) {
    AuthError.INVALID_CREDENTIALS -> AccessFailure.INVALID_CREDENTIALS
    AuthError.ACCOUNT_DISABLED -> AccessFailure.ACCOUNT_DISABLED
    AuthError.NETWORK -> AccessFailure.NETWORK
    AuthError.TOO_MANY_ATTEMPTS -> AccessFailure.TOO_MANY_ATTEMPTS
    AuthError.WEAK_PASSWORD -> AccessFailure.WEAK_PASSWORD
    AuthError.REQUIRES_RECENT_LOGIN -> AccessFailure.SESSION_EXPIRED
    AuthError.PERMISSION_DENIED -> AccessFailure.PERMISSION_DENIED
    AuthError.UNKNOWN -> AccessFailure.UNKNOWN
}
