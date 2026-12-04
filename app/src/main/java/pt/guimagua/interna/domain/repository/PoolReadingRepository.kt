package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.PoolReading

interface PoolReadingRepository {
    /** Última leitura registada na piscina, ou `null` se ainda não houver nenhuma. */
    suspend fun latestForPool(poolId: String): Result<PoolReading?>
}
