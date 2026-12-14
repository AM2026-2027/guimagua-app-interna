package pt.guimagua.interna.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.AlertThresholds

class ReadingRulesTest {

    private val thresholds = AlertThresholds(
        phMin = 7.2, phMax = 7.6,
        chlorineMinPpm = 1.0, chlorineMaxPpm = 2.0,
        temperatureMinC = null, temperatureMaxC = null,
    )

    @Test
    fun parsesCommaOrDot() {
        assertEquals(7.35, ReadingRules.parse("7,35")!!, 1e-9)
        assertEquals(7.35, ReadingRules.parse(" 7.35 ")!!, 1e-9)
        assertNull(ReadingRules.parse("abc"))
        assertNull(ReadingRules.parse("NaN"))
    }

    @Test
    fun sanitizeKeepsDigitsAndOneSeparator() {
        assertEquals("7,35", ReadingRules.sanitize("7.35"))
        assertEquals("7,3", ReadingRules.sanitize("7,3,5".take(4)))
        assertEquals("123,45", ReadingRules.sanitize("1a2b3,4.5x6"))
    }

    @Test
    fun validatesTheDictionaryRanges() {
        assertNull(ReadingRules.validate(ReadingKind.PH, "7,4"))
        assertEquals(ReadingError.OUT_OF_RANGE, ReadingRules.validate(ReadingKind.PH, "6,5"))
        assertEquals(ReadingError.OUT_OF_RANGE, ReadingRules.validate(ReadingKind.CHLORINE, "3,5"))
        assertEquals(ReadingError.OUT_OF_RANGE, ReadingRules.validate(ReadingKind.TEMPERATURE, "46"))
        assertNull(ReadingRules.validate(ReadingKind.TEMPERATURE, "0"))
        assertEquals(ReadingError.NOT_A_NUMBER, ReadingRules.validate(ReadingKind.PH, ","))
    }

    @Test
    fun blankIsOnlyAnErrorWhenRequired() {
        assertNull(ReadingRules.validate(ReadingKind.PH, ""))
        assertEquals(ReadingError.REQUIRED, ReadingRules.validate(ReadingKind.PH, "", requireValue = true))
        assertNull(ReadingRules.validate(ReadingKind.SALINITY, "", requireValue = true))
    }

    @Test
    fun warnsOutsideTheAdminThresholds() {
        assertTrue(ReadingRules.isOutsideIdeal(ReadingKind.PH, "7,8", thresholds))
        assertFalse(ReadingRules.isOutsideIdeal(ReadingKind.PH, "7,4", thresholds))
        // Sem limiar configurado para a temperatura, não há aviso.
        assertFalse(ReadingRules.isOutsideIdeal(ReadingKind.TEMPERATURE, "40", thresholds))
        // Um valor inválido é erro, não aviso.
        assertFalse(ReadingRules.isOutsideIdeal(ReadingKind.PH, "9", thresholds))
        assertFalse(ReadingRules.isOutsideIdeal(ReadingKind.PH, "7,8", null))
    }

    @Test
    fun idealRangeIgnoresIncompleteOrInvertedThresholds() {
        assertEquals(7.2..7.6, ReadingRules.idealRange(ReadingKind.PH, thresholds))
        assertNull(ReadingRules.idealRange(ReadingKind.TEMPERATURE, thresholds))
        assertNull(ReadingRules.idealRange(ReadingKind.PH, thresholds.copy(phMin = 8.0)))
    }

    @Test
    fun phStepperStartsAtSevenFourAndStaysInRange() {
        assertEquals("7,5", ReadingRules.stepPh("", 1))
        assertEquals("7,25", ReadingRules.stepPh("7,35", -1))
        assertEquals("8,2", ReadingRules.stepPh("8,15", 1))
        assertEquals("6,8", ReadingRules.stepPh("6,8", -1))
    }

    @Test
    fun formatsWithCommaAndNoTrailingZeros() {
        assertEquals("7,4", ReadingRules.format(7.40))
        assertEquals("1,25", ReadingRules.format(1.25))
        assertEquals("27", ReadingRules.format(27.0))
    }
}
