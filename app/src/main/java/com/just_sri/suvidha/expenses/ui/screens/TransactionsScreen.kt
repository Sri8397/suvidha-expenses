package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.domain.RecentTransaction
import com.just_sri.suvidha.expenses.domain.RecentTransactionsInput
import com.just_sri.suvidha.expenses.domain.TransactionKind
import com.just_sri.suvidha.expenses.domain.allTransactions
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.IconTile
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.SharedFilterChip
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalZoneId
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import kotlin.math.abs
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import androidx.compose.foundation.layout.Column

private const val ALL_FILTER: String = "All"

/** Inputs for the activity lists; left groups follow the "Show left groups" setting. */
internal fun transactionsInput(data: AppData, model: AppViewModel, zoneId: java.time.ZoneId): RecentTransactionsInput = RecentTransactionsInput(
    expenses = data.expenses,
    directMessages = data.activeDirectMessages,
    groupTransactions = data.groupTransactions.values.flatten().filter { model.showLeftGroups || !data.hasLeft(it.groupId) },
    friendNames = data.friends.associate { it.id to it.name },
    personalCurrencyCode = currencyCodeFor(model.currency),
    zoneId = zoneId,
    incomeCategories = model.incomeCategories,
)

/** Every spend, earning and split in one place, with a kind filter. */
@Composable
internal fun TransactionsScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val zoneId: java.time.ZoneId = LocalZoneId.current
    var filter: String by rememberSaveable { mutableStateOf(ALL_FILTER) }
    val all: List<RecentTransaction> = remember(data, model.showLeftGroups, model.currency, model.incomeCategories, zoneId) { allTransactions(transactionsInput(data, model, zoneId)) }
    val visible: List<RecentTransaction> = if (filter == ALL_FILTER) all else all.filter { it.kind.label == filter }
    PageColumn {
        PageHeader("Transactions", back)
        PageList {
            item { TransactionFilters(filter) { filter = it } }
            if (visible.isEmpty()) item { EmptyState("No transactions", "Nothing matches this filter yet.") }
            if (visible.isNotEmpty()) item { TransactionsPanel(visible, navigate) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionFilters(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (listOf(ALL_FILTER) + TransactionKind.entries.map { it.label }).forEach { label: String ->
            SharedFilterChip(label = label, selected = selected == label, onClick = { onSelect(label) })
        }
    }
}

/** All rows in one card with dividers, the same flat list as Expenses and Home. */
@Composable
private fun TransactionsPanel(transactions: List<RecentTransaction>, navigate: (String) -> Unit) {
    Panel {
        transactions.forEachIndexed { index: Int, transaction: RecentTransaction -> TransactionRow(transaction, index < transactions.lastIndex, navigate) }
    }
}

/** One activity row; the caller places it inside a card. */
@Composable
internal fun TransactionRow(transaction: RecentTransaction, divider: Boolean, navigate: (String) -> Unit) {
    LedgerRow(
        title = transaction.title,
        subtitle = transaction.subtitle,
        leading = { IconTile(transaction.kind.icon()) },
        trailing = { TransactionAmount(transaction) },
        onClick = { navigate(transaction.route) },
        divider = divider
    )
}

private fun TransactionKind.icon(): ImageVector = when (this) {
    TransactionKind.SPEND -> Icons.Outlined.Receipt
    TransactionKind.EARN -> Icons.Outlined.Savings
    TransactionKind.SPLIT -> Icons.AutoMirrored.Outlined.CallSplit
}

@Composable
private fun TransactionAmount(transaction: RecentTransaction) {
    val prefix: String = if (transaction.isIncoming) "+" else ""
    Text(
        text = prefix + formatAmount(currencySymbol(transaction.currencyCode), abs(transaction.amount)),
        color = if (transaction.isIncoming) LocalSuvidhaColors.current.confirm else Ink,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
    )
}

/** Small everyday tools shown on Home; each opens its own page. */
@Composable
internal fun ToolsSection(navigate: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading("Tools")
        Panel {
            LedgerRow(title = "EMI calculator", subtitle = "Monthly payment for a loan", leading = { IconTile(Icons.Outlined.Calculate) }, onClick = { navigate("emi-calculator") }, divider = true)
            LedgerRow(title = "Recent transactions", subtitle = "Spends, earnings and splits", leading = { IconTile(Icons.AutoMirrored.Outlined.ReceiptLong) }, onClick = { navigate("transactions") })
        }
    }
}
