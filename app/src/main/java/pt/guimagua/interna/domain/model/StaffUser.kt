package pt.guimagua.interna.domain.model

/** Conta da equipa (`users/{uid}`). O `id` é o `uid` do Firebase Auth. */
data class StaffUser(
    val id: String,
    val email: String,
    val name: String,
    /** `null` quando o valor guardado não é um perfil conhecido. */
    val role: UserRole?,
    val username: String,
    val phone: String,
    val specialties: List<String>,
    val isActive: Boolean,
    /** D-16: obriga a escolher uma palavra-passe nova no próximo início de sessão. */
    val mustChangePassword: Boolean,
)
