package pt.guimagua.interna.domain.auth

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import pt.guimagua.interna.domain.model.UserRole

class ResolveSessionUseCaseTest {

    @Test
    fun noSavedSessionGoesToLogin() = runBlocking {
        assertEquals(SessionResult.SignedOut, ResolveSessionUseCase(FakeAuthRepository())())
    }

    @Test
    fun savedSessionWithValidProfileIsAllowed() = runBlocking {
        val user = staffUser(role = UserRole.COMMERCIAL, mustChangePassword = true)
        val result = ResolveSessionUseCase(FakeAuthRepository(signedIn = true, profile = user))()
        assertEquals(SessionResult.Allowed(StaffSession(user, UserRole.COMMERCIAL, true)), result)
    }

    @Test
    fun accountDeactivatedSinceLastUseIsSignedOut() = runBlocking {
        val repository = FakeAuthRepository(signedIn = true, profile = staffUser(isActive = false))
        assertEquals(SessionResult.Denied(AccessFailure.INACTIVE), ResolveSessionUseCase(repository)())
        assertEquals(1, repository.signOutCalls)
    }

    @Test
    fun networkFailureKeepsTheSession() = runBlocking {
        val repository = FakeAuthRepository(signedIn = true, profileError = AuthError.NETWORK)
        assertEquals(SessionResult.Denied(AccessFailure.NETWORK), ResolveSessionUseCase(repository)())
        assertEquals(0, repository.signOutCalls)
    }
}
