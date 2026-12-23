package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.runtime.remember
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

private const val BOX_WIDTH: Float = 660f
private const val BOX_HEIGHT: Float = 200f
private const val FLOOR: Float = 182f
private const val PEOPLE_GAP: Float = 78f
private const val PLAY_MILLIS: Int = 700
private const val MAX_PEOPLE: Int = 5
private const val MAX_BILL_DOTS: Int = 4
private const val MAX_BADGE_COUNT: Int = 99
private const val BELL_SCALE: Float = 1.3f
private const val HILL_ALPHA: Float = 0.06f

/** The tints a scene is drawn with, all mixed from the hero's own colours. */
private class Paint(val soft: Color, val strong: Color, val line: Color, val accent: Color, val body: Color, val back: Color, val onAccent: Color)

/** A small picture along the bottom of an ink hero. It grows in once and screen readers skip it. */
@Composable
private fun HeroCanvas(hero: InkHeroColors, modifier: Modifier, draw: DrawScope.(Paint, Float) -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val paint = Paint(lerp(hero.background, hero.text, 0.12f), lerp(hero.background, hero.text, 0.24f), hero.text, colors.palette.accent.base,
        colors.palette.confirm.light, hero.background, colors.palette.neutrals.text)
    val time: () -> Float = rememberPlayTime(PLAY_MILLIS)
    Canvas(modifier.fillMaxWidth().aspectRatio(BOX_WIDTH / BOX_HEIGHT)) {
        val grow: Float = stepProgress(time(), 0f, PLAY_MILLIS.toFloat())
        scale(size.width / BOX_WIDTH, Offset.Zero) {
            drawCircle(paint.accent, 26f, Offset(584f, 46f + 30f * (1f - grow)))
            drawCloud(paint.soft, 40f, 56f)
            drawRoundRect(paint.soft, Offset(-40f, FLOOR), Size(BOX_WIDTH + 80f, 40f))
            drawRect(paint.line, Offset(-40f, FLOOR), Size(BOX_WIDTH + 80f, 5f))
            draw(paint, grow)
        }
    }
}

/** Friends standing under an arc: one per colour in [shirts], with a flag for a group trip. */
@Composable
internal fun PeopleScene(hero: InkHeroColors, shirts: List<Color>, modifier: Modifier = Modifier, hasFlag: Boolean = false, badge: SceneBadge? = null, bills: Int = 0) {
    val label: TextLayoutResult? = badge?.let { rememberSceneText(it.text, 32) }
    val shown: List<Color> = shirts.take(MAX_PEOPLE)
    HeroCanvas(hero, modifier) { paint: Paint, grow: Float ->
        val start: Float = 330f - PEOPLE_GAP * (shown.size - 1) / 2f
        if (hasFlag) {
            drawRect(paint.line, Offset(327f, 48f), Size(6f, FLOOR - 48f))
            drawRoundRect(paint.accent, Offset(333f, 50f), Size(52f * grow, 30f), CornerRadius(6f))
        } else {
            drawArc(paint.strong, 180f, 180f * grow, false, Offset(start, 74f), Size(PEOPLE_GAP * (shown.size - 1), 110f), style = Stroke(5f))
            val fill: Color = badge?.tone ?: paint.accent
            drawCircle(fill, 24f * grow, Offset(330f, 74f))
            if (label == null) drawCircle(paint.onAccent, 6f * grow, Offset(330f, 74f)) else drawCentered(label, paint.onAccent, Offset(330f, 74f), grow)
        }
        repeat(minOf(bills, MAX_BILL_DOTS)) { drawCircle(if (it % 2 == 0) paint.accent else paint.line, 6f * grow, Offset(208f + 36f * it, 40f + 14f * (it % 2))) }
        shown.forEachIndexed { index: Int, shirt: Color -> drawStanding(start + PEOPLE_GAP * index, shirt, paint, grow) }
    }
}

/** One person beside a locked phone: the identity lives on this device. */
@Composable
internal fun ProfileScene(hero: InkHeroColors, modifier: Modifier = Modifier) {
    HeroCanvas(hero, modifier) { paint: Paint, grow: Float ->
        drawTree(150f, paint)
        drawTree(512f, paint)
        drawStanding(262f, paint.body, paint, grow)
        translate(350f, FLOOR - 126f * grow) {
            drawRoundRect(paint.line, Offset.Zero, Size(80f, 126f), CornerRadius(14f))
            drawRoundRect(paint.back, Offset(8f, 12f), Size(64f, 100f), CornerRadius(8f))
            drawArc(paint.accent, 180f, 180f, false, Offset(27f, 40f), Size(26f, 34f), style = Stroke(6f))
            drawRoundRect(paint.accent, Offset(20f, 56f), Size(40f, 32f), CornerRadius(7f))
        }
        drawCircle(paint.body, 17f * grow, Offset(434f, 58f))
    }
}

