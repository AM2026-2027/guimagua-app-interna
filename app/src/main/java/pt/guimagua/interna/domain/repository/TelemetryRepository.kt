package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.telemetry.PoolTelemetry

interface TelemetryRepository {
    /** Valor atual do sensor da piscina, em tempo real (D-22); `null` se a piscina ainda não tem telemetria. */
    fun observe(poolId: String): Flow<PoolTelemetry?>
}
