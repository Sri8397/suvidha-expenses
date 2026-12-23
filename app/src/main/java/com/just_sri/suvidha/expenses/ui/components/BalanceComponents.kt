package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.SETTLED_BALANCE_LIMIT
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import kotlin.math.abs

private const val ACCENT_TINT_DARK_FRACTION: Float = 0.5f
private val BADGE_HORIZONTAL_PADDING: Dp = 12.dp
private val BADGE_VERTICAL_PADDING: Dp = 6.dp
private const val BADGE_FILL_FRACTION: Float = 0.14f
private val NICKNAME_CHIP_HEIGHT: Dp = 32.dp
private val NICKNAME_CHIP_PADDING: Dp = 12.dp

internal fun isSettled(balance: Double): Boolean = abs(balance) < SETTLED_BALANCE_LIMIT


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