/** A bell between two trees; while something is unread it rings and carries the count. */
@Composable
internal fun AlertScene(hero: InkHeroColors, unread: Int, modifier: Modifier = Modifier) {
    val count: TextLayoutResult = rememberSceneText(if (unread > MAX_BADGE_COUNT) "$MAX_BADGE_COUNT+" else "$unread", 20)
    val badge: Color = LocalSuvidhaColors.current.danger
    HeroCanvas(hero, modifier) { paint: Paint, grow: Float ->
        listOf(-60f to 150f, 120f to 122f, 330f to 140f, 530f to 118f).forEach { (x: Float, top: Float) ->
            drawPath(Path().apply { moveTo(x - 170f, FLOOR); lineTo(x, top); lineTo(x + 170f, FLOOR); close() }, paint.line.copy(alpha = HILL_ALPHA))
        }
        scale(BELL_SCALE, BELL_SCALE, Offset(330f, FLOOR)) {
            drawCircle(paint.line, 9f, Offset(330f, 58f))
            drawArc(paint.accent, 180f, 180f, true, Offset(290f, 66f), Size(80f, 90f))
            drawRect(paint.accent, Offset(290f, 110f), Size(80f, 40f * grow))
            drawRoundRect(paint.accent, Offset(276f, 144f), Size(108f, 14f), CornerRadius(7f))
            drawCircle(paint.line, 11f, Offset(330f, 170f))
            if (unread > 0) {
                listOf(232f to 26f, 206f to 46f).forEach { (left: Float, height: Float) ->
                    listOf(left to 140f, 660f - left - 40f to -40f).forEach { (x: Float, start: Float) ->
                        drawArc(paint.accent, start, 80f, false, Offset(x, 108f - height), Size(40f, 2f * height), alpha = grow, style = Stroke(5f, cap = StrokeCap.Round))
                    }
                }
                drawCircle(badge, 20f * grow, Offset(380f, 74f))
                drawCentered(count, paint.line, Offset(380f, 74f), grow)
            }
        }
    }
}

/** A calendar page and one bar per category; snow falls in the winter months. */
@Composable
internal fun MonthScene(hero: InkHeroColors, bars: List<Pair<Color, Float>>, month: String, season: String, modifier: Modifier = Modifier) {
    val name: TextLayoutResult = rememberSceneText(month, 26)
    HeroCanvas(hero, modifier) { paint: Paint, grow: Float ->
        drawTree(72f, paint)
        drawTree(540f, paint)
        drawRoundRect(paint.line, Offset(170f, 74f), Size(112f, 108f), CornerRadius(14f))
        drawRoundRect(paint.accent, Offset(170f, 74f), Size(112f, 30f), CornerRadius(14f))
        drawCentered(name, paint.onAccent, Offset(226f, 90f), 1f)
        repeat(8) { drawCircle(if (it == 5) paint.body else paint.strong, 7f, Offset(192f + 23f * (it % 4), 130f + 26f * (it / 4))) }
        bars.take(6).forEachIndexed { index: Int, bar: Pair<Color, Float> ->
            val height: Float = (24f + 92f * bar.second) * grow
            drawRoundRect(bar.first, Offset(322f + 34f * index, FLOOR - height), Size(24f, height), CornerRadius(8f))
        }
        drawWeather(season, paint, grow)
    }
}

