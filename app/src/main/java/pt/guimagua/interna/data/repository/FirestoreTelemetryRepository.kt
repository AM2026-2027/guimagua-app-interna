package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import pt.guimagua.interna.data.firestore.toDataException
import pt.guimagua.interna.domain.repository.TelemetryRepository
import pt.guimagua.interna.domain.telemetry.PoolTelemetry
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Telemetria da piscina (`pool_telemetry/{poolId}`, D-22): um documento por piscina, substituído a cada envio
 * do simulador (ou do sensor). Só leitura; cada envio conta uma leitura enquanto o ecrã estiver aberto.
 */
@Singleton
class FirestoreTelemetryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : TelemetryRepository {

    override fun observe(poolId: String): Flow<PoolTelemetry?> = callbackFlow {
        val registration = firestore.collection(POOL_TELEMETRY).document(poolId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error.toDataException())
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            trySend(if (snapshot.exists()) snapshot.toTelemetry() else null)
        }
        awaitClose { registration.remove() }
    }

    private fun DocumentSnapshot.toTelemetry(): PoolTelemetry = PoolTelemetry(
        poolId = id,
        phLevel = number("ph_level"),
        chlorinePpm = number("chlorine_ppm"),
        temperatureC = number("temperature_c"),
        salinityGl = number("salinity_gl"),
        source = getString("source").orEmpty(),
        updatedAt = getTimestamp("updated_at")?.toInstant(),
    )

    // Um valor que não seja número (ou infinito) conta como em falta, para um documento estragado não fechar o ecrã.
    private fun DocumentSnapshot.number(field: String): Double? =
        (get(field) as? Number)?.toDouble()?.takeIf { it.isFinite() }

    private companion object {
        const val POOL_TELEMETRY = "pool_telemetry"
    }
}
