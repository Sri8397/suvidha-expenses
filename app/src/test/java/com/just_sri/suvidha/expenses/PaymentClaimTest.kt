package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.SharedDebtUnit
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerEvent
import com.just_sri.suvidha.expenses.domain.SharedLedgerProjection
import com.just_sri.suvidha.expenses.domain.SharedPaymentClaim
import com.just_sri.suvidha.expenses.domain.projectSharedLedger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentClaimTest {
    private val expense = event("expense", "alice", emptySet(), SharedLedgerAction.ExpenseAdded("INR", listOf(SharedDebtUnit("debt-1", "alice", "bob", 1_000L))))
    private val claim = event("claim", "bob", setOf("expense"), SharedLedgerAction.PaymentClaimed("debt-1", 400L))

    private fun event(id: String, actor: String, parents: Set<String>, action: SharedLedgerAction) =
        SharedLedgerEvent(id, "group-1", actor, parents, 1L, action)

    private fun project(vararg events: SharedLedgerEvent): SharedLedgerProjection = projectSharedLedger("group-1", events.toList(), "INR")

    @Test
    fun aClaimWaitsAndLeavesBalancesAlone() {
        val actualProjection: SharedLedgerProjection = project(expense, claim)
        assertEquals(listOf(SharedPaymentClaim("claim", "debt-1", "bob", "alice", 400L)), actualProjection.pendingClaims)
        assertEquals(1_000L, actualProjection.debtById.getValue("debt-1").remainingAmountMinor)
    }

    @Test
    fun approvingSettlesTheClaimedAmount() {
        val approval = event("approve", "alice", setOf("claim"), SharedLedgerAction.PaymentClaimResolved("claim", true))
        val actualProjection: SharedLedgerProjection = project(expense, claim, approval)
        assertEquals(600L, actualProjection.debtById.getValue("debt-1").remainingAmountMinor)
        assertTrue(actualProjection.pendingClaims.isEmpty())
    }

    @Test
    fun decliningClosesTheClaimAndChangesNothing() {
        val decline = event("decline", "alice", setOf("claim"), SharedLedgerAction.PaymentClaimResolved("claim", false))
        val actualProjection: SharedLedgerProjection = project(expense, claim, decline)
        assertEquals(1_000L, actualProjection.debtById.getValue("debt-1").remainingAmountMinor)
        assertTrue(actualProjection.pendingClaims.isEmpty())
    }

    @Test
    fun onlyTheDebtorCanClaim() {
        val forged = event("forged", "alice", setOf("expense"), SharedLedgerAction.PaymentClaimed("debt-1", 100L))
        assertEquals(setOf("forged"), project(expense, forged).rejectedEvents.keys)
    }

    @Test
    fun aClaimCannotExceedWhatIsOwed() {
        val tooMuch = event("too-much", "bob", setOf("expense"), SharedLedgerAction.PaymentClaimed("debt-1", 1_001L))
        assertEquals(setOf("too-much"), project(expense, tooMuch).rejectedEvents.keys)
    }

    @Test
    fun onlyTheCreditorCanAnswerAndOnlyOnce() {
        val selfApproval = event("self", "bob", setOf("claim"), SharedLedgerAction.PaymentClaimResolved("claim", true))
        val approval = event("approve", "alice", setOf("claim"), SharedLedgerAction.PaymentClaimResolved("claim", true))
        val second = event("second", "alice", setOf("approve"), SharedLedgerAction.PaymentClaimResolved("claim", true))
        val actualProjection: SharedLedgerProjection = project(expense, claim, selfApproval, approval, second)
        assertEquals(setOf("self", "second"), actualProjection.rejectedEvents.keys)
        assertEquals(600L, actualProjection.debtById.getValue("debt-1").remainingAmountMinor)
    }

    @Test
    fun aClaimThatTheDebtNoLongerCoversIsNotListed() {
        val removed = event("removed", "alice", setOf("claim"), SharedLedgerAction.DebtRemoved("debt-1"))
        assertTrue(project(expense, claim, removed).pendingClaims.isEmpty())
    }
}
