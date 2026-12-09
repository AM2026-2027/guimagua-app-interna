package pt.guimagua.interna.domain.diagnosis

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import pt.guimagua.interna.domain.intervention.AnomalyTicket
import pt.guimagua.interna.domain.intervention.ticket
import pt.guimagua.interna.domain.model.Consumable
import pt.guimagua.interna.domain.model.DataError
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.model.ServiceType
import pt.guimagua.interna.domain.repository.DiagnosisRepository
import pt.guimagua.interna.domain.repository.DiagnosisWrite

class FakeDiagnosisRepository : DiagnosisRepository {
    val writes = mutableListOf<DiagnosisWrite>()

    override fun observeTicket(ticketId: String): Flow<AnomalyTicket?> = flowOf(null)

    override fun register(write: DiagnosisWrite) {
        writes += write
    }

    override fun writeFailures(): Flow<DataError> = emptyFlow()
}

/** Ticket de avaria à espera de diagnóstico. */
fun breakdownTicket(quoteStatus: String? = "awaiting_diagnosis") = ticket(quoteStatus = quoteStatus).copy(category = "breakdown")

fun part(id: String = "c1", name: String = "Rolamento da bomba", price: Double? = 12.5) = Consumable(
    id = id, name = name, unit = "un", stockQuantity = 4.0, projectedStock = 4.0, minStock = 0.0,
    sku = null, category = null, isActive = true, unitPrice = price,
)

fun catalogService(id: String = "s1", name: String = "Limpeza de fundo", price: Double? = 45.0, active: Boolean = true) = Service(
    id = id, name = name, type = ServiceType.MAINTENANCE, defaultDurationMin = 60, checklistTemplate = emptyList(),
    baseConsumables = emptyList(), description = null, isActive = active, basePrice = price,
)
