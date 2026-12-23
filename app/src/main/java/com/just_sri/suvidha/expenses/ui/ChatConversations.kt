package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.DirectChatEntry
import com.just_sri.suvidha.expenses.domain.DirectChatProjection
import com.just_sri.suvidha.expenses.domain.SharedLedgerProjection
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import kotlin.math.abs

internal enum class ChatKind { FRIEND, GROUP }

/** Balances smaller than half a paisa count as settled. */
internal const val SETTLED_BALANCE_LIMIT: Double = 0.005

/** One row of the Chats hub. A positive [balance] means you are owed. */
internal data class ChatConversation(
    val id: String,
    val kind: ChatKind,
    val title: String,
    val preview: String,
    val timestampMillis: Long,
    val balance: Double,
    val currencyCode: String,
    val route: String,
    /** Something here waits for your approval; it is not part of any balance until you answer. */
    val needsAnswer: Boolean = false,
) {
    val isUnsettled: Boolean get() = abs(balance) >= SETTLED_BALANCE_LIMIT
}

internal enum class ChatFilter(val label: String) {
    ALL("All"), UNSETTLED("Unsettled"), GROUPS("Groups");

    fun matches(conversation: ChatConversation): Boolean = when (this) {
        ALL -> true
        UNSETTLED -> conversation.isUnsettled
        GROUPS -> conversation.kind == ChatKind.GROUP
    }
}

private const val NEEDS_ANSWER_PREVIEW: String = "Needs your approval"

private val GROUP_ACTIVITY_TYPES: Set<String> = setOf("chat_message", "expense_added")

/** Friends and the given groups, newest activity first. */
internal fun buildConversations(data: AppData, groups: List<SharedGroupEntity>, currencyCode: String): List<ChatConversation> =
    (data.friends.map { friend: Friend -> friendConversation(data, friend, currencyCode) } + groups.map { group: SharedGroupEntity -> groupConversation(data, group) })
        .sortedByDescending { it.timestampMillis }

internal fun filterConversations(conversations: List<ChatConversation>, filter: ChatFilter, query: String): List<ChatConversation> =
    conversations.filter { filter.matches(it) && (query.isBlank() || it.title.contains(query.trim(), true) || it.preview.contains(query.trim(), true)) }

private fun friendConversation(data: AppData, friend: Friend, currencyCode: String): ChatConversation {
    val latest: DirectChatEntry? = data.shownDirectEntries.filter { it.original.friendId == friend.id }.maxByOrNull { it.original.createdAtMillis }
    val needsAnswer: Boolean = data.shownDirectEntries.any { it.original.friendId == friend.id && DirectChatProjection.canAnswer(it) }
    return ChatConversation(
        id = friend.id, kind = ChatKind.FRIEND, title = friend.name,
        preview = if (needsAnswer) NEEDS_ANSWER_PREVIEW else latest?.let(::directPreview) ?: "No messages yet",
        timestampMillis = latest?.original?.createdAtMillis ?: friend.updatedAt,
        balance = data.balance(friend.id, currencyCode, currencyCode), currencyCode = currencyCode,
        route = "friend-chat/${friend.id}", needsAnswer = needsAnswer,
    )
}

private fun directPreview(entry: DirectChatEntry): String {
    val body: String = when {
        entry.isDeleted -> "Message deleted"
        entry.isSplit -> "Split: ${entry.text}"
        else -> entry.text
    }
    return if (entry.isOutgoing) "You: $body" else body
}

private fun groupConversation(data: AppData, group: SharedGroupEntity): ChatConversation {
    val latest: SharedLedgerEventRecord? = data.events.filter { it.groupId == group.id && it.actionType in GROUP_ACTIVITY_TYPES }.maxByOrNull { it.createdAtMillis }
    val projection: SharedLedgerProjection = data.projection(group)
    val netMinor: Long = data.ownId?.let { projection.balanceByMemberId[it] } ?: 0L
    val needsAnswer: Boolean = projection.pendingApprovals.any { it.debtorMemberId == data.ownId && it.eventId !in data.hiddenIds } || projection.pendingClaims.any { it.creditorMemberId == data.ownId }
    return ChatConversation(
        id = group.id, kind = ChatKind.GROUP, title = group.name,
        preview = if (needsAnswer) NEEDS_ANSWER_PREVIEW else latest?.let { "${data.label(it.actorMemberId)}: ${it.description}" } ?: "No messages yet",
        timestampMillis = latest?.createdAtMillis ?: group.updatedAtMillis,
        balance = SharedSplitMoney.format(netMinor, group.currencyCode).toDouble(), currencyCode = group.currencyCode,
        route = "group/${group.id}", needsAnswer = needsAnswer,
    )
}
