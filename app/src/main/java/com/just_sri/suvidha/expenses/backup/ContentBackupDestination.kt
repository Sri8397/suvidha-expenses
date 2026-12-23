package com.just_sri.suvidha.expenses.backup

import android.content.ContentResolver
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val TRUNCATE_WRITE_MODE: String = "wt"
private const val READ_BUFFER_BYTES: Int = 8192
private const val END_OF_STREAM: Int = -1

/** A single document reached through the Storage Access Framework. [onCommit] runs after it is verified. */
internal class ContentBackupDestination(
    private val resolver: ContentResolver,
    private val uri: Uri,
    private val onCommit: () -> Unit = {},
) : BackupDestination {
    override fun write(bytes: ByteArray) {
        resolver.openOutputStream(uri, TRUNCATE_WRITE_MODE)?.use { it.write(bytes) } ?: error("Could not open the destination.")
    }

    override fun readBack(limit: Int): ByteArray? = resolver.openInputStream(uri)?.use { readUpTo(it, limit) }

    override fun commit() {
        onCommit()
    }
}

private fun readUpTo(input: InputStream, limit: Int): ByteArray {
    val output: ByteArrayOutputStream = ByteArrayOutputStream()
    val buffer: ByteArray = ByteArray(READ_BUFFER_BYTES)
    generateSequence { input.read(buffer, 0, minOf(buffer.size, limit - output.size())) }
        .takeWhile { it != END_OF_STREAM && output.size() < limit }
        .forEach { output.write(buffer, 0, it) }
    buffer.fill(0)
    return output.toByteArray()
}
