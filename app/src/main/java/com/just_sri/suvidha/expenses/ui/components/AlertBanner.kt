package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.runtime.key
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.notification.AlertStore
import com.just_sri.suvidha.expenses.notification.AppAlert
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import kotlinx.coroutines.delay

private const val BANNER_MILLIS: Long = 4_200L
private const val FRESH_MILLIS: Long = 60_000L
private const val TITLE_ONLY_LINES: Int = 3
private val BANNER_SHAPE: RoundedCornerShape = RoundedCornerShape(20.dp)

/** Drops in over the page when a new alert arrives, then leaves by itself. Tapping it opens what it is about. */
@Composable
internal fun AlertBanner(modifier: Modifier = Modifier, onOpen: (AppAlert) -> Unit) {
    val context: Context = LocalContext.current
    val alerts: List<AppAlert> by remember { AlertStore.alerts(context) }.collectAsState()
    var seenId: Long by rememberSaveable { mutableLongStateOf(alerts.firstOrNull()?.id ?: 0L) }
    val alert: AppAlert = alerts.firstOrNull()?.takeIf { it.id > seenId && !it.isRead && System.currentTimeMillis() - it.atMillis < FRESH_MILLIS } ?: return
    LaunchedEffect(alert.id) {
        delay(BANNER_MILLIS)
        seenId = alert.id
    }
    key(alert.id) {
        BannerCard(alert, modifier.dropIn(), onClose = { seenId = alert.id }) {
            seenId = alert.id
            AlertStore.markRead(context, alert.id)
            onOpen(alert)
        }
    }
}

@Composable
private fun BannerCard(alert: AppAlert, modifier: Modifier, onClose: () -> Unit, onClick: () -> Unit) {
    NoticeCard(alert.title, alert.detail, { AlertTile(alert) }, onClose, modifier, onClick)
}

/** The one card that drops in from the top: a tile, what happened, "now" and a close button. */
@Composable
internal fun NoticeCard(title: String, detail: String?, tile: @Composable () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Surface(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
        shape = BANNER_SHAPE, color = CardSurface, border = BorderStroke(1.dp, BorderLight),
    ) {
        Row(Modifier.clickable(enabled = onClick != null) { onClick?.invoke() }.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            tile()
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = if (detail == null) TITLE_ONLY_LINES else 1, overflow = TextOverflow.Ellipsis)
                if (detail != null) Text(detail, color = Muted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("now", Modifier.align(Alignment.Top), color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            IconButton(onClose, Modifier.size(48.dp)) { Icon(Icons.Outlined.Close, "Dismiss notification", tint = Muted) }
        }
    }
}
