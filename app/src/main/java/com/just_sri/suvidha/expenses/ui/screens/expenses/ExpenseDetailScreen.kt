package com.just_sri.suvidha.expenses.ui.screens.expenses

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.DeleteExpenseButton
import com.just_sri.suvidha.expenses.ui.components.ExpenseHeroHeader
import com.just_sri.suvidha.expenses.ui.components.LedgerDetailRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.components.categoryIcon
import com.just_sri.suvidha.expenses.ui.components.displayDate
import com.just_sri.suvidha.expenses.ui.theme.Muted

@Composable
internal fun ExpenseDetailScreen(
    expense: Expense,
    data: AppData,
    model: AppViewModel,
    back: () -> Unit,
    onDelete: () -> Unit
): Unit {
    val isIncome: Boolean = isIncomeCategory(expense.category, model.incomeCategories)
    val linkedGroup: SharedGroupEntity? = data.groups.find { expense.description.contains(it.name, ignoreCase = true) }
    PageColumn {
        PageHeader("Expense details", back)
        PageList {
            item {
                ExpenseHeroHeader(
                    expense = expense,
                    currency = model.currency,
                    isShared = linkedGroup != null,
                    isIncome = isIncome
                )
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
                        label = "Date",
                        value = displayDate(expense.date, model),
                        icon = Icons.Outlined.CalendarToday,
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Category",
                        value = expense.category,
                        icon = categoryIcon(expense.category),
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Type & Flow",
                        value = if (linkedGroup != null) "Shared Split" else if (isIncome) "Income (Credit)" else "Expense (Debit)",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        isBadge = true,
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Paid by",
                        value = "You",
                        icon = Icons.Outlined.Person,
                        showDivider = linkedGroup != null
                    )
                    if (linkedGroup != null) {
                        LedgerDetailRow(
                            label = "Group / Context",
                            value = linkedGroup.name,
                            icon = Icons.Outlined.Groups,
                            showDivider = true
                        )
                    }
                    LedgerDetailRow(
                        label = "Status",
                        value = if (linkedGroup != null) "Synced with group" else "Saved locally",
                        icon = Icons.Outlined.CheckCircle,
                        isBadge = true,
                        showDivider = true
                    )
                    LedgerDetailRow(
                        label = "Ledger Entry ID",
                        value = expense.id,
                        icon = Icons.Outlined.Tag,
                        isMono = true,
                        showDivider = false
                    )
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                DeleteExpenseButton(onClick = onDelete)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun ExpenseDetailPreview(): Unit {
    SuvidhaTheme {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            val sampleExpense: Expense = Expense(
                id = "exp_20261030_m01",
                category = "Shopping",
                amount = 300.0,
                description = "Mobile Cover and Glass",
                date = 1793343600000L
            )
            ExpenseHeroHeader(
                expense = sampleExpense,
                currency = "₹"
            )
            Text(
                text = "LEDGER INFORMATION",
                color = Muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
            Panel {
                LedgerDetailRow(
                    label = "Date",
                    value = "30 Oct 2026",
                    icon = Icons.Outlined.CalendarToday,
                    showDivider = true
                )
                LedgerDetailRow(
                    label = "Category",
                    value = "Shopping",
                    icon = Icons.Outlined.ShoppingBag,
                    showDivider = true
                )
                LedgerDetailRow(
                    label = "Type & Flow",
                    value = "Expense (Debit)",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    isBadge = true,
                    showDivider = true
                )
                LedgerDetailRow(
                    label = "Paid by",
                    value = "You",
                    icon = Icons.Outlined.Person,
                    showDivider = false
                )
                LedgerDetailRow(
                    label = "Status",
                    value = "Saved locally",
                    icon = Icons.Outlined.CheckCircle,
                    isBadge = true,
                    showDivider = true
                )
                LedgerDetailRow(
                    label = "Ledger Entry ID",
                    value = "exp_20261030_m01",
                    icon = Icons.Outlined.Tag,
                    isMono = true,
                    showDivider = false
                )
            }
            Spacer(Modifier.height(16.dp))
            DeleteExpenseButton(onClick = {})
        }
    }
}
