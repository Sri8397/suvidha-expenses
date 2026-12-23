package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectReceiptLevel
import com.just_sri.suvidha.expenses.data.DirectSyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectReceiptsTest {
    private val friendOneId: String = "friend-1"
    private val friendTwoId: String = "friend-2"
    private val rumorIdOne: String = "1".repeat(64)
    private val rumorIdTwo: String = "2".repeat(64)
    private val rumorIdThree: String = "3".repeat(64)
    private val batchSizeLimit: Int = DirectChatWire.MAX_RECEIPT_IDS
    private val backlogSize: Int = DirectChatWire.MAX_RECEIPT_IDS * 2 + 50

    @Test
    fun levelOwedIsReadOnceSeenAndDeliveredBeforeThat() {
        val inputUnseen: DirectMessageEntity = incoming("message-1", friendOneId, rumorIdOne, isSeen = false)
        val inputSeen: DirectMessageEntity = incoming("message-2", friendOneId, rumorIdTwo, isSeen = true)
        assertEquals(DirectReceiptLevel.DELIVERED, DirectReceipts.levelOwed(inputUnseen))
        assertEquals(DirectReceiptLevel.READ, DirectReceipts.levelOwed(inputSeen))
    }

    @Test
    fun batchesGroupIncomingMessagesByFriendAndOwedLevel() {
        val inputDue: List<DirectMessageEntity> = listOf(
            incoming("message-1", friendOneId, rumorIdOne, isSeen = false),
            incoming("message-2", friendOneId, rumorIdTwo, isSeen = true),
            incoming("message-3", friendTwoId, rumorIdThree, isSeen = false),
        )
        val actualBatches: List<DirectReceipts.Batch> = DirectReceipts.batches(inputDue)
        val expectedBatches: List<DirectReceipts.Batch> = listOf(
            DirectReceipts.Batch(friendOneId, DirectReceiptLevel.DELIVERED, listOf("message-1"), listOf(rumorIdOne)),
            DirectReceipts.Batch(friendOneId, DirectReceiptLevel.READ, listOf("message-2"), listOf(rumorIdTwo)),
            DirectReceipts.Batch(friendTwoId, DirectReceiptLevel.DELIVERED, listOf("message-3"), listOf(rumorIdThree)),
        )
        assertEquals(expectedBatches, actualBatches)
    }

    @Test
    fun batchesSkipRowsAlreadyAtTheOwedLevel() {
        val inputDue: List<DirectMessageEntity> = listOf(
            incoming("message-1", friendOneId, rumorIdOne, isSeen = false, receiptSent = DirectReceiptLevel.DELIVERED),
            incoming("message-2", friendOneId, rumorIdTwo, isSeen = true, receiptSent = DirectReceiptLevel.READ),
            incoming("message-3", friendOneId, rumorIdThree, isSeen = true, receiptSent = DirectReceiptLevel.DELIVERED),
        )
        val actualBatches: List<DirectReceipts.Batch> = DirectReceipts.batches(inputDue)
        val expectedBatches: List<DirectReceipts.Batch> = listOf(
            DirectReceipts.Batch(friendOneId, DirectReceiptLevel.READ, listOf("message-3"), listOf(rumorIdThree)),
        )
        assertEquals(expectedBatches, actualBatches)
    }

    @Test
    fun batchesSkipOutgoingRowsAndRowsWithoutRumorId() {
        val inputDue: List<DirectMessageEntity> = listOf(
            incoming("message-1", friendOneId, rumorId = null, isSeen = false),
            incoming("message-2", friendOneId, rumorIdTwo, isSeen = false).copy(isOutgoing = true),
        )
        assertTrue(DirectReceipts.batches(inputDue).isEmpty())
    }

    @Test
    fun batchesChunkALargeBacklogAtMaxReceiptIds() {
        val inputDue: List<DirectMessageEntity> = (0 until backlogSize).map { index: Int ->
            incoming("message-$index", friendOneId, index.toString(16).padStart(RUMOR_ID_LENGTH, '0'), isSeen = false)
        }
        val actualBatches: List<DirectReceipts.Batch> = DirectReceipts.batches(inputDue)
        assertEquals(listOf(batchSizeLimit, batchSizeLimit, 50), actualBatches.map { it.rumorIds.size })
        assertEquals(inputDue.map { it.id }, actualBatches.flatMap { it.messageIds })
    }

    private fun incoming(
        id: String,
        friendId: String,
        rumorId: String?,
        isSeen: Boolean,
        receiptSent: String = DirectReceiptLevel.NONE,
    ): DirectMessageEntity = DirectMessageEntity(
        id = id, friendId = friendId, isOutgoing = false, kind = DirectMessageKind.MESSAGE, text = "hey", amountMinor = 0L,
        currencyCode = "", isPaidBySender = false, createdAtMillis = 1_000L, syncState = DirectSyncState.RECEIVED,
        rumorId = rumorId, isSeen = isSeen, receiptSent = receiptSent,
    )

    private companion object {
        const val RUMOR_ID_LENGTH: Int = 64
    }
}
