package pt.guimagua.interna.domain.auth

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.guimagua.interna.domain.model.UserRole

class SignInUseCaseTest {

    private val config = AppConfig(staffEmailBase = "empresa@gmail.com")

    @Test
    fun invalidFormDoesNotCallFirebase() = runBlocking {
        val repository = FakeAuthRepository()
        val result = SignInUseCase(repository, config)("bruno@gmail.com", "")
        assertEquals(SignInResult.InvalidInput(UsernameError.CONTAINS_AT, passwordMissing = true), result)
        assertTrue(repository.signInCalls.isEmpty())
    }

    @Test
    fun missingEmailBaseIsReported() = runBlocking {
        val repository = FakeAuthRepository()
        val result = SignInUseCase(repository, AppConfig(staffEmailBase = ""))("bruno.castro", "segredo1")
        assertEquals(SignInResult.Denied(AccessFailure.EMAIL_BASE_MISSING), result)
        assertTrue(repository.signInCalls.isEmpty())
    }

    @Test
    fun signsInWithTheDerivedEmail() = runBlocking {
        val repository = FakeAuthRepository(profile = staffUser())
        val result = SignInUseCase(repository, config)(" Bruno.Castro ", "segredo1")
        assertEquals(listOf("empresa+bruno.castro@gmail.com" to "segredo1"), repository.signInCalls)
        assertEquals(SignInResult.Allowed(StaffSession(staffUser(), UserRole.TECHNICIAN, false)), result)
    }

    @Test
    fun wrongCredentialsAreReported() = runBlocking {
        val repository = FakeAuthRepository(signInError = AuthError.INVALID_CREDENTIALS)
        val result = SignInUseCase(repository, config)("bruno.castro", "errada")
        assertEquals(SignInResult.Denied(AccessFailure.INVALID_CREDENTIALS), result)
    }

    @Test
    fun deniedAccountIsSignedOutImmediately() = runBlocking {
        val repository = FakeAuthRepository(profile = staffUser(isActive = false))
        val result = SignInUseCase(repository, config)("bruno.castro", "segredo1")
        assertEquals(SignInResult.Denied(AccessFailure.INACTIVE), result)
        assertEquals(1, repository.signOutCalls)
        assertEquals(false, repository.isSignedIn)
    }

    @Test
    fun profileReadFailureSignsOut() = runBlocking {
        val repository = FakeAuthRepository(profileError = AuthError.PERMISSION_DENIED)
        val result = SignInUseCase(repository, config)("bruno.castro", "segredo1")
        assertEquals(SignInResult.Denied(AccessFailure.PERMISSION_DENIED), result)
        assertEquals(1, repository.signOutCalls)
    }
}
