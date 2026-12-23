package com.just_sri.suvidha.expenses.ui.screens.expenses

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.constants.BOTTOM_ACTION_CLEARANCE
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import com.just_sri.suvidha.expenses.domain.PeriodSpan
import com.just_sri.suvidha.expenses.domain.TrendMode
import com.just_sri.suvidha.expenses.domain.expenseDay
import com.just_sri.suvidha.expenses.domain.shiftTrendAnchor
import com.just_sri.suvidha.expenses.domain.trendPeriodSpan
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.FilterChips
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.categoryIcon
import com.just_sri.suvidha.expenses.ui.components.displayDate
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.money
import java.time.LocalDate

@Composable
internal fun ExpensesScreen(
    data: AppData,
    model: AppViewModel,
    navigate: (String) -> Unit,
    back: () -> Unit
): Unit {
    var section: String by rememberSaveable { mutableStateOf("Spend") }
    var category: String by rememberSaveable { mutableStateOf("All") }
    var modeName: String by rememberSaveable { mutableStateOf("Week") }
    var anchorText: String? by rememberSaveable { mutableStateOf<String?>(null) }
    var detail: Expense? by remember { mutableStateOf<Expense?>(null) }
    var deleting: Expense? by remember { mutableStateOf<Expense?>(null) }
    val mode: TrendMode = TrendMode.valueOf(modeName)
    val today: LocalDate = LocalDate.now(model.zone)
    val anchor: LocalDate? = anchorText?.let(LocalDate::parse)
    // The chart window moves only with its arrows; tapping a point selects it without moving the window.
    var chartEndText: String? by rememberSaveable { mutableStateOf<String?>(null) }
    val chartEnd: LocalDate? = chartEndText?.let(LocalDate::parse)
    val source: List<Expense> = data.expenses.filter { isIncomeCategory(it.category, model.incomeCategories) == (section == "Earn") }
    val span: PeriodSpan = anchor?.let { trendPeriodSpan(mode, it) } ?: PeriodSpan(today, today)
    val total: Double = source.filter { expenseDay(it.date, model.zone) in span }.sumOf { it.amount }
    val visible: List<Expense> = source.filter { (anchor == null || expenseDay(it.date, model.zone) in span) && (category == "All" || it.category == category) }
    val context: android.content.Context = LocalContext.current
    val selectDate: () -> Unit = {
        val initial: LocalDate = anchor ?: today
        DatePickerDialog(context, { _, y, m, d -> anchorText = LocalDate.of(y, m + 1, d).toString(); chartEndText = anchorText }, initial.year, initial.monthValue - 1, initial.dayOfMonth).apply {
            datePicker.maxDate = today.atTime(23, 59).atZone(model.zone).toInstant().toEpochMilli()
        }.show()
    }
    if (detail != null) {
        val selectedExpense: Expense = detail!!
        BackHandler { detail = null }
        ExpenseDetailScreen(
            expense = selectedExpense,
            data = data,
            model = model,
            back = { detail = null },
            onDelete = { deleting = selectedExpense }
        )
    } else {
        PageColumn {
            PageHeader("Spending")
            PageList(bottomPadding = BOTTOM_ACTION_CLEARANCE) {
                item {
                    TotalHeroCard(
                        section = section,
                        onSectionChange = { selectedSection: String ->
                            section = selectedSection
                            category = "All"
                        },
                        total = total,
                        count = source.count { expenseDay(it.date, model.zone) in span },
                        currency = model.currency,
                        isToday = anchor == null,
                        span = span,
                        mode = mode,
                        today = today,
                        onSelectDate = selectDate,
                        isTodayButtonVisible = anchor != null && anchor != today,
                        onSelectToday = { anchorText = null; chartEndText = null },
                        chart = {
                            SpendingTrendPanel(
                                mode = mode,
                                modeName = modeName,
                                onModeChange = { selectedMode: String ->
                                    modeName = selectedMode
                                },
                                anchor = chartEnd,
                                selectedDate = anchor,
                                source = source,
                                model = model,
                                onSelectPeriod = { selectedDate: LocalDate ->
                                    anchorText = selectedDate.toString()
                                },
                                onShiftPeriod = { steps: Int ->
                                    chartEndText = shiftTrendAnchor(mode, today, chartEnd, steps)?.toString()
                                }
                            )
                        }
                    )
                }
                item {
                    SectionHeading(
                        title = if (section == "Spend") "Recent expenses" else "Income records",
                        detail = if (visible.size == 1) "1 record" else "${visible.size} records"
                    ) {
                        if (anchor != null) TextButton({ anchorText = null }) { Text("Show all", fontSize = 12.sp) }
                    }
                }
                item {
                    FilterChips(
                        options = listOf("All") + if (section == "Earn") model.incomeCategories else model.categories,
                        selected = category,
                        onSelect = { selectedCategory: String -> category = selectedCategory }
                    )
                }
                if (visible.isEmpty()) {
                    item {
                        EmptyState("No records here yet", "Add one, or change the filter.")
                    }
                } else {
                    item {
                        Panel {
                            visible.forEachIndexed { index: Int, expense: Expense ->
                                LedgerRow(
                                    title = expense.description.ifBlank { expense.category },
                                    subtitle = "${expense.category} · ${displayDate(expense.date, model)}",
                                    amount = "${if (section == "Earn") "+" else "−"}${model.currency} ${money(expense.amount)}",
                                    amountColor = if (section == "Earn") Green else Ink,
                                    icon = categoryIcon(expense.category),
                                    divider = index < visible.lastIndex,
                                    onClick = { detail = expense }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    deleting?.let { expense: Expense ->
        ConfirmDialog(
            title = "Delete record?",
            message = "This will remove ${expense.description.ifBlank { expense.category }} from your expenses.",
            confirm = "Delete",
            onDismiss = { deleting = null },
            onConfirm = {
                model.perform("Record deleted", {
                    deleting = null
                    detail = null
                }) {
                    model.repository.deleteExpense(expense.id)
                }
            },
            busy = model.busy
        )
    }
}
