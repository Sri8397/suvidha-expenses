package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.material.icons.outlined.CheckCircle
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
private val EDGE_BAR_WIDTH: Dp = 4.dp
private const val LENT_LABEL: String = "You lent"

private fun detailsColor(colors: SuvidhaColors): Color = if (colors.isDark) colors.palette.accent.light else colors.palette.accent.dark

/**
 * The expense card in a chat. It is stateless: it draws an [ExpenseBubbleUiState] and nothing else.
 * The total is on the left and what it means for you on the right, with a bar in the same colour on the card's outer edge.
 * A settlement is only a small pill in the middle of the chat.
 */
@Composable
internal fun ExpenseBubble(state: ExpenseBubbleUiState, onDetails: () -> Unit, modifier: Modifier = Modifier, deliveryStatus: @Composable () -> Unit = {}) {
    if (state.isPayment) {
        PaymentPill(state, onDetails, modifier, deliveryStatus)
        return
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = if (state.isSentByMe) Alignment.End else Alignment.Start) {
        Surface(Modifier.fillMaxWidth(CARD_WIDTH_FRACTION).widthIn(max = CARD_MAX_WIDTH), shape = RoundedCornerShape(CARD_RADIUS), color = CardSurface, border = BorderStroke(1.dp, BorderLight)) {
            val bar: Color? = shareColor(state)
            val isSentByMe: Boolean = state.isSentByMe
            Column(Modifier.drawBehind {
                if (bar != null) drawRect(bar, Offset(if (isSentByMe) size.width - EDGE_BAR_WIDTH.toPx() else 0f, 0f), Size(EDGE_BAR_WIDTH.toPx(), size.height))
            }.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 2.dp)) {
                ExpenseBubbleTop(state)
                ExpenseBubbleAmounts(state)
                if (state.isCancelled) StatusPill("CANCELLED", Danger) else state.statusText?.let { StatusPill(it, if (state.statusTone == SummaryTone.OWE) Danger else Muted) }
                HorizontalDivider(Modifier.padding(top = 8.dp), color = BorderLight)
                ExpenseBubbleFooter(state, onDetails, deliveryStatus)
            }
        }
    }
}

@Composable
private fun PaymentPill(state: ExpenseBubbleUiState, onDetails: () -> Unit, modifier: Modifier, deliveryStatus: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(onClick = onDetails, shape = CircleShape, color = CardSurface, border = BorderStroke(1.dp, BorderLight)) {
            Row(Modifier.heightIn(min = DETAILS_MIN_HEIGHT).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CheckCircle, null, Modifier.size(20.dp), tint = LocalSuvidhaColors.current.confirm)
                Text(state.payerText, Modifier.weight(1f, fill = false), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(state.amountText, color = LocalSuvidhaColors.current.confirm, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Text(state.timeText, color = Muted, fontSize = 11.sp, maxLines = 1, softWrap = false)
                deliveryStatus()
            }
        }
    }
}

/** Green when you are owed, red when you owe, none when the card moves nothing for you. */
@Composable
private fun shareColor(state: ExpenseBubbleUiState): Color? = when {
    state.isCancelled || state.shareLabel == null -> null
    state.shareLabel == LENT_LABEL -> LocalSuvidhaColors.current.confirm
    else -> Danger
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
    }
}

@Composable
private fun ExpenseBubbleAmounts(state: ExpenseBubbleUiState) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).alpha(if (state.isCancelled) CANCELLED_CONTENT_ALPHA else 1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(state.amountText, Modifier.weight(1f), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val color: Color = shareColor(state) ?: return@Row
        Column(horizontalAlignment = Alignment.End) {
            Text(state.shareLabel.orEmpty(), color = color, fontSize = 12.sp, maxLines = 1, softWrap = false)
            Text(state.shareAmountText.orEmpty(), color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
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
