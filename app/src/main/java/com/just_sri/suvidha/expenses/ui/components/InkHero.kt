package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

private val HERO_RADIUS: Dp = 28.dp
private val HERO_PADDING: Dp = 20.dp
private val HERO_AMOUNT_SIZE: TextUnit = 36.sp
private const val HERO_MUTED_FRACTION: Float = 0.35f

/** What may be drawn on an ink hero. Money owed or owing is told by a word or sign here, because the style's green and red are too dark on ink. */
@Immutable
internal data class InkHeroColors(val background: Color, val text: Color, val muted: Color)

/** Ink in light mode; in dark mode the raised surface, so the hero stays dark and still stands out. */
internal fun inkHeroColors(colors: SuvidhaColors): InkHeroColors {
    val background: Color = if (colors.isDark) colors.surfaceHover else colors.ink
    val text: Color = colors.palette.neutrals.background
    return InkHeroColors(background, text, lerp(text, background, HERO_MUTED_FRACTION))
}

/** The Pop hero card: the one most important amount of a screen. */
@Composable
internal fun InkHeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.(InkHeroColors) -> Unit) {
    val hero: InkHeroColors = inkHeroColors(LocalSuvidhaColors.current)
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(HERO_RADIUS), color = hero.background) {
        Column(Modifier.padding(HERO_PADDING), verticalArrangement = Arrangement.spacedBy(10.dp)) { content(hero) }
    }
}

@Composable
internal fun InkHeroAmount(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier, color = color, fontSize = HERO_AMOUNT_SIZE, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
        overflow = TextOverflow.Ellipsis, style = TextStyle(fontFeatureSettings = "tnum"))
}

/** A small highlight pill on a hero, in the style's accent (lime in Pop). */
@Composable
internal fun InkHeroTag(label: String) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Text(label, Modifier.background(colors.palette.accent.base, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
        color = colors.palette.neutrals.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1, softWrap = false)
}
