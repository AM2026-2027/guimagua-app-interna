package pt.guimagua.interna.domain.model

import java.time.Instant

/** Leitura da água (coleção pool_readings). timestamp é null até o servidor o definir. */
data class PoolReading(
    val id: String = "",
    val appointmentId: String,
    val poolId: String,
    val phLevel: Double?,
    val chlorinePpm: Double?,
    val temperatureC: Double?,
    val salinityGl: Double? = null,
    val timestamp: Instant? = null
)

data class ConsumableUsed(
    val consumableId: String,
    val quantityUsed: Double
)

/** Vistoria comercial (mapa appointments.survey, campo novo). */
data class SiteSurvey(
    val lengthM: Double?,
    val widthM: Double?,
    val shallowDepthM: Double?,
    val deepDepthM: Double?,
    val estimatedVolumeM3: Double?,
    val viabilityChecklist: Map<String, Boolean> = emptyMap(),
    val fieldNotes: String = "",
    val projectTags: List<String> = emptyList()
)
