package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.domain.compactAmountText
import com.just_sri.suvidha.expenses.ui.ChatKind
import com.just_sri.suvidha.expenses.ui.SETTLED_BALANCE_LIMIT
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import com.just_sri.suvidha.expenses.ui.theme.money
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

private const val ACCENT_TINT_DARK_FRACTION: Float = 0.5f
private val BADGE_HORIZONTAL_PADDING: Dp = 12.dp
private val BADGE_VERTICAL_PADDING: Dp = 6.dp
private const val BADGE_FILL_FRACTION: Float = 0.14f
private val NICKNAME_CHIP_HEIGHT: Dp = 32.dp
private val NICKNAME_CHIP_PADDING: Dp = 12.dp
internal val CONVERSATION_AVATAR_SIZE: Dp = 44.dp

/** Shown in place of an amount while the person has hidden amounts on Home. */
internal const val MASKED_AMOUNT: String = "••••"

internal fun isSettled(balance: Double): Boolean = abs(balance) < SETTLED_BALANCE_LIMIT

/** The words that go with a balance, so colour is never the only signal. */
internal fun balanceLabel(balance: Double): String = when {
    isSettled(balance) -> "settled up"
    balance > 0.0 -> "owes you"
    else -> "you owe"
}

/** Signed amount for a balance: "+₹1,000", "-₹50", or "Settled". */
internal fun balanceChipText(balance: Double, currencyCode: String): String = when {
    isSettled(balance) -> "Settled"
    balance > 0.0 -> "+${currencySymbol(currencyCode)}${money(balance)}"
    else -> "-${currencySymbol(currencyCode)}${money(abs(balance))}"
}

@Composable
internal fun balanceTint(balance: Double): Color = when {
    isSettled(balance) -> Muted
    balance > 0.0 -> LocalSuvidhaColors.current.confirm
    else -> Danger
}

/** Right-aligned filled pill on every balance row: a word ("owes you" / "you owe") above a short amount ("₹24,501", "₹1.14L"), or just "Settled". It never wraps. */
@Composable
internal fun BalanceBadge(balance: Double, currencyCode: String, modifier: Modifier = Modifier, isMasked: Boolean = false) {
    val isBalanced: Boolean = isSettled(balance)
    val amount: String = if (isMasked && !isBalanced) MASKED_AMOUNT else badgeAmountText(balance, currencyCode)
    AmountPill(if (isBalanced) null else balanceLabel(balance), amount, balanceTint(balance), modifier)
}

/** The filled pill behind every balance: [word] says which way the money goes; without one the pill is neutral. */
@Composable
internal fun AmountPill(word: String?, amount: String, tint: Color, modifier: Modifier = Modifier) {
    val fill: Color = if (word == null) Ui.Neutral else lerp(Canvas, tint, BADGE_FILL_FRACTION)
    Surface(modifier, shape = CircleShape, color = fill) {
        Column(Modifier.padding(horizontal = BADGE_HORIZONTAL_PADDING, vertical = BADGE_VERTICAL_PADDING), horizontalAlignment = Alignment.End) {
            if (word != null) Text(word, color = tint, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            Text(amount, color = tint, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

/** "Settled", or the unsigned short amount; the word above it says which way the money goes. */
internal fun badgeAmountText(balance: Double, currencyCode: String): String {
    if (isSettled(balance)) return "Settled"
    val code: String = currencyCodeFor(currencyCode)
    val minor: Long = BigDecimal.valueOf(abs(balance)).movePointRight(SharedSplitMoney.digits(code)).setScale(0, RoundingMode.HALF_UP).longValueExact()
    return compactAmountText(minor, code)
}

internal fun accentTint(colors: SuvidhaColors): Color =
    if (colors.isDark) lerp(colors.canvas, colors.palette.accent.dark, ACCENT_TINT_DARK_FRACTION) else colors.palette.accent.light

/** Shown under a contact that has no name yet. One tap opens the nickname sheet, which saves a local alias. */
@Composable
internal fun NicknameChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick, modifier.heightIn(min = NICKNAME_CHIP_HEIGHT), shape = CircleShape, color = accentTint(LocalSuvidhaColors.current)) {
        Box(Modifier.padding(horizontal = NICKNAME_CHIP_PADDING), contentAlignment = Alignment.Center) {
            Text("Tap to set nickname", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    }
}

/** Friends are circles with a photo or initial; groups are ink circles with the group's initial. */
@Composable
internal fun ConversationAvatar(title: String, kind: ChatKind, photo: ImageBitmap?, isSelected: Boolean = false) {
    val isGroup: Boolean = kind == ChatKind.GROUP
    val background: Color = if (isSelected || isGroup) Ink else Ui.Mint
    val foreground: Color = if (isSelected || isGroup) Canvas else Muted
    Box(Modifier.size(CONVERSATION_AVATAR_SIZE).background(background, CircleShape), contentAlignment = Alignment.Center) {
        if (isSelected) Icon(Icons.Outlined.Check, "Selected", Modifier.size(22.dp), tint = foreground)
        else if (photo != null && !isGroup) PhotoAvatar(photo, CONVERSATION_AVATAR_SIZE)
        else Text(initials(title), color = foreground, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
