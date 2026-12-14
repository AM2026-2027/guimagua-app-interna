package pt.guimagua.interna.domain.survey

import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.repository.SimulationGenerator
import pt.guimagua.interna.domain.repository.SurveyRepository
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

sealed interface CompleteSurveyResult {
    data object Completed : CompleteSurveyResult

    data class Blocked(val blockers: List<SurveyBlocker>) : CompleteSurveyResult
}

/** Rascunho do formulário da vistoria, tal como está no ecrã. */
data class SurveyForm(
    val survey: Survey,
    val lengthInput: String,
    val widthInput: String,
    val clientWishes: String,
)

/**
 * Conclui a vistoria (RF-COM01–03): valida o que falta e grava o estado e os dados de uma só vez.
 * A escrita não espera pela rede; as regras do Firestore recusam-na se a visita tiver sido cancelada.
 */
class CompleteSurveyUseCase @Inject constructor(
    private val surveyRepository: SurveyRepository,
) {
    operator fun invoke(
        appointmentId: String,
        status: AppointmentStatus?,
        photoPaths: List<String>,
        form: SurveyForm,
    ): CompleteSurveyResult {
        val blockers = SurveyRules.blockers(appointmentId, status, form.survey, photoPaths, form.lengthInput, form.widthInput)
        if (blockers.isNotEmpty()) return CompleteSurveyResult.Blocked(blockers)
        surveyRepository.complete(appointmentId, form.toSurvey())
        return CompleteSurveyResult.Completed
    }
}

/** Dados finais a gravar, com as medidas já convertidas e as notas limitadas. */
fun SurveyForm.toSurvey(): Survey = survey.copy(
    lengthM = SurveyRules.parseDimension(lengthInput)?.takeIf { SurveyRules.isDimensionValid(lengthInput) },
    widthM = SurveyRules.parseDimension(widthInput)?.takeIf { SurveyRules.isDimensionValid(widthInput) },
    clientWishes = clientWishes.trim().take(SurveyRules.CLIENT_WISHES_MAX_LENGTH),
)

sealed interface SimulationResult {
    data class Generated(val localPath: String) : SimulationResult

    data class Blocked(val blocker: SimulationBlocker) : SimulationResult

    data class Failed(val error: SimulationError) : SimulationResult
}

/**
 * Gera uma simulação da piscina pretendida sobre a foto do local (D-21). Respeita o limite por vistoria
 * e só conta as simulações que chegaram a ser geradas (os pedidos falhados não são cobrados).
 */
class GenerateSimulationUseCase @Inject constructor(
    private val generator: SimulationGenerator,
    private val surveyRepository: SurveyRepository,
) {
    suspend operator fun invoke(
        appointmentId: String,
        status: AppointmentStatus?,
        photoPaths: List<String>,
        form: SurveyForm,
    ): SimulationResult {
        SurveyRules.simulationBlocker(appointmentId, status, photoPaths, form.survey.simulationsGenerated)
            ?.let { return SimulationResult.Blocked(it) }
        val prompt = SimulationPrompt.build(form.toSurvey())
        return try {
            val localPath = generator.generate(SurveyRules.sitePhotoPath(appointmentId), prompt).getOrThrow()
            surveyRepository.recordSimulationGenerated(appointmentId)
            SimulationResult.Generated(localPath)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            SimulationResult.Failed((error as? SimulationException)?.error ?: SimulationError.UNKNOWN)
        }
    }
}
