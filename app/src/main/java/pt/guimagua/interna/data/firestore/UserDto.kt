package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.User
import pt.guimagua.interna.domain.model.UserRole

/** Documento users/{uid}. Valores por omissão exigidos pelo Firestore. */
data class UserDto(
    @DocumentId val id: String = "",
    var email: String = "",
    var name: String = "",
    var role: String = "",
    var specialties: List<String> = emptyList(),

    @get:PropertyName("fcm_token") @set:PropertyName("fcm_token")
    var fcmToken: String? = null,

    // false por omissão: um documento sem o campo nunca dá acesso.
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = false,

    var phone: String? = null,

    @get:PropertyName("vehicle_plate") @set:PropertyName("vehicle_plate")
    var vehiclePlate: String? = null
)

internal fun UserDto.toDomain(): User = User(
    id = id,
    email = email,
    name = name,
    role = UserRole.fromValue(role),
    isActive = isActive,
    specialties = specialties,
    phone = phone,
    vehiclePlate = vehiclePlate
)
