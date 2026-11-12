package pt.guimagua.interna.domain.model

/** services.type (valores oficiais). */
enum class ServiceType(val value: String) {
    MAINTENANCE("maintenance"),
    REPAIR("repair"),
    COMMERCIAL_SURVEY("commercial_survey");

    companion object {
        fun fromValue(value: String?): ServiceType? = entries.firstOrNull { it.value == value }
    }
}

data class Service(
    val id: String,
    val name: String,
    val type: ServiceType,
    val defaultDurationMin: Int?,
    val isActive: Boolean
)
