package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ENTRANCE_RISE: Dp = 16.dp
private const val ENTRANCE_DURATION: Float = 600f
private const val PAGE_DURATION: Int = 280
private const val COUNT_DURATION: Int = 700
private const val DROP_DURATION: Int = 320
private const val DROP_DISTANCE: Float = 1.15f

/** How far a step that starts at [start] has come at [time], from 0 to 1 (an overshooting [easing] may pass 1). */
internal fun stepProgress(time: Float, start: Float, duration: Float, easing: Easing = EaseOutCubic): Float =
    easing.transform(((time - start) / duration).coerceIn(0f, 1f))

/** The amount to show while counting from [from] to [to]; exactly [to] at the end, so no rounding is left behind. */
internal fun countedAmount(from: Double, to: Double, progress: Float): Double = if (progress >= 1f) to else from + (to - from) * progress

/** Milliseconds since this first appeared, up to [duration]. It plays once, survives rotation, and ends at once when the phone removes animations. */
@Composable
internal fun rememberPlayTime(duration: Int): () -> Float {
    var isPlayed: Boolean by rememberSaveable { mutableStateOf(false) }
    val clock: Animatable<Float, AnimationVector1D> = remember { Animatable(if (isPlayed) duration.toFloat() else 0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(duration.toFloat(), tween(duration, easing = LinearEasing))
        isPlayed = true
    }
    return clock::value
}

/** Fades in while moving up into place. The element can be tapped from the first frame. */
internal fun Modifier.riseIn(time: () -> Float, start: Float = 0f, duration: Float = ENTRANCE_DURATION): Modifier = graphicsLayer {
    val progress: Float = stepProgress(time(), start, duration)
    alpha = progress
    translationY = ENTRANCE_RISE.toPx() * (1f - progress)
}

/** The one entrance every page uses. */
@Composable
internal fun Modifier.pageEntrance(): Modifier = riseIn(rememberPlayTime(PAGE_DURATION), duration = PAGE_DURATION.toFloat())

/** [target], counted up from the amount that was on screen before. */
@Composable
internal fun rememberCountedAmount(target: Double): Double {
    var from: Double by rememberSaveable { mutableDoubleStateOf(0.0) }
    val progress: Animatable<Float, AnimationVector1D> = remember(target) { Animatable(if (from == target) 1f else 0f) }
    LaunchedEffect(target) {
        progress.animateTo(1f, tween(COUNT_DURATION, easing = EaseOutCubic))
        from = target
    }
    return countedAmount(from, target, progress.value)
}

/** Drops in from above its own place with a small overshoot, for the alert banner. */
@Composable
internal fun Modifier.dropIn(): Modifier {
    val time: () -> Float = rememberPlayTime(DROP_DURATION)
    return graphicsLayer {
        val progress: Float = stepProgress(time(), 0f, DROP_DURATION.toFloat(), EaseOutBack)
        alpha = progress.coerceIn(0f, 1f)
        translationY = -DROP_DISTANCE * size.height * (1f - progress)
    }
}
