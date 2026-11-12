package pt.guimagua.interna.domain.repository

import pt.guimagua.interna.domain.model.User

interface UserRepository {
    /** Lê users/{uid}. Devolve null se não existir. */
    suspend fun getUser(uid: String): User?

    suspend fun updateFcmToken(uid: String, token: String): Result<Unit>
}
