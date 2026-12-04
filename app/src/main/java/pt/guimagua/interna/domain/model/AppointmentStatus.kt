package pt.guimagua.interna.domain.model

/** Estado de um agendamento (`appointments.status`, D-07). */
enum class AppointmentStatus(val firestoreValue: String) {
    SCHEDULED("scheduled"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromFirestore(value: String?): AppointmentStatus? = entries.firstOrNull { it.firestoreValue == value }
    }
}
