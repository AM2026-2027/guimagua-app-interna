package pt.guimagua.interna.domain.survey

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.AppointmentStatus

class SurveyUseCasesTest {

    private val repository = FakeSurveyRepository()
    private val generator = FakeSimulationGenerator()
    private val site = SurveyRules.sitePhotoPath("a1")
    private val form = SurveyForm(
        survey = Survey(projectType = ProjectType.NEW_BUILD, poolShape = PoolShape.RECTANGULAR),
        lengthInput = "8,5",
        widthInput = "4",
        clientWishes = "  Zona de praia  ",
    )

    @Test
    fun `completes with the parsed form in one write`() {
        val result = CompleteSurveyUseCase(repository)("a1", AppointmentStatus.IN_PROGRESS, listOf(site), form)

        assertEquals(CompleteSurveyResult.Completed, result)
        val (id, survey) = repository.completed.single()
        assertEquals("a1", id)
        assertEquals(ProjectType.NEW_BUILD, survey.projectType)
        assertEquals(8.5, survey.lengthM!!, 0.0)
        assertEquals(4.0, survey.widthM!!, 0.0)
        assertEquals("Zona de praia", survey.clientWishes)
    }

    @Test
    fun `does not complete without the site photo`() {
        val result = CompleteSurveyUseCase(repository)("a1", AppointmentStatus.IN_PROGRESS, emptyList(), form)

        assertEquals(CompleteSurveyResult.Blocked(listOf(SurveyBlocker.SITE_PHOTO_MISSING)), result)
        assertTrue(repository.completed.isEmpty())
    }

    @Test
    fun `generates from the site photo and counts the simulation`() = runBlocking {
        val result = GenerateSimulationUseCase(generator, repository)("a1", AppointmentStatus.IN_PROGRESS, listOf(site), form)

        assertEquals(SimulationResult.Generated("/cache/simulation.jpg"), result)
        val (photo, prompt) = generator.requests.single()
        assertEquals(site, photo)
        assertTrue(prompt.contains("8.5 m by 4 m"))
        assertEquals(1, repository.simulationsRecorded)
    }

    @Test
    fun `failed generation is not counted`() = runBlocking {
        generator.result = Result.failure(SimulationException(SimulationError.QUOTA))

        val result = GenerateSimulationUseCase(generator, repository)("a1", AppointmentStatus.IN_PROGRESS, listOf(site), form)

        assertEquals(SimulationResult.Failed(SimulationError.QUOTA), result)
        assertEquals(0, repository.simulationsRecorded)
    }

    @Test
    fun `stops at the limit without calling the model`() = runBlocking {
        val atLimit = form.copy(survey = form.survey.copy(simulationsGenerated = SurveyRules.MAX_SIMULATIONS))

        val result = GenerateSimulationUseCase(generator, repository)("a1", AppointmentStatus.IN_PROGRESS, listOf(site), atLimit)

        assertEquals(SimulationResult.Blocked(SimulationBlocker.LIMIT_REACHED), result)
        assertTrue(generator.requests.isEmpty())
    }
}
