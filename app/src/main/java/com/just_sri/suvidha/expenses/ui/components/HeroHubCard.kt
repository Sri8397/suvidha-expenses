package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.AppIcon
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.StylePalette
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

internal data class QuickAction(val title: String, val route: String, val iconName: String)

private val HERO_CARD_RADIUS: Dp = 28.dp
private val HERO_CARD_BORDER_WIDTH: Dp = 1.dp
private val HERO_CARD_SHADOW_ELEVATION: Dp = 4.dp
private val HERO_BUBBLE_SIZE: Dp = 230.dp
private const val HERO_BUBBLE_CENTER_FRACTION: Float = 0.45f
private const val HERO_BUBBLE_RADIUS_FRACTION: Float = 0.78f
private val HERO_BUBBLE_OFFSET_X: Dp = 35.dp
private val HERO_BUBBLE_OFFSET_Y: Dp = (-30).dp
private val HERO_WALLET_OFFSET_X: Dp = 5.dp
private val HERO_WALLET_OFFSET_Y: Dp = 75.dp
private const val HERO_WALLET_ROTATION: Float = -20f
private val HERO_ACTIONS_CARD_RADIUS: Dp = 22.dp
private val HERO_ACTIONS_CARD_ELEVATION: Dp = 1.dp
private val HERO_ACTIONS_CARD_BORDER_WIDTH: Dp = 1.dp
private val HERO_ACTIONS_GRID_ROW_GAP: Dp = 12.dp
private val HERO_ACTIONS_GRID_COLUMN_GAP: Dp = 10.dp
private val HERO_ACTIONS_CARD_PADDING_TOP: Dp = 16.dp
private val HERO_ACTIONS_CARD_PADDING_SIDE: Dp = 14.dp
private val HERO_ACTIONS_CARD_PADDING_BOTTOM: Dp = 14.dp
private val HERO_ACTIONS_HEADING_BOTTOM: Dp = 12.dp
private val HERO_COPY_PADDING_START: Dp = 18.dp
private val HERO_COPY_PADDING_TOP: Dp = 22.dp
private val HERO_COPY_PADDING_END: Dp = 18.dp
private val HERO_COPY_PADDING_BOTTOM: Dp = 18.dp
private val HERO_EYEBROW_BOTTOM: Dp = 4.dp
private val HERO_TITLE_BOTTOM: Dp = 3.dp
private val HERO_SUBTITLE_BOTTOM: Dp = 16.dp
private val HERO_BALANCE_BOTTOM: Dp = 14.dp
private val HERO_BALANCE_GAP: Dp = 2.dp
private val QUICK_TILE_ICON_SIZE: Dp = 58.dp
private val QUICK_TILE_ICON_RADIUS: Dp = 18.dp
private val QUICK_TILE_GLYPH_SIZE: Dp = 26.dp
private val QUICK_TILE_LABEL_GAP: Dp = 7.dp
private val QUICK_TILE_PADDING_VERTICAL: Dp = 4.dp
private const val QUICK_TILE_PRESSED_SCALE: Float = 0.96f
private const val QUICK_ACTIONS_COLUMNS: Int = 3
private const val HERO_GRADIENT_LIGHT_START_FRACTION: Float = 0.10f
private const val HERO_GRADIENT_LIGHT_END_FRACTION: Float = 0.22f
private const val HERO_GRADIENT_DARK_START_FRACTION: Float = 0.45f
private const val HERO_BORDER_ALPHA: Float = 0.22f
private const val HERO_BUBBLE_LIGHT_TOP_ALPHA: Float = 0.7f
private const val HERO_BUBBLE_LIGHT_MID_ALPHA: Float = 0.16f
private const val HERO_BUBBLE_LIGHT_MID_STOP: Float = 0.55f
private const val HERO_BUBBLE_DARK_TOP_ALPHA: Float = 0.22f
private const val HERO_BUBBLE_DARK_MID_ALPHA: Float = 0.2f
private const val HERO_BUBBLE_DARK_MID_STOP: Float = 0.6f

