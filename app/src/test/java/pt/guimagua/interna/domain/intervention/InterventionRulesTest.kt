package pt.guimagua.interna.domain.intervention

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus
import java.time.LocalDate

class InterventionRulesTest {

    private val today = LocalDate.of(2026, 10, 24)

    @Test
    fun checklistKeepsTemplateOrderAndReadsResultsByTaskText() {
        val items = InterventionRules.checklist(
            template = listOf("Inspeção visual", " Limpeza do fundo ", "", "Inspeção visual", "Contralavagem"),
            results = mapOf("Inspeção visual" to true, "Contralavagem" to false, "Tarefa antiga" to true),
        )
        assertEquals(
            listOf(
                ChecklistItem("Inspeção visual", true),
                ChecklistItem("Limpeza do fundo", false),
                ChecklistItem("Contralavagem", false),
            ),
            items,
        )
        assertEquals(1, InterventionRules.completedCount(items))
        assertEquals(33, InterventionRules.progressPercent(items))
    }

    @Test
    fun emptyChecklistIsZeroPercent() {
        assertEquals(0, InterventionRules.progressPercent(emptyList()))
    }

    @Test
    fun onlyInProgressIsEditable() {
        assertTrue(InterventionRules.isEditable(AppointmentStatus.IN_PROGRESS))
        assertFalse(InterventionRules.isEditable(AppointmentStatus.SCHEDULED))
        assertFalse(InterventionRules.isEditable(AppointmentStatus.COMPLETED))
        assertFalse(InterventionRules.isEditable(null))
    }

    @Test
    fun startBlockers() {
        assertNull(InterventionRules.startBlocker(AppointmentStatus.SCHEDULED, today, today, otherInProgress = false))
        assertEquals(
            StartBlocker.NOT_SCHEDULED,
            InterventionRules.startBlocker(AppointmentStatus.CANCELLED, today, today, otherInProgress = false),
        )
        assertEquals(
            StartBlocker.NOT_TODAY,
            InterventionRules.startBlocker(AppointmentStatus.SCHEDULED, today.plusDays(1), today, otherInProgress = false),
        )
        assertEquals(
            StartBlocker.ANOTHER_IN_PROGRESS,
            InterventionRules.startBlocker(AppointmentStatus.SCHEDULED, today, today, otherInProgress = true),
        )
    }
}
