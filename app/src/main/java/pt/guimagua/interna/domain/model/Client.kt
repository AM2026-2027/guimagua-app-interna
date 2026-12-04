package pt.guimagua.interna.domain.model

/** Cliente proprietário (`clients`). */
data class Client(
    val id: String,
    val userId: String?,
    val name: String,
    val email: String,
    val phone: String,
    val address: String,
    val isActive: Boolean,
)
