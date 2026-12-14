package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.PoolDto
import pt.guimagua.interna.data.firestore.documentsByIds
import pt.guimagua.interna.data.firestore.runCatchingData
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.model.Pool
import pt.guimagua.interna.domain.repository.PoolRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestorePoolRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : PoolRepository {

    // As piscinas mudam pouco: cada uma é lida uma vez por arranque da app, para poupar leituras.
    private val cache = ConcurrentHashMap<String, Pool>()

    override suspend fun getByIds(ids: Set<String>): Result<List<Pool>> = runCatchingData {
        val missing = ids.filterNot(cache::containsKey)
        if (missing.isNotEmpty()) {
            firestore.documentsByIds(FirestoreCollections.POOLS, missing)
                .mapNotNull { it.toObjectOrNull<PoolDto>()?.toDomain() }
                .forEach { cache[it.id] = it }
        }
        ids.mapNotNull(cache::get)
    }
}
