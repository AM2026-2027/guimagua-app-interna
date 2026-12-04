package pt.guimagua.interna.domain.intervention

import pt.guimagua.interna.domain.model.AppointmentStatus
import java.time.LocalDate

/** Tarefa da checklist com o resultado registado. */
data class ChecklistItem(val task: String, val done: Boolean)

/** Motivos para não deixar fazer o check-in. */
enum class StartBlocker {
    /** A visita já não está agendada (ex.: cancelada no backoffice ou já iniciada). */
    NOT_SCHEDULED,

    /** O check-in só se faz no dia da visita. */
    NOT_TODAY,

    /** O técnico já tem outra intervenção em curso. */
    ANOTHER_IN_PROGRESS,
}

object InterventionRules {
    /** Máximo de caracteres das notas do técnico (o mesmo das notas do agendamento no backoffice). */
    const val NOTES_MAX_LENGTH = 500

    /**
     * Checklist do serviço com os resultados. Os resultados guardam-se pelo texto da tarefa
     * (`checklist_results[tarefa]`), como o backoffice os lê; tarefas repetidas ou vazias são ignoradas.
     */
    fun checklist(template: List<String>, results: Map<String, Boolean>): List<ChecklistItem> =
        template.map(String::trim).filter(String::isNotEmpty).distinct()
            .map { task -> ChecklistItem(task, results[task] == true) }

    fun completedCount(items: List<ChecklistItem>): Int = items.count { it.done }

    /** Percentagem arredondada, como no backoffice (0 quando a checklist está vazia). */
    fun progressPercent(items: List<ChecklistItem>): Int =
        if (items.isEmpty()) 0 else Math.round(completedCount(items) * 100f / items.size)

    /** Só se escreve na intervenção (checklist e notas) enquanto está em curso. */
    fun isEditable(status: AppointmentStatus?): Boolean = status == AppointmentStatus.IN_PROGRESS

    /** Primeiro motivo que impede o check-in, ou `null` se pode avançar. */
    fun startBlocker(
        status: AppointmentStatus?,
        visitDay: LocalDate,
        today: LocalDate,
        otherInProgress: Boolean,
    ): StartBlocker? = when {
        status != AppointmentStatus.SCHEDULED -> StartBlocker.NOT_SCHEDULED
        visitDay != today -> StartBlocker.NOT_TODAY
        otherInProgress -> StartBlocker.ANOTHER_IN_PROGRESS
        else -> null
    }
}
