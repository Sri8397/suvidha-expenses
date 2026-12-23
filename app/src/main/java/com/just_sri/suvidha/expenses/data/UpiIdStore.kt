package com.just_sri.suvidha.expenses.data

import android.content.SharedPreferences

/** Friends' UPI IDs, kept only on this device. They are never sent to relays or to the friend. */
internal class UpiIdStore(private val prefs: SharedPreferences) {
    fun load(friendId: String): String? = prefs.getString(key(friendId), null)?.takeIf { it.isNotBlank() }

    fun save(friendId: String, upiId: String) {
        prefs.edit().putString(key(friendId), upiId.trim()).apply()
    }

    private fun key(friendId: String): String = "$KEY_PREFIX$friendId"

    companion object {
        private const val KEY_PREFIX: String = "friend_upi_id_"
    }
}
