package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectSyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitRequestProjectionTest {
    private val rumorId: String = "2".repeat(64)

    private fun row(id: String, isOutgoing: Boolean, action: String = DirectMessageAction.NEW, createdAtMillis: Long = 1_000L): DirectMessageEntity =
        DirectMessageEntity(
            id = id, friendId = "friend-1", isOutgoing = isOutgoing, kind = DirectMessageKind.SPLIT_REQUEST, text = "Dinner", amountMinor = 20_000L, currencyCode = "INR",
            isPaidBySender = true, createdAtMillis = createdAtMillis, syncState = DirectSyncState.SENT, rumorId = if (action == DirectMessageAction.NEW) rumorId else id,
            action = action, referenceRumorId = if (action == DirectMessageAction.NEW) null else rumorId,
        )

    private fun entry(vararg rows: DirectMessageEntity): DirectChatEntry = DirectChatProjection.entries(rows.toList()).single()

    @Test
    fun aNewSplitIsStillASplitInTheChatButCountsForNothing() {
        val actualEntry: DirectChatEntry = entry(row("ask", isOutgoing = false))
        assertTrue(actualEntry.isSplit)
        assertEquals(ApprovalStatus.PENDING, actualEntry.approval)
        assertFalse(actualEntry.visible.isSplit)
        assertTrue(DirectChatProjection.canAnswer(actualEntry))
    }

    @Test
    fun approvingMakesItTheSplitThatMovesTheBalance() {
        val actualEntry: DirectChatEntry = entry(row("ask", isOutgoing = false), row("answer", isOutgoing = true, DirectMessageAction.APPROVE, 2_000L))
        assertEquals(ApprovalStatus.APPROVED, actualEntry.approval)
        assertTrue(actualEntry.visible.isSplit)
        assertEquals(20_000L, actualEntry.visible.amountMinor)
        assertEquals(10_000L, actualEntry.visible.nonPayerShareMinor)
    }

    @Test
    fun decliningKeepsItOutOfTheBalanceForGood() {
        val actualEntry: DirectChatEntry = entry(row("ask", isOutgoing = true), row("answer", isOutgoing = false, DirectMessageAction.DECLINE, 2_000L))
        assertEquals(ApprovalStatus.DECLINED, actualEntry.approval)
        assertFalse(actualEntry.visible.isSplit)
    }

    @Test
    fun theSenderCannotApproveTheirOwnSplit() {
        val actualEntry: DirectChatEntry = entry(row("ask", isOutgoing = true), row("answer", isOutgoing = true, DirectMessageAction.APPROVE, 2_000L))
        assertEquals(ApprovalStatus.PENDING, actualEntry.approval)
        assertFalse(DirectChatProjection.canAnswer(actualEntry))
    }

    @Test
    fun theSenderCanStillCancelEvenAnApprovedSplit() {
        val actualEntry: DirectChatEntry = entry(
            row("ask", isOutgoing = true),
            row("approve", isOutgoing = false, DirectMessageAction.APPROVE, 2_000L),
            row("delete", isOutgoing = true, DirectMessageAction.DELETE, 3_000L),
        )
        assertTrue(actualEntry.isDeleted)
        assertTrue(DirectChatProjection.active(listOf(row("ask", isOutgoing = true))).none { it.isSplit })
    }

    @Test
    fun onlyApprovedSplitsAppearAmongTheActiveEntries() {
        val rows: List<DirectMessageEntity> = listOf(row("ask", isOutgoing = false), row("answer", isOutgoing = true, DirectMessageAction.APPROVE, 2_000L))
        assertEquals(1, DirectChatProjection.active(rows).count { it.isSplit })
    }
}
