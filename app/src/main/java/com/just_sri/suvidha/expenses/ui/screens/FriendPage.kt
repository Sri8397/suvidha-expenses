package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.domain.splitCategory
import com.just_sri.suvidha.expenses.ui.components.AddActionButton
import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.PeopleScene
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.domain.settlementMethodOf
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.minorMoney
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.displayDate
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import com.just_sri.suvidha.expenses.ui.theme.money
import kotlin.math.abs
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors

private const val DIRECT_SOURCE_ID: String = "direct"
private const val DIRECT_SOURCE_LABEL: String = "Direct chat"

/** One thing between you and a friend: a direct split, a payment or a share of a group bill. */
private data class FriendEntry(val key: String, val title: String, val detail: String, val amount: String, val isOwedToYou: Boolean,
    val isSettled: Boolean, val isPayment: Boolean, val date: Long, val route: String)

private fun directEntry(split: DirectMessageEntity, friendName: String): FriendEntry {
    val isPayment: Boolean = settlementMethodOf(split.text) != null
    val paidBack: String = if (split.isPaidBySelf) "You paid back" else "$friendName paid you back"
    return FriendEntry("d:${split.id}", if (isPayment) paidBack else split.text,
        if (isPayment) DIRECT_SOURCE_LABEL else "${if (split.isPaidBySelf) "You" else friendName} paid ${minorMoney(split.amountMinor, split.currencyCode)}",
        minorMoney(split.nonPayerShareMinor, split.currencyCode), split.isPaidBySelf, false, isPayment, split.createdAtMillis, "direct-split-detail/${split.id}")
}

/** A friend's bills: what is open between you, settle up, and every entry by day. Chat is in the header. */
@Composable
internal fun FriendScreen(friend: Friend, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val groupEntries = remember(data.groupTransactions, friend.id) { data.groupTransactions[friend.id].orEmpty() }
    val directSplits: List<DirectMessageEntity> = remember(data.activeDirectMessages, friend.id) {
        data.activeDirectMessages.filter { it.friendId == friend.id && it.isSplit }
    }
    val groups = remember(groupEntries, directSplits) {
        (if (directSplits.isEmpty()) emptyList() else listOf(DIRECT_SOURCE_ID to DIRECT_SOURCE_LABEL)) + groupEntries.map { it.groupId to it.groupName }.distinct()
    }
    var selectedGroupIds by rememberSaveable(groups) { mutableStateOf(groups.map { it.first }.toSet()) }
    var filterMenuOpen by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var isSettling: Boolean by rememberSaveable(friend.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val canChat: Boolean = data.friendKey(friend.id) != null
    val currencyCode: String = currencyCodeFor(model.currency)
    val directBalance: Double = data.directBalance(friend.id, currencyCode)
    val entries: List<FriendEntry> = (directSplits.filter { DIRECT_SOURCE_ID in selectedGroupIds }.map { directEntry(it, friend.name) } +
        groupEntries.filter { it.groupId in selectedGroupIds }.map { txn ->
            FriendEntry("g:${txn.debtUnitId}", txn.description, txn.groupName, "${currencySymbol(txn.currencyCode)}${money(abs(txn.amount))}",
                txn.amount > 0, txn.isSettled, false, txn.occurredAtMillis, "group-home/${txn.groupId}")
        }).sortedByDescending { it.date }
    val isAllSelected = groups.isNotEmpty() && selectedGroupIds.size == groups.size
    val filterLabel = when {
        isAllSelected -> "All"
        selectedGroupIds.isEmpty() -> "None"
        selectedGroupIds.size == 1 -> groups.find { selectedGroupIds.contains(it.first) }?.second ?: "1 selected"
        else -> "${selectedGroupIds.size} selected"
    }
    Box(Modifier.fillMaxSize()) {
        PageColumn {
            PageHeader(friend.name, back, leading = { FaceTile(friend.name, model.peerPhoto(data.friendKey(friend.id))) }) {
                IconButton({ navigate("friend-chat/${friend.id}") }, Modifier.size(48.dp)) { Icon(Icons.Outlined.ChatBubbleOutline, "Open chat", tint = Ink) }
                Box {
                    IconButton({ menu = true }, Modifier.size(48.dp)) { Icon(Icons.Outlined.MoreVert, "Friend options") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("View profile") }, { menu = false; navigate("friend-profile/${friend.id}") })
                        data.friendKey(friend.id)?.let { key -> DropdownMenuItem({ Text("Copy public ID") }, {
                            menu = false; copyPublicId(context, key); model.message = "Public ID copied"
                        }) }
                    }
                }
            }
            PageList(bottomPadding = 96.dp) {
                item {
                    InkHeroCard { hero: InkHeroColors ->
                        val filtered = groupEntries.filter { it.groupId in selectedGroupIds }
                        val isDirectSelected: Boolean = DIRECT_SOURCE_ID in selectedGroupIds
                        val codes = (filtered.map { it.currencyCode } + (if (isDirectSelected) directSplits.map { it.currencyCode } else emptyList())).distinct().ifEmpty { listOf(currencyCode) }
                        codes.forEachIndexed { index: Int, code: String ->
                            val net = filtered.filter { !it.isSettled && it.currencyCode == code }.sumOf { it.remainingAmount } + (if (isDirectSelected) data.directBalance(friend.id, code) else 0.0)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(when { net > 0 -> "You will get"; net < 0 -> "You give"; else -> "All settled" }, color = hero.muted, fontSize = 14.sp)
                                if (index == 0 && groups.isNotEmpty()) Box {
                                    InkHeroChip(if (isAllSelected && groups.size == 1) groups.first().second else filterLabel, hero) { filterMenuOpen = true }
                                    SourceFilterMenu(filterMenuOpen, groups, selectedGroupIds, { selectedGroupIds = it }) { filterMenuOpen = false }
                                }
                            }
                            InkHeroAmount("${currencySymbol(code)}${money(abs(net))}", hero.text)
                        }
                        PeopleScene(hero, listOf(categoryTint(data.ownId.orEmpty()), categoryTint(friend.name)),
                            badge = moneyBadge(directBalance + groupEntries.filter { !it.isSettled && it.currencyCode == currencyCode && it.groupId in selectedGroupIds }.sumOf { it.remainingAmount }, currencySymbol(currencyCode)))
                    }
                }
                if (directBalance < 0 && canChat) item { SecondaryButton("Settle up", { isSettling = true }, Modifier.fillMaxWidth()) }
                if (entries.isEmpty()) {
                    item {
                        val isNothingSelected: Boolean = selectedGroupIds.isEmpty() && groups.isNotEmpty()
                        EmptyState(if (isNothingSelected) "Nothing selected" else "No transactions yet",
                            if (isNothingSelected) "Choose direct chat or a group on the card above." else "Splits with ${friend.name}, in direct chat or a group, show here.")
                    }
                }
                entries.groupBy { displayDate(it.date, model) }.forEach { (day: String, shown: List<FriendEntry>) ->
                    item(key = day) { SectionHeading(day) }
                    items(shown, key = { it.key }) { entry: FriendEntry ->
                        Panel {
                            BalanceRow(entry.title, entry.detail,
                                word = if (entry.isSettled || entry.isPayment) null else if (entry.isOwedToYou) "you get" else "you give",
                                amount = entry.amount, isOwedToYou = entry.isOwedToYou,
                                face = { EntryTile(entry) }, onClick = { navigate(entry.route) })
                        }
                    }
                }
            }
        }
        if (canChat) AddActionButton("Add a bill", Modifier.align(Alignment.BottomEnd).padding(16.dp)) { navigate("split-friend/${friend.id}") }
    }
    if (isSettling) SettleUpHost(friend, owedMinor(abs(directBalance), currencyCode), currencyCode, model) { isSettling = false }
}

