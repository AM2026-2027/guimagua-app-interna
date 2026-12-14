package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.StaffUser

/**
 * Sessão e perfil da conta autenticada. As falhas vêm como `AuthException` dentro do `Result`.
 */
interface AuthRepository {
    /** Há uma sessão do Firebase Auth guardada no dispositivo. */
    val isSignedIn: Boolean

    suspend fun signIn(email: String, password: String): Result<Unit>

    /** Perfil `users/{uid}` da conta autenticada; `null` se não houver sessão ou documento. */
    suspend fun currentStaffUser(): Result<StaffUser?>

    /** Muda a palavra-passe e põe `must_change_password: false` (D-16). */
    suspend fun changePassword(newPassword: String): Result<Unit>

    fun signOut()
}
