package com.just_sri.suvidha.expenses.backup

private const val VERIFY_FAILED_MESSAGE: String = "The backup could not be verified at its destination. Try again."
private const val READ_BACK_EXTRA_BYTES: Int = 1

/** A place an encrypted backup is written to. Every call may block and throws on failure. */
internal interface BackupDestination {
    fun write(bytes: ByteArray)
    /** Reads the saved copy back, at most [limit] bytes, or null when it cannot be opened. */
    fun readBack(limit: Int): ByteArray?
    fun commit() {}
}

internal fun interface BackupTimeRecorder {
    fun record(timestampMillis: Long)
}

/**
 * Writes a backup, reads it back to confirm the destination holds exactly those bytes, commits it, and only then
 * records the completion time. Any failure leaves the previous time unchanged.
 */
internal class VerifiedBackupWriter(
    private val recorder: BackupTimeRecorder,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) {
    fun save(destination: BackupDestination, bytes: ByteArray) {
        destination.write(bytes)
        verifySaved(destination, bytes)
        destination.commit()
        recorder.record(currentTimeMillis())
    }

    private fun verifySaved(destination: BackupDestination, expected: ByteArray) {
        val saved: ByteArray = destination.readBack(expected.size + READ_BACK_EXTRA_BYTES) ?: error(VERIFY_FAILED_MESSAGE)
        val isIdentical: Boolean = saved.contentEquals(expected)
        saved.fill(0)
        check(isIdentical) { VERIFY_FAILED_MESSAGE }
    }
}
