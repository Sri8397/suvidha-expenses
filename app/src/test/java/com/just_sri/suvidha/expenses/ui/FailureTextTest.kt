package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.ui.components.failureText
import org.junit.Assert.assertEquals
import org.junit.Test

class FailureTextTest {
    private val inputFallback: String = "Could not complete this action. Try again."

    @Test
    fun appFailureKeepsItsMessage() {
        val inputFailure: Exception = IllegalStateException("Their balance must be settled first.")
        val actualText: String = failureText(inputFailure, inputFallback)
        assertEquals("Their balance must be settled first.", actualText)
    }

    @Test
    fun internalErrorShowsFallback() {
        val inputFailure: Exception = NoSuchElementException("Sequence is empty.")
        val actualText: String = failureText(inputFailure, inputFallback)
        assertEquals(inputFallback, actualText)
    }

    @Test
    fun blankAppMessageShowsFallback() {
        val inputFailure: Exception = IllegalArgumentException(" ")
        val actualText: String = failureText(inputFailure, inputFallback)
        assertEquals(inputFallback, actualText)
    }
}
