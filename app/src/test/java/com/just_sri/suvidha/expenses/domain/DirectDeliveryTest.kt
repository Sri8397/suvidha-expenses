package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectSyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectDeliveryTest {
    private val createdAtMillis: Long = 1_000_000L

    @Test
    fun failedAttemptInsideRetryWindowStaysPending() {
        val inputMessage: DirectMessageEntity = message(DirectSyncState.PENDING)
        val inputNowMillis: Long = createdAtMillis + DirectDelivery.RETRY_WINDOW_MILLIS - 1L
        val actualState: String = DirectDelivery.stateAfterFailedAttempt(inputMessage, inputNowMillis)
        assertEquals(DirectSyncState.PENDING, actualState)
    }

    @Test
    fun failedAttemptAfterRetryWindowBecomesFailed() {
        val inputMessage: DirectMessageEntity = message(DirectSyncState.PENDING)
        val inputNowMillis: Long = createdAtMillis + DirectDelivery.RETRY_WINDOW_MILLIS
        val actualState: String = DirectDelivery.stateAfterFailedAttempt(inputMessage, inputNowMillis)
        assertEquals(DirectSyncState.FAILED, actualState)
    }

    @Test
    fun onlyFailedOutgoingMessagesCanBeRetried() {
        val inputFailed: DirectMessageEntity = message(DirectSyncState.FAILED)
        val inputSent: DirectMessageEntity = message(DirectSyncState.SENT)
        val inputIncoming: DirectMessageEntity = message(DirectSyncState.FAILED).copy(isOutgoing = false)
        assertTrue(DirectDelivery.canRetry(inputFailed))
        assertFalse(DirectDelivery.canRetry(inputSent))
        assertFalse(DirectDelivery.canRetry(inputIncoming))
        assertFalse(DirectDelivery.canRetry(null))
    }

    private fun message(syncState: String): DirectMessageEntity = DirectMessageEntity(
        id = "message-1", friendId = "friend-1", isOutgoing = true, kind = DirectMessageKind.MESSAGE, text = "hi", amountMinor = 0L,
        currencyCode = "", isPaidBySender = true, createdAtMillis = createdAtMillis, syncState = syncState,
    )
}
