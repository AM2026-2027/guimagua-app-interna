package pt.guimagua.interna.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StaffCredentialsTest {

    @Test
    fun buildsTheSameEmailAsTheBackoffice() {
        // Igual a staffEmailFor do backoffice (src/features/team/utils/username.js).
        assertEquals("empresa+bruno.castro@gmail.com", StaffCredentials.staffEmailFor("bruno.castro", "empresa@gmail.com"))
        assertEquals("empresa+bruno.m.castro2@gmail.com", StaffCredentials.staffEmailFor("bruno.m.castro2", "Empresa@Gmail.com"))
    }

    @Test
    fun toleratesQuotesAndSpacesAroundTheBase() {
        assertEquals("empresa+ana@gmail.com", StaffCredentials.staffEmailFor("ana", " \"empresa@gmail.com\" "))
    }

    @Test
    fun invalidOrMissingBaseGivesNoEmail() {
        assertNull(StaffCredentials.staffEmailFor("ana", ""))
        assertNull(StaffCredentials.staffEmailFor("ana", "empresa+outro@gmail.com"))
        assertNull(StaffCredentials.staffEmailFor("ana", "sem-arroba"))
        assertNull(StaffCredentials.staffEmailFor("", "empresa@gmail.com"))
    }

    @Test
    fun normalizesWhatThePersonTypes() {
        assertEquals("bruno.castro", StaffCredentials.normalizeUsername("  Bruno.Castro "))
    }

    @Test
    fun validatesTheUsername() {
        assertEquals(UsernameError.REQUIRED, StaffCredentials.validateUsername(""))
        assertEquals(UsernameError.CONTAINS_AT, StaffCredentials.validateUsername("bruno@gmail.com"))
        assertEquals(UsernameError.INVALID, StaffCredentials.validateUsername("bruno castro"))
        assertEquals(UsernameError.INVALID, StaffCredentials.validateUsername("bruno..castro"))
        assertEquals(UsernameError.INVALID, StaffCredentials.validateUsername(".bruno"))
        assertNull(StaffCredentials.validateUsername("bruno.m.castro2"))
    }
}
