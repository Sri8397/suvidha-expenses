package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.SharedDebtUnit
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.domain.SharedLedgerEvent
import com.just_sri.suvidha.expenses.domain.SharedLedgerProjection
import com.just_sri.suvidha.expenses.domain.SharedPendingApproval
import com.just_sri.suvidha.expenses.domain.projectSharedLedger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitApprovalTest {
    private val debts: List<SharedDebtUnit> = listOf(SharedDebtUnit("debt-bob", "alice", "bob", 600L), SharedDebtUnit("debt-cy", "alice", "cy", 400L))
    private val asked = event("asked", "alice", emptySet(), SharedLedgerAction.ExpenseAdded("INR", debts, needsApproval = true), "Dinner")
    private val plain = event("plain", "alice", emptySet(), SharedLedgerAction.ExpenseAdded("INR", debts))

    private fun event(id: String, actor: String, parents: Set<String>, action: SharedLedgerAction, description: String = "") =
        SharedLedgerEvent(id, "group-1", actor, parents, 1L, action, description)

    private fun project(vararg events: SharedLedgerEvent): SharedLedgerProjection = projectSharedLedger("group-1", events.toList(), "INR")

    @Test
    fun aSplitThatNeedsApprovalStaysOutOfEveryBalance() {
        val actualProjection: SharedLedgerProjection = project(asked)
        assertTrue(actualProjection.balanceByMemberId.isEmpty())
        assertTrue(actualProjection.debtById.isEmpty())
        assertEquals(listOf(SharedPendingApproval("asked", "debt-bob", "alice", "bob", 600L, "Dinner"), SharedPendingApproval("asked", "debt-cy", "alice", "cy", 400L, "Dinner")), actualProjection.pendingApprovals)
    }

    @Test
    fun aSplitWithoutTheFlagCountsAtOnce() {
        val actualProjection: SharedLedgerProjection = project(plain)
        assertEquals(mapOf("alice" to 1_000L, "bob" to -600L, "cy" to -400L), actualProjection.balanceByMemberId)
        assertTrue(actualProjection.pendingApprovals.isEmpty())
    }

    @Test
    fun approvingMakesOnlyThatDebtCount() {
        val approval = event("ok", "bob", setOf("asked"), SharedLedgerAction.DebtAnswered("debt-bob", true))
        val actualProjection: SharedLedgerProjection = project(asked, approval)
        assertEquals(mapOf("alice" to 600L, "bob" to -600L), actualProjection.balanceByMemberId)
        assertEquals(listOf("debt-cy"), actualProjection.pendingApprovals.map { it.debtUnitId })
    }

    @Test
    fun decliningVoidsTheDebtForGood() {
        val decline = event("no", "cy", setOf("asked"), SharedLedgerAction.DebtAnswered("debt-cy", false))
        val late = event("late", "cy", setOf("no"), SharedLedgerAction.DebtAnswered("debt-cy", true))
        val actualProjection: SharedLedgerProjection = project(asked, decline, late)
        assertTrue(actualProjection.balanceByMemberId.isEmpty())
        assertEquals(setOf("late"), actualProjection.rejectedEvents.keys)
    }

    @Test
    fun onlyTheDebtorCanAnswer() {
        val forged = event("forged", "alice", setOf("asked"), SharedLedgerAction.DebtAnswered("debt-bob", true))
        val wrongPerson = event("wrong", "cy", setOf("asked"), SharedLedgerAction.DebtAnswered("debt-bob", true))
        val actualProjection: SharedLedgerProjection = project(asked, forged, wrongPerson)
        assertEquals(setOf("forged", "wrong"), actualProjection.rejectedEvents.keys)
        assertTrue(actualProjection.balanceByMemberId.isEmpty())
    }

    @Test
    fun anUnapprovedDebtCannotBePaidOrClaimed() {
        val settle = event("settle", "alice", setOf("asked"), SharedLedgerAction.SettlementRecorded(listOf(com.just_sri.suvidha.expenses.domain.SharedSettlementAllocation("debt-bob", 100L))))
        val claim = event("claim", "bob", setOf("asked"), SharedLedgerAction.PaymentClaimed("debt-bob", 100L))
        assertEquals(setOf("settle", "claim"), project(asked, settle, claim).rejectedEvents.keys)
    }

    @Test
    fun theAuthorCanCancelADebtThatIsStillWaiting() {
        val cancel = event("cancel", "alice", setOf("asked"), SharedLedgerAction.DebtRemoved("debt-bob"))
        val answerAfter = event("after", "bob", setOf("cancel"), SharedLedgerAction.DebtAnswered("debt-bob", true))
        val actualProjection: SharedLedgerProjection = project(asked, cancel, answerAfter)
        assertEquals(listOf("debt-cy"), actualProjection.pendingApprovals.map { it.debtUnitId })
        assertEquals(setOf("after"), actualProjection.rejectedEvents.keys)
    }

    @Test
    fun aDebtIdCannotBeReusedOnceVoided() {
        val decline = event("no", "bob", setOf("asked"), SharedLedgerAction.DebtAnswered("debt-bob", false))
        val reuse = event("reuse", "alice", setOf("no"), SharedLedgerAction.ExpenseAdded("INR", listOf(SharedDebtUnit("debt-bob", "alice", "bob", 50L))))
        assertEquals(setOf("reuse"), project(asked, decline, reuse).rejectedEvents.keys)
    }

    @Test
    fun theFlagAndTheAnswerSurviveTheCodec() {
        val expense: SharedLedgerAction = SharedLedgerAction.ExpenseAdded("INR", debts, needsApproval = true)
        val answer: SharedLedgerAction = SharedLedgerAction.DebtAnswered("debt-bob", true)
        val (expenseType, expenseJson) = SharedLedgerCodec.encodeAction(expense)
        val (answerType, answerJson) = SharedLedgerCodec.encodeAction(answer)
        assertEquals(expense, SharedLedgerCodec.decodeAction(expenseType, expenseJson))
        assertEquals(answer, SharedLedgerCodec.decodeAction(answerType, answerJson))
    }

    @Test
    fun anOlderPayloadWithoutTheFlagStillCounts() {
        val (type, json) = SharedLedgerCodec.encodeAction(SharedLedgerAction.ExpenseAdded("INR", debts))
        assertTrue(!json.contains("needsApproval"))
        assertEquals(SharedLedgerAction.ExpenseAdded("INR", debts), SharedLedgerCodec.decodeAction(type, json))
    }
}
