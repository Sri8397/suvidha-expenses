package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectReceiptLevel
import com.just_sri.suvidha.expenses.data.DirectSyncState

/** Decides when an undelivered 1-to-1 chat entry stops retrying on its own and is shown as failed. */
internal object DirectDelivery {
    /** Sends keep retrying silently for this long after the message was written. */
    const val RETRY_WINDOW_MILLIS: Long = 10L * 60L * 1000L

    /** State after a send attempt that no relay accepted, or that threw. */
    fun stateAfterFailedAttempt(message: DirectMessageEntity, nowMillis: Long): String =
        if (nowMillis - message.createdAtMillis >= RETRY_WINDOW_MILLIS) DirectSyncState.FAILED else DirectSyncState.PENDING

    fun canRetry(message: DirectMessageEntity?): Boolean = message != null && message.isOutgoing && message.syncState == DirectSyncState.FAILED
}

internal object DirectReceipts {
    /** One receipt to send: [messageIds] are local row IDs to mark, [rumorIds] are what the friend's device knows. */
    data class Batch(val friendId: String, val level: String, val messageIds: List<String>, val rumorIds: List<String>)

    fun levelOwed(message: DirectMessageEntity): String = if (message.isSeen) DirectReceiptLevel.READ else DirectReceiptLevel.DELIVERED

    fun batches(due: List<DirectMessageEntity>): List<Batch> = due
        .filter { !it.isOutgoing && it.rumorId != null && levelOwed(it) != it.receiptSent }
        .groupBy { it.friendId to levelOwed(it) }
        .flatMap { (key, messages) -> messages.chunked(DirectChatWire.MAX_RECEIPT_IDS).map { chunk -> Batch(key.first, key.second, chunk.map { it.id }, chunk.mapNotNull { it.rumorId }) } }
}
