package pt.guimagua.interna.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Test
import pt.guimagua.interna.domain.model.UserRole

class AccessDecisionTest {

    @Test
    fun missingProfileIsDenied() {
        assertEquals(AccessDecision.Denied(AccessFailure.PROFILE_NOT_FOUND), decideAccess(null))
    }

    @Test
    fun onlyTechniciansAndCommercialsAreAllowed() {
        assertEquals(AccessDecision.Denied(AccessFailure.ROLE_NOT_ALLOWED), decideAccess(staffUser(role = UserRole.ADMIN)))
        assertEquals(AccessDecision.Denied(AccessFailure.ROLE_NOT_ALLOWED), decideAccess(staffUser(role = UserRole.CLIENT)))
        assertEquals(AccessDecision.Denied(AccessFailure.ROLE_NOT_ALLOWED), decideAccess(staffUser(role = null)))
    }

    @Test
    fun roleIsCheckedBeforeActiveFlag() {
        val decision = decideAccess(staffUser(role = UserRole.ADMIN, isActive = false))
        assertEquals(AccessDecision.Denied(AccessFailure.ROLE_NOT_ALLOWED), decision)
    }

    @Test
    fun inactiveAccountIsDenied() {
        assertEquals(AccessDecision.Denied(AccessFailure.INACTIVE), decideAccess(staffUser(isActive = false)))
    }

    @Test
    fun allowedSessionKeepsRoleAndPasswordFlag() {
        val user = staffUser(role = UserRole.COMMERCIAL, mustChangePassword = true)
        assertEquals(
            AccessDecision.Allowed(StaffSession(user, UserRole.COMMERCIAL, mustChangePassword = true)),
            decideAccess(user),
        )
    }
}
