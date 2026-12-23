package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

/** The picture is drawn in these units and scaled to its box, like an SVG view box. */
internal const val SCENE_WIDTH: Float = 660f
internal const val SCENE_HEIGHT: Float = 372f
/** The strip shows this many units: from just above the sun down to a thin edge of road. */
private const val STRIP_HEIGHT: Float = 330f
private const val STRIP_BOTTOM: Float = 346f
private const val GROUND: Float = 322f
private const val SKYLINE_BASE: Float = 250f
private const val AUTO_STOP: Float = 224f
private const val AUTO_START: Float = -300f
private const val AUTO_SCALE: Float = 1.12f
private const val AUTO_CENTER: Float = AUTO_STOP + 96f * AUTO_SCALE
private const val WHEEL_RADIUS: Float = 18f
private const val OUTLINE: Float = 4f
private const val BILL_Y: Float = 62f
private const val SHARE_Y: Float = 112f
private const val SHARE_SPREAD: Float = 104f
private const val DEGREES_PER_RADIAN: Float = 57.29578f
/** Moments of the story, in milliseconds from the start. */
internal const val SCENE_DURATION: Int = 3_900
private const val DRIVE_DURATION: Float = 2_200f
private const val BILL_START: Float = 2_150f
private const val SPLIT_START: Float = 3_050f
private const val POP_DURATION: Float = 420f
private const val SHARE_STAGGER: Float = 110f
private val ARRIVE_EASING: Easing = CubicBezierEasing(0.16f, 0.7f, 0.2f, 1f)

private const val HILLS: String = "M-700 250L-560 150L-440 230L-300 120L-150 235L0 232L130 130L226 200L346 96L496 224L626 140L760 232L900 130L1040 226L1200 150L1360 250Z"
private const val GATEWAY: String = "M24 250V130h16v-14h88v14h16v120h-36v-62a24 24 0 0 0-48 0v62Z"
private const val GATEWAY_TRIM: String = "M38 140h92v10H38ZM58 106h52v10h-52Z"
private const val TEMPLE: String = "M196 250v-120l44-92 44 92v120Z"
private const val TEMPLE_SIDE: String = "M284 250v-88l32-64 32 64v88ZM236 38l4-22 4 22ZM312 98l4-20 4 20Z"
private const val MINARETS: String = "M500 250V112h16v138ZM604 250V112h16v138ZM516 158h88v92h-24v-34a20 20 0 0 0-40 0v34h-24Z"
private const val MINARET_CAPS: String = "M496 112a12 14 0 0 1 24 0ZM600 112a12 14 0 0 1 24 0ZM528 170h12v18h-12ZM554 170h12v18h-12ZM580 170h12v18h-12Z"
private const val CLOUDS: String = "M40 74h110a22 22 0 0 0-28-20 32 32 0 0 0-58-4 24 24 0 0 0-24 24ZM440 46h90a19 19 0 0 0-24-17 26 26 0 0 0-47-2 19 19 0 0 0-19 19Z"
private const val AUTO_CANOPY: String = "M10 -66V-116Q10 -140 34 -140H116Q132 -140 139 -126L166 -66Z"
private const val AUTO_REAR_OPENING: String = "M24 -66V-112Q24 -122 34 -122H104V-66Z"
private const val AUTO_FRONT_OPENING: String = "M114 -66V-122H120Q127 -122 130 -115L152 -66Z"
private const val AUTO_BODY: String = "M8 -70H168Q190 -58 192 -36V-26Q192 -18 184 -18H16Q8 -18 8 -26Z"
private val TREES: List<Offset> = listOf(Offset(-60f, 22f), Offset(172f, 18f), Offset(400f, 25f), Offset(462f, 18f), Offset(652f, 24f), Offset(720f, 18f))
private val FRIENDS: List<Float> = listOf(40f, 65f, 90f)

@Immutable
private data class SceneColors(val faint: Color, val soft: Color, val strong: Color, val line: Color, val sun: Color, val body: Color, val card: Color,
    val pill: Color, val onPill: Color)

/** The picture on [background], with its lines and tints mixed from [line], so it also works on the ink hero. */
private fun sceneColors(colors: SuvidhaColors, background: Color, line: Color): SceneColors = SceneColors(
    faint = lerp(background, line, 0.07f), soft = lerp(background, line, 0.16f), strong = lerp(background, line, 0.30f),
    line = line, sun = colors.palette.accent.base, body = colors.palette.confirm.base, card = if (background == colors.canvas) colors.cardSurface else background,
    pill = colors.palette.accent.base, onPill = colors.palette.neutrals.text,
)

