package pt.guimagua.interna.domain.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.guimagua.interna.domain.intervention.ClosureReadings
import pt.guimagua.interna.domain.intervention.ReadingKind
import pt.guimagua.interna.domain.model.AlertThresholds
import java.time.Instant

class SensorCheckRulesTest {

    private val now = Instant.parse("2026-12-10T15:00:00Z")
    private val telemetry = PoolTelemetry(
        poolId = "pool-1",
        phLevel = 7.4,
        chlorinePpm = 1.5,
        temperatureC = 27.0,
        salinityGl = null,
        source = "simulator",
        updatedAt = now.minusSeconds(4 * 60),
    )
    private val tolerances = SensorTolerances.DEFAULT

    @Test
    fun `readings within tolerance are ok, including the exact limit`() {
        val check = SensorCheckRules.check(ClosureReadings(7.7, 1.0, 29.0, null), telemetry, tolerances, now)

        assertEquals(SensorCheckStatus.OK, check.status)
        assertEquals(emptyList<ReadingKind>(), check.mismatches)
        assertEquals(telemetry, check.telemetry)
    }

    @Test
    fun `readings beyond tolerance are a possible sensor fault`() {
        val check = SensorCheckRules.check(ClosureReadings(7.8, 1.4, 24.5, 4.0), telemetry, tolerances, now)

        assertEquals(SensorCheckStatus.MISMATCH, check.status)
        // A salinidade não conta: o sensor não a envia nesta piscina.
        assertEquals(listOf(ReadingKind.PH, ReadingKind.TEMPERATURE), check.mismatches)
    }

    @Test
    fun `telemetry older than 30 minutes or missing is not compared`() {
        val old = telemetry.copy(updatedAt = now.minusSeconds(31 * 60))

        val stale = SensorCheckRules.check(ClosureReadings(8.0, 3.0, 40.0, null), old, tolerances, now)
        val missing = SensorCheckRules.check(ClosureReadings(8.0, 3.0, 40.0, null), null, tolerances, now)

        assertEquals(SensorCheckStatus.UNAVAILABLE, stale.status)
        assertNull(stale.telemetry)
        assertEquals(SensorCheckStatus.UNAVAILABLE, missing.status)
        assertEquals(SensorCheckStatus.OK, SensorCheckRules.check(ClosureReadings(7.4, 1.5, 27.0, null), telemetry.copy(updatedAt = now.minusSeconds(30 * 60)), tolerances, now).status)
    }

    @Test
    fun `live warning only when the typed value is beyond tolerance`() {
        assertEquals(7.4, SensorCheckRules.differingSensorValue(ReadingKind.PH, 7.9, telemetry, tolerances, now))
        assertNull(SensorCheckRules.differingSensorValue(ReadingKind.PH, 7.6, telemetry, tolerances, now))
        assertNull(SensorCheckRules.differingSensorValue(ReadingKind.PH, null, telemetry, tolerances, now))
        assertNull(SensorCheckRules.differingSensorValue(ReadingKind.SALINITY, 4.0, telemetry, tolerances, now))
    }

    @Test
    fun `tolerances come from the admin settings, with defaults for missing or invalid values`() {
        val thresholds = AlertThresholds(
            phMin = 7.2, phMax = 7.6, chlorineMinPpm = 1.0, chlorineMaxPpm = 2.0, temperatureMinC = 22.0, temperatureMaxC = 30.0,
            sensorTolerancePh = 0.2,
            sensorToleranceChlorinePpm = 0.0,
            sensorToleranceTemperatureC = 9.0,
            sensorToleranceSalinityGl = null,
        )

        assertEquals(SensorTolerances(ph = 0.2, chlorine = 0.5, temperature = 2.0, salinity = 0.5), SensorTolerances.from(thresholds))
        assertEquals(SensorTolerances.DEFAULT, SensorTolerances.from(null))
    }

    @Test
    fun `metric names match the data model`() {
        assertEquals(listOf("ph", "chlorine", "temperature", "salinity"), ReadingKind.entries.map(SensorCheckRules::metricName))
    }
}
