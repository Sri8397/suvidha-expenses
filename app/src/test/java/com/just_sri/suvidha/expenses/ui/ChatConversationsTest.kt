package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind
import com.just_sri.suvidha.expenses.data.DirectSyncState
import com.just_sri.suvidha.expenses.data.Friend
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatConversationsTest {
    private val inputFriends: List<Friend> = listOf(Friend("f1", "Asha", 100L), Friend("f2", "Nikhil", 50L))

    @Test
    fun friendsAreSortedByLatestDirectActivityWithPreviewAndBalance() {
        val inputMessages: List<DirectMessageEntity> = listOf(
            message("m1", "f2", "hello", isOutgoing = false, at = 900L),
            split("m2", "f2", "Cab", 10_000L, isPaidBySender = false, at = 1_000L),
        )
        val actualConversations: List<ChatConversation> = buildConversations(AppData(friends = inputFriends, directMessages = inputMessages), emptyList(), "INR")
        assertEquals(listOf("Nikhil", "Asha"), actualConversations.map { it.title })
        assertEquals("You: Split: Cab", actualConversations[0].preview)
        assertEquals(-50.0, actualConversations[0].balance, 0.0)
        assertEquals("No messages yet", actualConversations[1].preview)
        assertEquals("friend-chat/f2", actualConversations[0].route)
    }

    @Test
    fun hidingAPendingSplitRequestRemovesItFromTheListAndTheApprovalCount() {
        val inputRequest: DirectMessageEntity = DirectMessageEntity(
            id = "r1", friendId = "f1", isOutgoing = false, kind = DirectMessageKind.SPLIT_REQUEST, text = "Dinner", amountMinor = 20_000L, currencyCode = "INR",
            isPaidBySender = true, createdAtMillis = 1_000L, syncState = DirectSyncState.SENT, rumorId = "2".repeat(64),
        )
        val shownData: AppData = AppData(friends = inputFriends, directMessages = listOf(inputRequest))
        val hiddenData: AppData = AppData(friends = inputFriends, directMessages = listOf(inputRequest), hiddenIds = setOf("r1"))
        assertEquals(1, shownData.approvalsWaiting(emptyList()))
        assertEquals(0, hiddenData.approvalsWaiting(emptyList()))
        assertEquals(0, hiddenData.shownDirectEntries.size)
        assertEquals(0.0, buildConversations(shownData, emptyList(), "INR").first { it.title == "Asha" }.balance, 0.0)
    }

    private fun message(id: String, friendId: String, text: String, isOutgoing: Boolean, at: Long): DirectMessageEntity =
        DirectMessageEntity(id, friendId, isOutgoing, DirectMessageKind.MESSAGE, text, 0L, "", true, at, DirectSyncState.SENT)

    private fun split(id: String, friendId: String, title: String, amountMinor: Long, isPaidBySender: Boolean, at: Long): DirectMessageEntity =
        DirectMessageEntity(id, friendId, true, DirectMessageKind.SPLIT, title, amountMinor, "INR", isPaidBySender, at, DirectSyncState.SENT)
}
