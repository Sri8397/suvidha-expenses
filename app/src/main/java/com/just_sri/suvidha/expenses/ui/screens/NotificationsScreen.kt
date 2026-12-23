package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.components.ColorTile
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import com.just_sri.suvidha.expenses.ui.components.AlertTile
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.notification.AlertChannel
import com.just_sri.suvidha.expenses.notification.AlertStore
import com.just_sri.suvidha.expenses.notification.AppAlert
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.AlertScene
import com.just_sri.suvidha.expenses.ui.components.AppSwitch
import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.LocalZoneId

private val UNREAD_DOT_SIZE = 10.dp

/** Everything this device has alerted you about, and which alerts you want. */
@Composable
internal fun NotificationsScreen(model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val context: Context = LocalContext.current
    val alerts: List<AppAlert> by remember { AlertStore.alerts(context) }.collectAsState()
    val unread: Int = alerts.count { !it.isRead }
    PageColumn {
        PageHeader("Notifications", back)
        PageList {
            item { AlertHero(unread, alerts.size) }
            if (unread > 0) item { SecondaryButton("Mark all read", { AlertStore.markRead(context) }, icon = Icons.Outlined.Check) }
            item { SectionHeading("Recent alerts") }
            item {
                if (alerts.isEmpty()) HelpText("No notifications yet.")
                else Panel { alerts.forEach { alert: AppAlert -> AlertRow(alert) { AlertStore.markRead(context, alert.id); navigate(alertRoute(alert.destination)) } } }
            }
            item { SectionHeading("Channels") }
            item { Panel {
                ChannelRow(AlertChannel.TRANSACTIONS, Icons.Outlined.ReceiptLong, LocalSuvidhaColors.current.palette.secondary.light, "Transactions", "New transactions, expenses and splits")
                ChannelRow(AlertChannel.MESSAGES, Icons.Outlined.ChatBubbleOutline, LocalSuvidhaColors.current.palette.accent.base, "Chat messages", "Messages from friends and shared groups")
            } }
            item { SectionHeading("Spend limit alert") }
            item { LimitWarning(model) }
        }
    }
}

/** Where a tapped alert leads; the destinations are the ones the system notification already carries. */
internal fun alertRoute(destination: String): String = when {
    destination.startsWith("friend-chat/") -> destination
    destination == "groups" || destination == "friends" -> "chats"
    destination == "expenses" -> "month"
    else -> "home"
}

@Composable
private fun AlertHero(unread: Int, total: Int) {
    InkHeroCard { hero: InkHeroColors ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (unread > 0) "Unread alerts" else "All caught up", Modifier.weight(1f), color = hero.muted, fontSize = 14.sp)
            InkHeroChip(if (unread > 0) "$unread new" else "Quiet", hero)
        }
        Text("$unread", color = hero.text, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        Text(if (total == 1) "1 total alert" else "$total total alerts", color = hero.muted, fontSize = 13.sp)
        AlertScene(hero, unread)
    }
}

@Composable
private fun AlertRow(alert: AppAlert, onClick: () -> Unit) {
    val dot = LocalSuvidhaColors.current.palette.accent.base
    LedgerRow(
        alert.title, "${alert.detail} · ${alertDate(alert.atMillis)}", leading = { AlertTile(alert) }, onClick = onClick, divider = true,
        trailing = {
            if (alert.isRead) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted)
            else Box(Modifier.size(UNREAD_DOT_SIZE).background(dot, CircleShape).semantics { contentDescription = "Unread" })
        },
    )
}

@Composable
private fun alertDate(atMillis: Long): String =
    java.time.format.DateTimeFormatter.ofPattern("d MMM").withZone(LocalZoneId.current).format(java.time.Instant.ofEpochMilli(atMillis))

@Composable
private fun ChannelRow(channel: AlertChannel, icon: ImageVector, fill: Color, title: String, detail: String) {
    val context: Context = LocalContext.current
    var isOn: Boolean by remember { mutableStateOf(AlertStore.isEnabled(context, channel)) }
    val change: (Boolean) -> Unit = { AlertStore.setEnabled(context, channel, it); isOn = it }
    LedgerRow(title, detail, leading = { ColorTile(icon, fill) }, onClick = { change(!isOn) }, divider = true, trailing = { AppSwitch(isOn, change) })
}

@Composable
private fun LimitWarning(model: AppViewModel) {
    val limit: SpendLimitConfig = model.spendLimit
    val change: (Boolean) -> Unit = { model.updateSpendLimit(limit.copy(isWarnThresholdEnabled = it)) }
    Panel {
        LedgerRow("Warn at ${limit.warnThresholdPercent}% of limit", if (limit.isEnabled) "Alert before you pass the limit" else "Set a monthly limit to use this",
            leading = { ColorTile(Icons.Outlined.Notifications, LocalSuvidhaColors.current.palette.confirm.light) },
            onClick = { change(!limit.isWarnThresholdEnabled) }, trailing = { AppSwitch(limit.isWarnThresholdEnabled, change) })
    }
}
