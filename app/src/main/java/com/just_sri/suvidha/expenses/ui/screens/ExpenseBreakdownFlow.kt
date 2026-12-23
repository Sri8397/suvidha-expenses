package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.just_sri.suvidha.expenses.constants.SheetHeight
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.domain.DirectChatEntry
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.BreakdownStep
import com.just_sri.suvidha.expenses.ui.ExpenseBreakdownUiState
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import com.just_sri.suvidha.expenses.ui.components.BreakdownActions
import com.just_sri.suvidha.expenses.ui.components.ExpenseBreakdownSheet
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.SplitStatus
import com.just_sri.suvidha.expenses.ui.components.resolveSplitStatus
import com.just_sri.suvidha.expenses.ui.directBreakdownState
import com.just_sri.suvidha.expenses.ui.groupBreakdownState

/** A 1-to-1 split or settlement. Cancelling sends a delete that both phones apply. */
@Composable
internal fun DirectBreakdownHost(item: DirectChatEntry, friend: Friend, model: AppViewModel, onDismiss: () -> Unit) {
    var isCancelling: Boolean by remember(item.original.id) { mutableStateOf(false) }
    val state: ExpenseBreakdownUiState = directBreakdownState(item.original, friend.name, item.isDeleted, item.original.isOutgoing, model.zone)
    BreakdownHost(state, isCancelling || model.busy, onDismiss) {
        if (!isCancelling) {
            isCancelling = true
            model.deleteDirectMessage(friend.id, item.original.id)
        }
    }
}

/** A group expense. Only the person who added it can cancel it. */
@Composable
internal fun GroupBreakdownHost(record: SharedLedgerEventRecord, group: SharedGroupEntity, data: AppData, model: AppViewModel, onDismiss: () -> Unit) {
    val status: SplitStatus = resolveSplitStatus(record, data.events)
    val state: ExpenseBreakdownUiState = groupBreakdownState(record, status, data, group, model.zone)
    BreakdownHost(state, model.busy, onDismiss) { model.cancelSplit(group.id, record.id) }
}

@Composable
private fun BreakdownHost(state: ExpenseBreakdownUiState, isBusy: Boolean, onDismiss: () -> Unit, onCancelEntry: () -> Unit) {
    var isAsking: Boolean by remember { mutableStateOf(false) }
    val step: BreakdownStep = when {
        state.isCancelled -> BreakdownStep.CANCELLED
        isAsking -> BreakdownStep.CONFIRM
        else -> BreakdownStep.VIEW
    }
    val actions = BreakdownActions(onAskCancel = { isAsking = true }, onKeep = { isAsking = false }, onCancelEntry = onCancelEntry, onClose = onDismiss)
    ExpenseBreakdownSheet(state, step, isBusy, actions)
}

/** Opened from Home and ledger lists: the breakdown over an empty canvas. */
@Composable
internal fun DirectBreakdownRoute(data: AppData, entryId: String, model: AppViewModel, back: () -> Unit) {
    val item: DirectChatEntry? = data.directEntries.find { it.original.id == entryId && it.isSplit }
    val friend: Friend? = item?.let { entry: DirectChatEntry -> data.friends.find { it.id == entry.original.friendId } }
    PageColumn {}
    if (item != null && friend != null) DirectBreakdownHost(item, friend, model, back) else MissingBreakdownSheet(back)
}

@Composable
internal fun GroupBreakdownRoute(data: AppData, groupId: String, eventId: String, model: AppViewModel, back: () -> Unit) {
    val group: SharedGroupEntity? = data.groups.find { it.id == groupId }
    val record: SharedLedgerEventRecord? = data.events.find { it.id == eventId }
    PageColumn {}
    if (group != null && record != null) GroupBreakdownHost(record, group, data, model, back) else MissingBreakdownSheet(back)
}

@Composable
private fun MissingBreakdownSheet(onDismiss: () -> Unit) {
    AppSheet("Split not found", onDismiss, "It may have been removed.", height = SheetHeight.EXTRA_SMALL)
}
