package com.just_sri.suvidha.expenses.backup

import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val INPUT_NOW_MILLIS: Long = 1_762_300_000_000L

class VerifiedBackupWriterTest {
    private class FakeDestination(
        private val failure: Exception? = null,
        private val readBackOverride: ((ByteArray) -> ByteArray?)? = null,
    ) : BackupDestination {
        var stored: ByteArray? = null
        var isCommitted: Boolean = false

        override fun write(bytes: ByteArray) {
            failure?.let { throw it }
            stored = bytes.copyOf()
        }

        override fun readBack(limit: Int): ByteArray? {
            val saved: ByteArray = stored ?: return null
            val override: ((ByteArray) -> ByteArray?) = readBackOverride ?: { it.copyOf(minOf(it.size, limit)) }
            return override(saved)
        }

        override fun commit() {
            isCommitted = true
        }
    }

    private class FakeRecorder : BackupTimeRecorder {
        var recordedMillis: Long? = null

        override fun record(timestampMillis: Long) {
            recordedMillis = timestampMillis
        }
    }

    private fun createWriter(recorder: FakeRecorder): VerifiedBackupWriter =
        VerifiedBackupWriter(recorder) { INPUT_NOW_MILLIS }

    @Test
    fun successfulBackupRecordsTimeAfterWriteAndCommit() {
        val mockRecorder: FakeRecorder = FakeRecorder()
        val mockDestination: FakeDestination = FakeDestination()
        val inputBytes: ByteArray = byteArrayOf(1, 2, 3, 4)
        createWriter(mockRecorder).save(mockDestination, inputBytes)
        assertArrayEquals(inputBytes, mockDestination.stored)
        assertTrue(mockDestination.isCommitted)
        assertEquals(INPUT_NOW_MILLIS, mockRecorder.recordedMillis)
    }

    @Test
    fun failedWriteLeavesTimeUnchanged() {
        val mockRecorder: FakeRecorder = FakeRecorder()
        val mockDestination: FakeDestination = FakeDestination(failure = IOException("disk full"))
        val actualFailure: IOException = assertThrows(IOException::class.java) {
            createWriter(mockRecorder).save(mockDestination, byteArrayOf(1, 2, 3))
        }
        assertEquals("disk full", actualFailure.message)
        assertFalse(mockDestination.isCommitted)
        assertNull(mockRecorder.recordedMillis)
    }

    @Test
    fun unreadableDestinationLeavesTimeUnchanged() {
        val mockRecorder: FakeRecorder = FakeRecorder()
        val mockDestination: FakeDestination = FakeDestination(readBackOverride = { null })
        assertThrows(IllegalStateException::class.java) {
            createWriter(mockRecorder).save(mockDestination, byteArrayOf(1, 2, 3))
        }
        assertFalse(mockDestination.isCommitted)
        assertNull(mockRecorder.recordedMillis)
    }

    @Test
    fun truncatedCopyLeavesTimeUnchanged() {
        val mockRecorder: FakeRecorder = FakeRecorder()
        val mockDestination: FakeDestination = FakeDestination(readBackOverride = { it.copyOf(it.size - 1) })
        assertThrows(IllegalStateException::class.java) {
            createWriter(mockRecorder).save(mockDestination, byteArrayOf(1, 2, 3))
        }
        assertFalse(mockDestination.isCommitted)
        assertNull(mockRecorder.recordedMillis)
    }

    @Test
    fun failedCommitLeavesTimeUnchanged() {
        val mockRecorder: FakeRecorder = FakeRecorder()
        val mockDestination: BackupDestination = object : BackupDestination {
            private var stored: ByteArray = ByteArray(0)
            override fun write(bytes: ByteArray) { stored = bytes.copyOf() }
            override fun readBack(limit: Int): ByteArray = stored.copyOf()
            override fun commit() { throw IOException("rename failed") }
        }
        assertThrows(IOException::class.java) {
            createWriter(mockRecorder).save(mockDestination, byteArrayOf(9, 8, 7))
        }
        assertNull(mockRecorder.recordedMillis)
    }
}
