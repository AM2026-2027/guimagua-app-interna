package pt.guimagua.interna.domain.auth

import pt.guimagua.interna.domain.model.StaffUser
import pt.guimagua.interna.domain.model.UserRole

/** Sessão aceite: perfil com acesso à app e se ainda tem de escolher palavra-passe (D-16). */
data class StaffSession(
    val user: StaffUser,
    val role: UserRole,
    val mustChangePassword: Boolean,
)

sealed interface AccessDecision {
    data class Allowed(val session: StaffSession) : AccessDecision
    data class Denied(val failure: AccessFailure) : AccessDecision
}

/**
 * Regras de acesso à App Guimágua (D-18): tem de existir `users/{uid}`, o perfil tem de ser
 * técnico ou comercial e a conta tem de estar ativa. O perfil é verificado antes do estado,
 * para um admin ou cliente ver sempre "sem acesso" e não "conta desativada".
 */
fun decideAccess(user: StaffUser?): AccessDecision {
    if (user == null) return AccessDecision.Denied(AccessFailure.PROFILE_NOT_FOUND)
    val role = user.role
    if (role == null || !role.canUseStaffApp) return AccessDecision.Denied(AccessFailure.ROLE_NOT_ALLOWED)
    if (!user.isActive) return AccessDecision.Denied(AccessFailure.INACTIVE)
    return AccessDecision.Allowed(StaffSession(user, role, user.mustChangePassword))
}
