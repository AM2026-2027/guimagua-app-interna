package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.Consumable

/** Documento `consumables/{id}`. */
@IgnoreExtraProperties
data class ConsumableDto(
    @DocumentId var id: String = "",
    var name: String = "",
    var unit: String = "",
    @get:PropertyName("stock_quantity") @set:PropertyName("stock_quantity")
    var stockQuantity: Double = 0.0,
    @get:PropertyName("projected_stock") @set:PropertyName("projected_stock")
    var projectedStock: Double = 0.0,
    @get:PropertyName("min_stock") @set:PropertyName("min_stock")
    var minStock: Double = 0.0,
    var sku: String? = null,
    var category: String? = null,
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = true,
    @get:PropertyName("unit_price") @set:PropertyName("unit_price")
    var unitPrice: Double? = null,
) {
    fun toDomain(): Consumable = Consumable(
        id = id,
        name = name,
        unit = unit,
        stockQuantity = stockQuantity,
        projectedStock = projectedStock,
        minStock = minStock,
        sku = sku,
        category = category,
        isActive = isActive,
        // Um preço negativo ou inválido conta como "sem preço" (o orçamento pede-o ao fornecedor).
        unitPrice = unitPrice?.takeIf { it.isFinite() && it >= 0 },
    )
}
