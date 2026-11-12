package pt.guimagua.interna.domain.model

/** Utilizador da app (users/{uid}). role é null se o perfil não pode usar esta app. */
data class User(
    val id: String,
    val email: String,
    val name: String,
    val role: UserRole?,
    val isActive: Boolean,
    val specialties: List<String> = emptyList(),
    val phone: String? = null,
    val vehiclePlate: String? = null
) {
    /** Só entra quem está ativo e tem perfil de técnico ou comercial. */
    val canUseApp: Boolean get() = isActive && role != null
}
