package pt.guimagua.interna.data.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.PoolReading

/** Documento `pool_readings/{id}`. */
@IgnoreExtraProperties
data class PoolReadingDto(
    @DocumentId var id: String = "",
    @get:PropertyName("appointment_id") @set:PropertyName("appointment_id")
    var appointmentId: String = "",
    @get:PropertyName("pool_id") @set:PropertyName("pool_id")
    var poolId: String = "",
    @get:PropertyName("ph_level") @set:PropertyName("ph_level")
    var phLevel: Double = 0.0,
    @get:PropertyName("chlorine_ppm") @set:PropertyName("chlorine_ppm")
    var chlorinePpm: Double = 0.0,
    @get:PropertyName("temperature_c") @set:PropertyName("temperature_c")
    var temperatureC: Double = 0.0,
    @get:PropertyName("salinity_gl") @set:PropertyName("salinity_gl")
    var salinityGl: Double? = null,
    var timestamp: Timestamp? = null,
) {
    fun toDomain(): PoolReading = PoolReading(
        id = id,
        appointmentId = appointmentId,
        poolId = poolId,
        phLevel = phLevel,
        chlorinePpm = chlorinePpm,
        temperatureC = temperatureC,
        salinityGl = salinityGl,
        timestamp = timestamp?.toInstant(),
    )
}
