package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.intervention.ClosureReadings
import pt.guimagua.interna.domain.intervention.StockChange
import pt.guimagua.interna.domain.intervention.StockMovement
import pt.guimagua.interna.domain.model.ConsumableUsage
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.telemetry.SensorCheck

/** Tudo o que é gravado ao concluir a intervenção, de uma só vez. */
data class ClosureRequest(
    val appointmentId: String,
    val poolId: String,
    val techId: String,
    val readings: ClosureReadings,
    /** Comparação das leituras com o sensor (D-22), gravada com a leitura. */
    val sensorCheck: SensorCheck,
    val techNotes: String,
    val consumablesUsed: List<ConsumableUsage>,
    val stockChanges: List<StockChange>,
    val movements: List<StockMovement>,
)

interface ClosureRepository {
    /**
     * Grava o fecho numa única escrita atómica (RNF-TEC02): estado, leitura, stock e movimentos.
     * Não espera pela rede (RNF-TEC01); sem ligação fica em espera e é enviado quando a rede voltar.
     */
    fun complete(request: ClosureRequest)

    /** Fechos recusados pelo servidor (ex.: regras de segurança). */
    fun writeFailures(): Flow<DataError>
}
