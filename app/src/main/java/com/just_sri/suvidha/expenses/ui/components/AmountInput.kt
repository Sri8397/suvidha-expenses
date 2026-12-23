package com.just_sri.suvidha.expenses.ui.components

import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import kotlinx.coroutines.delay

private const val AUTO_FOCUS_DELAY_MS: Long = 150L
private const val LONG_AMOUNT_LENGTH: Int = 9
private const val MAX_AMOUNT_DIGITS: Int = 12
private val AMOUNT_TEXT_SIZE: TextUnit = 36.sp
private val LONG_AMOUNT_TEXT_SIZE: TextUnit = 28.sp
private val AMOUNT_HEIGHT: Dp = 68.dp

/**
 * The big amount field of the add-expense sheet. It takes focus as soon as it appears so the numeric keypad is
 * already open; the cursor is the style's accent colour.
 */
@Composable
internal fun AmountInput(value: String, onChange: (String) -> Unit, fractionDigits: Int, modifier: Modifier = Modifier) {
    val focusRequester: FocusRequester = remember { FocusRequester() }
    val amountSize: TextUnit = if (value.length > LONG_AMOUNT_LENGTH) LONG_AMOUNT_TEXT_SIZE else AMOUNT_TEXT_SIZE
    LaunchedEffect(Unit) {
        delay(AUTO_FOCUS_DELAY_MS)
        runCatching { focusRequester.requestFocus() }
    }
    BasicTextField(
        value = value,
        onValueChange = { typed: String -> onChange(sanitizeAmount(typed, fractionDigits)) },
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester).semantics { contentDescription = "Amount" },
        singleLine = true,
        textStyle = TextStyle(color = Ink, fontSize = amountSize, fontWeight = FontWeight.Bold),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        cursorBrush = SolidColor(LocalSuvidhaColors.current.palette.accent.base),
        decorationBox = { inner: @Composable () -> Unit -> AmountFrame(value.isEmpty(), amountSize, inner) },
    )
}

@Composable
private fun AmountFrame(isEmpty: Boolean, amountSize: TextUnit, inner: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = Ui.FieldRadius, color = Canvas, border = BorderStroke(1.dp, BorderLight)) {
        Box(Modifier.heightIn(min = AMOUNT_HEIGHT).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            if (isEmpty) Text("0", color = Muted, fontSize = amountSize, fontWeight = FontWeight.Bold)
            inner()
        }
    }
}

/** Keeps only what can be a valid amount: digits and at most [fractionDigits] after one point. */
internal fun sanitizeAmount(input: String, fractionDigits: Int): String =
    input.replace(',', '.').fold("") { current: String, char: Char -> keypadValue(current, char.toString(), fractionDigits) }

internal fun keypadValue(current: String, key: String, fractionDigits: Int): String = when {
    key == "delete" -> current.dropLast(1)
    key == "." -> if (fractionDigits > 0 && '.' !in current) current.ifBlank { "0" } + "." else current
    key.length != 1 || key[0] !in '0'..'9' -> current
    current.count { it.isDigit() } >= MAX_AMOUNT_DIGITS -> current
    '.' in current && current.substringAfter('.').length >= fractionDigits -> current
    current == "0" -> key
    else -> current + key
}
