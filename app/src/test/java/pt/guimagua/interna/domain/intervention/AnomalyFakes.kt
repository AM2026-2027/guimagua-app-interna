package pt.guimagua.interna.domain.intervention

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.repository.AnomalyReportWrite
import pt.guimagua.interna.domain.repository.AnomalyRepository
import pt.guimagua.interna.domain.repository.EvidenceUpload
import java.time.Instant

class FakeAnomalyRepository : AnomalyRepository {
    val writes = mutableListOf<AnomalyReportWrite>()

    override fun observeAwaitingDiagnosis(poolId: String): Flow<List<AnomalyTicket>> = flowOf(emptyList())

    override fun newTicketId(): String = "new-ticket"

    override fun report(write: AnomalyReportWrite) {
        writes += write
    }

    override fun writeFailures(): Flow<DataError> = emptyFlow()

    override fun uploads(ticketId: String): Flow<List<EvidenceUpload>> = flowOf(emptyList())

    override fun retry(storagePath: String) = Unit

    override fun localPreview(storagePath: String): String? = null

    override suspend fun download(storagePath: String): Result<String> = Result.failure(UnsupportedOperationException())
}

fun anomaly(
    equipment: Equipment? = Equipment.FILTER,
    description: String = "Filtro com fuga de água",
    priority: AnomalyPriority = AnomalyPriority.NORMAL,
    role: ReporterRole? = ReporterRole.TECHNICIAN,
    appointmentId: String? = "a1",
) = Anomaly(
    equipment = equipment,
    description = description,
    priority = priority,
    reportedBy = "uid-1",
    reporterRole = role,
    appointmentId = appointmentId,
    photoPaths = emptyList(),
    reportedAt = Instant.parse("2026-12-09T10:00:00Z"),
)

fun ticket(
    id: String = "t1",
    status: TicketStatus? = TicketStatus.PENDING,
    quoteStatus: String? = "awaiting_diagnosis",
    anomalies: List<Anomaly> = emptyList(),
    description: String = "",
    priority: AnomalyPriority? = AnomalyPriority.NORMAL,
    createdAt: String? = "2026-12-01T09:00:00Z",
) = AnomalyTicket(
    id = id,
    clientId = "client-1",
    poolId = "pool-1",
    status = status,
    quoteStatus = QuoteStatus.fromFirestore(quoteStatus),
    rawQuoteStatus = quoteStatus,
    priority = priority,
    description = description,
    anomalies = anomalies,
    photoPaths = emptyList(),
    createdAt = createdAt?.let(Instant::parse),
)
