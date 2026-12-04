package pt.guimagua.interna.domain.model

/** Piscina de um cliente (`pools`). */
data class Pool(
    val id: String,
    val clientId: String,
    val name: String,
    val localAddress: String,
    /** Formato `LxP` (ex.: `12x5`). */
    val dimensions: String,
    val volumeM3: Double,
    val treatmentType: String,
    val equipment: List<String>,
    val notes: String?,
    val isActive: Boolean,
)
