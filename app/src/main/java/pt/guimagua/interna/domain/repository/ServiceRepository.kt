package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.Service

interface ServiceRepository {
    /** Catálogo de serviços, incluindo os inativos (um agendamento antigo pode usar um serviço inativo). */
    suspend fun getAll(): Result<List<Service>>
}
