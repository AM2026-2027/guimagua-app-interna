package pt.guimagua.interna.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import pt.guimagua.interna.data.firestore.AppointmentDto
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.toDataException
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.repository.AppointmentRepository
import pt.guimagua.interna.domain.repository.DayAppointments
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreAppointmentRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : AppointmentRepository {

    /**
     * Consulta sempre filtrada pelo colaborador e pelo dia (quotas gratuitas, D-14).
     * Precisa do índice composto `appointments (tech_id ↑, date ↑)`.
     */
    override fun observeStaffAppointments(staffId: String, start: Instant, endExclusive: Instant): Flow<DayAppointments> =
        callbackFlow {
            val registration = firestore.collection(FirestoreCollections.APPOINTMENTS)
                .whereEqualTo(TECH_ID, staffId)
                .whereGreaterThanOrEqualTo(DATE, Timestamp(start))
                .whereLessThan(DATE, Timestamp(endExclusive))
                .orderBy(DATE)
                .limit(MAX_PER_DAY)
                // Inclui as mudanças de metadados para saber quando os dados passam da cache para o servidor.
                .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                    if (error != null) {
                        close(error.toDataException())
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener
                    val appointments = snapshot.documents.mapNotNull { it.toObjectOrNull<AppointmentDto>()?.toDomain() }
                    trySend(DayAppointments(appointments, fromCache = snapshot.metadata.isFromCache))
                }
            awaitClose { registration.remove() }
        }

    private companion object {
        const val TECH_ID = "tech_id"
        const val DATE = "date"

        /** Um dia de trabalho (08:00–19:00) nunca chega perto disto; é só um limite de segurança. */
        const val MAX_PER_DAY = 50L
    }
}
