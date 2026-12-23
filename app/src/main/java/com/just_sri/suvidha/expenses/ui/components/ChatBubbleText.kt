package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

private val META_GAP = 8.dp

private class TextLayoutHolder {
    var result: TextLayoutResult? = null
}

/**
 * Chat text with its time/status tucked onto the end of the last line when it fits, or on its own line otherwise.
 * The bubble shrinks to the longest line instead of taking the full maximum width.
 */
@Composable
internal fun ChatBubbleText(text: String, color: Color, meta: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val holder: TextLayoutHolder = remember { TextLayoutHolder() }
    Layout(
        content = {
            Text(text, color = color, fontSize = 14.sp, lineHeight = 20.sp, onTextLayout = { holder.result = it })
            meta()
        },
        modifier = modifier
    ) { measurables: List<Measurable>, constraints: Constraints ->
        measureBubble(measurables, constraints, holder)
    }
}

private fun MeasureScope.measureBubble(measurables: List<Measurable>, constraints: Constraints, holder: TextLayoutHolder): MeasureResult {
    val looseConstraints: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val textPlaceable: Placeable = measurables[0].measure(looseConstraints)
    val metaPlaceable: Placeable = measurables[1].measure(looseConstraints)
    val layout: TextLayoutResult = holder.result ?: return layout(textPlaceable.width, textPlaceable.height) { textPlaceable.place(0, 0) }
    val gap: Int = META_GAP.roundToPx()
    val widestLine: Int = (0 until layout.lineCount).maxOf { ceil(layout.getLineRight(it)).toInt() }
    val lastLineWidth: Int = ceil(layout.getLineRight(layout.lineCount - 1)).toInt()
    val isInline: Boolean = lastLineWidth + gap + metaPlaceable.width <= looseConstraints.maxWidth
    val width: Int = if (isInline) maxOf(widestLine, lastLineWidth + gap + metaPlaceable.width) else maxOf(widestLine, metaPlaceable.width)
    val height: Int = if (isInline) maxOf(textPlaceable.height, metaPlaceable.height) else textPlaceable.height + metaPlaceable.height
    return layout(width.coerceAtLeast(constraints.minWidth), height) {
        textPlaceable.place(0, 0)
        metaPlaceable.place(width - metaPlaceable.width, height - metaPlaceable.height)
    }
}
