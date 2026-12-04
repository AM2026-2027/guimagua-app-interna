package pt.guimagua.interna.domain.auth

import pt.guimagua.interna.domain.model.StaffUser
import pt.guimagua.interna.domain.model.UserRole
import pt.guimagua.interna.domain.repository.AuthRepository

/** Repositório em memória para testar os casos de uso sem Firebase. */
class FakeAuthRepository(
    var signedIn: Boolean = false,
    var profile: StaffUser? = null,
    var signInError: AuthError? = null,
    var profileError: AuthError? = null,
    var changePasswordError: AuthError? = null,
) : AuthRepository {
    val signInCalls = mutableListOf<Pair<String, String>>()
    var signOutCalls = 0
        private set
    var changedPassword: String? = null
        private set

    override val isSignedIn: Boolean
        get() = signedIn

    override suspend fun signIn(email: String, password: String): Result<Unit> {
        signInCalls += email to password
        signInError?.let { return Result.failure(AuthException(it)) }
        signedIn = true
        return Result.success(Unit)
    }

    override suspend fun currentStaffUser(): Result<StaffUser?> {
        profileError?.let { return Result.failure(AuthException(it)) }
        return Result.success(if (signedIn) profile else null)
    }

    override suspend fun changePassword(newPassword: String): Result<Unit> {
        changePasswordError?.let { return Result.failure(AuthException(it)) }
        changedPassword = newPassword
        profile = profile?.copy(mustChangePassword = false)
        return Result.success(Unit)
    }

    override fun signOut() {
        signOutCalls++
        signedIn = false
    }
}

fun staffUser(
    role: UserRole? = UserRole.TECHNICIAN,
    isActive: Boolean = true,
    mustChangePassword: Boolean = false,
) = StaffUser(
    id = "uid-1",
    email = "empresa+bruno.castro@gmail.com",
    name = "Bruno Castro",
    role = role,
    username = "bruno.castro",
    phone = "912345678",
    specialties = emptyList(),
    isActive = isActive,
    mustChangePassword = mustChangePassword,
)
