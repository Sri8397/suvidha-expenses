package com.just_sri.suvidha.expenses.util

import android.content.Context
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import com.just_sri.suvidha.expenses.domain.InviteLink

/** Reads an invite carried through the Play Store install, once per install. */
internal object InstallReferrerReader {
    private const val PREFS = "expense_settings"
    private const val CHECKED_KEY = "install_referrer_checked"

    fun readOnce(context: Context, onInvite: (InviteLink.Invite) -> Unit) {
        val app: Context = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(CHECKED_KEY, false)) return
        val client: InstallReferrerClient = try { InstallReferrerClient.newBuilder(app).build() } catch (_: Exception) { return }
        try {
            client.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(responseCode: Int) {
                    try {
                        when (responseCode) {
                            InstallReferrerClient.InstallReferrerResponse.OK -> {
                                prefs.edit().putBoolean(CHECKED_KEY, true).apply()
                                InviteLink.parse(client.installReferrer.installReferrer)?.let(onInvite)
                            }
                            InstallReferrerClient.InstallReferrerResponse.FEATURE_NOT_SUPPORTED ->
                                prefs.edit().putBoolean(CHECKED_KEY, true).apply()
                        }
                    } catch (_: Exception) {
                    } finally {
                        runCatching { client.endConnection() }
                    }
                }

                override fun onInstallReferrerServiceDisconnected() {}
            })
        } catch (_: Exception) {
        }
    }
}
