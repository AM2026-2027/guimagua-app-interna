package pt.guimagua.interna.domain.model

import java.time.Instant

/** Leitura físico-química registada numa visita (`pool_readings`). */
data class PoolReading(
    val id: String,
    val appointmentId: String,
    val poolId: String,
    val phLevel: Double,
    val chlorinePpm: Double,
    val temperatureC: Double,
    val salinityGl: Double?,
    val timestamp: Instant?,
)
