package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.ExpenseBreakdownUiState
import com.just_sri.suvidha.expenses.ui.BillParty
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.domain.DirectChatEntry
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.resolveSplitStatus
import com.just_sri.suvidha.expenses.ui.directBreakdownState
import com.just_sri.suvidha.expenses.ui.groupBreakdownState

/** A 1-to-1 split or settlement. Cancelling sends a delete that both phones apply. */
/** The bill as its own page, opened from chats, Home and ledger lists. */
@Composable
internal fun DirectBreakdownRoute(data: AppData, entryId: String, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val item: DirectChatEntry? = data.directEntries.find { it.original.id == entryId && it.isSplit }
    val friend: Friend? = item?.let { entry: DirectChatEntry -> data.friends.find { it.id == entry.original.friendId } }
    if (item == null || friend == null) return MissingBill(back)
    var isCancelling: Boolean by remember(item.original.id) { mutableStateOf(false) }
    val party = BillParty(friend.name, "Friend", "friend/${friend.id}", data.friendKey(friend.id), isGroup = false)
    val state: ExpenseBreakdownUiState = directBreakdownState(item.original, friend.name, item.isDeleted, item.original.isOutgoing, model.zone, data.ownId.orEmpty())
    BillPage(state, party, model.profileName, isCancelling || model.busy, back, navigate) {
        if (!isCancelling) {
            isCancelling = true
            model.deleteDirectMessage(friend.id, item.original.id)
        }
    }
}

@Composable
internal fun GroupBreakdownRoute(data: AppData, groupId: String, eventId: String, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val group: SharedGroupEntity? = data.groups.find { it.id == groupId }
    val record: SharedLedgerEventRecord? = data.events.find { it.id == eventId }
    if (group == null || record == null) return MissingBill(back)
    val party = BillParty(group.name, "Group", "group/${group.id}", null, isGroup = true)
    val state: ExpenseBreakdownUiState = groupBreakdownState(record, resolveSplitStatus(record, data.events), data, group, model.zone)
    BillPage(state, party, model.profileName, model.busy, back, navigate) { model.cancelSplit(group.id, record.id) }
}

@Composable
private fun MissingBill(back: () -> Unit) {
    PageColumn {
        PageHeader("Bill details", back)
        PageList { item { EmptyState("Split not found", "It may have been removed.") } }
    }
}
