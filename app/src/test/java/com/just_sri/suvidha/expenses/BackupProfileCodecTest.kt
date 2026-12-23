package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.backup.AppBackupSnapshot
import com.just_sri.suvidha.expenses.backup.BackupFormatException
import com.just_sri.suvidha.expenses.backup.BackupJsonCodec
import com.just_sri.suvidha.expenses.backup.BackupProfile
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupProfileCodecTest {
    private val inputProfile = BackupProfile(
        name = "Asha Rao",
        username = "asha_rao",
        usernameClaimedAtSeconds = 1_700_000_000L,
        currency = "₹",
        timezoneId = "Asia/Kolkata",
        categories = listOf("Food", "Travel", "Other"),
    )

    private fun snapshotWith(profile: BackupProfile?): AppBackupSnapshot = AppBackupSnapshot(
        createdAtMillis = 1L,
        expenses = emptyList(),
        friends = emptyList(),
        splits = emptyList(),
        groups = emptyList(),
        members = emptyList(),
        events = emptyList(),
        profile = profile,
    )

    @Test
    fun profileRoundTripsThroughEncodeAndDecode() {
        val inputSnapshot = snapshotWith(inputProfile)

        val actualSnapshot = BackupJsonCodec.decode(BackupJsonCodec.encode(inputSnapshot))

        assertEquals(inputProfile, actualSnapshot.profile)
    }

    @Test
    fun snapshotWithoutProfileDecodesWithNullProfile() {
        val inputSnapshot = snapshotWith(null)

        val actualSnapshot = BackupJsonCodec.decode(BackupJsonCodec.encode(inputSnapshot))

        assertNull(actualSnapshot.profile)
    }

    @Test
    fun versionFourBackupWithoutProfileStillDecodes() {
        val inputJson = JSONObject(String(BackupJsonCodec.encode(snapshotWith(inputProfile)), Charsets.UTF_8))
        inputJson.put("formatVersion", 4).remove("profile")

        val actualSnapshot = BackupJsonCodec.decode(inputJson.toString().toByteArray(Charsets.UTF_8))

        assertNull(actualSnapshot.profile)
    }

    @Test
    fun usernameWithoutClaimTimeRoundTripsAsNull() {
        val inputSnapshot = snapshotWith(inputProfile.copy(usernameClaimedAtSeconds = null))

        val actualSnapshot = BackupJsonCodec.decode(BackupJsonCodec.encode(inputSnapshot))

        assertNull(actualSnapshot.profile?.usernameClaimedAtSeconds)
    }

    @Test
    fun invalidUsernameIsRejected() {
        val inputSnapshot = snapshotWith(inputProfile.copy(username = "no spaces!"))

        assertThrows(BackupFormatException::class.java) { BackupJsonCodec.encode(inputSnapshot) }
    }

    @Test
    fun categoryContainingSeparatorIsRejected() {
        val inputSnapshot = snapshotWith(inputProfile.copy(categories = listOf("Food|Drink")))

        assertThrows(BackupFormatException::class.java) { BackupJsonCodec.encode(inputSnapshot) }
    }

    @Test
    fun blankCurrencyIsRejected() {
        val inputSnapshot = snapshotWith(inputProfile.copy(currency = " "))

        assertThrows(BackupFormatException::class.java) { BackupJsonCodec.encode(inputSnapshot) }
    }

    @Test
    fun oversizedNameIsRejected() {
        val inputSnapshot = snapshotWith(inputProfile.copy(name = "x".repeat(101)))

        assertThrows(BackupFormatException::class.java) { BackupJsonCodec.encode(inputSnapshot) }
    }
}
