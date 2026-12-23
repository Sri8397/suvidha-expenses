package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.domain.RecentTransaction
import com.just_sri.suvidha.expenses.domain.TransactionKind

/** The one filter that is on; the chips on the search page. */
internal enum class SearchFilter(val label: String) {
    ALL("All"), SPENDING("Spending"), INCOME("Income"), BILLS("Bills"), FRIENDS("Friends"), SETTINGS("Settings")
}

/** A settings page that search can open. [keywords] are other words people type for it. */
internal data class SettingHit(val title: String, val detail: String, val keywords: String, val route: String)

private val SETTING_HITS: List<SettingHit> = listOf(
    SettingHit("Spend limit", "Spending target and warning", "budget spend limit", "spend-limit"),
    SettingHit("Categories", "Spending and income categories", "food transport shopping bills", "categories"),
    SettingHit("Currency", "Money symbol", "inr rupee dollar money", "currency"),
    SettingHit("Color style", "Theme and dark mode", "theme colour pop marigold light night appearance", "theme"),
    SettingHit("Notifications", "Alerts and channels", "alerts bell messages warn", "notifications"),
    SettingHit("Backup", "Save or restore your data", "export restore local", "backup"),
    SettingHit("Advanced", "Invitations, photo, time zone, relays", "more settings invite photo", "advanced"),
    SettingHit("Time zone", "Dates and times", "clock date", "timezone"),
    SettingHit("Relay servers", "Used to sync with friends", "nostr sync network", "relays"),
    SettingHit("Archive", "Archived groups", "hidden old groups", "archived-groups"),
)

internal fun matchingSettings(query: String, filter: SearchFilter): List<SettingHit> {
    if (filter != SearchFilter.ALL && filter != SearchFilter.SETTINGS) return emptyList()
    return SETTING_HITS.filter { "${it.title} ${it.detail} ${it.keywords}".contains(query, ignoreCase = true) }
}

private fun isShown(kind: TransactionKind, filter: SearchFilter): Boolean = when (filter) {
    SearchFilter.ALL -> true
    SearchFilter.SPENDING -> kind == TransactionKind.SPEND
    SearchFilter.INCOME -> kind == TransactionKind.EARN
    SearchFilter.BILLS -> kind == TransactionKind.SPLIT
    SearchFilter.FRIENDS, SearchFilter.SETTINGS -> false
}

/** Entries whose name, details or amount contain [query]; every entry of the kind when nothing is typed. */
internal fun matchingTransactions(all: List<RecentTransaction>, query: String, filter: SearchFilter): List<RecentTransaction> =
    all.filter { isShown(it.kind, filter) && "${it.title} ${it.subtitle} ${it.amount}".contains(query, ignoreCase = true) }