/** Which sources the list and the total cover: direct chat and each shared group. */
@Composable
private fun SourceFilterMenu(isOpen: Boolean, sources: List<Pair<String, String>>, selectedIds: Set<String>, onChange: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val isAllSelected: Boolean = selectedIds.size == sources.size
    val toggleAll: () -> Unit = { onChange(if (isAllSelected) emptySet() else sources.map { it.first }.toSet()) }
    DropdownMenu(isOpen, onDismiss, Modifier.widthIn(min = 220.dp, max = 290.dp).background(CardSurface)) {
        Text("Show transactions from", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        HorizontalDivider(color = BorderLight)
        DropdownMenuItem({ Text("All", fontWeight = FontWeight.SemiBold) }, toggleAll, leadingIcon = { Checkbox(isAllSelected, { toggleAll() }) })
        HorizontalDivider(color = BorderLight)
        sources.forEach { (id: String, title: String) ->
            val isChecked: Boolean = id in selectedIds
            val toggle: () -> Unit = { onChange(if (isChecked) selectedIds - id else selectedIds + id) }
            DropdownMenuItem({ Text(title, fontSize = 13.sp) }, toggle, leadingIcon = { Checkbox(isChecked, { toggle() }) })
        }
        HorizontalDivider(color = BorderLight)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${selectedIds.size} of ${sources.size} selected", fontSize = 12.sp, color = Muted)
            TextButton(onDismiss) { Text("Done", color = Green, fontWeight = FontWeight.SemiBold) }
        }
    }
}
@Composable
private fun EntryTile(entry: FriendEntry) {
    if (entry.isPayment || entry.isSettled) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(LocalSuvidhaColors.current.palette.confirm.light), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, null, Modifier.size(22.dp), tint = onCategoryTint())
        }
    } else CategoryTile(splitCategory(entry.title), isIncome = false)
}
