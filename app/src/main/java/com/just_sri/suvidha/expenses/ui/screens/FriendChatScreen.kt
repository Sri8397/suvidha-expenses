package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.directSplitBubbleState
import com.just_sri.suvidha.expenses.ui.directSettlementBubbleState
import com.just_sri.suvidha.expenses.ui.directSplitRequestBubbleState
import com.just_sri.suvidha.expenses.ui.ExpenseBubbleUiState
import com.just_sri.suvidha.expenses.ui.components.ApprovalButtons
import com.just_sri.suvidha.expenses.ui.components.HideLink
import com.just_sri.suvidha.expenses.ui.components.ExpenseBubble
import com.just_sri.suvidha.expenses.ui.components.photoFor
import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.constants.SheetHeight
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
import com.just_sri.suvidha.expenses.domain.DirectChatEntry
import com.just_sri.suvidha.expenses.domain.DirectChatProjection
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import com.just_sri.suvidha.expenses.ui.components.SheetButtons
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import com.just_sri.suvidha.expenses.data.DirectSyncState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.domain.DirectChatWire
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ChatBubbleText
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import com.just_sri.suvidha.expenses.ui.theme.money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import com.just_sri.suvidha.expenses.ui.components.ChatHeader
import com.just_sri.suvidha.expenses.ui.components.PAGE_MARGIN
import com.just_sri.suvidha.expenses.ui.components.BalanceStrip

private const val MAX_MESSAGE_LENGTH: Int = DirectChatWire.MAX_MESSAGE_LENGTH

/** 1-to-1 chat with a saved friend: messages and splits, delivered end-to-end encrypted over relays. */
@Composable
internal fun FriendChatScreen(friend: Friend, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val currencyCode: String = currencyCodeFor(model.currency)
    val entries: List<DirectChatEntry> = remember(data.shownDirectEntries, friend.id) { data.shownDirectEntries.filter { it.original.friendId == friend.id } }
    var actionsFor: DirectChatEntry? by remember { mutableStateOf(null) }
    val canChat: Boolean = data.friendKey(friend.id) != null
    var messageText: String by rememberSaveable(friend.id) { mutableStateOf("") }
    var isSettleOpen: Boolean by rememberSaveable(friend.id) { mutableStateOf(false) }
    val listState: LazyListState = rememberLazyListState()
    LaunchedEffect(entries.size) { if (entries.isNotEmpty()) listState.animateScrollToItem(entries.lastIndex) }
    val hasUnseen: Boolean = data.directMessages.any { it.friendId == friend.id && !it.isOutgoing && !it.isSeen }
    val lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
    // Only while the chat is actually on screen: stay live, and count new messages as read.
    LaunchedEffect(friend.id, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { model.watchDirectChat() }
    }
    LaunchedEffect(friend.id, hasUnseen, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { if (hasUnseen) model.markDirectChatSeen(friend.id) }
    }
    PageColumn {
        ChatHeader(friend.name, "End-to-end encrypted", photoFor(data.friendKey(friend.id)), onBack = back, onOpen = { navigate("friend-profile/${friend.id}") })
        val balance: Double = data.balance(friend.id, currencyCode, currencyCode)
        BalanceStrip(
            label = if (balance == 0.0) "All settled up" else if (balance > 0) "${friend.name} owes you" else "You owe ${friend.name}",
            amount = if (balance == 0.0) null else "${currencySymbol(currencyCode)}${money(abs(balance))}",
            isOwedToYou = balance > 0, action = "Ledger", onClick = { navigate("friend/${friend.id}") },
            onSettle = if (balance < 0 && canChat) {{ isSettleOpen = true }} else null,
        )
        FriendQuickActions(friend, balance, currencyCode, model, isSettleOpen) { isSettleOpen = false }
        if (entries.isEmpty()) EmptyDirectChat(friend.name, canChat, Modifier.weight(1f).fillMaxWidth())
        else DirectMessageList(
            entries, friend.name, model.zone, listState, Modifier.weight(1f).fillMaxWidth(),
            onRetry = { failed: DirectMessageEntity -> model.retryDirectMessage(friend.id, failed.id) },
            onLongPress = { entry: DirectChatEntry -> actionsFor = entry },
            onOpenSplit = { split: DirectMessageEntity -> navigate("direct-split-detail/${split.id}") },
            onAnswer = { item: DirectChatEntry, isApproved: Boolean -> model.answerDirect(friend.id, item.original.id, isApproved) },
            onHide = { item: DirectChatEntry -> model.hideEntry(item.original.id) },
        )
        ChatComposer(
            messageText = messageText,
            onMessageChange = { text: String -> if (text.length <= MAX_MESSAGE_LENGTH) messageText = text },
            onSendMessage = { sendMessage(model, friend.id, messageText).also { messageText = "" } },
            onAddSplit = { navigate("split-friend/${friend.id}") },
            canSplit = canChat && !model.busy,
            canSend = canChat && messageText.isNotBlank() && !model.busy,
        )
    }
    actionsFor?.let { entry: DirectChatEntry -> MessageActionsSheet(entry, friend.id, model) { actionsFor = null } }
}

