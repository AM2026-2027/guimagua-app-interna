package pt.guimagua.interna.domain.model

/**
 * Perfis que podem usar a app. Vem de users/{uid}.role (sem Custom Claims nem Cloud Functions).
 * "admin", "client" ou valores desconhecidos devolvem null -> "Acesso Negado".
 */
enum class UserRole(val value: String) {
    TECHNICIAN("technician"),
    COMMERCIAL("commercial");

    companion object {
        fun fromValue(value: String?): UserRole? = entries.firstOrNull { it.value == value }
    }
}
