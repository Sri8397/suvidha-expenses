package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import com.just_sri.suvidha.expenses.domain.expenseDay
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.just_sri.suvidha.expenses.ui.ChatConversation
import com.just_sri.suvidha.expenses.ui.SETTLED_BALANCE_LIMIT
import kotlin.math.abs

/** Totals across friends and groups in one currency. Both sides are positive amounts. */
internal data class BalanceTotals(val owedToYou: Double, val youOwe: Double) {
    val net: Double get() = owedToYou - youOwe
}

/** Conversations with money still open in [currencyCode], largest first. */
internal fun openBalances(conversations: List<ChatConversation>, currencyCode: String): List<ChatConversation> =
    conversations.filter { it.currencyCode == currencyCode && abs(it.balance) >= SETTLED_BALANCE_LIMIT }.sortedByDescending { abs(it.balance) }

internal fun balanceTotals(open: List<ChatConversation>): BalanceTotals =
    BalanceTotals(open.filter { it.balance > 0 }.sumOf { it.balance }, open.filter { it.balance < 0 }.sumOf { -it.balance })

internal fun approvalsBannerTitle(count: Int): String = if (count == 1) "1 split needs your approval" else "$count splits need your approval"

private val DAY_HEADING: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/** One category's share of a month's spending. */
internal data class CategoryTotal(val name: String, val amount: Double)

/** One month of personal records: totals, spending by category (largest first) and the records, newest first. */
internal data class MonthSummary(val spent: Double, val earned: Double, val categories: List<CategoryTotal>, val entries: List<Expense>)

/** Records that share a day, under the heading shown for that day. */
internal data class DayGroup(val heading: String, val entries: List<Expense>)

internal fun monthSummary(expenses: List<Expense>, incomeCategories: Collection<String>, month: YearMonth, zoneId: ZoneId): MonthSummary {
    val entries: List<Expense> = expenses.filter { YearMonth.from(expenseDay(it.date, zoneId)) == month }.sortedByDescending { it.date }
    val (income: List<Expense>, spends: List<Expense>) = entries.partition { isIncomeCategory(it.category, incomeCategories) }
    val categories: List<CategoryTotal> = spends.groupBy { it.category }.map { (name: String, records: List<Expense>) -> CategoryTotal(name, records.sumOf { it.amount }) }.sortedByDescending { it.amount }
    return MonthSummary(spends.sumOf { it.amount }, income.sumOf { it.amount }, categories, entries)
}

/** [entries] must already be newest first. */
internal fun groupByDay(entries: List<Expense>, today: LocalDate, zoneId: ZoneId): List<DayGroup> =
    entries.groupBy { expenseDay(it.date, zoneId) }.map { (day: LocalDate, records: List<Expense>) -> DayGroup(dayHeading(day, today), records) }

private fun dayHeading(day: LocalDate, today: LocalDate): String = when (day) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> day.format(DAY_HEADING)
}
