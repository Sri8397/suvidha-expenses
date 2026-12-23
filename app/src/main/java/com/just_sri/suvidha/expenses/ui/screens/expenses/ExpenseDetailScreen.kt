package com.just_sri.suvidha.expenses.ui.screens.expenses

import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.EntryScene
import com.just_sri.suvidha.expenses.ui.screens.DetailLine
import com.just_sri.suvidha.expenses.ui.theme.money
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.displayDate
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.DangerButton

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
                InkHeroCard { hero: InkHeroColors ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isIncome) "Earned" else "Spent", color = hero.muted, fontSize = 14.sp)
                        InkHeroChip(expense.category, hero)
                    }
                    InkHeroAmount("${if (isIncome) "+" else "−"}${model.currency}${money(expense.amount)}", hero.text)
                    Text(expense.description.ifBlank { expense.category }, color = hero.muted, fontSize = 14.sp)
                    EntryScene(hero, isIncome, "${if (isIncome) "+" else "−"}${model.currency}${money(expense.amount)}")
                }
            }
            item { SectionHeading("Details") }
            item {
                Panel {
                    DetailLine("Date", displayDate(expense.date, model), true)
                    DetailLine("Category", expense.category, true)
                    DetailLine("Paid by", "You", true)
                    if (linkedGroup != null) DetailLine("Group", linkedGroup.name, true)
                    DetailLine("Status", if (linkedGroup != null) "Synced with group" else "Saved locally", true)
                    DetailLine("Entry ID", expense.id.take(8), false)
                }
            }
            item {
                DangerButton(if (isIncome) "Delete income" else "Delete expense", onDelete)
            }
        }
    }
}
