package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import pt.guimagua.interna.data.firestore.ConsumableDto
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.documentsByIds
import pt.guimagua.interna.data.firestore.runCatchingData
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.repository.ConsumableRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreConsumableRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ConsumableRepository {

    private val mutex = Mutex()
    private var activeCached: List<Consumable>? = null
    private val byId = ConcurrentHashMap<String, Consumable>()

    // Catálogo pequeno, lido uma vez por sessão (D-14). Só com a igualdade em is_active (sem orderBy),
    // para não precisar de índice composto; a app ordena e pesquisa localmente.
    override suspend fun activeCatalog(): Result<List<Consumable>> = mutex.withLock {
        activeCached?.let { return@withLock Result.success(it) }
        runCatchingData {
            val snapshot = firestore.collection(FirestoreCollections.CONSUMABLES)
                .whereEqualTo("is_active", true)
                .limit(MAX_CATALOG)
                .get()
                .await()
            val consumables = snapshot.documents.mapNotNull { it.toObjectOrNull<ConsumableDto>()?.toDomain() }
            consumables.forEach { byId[it.id] = it }
            // Uma leitura vinda só da cache pode estar incompleta: guarda-se só a do servidor.
            if (!snapshot.metadata.isFromCache) activeCached = consumables
            consumables
        }
    }

    override suspend fun getByIds(ids: Set<String>): Result<List<Consumable>> = runCatchingData {
        val missing = ids.filterNot(byId::containsKey)
        if (missing.isNotEmpty()) {
            firestore.documentsByIds(FirestoreCollections.CONSUMABLES, missing)
                .mapNotNull { it.toObjectOrNull<ConsumableDto>()?.toDomain() }
                .forEach { byId[it.id] = it }
        }
        ids.mapNotNull(byId::get)
    }

    private companion object {
        const val MAX_CATALOG = 500L
    }
}
