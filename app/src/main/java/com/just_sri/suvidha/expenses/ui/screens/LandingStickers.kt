package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.StylePalette
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

/** One coloured shape in a sticker's local coordinate space (design pixels). */
private data class StickerShape(
    val pathData: String,
    val color: Color,
    val offset: Offset = Offset.Zero,
    val strokeWidth: Float = 0f,
    val dashed: Boolean = false
)

private data class Sticker(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val rotation: Float,
    val shapes: List<StickerShape>
)

private const val STICKER_SHADOW_ALPHA: Float = 0.13f
private const val STICKER_SPARKLE_ALPHA: Float = 0.4f
private const val DASH_ON: Float = 2f
private const val DASH_OFF: Float = 5f

@Composable
internal fun LandingStickers(modifier: Modifier = Modifier) {
    val stickers: List<Sticker> = buildLandingStickers(LocalSuvidhaColors.current)
    Box(modifier.fillMaxSize()) {
        stickers.forEach { sticker: Sticker -> StickerCanvas(sticker) }
    }
}

private fun buildLandingStickers(colors: SuvidhaColors): List<Sticker> {
    val palette: StylePalette = colors.palette
    val shadow: Color = palette.neutrals.text.copy(alpha = STICKER_SHADOW_ALPHA)
    val sparkleDot: Color = palette.neutrals.background.copy(alpha = STICKER_SPARKLE_ALPHA)
    return listOf(
        Sticker(
            left = 22f, top = 38f, width = 92f, height = 118f, rotation = -9f,
            shapes = listOf(
                StickerShape("M6 10h80v108l-10-7-10 7-10-7-10 7-10-7-10 7-10-7-10 7z", shadow, offset = Offset(4f, 6f)),
                StickerShape("M6 4h80v108l-10-7-10 7-10-7-10 7-10-7-10 7-10-7-10 7z", colors.cardSurface),
                StickerShape(roundRectPath(18f, 20f, 40f, 6f, 3f), colors.green),
                StickerShape(roundRectPath(18f, 38f, 56f, 5f, 2.5f), colors.mint),
                StickerShape(roundRectPath(18f, 52f, 56f, 5f, 2.5f), colors.mint),
                StickerShape(roundRectPath(18f, 66f, 36f, 5f, 2.5f), colors.mint),
                StickerShape(roundRectPath(18f, 84f, 30f, 8f, 4f), palette.primary.light)
            )
        ),
        Sticker(
            left = 246f, top = 34f, width = 120f, height = 80f, rotation = 11f,
            shapes = listOf(
                StickerShape(roundRectPath(4f, 8f, 112f, 72f, 12f), shadow),
                StickerShape(roundRectPath(0f, 0f, 112f, 72f, 12f), palette.primary.light),
                StickerShape("M0 16h112v14H0z", colors.green),
                StickerShape(roundRectPath(12f, 44f, 34f, 8f, 4f), colors.cardSurface),
                StickerShape(circlePath(90f, 52f, 10f), palette.accent.base)
            )
        ),
        Sticker(
            left = 14f, top = 206f, width = 78f, height = 78f, rotation = 0f,
            shapes = listOf(
                StickerShape(circlePath(39f, 39f, 36f), colors.mint),
                StickerShape("M39 39V3a36 36 0 0 1 34 25z", colors.green),
                StickerShape("M39 39L73 28a36 36 0 0 1-12 40z", palette.accent.base),
                StickerShape(circlePath(39f, 39f, 6f), colors.green)
            )
        ),
        Sticker(
            left = 292f, top = 196f, width = 84f, height = 64f, rotation = 0f,
            shapes = listOf(
                StickerShape("M12 0h60a12 12 0 0 1 12 12v26a12 12 0 0 1-12 12H40L20 64V50h-8A12 12 0 0 1 0 38V12A12 12 0 0 1 12 0z", colors.cardSurface),
                StickerShape(circlePath(26f, 25f, 5f), colors.green),
                StickerShape(circlePath(42f, 25f, 5f), colors.green),
                StickerShape(circlePath(58f, 25f, 5f), colors.green)
            )
        ),
        Sticker(
            left = 20f, top = 310f, width = 96f, height = 84f, rotation = 0f,
            shapes = listOf(
                StickerShape(ellipsePath(34f, 68f, 30f, 12f), palette.accent.base),
                StickerShape("M4 52h60v16H4z", palette.accent.base),
                StickerShape(ellipsePath(34f, 52f, 30f, 12f), palette.accent.light),
                StickerShape(ellipsePath(62f, 38f, 28f, 11f), palette.accent.dark),
                StickerShape("M34 26h56v12H34z", palette.accent.dark),
                StickerShape(ellipsePath(62f, 26f, 28f, 11f), palette.accent.base),
                StickerShape(ellipsePath(62f, 26f, 16f, 5f), palette.accent.dark, strokeWidth = 3f)
            )
        ),
        Sticker(
            left = 276f, top = 304f, width = 80f, height = 80f, rotation = -8f,
            shapes = listOf(
                StickerShape(roundRectPath(0f, 0f, 80f, 80f, 22f), palette.neutrals.text),
                StickerShape("M24 24h32M24 36h32M30 24c14 0 18 6 14 14-3 6-9 8-18 8l22 16", palette.primary.light, strokeWidth = 6f)
            )
        ),
        Sticker(
            left = 160f, top = 322f, width = 70f, height = 70f, rotation = 0f,
            shapes = listOf(
                StickerShape(circlePath(35f, 35f, 33f), palette.accent.base),
                StickerShape(circlePath(35f, 35f, 24f), palette.accent.dark, strokeWidth = 3f, dashed = true),
                StickerShape("M22 22h26M22 32h26M28 22c14 0 17 6 13 13-3 5-8 7-15 7l20 14", palette.accent.dark, offset = Offset(-2f, -4f), strokeWidth = 5f)
            )
        ),
        dotSticker(154f, 40f, 4f, palette.primary.light),
        dotSticker(217f, 23f, 3f, palette.accent.base),
        dotSticker(121.5f, 283.5f, 3.5f, palette.accent.base),
        dotSticker(262f, 280f, 4f, palette.primary.light),
        dotSticker(115f, 173f, 3f, sparkleDot),
        dotSticker(279f, 153f, 3f, sparkleDot)
    )
}

