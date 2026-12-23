package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted

private val CHAT_HEADER_HEIGHT: Dp = 64.dp
private val CHAT_BUTTON_SIZE: Dp = 48.dp
private val CHAT_BUTTON_INSET: Dp = 12.dp
private val CHAT_AVATAR_SIZE: Dp = 40.dp
private val BALANCE_STRIP_HEIGHT: Dp = 48.dp
private val BALANCE_PILL_HEIGHT: Dp = 40.dp
private val BALANCE_DOT_SIZE: Dp = 8.dp

/** The top of a friend or group chat. Tapping the name opens [onOpen]: the friend's profile or the group's settings. */
@Composable
internal fun ChatHeader(name: String, detail: String, photo: ImageBitmap? = null, onBack: () -> Unit, onOpen: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = CHAT_HEADER_HEIGHT).padding(horizontal = PAGE_MARGIN), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onBack, Modifier.size(CHAT_BUTTON_SIZE).offset(x = -CHAT_BUTTON_INSET)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(24.dp), tint = Ink)
        }
        Row(Modifier.weight(1f).clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(name, modifier = Modifier.size(CHAT_AVATAR_SIZE), photo = photo)
            Column(Modifier.weight(1f)) {
                Text(name, color = Ink, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, color = Muted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        action()
    }
}

/** What is open in this chat, under its header. [amount] is null when everything is settled. Tapping opens [onClick]; [onSettle], when given, takes the pill at the end. */
@Composable
internal fun BalanceStrip(label: String, amount: String?, isOwedToYou: Boolean, action: String, onClick: () -> Unit, onSettle: (() -> Unit)? = null) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val tone: Color = if (amount == null || isOwedToYou) colors.confirm else colors.danger
    Row(Modifier.padding(start = PAGE_MARGIN, end = PAGE_MARGIN, bottom = 8.dp).fillMaxWidth().clip(CircleShape).background(colors.surfaceMuted)
        .clickable(onClickLabel = action, onClick = onClick).heightIn(min = BALANCE_STRIP_HEIGHT).padding(start = 16.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(BALANCE_DOT_SIZE).background(tone, CircleShape))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f, fill = false), color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (amount != null) Text(amount, color = tone, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Surface(onClick = onSettle ?: onClick, shape = CircleShape, color = colors.cardSurface, border = BorderStroke(1.dp, colors.borderLight)) {
            Row(Modifier.heightIn(min = BALANCE_PILL_HEIGHT).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onSettle != null) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp), tint = Ink)
                Text(if (onSettle != null) "Settle" else action, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}