@Composable
internal fun HeroHubCard(
    name: String,
    balanceText: String,
    actions: List<QuickAction>,
    onActionSelected: (String) -> Unit
) {
    HeroSurface {
        HeroWalletIllustration(
            Modifier
                .align(Alignment.TopEnd)
                .offset(HERO_WALLET_OFFSET_X, HERO_WALLET_OFFSET_Y)
                .rotate(HERO_WALLET_ROTATION)
        )
        Column(Modifier.padding(
            start = HERO_COPY_PADDING_START,
            top = HERO_COPY_PADDING_TOP,
            end = HERO_COPY_PADDING_END,
            bottom = HERO_COPY_PADDING_BOTTOM
        )) {
            HeroCopy(name, balanceText)
            HeroActionsCard(actions, onActionSelected)
        }
    }
}

/** The Home hero's surface: soft green gradient, border and glow bubble. Other summary cards use it so they match Home. */
@Composable
internal fun HeroSurface(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val cardShape: RoundedCornerShape = RoundedCornerShape(HERO_CARD_RADIUS)
    val gradientColors: List<Color> = heroGradientColors(colors)
    val borderColor: Color = colors.green.copy(alpha = HERO_BORDER_ALPHA)
    Box(
        modifier
            .fillMaxWidth()
            .shadow(HERO_CARD_SHADOW_ELEVATION, cardShape)
            .clip(cardShape)
            .background(Brush.linearGradient(gradientColors))
            .border(HERO_CARD_BORDER_WIDTH, borderColor, cardShape)
    ) {
        HeroBubble(Modifier.align(Alignment.TopEnd).offset(HERO_BUBBLE_OFFSET_X, HERO_BUBBLE_OFFSET_Y))
        content()
    }
}

internal val heroControlSurface: Color
    @Composable @ReadOnlyComposable get() = heroActionsSurfaceColor(LocalSuvidhaColors.current)

private fun heroActionsSurfaceColor(colors: SuvidhaColors): Color = if (colors.isDark) colors.surfaceHover else colors.cardSurface

private fun heroGradientColors(colors: SuvidhaColors): List<Color> {
    val palette: StylePalette = colors.palette
    if (colors.isDark) return listOf(lerp(colors.canvas, palette.primary.dark, HERO_GRADIENT_DARK_START_FRACTION), colors.canvas)
    return listOf(
        lerp(colors.canvas, palette.primary.light, HERO_GRADIENT_LIGHT_START_FRACTION),
        lerp(colors.canvas, palette.primary.light, HERO_GRADIENT_LIGHT_END_FRACTION)
    )
}

private fun heroBubbleStops(colors: SuvidhaColors): Array<Pair<Float, Color>> {
    val palette: StylePalette = colors.palette
    if (colors.isDark) return arrayOf(
        0f to palette.primary.base.copy(alpha = HERO_BUBBLE_DARK_TOP_ALPHA),
        HERO_BUBBLE_DARK_MID_STOP to palette.primary.base.copy(alpha = HERO_BUBBLE_DARK_MID_ALPHA),
        1f to Color.Transparent
    )
    return arrayOf(
        0f to palette.neutrals.background.copy(alpha = HERO_BUBBLE_LIGHT_TOP_ALPHA),
        HERO_BUBBLE_LIGHT_MID_STOP to palette.primary.light.copy(alpha = HERO_BUBBLE_LIGHT_MID_ALPHA),
        1f to Color.Transparent
    )
}