/** The receipt of money spent, or the jar that money earned drops into. */
@Composable
internal fun EntryScene(hero: InkHeroColors, isIncome: Boolean, amount: String, modifier: Modifier = Modifier) {
    val label: TextLayoutResult = rememberSceneText(amount, 36)
    HeroCanvas(hero, modifier) { paint: Paint, grow: Float ->
        if (isIncome) {
            drawRoundRect(paint.body, Offset(284f, 92f), Size(92f, 90f), CornerRadius(28f))
            drawRoundRect(paint.accent, Offset(296f, 78f), Size(68f, 16f), CornerRadius(8f))
            drawCircle(paint.accent, 17f, Offset(330f, 24f + 112f * grow))
            drawPill(label, Offset(470f, 92f), paint.accent, paint.onAccent, grow)
        } else {
            drawRoundRect(paint.line, Offset(272f, 36f), Size(116f, FLOOR - 36f), CornerRadius(8f))
            drawRoundRect(paint.accent, Offset(290f, 56f), Size(44f, 10f), CornerRadius(5f))
            listOf(84f to 80f, 102f to 54f, 120f to 68f).forEach { (y: Float, width: Float) -> drawRoundRect(paint.back.copy(alpha = 0.3f), Offset(290f, y), Size(width * grow, 8f), CornerRadius(4f)) }
            drawRoundRect(paint.body, Offset(166f, 130f), Size(80f, 52f), CornerRadius(10f))
            drawRect(paint.line, Offset(168f, 144f), Size(76f, 9f))
            drawPill(label, Offset(330f, 156f), paint.body, paint.back, grow)
        }
    }
}

/** What sits in the middle of two or more people: a coin while money is owed, a tick once settled. */
internal data class SceneBadge(val text: String, val tone: Color)

/** Text is measured in pixels; the canvas is in view-box units, so it is drawn back at its own size. */
@Composable
private fun rememberSceneText(text: String, sizeUnits: Int): TextLayoutResult {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val style: TextStyle = LocalTextStyle.current.copy(fontSize = with(LocalDensity.current) { sizeUnits.toFloat().toSp() }, fontWeight = FontWeight.Bold)
    return remember(measurer, style, text) { measurer.measure(text, style) }
}

private fun DrawScope.drawCentered(text: TextLayoutResult, color: Color, center: Offset, grow: Float) {
    scale(grow, grow, center) { drawText(text, color, Offset(center.x - text.size.width / 2f, center.y - text.size.height / 2f)) }
}

private fun DrawScope.drawPill(text: TextLayoutResult, center: Offset, fill: Color, color: Color, grow: Float) {
    val pill: Size = Size(text.size.width + 34f, text.size.height + 12f)
    scale(grow, grow, center) { drawRoundRect(fill, center - Offset(pill.width / 2f, pill.height / 2f), pill, CornerRadius(pill.height / 2f)) }
    drawCentered(text, color, center, grow)
}

/** Snow in winter, a bright sun in summer, rain in the monsoon and falling leaves in autumn. */
private fun DrawScope.drawWeather(season: String, paint: Paint, grow: Float) {
    when (season) {
        "Winter" -> SNOW.forEach { drawCircle(paint.line, 4f, Offset(it.x, it.y * grow)) }
        "Summer" -> repeat(8) { rotate(45f * it, Offset(584f, 46f)) { drawRoundRect(paint.accent, Offset(582f, 46f - 46f * grow), Size(4f, 12f), CornerRadius(2f)) } }
        "Monsoon" -> SNOW.forEach { drawLine(paint.body, Offset(it.x, it.y * grow), Offset(it.x - 6f, it.y * grow + 16f), 4f) }
        else -> SNOW.forEachIndexed { index: Int, leaf: Offset -> rotate(35f * index, leaf) { drawOval(if (index % 2 == 0) paint.accent else paint.body, Offset(leaf.x - 8f, leaf.y * grow - 4f), Size(16f, 8f)) } }
    }
}

private val SNOW: List<Offset> = listOf(Offset(70f, 30f), Offset(150f, 62f), Offset(236f, 34f), Offset(318f, 56f), Offset(420f, 22f), Offset(486f, 70f), Offset(628f, 108f))

private fun DrawScope.drawStanding(x: Float, shirt: Color, paint: Paint, grow: Float) {
    translate(x, FLOOR + 90f * (1f - grow)) {
        drawRoundRect(shirt, Offset(-18f, -52f), Size(36f, 52f), CornerRadius(14f))
        drawCircle(paint.line, 17f, Offset(0f, -68f))
        drawArc(paint.back, 180f, 180f, true, Offset(-17f, -85f), Size(34f, 30f))
    }
}

private fun DrawScope.drawTree(x: Float, paint: Paint) {
    drawRect(paint.strong, Offset(x - 3f, FLOOR - 50f), Size(6f, 50f))
    drawCircle(paint.strong, 22f, Offset(x, FLOOR - 56f))
}

private fun DrawScope.drawCloud(color: Color, x: Float, y: Float) {
    drawRoundRect(color, Offset(x, y - 16f), Size(96f, 18f), CornerRadius(9f))
    drawCircle(color, 22f, Offset(x + 54f, y - 18f))
    drawCircle(color, 14f, Offset(x + 26f, y - 14f))
}
