package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.Service

interface ServiceRepository {
    suspend fun getService(id: String): Service?

    /** Lista pequena: a implementação carrega uma vez e mantém em cache (quotas do Firebase). */
    suspend fun getActiveServices(): List<Service>
}
