package com.just_sri.suvidha.expenses.backup

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectSyncState

/** Chooses which backed-up 1-to-1 entries are restored, and makes sure a restore never re-sends them. */
internal object DirectMessageRestorePolicy {
    private val interruptedSyncStates: Set<String> = setOf(DirectSyncState.PENDING, DirectSyncState.FAILED)

    fun selectRestorable(
        messages: List<DirectMessageEntity>,
        friendIds: Set<String>,
        existingRumorIds: Set<String>,
    ): List<DirectMessageEntity> {
        val candidates: List<DirectMessageEntity> = messages.filter { isFriendPresent(it, friendIds) && !isRumorKnown(it, existingRumorIds) }
        val withoutRumorId: List<DirectMessageEntity> = candidates.filter { it.rumorId == null }
        val withRumorId: List<DirectMessageEntity> = candidates.filter { it.rumorId != null }.distinctBy { it.rumorId }
        return (withoutRumorId + withRumorId).map(::markInterruptedSend)
    }

    private fun isFriendPresent(message: DirectMessageEntity, friendIds: Set<String>): Boolean = message.friendId in friendIds

    private fun isRumorKnown(message: DirectMessageEntity, existingRumorIds: Set<String>): Boolean {
        val rumorId: String? = message.rumorId
        return rumorId != null && rumorId in existingRumorIds
    }

    private fun markInterruptedSend(message: DirectMessageEntity): DirectMessageEntity =
        if (message.isOutgoing && message.syncState in interruptedSyncStates) {
            message.copy(syncState = DirectSyncState.FAILED)
        } else {
            message
        }
}
