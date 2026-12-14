package pt.guimagua.interna.ui.agenda

import pt.guimagua.interna.domain.agenda.AgendaRules
import pt.guimagua.interna.domain.agenda.DayAgenda
import pt.guimagua.interna.domain.model.DataError
import java.time.LocalDate

data class AgendaUiState(
    /** Hoje em Lisboa. A faixa mostra a semana deste dia. */
    val today: LocalDate,
    val selectedDay: LocalDate = today,
    val staffName: String? = null,
    val isLoading: Boolean = true,
    val agenda: DayAgenda? = null,
    val failure: DataError? = null,
) {
    val weekDays: List<LocalDate> get() = AgendaRules.weekOf(today)
    val weekNumber: Int get() = AgendaRules.isoWeekNumber(selectedDay)
    val isToday: Boolean get() = selectedDay == today
}
