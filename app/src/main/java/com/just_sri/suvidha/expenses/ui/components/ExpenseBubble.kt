package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.ExpenseBubbleUiState
import com.just_sri.suvidha.expenses.ui.SummaryTone
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

internal const val CARD_WIDTH_FRACTION: Float = 0.86f
private const val CANCELLED_CONTENT_ALPHA: Float = 0.65f
private val CARD_MAX_WIDTH: Dp = 320.dp
private val CARD_RADIUS: Dp = 20.dp
private val CHIP_SIZE: Dp = 32.dp
private val CHIP_RADIUS: Dp = 10.dp
private val DETAILS_MIN_HEIGHT: Dp = 48.dp

private fun detailsColor(colors: SuvidhaColors): Color = if (colors.isDark) colors.palette.accent.light else colors.palette.accent.dark

/**
 * The expense card in a chat. It is stateless: it draws an [ExpenseBubbleUiState] and nothing else.
 * Amount and title stay on one line; the footer stays on one line; a cancelled entry shows only the red pill.
 */
@Composable
internal fun ExpenseBubble(state: ExpenseBubbleUiState, onDetails: () -> Unit, modifier: Modifier = Modifier, deliveryStatus: @Composable () -> Unit = {}) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = if (state.isSentByMe) Alignment.End else Alignment.Start) {
        Surface(Modifier.fillMaxWidth(CARD_WIDTH_FRACTION).widthIn(max = CARD_MAX_WIDTH), shape = RoundedCornerShape(CARD_RADIUS), color = CardSurface, border = BorderStroke(1.dp, BorderLight)) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 2.dp)) {
                ExpenseBubbleTop(state)
                if (state.isCancelled) StatusPill("CANCELLED", Danger) else {
                    ExpenseBubbleShare(state)
                    state.statusText?.let { StatusPill(it, if (state.statusTone == SummaryTone.OWE) Danger else Muted) }
                }
                HorizontalDivider(Modifier.padding(top = 8.dp), color = BorderLight)
                ExpenseBubbleFooter(state, onDetails, deliveryStatus)
            }
        }
    }
}

/** Decline and Approve under a card that waits for the reader's answer, with a quiet way to hide it. */
@Composable
internal fun ApprovalButtons(onAnswer: (Boolean) -> Unit, onHide: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(CARD_WIDTH_FRACTION)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Decline", { onAnswer(false) }, Modifier.weight(1f))
            PrimaryButton("Approve", { onAnswer(true) }, Modifier.weight(1f))
        }
        HideLink(onHide)
    }
}

/** Hides an entry on this phone only. The sender is not told. */
@Composable
internal fun HideLink(onHide: () -> Unit, modifier: Modifier = Modifier) {
    Text("Hide on this phone", modifier.heightIn(min = DETAILS_MIN_HEIGHT).clickable(onClick = onHide).padding(horizontal = 4.dp).wrapContentHeight(Alignment.CenterVertically), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
}

@Composable
private fun ExpenseBubbleTop(state: ExpenseBubbleUiState) {
    Row(Modifier.fillMaxWidth().alpha(if (state.isCancelled) CANCELLED_CONTENT_ALPHA else 1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(CHIP_SIZE).background(Canvas, RoundedCornerShape(CHIP_RADIUS)).border(1.dp, BorderLight, RoundedCornerShape(CHIP_RADIUS)), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(18.dp), tint = Ink)
        }
        Text(state.title, Modifier.weight(1f), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(state.amountText, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ExpenseBubbleShare(state: ExpenseBubbleUiState) {
    val label: String = state.shareLabel ?: return
    val amount: String = state.shareAmountText ?: return
    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 14.sp, maxLines = 1, softWrap = false)
        Text(amount, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@Composable
internal fun StatusPill(label: String, fill: Color) {
    val onFill: Color = LocalSuvidhaColors.current.palette.neutrals.background
    Text(label, Modifier.padding(top = 6.dp).background(fill, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
        color = onFill, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, maxLines = 1, softWrap = false)
}

@Composable
private fun ExpenseBubbleFooter(state: ExpenseBubbleUiState, onDetails: () -> Unit, deliveryStatus: @Composable () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = DETAILS_MIN_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(state.footerText, Modifier.weight(1f, fill = false), color = Muted, fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            deliveryStatus()
        }
        if (state.isDetailsEnabled) Row(Modifier.heightIn(min = DETAILS_MIN_HEIGHT).clickable(onClick = onDetails).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Details", color = detailsColor(colors), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(16.dp), tint = detailsColor(colors))
        }
    }
}
