package com.just_sri.suvidha.expenses.domain

internal enum class SpendPeriod(
    val label: String,
    val hint: String,
    val defaultAmount: Double,
    val presets: List<Double>
) {
    DAILY(
        label = "Daily",
        hint = "Applies to your daily spending target (resets midnight).",
        defaultAmount = 1_000.0,
        presets = listOf(200.0, 500.0, 1_000.0, 2_000.0, 3_000.0)
    ),
    MONTHLY(
        label = "Monthly",
        hint = "Applies to all personal & shared expenses in a calendar month.",
        defaultAmount = 15_000.0,
        presets = listOf(5_000.0, 10_000.0, 15_000.0, 25_000.0, 50_000.0)
    ),
    YEARLY(
        label = "Yearly",
        hint = "Applies to your total spending throughout the calendar year.",
        defaultAmount = 200_000.0,
        presets = listOf(50_000.0, 100_000.0, 200_000.0, 500_000.0, 1_000_000.0)
    );

    companion object {
        fun fromName(name: String?): SpendPeriod = entries.firstOrNull { it.name == name } ?: MONTHLY
    }
}

internal data class SpendLimitConfig(
    val isEnabled: Boolean,
    val period: SpendPeriod,
    val dailyAmount: Double,
    val monthlyAmount: Double,
    val yearlyAmount: Double,
    val isWarnThresholdEnabled: Boolean,
    val warnThresholdPercent: Int
) {
    fun amountFor(targetPeriod: SpendPeriod): Double = when (targetPeriod) {
        SpendPeriod.DAILY -> dailyAmount
        SpendPeriod.MONTHLY -> monthlyAmount
        SpendPeriod.YEARLY -> yearlyAmount
    }

    fun withAmount(targetPeriod: SpendPeriod, amount: Double): SpendLimitConfig = when (targetPeriod) {
        SpendPeriod.DAILY -> copy(dailyAmount = amount)
        SpendPeriod.MONTHLY -> copy(monthlyAmount = amount)
        SpendPeriod.YEARLY -> copy(yearlyAmount = amount)
    }

    companion object {
        const val MIN_AMOUNT: Double = 100.0
        const val MAX_AMOUNT: Double = 9_999_999.0
        const val DEFAULT_WARN_THRESHOLD_PERCENT: Int = 80
        const val MIN_WARN_THRESHOLD_PERCENT: Int = 50
        const val MAX_WARN_THRESHOLD_PERCENT: Int = 100
        const val WARN_THRESHOLD_STEP_PERCENT: Int = 5

        val DEFAULT: SpendLimitConfig = SpendLimitConfig(
            isEnabled = true,
            period = SpendPeriod.MONTHLY,
            dailyAmount = SpendPeriod.DAILY.defaultAmount,
            monthlyAmount = SpendPeriod.MONTHLY.defaultAmount,
            yearlyAmount = SpendPeriod.YEARLY.defaultAmount,
            isWarnThresholdEnabled = true,
            warnThresholdPercent = DEFAULT_WARN_THRESHOLD_PERCENT
        )

        fun isValidAmount(amount: Double): Boolean = amount in MIN_AMOUNT..MAX_AMOUNT
    }
}

/** Editable form state. The amount stays as typed text until it is saved, so partial input is allowed. */
internal data class SpendLimitDraft(
    val config: SpendLimitConfig,
    val amountText: String
) {
    fun selectPeriod(targetPeriod: SpendPeriod): SpendLimitDraft = copy(
        config = config.copy(period = targetPeriod),
        amountText = config.amountFor(targetPeriod).toAmountText()
    )

    fun withAmountText(text: String): SpendLimitDraft = copy(amountText = text)

    fun withEnabled(isEnabled: Boolean): SpendLimitDraft = copy(config = config.copy(isEnabled = isEnabled))

    fun withWarnThreshold(isWarnThresholdEnabled: Boolean): SpendLimitDraft =
        copy(config = config.copy(isWarnThresholdEnabled = isWarnThresholdEnabled))

    fun withWarnThresholdPercent(percent: Int): SpendLimitDraft =
        copy(config = config.copy(warnThresholdPercent = percent.coerceIn(SpendLimitConfig.MIN_WARN_THRESHOLD_PERCENT, SpendLimitConfig.MAX_WARN_THRESHOLD_PERCENT)))

    fun parsedAmount(): Double? = amountText.toDoubleOrNull()?.takeIf(SpendLimitConfig::isValidAmount)

    /** A disabled limit can be saved without an amount; an enabled one needs a valid target. */
    fun isSaveable(): Boolean = !config.isEnabled || parsedAmount() != null

    fun toConfig(): SpendLimitConfig {
        val amount: Double = parsedAmount() ?: return config
        return config.withAmount(config.period, amount)
    }

    companion object {
        fun from(config: SpendLimitConfig): SpendLimitDraft =
            SpendLimitDraft(config, config.amountFor(config.period).toAmountText())
    }
}

internal fun Double.toAmountText(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()

/** How far spending has gone against one limit, for the once-per-period alert. Order matters: higher is worse. */
internal enum class SpendAlertLevel { NONE, WARNING, EXCEEDED }

internal fun spendAlertLevel(spent: Double, limit: Double, config: SpendLimitConfig): SpendAlertLevel {
    if (!config.isEnabled || limit <= 0.0) return SpendAlertLevel.NONE
    if (spent >= limit) return SpendAlertLevel.EXCEEDED
    val warnAt: Double = limit * config.warnThresholdPercent / PERCENT_OF_WHOLE
    return if (config.isWarnThresholdEnabled && spent >= warnAt) SpendAlertLevel.WARNING else SpendAlertLevel.NONE
}

private const val PERCENT_OF_WHOLE: Double = 100.0