/** Parsed once; parsing on every frame would drop frames. */
private class ScenePaths {
    val hills: Path = parsePath(HILLS)
    val gateway: Path = parsePath(GATEWAY)
    val gatewayTrim: Path = parsePath(GATEWAY_TRIM)
    val temple: Path = parsePath(TEMPLE)
    val templeSide: Path = parsePath(TEMPLE_SIDE)
    val minarets: Path = parsePath(MINARETS)
    val minaretCaps: Path = parsePath(MINARET_CAPS)
    val clouds: Path = parsePath(CLOUDS)
    val canopy: Path = parsePath(AUTO_CANOPY)
    val rearOpening: Path = parsePath(AUTO_REAR_OPENING)
    val frontOpening: Path = parsePath(AUTO_FRONT_OPENING)
    val body: Path = parsePath(AUTO_BODY)
}

private fun parsePath(data: String): Path = PathParser().parsePathString(data).toPath()

/** Three friends ride in on an auto-rickshaw, a bill appears and splits into equal shares. [time] is read while drawing, so no frame recomposes. */
@Composable
internal fun LandingScene(time: () -> Float, modifier: Modifier) {
    val source: SuvidhaColors = LocalSuvidhaColors.current
    val colors: SceneColors = remember(source) { sceneColors(source, source.canvas, source.ink) }
    val paths: ScenePaths = remember { ScenePaths() }
    val measurer: TextMeasurer = rememberTextMeasurer()
    val base: TextStyle = LocalTextStyle.current
    val bill: TextLayoutResult = remember(measurer, base) { measurer.measure("Dinner ₹750", base.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)) }
    val share: TextLayoutResult = remember(measurer, base) { measurer.measure("₹250", base.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)) }
    Canvas(modifier) {
        val now: Float = time()
        val unit: Float = size.height / SCENE_HEIGHT
        val drive: Float = stepProgress(now, 0f, DRIVE_DURATION, ARRIVE_EASING)
        withTransform({
            translate((size.width - SCENE_WIDTH * unit) / 2f, 0f)
            scale(unit, unit, Offset.Zero)
        }) {
            drawBackdrop(paths, colors, drive)
            drawRoad(colors)
            translate(AUTO_START + (AUTO_STOP - AUTO_START) * drive, GROUND) { scale(AUTO_SCALE, Offset.Zero) { drawAuto(paths, colors, drive) } }
            drawBill(bill, share, colors, now, unit)
        }
    }
}

private const val BILL_TOP: Float = 20f
private const val BILL_BOTTOM: Float = 346f
private const val MAX_SHARE_PILLS: Int = 3
private const val PILL_SIDE: Float = 28f
private const val PILL_GAP: Float = 12f

/** One person's part of a bill, as the pill that slides out of it. */
@Immutable
internal data class SceneShare(val label: String, val isMine: Boolean)

/** A saved bill told as a picture: the ride arrives, [bill] pops up and splits into what each person in [shares] carries. */
@Composable
internal fun BillScene(bill: String, shares: List<SceneShare>, background: Color, line: Color, modifier: Modifier = Modifier) {
    val source: SuvidhaColors = LocalSuvidhaColors.current
    val colors: SceneColors = remember(source, background, line) { sceneColors(source, background, line) }
    val paths: ScenePaths = remember { ScenePaths() }
    val measurer: TextMeasurer = rememberTextMeasurer()
    val style: TextStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
    val title: TextLayoutResult = remember(measurer, style, bill) { measurer.measure(bill, style) }
    val pills: List<Pair<TextLayoutResult, Boolean>> = remember(measurer, style, shares) {
        val shown: List<SceneShare> = if (shares.size <= MAX_SHARE_PILLS) shares else shares.take(MAX_SHARE_PILLS - 1) + SceneShare("+${shares.size - MAX_SHARE_PILLS + 1} more", false)
        shown.map { measurer.measure(it.label, style) to it.isMine }
    }
    val time: () -> Float = rememberPlayTime(SCENE_DURATION)
    Canvas(modifier.fillMaxWidth().aspectRatio(SCENE_WIDTH / (BILL_BOTTOM - BILL_TOP))) {
        val now: Float = time()
        val unit: Float = size.width / SCENE_WIDTH
        val drive: Float = stepProgress(now, 0f, DRIVE_DURATION, ARRIVE_EASING)
        clipRect {
            withTransform({
                scale(unit, unit, Offset.Zero)
                translate(0f, -BILL_TOP)
            }) {
                drawBackdrop(paths, colors, drive)
                drawRoad(colors)
                translate(AUTO_START + (AUTO_STOP - AUTO_START) * drive, GROUND) { scale(AUTO_SCALE, Offset.Zero) { drawAuto(paths, colors, drive) } }
                drawSplit(title, pills, colors, now, unit)
            }
        }
    }
}

