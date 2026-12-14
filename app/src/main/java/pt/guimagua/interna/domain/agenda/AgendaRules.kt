package pt.guimagua.interna.domain.agenda

import pt.guimagua.interna.domain.model.AgendaVisit
import pt.guimagua.interna.domain.model.AppointmentStatus
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters

/** Contagens do dia, para o resumo no topo da agenda. */
data class DaySummary(
    val total: Int,
    val completed: Int,
    val inProgress: Int,
    val pending: Int,
) {
    /** Percentagem de visitas concluídas, arredondada para baixo (0 quando não há visitas). */
    val completedPercent: Int get() = if (total == 0) 0 else completed * 100 / total
}

/** Regras da agenda do técnico, iguais às da agenda do backoffice (`src/features/agenda/utils/schedule.js`). */
object AgendaRules {
    /** Duração usada quando o agendamento não tem `end_date` e o serviço não tem duração válida. */
    const val FALLBACK_DURATION_MIN = 60L

    /** Fim previsto: `end_date` quando existe e é posterior ao início; senão, início + duração do serviço; em último caso, 60 minutos. */
    fun expectedEnd(start: Instant, endDate: Instant?, serviceDurationMin: Int?): Instant {
        if (endDate != null && endDate.isAfter(start)) return endDate
        val minutes = serviceDurationMin?.takeIf { it > 0 }?.toLong() ?: FALLBACK_DURATION_MIN
        return start.plus(Duration.ofMinutes(minutes))
    }

    /** Ordem cronológica; em caso de empate, pelo id, para a lista não saltar entre atualizações. */
    fun chronological(visits: List<AgendaVisit>): List<AgendaVisit> =
        visits.sortedWith(compareBy<AgendaVisit> { it.start }.thenBy { it.appointmentId })

    /**
     * Os cancelados aparecem na lista mas não contam para o resumo. Um estado desconhecido conta como
     * pendente, para a visita não desaparecer das contas do técnico.
     */
    fun summarize(visits: List<AgendaVisit>): DaySummary {
        val active = visits.filter { it.status != AppointmentStatus.CANCELLED }
        val completed = active.count { it.status == AppointmentStatus.COMPLETED }
        val inProgress = active.count { it.status == AppointmentStatus.IN_PROGRESS }
        return DaySummary(
            total = active.size,
            completed = completed,
            inProgress = inProgress,
            pending = active.size - completed - inProgress,
        )
    }

    /** Dias da semana do dia indicado, de segunda a domingo. */
    fun weekOf(day: LocalDate): List<LocalDate> {
        val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (0L until 7L).map { monday.plusDays(it) }
    }

    /** Número da semana ISO (ex.: "Semana 43"). */
    fun isoWeekNumber(day: LocalDate): Int = day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
}
