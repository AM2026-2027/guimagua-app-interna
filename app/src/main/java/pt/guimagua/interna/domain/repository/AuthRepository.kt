package pt.guimagua.interna.domain.repository

interface AuthRepository {
    fun currentUserId(): String?

    /** Devolve o uid. Falha com InvalidCredentialsException se o email/password estiverem errados. */
    suspend fun signIn(email: String, password: String): Result<String>

    suspend fun signOut()

    suspend fun sendPasswordReset(email: String): Result<Unit>
}