/** The whole bill shows first; its shares then take its place, side by side and shrunk to fit. */
private fun DrawScope.drawSplit(bill: TextLayoutResult, shares: List<Pair<TextLayoutResult, Boolean>>, colors: SceneColors, now: Float, unit: Float) {
    val billScale: Float = stepProgress(now, BILL_START, POP_DURATION, EaseOutBack)
    val leaving: Float = if (shares.isEmpty()) 0f else stepProgress(now, SPLIT_START, POP_DURATION)
    if (billScale > 0f && leaving < 1f) drawLabel(bill, Offset(SCENE_WIDTH / 2f, BILL_Y), billScale * (1f - leaving), colors.line, colors.card, unit)
    val widths: List<Float> = shares.map { it.first.size.width / unit + PILL_SIDE + 4f }
    val total: Float = widths.sum() + PILL_GAP * (shares.size - 1).coerceAtLeast(0)
    val fit: Float = minOf(1f, (SCENE_WIDTH - PILL_SIDE) / total.coerceAtLeast(1f))
    var left: Float = SCENE_WIDTH / 2f - total * fit / 2f
    shares.forEachIndexed { index: Int, share: Pair<TextLayoutResult, Boolean> ->
        val out: Float = stepProgress(now, SPLIT_START + index * SHARE_STAGGER, POP_DURATION, EaseOutBack)
        val target: Float = left + widths[index] * fit / 2f
        val center: Offset = Offset(SCENE_WIDTH / 2f + (target - SCENE_WIDTH / 2f) * out, BILL_Y)
        if (out > 0f) drawLabel(share.first, center, out * fit, if (share.second) colors.line else colors.pill, if (share.second) colors.card else colors.onPill, unit)
        left += (widths[index] + PILL_GAP) * fit
    }
}

/** The same street without the bill, for the bottom of a hero card or an empty page. Screen readers skip it. */
@Composable
internal fun SceneStrip(modifier: Modifier, background: Color = LocalSuvidhaColors.current.canvas, line: Color = LocalSuvidhaColors.current.ink) {
    val source: SuvidhaColors = LocalSuvidhaColors.current
    val colors: SceneColors = remember(source, background, line) { sceneColors(source, background, line) }
    val paths: ScenePaths = remember { ScenePaths() }
    val time: () -> Float = rememberPlayTime(DRIVE_DURATION.toInt())
    Canvas(modifier) {
        val unit: Float = size.height / STRIP_HEIGHT
        val drive: Float = stepProgress(time(), 0f, DRIVE_DURATION, ARRIVE_EASING)
        clipRect {
            withTransform({
                translate((size.width - SCENE_WIDTH * unit) / 2f, 0f)
                scale(unit, unit, Offset.Zero)
                translate(0f, STRIP_HEIGHT - STRIP_BOTTOM)
            }) {
                drawBackdrop(paths, colors, drive)
                drawRoad(colors)
                translate(AUTO_START + (AUTO_STOP - AUTO_START) * drive, GROUND) { scale(AUTO_SCALE, Offset.Zero) { drawAuto(paths, colors, drive) } }
            }
        }
    }
}

private fun DrawScope.drawBackdrop(paths: ScenePaths, colors: SceneColors, drive: Float) {
    val rest: Float = 1f - drive
    drawCircle(colors.sun, 46f, Offset(590f, 74f + 60f * rest))
    translate(left = -70f * rest) { drawPath(paths.clouds, colors.faint) }
    translate(left = 24f * rest, top = GROUND - SKYLINE_BASE) { drawPath(paths.hills, colors.faint) }
    translate(left = 60f * rest, top = GROUND - SKYLINE_BASE) {
        drawPath(paths.gateway, colors.soft)
        drawPath(paths.gatewayTrim, colors.strong)
        drawPath(paths.temple, colors.soft)
        drawPath(paths.templeSide, colors.strong)
        drawPath(paths.minarets, colors.soft)
        drawPath(paths.minaretCaps, colors.strong)
        TREES.forEachIndexed { index: Int, tree: Offset -> drawTree(tree.x, tree.y, if (index % 2 == 0) colors.soft else colors.strong, colors.strong) }
    }
}

private fun DrawScope.drawTree(x: Float, radius: Float, crown: Color, trunk: Color) {
    drawRect(trunk, Offset(x - 3f, SKYLINE_BASE - 38f), Size(6f, 38f))
    drawCircle(crown, radius, Offset(x, SKYLINE_BASE - 44f))
}

