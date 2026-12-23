package com.just_sri.suvidha.expenses.backup

internal enum class BackupFrequency(val label: String, val intervalDays: Long) {
    DAILY("Daily", 1L),
    WEEKLY("Weekly", 7L),
    MONTHLY("Monthly", 30L);

    companion object {
        private val DEFAULT_FREQUENCY: BackupFrequency = WEEKLY

        fun from(value: String?): BackupFrequency = values().find { it.name == value } ?: DEFAULT_FREQUENCY
    }
}
