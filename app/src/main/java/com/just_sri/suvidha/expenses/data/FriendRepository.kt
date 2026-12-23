package com.just_sri.suvidha.expenses.data

import androidx.room.withTransaction

/** Local persistence only. FriendService owns workflow validation. */
internal interface FriendRepository {
    suspend fun <T> withTransaction(block: suspend () -> T): T
    suspend fun findFriend(friendId: String): Friend?
    suspend fun getLinks(): List<SharedMemberFriendLinkEntity>
    suspend fun hasMember(groupId: String, memberId: String): Boolean
    suspend fun saveFriend(friend: Friend): Unit
    suspend fun deleteFriend(friendId: String): Unit
    suspend fun saveLink(link: SharedMemberFriendLinkEntity): Unit
    suspend fun deleteLink(memberId: String): Unit
}

internal class RoomFriendRepository(private val database: ExpenseDatabase) : FriendRepository {
    override suspend fun <T> withTransaction(block: suspend () -> T): T = database.withTransaction { block() }
    override suspend fun findFriend(friendId: String): Friend? = database.friends().getAll().find { it.id == friendId }
    override suspend fun getLinks(): List<SharedMemberFriendLinkEntity> = database.sharedMemberFriendLinks().getAll()
    override suspend fun hasMember(groupId: String, memberId: String): Boolean = database.sharedGroupMembers().find(groupId, memberId) != null
    override suspend fun saveFriend(friend: Friend): Unit = database.friends().save(friend)
    override suspend fun deleteFriend(friendId: String): Unit = database.friends().delete(friendId)
    override suspend fun saveLink(link: SharedMemberFriendLinkEntity): Unit = database.sharedMemberFriendLinks().save(link)
    override suspend fun deleteLink(memberId: String): Unit = database.sharedMemberFriendLinks().delete(memberId)
}
