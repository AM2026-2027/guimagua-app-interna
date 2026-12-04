package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.PoolReadingDto
import pt.guimagua.interna.data.firestore.runCatchingData
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.model.PoolReading
import pt.guimagua.interna.domain.repository.PoolReadingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestorePoolReadingRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : PoolReadingRepository {

    // 1 leitura. Usa o índice `pool_readings (pool_id ↑, timestamp ↓)`, o mesmo do backoffice.
    override suspend fun latestForPool(poolId: String): Result<PoolReading?> = runCatchingData {
        firestore.collection(FirestoreCollections.POOL_READINGS)
            .whereEqualTo("pool_id", poolId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull()
            ?.toObjectOrNull<PoolReadingDto>()
            ?.toDomain()
    }
}
