package com.just_sri.suvidha.expenses.backup

import android.content.Context
import android.content.SharedPreferences

/** Remembers when the last encrypted backup finished, for both manual and automatic backups. */
internal object BackupStatusStore {
    private const val PREFERENCES_NAME: String = "expense_settings"
    private const val LAST_COMPLETED_KEY: String = "backup_last_completed_millis"
    private const val NO_BACKUP_MILLIS: Long = -1L
    private const val FINGERPRINT_KEY: String = "backup_auto_fingerprint"

    fun lastCompletedMillis(context: Context): Long? =
        preferences(context).getLong(LAST_COMPLETED_KEY, NO_BACKUP_MILLIS).takeIf { it != NO_BACKUP_MILLIS }

    fun recordCompleted(context: Context, timestampMillis: Long) {
        preferences(context).edit().putLong(LAST_COMPLETED_KEY, timestampMillis).apply()
    }

    fun recorder(context: Context): BackupTimeRecorder = BackupTimeRecorder { recordCompleted(context, it) }

    fun clear(context: Context) {
        preferences(context).edit().remove(LAST_COMPLETED_KEY).remove(FINGERPRINT_KEY).apply()
    }

    /** Fingerprint of the last scheduled backup written to [destination]; null when another folder or none. */
    fun lastFingerprint(context: Context, destination: String): String? =
        preferences(context).getString(FINGERPRINT_KEY, null)?.takeIf { it.startsWith("$destination|") }?.substringAfter("$destination|")

    fun recordFingerprint(context: Context, destination: String, fingerprint: String) {
        preferences(context).edit().putString(FINGERPRINT_KEY, "$destination|$fingerprint").apply()
    }

    /** Forces the next scheduled backup to write, e.g. after the passphrase changed or a manual backup replaced the file. */
    fun clearFingerprint(context: Context) {
        preferences(context).edit().remove(FINGERPRINT_KEY).apply()
    }

    private fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
}