@Composable
private fun HeroBubble(modifier: Modifier = Modifier) {
    val stops: Array<Pair<Float, Color>> = heroBubbleStops(LocalSuvidhaColors.current)
    Box(
        modifier
            .size(HERO_BUBBLE_SIZE)
            .drawBehind {
                val bubbleCenter: Offset = Offset(size.width * HERO_BUBBLE_CENTER_FRACTION, size.height * HERO_BUBBLE_CENTER_FRACTION)
                val bubbleBrush: Brush = Brush.radialGradient(
                    colorStops = stops,
                    center = bubbleCenter,
                    radius = size.width * HERO_BUBBLE_RADIUS_FRACTION
                )
                drawCircle(bubbleBrush, radius = size.width / 2f, center = Offset(size.width / 2f, size.height / 2f))
            }
    )
}

@Composable
/** Greets you by full name; the tagline shows only until a name is set. */
private fun HeroCopy(name: String, balanceText: String) {
    Column {
        Text(
            "WELCOME BACK",
            Modifier.padding(bottom = HERO_EYEBROW_BOTTOM),
            color = Green,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.84.sp
        )
        Text(
            name.trim().ifBlank { "Your money, organised." },
            Modifier.padding(bottom = HERO_TITLE_BOTTOM),
            color = Ink,
            fontSize = 21.sp,
            lineHeight = 27.sp,
            letterSpacing = (-0.5).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "Your money, a little more organised.",
            Modifier.padding(bottom = HERO_SUBTITLE_BOTTOM),
            color = Muted,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Column(Modifier.padding(bottom = HERO_BALANCE_BOTTOM), verticalArrangement = Arrangement.spacedBy(HERO_BALANCE_GAP)) {
            Text(
                "AVAILABLE BALANCE",
                color = Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
            Text(
                balanceText,
                color = Green,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                letterSpacing = (-1).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeroActionsCard(actions: List<QuickAction>, onActionSelected: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HERO_ACTIONS_CARD_RADIUS),
        color = heroControlSurface,
        shadowElevation = HERO_ACTIONS_CARD_ELEVATION,
        border = BorderStroke(HERO_ACTIONS_CARD_BORDER_WIDTH, BorderLight)
    ) {
        Column(Modifier.padding(
            start = HERO_ACTIONS_CARD_PADDING_SIDE,
            top = HERO_ACTIONS_CARD_PADDING_TOP,
            end = HERO_ACTIONS_CARD_PADDING_SIDE,
            bottom = HERO_ACTIONS_CARD_PADDING_BOTTOM
        )) {
            Text(
                "Quick actions",
                Modifier.padding(bottom = HERO_ACTIONS_HEADING_BOTTOM),
                color = Ink,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                letterSpacing = (-0.2).sp,
                fontWeight = FontWeight.Bold
            )
            QuickActionsGrid(actions, onActionSelected)
        }
    }
}

@Composable
private fun QuickActionsGrid(actions: List<QuickAction>, onActionSelected: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(HERO_ACTIONS_GRID_ROW_GAP)) {
        actions.chunked(QUICK_ACTIONS_COLUMNS).forEach { rowActions: List<QuickAction> ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HERO_ACTIONS_GRID_COLUMN_GAP)
            ) {
                rowActions.forEach { action: QuickAction ->
                    QuickActionTile(action, Modifier.weight(1f)) { onActionSelected(action.route) }
                }
            }
        }
    }
}

@Composable
internal fun QuickActionTile(action: QuickAction, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val tileScale: Float by animateFloatAsState(
        targetValue = if (isPressed) QUICK_TILE_PRESSED_SCALE else 1f,
        label = "quickActionTileScale"
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = QUICK_TILE_PADDING_VERTICAL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QUICK_TILE_LABEL_GAP)
    ) {
        QuickActionIconBox(action.iconName)
        Text(
            action.title,
            Modifier.fillMaxWidth(),
            color = Ink,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuickActionIconBox(iconName: String) {
    Box(
        Modifier
            .size(QUICK_TILE_ICON_SIZE)
            .background(Ui.Mint, RoundedCornerShape(QUICK_TILE_ICON_RADIUS)),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(iconName, tint = Green, size = QUICK_TILE_GLYPH_SIZE)
    }
}
