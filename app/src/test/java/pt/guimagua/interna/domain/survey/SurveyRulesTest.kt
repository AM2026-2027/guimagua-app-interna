package pt.guimagua.interna.domain.survey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus

class SurveyRulesTest {

    private val site = SurveyRules.sitePhotoPath("a1")

    @Test
    fun `survey files follow D-09 with fixed names`() {
        assertEquals("appointments/a1/survey/site.jpg", site)
        assertEquals("appointments/a1/survey/simulation.jpg", SurveyRules.simulationPath("a1"))
    }

    @Test
    fun `dimension input keeps digits and one decimal`() {
        assertEquals("8,5", SurveyRules.sanitizeDimension("8.5"))
        assertEquals("12,3", SurveyRules.sanitizeDimension("12,34m"))
        assertEquals("10", SurveyRules.sanitizeDimension("1a0"))
        assertEquals("4,", SurveyRules.sanitizeDimension("4,"))
    }

    @Test
    fun `dimensions are optional but must be between 1 and 50 metres`() {
        assertTrue(SurveyRules.isDimensionValid(""))
        assertTrue(SurveyRules.isDimensionValid("8,5"))
        assertTrue(SurveyRules.isDimensionValid("4,"))
        assertFalse(SurveyRules.isDimensionValid("0,5"))
        assertFalse(SurveyRules.isDimensionValid("51"))
        assertEquals(8.5, SurveyRules.parseDimension("8,5")!!, 0.0)
        assertNull(SurveyRules.parseDimension(" "))
    }

    @Test
    fun `dimension is formatted for the field without trailing zeros`() {
        assertEquals("10", SurveyRules.formatDimension(10.0))
        assertEquals("8,5", SurveyRules.formatDimension(8.5))
        assertEquals("", SurveyRules.formatDimension(null))
    }

    @Test
    fun `completion needs progress, project type, site photo and valid dimensions`() {
        val blockers = SurveyRules.blockers("a1", AppointmentStatus.SCHEDULED, Survey(), emptyList(), "60", "")

        assertEquals(
            listOf(
                SurveyBlocker.NOT_IN_PROGRESS,
                SurveyBlocker.PROJECT_TYPE_MISSING,
                SurveyBlocker.SITE_PHOTO_MISSING,
                SurveyBlocker.DIMENSIONS_INVALID,
            ),
            blockers,
        )
    }

    @Test
    fun `simulation is optional for completion`() {
        val blockers = SurveyRules.blockers(
            "a1",
            AppointmentStatus.IN_PROGRESS,
            Survey(projectType = ProjectType.RENOVATION),
            listOf(site),
            "",
            "",
        )

        assertTrue(blockers.isEmpty())
    }

    @Test
    fun `simulation needs the site photo and stops at the limit`() {
        val inProgress = AppointmentStatus.IN_PROGRESS
        assertEquals(SimulationBlocker.SITE_PHOTO_MISSING, SurveyRules.simulationBlocker("a1", inProgress, emptyList(), 0))
        assertEquals(SimulationBlocker.NOT_IN_PROGRESS, SurveyRules.simulationBlocker("a1", AppointmentStatus.COMPLETED, listOf(site), 0))
        assertNull(SurveyRules.simulationBlocker("a1", inProgress, listOf(site), SurveyRules.MAX_SIMULATIONS - 1))
        assertEquals(
            SimulationBlocker.LIMIT_REACHED,
            SurveyRules.simulationBlocker("a1", inProgress, listOf(site), SurveyRules.MAX_SIMULATIONS),
        )
        assertEquals(0, SurveyRules.remainingSimulations(SurveyRules.MAX_SIMULATIONS + 1))
    }

    @Test
    fun `prompt keeps the real space and carries the survey data`() {
        val prompt = SimulationPrompt.build(
            Survey(
                projectType = ProjectType.NEW_BUILD,
                poolShape = PoolShape.ROMAN_STEPS,
                lengthM = 8.0,
                widthM = 4.5,
                clientWishes = "Zona de praia e \"deck\"",
            ),
        )

        assertTrue(prompt.contains("newly built"))
        assertTrue(prompt.contains("Roman steps"))
        assertTrue(prompt.contains("8 m by 4.5 m"))
        assertTrue(prompt.contains("Keep everything else exactly as it is"))
        assertTrue(prompt.endsWith("\"Zona de praia e 'deck'\""))
    }

    @Test
    fun `prompt leaves out dimensions when only one is known and wishes when empty`() {
        val prompt = SimulationPrompt.build(Survey(projectType = ProjectType.RENOVATION, lengthM = 8.0, clientWishes = "  "))

        assertTrue(prompt.contains("renovated"))
        assertFalse(prompt.contains("measures"))
        assertFalse(prompt.contains("Client wishes"))
    }
}
