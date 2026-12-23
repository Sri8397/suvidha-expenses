package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendLimitTest {
    @Test
    fun fromNameFallsBackToMonthlyForUnknownOrMissingName() {
        val inputUnknown: String = "WEEKLY"
        val actualUnknown: SpendPeriod = SpendPeriod.fromName(inputUnknown)
        val actualMissing: SpendPeriod = SpendPeriod.fromName(null)
        assertEquals(SpendPeriod.MONTHLY, actualUnknown)
        assertEquals(SpendPeriod.MONTHLY, actualMissing)
    }

    @Test
    fun withAmountUpdatesOnlyTheRequestedPeriod() {
        val inputConfig: SpendLimitConfig = SpendLimitConfig.DEFAULT
        val actualConfig: SpendLimitConfig = inputConfig.withAmount(SpendPeriod.YEARLY, 500_000.0)
        assertEquals(500_000.0, actualConfig.yearlyAmount, 0.0)
        assertEquals(inputConfig.monthlyAmount, actualConfig.monthlyAmount, 0.0)
        assertEquals(inputConfig.dailyAmount, actualConfig.dailyAmount, 0.0)
    }

    @Test
    fun isValidAmountAcceptsBoundsAndRejectsOutsideRange() {
        assertTrue(SpendLimitConfig.isValidAmount(SpendLimitConfig.MIN_AMOUNT))
        assertTrue(SpendLimitConfig.isValidAmount(SpendLimitConfig.MAX_AMOUNT))
        assertFalse(SpendLimitConfig.isValidAmount(SpendLimitConfig.MIN_AMOUNT - 1))
        assertFalse(SpendLimitConfig.isValidAmount(SpendLimitConfig.MAX_AMOUNT + 1))
    }

    @Test
    fun draftFromConfigShowsTargetOfSelectedPeriod() {
        val inputConfig: SpendLimitConfig = SpendLimitConfig.DEFAULT.copy(period = SpendPeriod.MONTHLY)
        val actualDraft: SpendLimitDraft = SpendLimitDraft.from(inputConfig)
        assertEquals("15000", actualDraft.amountText)
    }

    @Test
    fun selectPeriodShowsThatPeriodsStoredTarget() {
        val inputDraft: SpendLimitDraft = SpendLimitDraft.from(SpendLimitConfig.DEFAULT)
        val actualDraft: SpendLimitDraft = inputDraft.selectPeriod(SpendPeriod.DAILY)
        assertEquals(SpendPeriod.DAILY, actualDraft.config.period)
        assertEquals("1000", actualDraft.amountText)
    }

    @Test
    fun toConfigStoresTypedAmountForSelectedPeriodOnly() {
        val inputDraft: SpendLimitDraft = SpendLimitDraft.from(SpendLimitConfig.DEFAULT)
            .selectPeriod(SpendPeriod.YEARLY)
            .withAmountText("750000")
        val actualConfig: SpendLimitConfig = inputDraft.toConfig()
        assertEquals(750_000.0, actualConfig.yearlyAmount, 0.0)
        assertEquals(SpendLimitConfig.DEFAULT.monthlyAmount, actualConfig.monthlyAmount, 0.0)
    }

    @Test
    fun enabledDraftWithInvalidAmountIsNotSaveable() {
        val inputDraft: SpendLimitDraft = SpendLimitDraft.from(SpendLimitConfig.DEFAULT).withAmountText("12")
        val actualSaveable: Boolean = inputDraft.isSaveable()
        assertFalse(actualSaveable)
    }

    @Test
    fun disabledDraftWithoutAmountIsSaveableAndKeepsStoredTargets() {
        val inputDraft: SpendLimitDraft = SpendLimitDraft.from(SpendLimitConfig.DEFAULT)
            .withEnabled(false)
            .withAmountText("")
        val actualSaveable: Boolean = inputDraft.isSaveable()
        val actualConfig: SpendLimitConfig = inputDraft.toConfig()
        assertTrue(actualSaveable)
        assertFalse(actualConfig.isEnabled)
        assertEquals(SpendLimitConfig.DEFAULT.monthlyAmount, actualConfig.monthlyAmount, 0.0)
    }

    @Test
    fun parsedAmountRejectsOutOfRangeText() {
        val inputDraft: SpendLimitDraft = SpendLimitDraft.from(SpendLimitConfig.DEFAULT).withAmountText("abc")
        val actualAmount: Double? = inputDraft.parsedAmount()
        assertNull(actualAmount)
    }

    @Test
    fun toAmountTextDropsDecimalsOnlyForWholeAmounts() {
        assertEquals("15000", 15_000.0.toAmountText())
        assertEquals("99.5", 99.5.toAmountText())
    }
}