private fun sendMessage(model: AppViewModel, friendId: String, text: String) {
    val trimmedText: String = text.trim()
    if (trimmedText.isNotEmpty()) model.sendDirectMessage(friendId, trimmedText)
}

@Composable
private fun EmptyDirectChat(friendName: String, canChat: Boolean, modifier: Modifier) {
    Box(modifier.padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Chat with $friendName", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            HelpText(
                if (canChat) "Send a message, or tap + to split." else "Add $friendName's public ID to chat and split.",
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DirectMessageList(
    entries: List<DirectChatEntry>,
    friendName: String,
    zone: ZoneId,
    listState: LazyListState,
    modifier: Modifier,
    onRetry: (DirectMessageEntity) -> Unit,
    onLongPress: (DirectChatEntry) -> Unit,
    onOpenSplit: (DirectMessageEntity) -> Unit,
    onAnswer: (DirectChatEntry, Boolean) -> Unit,
    onHide: (DirectChatEntry) -> Unit,
) {
    LazyColumn(
        state = listState, modifier = modifier,
        contentPadding = PaddingValues(start = PAGE_MARGIN, end = PAGE_MARGIN, top = 8.dp, bottom = 12.dp),
    ) {
        itemsIndexed(entries, key = { _, item -> item.original.id }) { index: Int, item: DirectChatEntry ->
            // The bubble shows the original's time and position with the newest text; ticks follow the latest change.
            val entry: DirectMessageEntity = item.visible.copy(syncState = item.delivery.syncState)
            val day: LocalDate = entry.createdAtMillis.toLocalDate(zone)
            val previous: DirectMessageEntity? = entries.getOrNull(index - 1)?.original
            val startsRun: Boolean = previous == null || previous.isOutgoing != entry.isOutgoing || previous.createdAtMillis.toLocalDate(zone) != day
            // Direct chats have real delivered/read receipts, so a later reply no longer implies a double tick.
            val hasLaterPeerEntry: Boolean = false
            Column(Modifier.fillMaxWidth().padding(top = chatItemTopGap(index == 0, startsRun))) {
                if (previous == null || previous.createdAtMillis.toLocalDate(zone) != day) ChatDayDivider(entry.createdAtMillis, zone)
                Box(Modifier.fillMaxWidth().combinedClickable(
                    enabled = !item.isDeleted && (item.isOutgoing || item.isSplit),
                    onClick = { if (item.isSplit) onOpenSplit(item.original) },
                    onLongClick = if (item.isOutgoing) {{ onLongPress(item) }} else null,
                )) {
                    when {
                        item.isDeleted && item.isSplit -> DirectSplitBubble(entry, friendName, zone, hasLaterPeerEntry, isCancelled = true, onDetails = {})
                        item.isDeleted -> DeletedBubble(entry, friendName, zone, startsRun)
                        item.isUnapproved -> ApprovalBubble(item, if (item.isSettlement) directSettlementBubbleState(item, friendName, zone) else directSplitRequestBubbleState(item, friendName, zone), hasLaterPeerEntry, onAnswer, onHide)
                        entry.isSplit -> DirectSplitBubble(entry, friendName, zone, hasLaterPeerEntry, isCancelled = false, onDetails = { onOpenSplit(item.original) })
                        else -> DirectMessageBubble(entry, zone, hasLaterPeerEntry, startsRun, item.isEdited)
                    }
                }
                if (item.delivery.isOutgoing && item.delivery.syncState == DirectSyncState.FAILED) RetryNotice { onRetry(item.delivery) }
            }
        }
    }
}

private fun Long.toLocalDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

@Composable
private fun DirectMessageBubble(entry: DirectMessageEntity, zone: ZoneId, hasLaterPeerEntry: Boolean, startsRun: Boolean, isEdited: Boolean) {
    val colors: ChatBubbleColors = chatBubbleColors(entry.isOutgoing)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (entry.isOutgoing) Alignment.End else Alignment.Start) {
        Surface(
            Modifier.widthIn(max = CHAT_BUBBLE_MAX_WIDTH), chatBubbleShape(entry.isOutgoing, startsRun),
            color = colors.background, border = BorderStroke(1.dp, colors.border),
        ) {
            ChatBubbleText(
                text = entry.text,
                color = Ink,
                meta = { EntryMeta(entry, zone, hasLaterPeerEntry, isEdited = isEdited) },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun ColumnScope.RetryNotice(onRetry: () -> Unit) {
    Text(
        text = "Not sent · Tap to retry",
        modifier = Modifier.align(Alignment.End).clickable(onClick = onRetry).padding(horizontal = 4.dp, vertical = 6.dp),
        color = Danger,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun EntryMeta(entry: DirectMessageEntity, zone: ZoneId, hasLaterPeerEntry: Boolean, modifier: Modifier = Modifier, isEdited: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (isEdited) Text("edited", color = Muted, fontSize = 10.sp, fontStyle = FontStyle.Italic)
        Text(formatChatTime(entry.createdAtMillis, zone), color = Muted, fontSize = 10.sp)
        DeliveryStatusIcon(entry.syncState, entry.isOutgoing, hasLaterPeerEntry)
    }
}

@Composable
private fun DeletedBubble(entry: DirectMessageEntity, friendName: String, zone: ZoneId, startsRun: Boolean) {
    val colors: ChatBubbleColors = chatBubbleColors(entry.isOutgoing)
    val label: String = if (entry.isOutgoing) "You deleted this message" else "$friendName deleted this message"
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (entry.isOutgoing) Alignment.End else Alignment.Start) {
        Surface(
            Modifier.widthIn(max = CHAT_BUBBLE_MAX_WIDTH), chatBubbleShape(entry.isOutgoing, startsRun),
            color = Color.Transparent, border = BorderStroke(1.dp, colors.border),
        ) {
            ChatBubbleText(
                text = label,
                color = Muted,
                meta = { Text(formatChatTime(entry.createdAtMillis, zone), color = Muted, fontSize = 10.sp) },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

/** Long-press actions on your own message: edit (text, within 24 hours) and delete. */
@Composable
private fun MessageActionsSheet(entry: DirectChatEntry, friendId: String, model: AppViewModel, onDismiss: () -> Unit) {
    var mode: String by remember { mutableStateOf(MESSAGE_ACTIONS_MENU) }
    when (mode) {
        MESSAGE_ACTIONS_EDIT -> EditMessageSheet(entry, onDismiss) { text: String -> model.editDirectMessage(friendId, entry.original.id, text); onDismiss() }
        MESSAGE_ACTIONS_DELETE -> ConfirmDialog(
            title = "Delete message?",
            message = if (entry.isSplit) "This cancels the split for both of you and removes it from the balance." else "It will show as deleted for both of you.",
            confirm = "Delete",
            onDismiss = onDismiss,
            onConfirm = { model.deleteDirectMessage(friendId, entry.original.id); onDismiss() },
        )
        else -> AppSheet(if (entry.isSplit) "Split" else "Message", onDismiss, height = SheetHeight.EXTRA_SMALL) {
            Panel {
                val canEdit: Boolean = DirectChatProjection.canEdit(entry, System.currentTimeMillis())
                if (canEdit) LedgerRow("Edit", "Change the text; it shows as edited", icon = Icons.Outlined.Edit, onClick = { mode = MESSAGE_ACTIONS_EDIT }, divider = true)
                LedgerRow("Delete", "Delete for both of you", icon = Icons.Outlined.Delete, titleColor = Danger, onClick = { mode = MESSAGE_ACTIONS_DELETE })
            }
        }
    }
}

@Composable
private fun EditMessageSheet(entry: DirectChatEntry, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var draft: String by rememberSaveable(entry.original.id) { mutableStateOf(entry.text) }
    val trimmed: String = draft.trim()
    AppSheet("Edit message", onDismiss, "Your friend sees the new text, marked as edited.",
        actions = { SheetButtons("Save", { onSave(trimmed) }, onDismiss, isConfirmEnabled = trimmed.isNotEmpty() && trimmed != entry.text) }) {
        InputField(draft, { if (it.length <= MAX_MESSAGE_LENGTH) draft = it }, "Message")
    }
}

/** A settlement or split that is still open or declined. The other person gets Approve and Decline under the card; until they answer it counts for nothing. */
@Composable
private fun ApprovalBubble(item: DirectChatEntry, state: ExpenseBubbleUiState, hasLaterPeerEntry: Boolean, onAnswer: (DirectChatEntry, Boolean) -> Unit, onHide: (DirectChatEntry) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (item.isOutgoing) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExpenseBubble(state, onDetails = {}) { DeliveryStatusIcon(item.delivery.syncState, item.isOutgoing, hasLaterPeerEntry) }
        if (DirectChatProjection.canAnswer(item)) ApprovalButtons({ isApproved: Boolean -> onAnswer(item, isApproved) }, { onHide(item) })
        else if (!item.isOutgoing) HideLink({ onHide(item) })
    }
}

@Composable
private fun DirectSplitBubble(entry: DirectMessageEntity, friendName: String, zone: ZoneId, hasLaterPeerEntry: Boolean, isCancelled: Boolean, onDetails: () -> Unit) {
    ExpenseBubble(directSplitBubbleState(entry, friendName, isCancelled, zone), onDetails) { DeliveryStatusIcon(entry.syncState, entry.isOutgoing, hasLaterPeerEntry) }
}

private const val MESSAGE_ACTIONS_MENU: String = "menu"
private const val MESSAGE_ACTIONS_EDIT: String = "edit"
private const val MESSAGE_ACTIONS_DELETE: String = "delete"
