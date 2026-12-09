package pt.guimagua.interna.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.toDataException
import pt.guimagua.interna.domain.model.AppointmentStatus
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.SurveyRepository
import pt.guimagua.interna.domain.survey.PoolShape
import pt.guimagua.interna.domain.survey.ProjectType
import pt.guimagua.interna.domain.survey.Survey
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Map `appointments.survey` (campo novo). Tem um listener próprio, para não mexer no modelo nem no DTO
 * partilhados do agendamento; o Firestore junta os dois listeners do mesmo documento numa só ligação.
 * As escritas usam caminhos com ponto (`survey.campo`), para cada uma mudar só o seu campo.
 */
@Singleton
class FirebaseSurveyRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : SurveyRepository {

    private val appointments get() = firestore.collection(FirestoreCollections.APPOINTMENTS)
    private val failures = MutableSharedFlow<DataError>(extraBufferCapacity = 8)

    override fun observeSurvey(appointmentId: String): Flow<Survey> = callbackFlow {
        val registration = appointments.document(appointmentId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error.toDataException())
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            trySend(parse(snapshot.get(SURVEY) as? Map<*, *>))
        }
        awaitClose { registration.remove() }
    }

    override fun setProjectType(appointmentId: String, type: ProjectType) {
        update(appointmentId, mapOf(field(PROJECT_TYPE) to type.firestoreValue))
    }

    override fun setPoolShape(appointmentId: String, shape: PoolShape) {
        update(appointmentId, mapOf(field(POOL_SHAPE) to shape.firestoreValue))
    }

    override fun saveDetails(appointmentId: String, lengthM: Double?, widthM: Double?, clientWishes: String) {
        update(
            appointmentId,
            mapOf(field(LENGTH_M) to lengthM, field(WIDTH_M) to widthM, field(CLIENT_WISHES) to clientWishes),
        )
    }

    override fun recordSimulationGenerated(appointmentId: String) {
        update(appointmentId, mapOf(field(SIMULATIONS_GENERATED) to FieldValue.increment(1)))
    }

    override fun complete(appointmentId: String, survey: Survey) {
        val values = buildMap<String, Any?> {
            put(STATUS, AppointmentStatus.COMPLETED.firestoreValue)
            put(CHECKOUT_TIMESTAMP, FieldValue.serverTimestamp())
            survey.projectType?.let { put(field(PROJECT_TYPE), it.firestoreValue) }
            survey.poolShape?.let { put(field(POOL_SHAPE), it.firestoreValue) }
            put(field(LENGTH_M), survey.lengthM)
            put(field(WIDTH_M), survey.widthM)
            put(field(CLIENT_WISHES), survey.clientWishes)
        }
        update(appointmentId, values)
    }

    override fun writeFailures(): Flow<DataError> = failures.asSharedFlow()

    /** Não espera pela rede (RNF-TEC01); acrescenta sempre o `updated_at`. */
    private fun update(appointmentId: String, values: Map<String, Any?>) {
        appointments.document(appointmentId)
            .update(values + (UPDATED_AT to FieldValue.serverTimestamp()))
            .reportFailures()
    }

    private fun Task<Void>.reportFailures() {
        addOnFailureListener { error -> failures.tryEmit(error.toDataException().error) }
    }

    /** Leitura tolerante: valores em falta ou desconhecidos ficam vazios, nunca rebentam a app. */
    private fun parse(map: Map<*, *>?): Survey {
        if (map == null) return Survey()
        return Survey(
            projectType = ProjectType.fromFirestore(map[PROJECT_TYPE] as? String),
            poolShape = PoolShape.fromFirestore(map[POOL_SHAPE] as? String),
            lengthM = (map[LENGTH_M] as? Number)?.toDouble(),
            widthM = (map[WIDTH_M] as? Number)?.toDouble(),
            clientWishes = map[CLIENT_WISHES] as? String ?: "",
            simulationsGenerated = (map[SIMULATIONS_GENERATED] as? Number)?.toInt() ?: 0,
        )
    }

    private fun field(name: String) = "$SURVEY.$name"

    private companion object {
        const val SURVEY = "survey"
        const val PROJECT_TYPE = "project_type"
        const val POOL_SHAPE = "pool_shape"
        const val LENGTH_M = "length_m"
        const val WIDTH_M = "width_m"
        const val CLIENT_WISHES = "client_wishes"
        const val SIMULATIONS_GENERATED = "simulations_generated"
        const val STATUS = "status"
        const val CHECKOUT_TIMESTAMP = "checkout_timestamp"
        const val UPDATED_AT = "updated_at"
    }
}
