package pt.guimagua.interna.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Datas da app: o negócio funciona no fuso de Lisboa e a interface está em PT-PT.
 * Usar sempre estas funções em vez de formatar datas diretamente nos ecrãs.
 */
object LisbonTime {
    val ZONE: ZoneId = ZoneId.of("Europe/Lisbon")
    private val LOCALE: Locale = Locale.forLanguageTag("pt-PT")

    private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE).withZone(ZONE)
    private val TIME = DateTimeFormatter.ofPattern("HH:mm", LOCALE).withZone(ZONE)
    private val DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", LOCALE).withZone(ZONE)
    private val DAY_HEADER = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", LOCALE)
    private val WEEKDAY_SHORT = DateTimeFormatter.ofPattern("EEE", LOCALE)

    /** Dia de hoje em Lisboa. */
    fun today(now: Instant = Instant.now()): LocalDate = now.atZone(ZONE).toLocalDate()

    /** Intervalo [início, fim) de um dia em Lisboa, para consultas por data (ex.: agenda do dia). */
    fun dayRange(day: LocalDate): ClosedOpenRange {
        val start = day.atStartOfDay(ZONE).toInstant()
        val end = day.plusDays(1).atStartOfDay(ZONE).toInstant()
        return ClosedOpenRange(start, end)
    }

    fun formatDate(instant: Instant): String = DATE.format(instant)

    fun formatTime(instant: Instant): String = TIME.format(instant)

    fun formatDateTime(instant: Instant): String = DATE_TIME.format(instant)

    /** Ex.: "quinta-feira, 4 de dezembro". */
    fun formatDayHeader(day: LocalDate): String = DAY_HEADER.format(day)

    /** Ex.: "SEG", "SÁB" (faixa dos dias da semana). */
    fun formatWeekdayShort(day: LocalDate): String = WEEKDAY_SHORT.format(day).removeSuffix(".").uppercase(LOCALE)

    data class ClosedOpenRange(val start: Instant, val endExclusive: Instant)
}
