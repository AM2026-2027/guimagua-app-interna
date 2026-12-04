package pt.guimagua.interna.core.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class LisbonTimeTest {

    @Test
    fun formatsInLisbonTimeZoneInWinter() {
        // Em dezembro Lisboa está em UTC+0.
        val instant = Instant.parse("2026-12-04T09:30:00Z")
        assertEquals("04/12/2026", LisbonTime.formatDate(instant))
        assertEquals("09:30", LisbonTime.formatTime(instant))
    }

    @Test
    fun formatsInLisbonTimeZoneInSummer() {
        // Em julho Lisboa está em UTC+1: 23:30 UTC já é o dia seguinte.
        val instant = Instant.parse("2026-07-14T23:30:00Z")
        assertEquals("15/07/2026 00:30", LisbonTime.formatDateTime(instant))
        assertEquals(LocalDate.of(2026, 7, 15), LisbonTime.today(instant))
    }

    @Test
    fun dayRangeCoversTheLisbonDay() {
        val range = LisbonTime.dayRange(LocalDate.of(2026, 7, 15))
        assertEquals(Instant.parse("2026-07-14T23:00:00Z"), range.start)
        assertEquals(Instant.parse("2026-07-15T23:00:00Z"), range.endExclusive)
    }

    @Test
    fun dayRangeHandlesDaylightSavingChange() {
        // 29/03/2026: a hora muda e o dia tem 23 horas.
        val range = LisbonTime.dayRange(LocalDate.of(2026, 3, 29))
        assertEquals(Duration.ofHours(23), Duration.between(range.start, range.endExclusive))
    }

    @Test
    fun formatsDayHeaderInPortuguese() {
        assertEquals("sexta-feira, 4 de dezembro", LisbonTime.formatDayHeader(LocalDate.of(2026, 12, 4)))
    }
}
