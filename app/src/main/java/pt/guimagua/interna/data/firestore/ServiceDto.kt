package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.Service
import pt.guimagua.interna.domain.model.ServiceType

/** Documento services/{id}. checklist_template[] ainda não é mapeado (formato por confirmar). */
data class ServiceDto(
    @DocumentId val id: String = "",
    var name: String = "",
    var type: String = "",

    @get:PropertyName("default_duration_min") @set:PropertyName("default_duration_min")
    var defaultDurationMin: Int? = null,

    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = true
)

/** Devolve null se o tipo for desconhecido (o repositório ignora esse documento). */
internal fun ServiceDto.toDomain(): Service? {
    val serviceType = ServiceType.fromValue(type) ?: return null
    return Service(id, name, serviceType, defaultDurationMin, isActive)
}
