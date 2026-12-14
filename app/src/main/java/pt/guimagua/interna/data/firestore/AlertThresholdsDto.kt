package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.AlertThresholds

/** Documento `settings/alert_thresholds` (D-11). */
@IgnoreExtraProperties
data class AlertThresholdsDto(
    @get:PropertyName("ph_min") @set:PropertyName("ph_min")
    var phMin: Double? = null,
    @get:PropertyName("ph_max") @set:PropertyName("ph_max")
    var phMax: Double? = null,
    @get:PropertyName("chlorine_min_ppm") @set:PropertyName("chlorine_min_ppm")
    var chlorineMinPpm: Double? = null,
    @get:PropertyName("chlorine_max_ppm") @set:PropertyName("chlorine_max_ppm")
    var chlorineMaxPpm: Double? = null,
    @get:PropertyName("temperature_min_c") @set:PropertyName("temperature_min_c")
    var temperatureMinC: Double? = null,
    @get:PropertyName("temperature_max_c") @set:PropertyName("temperature_max_c")
    var temperatureMaxC: Double? = null,
    @get:PropertyName("sensor_tolerance_ph") @set:PropertyName("sensor_tolerance_ph")
    var sensorTolerancePh: Double? = null,
    @get:PropertyName("sensor_tolerance_chlorine_ppm") @set:PropertyName("sensor_tolerance_chlorine_ppm")
    var sensorToleranceChlorinePpm: Double? = null,
    @get:PropertyName("sensor_tolerance_temperature_c") @set:PropertyName("sensor_tolerance_temperature_c")
    var sensorToleranceTemperatureC: Double? = null,
    @get:PropertyName("sensor_tolerance_salinity_gl") @set:PropertyName("sensor_tolerance_salinity_gl")
    var sensorToleranceSalinityGl: Double? = null,
) {
    fun toDomain(): AlertThresholds = AlertThresholds(
        phMin = phMin,
        phMax = phMax,
        chlorineMinPpm = chlorineMinPpm,
        chlorineMaxPpm = chlorineMaxPpm,
        temperatureMinC = temperatureMinC,
        temperatureMaxC = temperatureMaxC,
        sensorTolerancePh = sensorTolerancePh,
        sensorToleranceChlorinePpm = sensorToleranceChlorinePpm,
        sensorToleranceTemperatureC = sensorToleranceTemperatureC,
        sensorToleranceSalinityGl = sensorToleranceSalinityGl,
    )
}
