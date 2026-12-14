package pt.guimagua.interna.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import pt.guimagua.interna.data.firestore.FirestoreCollections
import pt.guimagua.interna.data.firestore.ServiceDto
import pt.guimagua.interna.data.firestore.runCatchingData
import pt.guimagua.interna.data.firestore.toObjectOrNull
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.repository.ServiceRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreServiceRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ServiceRepository {

    // Catálogo pequeno: lido uma vez por sessão (D-14). O Mutex evita duas leituras em simultâneo.
    private val mutex = Mutex()
    private var cached: List<Service>? = null

    override suspend fun getAll(): Result<List<Service>> = mutex.withLock {
        cached?.let { return@withLock Result.success(it) }
        runCatchingData {
            val snapshot = firestore.collection(FirestoreCollections.SERVICES).get().await()
            val services = snapshot.documents.mapNotNull { it.toObjectOrNull<ServiceDto>()?.toDomain() }
            // Uma leitura vinda só da cache pode estar incompleta: guarda-se só a do servidor.
            if (!snapshot.metadata.isFromCache) cached = services
            services
        }
    }
}
