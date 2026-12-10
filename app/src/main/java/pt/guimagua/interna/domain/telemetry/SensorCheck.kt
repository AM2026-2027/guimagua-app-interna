package pt.guimagua.interna.domain.telemetry

import pt.guimagua.interna.domain.intervention.ClosureReadings
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.model.AlertThresholds
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

/** Valor atual do sensor da piscina (`pool_telemetry/{poolId}`, D-22). Cada valor pode faltar. */
data class PoolTelemetry(
    val poolId: String,
    val phLevel: Double?,
    val chlorinePpm: Double?,
    val temperatureC: Double?,
    val salinityGl: Double?,
    /** `simulator` nesta fase, `sensor` quando houver sensores. */
    val source: String,
    val updatedAt: Instant?,
) {
    fun valueOf(kind: ReadingKind): Double? = when (kind) {
        ReadingKind.PH -> phLevel
        ReadingKind.CHLORINE -> chlorinePpm
        ReadingKind.TEMPERATURE -> temperatureC
        ReadingKind.SALINITY -> salinityGl
    }
}

/** Diferença máxima entre a leitura manual e o sensor (D-22), editada pelo admin no backoffice. */
data class SensorTolerances(
    val ph: Double,
    val chlorine: Double,
    val temperature: Double,
    val salinity: Double,
) {
    fun valueOf(kind: ReadingKind): Double = when (kind) {
        ReadingKind.PH -> ph
        ReadingKind.CHLORINE -> chlorine
        ReadingKind.TEMPERATURE -> temperature
        ReadingKind.SALINITY -> salinity
    }

    companion object {
        val DEFAULT = SensorTolerances(ph = 0.3, chlorine = 0.5, temperature = 2.0, salinity = 0.5)

        /** Máximo aceite para cada tolerância (o mesmo do backoffice). */
        val MAX = SensorTolerances(ph = 1.0, chlorine = 1.0, temperature = 5.0, salinity = 2.0)

        /** Tolerâncias dos limiares; a que faltar ou for inválida usa o valor inicial. */
        fun from(thresholds: AlertThresholds?): SensorTolerances {
            fun pick(value: Double?, kind: ReadingKind): Double =
                value?.takeIf { it.isFinite() && it > 0 && it <= MAX.valueOf(kind) } ?: DEFAULT.valueOf(kind)
            return SensorTolerances(
                ph = pick(thresholds?.sensorTolerancePh, ReadingKind.PH),
                chlorine = pick(thresholds?.sensorToleranceChlorinePpm, ReadingKind.CHLORINE),
                temperature = pick(thresholds?.sensorToleranceTemperatureC, ReadingKind.TEMPERATURE),
                salinity = pick(thresholds?.sensorToleranceSalinityGl, ReadingKind.SALINITY),
            )
        }
    }
}

enum class SensorCheckStatus(val firestoreValue: String) {
    /** Leituras dentro da tolerância. */
    OK("ok"),

    /** Pelo menos um valor longe do sensor: possível avaria do sensor. */
    MISMATCH("mismatch"),

    /** Sem telemetria com 30 minutos ou menos: não se compara. */
    UNAVAILABLE("unavailable"),
}

/** Resultado gravado em `pool_readings.telemetry_check`. */
data class SensorCheck(
    val status: SensorCheckStatus,
    val mismatches: List<ReadingKind>,
    /** Valores do sensor no momento do fecho (`null` se não havia telemetria recente). */
    val telemetry: PoolTelemetry?,
    val tolerances: SensorTolerances,
)

object SensorCheckRules {
    /** A telemetria só conta se tiver no máximo 30 minutos (6 envios do simulador). */
    val MAX_AGE: Duration = Duration.ofMinutes(30)

    /** Nome do valor no Firestore (`telemetry_check.metrics`). */
    fun metricName(kind: ReadingKind): String = when (kind) {
        ReadingKind.PH -> "ph"
        ReadingKind.CHLORINE -> "chlorine"
        ReadingKind.TEMPERATURE -> "temperature"
        ReadingKind.SALINITY -> "salinity"
    }

    /** Telemetria recente (no máximo 30 minutos), ou `null`. Com o relógio do telemóvel atrasado, conta como recente. */
    fun fresh(telemetry: PoolTelemetry?, now: Instant): PoolTelemetry? {
        val updatedAt = telemetry?.updatedAt ?: return null
        return telemetry.takeIf { Duration.between(updatedAt, now) <= MAX_AGE }
    }

    /**
     * Valor do sensor quando a leitura manual passa a tolerância (para o aviso ao técnico), ou `null`.
     * Sem telemetria recente, sem valor do sensor ou sem leitura manual não há aviso.
     */
    fun differingSensorValue(
        kind: ReadingKind,
        manual: Double?,
        telemetry: PoolTelemetry?,
        tolerances: SensorTolerances,
        now: Instant,
    ): Double? {
        val sensor = fresh(telemetry, now)?.valueOf(kind) ?: return null
        if (manual == null) return null
        return sensor.takeIf { differs(manual, it, tolerances.valueOf(kind)) }
    }

    /** Comparação no fecho, com as leituras já validadas. */
    fun check(readings: ClosureReadings, telemetry: PoolTelemetry?, tolerances: SensorTolerances, now: Instant): SensorCheck {
        val current = fresh(telemetry, now)
            ?: return SensorCheck(SensorCheckStatus.UNAVAILABLE, emptyList(), null, tolerances)
        val manual = mapOf(
            ReadingKind.PH to readings.ph,
            ReadingKind.CHLORINE to readings.chlorine,
            ReadingKind.TEMPERATURE to readings.temperature,
            ReadingKind.SALINITY to readings.salinity,
        )
        val mismatches = ReadingKind.entries.filter { kind ->
            val value = manual[kind]
            val sensor = current.valueOf(kind)
            value != null && sensor != null && differs(value, sensor, tolerances.valueOf(kind))
        }
        val status = if (mismatches.isEmpty()) SensorCheckStatus.OK else SensorCheckStatus.MISMATCH
        return SensorCheck(status, mismatches, current, tolerances)
    }

    // A margem evita que 7,7 − 7,4 conte como mais de 0,3 por causa dos arredondamentos dos números decimais.
    private fun differs(manual: Double, sensor: Double, tolerance: Double): Boolean = abs(manual - sensor) > tolerance + EPSILON

    private const val EPSILON = 1e-9
}
