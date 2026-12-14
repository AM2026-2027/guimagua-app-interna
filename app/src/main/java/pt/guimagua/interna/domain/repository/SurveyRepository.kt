package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.survey.PoolShape
import pt.guimagua.interna.domain.survey.ProjectType
import pt.guimagua.interna.domain.survey.Survey

/**
 * Dados da vistoria comercial no agendamento (map `appointments.survey`, campo novo). As escritas não esperam
 * pela rede (RNF-TEC01); se o servidor as recusar, chega um erro a [writeFailures].
 * O check-in, a checklist e a foto do local usam o [AppointmentRepository] e o [EvidenceRepository].
 */
interface SurveyRepository {
    /** O map `survey` em tempo real; vazio quando ainda não existe. */
    fun observeSurvey(appointmentId: String): Flow<Survey>

    fun setProjectType(appointmentId: String, type: ProjectType)

    fun setPoolShape(appointmentId: String, shape: PoolShape)

    /** Medidas (opcionais) e notas sobre o que o cliente pretende. */
    fun saveDetails(appointmentId: String, lengthM: Double?, widthM: Double?, clientWishes: String)

    /** Conta mais uma simulação gerada (limite por vistoria, D-21). */
    fun recordSimulationGenerated(appointmentId: String)

    /** Conclui a vistoria: estado `completed`, hora de fim e os dados finais, numa só escrita. */
    fun complete(appointmentId: String, survey: Survey)

    fun writeFailures(): Flow<DataError>
}

/**
 * Gera a simulação da piscina a partir da foto do local (D-21, Firebase AI Logic). Precisa de rede.
 * Falha com [pt.guimagua.interna.domain.survey.SimulationException].
 */
interface SimulationGenerator {
    /** Devolve o caminho local da imagem gerada (JPEG). */
    suspend fun generate(sitePhotoPath: String, prompt: String): Result<String>

    /** Apaga uma simulação gerada que não foi escolhida. */
    fun discard(localPath: String)
}
