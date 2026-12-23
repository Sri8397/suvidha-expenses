package com.just_sri.suvidha.expenses.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object SyncNotificationHelper {
    const val CHANNEL_ID = "peersplit_sync_channel"
    private const val CHANNEL_NAME = "Shared Groups Sync"

    const val BACKUP_CHANNEL_ID = "suvidha_backup_channel"
    private const val BACKUP_CHANNEL_NAME = "Backup & Recovery"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val syncChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Status updates and reports for shared group sync"
            }
            val backupChannel = NotificationChannel(
                BACKUP_CHANNEL_ID,
                BACKUP_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Status updates for encrypted backup and restore"
            }
            notificationManager.createNotificationChannel(syncChannel)
            notificationManager.createNotificationChannel(backupChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }
}
