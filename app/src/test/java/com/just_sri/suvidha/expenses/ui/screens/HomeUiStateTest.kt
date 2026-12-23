package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.ui.ChatConversation
import com.just_sri.suvidha.expenses.ui.ChatKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class HomeUiStateTest {
    private val inputZone: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun record(id: String, category: String, amount: Double, day: String): Expense =
        Expense(id, category, amount, id, LocalDate.parse(day).atTime(12, 0).atZone(inputZone).toInstant().toEpochMilli(), "INR")

    private fun conversation(id: String, balance: Double): ChatConversation = ChatConversation(id, ChatKind.FRIEND, id, "", 0L, balance, "INR", "friend/$id")

    @Test
    fun openBalancesDropsSettledOnesAndTotalsEachSide() {
        val inputConversations: List<ChatConversation> = listOf(conversation("aman", -50.0), conversation("rahul", 1_000.0), conversation("zed", 0.0))
        val actualOpen: List<ChatConversation> = openBalances(inputConversations, "INR")
        val actualTotals: BalanceTotals = balanceTotals(actualOpen)
        assertEquals(listOf("rahul", "aman"), actualOpen.map { it.id })
        assertEquals(BalanceTotals(owedToYou = 1_000.0, youOwe = 50.0), actualTotals)
    }

    @Test
    fun approvalsBannerUsesSingularAndPlural() {
        assertEquals("1 split needs your approval", approvalsBannerTitle(1))
        assertEquals("3 splits need your approval", approvalsBannerTitle(3))
    }

    @Test
    fun monthSummarySplitsIncomeFromSpendingAndRanksCategories() {
        val inputExpenses: List<Expense> = listOf(
            record("chai", "Food", 50.0, "2026-12-24"), record("sales", "Shop", 900.0, "2026-12-24"),
            record("bus", "Transport", 500.0, "2026-12-01"), record("old", "Food", 999.0, "2026-11-30"),
        )
        val actualSummary: MonthSummary = monthSummary(inputExpenses, listOf("Shop"), YearMonth.of(2026, 12), inputZone)
        assertEquals(550.0, actualSummary.spent, 0.0)
        assertEquals(900.0, actualSummary.earned, 0.0)
        assertEquals(listOf(CategoryTotal("Transport", 500.0), CategoryTotal("Food", 50.0)), actualSummary.categories)
        assertEquals(3, actualSummary.entries.size)
    }

    @Test
    fun daysAreHeadedTodayYesterdayThenByDate() {
        val inputExpenses: List<Expense> = listOf(record("a", "Food", 1.0, "2026-12-24"), record("b", "Food", 2.0, "2026-12-23"), record("c", "Food", 3.0, "2026-12-19"))
        val actualGroups: List<DayGroup> = groupByDay(inputExpenses, LocalDate.of(2026, 12, 24), inputZone)
        assertEquals(listOf("Today", "Yesterday", "19 Dec"), actualGroups.map { it.heading })
    }
}
