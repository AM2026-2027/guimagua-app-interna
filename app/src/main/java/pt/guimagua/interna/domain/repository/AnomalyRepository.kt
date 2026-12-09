package pt.guimagua.interna.domain.repository

import kotlinx.coroutines.flow.Flow
import pt.guimagua.interna.domain.intervention.Anomaly
import pt.guimagua.interna.domain.intervention.AnomalyPriority
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.model.DataError

/** Foto da avaria: a cópia neste dispositivo e o caminho onde vai ficar no Storage. */
data class AnomalyPhoto(val localPath: String, val storagePath: String)

/** Tudo o que um reporte grava, de uma só vez (D-20). */
data class AnomalyReportWrite(
    val ticketId: String,
    /** `true` cria o ticket; `false` acrescenta ao ticket aberto da piscina. */
    val createsTicket: Boolean,
    val appointmentId: String,
    val clientId: String,
    val poolId: String,
    val techId: String,
    /** Avarias a acrescentar: a nova e, num pedido antigo, a que vem do texto do pedido. */
    val newAnomalies: List<Anomaly>,
    val description: String,
    val priority: AnomalyPriority,
    val photos: List<AnomalyPhoto>,
)

/**
 * Tickets de avaria (`tickets`, `category: 'breakdown'`, D-20) e as fotografias das avarias.
 * O reporte é uma `WriteBatch` (funciona offline); as fotos são enviadas à parte e podem ser repetidas.
 */
interface AnomalyRepository {
    /** Tickets de avaria da piscina à espera de diagnóstico (no máximo 3). */
    fun observeAwaitingDiagnosis(poolId: String): Flow<List<AnomalyTicket>>

    /** Identificador de um ticket novo, gerado no dispositivo (funciona offline). */
    fun newTicketId(): String

    fun report(write: AnomalyReportWrite)

    fun writeFailures(): Flow<DataError>

    fun uploads(ticketId: String): Flow<List<EvidenceUpload>>

    fun retry(storagePath: String)

    /** Cópia local da foto (enviada ou ainda por enviar), se existir neste dispositivo. */
    fun localPreview(storagePath: String): String?

    /** Descarrega a foto do Storage para este dispositivo e devolve o caminho local. */
    suspend fun download(storagePath: String): Result<String>
}
