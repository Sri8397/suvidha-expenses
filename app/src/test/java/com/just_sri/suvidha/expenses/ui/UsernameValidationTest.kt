package com.just_sri.suvidha.expenses.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsernameValidationTest {

    private val reservedUsernames: Set<String> = setOf("admin", "suvidha", "root", "support", "official", "help")

    private fun sanitize(input: String): String =
        input.lowercase().filter { (it in 'a'..'z') || (it in '0'..'9') || it == '_' }.take(20)

    private fun validate(input: String, currentUsername: String): Pair<String, Boolean> {
        val sanitized: String = sanitize(input)
        val initial: String = currentUsername.removePrefix("@").lowercase().trim()
        return when {
            sanitized.isEmpty() -> "" to false
            sanitized.length < 3 -> "Minimum 3 characters required" to false
            reservedUsernames.contains(sanitized) -> "Username is already taken" to false
            sanitized == initial -> "Current username" to false
            else -> "Username is available" to true
        }
    }

    @Test
    fun sanitizationFiltersDisallowedCharactersAndEnforcesMaxLength() {
        assertEquals("sri_kant123", sanitize("Sri_Kant. 123!"))
        assertEquals("a".repeat(20), sanitize("a".repeat(30)))
    }

    @Test
    fun emptyUsernameIsDisabled() {
        val (message, canSave) = validate("", "srikant")
        assertEquals("", message)
        assertFalse(canSave)
    }

    @Test
    fun tooShortUsernameShowsMinimumCharactersRequired() {
        val (message, canSave) = validate("ab", "srikant")
        assertEquals("Minimum 3 characters required", message)
        assertFalse(canSave)
    }

    @Test
    fun reservedUsernamesAreMarkedTaken() {
        for (reserved in reservedUsernames) {
            val (message, canSave) = validate(reserved, "srikant")
            assertEquals("Username is already taken", message)
            assertFalse(canSave)
        }
    }

    @Test
    fun unchangedUsernameShowsCurrentUsername() {
        val (message, canSave) = validate("srikant", "srikant")
        assertEquals("Current username", message)
        assertFalse(canSave)
    }

    @Test
    fun validNewUsernameIsAvailableAndCanSave() {
        val (message, canSave) = validate("srikant_new", "srikant")
        assertEquals("Username is available", message)
        assertTrue(canSave)
    }
}
