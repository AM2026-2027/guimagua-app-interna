package pt.guimagua.interna.domain.auth

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.guimagua.interna.domain.model.UserRole

class ChangePasswordUseCaseTest {

    @Test
    fun invalidPasswordIsNotSent() = runBlocking {
        val repository = FakeAuthRepository(signedIn = true, profile = staffUser(mustChangePassword = true))
        val result = ChangePasswordUseCase(repository)("curta1", "curta1")
        assertEquals(ChangePasswordResult.Invalid(NewPasswordError.TOO_SHORT), result)
        assertNull(repository.changedPassword)
    }

    @Test
    fun changesPasswordAndGoesHome() = runBlocking {
        val repository = FakeAuthRepository(signedIn = true, profile = staffUser(role = UserRole.COMMERCIAL, mustChangePassword = true))
        val result = ChangePasswordUseCase(repository)("piscina2026", "piscina2026")
        assertEquals("piscina2026", repository.changedPassword)
        val changed = result as ChangePasswordResult.Changed
        assertEquals(UserRole.COMMERCIAL, changed.session.role)
        assertEquals(false, changed.session.mustChangePassword)
    }

    @Test
    fun expiredSessionSignsOut() = runBlocking {
        val repository = FakeAuthRepository(
            signedIn = true,
            profile = staffUser(mustChangePassword = true),
            changePasswordError = AuthError.REQUIRES_RECENT_LOGIN,
        )
        val result = ChangePasswordUseCase(repository)("piscina2026", "piscina2026")
        assertEquals(ChangePasswordResult.SignedOut(AccessFailure.SESSION_EXPIRED), result)
        assertEquals(1, repository.signOutCalls)
    }

    @Test
    fun otherErrorsKeepTheForm() = runBlocking {
        val repository = FakeAuthRepository(
            signedIn = true,
            profile = staffUser(mustChangePassword = true),
            changePasswordError = AuthError.NETWORK,
        )
        val result = ChangePasswordUseCase(repository)("piscina2026", "piscina2026")
        assertEquals(ChangePasswordResult.Failed(AccessFailure.NETWORK), result)
        assertEquals(0, repository.signOutCalls)
    }
}
