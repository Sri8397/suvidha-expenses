package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.SenderLabel
import com.just_sri.suvidha.expenses.ui.components.HelpText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.domain.SharedLedgerAction
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ChatBubbleText
import com.just_sri.suvidha.expenses.ui.components.Inter
import com.just_sri.suvidha.expenses.ui.components.SplitExpenseCard
import com.just_sri.suvidha.expenses.ui.components.SplitStatus
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.domain.SharedLedgerProjection
import com.just_sri.suvidha.expenses.domain.SharedPendingApproval
import com.just_sri.suvidha.expenses.ui.groupSplitApproval
import com.just_sri.suvidha.expenses.ui.SplitApproval
import com.just_sri.suvidha.expenses.ui.components.resolveSplitStatus
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.OnGreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ChatScreen(
    group: SharedGroupEntity,
    data: AppData,
    model: AppViewModel,
    modifier: Modifier = Modifier
) {
    var messageText: String by rememberSaveable(group.id) { mutableStateOf("") }
    var isSplitOpen: Boolean by rememberSaveable(group.id) { mutableStateOf(false) }
    var detailsId: String? by rememberSaveable(group.id) { mutableStateOf(null) }
    val projection: SharedLedgerProjection = remember(group, data.events, data.members) { data.projection(group) }
    val chatEvents: List<SharedLedgerEventRecord> = remember(projection, data.hiddenIds) {
        data.events.filter { it.groupId == group.id && (it.actionType == "chat_message" || it.actionType == "expense_added") && !isHiddenSplit(it, projection, data) }.sortedBy { it.createdAtMillis }
    }
    val listState: LazyListState = rememberLazyListState()
    val hasLeft: Boolean = data.hasLeft(group.id)
    var splitBlocker: String? by remember(group.id) { mutableStateOf(null) }
    LaunchedEffect(group.id, data.members) { splitBlocker = model.splitBlocker(group.id) }
    LaunchedEffect(chatEvents.size) {
        if (chatEvents.isNotEmpty()) {
            listState.animateScrollToItem(chatEvents.lastIndex)
        }
    }
    Column(modifier = modifier) {
        if (chatEvents.isEmpty()) {
            EmptyChatPlaceholder(Modifier.weight(1f).fillMaxWidth())
        } else {
            ChatMessageList(
                chatEvents = chatEvents,
                data = data,
                model = model,
                group = group,
                projection = projection,
                listState = listState,
                onOpenSplit = { record: SharedLedgerEventRecord -> detailsId = record.id },
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
        if (hasLeft) FormerMemberNotice() else ChatComposer(
            messageText = messageText,
            onMessageChange = { text: String -> if (text.length <= 2000) messageText = text },
            onSendMessage = {
                val trimmedText: String = messageText.trim()
                if (trimmedText.isNotBlank()) {
                    messageText = ""
                    model.sendChatMessage(group.id, trimmedText)
                }
            },
            onAddSplit = { splitBlocker?.let { reason: String -> model.message = reason } ?: run { isSplitOpen = true } },
            canSplit = !model.busy,
            canSend = messageText.isNotBlank() && !model.busy
        )
    }
    if (isSplitOpen) AddExpenseHost(data, model, { isSplitOpen = false }, group = group)
    detailsId?.let { id: String -> chatEvents.find { it.id == id }?.let { record: SharedLedgerEventRecord -> GroupBreakdownHost(record, group, data, model) { detailsId = null } } }
}

@Composable
private fun FormerMemberNotice(modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth(), color = Canvas, border = BorderStroke(1.dp, BorderLight)) {
        Text(
            text = "You are no longer a member of this group",
            color = Muted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 18.dp)
        )
    }
}

