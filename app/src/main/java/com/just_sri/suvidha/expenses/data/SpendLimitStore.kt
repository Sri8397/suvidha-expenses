package com.just_sri.suvidha.expenses.data

import android.content.SharedPreferences
import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.domain.SpendPeriod

internal class SpendLimitStore(private val prefs: SharedPreferences) {
    fun load(): SpendLimitConfig = SpendLimitConfig(
        isEnabled = prefs.getBoolean(KEY_ENABLED, SpendLimitConfig.DEFAULT.isEnabled),
        period = SpendPeriod.fromName(prefs.getString(KEY_PERIOD, null)),
        dailyAmount = readAmount(SpendPeriod.DAILY),
        monthlyAmount = readAmount(SpendPeriod.MONTHLY),
        yearlyAmount = readAmount(SpendPeriod.YEARLY),
        isWarnThresholdEnabled = prefs.getBoolean(KEY_WARN_THRESHOLD, SpendLimitConfig.DEFAULT.isWarnThresholdEnabled),
        warnThresholdPercent = prefs.getInt(KEY_WARN_THRESHOLD_PERCENT, SpendLimitConfig.DEFAULT_WARN_THRESHOLD_PERCENT)
            .coerceIn(SpendLimitConfig.MIN_WARN_THRESHOLD_PERCENT, SpendLimitConfig.MAX_WARN_THRESHOLD_PERCENT)
    )

    fun save(config: SpendLimitConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.isEnabled)
            .putString(KEY_PERIOD, config.period.name)
            .putString(amountKey(SpendPeriod.DAILY), config.dailyAmount.toString())
            .putString(amountKey(SpendPeriod.MONTHLY), config.monthlyAmount.toString())
            .putString(amountKey(SpendPeriod.YEARLY), config.yearlyAmount.toString())
            .putBoolean(KEY_WARN_THRESHOLD, config.isWarnThresholdEnabled)
            .putInt(KEY_WARN_THRESHOLD_PERCENT, config.warnThresholdPercent)
            .apply()
    }

    private fun readAmount(period: SpendPeriod): Double {
        val stored: Double? = prefs.getString(amountKey(period), null)?.toDoubleOrNull()
        return stored?.takeIf(SpendLimitConfig::isValidAmount) ?: period.defaultAmount
    }

    private fun amountKey(period: SpendPeriod): String = "$KEY_AMOUNT_PREFIX${period.name.lowercase()}"

    companion object {
        private const val KEY_ENABLED: String = "spend_limit_enabled"
        private const val KEY_PERIOD: String = "spend_limit_period"
        private const val KEY_WARN_THRESHOLD: String = "spend_limit_warn_threshold"
        private const val KEY_WARN_THRESHOLD_PERCENT: String = "spend_limit_warn_threshold_percent"
        private const val KEY_AMOUNT_PREFIX: String = "spend_limit_amount_"
    }
}
