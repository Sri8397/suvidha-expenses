package com.just_sri.suvidha.expenses.data

import androidx.room.withTransaction

/** Local persistence for 1-to-1 chat only. DirectChatService owns workflow validation. */
internal interface DirectChatRepository {
    suspend fun <T> withTransaction(block: suspend () -> T): T
    suspend fun findFriend(friendId: String): Friend?
    suspend fun findPublicId(friendId: String): String?
    suspend fun findFriendId(publicId: String): String?
    suspend fun findMessage(id: String): DirectMessageEntity?
    suspend fun findByRumorId(rumorId: String): DirectMessageEntity?
    suspend fun findChanges(referenceRumorId: String): List<DirectMessageEntity>
    /** Stores the gift wraps built for an outgoing entry, so retries resend exactly the same events. */
    suspend fun saveWraps(id: String, wrapEventJson: String, selfWrapEventJson: String?, rumorId: String): Unit
    suspend fun receiptsDue(): List<DirectMessageEntity>
    suspend fun markReceiptSent(ids: List<String>, level: String): Unit
    /** Changes an entry that has never left this device (no rumor ID yet); returns false once it has been wrapped. */
    suspend fun updateUnsentText(id: String, text: String): Boolean
    /** Removes an entry that has never left this device; returns false once it has been wrapped. */
    suspend fun deleteUnsent(id: String): Boolean
    suspend fun markSeen(friendId: String): Int
    /** Upgrades outgoing entries the friend acknowledged; a receipt never downgrades read to delivered. */
    suspend fun applyReceipt(friendId: String, level: String, rumorIds: List<String>): Unit
    /** Returns false when a message with the same ID is already stored. */
    suspend fun saveMessage(message: DirectMessageEntity): Boolean
    suspend fun saveContact(friend: Friend, publicId: String): Unit
    suspend fun pendingMessages(): List<DirectMessageEntity>
    suspend fun markDelivery(id: String, syncState: String, wrapEventJson: String?): Unit
}

internal class RoomDirectChatRepository(private val database: ExpenseDatabase) : DirectChatRepository {
    override suspend fun <T> withTransaction(block: suspend () -> T): T = database.withTransaction { block() }
    override suspend fun findFriend(friendId: String): Friend? = database.friends().getAll().find { it.id == friendId }
    override suspend fun findPublicId(friendId: String): String? =
        database.sharedMemberFriendLinks().getAll().find { it.friendId == friendId }?.memberId
    override suspend fun findFriendId(publicId: String): String? =
        database.sharedMemberFriendLinks().getAll().find { it.memberId == publicId }?.friendId
    override suspend fun findMessage(id: String): DirectMessageEntity? = database.directMessages().find(id)
    override suspend fun findByRumorId(rumorId: String): DirectMessageEntity? = database.directMessages().findByRumorId(rumorId)
    override suspend fun findChanges(referenceRumorId: String): List<DirectMessageEntity> = database.directMessages().findChanges(referenceRumorId)
    override suspend fun saveWraps(id: String, wrapEventJson: String, selfWrapEventJson: String?, rumorId: String): Unit =
        database.directMessages().saveWraps(id, wrapEventJson, selfWrapEventJson, rumorId)
    override suspend fun receiptsDue(): List<DirectMessageEntity> = database.directMessages().getReceiptsDue()
    override suspend fun markReceiptSent(ids: List<String>, level: String): Unit = database.directMessages().markReceiptSent(ids, level)
    override suspend fun updateUnsentText(id: String, text: String): Boolean = database.directMessages().updateUnsentText(id, text) > 0
    override suspend fun deleteUnsent(id: String): Boolean = database.directMessages().deleteUnsent(id) > 0
    override suspend fun markSeen(friendId: String): Int = database.directMessages().markSeen(friendId)
    override suspend fun applyReceipt(friendId: String, level: String, rumorIds: List<String>): Unit =
        if (level == DirectReceiptLevel.READ) database.directMessages().markRead(friendId, rumorIds) else database.directMessages().markDelivered(friendId, rumorIds)
    override suspend fun saveMessage(message: DirectMessageEntity): Boolean = database.directMessages().insert(message) != INSERT_IGNORED
    override suspend fun saveContact(friend: Friend, publicId: String): Unit = withTransaction {
        database.friends().save(friend)
        database.sharedMemberFriendLinks().save(SharedMemberFriendLinkEntity(publicId, friend.id, friend.updatedAt))
    }
    override suspend fun pendingMessages(): List<DirectMessageEntity> = database.directMessages().getPending()
    override suspend fun markDelivery(id: String, syncState: String, wrapEventJson: String?): Unit =
        database.directMessages().updateDelivery(id, syncState, wrapEventJson)

    private companion object {
        const val INSERT_IGNORED: Long = -1L
    }
}
