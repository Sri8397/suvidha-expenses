package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.domain.SpendPeriod
import com.just_sri.suvidha.expenses.ui.ChatConversation
import com.just_sri.suvidha.expenses.ui.ChatKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {
    private val inputConfig: SpendLimitConfig = SpendLimitConfig(true, SpendPeriod.MONTHLY, 1_000.0, 50_000.0, 200_000.0, false, 80)

    private fun conversation(id: String, balance: Double): ChatConversation = ChatConversation(id, ChatKind.FRIEND, id, "", 0L, balance, "INR", "friend/$id")

    @Test
    fun heroShowsNetOwedAndOweWhenAmountsAreVisible() {
        val inputTotals: BalanceTotals = BalanceTotals(owedToYou = 2_450.0, youOwe = 100.0)
        val actualState: HomeHeroUiState = homeHeroState(inputTotals, "INR", isHidden = false)
        assertEquals("+₹2,350", actualState.netText)
        assertEquals("₹2,450", actualState.owedText)
        assertEquals("₹100", actualState.oweText)
        assertEquals("Overall, you are owed", actualState.label)
        assertEquals("Hide amounts", actualState.eyeLabel)
    }

    @Test
    fun heroMasksEveryFigureWhenAmountsAreHidden() {
        val inputTotals: BalanceTotals = BalanceTotals(owedToYou = 2_450.0, youOwe = 100.0)
        val actualState: HomeHeroUiState = homeHeroState(inputTotals, "INR", isHidden = true)
        assertEquals("₹ ••••", actualState.netText)
        assertEquals("••••", actualState.owedText)
        assertEquals("••••", actualState.oweText)
        assertEquals("Show amounts", actualState.eyeLabel)
    }

    @Test
    fun heroSaysYouOweWhenTheNetIsNegative() {
        val actualState: HomeHeroUiState = homeHeroState(BalanceTotals(owedToYou = 100.0, youOwe = 350.0), "INR", isHidden = false)
        assertEquals("Overall, you owe", actualState.label)
        assertEquals("-₹250", actualState.netText)
    }

    @Test
    fun heroSaysAllSettledWhenNothingIsOpen() {
        val actualState: HomeHeroUiState = homeHeroState(BalanceTotals(0.0, 0.0), "INR", isHidden = false)
        assertEquals("All settled up", actualState.label)
        assertEquals("₹0", actualState.netText)
    }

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
    fun periodChipsReadDayMonthYear() {
        assertEquals(listOf("Day", "Month", "Year"), SpendPeriod.entries.map { it.chipLabel })
    }

    @Test
    fun spendingCardWarnsWhenOverTheTargetOfThePickedPeriod() {
        val actualState: SpendingCardUiState = spendingCardState(SpendPeriod.YEARLY, 986_420.0, 48, inputConfig, "₹", isHidden = false)
        assertEquals("Yearly spend · over the ₹2,00,000 target", actualState.caption)
        assertEquals("₹9,86,420", actualState.amountText)
        assertEquals("logged across 48 records", actualState.recordsText)
        assertTrue(actualState.isOver)
    }

    @Test
    fun spendingCardStaysCalmUnderTheTargetAndCountsOneRecord() {
        val actualState: SpendingCardUiState = spendingCardState(SpendPeriod.DAILY, 640.0, 1, inputConfig, "₹", isHidden = false)
        assertEquals("Daily spend vs ₹1,000 target", actualState.caption)
        assertEquals("logged across 1 record", actualState.recordsText)
        assertFalse(actualState.isOver)
    }

    @Test
    fun spendingCardHasNoTargetWhenLimitsAreOffAndMasksTheAmountWhenHidden() {
        val inputOff: SpendLimitConfig = inputConfig.copy(isEnabled = false)
        val actualState: SpendingCardUiState = spendingCardState(SpendPeriod.MONTHLY, 115_551.0, 5, inputOff, "₹", isHidden = true)
        assertEquals("Monthly spend", actualState.caption)
        assertEquals("₹ ••••", actualState.amountText)
        assertFalse(actualState.isOver)
    }
}
