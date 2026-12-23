package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.animation.core.LinearEasing
import org.junit.Assert.assertEquals
import org.junit.Test

class MotionTest {
    @Test
    fun stepProgressStaysBetweenZeroAndOne() {
        assertEquals(0f, stepProgress(50f, 100f, 200f, LinearEasing), 0f)
        assertEquals(0.5f, stepProgress(200f, 100f, 200f, LinearEasing), 0f)
        assertEquals(1f, stepProgress(900f, 100f, 200f, LinearEasing), 0f)
    }

    @Test
    fun countedAmountEndsOnTheExactAmount() {
        val expectedAmount: Double = 113_882.57
        assertEquals(0.0, countedAmount(0.0, expectedAmount, 0f), 0.0)
        assertEquals(50.0, countedAmount(0.0, 100.0, 0.5f), 0.0)
        assertEquals(expectedAmount, countedAmount(0.1, expectedAmount, 1f), 0.0)
    }
}
