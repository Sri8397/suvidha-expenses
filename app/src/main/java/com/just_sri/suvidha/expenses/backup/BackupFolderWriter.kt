package com.just_sri.suvidha.expenses.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal const val BACKUP_MIME_TYPE: String = "application/octet-stream"
internal const val BACKUP_FILE_NAME: String = "suvidha-backup.suvb"
private const val PARTIAL_PREFIX: String = "suvidha-backup-"
private const val PARTIAL_SUFFIX: String = ".partial"
private val folderWriteLock: Mutex = Mutex()

/**
 * Replaces the single backup in [folder] with [bytes]. The new copy is written to a uniquely named temp file
 * first and read back to verify it, then swapped in for the old backup. The last-backup time is recorded only
 * after the swap succeeds. Writes are serialized so the scheduled and manual paths never
 * race on the same names.
 */
internal suspend fun writeBackupToFolder(context: Context, folder: Uri, bytes: ByteArray): Unit = withContext(Dispatchers.IO) {
    folderWriteLock.withLock {
        val resolver: ContentResolver = context.contentResolver
        val parent: Uri = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val partialName: String = "$PARTIAL_PREFIX${System.currentTimeMillis()}$PARTIAL_SUFFIX"
        val partial: Uri = DocumentsContract.createDocument(resolver, parent, BACKUP_MIME_TYPE, partialName)
            ?: error("Could not create the backup file in this folder.")
        val destination: BackupDestination = ContentBackupDestination(resolver, partial) { replaceBackup(resolver, folder, partial) }
        try {
            VerifiedBackupWriter(BackupStatusStore.recorder(context)).save(destination, bytes)
        } catch (failure: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, partial) }
            throw failure
        }
    }
}

/** True when [folder] still holds the backup file (the user may have deleted or moved it). */
internal fun hasBackupInFolder(context: Context, folder: Uri): Boolean =
    runCatching { findChildDocument(context.contentResolver, folder, BACKUP_FILE_NAME) != null }.getOrDefault(false)

private fun replaceBackup(resolver: ContentResolver, folder: Uri, partial: Uri) {
    findChildDocument(resolver, folder, BACKUP_FILE_NAME)?.let { DocumentsContract.deleteDocument(resolver, it) }
    DocumentsContract.renameDocument(resolver, partial, BACKUP_FILE_NAME) ?: error("Could not finish the backup in this folder.")
}

private fun findChildDocument(resolver: ContentResolver, folder: Uri, displayName: String): Uri? {
    val childrenUri: Uri = DocumentsContract.buildChildDocumentsUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
    val projection: Array<String> = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
    val documentId: String? = resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        generateSequence { if (cursor.moveToNext()) cursor else null }
            .firstOrNull { it.getString(1) == displayName }
            ?.getString(0)
    }
    return documentId?.let { DocumentsContract.buildDocumentUriUsingTree(folder, it) }
}
