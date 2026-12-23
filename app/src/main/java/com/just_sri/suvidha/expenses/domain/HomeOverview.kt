package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.data.FriendGroupTransaction
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val DATE_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

internal fun periodSpan(period: SpendPeriod, today: LocalDate): PeriodSpan = when (period) {
    SpendPeriod.DAILY -> PeriodSpan(today, today)
    SpendPeriod.MONTHLY -> PeriodSpan(today.withDayOfMonth(1), today.with(TemporalAdjusters.lastDayOfMonth()))
    SpendPeriod.YEARLY -> PeriodSpan(today.withDayOfYear(1), today.with(TemporalAdjusters.lastDayOfYear()))
}

/** Sums personal spends (income categories excluded) that fall inside the period. */
internal fun spentInPeriod(expenses: List<Expense>, period: SpendPeriod, today: LocalDate, zoneId: ZoneId, incomeCategories: Collection<String>): Double {
    val span: PeriodSpan = periodSpan(period, today)
    return expenses.filterNot { isIncomeCategory(it.category, incomeCategories) }.filter { expenseDay(it.date, zoneId) in span }.sumOf { it.amount }
}

internal enum class TransactionKind(val label: String) { SPEND("Spend"), EARN("Earn"), SPLIT("Split") }

/** A row in the activity lists. Positive [amount] for an incoming split means the friend owes you. */
internal data class RecentTransaction(
    val kind: TransactionKind,
    val title: String,
    val subtitle: String,
    val amount: Double,
    val currencyCode: String,
    val isIncoming: Boolean,
    val occurredAtMillis: Long,
    val route: String
)

internal data class RecentTransactionsInput(
    val expenses: List<Expense>,
    val directMessages: List<DirectMessageEntity>,
    val groupTransactions: List<FriendGroupTransaction>,
    val friendNames: Map<String, String>,
    val personalCurrencyCode: String,
    val zoneId: ZoneId,
    val incomeCategories: Collection<String>
)

/** Every personal expense and income, direct split and group split, newest first. */
internal fun allTransactions(input: RecentTransactionsInput): List<RecentTransaction> =
    (personalRows(input) + directRows(input) + groupRows(input)).sortedByDescending { it.occurredAtMillis }

private fun personalRows(input: RecentTransactionsInput): List<RecentTransaction> = input.expenses.map { expense ->
    val isIncome: Boolean = isIncomeCategory(expense.category, input.incomeCategories)
    RecentTransaction(
        kind = if (isIncome) TransactionKind.EARN else TransactionKind.SPEND,
        title = expense.description,
        subtitle = "${expense.category} · ${dateLabel(expense.date, input.zoneId)}",
        amount = expense.amount,
        currencyCode = input.personalCurrencyCode,
        isIncoming = isIncome,
        occurredAtMillis = expense.date,
        route = "expense/${expense.id}"
    )
}

private fun directRows(input: RecentTransactionsInput): List<RecentTransaction> =
    input.directMessages.filter { it.isSplit }.map { split ->
        val friendName: String = input.friendNames[split.friendId].orEmpty()
        RecentTransaction(
            kind = TransactionKind.SPLIT,
            title = "${split.text} · $friendName",
            subtitle = "Direct split · ${dateLabel(split.createdAtMillis, input.zoneId)}",
            amount = SharedSplitMoney.format(split.nonPayerShareMinor, split.currencyCode).toDouble(),
            currencyCode = split.currencyCode,
            isIncoming = split.isPaidBySelf,
            occurredAtMillis = split.createdAtMillis,
            route = "direct-split-detail/${split.id}"
        )
    }

private fun groupRows(input: RecentTransactionsInput): List<RecentTransaction> = input.groupTransactions.map { transaction ->
    RecentTransaction(
        kind = TransactionKind.SPLIT,
        title = "${transaction.description} · ${transaction.groupName}",
        subtitle = "Group split · ${dateLabel(transaction.occurredAtMillis, input.zoneId)}",
        amount = transaction.originalAmount,
        currencyCode = transaction.currencyCode,
        isIncoming = false,
        occurredAtMillis = transaction.occurredAtMillis,
        route = transaction.eventId?.let { "split-detail/${transaction.groupId}/$it" } ?: "group/${transaction.groupId}"
    )
}

private fun dateLabel(timestamp: Long, zoneId: ZoneId): String = expenseDay(timestamp, zoneId).format(DATE_LABEL)
