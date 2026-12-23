package com.just_sri.suvidha.expenses.backup

import android.content.Context
import com.just_sri.suvidha.expenses.identity.UsernameService

internal class BackupProfileStore(context: Context, private val usernames: UsernameService) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun capture(): BackupProfile = BackupProfile(
        name = prefs.getString(NAME_KEY, null).orEmpty(),
        username = usernames.current(),
        usernameClaimedAtSeconds = usernames.claimedAtSeconds(),
        currency = prefs.getString(CURRENCY_KEY, null)?.ifBlank { null } ?: DEFAULT_CURRENCY,
        timezoneId = prefs.getString(TIMEZONE_KEY, null)?.ifBlank { null } ?: DEFAULT_TIMEZONE,
        categories = prefs.getString(CATEGORIES_KEY, null)?.split("|")?.filter { it.isNotBlank() }.orEmpty(),
    )

    fun apply(profile: BackupProfile) {
        val editor = prefs.edit()
            .putString(NAME_KEY, profile.name)
            .putString(CURRENCY_KEY, profile.currency)
            .putString(TIMEZONE_KEY, profile.timezoneId)
        if (profile.categories.isEmpty()) editor.remove(CATEGORIES_KEY) else editor.putString(CATEGORIES_KEY, profile.categories.joinToString("|"))
        editor.apply()
        profile.username?.let { usernames.restore(it, profile.usernameClaimedAtSeconds) }
    }

    private companion object {
        const val PREFERENCES_NAME = "expense_settings"
        const val NAME_KEY = "profile_name"
        const val CURRENCY_KEY = "currency"
        const val TIMEZONE_KEY = "timezone_id"
        const val CATEGORIES_KEY = "categories"
        const val DEFAULT_CURRENCY = "₹"
        const val DEFAULT_TIMEZONE = "AUTO"
    }
}