/** The road runs past both sides of the view box, so it reaches the screen edges on wide screens too. */
private fun DrawScope.drawRoad(colors: SceneColors) {
    val left: Float = -SCENE_WIDTH * 2f
    drawRect(colors.soft, Offset(left, GROUND), Size(SCENE_WIDTH * 5f, SCENE_HEIGHT - GROUND))
    drawRect(colors.line, Offset(left, GROUND), Size(SCENE_WIDTH * 5f, 7f))
    var x: Float = left
    while (x < SCENE_WIDTH * 3f) {
        drawRoundRect(colors.card, Offset(x, GROUND + 26f), Size(44f, 6f), CornerRadius(3f))
        x += 88f
    }
}

private fun DrawScope.drawAuto(paths: ScenePaths, colors: SceneColors, drive: Float) {
    val outline: Stroke = Stroke(OUTLINE, join = StrokeJoin.Round, cap = StrokeCap.Round)
    drawPath(paths.canopy, colors.sun)
    drawPath(paths.canopy, colors.line, style = outline)
    drawPath(paths.rearOpening, colors.card)
    drawPath(paths.frontOpening, colors.card)
    FRIENDS.forEachIndexed { index: Int, x: Float -> drawPerson(x, -94f, if (index == 1) colors.body else colors.strong, colors) }
    drawPerson(128f, -90f, colors.line, colors)
    drawPath(paths.rearOpening, colors.line, style = outline)
    drawPath(paths.frontOpening, colors.line, style = outline)
    drawPath(paths.body, colors.body)
    drawPath(paths.body, colors.line, style = outline)
    drawRect(colors.sun, Offset(12f, -52f), Size(148f, 7f))
    drawCircle(colors.sun, 7f, Offset(178f, -46f))
    drawCircle(colors.line, 7f, Offset(178f, -46f), style = Stroke(3f))
    val angle: Float = (AUTO_STOP - AUTO_START) * drive / (WHEEL_RADIUS * AUTO_SCALE) * DEGREES_PER_RADIAN
    listOf(44f, 156f).forEach { x: Float -> drawWheel(x, angle, colors) }
}

private fun DrawScope.drawPerson(x: Float, y: Float, shirt: Color, colors: SceneColors) {
    drawRoundRect(shirt, Offset(x - 11f, y + 9f), Size(22f, 24f), CornerRadius(9f))
    drawCircle(colors.card, 9.5f, Offset(x, y))
    drawCircle(colors.line, 9.5f, Offset(x, y), style = Stroke(2.5f))
    drawArc(colors.line, 180f, 180f, true, Offset(x - 10f, y - 10.5f), Size(20f, 18f))
}

private fun DrawScope.drawWheel(x: Float, angle: Float, colors: SceneColors) {
    val center: Offset = Offset(x, -WHEEL_RADIUS)
    drawCircle(colors.line, WHEEL_RADIUS, center)
    drawCircle(colors.card, 9f, center)
    rotate(angle, center) {
        drawLine(colors.line, center - Offset(9f, 0f), center + Offset(9f, 0f), 3f)
        drawLine(colors.line, center - Offset(0f, 9f), center + Offset(0f, 9f), 3f)
    }
}

/** The bill pops up, then its three shares slide out from where it was, one per friend. */
private fun DrawScope.drawBill(bill: TextLayoutResult, share: TextLayoutResult, colors: SceneColors, now: Float, unit: Float) {
    val billScale: Float = stepProgress(now, BILL_START, POP_DURATION, EaseOutBack)
    val leaving: Float = stepProgress(now, SPLIT_START, POP_DURATION)
    if (billScale > 0f && leaving < 1f) {
        drawLabel(bill, Offset(AUTO_CENTER, BILL_Y + (SHARE_Y - BILL_Y) * leaving), billScale * (1f - leaving), colors.line, colors.card, unit)
    }
    FRIENDS.indices.forEach { index: Int ->
        val out: Float = stepProgress(now, SPLIT_START + index * SHARE_STAGGER, POP_DURATION, EaseOutBack)
        if (out > 0f) {
            val x: Float = AUTO_CENTER + (index - 1) * SHARE_SPREAD * out
            drawLabel(share, Offset(x, SHARE_Y), out, colors.pill, colors.onPill, unit)
        }
    }
}

/** Text is measured in pixels, so it is drawn at 1/[unit] to keep its real size inside the scaled picture. */
private fun DrawScope.drawLabel(text: TextLayoutResult, center: Offset, grow: Float, fill: Color, textColor: Color, unit: Float) {
    val width: Float = text.size.width / unit
    val height: Float = text.size.height / unit
    val pill: Size = Size(width + 32f, height + 14f)
    withTransform({ scale(grow, grow, center) }) {
        drawRoundRect(fill, center - Offset(pill.width / 2f, pill.height / 2f), pill, CornerRadius(pill.height / 2f))
        withTransform({
            translate(center.x - width / 2f, center.y - height / 2f)
            scale(1f / unit, 1f / unit, Offset.Zero)
        }) { drawText(text, textColor) }
    }
}
