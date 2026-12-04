package pt.guimagua.interna.domain.model

/** Tipo de serviço do catálogo (`services`). */
data class Service(
    val id: String,
    val name: String,
    val type: ServiceType?,
    val defaultDurationMin: Int,
    /** A ordem da lista é a ordem da checklist. */
    val checklistTemplate: List<String>,
    val baseConsumables: List<ConsumableQuantity>,
    val description: String?,
    val isActive: Boolean,
)

/** Produto previsto para um serviço (`services.base_consumables`). */
data class ConsumableQuantity(
    val consumableId: String,
    val quantity: Double,
)
