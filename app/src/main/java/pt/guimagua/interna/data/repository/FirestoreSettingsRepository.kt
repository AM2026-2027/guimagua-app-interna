package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import pt.guimagua.interna.data.firestore.AlertThresholdsDto
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.runCatchingData
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.model.AlertThresholds
import pt.guimagua.interna.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreSettingsRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : SettingsRepository {

    // Documento único, lido uma vez por sessão (D-14).
    private val mutex = Mutex()
    private var cached: AlertThresholds? = null

    override suspend fun alertThresholds(): Result<AlertThresholds?> = mutex.withLock {
        cached?.let { return@withLock Result.success(it) }
        runCatchingData {
            val snapshot = firestore.collection(FirestoreCollections.SETTINGS)
                .document(FirestoreCollections.ALERT_THRESHOLDS_DOC)
                .get()
                .await()
            val thresholds = snapshot.toObjectOrNull<AlertThresholdsDto>()?.toDomain()
            // Uma leitura vinda só da cache pode estar desatualizada: guarda-se só a do servidor.
            if (!snapshot.metadata.isFromCache) cached = thresholds
            thresholds
        }
    }
}
