package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectSyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettlementProjectionTest {
    private val rumorId: String = "1".repeat(64)

    private fun row(id: String, isOutgoing: Boolean, kind: String = DirectMessageKind.SETTLEMENT, action: String = DirectMessageAction.NEW, createdAtMillis: Long = 1_000L): DirectMessageEntity =
        DirectMessageEntity(
            id = id, friendId = "friend-1", isOutgoing = isOutgoing, kind = kind, text = "UPI settlement", amountMinor = 5_000L, currencyCode = "INR",
            isPaidBySender = true, createdAtMillis = createdAtMillis, syncState = DirectSyncState.SENT, rumorId = if (action == DirectMessageAction.NEW) rumorId else id,
            action = action, referenceRumorId = if (action == DirectMessageAction.NEW) null else rumorId,
        )

    private fun entry(vararg rows: DirectMessageEntity): DirectChatEntry = DirectChatProjection.entries(rows.toList()).single()

    @Test
    fun aNewSettlementWaitsAndMovesNoBalance() {
        val actualEntry: DirectChatEntry = entry(row("claim", isOutgoing = false))
        assertEquals(ApprovalStatus.PENDING, actualEntry.approval)
        assertFalse(actualEntry.visible.isSplit)
        assertTrue(DirectChatProjection.canAnswer(actualEntry))
    }

    @Test
    fun approvingTurnsItIntoTheEvenSplitThatCancelsTheDebt() {
        val actualEntry: DirectChatEntry = entry(row("claim", isOutgoing = false), row("answer", isOutgoing = true, action = DirectMessageAction.APPROVE, createdAtMillis = 2_000L))
        assertEquals(ApprovalStatus.APPROVED, actualEntry.approval)
        assertTrue(actualEntry.visible.isSplit)
        assertEquals(10_000L, actualEntry.visible.amountMinor)
        assertEquals(5_000L, actualEntry.visible.nonPayerShareMinor)
        assertFalse(DirectChatProjection.canAnswer(actualEntry))
    }

    @Test
    fun decliningLeavesTheBalanceAlone() {
        val actualEntry: DirectChatEntry = entry(row("claim", isOutgoing = true), row("answer", isOutgoing = false, action = DirectMessageAction.DECLINE, createdAtMillis = 2_000L))
        assertEquals(ApprovalStatus.DECLINED, actualEntry.approval)
        assertFalse(actualEntry.visible.isSplit)
    }

    @Test
    fun theSenderCannotAnswerTheirOwnSettlement() {
        val actualEntry: DirectChatEntry = entry(row("claim", isOutgoing = true), row("answer", isOutgoing = true, action = DirectMessageAction.APPROVE, createdAtMillis = 2_000L))
        assertEquals(ApprovalStatus.PENDING, actualEntry.approval)
    }

    @Test
    fun theFirstAnswerWins() {
        val actualEntry: DirectChatEntry = entry(
            row("claim", isOutgoing = false),
            row("decline", isOutgoing = true, action = DirectMessageAction.DECLINE, createdAtMillis = 2_000L),
            row("approve", isOutgoing = true, action = DirectMessageAction.APPROVE, createdAtMillis = 3_000L),
        )
        assertEquals(ApprovalStatus.DECLINED, actualEntry.approval)
    }

    @Test
    fun anApprovedSettlementCannotBeDeletedByItsSender() {
        val actualEntry: DirectChatEntry = entry(
            row("claim", isOutgoing = true),
            row("approve", isOutgoing = false, action = DirectMessageAction.APPROVE, createdAtMillis = 2_000L),
            row("delete", isOutgoing = true, action = DirectMessageAction.DELETE, createdAtMillis = 3_000L),
        )
        assertFalse(actualEntry.isDeleted)
        assertFalse(DirectChatProjection.canDelete(actualEntry))
    }

    @Test
    fun anOpenSettlementCanBeWithdrawnButNotEdited() {
        val actualEntry: DirectChatEntry = entry(row("claim", isOutgoing = true))
        assertTrue(DirectChatProjection.canDelete(actualEntry))
        assertFalse(DirectChatProjection.canEdit(actualEntry, 2_000L))
    }
}
