package com.just_sri.suvidha.expenses.ui.screens.groups

import com.just_sri.suvidha.expenses.ui.components.InkHeroTag
import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedGroupMemberEntity
import com.just_sri.suvidha.expenses.domain.SharedDebtBalance
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.components.LedgerDetailRow
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.minorMoney
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import kotlin.math.abs

@Composable
internal fun MemberDetailScreen(
    member: SharedGroupMemberEntity,
    group: SharedGroupEntity,
    data: AppData,
    balance: Long,
    debts: List<SharedDebtBalance>,
    back: () -> Unit,
    onSettleDebt: (SharedDebtBalance) -> Unit
): Unit {
    val name: String = data.label(member.memberId)
    val memberDebts: List<SharedDebtBalance> = debts.filter { it.debtorMemberId == member.memberId || it.creditorMemberId == member.memberId }
    PageColumn {
        PageHeader(name, back)
        PageList {
            item {
                InkHeroCard { hero: InkHeroColors ->
                    InkHeroTag(if (!member.isActive) "FORMER MEMBER" else if (member.role == "owner") "GROUP ADMIN" else "MEMBER")
                    Text(if (balance > 0) "Is owed in this group" else if (balance < 0) "Owes in this group" else "All settled", color = hero.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    InkHeroAmount("${if (balance > 0) "+" else if (balance < 0) "−" else ""}${minorMoney(abs(balance), group.currencyCode)}", hero.text)
                }
            }
            item {
                Text(
                    text = "LEDGER INFORMATION",
                    color = Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
            }
            item {
                Panel {
                    LedgerDetailRow(
                        label = "Group",
                        value = group.name,
                        icon = Icons.Outlined.DateRange,
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Membership",
                        value = if (!member.isActive) "Former member" else if (member.role == "owner") "Group owner" else "Active member",
                        icon = Icons.Outlined.Person,
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Net Balance",
                        value = if (balance > 0) "To receive ${minorMoney(balance, group.currencyCode)}" else if (balance < 0) "Owes ${minorMoney(abs(balance), group.currencyCode)}" else "Fully settled",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        isValueGreen = balance > 0,
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Status",
                        value = if (balance == 0L) "Settled" else "Active balance",
                        icon = Icons.Outlined.CheckCircle,
                        isBadge = true,
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Member ID",
                        value = member.memberId,
                        icon = Icons.Outlined.Tag,
                        isMono = true,
                        showDivider = false
                    )
                }
            }
            if (memberDebts.isNotEmpty()) {
                item {
                    Text(
                        text = "OUTSTANDING PAYMENTS (${memberDebts.size})",
                        color = Muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                items(memberDebts) { debt: SharedDebtBalance -> DebtCard(debt, group.currencyCode, data, onSettleDebt) }
            }
        }
    }
}

/** One unpaid debt on its own card. Only the two people in it can tap it. */
@Composable
private fun DebtCard(debt: SharedDebtBalance, currencyCode: String, data: AppData, onSettle: (SharedDebtBalance) -> Unit) {
    val isCreditor: Boolean = debt.creditorMemberId == data.ownId
    val isDebtor: Boolean = debt.debtorMemberId == data.ownId
    Panel {
        LedgerRow(
            title = "${data.label(debt.debtorMemberId)} → ${data.label(debt.creditorMemberId)}",
            subtitle = if (isCreditor) "Tap to record payment" else if (isDebtor) "You owe this. Tap to report a payment" else "Pending between members",
            amount = minorMoney(debt.remainingAmountMinor, currencyCode),
            amountColor = if (isDebtor) Danger else if (isCreditor) LocalSuvidhaColors.current.confirm else Ink,
            onClick = if (isCreditor || isDebtor) { { onSettle(debt) } } else null
        )
    }
}
