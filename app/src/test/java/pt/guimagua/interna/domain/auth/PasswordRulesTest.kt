package pt.guimagua.interna.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordRulesTest {

    @Test
    fun requiresMinimumLength() {
        assertEquals(NewPasswordError.TOO_SHORT, PasswordRules.validate("abc123", "abc123"))
    }

    @Test
    fun requiresLettersAndDigits() {
        assertEquals(NewPasswordError.MISSING_LETTER, PasswordRules.validate("12345678", "12345678"))
        assertEquals(NewPasswordError.MISSING_DIGIT, PasswordRules.validate("abcdefgh", "abcdefgh"))
    }

    @Test
    fun requiresMatchingConfirmation() {
        assertEquals(NewPasswordError.CONFIRMATION_MISMATCH, PasswordRules.validate("piscina2026", "piscina2027"))
    }

    @Test
    fun acceptsAValidPassword() {
        assertNull(PasswordRules.validate("piscina2026", "piscina2026"))
    }
}
