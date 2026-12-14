package pt.guimagua.interna.domain.survey

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.SimulationGenerator
import pt.guimagua.interna.domain.repository.SurveyRepository

/** Guarda as escritas para os testes as confirmarem. */
class FakeSurveyRepository : SurveyRepository {
    val completed = mutableListOf<Pair<String, Survey>>()
    var simulationsRecorded = 0

    override fun observeSurvey(appointmentId: String): Flow<Survey> = emptyFlow()

    override fun setProjectType(appointmentId: String, type: ProjectType) = Unit

    override fun setPoolShape(appointmentId: String, shape: PoolShape) = Unit

    override fun saveDetails(appointmentId: String, lengthM: Double?, widthM: Double?, clientWishes: String) = Unit

    override fun recordSimulationGenerated(appointmentId: String) {
        simulationsRecorded++
    }

    override fun complete(appointmentId: String, survey: Survey) {
        completed += appointmentId to survey
    }

    override fun writeFailures(): Flow<DataError> = emptyFlow()
}

/** Devolve [result] e guarda os pedidos recebidos. */
class FakeSimulationGenerator(var result: Result<String> = Result.success("/cache/simulation.jpg")) : SimulationGenerator {
    val requests = mutableListOf<Pair<String, String>>()

    override suspend fun generate(sitePhotoPath: String, prompt: String): Result<String> {
        requests += sitePhotoPath to prompt
        return result
    }

    override fun discard(localPath: String) = Unit
}
