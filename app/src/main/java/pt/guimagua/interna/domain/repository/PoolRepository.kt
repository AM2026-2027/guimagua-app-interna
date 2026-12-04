package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.Pool

interface PoolRepository {
    /** Piscinas com estes ids. As que não existem ficam de fora da lista. */
    suspend fun getByIds(ids: Set<String>): Result<List<Pool>>
}
