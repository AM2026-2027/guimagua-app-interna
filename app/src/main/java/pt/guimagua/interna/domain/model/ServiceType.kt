package pt.guimagua.interna.domain.model

/** Tipo de serviço do catálogo (`services.type`, D-07). */
enum class ServiceType(val firestoreValue: String) {
    MAINTENANCE("maintenance"),
    REPAIR("repair"),
    COMMERCIAL_SURVEY("commercial_survey");

    companion object {
        fun fromFirestore(value: String?): ServiceType? = entries.firstOrNull { it.firestoreValue == value }
    }
}
