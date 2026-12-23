package com.just_sri.suvidha.expenses.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.StylePalette

/** The hero wallet is authored on a 160 x 140 viewBox; every coordinate below is in those units. */
private const val WALLET_VIEWBOX_WIDTH: Float = 160f
private val WALLET_WIDTH: Dp = 160.dp
private val WALLET_HEIGHT: Dp = 140.dp
private const val GLOW_ALPHA: Float = 0.35f
private const val SPARKLE_STROKE_WIDTH: Float = 2.5f

private data class HeroCoin(
    val origin: Offset,
    val rotation: Float,
    val outerRadius: Float,
    val innerRadius: Float,
    val innerCenter: Offset,
    val glyphSize: Float,
    val glyphY: Float
)

private val UPPER_COIN: HeroCoin = HeroCoin(
    origin = Offset(108f, 22f), rotation = 12f, outerRadius = 13f, innerRadius = 11.5f,
    innerCenter = Offset(13f, 13f), glyphSize = 11f, glyphY = 17f
)
private val LOWER_COIN: HeroCoin = HeroCoin(
    origin = Offset(82f, 52f), rotation = -18f, outerRadius = 11f, innerRadius = 9.5f,
    innerCenter = Offset(11.5f, 11.5f), glyphSize = 9f, glyphY = 15f
)

@Composable
internal fun HeroWalletIllustration(modifier: Modifier = Modifier) {
    val palette: StylePalette = LocalSuvidhaColors.current.palette
    val rupeePaint: Paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
    }
    Canvas(modifier.size(WALLET_WIDTH, WALLET_HEIGHT)) {
        val unit: Float = size.width / WALLET_VIEWBOX_WIDTH
        scale(unit, pivot = Offset.Zero) {
            drawGlow(palette)
            drawSparkles(palette)
            drawHeroCoin(UPPER_COIN, rupeePaint, palette)
            drawHeroCoin(LOWER_COIN, rupeePaint, palette)
            drawWalletBody(palette)
        }
    }
}

private fun DrawScope.drawGlow(palette: StylePalette) {
    val glowColor: Color = palette.primary.light
    val glowBrush: Brush = Brush.radialGradient(
        colorStops = arrayOf(0f to glowColor.copy(alpha = GLOW_ALPHA), 1f to glowColor.copy(alpha = 0f)),
        center = Offset(105f, 65f),
        radius = 45f
    )
    drawCircle(glowBrush, radius = 45f, center = Offset(105f, 65f))
}

private fun DrawScope.drawSparkles(palette: StylePalette) {
    val sparkleColor: Color = palette.primary.light
    drawSparkle(Offset(128f, 20f), Offset(131f, 13f), sparkleColor)
    drawSparkle(Offset(138f, 24f), Offset(145f, 20f), sparkleColor)
    drawSparkle(Offset(141f, 33f), Offset(148f, 35f), sparkleColor)
}

private fun DrawScope.drawSparkle(start: Offset, end: Offset, color: Color) {
    drawLine(color, start, end, strokeWidth = SPARKLE_STROKE_WIDTH, cap = StrokeCap.Round)
}

private fun DrawScope.drawHeroCoin(coin: HeroCoin, rupeePaint: Paint, palette: StylePalette) {
    withTransform({
        translate(coin.origin.x, coin.origin.y)
        rotate(coin.rotation, Offset.Zero)
    }) {
        val extent: Float = coin.outerRadius * 2f
        val edgeBrush: Brush = Brush.linearGradient(
            colorStops = arrayOf(0f to palette.accent.light, 1f to palette.accent.dark),
            start = Offset.Zero,
            end = Offset(extent, extent)
        )
        val faceBrush: Brush = Brush.linearGradient(
            colorStops = arrayOf(0f to palette.accent.light, 0.4f to palette.accent.base, 1f to palette.accent.dark),
            start = Offset.Zero,
            end = Offset(extent, extent)
        )
        drawCircle(edgeBrush, radius = coin.outerRadius, center = Offset(coin.outerRadius, coin.outerRadius))
        drawCircle(faceBrush, radius = coin.innerRadius, center = coin.innerCenter)
        drawRupeeGlyph(coin, rupeePaint, palette)
    }
}

private fun DrawScope.drawRupeeGlyph(coin: HeroCoin, rupeePaint: Paint, palette: StylePalette) {
    rupeePaint.color = palette.accent.dark.toArgb()
    rupeePaint.textSize = coin.glyphSize
    drawContext.canvas.nativeCanvas.drawText("₹", coin.innerCenter.x, coin.glyphY, rupeePaint)
}

private fun DrawScope.drawWalletBody(palette: StylePalette) {
    drawWalletBackCards(palette)
    drawWalletFront(palette)
    drawWalletFlap(palette)
    drawWalletSnap(palette)
}

private fun DrawScope.drawWalletBackCards(palette: StylePalette) {
    val cardColor: Color = palette.neutrals.background
    val stripeColor: Color = palette.neutrals.textSecondary
    withTransform({ rotate(-6f, Offset(94f, 34f)) }) {
        drawRoundRect(cardColor, Offset(94f, 34f), Size(38f, 24f), CornerRadius(5f, 5f))
        drawRoundRect(stripeColor, Offset(96f, 36f), Size(34f, 6f), CornerRadius(2f, 2f))
    }
}

private fun DrawScope.drawWalletFront(palette: StylePalette) {
    val leatherBrush: Brush = Brush.linearGradient(
        colorStops = arrayOf(0f to palette.primary.light, 0.5f to palette.primary.base, 1f to palette.primary.dark),
        start = Offset(92f, 38f),
        end = Offset(144f, 80f)
    )
    withTransform({ rotate(-4f, Offset(92f, 38f)) }) {
        drawRoundRect(leatherBrush, Offset(92f, 38f), Size(52f, 42f), CornerRadius(10f, 10f))
    }
}

private fun DrawScope.drawWalletFlap(palette: StylePalette) {
    val flapBrush: Brush = Brush.linearGradient(
        colorStops = arrayOf(0f to palette.primary.light, 1f to palette.primary.base),
        start = Offset(0f, 35f),
        end = Offset(0f, 61f)
    )
    val flapPath: Path = Path().apply {
        moveTo(91f, 42f)
        cubicTo(91f, 38f, 94f, 35f, 98f, 35f)
        lineTo(138f, 35f)
        cubicTo(142f, 35f, 145f, 38f, 145f, 42f)
        lineTo(145f, 56f)
        cubicTo(145f, 59f, 142f, 61f, 138f, 61f)
        lineTo(116f, 61f)
        lineTo(108f, 61f)
        cubicTo(102f, 61f, 91f, 58f, 91f, 52f)
        close()
    }
    withTransform({ rotate(-4f, Offset(92f, 38f)) }) {
        drawPath(flapPath, flapBrush)
    }
}

private fun DrawScope.drawWalletSnap(palette: StylePalette) {
    drawCircle(palette.accent.base, radius = 4.5f, center = Offset(138f, 62f))
    drawCircle(palette.accent.dark, radius = 4.5f, center = Offset(138f, 62f), style = Stroke(width = 1.2f))
    drawCircle(palette.accent.light, radius = 2f, center = Offset(138f, 62f))
}
