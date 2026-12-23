package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.PeopleScene
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.constants.SheetHeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import kotlin.math.abs
import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.rememberCountedAmount
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.just_sri.suvidha.expenses.constants.BOTTOM_ACTION_CLEARANCE
import com.just_sri.suvidha.expenses.ui.components.NicknameChip
import com.just_sri.suvidha.expenses.ui.components.TabHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.ChatConversation
import com.just_sri.suvidha.expenses.ui.ChatKind
import com.just_sri.suvidha.expenses.ui.buildConversations
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor

private const val HERO_OWE_LIFT: Float = 0.45f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatsScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit) {
    var namingFriend: Friend? by remember { mutableStateOf(null) }
    val groups: List<SharedGroupEntity> = data.groups.filter { (model.showLeftGroups || !data.hasLeft(it.id)) && it.id !in model.archivedGroupIds }
    val conversations: List<ChatConversation> = remember(data, groups, model.currency, model.archivedFriendIds) {
        buildConversations(data, groups, currencyCodeFor(model.currency)).filterNot { conversation: ChatConversation -> conversation.kind == ChatKind.FRIEND && conversation.id in model.archivedFriendIds }
    }
    val pullState = rememberPullToRefreshState()
    var selectedIds: Set<String> by remember { mutableStateOf(emptySet()) }
    val isSelecting: Boolean = selectedIds.isNotEmpty()
    val onRowClick: (ChatConversation) -> Unit = { conversation: ChatConversation ->
        when {
            !isSelecting -> navigate(ledgerRoute(conversation))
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
            else TabHeader("Friends") {
                IconButton({ navigate("search") }, Modifier.size(48.dp)) { Icon(Icons.Outlined.Search, "Search", tint = Ink) }
            }
            PullToRefreshBox(
                isRefreshing = model.busy, onRefresh = model::sync, modifier = Modifier.fillMaxSize(), state = pullState,
                indicator = {
                    PullToRefreshDefaults.Indicator(pullState, model.busy, Modifier.align(Alignment.TopCenter), containerColor = CardSurface, color = Green)
                },
            ) {
                PageList(Modifier.padding(top = 4.dp), content = {
                    item { FriendsHero(conversations, data, currencyCodeFor(model.currency)) }
                    if (conversations.isEmpty()) {
                        item { EmptyState("No friends yet", "Tap + to add a friend or create a group.") }
                    } else {
                        conversations.forEach { conversation: ChatConversation ->
                            item(key = "${conversation.kind}-${conversation.id}") {
                                Panel {
                                    ConversationRow(conversation, data, model, unnamedFriendFor(conversation, data), conversation.id in selectedIds,
                                        onClick = { onRowClick(conversation) }, onLongClick = { onRowLongClick(conversation) }, onNameFriend = { friend: Friend -> namingFriend = friend })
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

/** Money both ways across friends and groups: what you will get, what you give and the difference. */
@Composable
private fun FriendsHero(conversations: List<ChatConversation>, data: AppData, currencyCode: String) {
    val totals: BalanceTotals = balanceTotals(openBalances(conversations, currencyCode))
    val symbol: String = currencySymbol(currencyCode)
    val accent: Color = LocalSuvidhaColors.current.palette.accent.base
    InkHeroCard { hero: InkHeroColors ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("You will get", color = hero.muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            InkHeroChip("Shared ledger", hero)
        }
        InkHeroAmount(formatAmount(symbol, rememberCountedAmount(totals.owedToYou)), hero.text)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("You give", color = hero.muted, fontSize = 13.sp)
                Text((if (totals.youOwe > 0.0) "−" else "") + formatAmount(symbol, totals.youOwe), color = lerp(Danger, hero.text, HERO_OWE_LIFT), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Net", color = hero.muted, fontSize = 13.sp)
                Text((if (totals.net < 0.0) "−" else "+") + formatAmount(symbol, abs(totals.net)), color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        PeopleScene(hero, listOf(data.ownId.orEmpty()).plus(data.friends.take(3).map { it.name }).map { categoryTint(it) },
            badge = moneyBadge(totals.net, symbol))
    }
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
    IconButton(onArchive, Modifier.size(48.dp)) {
        Icon(Icons.Outlined.Archive, "Archive selected", Modifier.size(24.dp), tint = Green)
    }
}

/** A friend opens their bills and a group its page; anything waiting for an answer opens the chat, where it is answered. */
private fun ledgerRoute(conversation: ChatConversation): String = when {
    conversation.needsAnswer -> conversation.route
    conversation.kind == ChatKind.GROUP -> "group-home/${conversation.id}"
    else -> "friend/${conversation.id}"
}

/** What the + button on Friends offers. */
@Composable
internal fun AddPeopleSheet(onDismiss: () -> Unit, navigate: (String) -> Unit) {
    AppSheet("Add", onDismiss, height = SheetHeight.SMALL) {
        Panel {
            LedgerRow("Friend", "Add by @username, ID or QR code", icon = Icons.Outlined.PersonAdd, onClick = { onDismiss(); navigate("new-friend") }, divider = true)
            LedgerRow("Group", "Share bills with several people", icon = Icons.Outlined.Groups, onClick = { onDismiss(); navigate("new-group") })
        }
    }
}

private fun unnamedFriendFor(conversation: ChatConversation, data: AppData): Friend? =
    if (conversation.kind == ChatKind.FRIEND) data.friends.firstOrNull { it.id == conversation.id && isUnnamed(it) } else null

@Composable
private fun ConversationRow(conversation: ChatConversation, data: AppData, model: AppViewModel, unnamedFriend: Friend?, isSelected: Boolean,
    onClick: () -> Unit, onLongClick: () -> Unit, onNameFriend: (Friend) -> Unit) {
    val isGroup: Boolean = conversation.kind == ChatKind.GROUP
    val isOpen: Boolean = conversation.isUnsettled
    val detail: String? = when {
        conversation.needsAnswer -> conversation.preview
        isGroup -> data.members.count { it.groupId == conversation.id && it.isActive }.let { if (it == 1) "1 person" else "$it people" }
        else -> null
    }
    BalanceRow(conversation.title, detail,
        word = if (!isOpen) null else if (conversation.balance > 0) "you get" else "you give",
        amount = if (isOpen) formatAmount(currencySymbol(conversation.currencyCode), abs(conversation.balance)) else "settled",
        isOwedToYou = conversation.balance > 0,
        face = { FaceTile(conversation.title, if (isGroup) null else model.peerPhoto(data.friendKey(conversation.id)), isGroup, isSelected) },
        onClick = onClick, onLongClick = onLongClick, below = unnamedFriend?.let { friend: Friend -> { NicknameChip({ onNameFriend(friend) }) } })
}
