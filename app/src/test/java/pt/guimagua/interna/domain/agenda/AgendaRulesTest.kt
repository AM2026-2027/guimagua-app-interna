package pt.guimagua.interna.domain.agenda

import org.junit.Assert.assertEquals
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus
import java.time.Instant
import java.time.LocalDate

class AgendaRulesTest {

    private val start = Instant.parse("2026-10-24T09:00:00Z")

    @Test
    fun expectedEndUsesEndDateWhenAfterStart() {
        val end = Instant.parse("2026-10-24T10:15:00Z")
        assertEquals(end, AgendaRules.expectedEnd(start, end, serviceDurationMin = 30))
    }

    @Test
    fun expectedEndFallsBackToServiceDuration() {
        assertEquals(Instant.parse("2026-10-24T09:45:00Z"), AgendaRules.expectedEnd(start, null, serviceDurationMin = 45))
        // Um end_date igual ou anterior ao início é ignorado, como no backoffice.
        assertEquals(Instant.parse("2026-10-24T09:45:00Z"), AgendaRules.expectedEnd(start, start, serviceDurationMin = 45))
    }

    @Test
    fun expectedEndFallsBackToSixtyMinutes() {
        assertEquals(Instant.parse("2026-10-24T10:00:00Z"), AgendaRules.expectedEnd(start, null, serviceDurationMin = null))
        assertEquals(Instant.parse("2026-10-24T10:00:00Z"), AgendaRules.expectedEnd(start, null, serviceDurationMin = 0))
    }

    @Test
    fun chronologicalOrdersByStartThenId() {
        val visits = listOf(
            visit("c", "2026-10-24T14:00:00Z"),
            visit("b", "2026-10-24T09:00:00Z"),
            visit("a", "2026-10-24T09:00:00Z"),
        )
        assertEquals(listOf("a", "b", "c"), AgendaRules.chronological(visits).map { it.appointmentId })
    }

    @Test
    fun summaryIgnoresCancelledAndCountsUnknownAsPending() {
        val visits = listOf(
            visit("1", status = AppointmentStatus.COMPLETED),
            visit("2", status = AppointmentStatus.IN_PROGRESS),
            visit("3", status = AppointmentStatus.SCHEDULED),
            visit("4", status = null),
            visit("5", status = AppointmentStatus.CANCELLED),
        )
        val summary = AgendaRules.summarize(visits)
        assertEquals(DaySummary(total = 4, completed = 1, inProgress = 1, pending = 2), summary)
        assertEquals(25, summary.completedPercent)
    }

    @Test
    fun emptyDayIsZeroPercent() {
        assertEquals(0, AgendaRules.summarize(emptyList()).completedPercent)
    }

    @Test
    fun weekRunsFromMondayToSunday() {
        // 24/10/2026 é um sábado.
        val week = AgendaRules.weekOf(LocalDate.of(2026, 10, 24))
        assertEquals(LocalDate.of(2026, 10, 19), week.first())
        assertEquals(LocalDate.of(2026, 10, 25), week.last())
        assertEquals(7, week.size)
        assertEquals(week, AgendaRules.weekOf(LocalDate.of(2026, 10, 19)))
    }

    @Test
    fun isoWeekNumber() {
        assertEquals(43, AgendaRules.isoWeekNumber(LocalDate.of(2026, 10, 24)))
        assertEquals(53, AgendaRules.isoWeekNumber(LocalDate.of(2027, 1, 1)))
    }
}
