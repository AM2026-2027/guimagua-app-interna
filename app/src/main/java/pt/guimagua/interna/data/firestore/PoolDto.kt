package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.Pool

/** Documento `pools/{id}`. */
@IgnoreExtraProperties
data class PoolDto(
    @DocumentId var id: String = "",
    @get:PropertyName("client_id") @set:PropertyName("client_id")
    var clientId: String = "",
    var name: String = "",
    @get:PropertyName("local_address") @set:PropertyName("local_address")
    var localAddress: String = "",
    var dimensions: String = "",
    @get:PropertyName("volume_m3") @set:PropertyName("volume_m3")
    var volumeM3: Double = 0.0,
    @get:PropertyName("treatment_type") @set:PropertyName("treatment_type")
    var treatmentType: String = "",
    var equipment: List<String> = emptyList(),
    var notes: String? = null,
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = true,
) {
    fun toDomain(): Pool = Pool(
        id = id,
        clientId = clientId,
        name = name,
        localAddress = localAddress,
        dimensions = dimensions,
        volumeM3 = volumeM3,
        treatmentType = treatmentType,
        equipment = equipment,
        notes = notes,
        isActive = isActive,
    )
}
