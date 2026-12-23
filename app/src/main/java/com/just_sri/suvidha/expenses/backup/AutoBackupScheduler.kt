package com.just_sri.suvidha.expenses.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

internal object AutoBackupScheduler {
    private const val WORK_NAME: String = "suvidha-auto-backup"
    private const val PREFERENCES_NAME: String = "expense_settings"
    private const val DESTINATION_KEY: String = "backup_destination_uri"
    private const val ENABLED_KEY: String = "backup_auto_enabled"
    private const val FREQUENCY_KEY: String = "backup_frequency"
    private val storageNotLow: Constraints = Constraints.Builder().setRequiresStorageNotLow(true).build()

    fun savedDestination(context: Context): String? =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).getString(DESTINATION_KEY, null)

    fun enable(context: Context, frequency: BackupFrequency) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<AutoBackupWorker>(frequency.intervalDays, TimeUnit.DAYS).setConstraints(storageNotLow).build(),
        )
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun clearSettings(context: Context) {
        disable(context)
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE).edit()
            .remove(ENABLED_KEY)
            .remove(FREQUENCY_KEY)
            .remove(DESTINATION_KEY)
            .apply()
    }
}
