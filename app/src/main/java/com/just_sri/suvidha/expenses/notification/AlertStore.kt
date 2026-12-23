package com.just_sri.suvidha.expenses.notification

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** What an alert is about. Each one can be switched off on the Notifications page. */
internal enum class AlertChannel { TRANSACTIONS, MESSAGES }

/** What the alert's icon shows. */
internal enum class AlertMark { SPLIT, ENTRY, INCOME, SETTLED, LIMIT, MESSAGE }

internal data class AppAlert(
    val id: Long,
    val channel: AlertChannel,
    val title: String,
    val detail: String,
    val destination: String,
    val atMillis: Long,
    val isRead: Boolean = false,
    val mark: AlertMark = AlertMark.SPLIT,
    /** The category of an [AlertMark.ENTRY], which picks its icon and colour. */
    val category: String = "",
)

private const val PREFS_NAME: String = "suvidha_alerts"
private const val ALERTS_KEY: String = "alerts"
private const val MUTED_PREFIX: String = "muted_"
internal const val MAX_ALERTS: Int = 50

/** Newest first, keeping at most [MAX_ALERTS]. */
internal fun addAlert(alerts: List<AppAlert>, alert: AppAlert): List<AppAlert> = (listOf(alert) + alerts).take(MAX_ALERTS)

/** Marks the alert with [id] as read, or every alert when [id] is null. */
internal fun readAlerts(alerts: List<AppAlert>, id: Long? = null): List<AppAlert> =
    alerts.map { if (id == null || it.id == id) it.copy(isRead = true) else it }

/** The alerts this device has raised, kept in app-private storage so the Notifications page can list them. */
internal object AlertStore {
    private val state: MutableStateFlow<List<AppAlert>> = MutableStateFlow(emptyList())
    private var isLoaded: Boolean = false
    /** While the app is on screen it shows its own banner, so no system notification is posted as well. */
    @Volatile var isAppVisible: Boolean = false

    @Synchronized
    fun alerts(context: Context): StateFlow<List<AppAlert>> {
        if (!isLoaded) state.value = decode(prefs(context).getString(ALERTS_KEY, null))
        isLoaded = true
        return state
    }

    @Synchronized
    fun record(context: Context, channel: AlertChannel, title: String, detail: String, destination: String, mark: AlertMark = AlertMark.SPLIT, category: String = "") {
        val now: Long = System.currentTimeMillis()
        val alerts: List<AppAlert> = alerts(context).value
        val id: Long = maxOf(now, (alerts.maxOfOrNull { it.id } ?: 0L) + 1L)
        save(context, addAlert(alerts, AppAlert(id, channel, title, detail, destination, now, mark = mark, category = category)))
    }

    @Synchronized
    fun markRead(context: Context, id: Long? = null) = save(context, readAlerts(alerts(context).value, id))

    fun isEnabled(context: Context, channel: AlertChannel): Boolean = !prefs(context).getBoolean(MUTED_PREFIX + channel.name, false)

    fun setEnabled(context: Context, channel: AlertChannel, isEnabled: Boolean) {
        prefs(context).edit().putBoolean(MUTED_PREFIX + channel.name, !isEnabled).apply()
    }

    @Synchronized
    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
        state.value = emptyList()
    }

    private fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun save(context: Context, alerts: List<AppAlert>) {
        state.value = alerts
        prefs(context).edit().putString(ALERTS_KEY, encode(alerts)).apply()
    }

    private fun encode(alerts: List<AppAlert>): String = JSONArray(alerts.map { alert: AppAlert ->
        JSONObject().put("id", alert.id).put("channel", alert.channel.name).put("title", alert.title).put("detail", alert.detail)
            .put("destination", alert.destination).put("at", alert.atMillis).put("read", alert.isRead).put("mark", alert.mark.name).put("category", alert.category)
    }).toString()

    private fun decode(json: String?): List<AppAlert> = runCatching {
        val items = JSONArray(json ?: "[]")
        List(items.length()) { index: Int ->
            val item: JSONObject = items.getJSONObject(index)
            AppAlert(item.getLong("id"), AlertChannel.valueOf(item.getString("channel")), item.getString("title"), item.getString("detail"),
                item.getString("destination"), item.getLong("at"), item.getBoolean("read"),
                AlertMark.valueOf(item.optString("mark", AlertMark.SPLIT.name)), item.optString("category"))
        }
    }.getOrDefault(emptyList())
}
