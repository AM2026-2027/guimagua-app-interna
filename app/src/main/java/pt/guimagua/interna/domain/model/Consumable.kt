package pt.guimagua.interna.domain.model

/** Consumível ou material em stock (`consumables`). */
data class Consumable(
    val id: String,
    val name: String,
    val unit: String,
    /** Stock físico. A app abate-o ao concluir a intervenção (D-10). */
    val stockQuantity: Double,
    /** Físico − comprometido. Atualizado pela agenda do backoffice (D-10). */
    val projectedStock: Double,
    val minStock: Double,
    val sku: String?,
    val category: String?,
    val isActive: Boolean,
    /** Preço por unidade em euros, com IVA incluído (D-20); `null` quando não está tabelado. */
    val unitPrice: Double? = null,
)
