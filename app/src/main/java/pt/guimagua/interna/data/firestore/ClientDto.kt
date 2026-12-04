package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.Client

/** Documento `clients/{id}`. */
@IgnoreExtraProperties
data class ClientDto(
    @DocumentId var id: String = "",
    @get:PropertyName("user_id") @set:PropertyName("user_id")
    var userId: String? = null,
    var name: String = "",
    var email: String = "",
    var phone: String = "",
    var address: String = "",
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = true,
) {
    fun toDomain(): Client = Client(
        id = id,
        userId = userId,
        name = name,
        email = email,
        phone = phone,
        address = address,
        isActive = isActive,
    )
}
