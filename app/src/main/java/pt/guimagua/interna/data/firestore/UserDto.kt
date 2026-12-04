package pt.guimagua.interna.data.firestore

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.interna.domain.model.StaffUser
import pt.guimagua.interna.domain.model.UserRole

/** Documento `users/{uid}`. Os nomes do Firestore estão em `snake_case`; no Kotlin em `camelCase`. */
@IgnoreExtraProperties
data class UserDto(
    @DocumentId var id: String = "",
    var email: String = "",
    var name: String = "",
    var role: String? = null,
    var username: String = "",
    var phone: String = "",
    var specialties: List<String> = emptyList(),
    // Sem o campo, a conta é tratada como inativa: é o valor mais seguro para o acesso.
    @get:PropertyName("is_active") @set:PropertyName("is_active")
    var isActive: Boolean = false,
    @get:PropertyName("must_change_password") @set:PropertyName("must_change_password")
    var mustChangePassword: Boolean = false,
) {
    fun toDomain(): StaffUser = StaffUser(
        id = id,
        email = email,
        name = name,
        role = UserRole.fromFirestore(role),
        username = username,
        phone = phone,
        specialties = specialties,
        isActive = isActive,
        mustChangePassword = mustChangePassword,
    )
}
