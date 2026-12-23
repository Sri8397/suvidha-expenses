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
    fun balanceOverviewSplitsOwedAndOwedNetPosition() {
        val inputBalances: List<Double> = listOf(6_800.0, -2_280.0, 0.0)
        val actualOverview: BalanceOverview = BalanceOverview.from(inputBalances)
        assertEquals(6_800.0, actualOverview.owedToYou, 0.0)
        assertEquals(2_280.0, actualOverview.youOwe, 0.0)
        assertEquals(4_520.0, actualOverview.net, 0.0)
    }

    @Test
    fun spendingProgressKeepsRealPercentAndCapsFraction() {
        val inputSafe: SpendingProgress = SpendingProgress(SpendPeriod.MONTHLY, 11_155.0, 15_000.0)
        val inputWarning: SpendingProgress = SpendingProgress(SpendPeriod.MONTHLY, 12_000.0, 15_000.0)
        val inputExceeded: SpendingProgress = SpendingProgress(SpendPeriod.DAILY, 2_000.0, 1_000.0)
        val expectedExceededPercent: Int = 200
        val expectedExceededFraction: Float = 1.0f
        val actualExceededFraction: Float = inputExceeded.fraction
        assertEquals(74, inputSafe.percent)
        assertEquals(SpendingTone.SAFE, inputSafe.tone)
        assertEquals(SpendingTone.WARNING, inputWarning.tone)
        assertEquals(expectedExceededPercent, inputExceeded.percent)
        assertEquals(expectedExceededFraction, actualExceededFraction, 0.0f)
        assertEquals(SpendingTone.EXCEEDED, inputExceeded.tone)
    }

    @Test
    fun spendingProgressWithZeroTargetShowsZeroPercent() {
        val inputProgress: SpendingProgress = SpendingProgress(SpendPeriod.YEARLY, 500.0, 0.0)
        assertEquals(0, inputProgress.percent)
    }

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
    fun recordsInPeriodCountsOnlySpendsInsideThePeriod() {
        val inputExpenses: List<Expense> = listOf(
            Expense("a", "Food", 300.0, "Lunch", millisOn(today)),
            Expense("b", "Food", 500.0, "Dinner", millisOn(today.minusDays(1))),
            Expense("c", "Salary", 50_000.0, "Monthly pay", millisOn(today)),
            Expense("d", "Travel", 1_000.0, "Cab", millisOn(LocalDate.of(2026, 1, 5)))
        )
        val actualDaily: Int = recordsInPeriod(inputExpenses, SpendPeriod.DAILY, today, zoneId, defaultIncomeCategories)
        val actualMonthly: Int = recordsInPeriod(inputExpenses, SpendPeriod.MONTHLY, today, zoneId, defaultIncomeCategories)
        assertEquals(1, actualDaily)
        assertEquals(2, actualMonthly)
    }

    @Test
    fun availableBalanceIsEarningsMinusSpendsAcrossAllTime() {
        val inputExpenses: List<Expense> = listOf(
            Expense("a", "Salary", 50_000.0, "Monthly pay", millisOn(LocalDate.of(2026, 1, 1))),
            Expense("b", "Earn", 2_000.0, "Freelance", millisOn(today)),
            Expense("c", "Food", 12_500.0, "Groceries", millisOn(today.minusDays(3))),
            Expense("d", "Travel", 1_500.0, "Cab", millisOn(LocalDate.of(2026, 1, 5)))
        )
        val actualBalance: Double = availableBalance(inputExpenses, defaultIncomeCategories)
        assertEquals(38_000.0, actualBalance, 0.0)
    }

    @Test
    fun recentTransactionsKeepNewestFiveAndMarkIncome() {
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
        val actualRecent: List<RecentTransaction> = recentTransactions(inputRecent)
        assertEquals(listOf("Newest", "Second", "Third", "Fourth", "Fifth"), actualRecent.map { it.title })
        assertEquals(TransactionKind.EARN, actualRecent[2].kind)
        assertEquals(TransactionKind.SPEND, actualRecent[0].kind)
    }
}
