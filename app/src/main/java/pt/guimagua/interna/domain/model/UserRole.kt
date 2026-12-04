package pt.guimagua.interna.domain.model

/** Perfil da conta (`users/{uid}.role`). No Firestore os valores estão em minúsculas `snake_case` (D-07). */
enum class UserRole(val firestoreValue: String) {
    ADMIN("admin"),
    CLIENT("client"),
    TECHNICIAN("technician"),
    COMMERCIAL("commercial");

    /** Só técnicos e comerciais usam a App Guimágua (D-18). */
    val canUseStaffApp: Boolean
        get() = this == TECHNICIAN || this == COMMERCIAL

    companion object {
        /** Devolve `null` para valores desconhecidos, em vez de rebentar a app. */
        fun fromFirestore(value: String?): UserRole? = entries.firstOrNull { it.firestoreValue == value }
    }
}
