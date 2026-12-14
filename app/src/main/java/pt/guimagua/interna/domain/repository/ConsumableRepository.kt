package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.Consumable

interface ConsumableRepository {
    /** Artigos ativos do catálogo, lidos uma vez por sessão. */
    suspend fun activeCatalog(): Result<List<Consumable>>

    /** Artigos por id, incluindo inativos (ex.: um produto já registado que entretanto foi inativado). */
    suspend fun getByIds(ids: Set<String>): Result<List<Consumable>>
}
