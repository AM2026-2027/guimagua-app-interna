package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.Client

interface ClientRepository {
    /** Clientes com estes ids. Os que não existem ficam de fora da lista. */
    suspend fun getByIds(ids: Set<String>): Result<List<Client>>
}
