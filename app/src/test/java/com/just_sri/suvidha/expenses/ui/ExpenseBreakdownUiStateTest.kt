package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseBreakdownUiStateTest {
    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun split(title: String, amountMinor: Long, isOutgoing: Boolean = true, isPaidBySender: Boolean = true): DirectMessageEntity =
        DirectMessageEntity("id", "aman", isOutgoing, DirectMessageKind.SPLIT, title, amountMinor, "INR", isPaidBySender, 0L, "sent")

    @Test
    fun youPaidShowsEachHalfAndWhoOwes() {
        val actualState: ExpenseBreakdownUiState = directBreakdownState(split("Dinner at Toit", 61_700L), "Aman", false, true, zone)
        assertEquals("Dinner at Toit", actualState.title)
        assertEquals("₹617", actualState.amountText)
        assertEquals(listOf("You · Paid ₹617", "Aman · Owes you"), actualState.rows.map { row -> "${row.label} · ${row.note}" })
        assertEquals(listOf("₹308.50", "₹308.50"), actualState.rows.map { it.amountText })
        assertEquals("You", actualState.facts.first { it.label == "Paid by" }.value)
        assertEquals("₹617", actualState.facts.first { it.label == "Total bill" }.value)
        assertEquals("food", actualState.facts.first { it.label == "Category" }.value.lowercase())
        assertTrue(actualState.canCancel)
    }

    @Test
    fun theOddPaisaStaysWithThePayer() {
        val actualState: ExpenseBreakdownUiState = directBreakdownState(split("Tea", 10_001L), "Aman", false, true, zone)
        assertEquals(listOf("₹50.01", "₹50"), actualState.rows.map { it.amountText })
    }

    @Test
    fun aCancelledEntryCannotBeCancelledAgain() {
        val actualState: ExpenseBreakdownUiState = directBreakdownState(split("Tea", 10_000L), "Aman", true, true, zone)
        assertTrue(actualState.isCancelled)
        assertFalse(actualState.canCancel)
    }

    @Test
    fun onlyTheSenderCanCancel() {
        val actualState: ExpenseBreakdownUiState = directBreakdownState(split("Tea", 10_000L, isOutgoing = false), "Aman", false, false, zone)
        assertFalse(actualState.canCancel)
    }

    @Test
    fun aSettlementShowsTheAmountPaidAndNoSplitRows() {
        val actualState: ExpenseBreakdownUiState = directBreakdownState(split("UPI settlement", 10_000L), "Aman", false, true, zone)
        assertEquals("UPI settlement", actualState.title)
        assertEquals("₹50", actualState.amountText)
        assertTrue(actualState.rows.isEmpty())
        assertEquals("Settlement", actualState.contextLabel)
        assertNull(actualState.rows.firstOrNull())
    }
}
