package uz.mahalla.beast.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun `email validation accepts common formats and rejects broken ones`() {
        assertTrue(Validators.isEmailValid("aziz@example.com"))
        assertTrue(Validators.isEmailValid("  user.name+tag@sub.mahalla.uz  "))
        assertFalse(Validators.isEmailValid("aziz@"))
        assertFalse(Validators.isEmailValid("@example.com"))
        assertFalse(Validators.isEmailValid("aziz example.com"))
        assertFalse(Validators.isEmailValid(""))
    }

    @Test
    fun `usernames are normalized and validated`() {
        assertEquals("aziz_1990", Validators.normalizeUsername("  Aziz 1990 "))
        assertTrue(Validators.isUsernameValid("aziz_1990"))
        assertTrue(Validators.isUsernameValid("abc"))
        assertFalse(Validators.isUsernameValid("ab"))
        assertFalse(Validators.isUsernameValid("Aziz"))
        assertFalse(Validators.isUsernameValid("имя_соседа"))
        assertFalse(Validators.isUsernameValid("a".repeat(21)))
    }

    @Test
    fun `passwords require at least eight chars with letters and digits`() {
        assertTrue(Validators.isPasswordValid("qwerty123"))
        assertTrue(Validators.isPasswordValid("Mahalla2026"))
        assertFalse(Validators.isPasswordValid("qwerty"))
        assertFalse(Validators.isPasswordValid("12345678"))
        assertFalse(Validators.isPasswordValid("a1"))
    }

    @Test
    fun `display name length bounds`() {
        assertTrue(Validators.isDisplayNameValid("Азиз"))
        assertTrue(Validators.isDisplayNameValid("Az"))
        assertFalse(Validators.isDisplayNameValid("A"))
        assertFalse(Validators.isDisplayNameValid("   "))
        assertFalse(Validators.isDisplayNameValid("x".repeat(41)))
    }

    @Test
    fun `supported languages normalize with fallback to russian`() {
        assertEquals("uz", SupportedLanguages.normalize("UZ"))
        assertEquals("en", SupportedLanguages.normalize("en-US"))
        assertEquals("ru", SupportedLanguages.normalize("de"))
        assertEquals("ru", SupportedLanguages.normalize(null))
    }
}