@Composable
private fun StickerCanvas(sticker: Sticker) {
    Canvas(
        Modifier
            .offset(x = sticker.left.dp, y = sticker.top.dp)
            .size(width = sticker.width.dp, height = sticker.height.dp)
            .graphicsLayer { rotationZ = sticker.rotation }
    ) {
        sticker.shapes.forEach { shape -> drawStickerShape(shape) }
    }
}

private fun DrawScope.drawStickerShape(shape: StickerShape) {
    val path = PathParser.createPathFromPathData(shape.pathData).asComposePath()
    val pixelsPerDesignUnit: Float = density
    withTransform({
        scale(pixelsPerDesignUnit, pixelsPerDesignUnit, pivot = Offset.Zero)
        translate(shape.offset.x, shape.offset.y)
    }) {
        if (shape.strokeWidth > 0f) drawPath(path, shape.color, style = dashedOrSolidStroke(shape))
        else drawPath(path, shape.color)
    }
}

private fun dashedOrSolidStroke(shape: StickerShape): Stroke = Stroke(
    width = shape.strokeWidth,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
    pathEffect = if (shape.dashed) PathEffect.dashPathEffect(floatArrayOf(DASH_ON, DASH_OFF)) else null
)

private fun dotSticker(centerX: Float, centerY: Float, radius: Float, color: Color): Sticker = Sticker(
    left = centerX - radius,
    top = centerY - radius,
    width = radius * 2,
    height = radius * 2,
    rotation = 0f,
    shapes = listOf(StickerShape(circlePath(radius, radius, radius), color))
)

private fun circlePath(centerX: Float, centerY: Float, radius: Float): String =
    ellipsePath(centerX, centerY, radius, radius)

private fun ellipsePath(centerX: Float, centerY: Float, radiusX: Float, radiusY: Float): String =
    "M${centerX - radiusX} ${centerY}a$radiusX $radiusY 0 1 0 ${radiusX * 2} 0a$radiusX $radiusY 0 1 0 ${-radiusX * 2} 0z"

private fun roundRectPath(left: Float, top: Float, width: Float, height: Float, radius: Float): String {
    val right: Float = left + width
    val bottom: Float = top + height
    return "M${left + radius} ${top}H${right - radius}A$radius $radius 0 0 1 $right ${top + radius}" +
        "V${bottom - radius}A$radius $radius 0 0 1 ${right - radius} $bottom" +
        "H${left + radius}A$radius $radius 0 0 1 $left ${bottom - radius}" +
        "V${top + radius}A$radius $radius 0 0 1 ${left + radius} ${top}z"
}