@Composable
private fun EmptyChatPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Your group starts here",
                color = Green,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            HelpText(
                "Send a message or tap + to split.",
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ChatMessageList(
    chatEvents: List<SharedLedgerEventRecord>,
    data: AppData,
    model: AppViewModel,
    group: SharedGroupEntity,
    projection: SharedLedgerProjection,
    listState: LazyListState,
    onOpenSplit: (SharedLedgerEventRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
    ) {
        itemsIndexed(chatEvents, key = { _, record -> record.id }) { index: Int, record: SharedLedgerEventRecord ->
            val currentDay: LocalDate = Instant.ofEpochMilli(record.createdAtMillis).atZone(model.zone).toLocalDate()
            val prevDay: LocalDate? = if (index > 0) Instant.ofEpochMilli(chatEvents[index - 1].createdAtMillis).atZone(model.zone).toLocalDate() else null
            val hasLaterPeerEvent: Boolean = chatEvents.drop(index + 1).any { it.actorMemberId != data.ownId }
            val startsRun: Boolean = prevDay != currentDay || chatEvents[index - 1].actorMemberId != record.actorMemberId
            Column(Modifier.fillMaxWidth().padding(top = chatItemTopGap(index == 0, startsRun))) {
                if (prevDay == null || prevDay != currentDay) {
                    ChatDayDivider(record.createdAtMillis, model.zone)
                }
                when (record.actionType) {
                    "chat_message" -> ChatMessageBubble(record, data, model.zone, hasLaterPeerEvent, startsRun)
                    "expense_added" -> {
                        val status: SplitStatus = resolveSplitStatus(record, data.events)
                        SplitExpenseCard(
                            record = record,
                            status = status,
                            data = data,
                            group = group,
                            zone = model.zone,
                            hasLaterPeerEvent = hasLaterPeerEvent,
                            startsRun = startsRun,
                            onClick = { onOpenSplit(record) },
                            approval = groupSplitApproval(record, projection, data.ownId),
                            onAnswer = { isApproved: Boolean -> answerSplit(model, group.id, projection.pendingApprovals.filter { it.eventId == record.id && it.debtorMemberId == data.ownId }, isApproved) },
                            onHide = { model.hideEntry(record.id) }
                        )
                    }
                }
            }
        }
    }
}

/** A split you hid on this phone stays out of the chat only while it waits for you or was declined. */
private fun isHiddenSplit(record: SharedLedgerEventRecord, projection: SharedLedgerProjection, data: AppData): Boolean =
    record.id in data.hiddenIds && groupSplitApproval(record, projection, data.ownId).let { it == SplitApproval.NEEDS_ANSWER || it == SplitApproval.DECLINED }

private fun answerSplit(model: AppViewModel, groupId: String, waiting: List<SharedPendingApproval>, isApproved: Boolean) {
    model.perform(if (isApproved) "Split approved" else "Split declined") { waiting.forEach { model.answerSplit(groupId, it.debtUnitId, isApproved) } }
}

private val COMPOSER_BUTTON_SIZE: Dp = 48.dp
private val CHAT_RUN_GAP: Dp = 14.dp
private val CHAT_CONTINUATION_GAP: Dp = 3.dp
private const val OUTGOING_DARK_FILL_FRACTION: Float = 0.5f
private const val OUTGOING_DARK_BORDER_FRACTION: Float = 0.7f
private const val OUTGOING_LIGHT_BORDER_FRACTION: Float = 0.25f

internal fun chatItemTopGap(isFirst: Boolean, startsRun: Boolean): Dp = when {
    isFirst -> 0.dp
    startsRun -> CHAT_RUN_GAP
    else -> CHAT_CONTINUATION_GAP
}

internal data class ChatBubbleColors(val background: Color, val border: Color)

@Composable
internal fun chatBubbleColors(isOutgoing: Boolean): ChatBubbleColors {
    if (!isOutgoing) return ChatBubbleColors(CardSurface, BorderLight)
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    if (colors.isDark) {
        return ChatBubbleColors(
            background = lerp(colors.canvas, colors.palette.primary.dark, OUTGOING_DARK_FILL_FRACTION),
            border = lerp(colors.canvas, colors.palette.primary.dark, OUTGOING_DARK_BORDER_FRACTION)
        )
    }
    return ChatBubbleColors(
        background = colors.mint,
        border = lerp(colors.mint, colors.green, OUTGOING_LIGHT_BORDER_FRACTION)
    )
}

/** Widest a text bubble grows before wrapping. */
internal val CHAT_BUBBLE_MAX_WIDTH: Dp = 285.dp

/** Avatar in the friend and group chat headers. */
internal val CHAT_HEADER_AVATAR_SIZE: Dp = 40.dp

internal fun chatBubbleShape(isOutgoing: Boolean, startsRun: Boolean): RoundedCornerShape = when {
    !startsRun -> RoundedCornerShape(18.dp)
    isOutgoing -> RoundedCornerShape(18.dp, 4.dp, 18.dp, 18.dp)
    else -> RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp)
}

