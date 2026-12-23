package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.material.icons.outlined.Check
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.backup.BackupFormatException
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.StylePalette

internal val APP_TOAST_TOP_OFFSET: Dp = 6.dp
private const val DETAIL_SEPARATOR: String = " · "

private val ERROR_PREFIXES: List<String> = listOf("Couldn", "Could not", "Enter", "Choose", "Check", "Not ", "Failed", "Unable", "Only ", "You can only")

/**
 * Text to show for a caught failure. The app's own failures (rule violations, `error()`, `require()`, backup
 * format) carry a sentence written for people; anything else is an internal error, so the plain [fallback] is shown.
 */
internal fun failureText(failure: Exception, fallback: String): String {
    val isAppMessage: Boolean = failure is IllegalStateException || failure is IllegalArgumentException || failure is BackupFormatException
    return if (isAppMessage) failure.message?.takeIf { it.isNotBlank() } ?: fallback else fallback
}

/** Messages the app writes for a problem. Success messages never start with these words. */
internal fun isErrorMessage(message: String): Boolean = ERROR_PREFIXES.any { message.startsWith(it) }

/** A save, refresh or failure message, on the same card as an alert. */
@Composable
internal fun AppToast(message: String, isFailure: Boolean = false, onClose: () -> Unit = {}) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val palette: StylePalette = colors.palette
    val isError: Boolean = isFailure || isErrorMessage(message)
    val title: String = message.substringBefore(DETAIL_SEPARATOR)
    val detail: String? = message.substringAfter(DETAIL_SEPARATOR, "").ifEmpty { null }
    NoticeCard(title, detail, { ColorTile(if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.Check,
        if (isError) colors.danger else colors.confirm, palette.neutrals.background) }, onClose, Modifier.dropIn())
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun AppToastPreview() {
    AppToast("Full ID copied!")
}
