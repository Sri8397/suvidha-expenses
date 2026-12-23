package com.just_sri.suvidha.expenses.backup

import com.just_sri.suvidha.expenses.data.Expense
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class IncrementalBackupTest {
    private val inputPassphrase: String = "a sufficiently long phrase"

    private fun snapshot(createdAtMillis: Long, expenses: List<Expense>): AppBackupSnapshot =
        AppBackupSnapshot(createdAtMillis, expenses, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

    @Test
    fun cachedKeyBackupOpensWithThePassphrase() {
        val inputPlain: ByteArray = "scheduled backup".toByteArray()
        val inputKey: EncryptedBackup.DerivedKey = EncryptedBackup.deriveKey(inputPassphrase.toCharArray())
        val actualFile: ByteArray = EncryptedBackup.encryptWithKey(inputPlain, inputKey)
        assertArrayEquals(inputPlain, EncryptedBackup.decrypt(actualFile, inputPassphrase.toCharArray()))
    }

    @Test
    fun reusedKeyStillGetsAFreshNonce() {
        val inputKey: EncryptedBackup.DerivedKey = EncryptedBackup.deriveKey(inputPassphrase.toCharArray())
        val actualFirst: ByteArray = EncryptedBackup.encryptWithKey(byteArrayOf(1, 2, 3), inputKey)
        val actualSecond: ByteArray = EncryptedBackup.encryptWithKey(byteArrayOf(1, 2, 3), inputKey)
        assertFalse(actualFirst.contentEquals(actualSecond))
    }

    @Test
    fun fingerprintIgnoresBackupTime() {
        val inputExpenses: List<Expense> = listOf(Expense("e1", "Food", 120.0, "Lunch", 1L))
        val actualFirst: String = BackupFingerprint.of(snapshot(1_000L, inputExpenses))
        val actualSecond: String = BackupFingerprint.of(snapshot(9_000L, inputExpenses))
        assertEquals(actualFirst, actualSecond)
    }

    @Test
    fun fingerprintChangesWhenDataChanges() {
        val inputBefore: AppBackupSnapshot = snapshot(1_000L, listOf(Expense("e1", "Food", 120.0, "Lunch", 1L)))
        val inputAfter: AppBackupSnapshot = snapshot(1_000L, listOf(Expense("e1", "Food", 150.0, "Lunch", 1L)))
        assertNotEquals(BackupFingerprint.of(inputBefore), BackupFingerprint.of(inputAfter))
    }
}
