package pt.guimagua.interna.domain.model

/**
 * Limiares de alerta da água (`settings/alert_thresholds`, D-11), editados pelo admin no backoffice.
 * Cada limite pode faltar enquanto o admin não o configurar; nesse caso não há aviso para esse valor.
 * As tolerâncias do sensor (D-22) são a diferença máxima entre a leitura manual e a telemetria.
 */
data class AlertThresholds(
    val phMin: Double?,
    val phMax: Double?,
    val chlorineMinPpm: Double?,
    val chlorineMaxPpm: Double?,
    val temperatureMinC: Double?,
    val temperatureMaxC: Double?,
    val sensorTolerancePh: Double? = null,
    val sensorToleranceChlorinePpm: Double? = null,
    val sensorToleranceTemperatureC: Double? = null,
    val sensorToleranceSalinityGl: Double? = null,
)
