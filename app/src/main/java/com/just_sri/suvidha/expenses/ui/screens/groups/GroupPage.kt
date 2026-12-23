package com.just_sri.suvidha.expenses.ui.screens.groups

import com.just_sri.suvidha.expenses.ui.components.categoryIcon
import com.just_sri.suvidha.expenses.domain.splitCategory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedGroupMemberEntity
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.AddActionButton
import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.PeopleScene
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.SplitStatus
import com.just_sri.suvidha.expenses.ui.components.displayDate
import com.just_sri.suvidha.expenses.ui.components.resolveSplitStatus
import com.just_sri.suvidha.expenses.ui.expenseDebts
import com.just_sri.suvidha.expenses.ui.screens.BalanceRow
import com.just_sri.suvidha.expenses.ui.screens.FaceTile
import com.just_sri.suvidha.expenses.ui.screens.categoryTint
import com.just_sri.suvidha.expenses.ui.minorMoney
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import kotlin.math.abs

/** A group's ledger: what was shared, who owes what and the bills. Chat is one tap away in the header. */
@Composable
internal fun GroupPage(group: SharedGroupEntity, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val projection = remember(group, data.events, data.members) { data.projection(group) }
    val members: List<SharedGroupMemberEntity> = data.members.filter { it.groupId == group.id && (it.isActive || projection.balanceByMemberId.getOrDefault(it.memberId, 0L) != 0L) }
    val activeCount: Int = members.count { it.isActive }
    val liveDebtIds: Set<String> = projection.debtById.keys + projection.pendingApprovals.map { it.debtUnitId }
    val bills: List<SharedLedgerEventRecord> = data.events.filter { it.groupId == group.id && it.actionType == "expense_added" && resolveSplitStatus(it, data.events) == SplitStatus.ACTIVE && it.id in projection.acceptedEventIds && expenseDebts(it).any { debt -> debt.id in liveDebtIds } }.sortedByDescending { it.createdAtMillis }
    Box(Modifier.fillMaxSize()) {
        PageColumn {
            PageHeader(group.name, back, leading = { FaceTile(group.name, isGroup = true) }) {
                IconButton({ navigate("members/${group.id}") }, Modifier.size(48.dp)) { Icon(Icons.Outlined.Settings, "Group settings", tint = Ink) }
                IconButton({ navigate("group/${group.id}") }, Modifier.size(48.dp)) { Icon(Icons.Outlined.ChatBubbleOutline, "Open chat", tint = Ink) }
            }
            PageList(bottomPadding = 96.dp) {
                item {
                    InkHeroCard { hero: InkHeroColors ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Shared between members", Modifier.weight(1f), color = hero.muted, fontSize = 14.sp)
                            InkHeroChip(if (activeCount == 1) "1 person" else "$activeCount people", hero)
                        }
                        InkHeroAmount(minorMoney(bills.sumOf { billMinor(it) }, group.currencyCode), hero.text)
                        Text(if (bills.size == 1) "1 bill" else "${bills.size} bills", color = hero.muted, fontSize = 14.sp)
                        PeopleScene(hero, members.map { categoryTint(data.label(it.memberId)) }, hasFlag = true, bills = bills.size)
                    }
                }
                if (data.isActiveMember(group.id)) item { SecondaryButton("Add member", { navigate("members/${group.id}") }, Modifier.fillMaxWidth()) }
                item { SectionHeading("Members · $activeCount") }
                members.forEach { member: SharedGroupMemberEntity ->
                    item(key = "m-${member.memberId}") {
                        val net: Long = projection.balanceByMemberId.getOrDefault(member.memberId, 0L)
                        val name: String = data.label(member.memberId)
                        Panel {
                            BalanceRow(name, if (!member.isActive) "Left the group" else if (member.role == "owner") "Group admin" else "Member",
                                word = if (net == 0L) null else if (net > 0) (if (member.memberId == data.ownId) "you get" else "gets") else (if (member.memberId == data.ownId) "you give" else "owes"),
                                amount = if (net == 0L) "settled" else minorMoney(abs(net), group.currencyCode), isOwedToYou = net > 0,
                                face = { FaceTile(name) }, onClick = { navigate("group/${group.id}") })
                        }
                    }
                }
                if (bills.isNotEmpty()) item { SectionHeading("Bills") }
                bills.forEach { record: SharedLedgerEventRecord ->
                    item(key = record.id) {
                        Panel { BillRow(record.description, "${data.label(record.actorMemberId)} paid · ${displayDate(record.createdAtMillis, model)}",
                            minorMoney(billMinor(record), group.currencyCode)) { navigate("split-detail/${group.id}/${record.id}") } }
                    }
                }
            }
        }
        if (data.isActiveMember(group.id)) AddActionButton("Add a group bill", Modifier.align(Alignment.BottomEnd).padding(16.dp)) { navigate("split-group/${group.id}") }
    }
}

/** What the ledger stores for one bill: the shares owed to the person who paid. */
private fun billMinor(record: SharedLedgerEventRecord): Long = expenseDebts(record).sumOf { it.amountMinor }

@Composable
private fun BillRow(title: String, detail: String, amount: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(categoryIcon(splitCategory(title)), null, Modifier.size(22.dp), tint = Muted)
        Column(Modifier.weight(1f)) {
            Text(title.ifBlank { "Shared expense" }, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(amount, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}
