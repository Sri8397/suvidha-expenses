package com.just_sri.suvidha.expenses.backup

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.sync.PeerSplitService
import kotlinx.coroutines.CancellationException

internal class AutoBackupWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val destination: String = AutoBackupScheduler.savedDestination(applicationContext) ?: return Result.failure()
        return try {
            val key: EncryptedBackup.DerivedKey = AutoBackupPassphraseStore(applicationContext).loadOrCreateKey() ?: return Result.failure()
            try { backUpIfChanged(destination, key) } finally { key.wipe() }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (denied: SecurityException) {
            Result.failure()
        } catch (failure: Exception) {
            Result.retry()
        }
    }

    /** Writes only when the contents changed since the last scheduled backup and that backup file is still there. */
    private suspend fun backUpIfChanged(destination: String, key: EncryptedBackup.DerivedKey) {
        val folder: Uri = Uri.parse(destination)
        val previous: String? = BackupStatusStore.lastFingerprint(applicationContext, destination)?.takeIf { hasBackupInFolder(applicationContext, folder) }
        val database = ExpenseDatabase.get(applicationContext)
        val exported: ExportedBackup = BackupService(applicationContext, database, PeerSplitService(applicationContext, database)).exportIfChanged(key, previous) ?: return
        try { writeBackupToFolder(applicationContext, folder, exported.bytes) } finally { exported.bytes.fill(0) }
        BackupStatusStore.recordFingerprint(applicationContext, destination, exported.fingerprint)
    }
}
