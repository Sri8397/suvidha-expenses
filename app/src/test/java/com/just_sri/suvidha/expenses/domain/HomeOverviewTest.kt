package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.constants.defaultIncomeCategories
import com.just_sri.suvidha.expenses.data.Expense
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeOverviewTest {
    private val zoneId: ZoneId = ZoneId.of("Asia/Kolkata")
    private val today: LocalDate = LocalDate.of(2026, 10, 31)

    private fun millisOn(date: LocalDate): Long = date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    @Test
    fun spentInPeriodCountsOnlyExpensesInsideThePeriod() {
        val inputExpenses: List<Expense> = listOf(
            Expense("a", "Food", 300.0, "Lunch", millisOn(today)),
            Expense("b", "Food", 500.0, "Dinner", millisOn(today.minusDays(1))),
            Expense("c", "Travel", 1_000.0, "Cab", millisOn(LocalDate.of(2026, 1, 5)))
        )
        val actualDaily: Double = spentInPeriod(inputExpenses, SpendPeriod.DAILY, today, zoneId, defaultIncomeCategories)
        val actualMonthly: Double = spentInPeriod(inputExpenses, SpendPeriod.MONTHLY, today, zoneId, defaultIncomeCategories)
        val actualYearly: Double = spentInPeriod(inputExpenses, SpendPeriod.YEARLY, today, zoneId, defaultIncomeCategories)
        assertEquals(300.0, actualDaily, 0.0)
        assertEquals(800.0, actualMonthly, 0.0)
        assertEquals(1_800.0, actualYearly, 0.0)
    }

    @Test
    fun spentInPeriodIgnoresIncomeCategories() {
        val inputExpenses: List<Expense> = listOf(
            Expense("a", "Food", 300.0, "Lunch", millisOn(today)),
            Expense("b", "Salary", 50_000.0, "Monthly pay", millisOn(today)),
            Expense("c", "Earn", 2_000.0, "Freelance", millisOn(today))
        )
        val actualDaily: Double = spentInPeriod(inputExpenses, SpendPeriod.DAILY, today, zoneId, defaultIncomeCategories)
        assertEquals(300.0, actualDaily, 0.0)
    }

    @Test
    fun allTransactionsAreNewestFirstAndMarkIncome() {
        val inputExpenses: List<Expense> = listOf(
            Expense("a", "Food", 10.0, "Old", millisOn(LocalDate.of(2026, 10, 1))),
            Expense("b", "Food", 20.0, "Newest", millisOn(today)),
            Expense("c", "Food", 30.0, "Second", millisOn(today.minusDays(1))),
            Expense("d", "Salary", 40.0, "Third", millisOn(today.minusDays(2))),
            Expense("e", "Food", 50.0, "Fourth", millisOn(today.minusDays(3))),
            Expense("f", "Food", 60.0, "Fifth", millisOn(today.minusDays(4)))
        )
        val inputRecent: RecentTransactionsInput = RecentTransactionsInput(
            expenses = inputExpenses,
            directMessages = emptyList(),
            groupTransactions = emptyList(),
            friendNames = emptyMap(),
            personalCurrencyCode = "INR",
            zoneId = zoneId,
            incomeCategories = defaultIncomeCategories
        )
        val actualRecent: List<RecentTransaction> = allTransactions(inputRecent)
        assertEquals(listOf("Newest", "Second", "Third", "Fourth", "Fifth", "Old"), actualRecent.map { it.title })
        assertEquals(TransactionKind.EARN, actualRecent[2].kind)
        assertEquals(TransactionKind.SPEND, actualRecent[0].kind)
    }
}
