package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import pt.guimagua.interna.data.firestore.ClientDto
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.documentsByIds
import pt.guimagua.interna.data.firestore.runCatchingData
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.model.Client
import pt.guimagua.interna.domain.repository.ClientRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreClientRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ClientRepository {

    // Os clientes mudam pouco: cada um é lido uma vez por arranque da app, para poupar leituras.
    private val cache = ConcurrentHashMap<String, Client>()

    override suspend fun getByIds(ids: Set<String>): Result<List<Client>> = runCatchingData {
        val missing = ids.filterNot(cache::containsKey)
        if (missing.isNotEmpty()) {
            firestore.documentsByIds(FirestoreCollections.CLIENTS, missing)
                .mapNotNull { it.toObjectOrNull<ClientDto>()?.toDomain() }
                .forEach { cache[it.id] = it }
        }
        ids.mapNotNull(cache::get)
    }
}
