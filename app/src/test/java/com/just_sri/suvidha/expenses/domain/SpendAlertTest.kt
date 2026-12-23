package com.just_sri.suvidha.expenses.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SpendAlertTest {
    private val inputConfig: SpendLimitConfig = SpendLimitConfig.DEFAULT

    @Test
    fun belowThresholdHasNoAlert() {
        val actualLevel: SpendAlertLevel = spendAlertLevel(799.0, 1_000.0, inputConfig)
        assertEquals(SpendAlertLevel.NONE, actualLevel)
    }

    @Test
    fun reachingThresholdWarns() {
        val actualLevel: SpendAlertLevel = spendAlertLevel(800.0, 1_000.0, inputConfig)
        assertEquals(SpendAlertLevel.WARNING, actualLevel)
    }

    @Test
    fun reachingLimitIsExceeded() {
        val actualLevel: SpendAlertLevel = spendAlertLevel(1_000.0, 1_000.0, inputConfig)
        assertEquals(SpendAlertLevel.EXCEEDED, actualLevel)
    }

    @Test
    fun warningOffStillAlertsWhenExceeded() {
        val inputOff: SpendLimitConfig = inputConfig.copy(isWarnThresholdEnabled = false)
        assertEquals(SpendAlertLevel.NONE, spendAlertLevel(900.0, 1_000.0, inputOff))
        assertEquals(SpendAlertLevel.EXCEEDED, spendAlertLevel(1_200.0, 1_000.0, inputOff))
    }

    @Test
    fun disabledLimitsNeverAlert() {
        val inputDisabled: SpendLimitConfig = inputConfig.copy(isEnabled = false)
        assertEquals(SpendAlertLevel.NONE, spendAlertLevel(5_000.0, 1_000.0, inputDisabled))
    }

    @Test
    fun customThresholdIsUsed() {
        val inputCustom: SpendLimitConfig = inputConfig.copy(warnThresholdPercent = 60)
        assertEquals(SpendAlertLevel.WARNING, spendAlertLevel(600.0, 1_000.0, inputCustom))
    }
}
