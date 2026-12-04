package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.Budget
import pt.guimagua.interna.domain.model.BudgetItem
import pt.guimagua.interna.domain.model.BudgetStatus

/** Documento budgets/{id} (coleção nova, a validar com a equipa). total é derivado dos items. */
data class BudgetDto(
    @DocumentId val id: String = "",

    @get:PropertyName("appointment_id") @set:PropertyName("appointment_id")
    var appointmentId: String = "",

    @get:PropertyName("client_id") @set:PropertyName("client_id")
    var clientId: String = "",

    @get:PropertyName("pool_id") @set:PropertyName("pool_id")
    var poolId: String = "",

    var items: List<BudgetItemDto> = emptyList(),
    var total: Double = 0.0,
    var status: String = "",

    @get:PropertyName("pdf_path") @set:PropertyName("pdf_path")
    var pdfPath: String? = null,

    @get:PropertyName("created_by") @set:PropertyName("created_by")
    var createdBy: String = ""
)

data class BudgetItemDto(
    var description: String = "",
    var quantity: Double = 0.0,

    @get:PropertyName("unit_price") @set:PropertyName("unit_price")
    var unitPrice: Double = 0.0
)

internal fun BudgetDto.toDomain(): Budget? {
    val budgetStatus = BudgetStatus.fromValue(status) ?: return null
    return Budget(
        id = id,
        appointmentId = appointmentId,
        clientId = clientId,
        poolId = poolId,
        items = items.map { BudgetItem(it.description, it.quantity, it.unitPrice) },
        status = budgetStatus,
        pdfPath = pdfPath,
        createdBy = createdBy
    )
}