@Composable
internal fun ChatDayDivider(timestamp: Long, zone: ZoneId) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Ui.Neutral
        ) {
            Text(
                formatDayPill(timestamp, zone),
                color = Muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ChatMessageBubble(
    record: SharedLedgerEventRecord,
    data: AppData,
    zone: ZoneId,
    hasLaterPeerEvent: Boolean,
    startsRun: Boolean
) {
    val event = runCatching { SharedLedgerCodec.toDomainEvent(record) }.getOrNull()
    val chatText: String = (event?.action as? SharedLedgerAction.ChatMessage)?.text ?: record.description
    val isOutgoing: Boolean = record.actorMemberId == data.ownId
    val senderName: String = data.label(record.actorMemberId)
    val timeStr: String = formatChatTime(record.createdAtMillis, zone)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isOutgoing) Alignment.End else Alignment.Start
    ) {
        if (!isOutgoing && startsRun) {
            SenderLabel(senderName, record.actorMemberId)
        }
        val bubbleColors: ChatBubbleColors = chatBubbleColors(isOutgoing)
        Surface(
            modifier = Modifier.widthIn(max = CHAT_BUBBLE_MAX_WIDTH),
            shape = chatBubbleShape(isOutgoing, startsRun),
            color = bubbleColors.background,
            border = BorderStroke(1.dp, bubbleColors.border)
        ) {
            ChatBubbleText(
                text = chatText,
                color = Ink,
                meta = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = timeStr, color = Muted, fontSize = 10.sp)
                        DeliveryStatusIcon(record.syncState, isOutgoing, hasLaterPeerEvent)
                    }
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
internal fun ChatComposer(
    messageText: String,
    onMessageChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onAddSplit: () -> Unit,
    canSplit: Boolean,
    canSend: Boolean
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().imePadding(),
        color = Canvas,
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onAddSplit,
                modifier = Modifier.size(COMPOSER_BUTTON_SIZE).background(if (canSplit) colors.palette.accent.base else Ui.Neutral, CircleShape),
                enabled = canSplit
            ) {
                Icon(Icons.Outlined.Add, "Add split or IOU", tint = if (canSplit) colors.palette.neutrals.text else Muted, modifier = Modifier.size(24.dp))
            }
            OutlinedTextField(
                value = messageText,
                onValueChange = onMessageChange,
                modifier = Modifier.weight(1f).heightIn(min = COMPOSER_BUTTON_SIZE, max = 120.dp),
                placeholder = { Text("Message", color = Muted, fontSize = 14.sp) },
                shape = RoundedCornerShape(COMPOSER_BUTTON_SIZE / 2),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = BorderLight,
                    focusedBorderColor = Green,
                    unfocusedContainerColor = CardSurface,
                    focusedContainerColor = CardSurface
                ),
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                textStyle = TextStyle(color = Ink, fontSize = 14.sp, fontFamily = Inter, lineHeight = 20.sp)
            )
            IconButton(
                onClick = {
                    onSendMessage()
                    keyboard?.hide()
                    focusManager.clearFocus()
                },
                modifier = Modifier.size(COMPOSER_BUTTON_SIZE).background(if (canSend) Green else Ui.Neutral, CircleShape),
                enabled = canSend
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_send),
                    contentDescription = "Send message",
                    tint = if (canSend) OnGreen else Muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatDayPill(timestamp: Long, zone: ZoneId): String {
    val date: LocalDate = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    val today: LocalDate = LocalDate.now(zone)
    return when {
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        date.year == today.year -> DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()).withZone(zone).format(Instant.ofEpochMilli(timestamp))
        else -> DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()).withZone(zone).format(Instant.ofEpochMilli(timestamp))
    }
}

internal fun formatChatTime(timestamp: Long, zone: ZoneId): String {
    return DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()).withZone(zone).format(Instant.ofEpochMilli(timestamp))
}

@Composable
internal fun DeliveryStatusIcon(syncState: String, isOutgoing: Boolean, hasLaterPeerEvent: Boolean) {
    if (!isOutgoing) return
    when {
        syncState == "failed" -> {
            Icon(
                painter = painterResource(R.drawable.ic_status_failed),
                contentDescription = "Failed",
                tint = Danger,
                modifier = Modifier.size(13.dp)
            )
        }
        syncState in listOf("local", "pending") -> {
            Icon(
                painter = painterResource(R.drawable.ic_clock),
                contentDescription = "Pending / Sending",
                tint = Muted,
                modifier = Modifier.size(13.dp)
            )
        }
        syncState == "delivered" -> {
            Icon(
                painter = painterResource(R.drawable.ic_tick_double),
                contentDescription = "Delivered",
                tint = Muted,
                modifier = Modifier.size(16.dp)
            )
        }
        syncState == "read" || syncState == "received" || hasLaterPeerEvent -> {
            Icon(
                painter = painterResource(R.drawable.ic_tick_double),
                contentDescription = if (syncState == "read") "Read" else "Delivered",
                tint = Green,
                modifier = Modifier.size(16.dp)
            )
        }
        else -> {
            Icon(
                painter = painterResource(R.drawable.ic_tick_single),
                contentDescription = "Sent",
                tint = Muted,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
