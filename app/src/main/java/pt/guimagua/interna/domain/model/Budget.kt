package pt.guimagua.interna.domain.model

enum class BudgetStatus(val value: String) {
    DRAFT("draft"),
    ISSUED("issued");

    companion object {
        fun fromValue(value: String?): BudgetStatus? = entries.firstOrNull { it.value == value }
    }
}

data class BudgetItem(
    val description: String,
    val quantity: Double,
    val unitPrice: Double
) {
    val lineTotal: Double get() = quantity * unitPrice
}

/** Orçamento (coleção nova "budgets", a validar com a equipa). IVA por definir. */
data class Budget(
    val id: String = "",
    val appointmentId: String,
    val clientId: String,
    val poolId: String,
    val items: List<BudgetItem>,
    val status: BudgetStatus,
    val pdfPath: String? = null,
    val createdBy: String
) {
    val total: Double get() = items.sumOf { it.lineTotal }
}
