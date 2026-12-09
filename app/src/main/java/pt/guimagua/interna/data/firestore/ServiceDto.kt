package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.ConsumableQuantity
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.model.ServiceType

/** Documento `services/{id}`. */
@IgnoreExtraProperties
data class ServiceDto(
    @DocumentId var id: String = "",
    var name: String = "",
    var type: String? = null,
    @get:PropertyName("default_duration_min") @set:PropertyName("default_duration_min")
    var defaultDurationMin: Long = 0,
    @get:PropertyName("checklist_template") @set:PropertyName("checklist_template")
    var checklistTemplate: List<String> = emptyList(),
    @get:PropertyName("base_consumables") @set:PropertyName("base_consumables")
    var baseConsumables: List<ConsumableQuantityDto> = emptyList(),
    var description: String? = null,
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = true,
    @get:PropertyName("base_price") @set:PropertyName("base_price")
    var basePrice: Double? = null,
) {
    fun toDomain(): Service = Service(
        id = id,
        name = name,
        type = ServiceType.fromFirestore(type),
        defaultDurationMin = defaultDurationMin.toInt(),
        checklistTemplate = checklistTemplate,
        baseConsumables = baseConsumables.map { it.toDomain() },
        description = description,
        isActive = isActive,
        basePrice = basePrice?.takeIf { it.isFinite() && it >= 0 },
    )
}

/** Elemento de `services.base_consumables`. */
@IgnoreExtraProperties
data class ConsumableQuantityDto(
    @get:PropertyName("consumable_id") @set:PropertyName("consumable_id")
    var consumableId: String = "",
    var quantity: Double = 0.0,
) {
    fun toDomain(): ConsumableQuantity = ConsumableQuantity(consumableId = consumableId, quantity = quantity)
}
