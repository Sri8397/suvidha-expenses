package com.just_sri.suvidha.expenses.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.just_sri.suvidha.expenses.constants.BOTTOM_ACTION_CLEARANCE
import com.just_sri.suvidha.expenses.ui.components.BalanceBadge
import com.just_sri.suvidha.expenses.ui.components.ConversationAvatar
import com.just_sri.suvidha.expenses.ui.components.NicknameChip
import com.just_sri.suvidha.expenses.ui.components.SearchField
import com.just_sri.suvidha.expenses.ui.components.TabHeader
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.ChatConversation
import com.just_sri.suvidha.expenses.ui.ChatFilter
import com.just_sri.suvidha.expenses.ui.ChatKind
import com.just_sri.suvidha.expenses.ui.buildConversations
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.FilterChips
import com.just_sri.suvidha.expenses.ui.components.ListDivider
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.filterConversations
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ROW_MIN_HEIGHT = 68.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatsScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit, initialFilter: ChatFilter = ChatFilter.ALL) {
    var query: String by rememberSaveable { mutableStateOf("") }
    var filterName: String by rememberSaveable { mutableStateOf(initialFilter.name) }
    var namingFriend: Friend? by remember { mutableStateOf(null) }
    val filter: ChatFilter = ChatFilter.valueOf(filterName)
    val groups: List<SharedGroupEntity> = data.groups.filter { (model.showLeftGroups || !data.hasLeft(it.id)) && it.id !in model.archivedGroupIds }
    val conversations: List<ChatConversation> = remember(data, groups, model.currency, model.archivedFriendIds) {
        buildConversations(data, groups, currencyCodeFor(model.currency)).filterNot { conversation: ChatConversation -> conversation.kind == ChatKind.FRIEND && conversation.id in model.archivedFriendIds }
    }
    val visible: List<ChatConversation> = filterConversations(conversations, filter, query)
    val chipLabel: (ChatFilter) -> String = { option: ChatFilter -> "${option.label} (${conversations.count { option.matches(it) }})" }
    val pullState = rememberPullToRefreshState()
    var selectedIds: Set<String> by remember { mutableStateOf(emptySet()) }
    val isSelecting: Boolean = selectedIds.isNotEmpty()
    val onRowClick: (ChatConversation) -> Unit = { conversation: ChatConversation ->
        when {
            !isSelecting -> navigate(conversation.route)
            else -> selectedIds = toggleConversationId(selectedIds, conversation.id)
        }
    }
    val onRowLongClick: (ChatConversation) -> Unit = { conversation: ChatConversation -> selectedIds = selectedIds + conversation.id }
    BackHandler(enabled = isSelecting) { selectedIds = emptySet() }
    Box(Modifier.fillMaxSize()) {
        PageColumn {
            if (isSelecting) PageHeader("${selectedIds.size} selected", onBack = { selectedIds = emptySet() }) {
                SelectionArchiveButton {
                    archiveSelected(model, data, selectedIds)
                    selectedIds = emptySet()
                }
            }
            else TabHeader("Friends") { ChatsOverflowMenu({ navigate("new-group") }, { navigate("new-friend") }, { navigate("archived-groups") }) }
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SearchField(query, { query = it }, "Search name, @username or key")
                FilterChips(ChatFilter.entries.map(chipLabel), chipLabel(filter), { label: String -> filterName = ChatFilter.entries.first { chipLabel(it) == label }.name })
            }
            PullToRefreshBox(
                isRefreshing = model.busy, onRefresh = model::sync, modifier = Modifier.fillMaxSize(), state = pullState,
                indicator = {
                    PullToRefreshDefaults.Indicator(pullState, model.busy, Modifier.align(Alignment.TopCenter), containerColor = CardSurface, color = Green)
                },
            ) {
                PageList(Modifier.padding(top = 12.dp), content = {
                    if (visible.isEmpty()) {
                        item { EmptyState("No conversations found", "Add a friend or create a group to start chatting.") }
                    } else {
                        visible.forEach { conversation: ChatConversation ->
                            item(key = "${conversation.kind}-${conversation.id}") {
                                Panel {
                                    ChatEntryRow(
                                        conversation = conversation,
                                        unnamedFriend = unnamedFriendFor(conversation, data),
                                        zone = model.zone,
                                        isSelected = conversation.id in selectedIds,
                                        photo = if (conversation.kind == ChatKind.FRIEND) model.peerPhoto(data.friendKey(conversation.id)) else null,
                                        isMasked = model.hideAmounts,
                                        divider = false,
                                        onClick = { onRowClick(conversation) },
                                        onLongClick = { onRowLongClick(conversation) },
                                        onNameFriend = { friend: Friend -> namingFriend = friend }
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(BOTTOM_ACTION_CLEARANCE)) }
                })
            }
        }
    }
    namingFriend?.let { friend: Friend -> NameFriendSheet(friend, model) { namingFriend = null } }
}

internal fun chatFilterForRoute(route: String): ChatFilter {
    val filterKey: String = route.substringAfter('/', "")
    return ChatFilter.entries.firstOrNull { filter: ChatFilter -> filter.name.equals(filterKey, ignoreCase = true) } ?: ChatFilter.ALL
}

private fun archiveSelected(model: AppViewModel, data: AppData, selectedIds: Set<String>) {
    val friendIds: Set<String> = data.friends.map { friend: Friend -> friend.id }.toSet()
    model.archiveFriends(selectedIds intersect friendIds)
    model.archiveGroups(selectedIds - friendIds)
}

private fun toggleConversationId(selectedIds: Set<String>, id: String): Set<String> =
    if (id in selectedIds) selectedIds - id else selectedIds + id

@Composable
private fun SelectionArchiveButton(onArchive: () -> Unit) {
    IconButton(onArchive, Modifier.size(40.dp)) {
        Icon(Icons.Outlined.Archive, "Archive selected", Modifier.size(24.dp), tint = Green)
    }
}

@Composable
private fun ChatsOverflowMenu(onNewGroup: () -> Unit, onAddFriend: () -> Unit, onArchive: () -> Unit) {
    var isOpen: Boolean by remember { mutableStateOf(false) }
    Box {
        IconButton({ isOpen = true }, Modifier.size(40.dp)) { Icon(Icons.Outlined.MoreVert, "More options") }
        DropdownMenu(isOpen, { isOpen = false }) {
            DropdownMenuItem({ Text("New group") }, { isOpen = false; onNewGroup() }, leadingIcon = { Icon(Icons.Outlined.Groups, null, tint = Green) })
            DropdownMenuItem({ Text("Add friend") }, { isOpen = false; onAddFriend() }, leadingIcon = { Icon(Icons.Outlined.PersonAdd, null, tint = Green) })
            DropdownMenuItem({ Text("Archive") }, { isOpen = false; onArchive() }, leadingIcon = { Icon(Icons.Outlined.Archive, null, tint = Green) })
        }
    }
}

private fun unnamedFriendFor(conversation: ChatConversation, data: AppData): Friend? =
    if (conversation.kind == ChatKind.FRIEND) data.friends.firstOrNull { it.id == conversation.id && isUnnamed(it) } else null

@Composable
private fun ChatEntryRow(
    conversation: ChatConversation,
    unnamedFriend: Friend?,
    zone: ZoneId,
    isSelected: Boolean,
    photo: ImageBitmap?,
    isMasked: Boolean,
    divider: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onNameFriend: (Friend) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .heightIn(min = ROW_MIN_HEIGHT)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ConversationAvatar(conversation.title, conversation.kind, photo, isSelected)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(conversation.title, color = Ink, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (unnamedFriend != null) NicknameChip({ onNameFriend(unnamedFriend) })
                else Text(conversation.preview, color = if (conversation.needsAnswer) Ink else Muted, fontSize = 13.sp, fontWeight = if (conversation.needsAnswer) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BalanceBadge(conversation.balance, conversation.currencyCode, isMasked = isMasked)
                Text(formatListTime(conversation.timestampMillis, zone), color = Muted, fontSize = 12.sp, maxLines = 1, softWrap = false)
            }
        }
        if (divider) ListDivider()
    }
}

private fun formatListTime(timestamp: Long, zone: ZoneId): String {
    val date: LocalDate = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    if (date == LocalDate.now(zone)) return formatChatTime(timestamp, zone)
    val pattern: String = if (date.year == LocalDate.now(zone).year) "d MMM" else "d MMM yyyy"
    return DateTimeFormatter.ofPattern(pattern, Locale.getDefault()).format(date)
}
