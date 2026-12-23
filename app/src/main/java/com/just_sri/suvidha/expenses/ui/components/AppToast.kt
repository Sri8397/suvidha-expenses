package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.backup.BackupFormatException
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.StylePalette

internal val APP_TOAST_TOP_OFFSET: Dp = 6.dp
private val TOAST_MAX_WIDTH: Dp = 360.dp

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

@Composable
internal fun AppToast(message: String, isFailure: Boolean = false) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val palette: StylePalette = colors.palette
    val isError: Boolean = isFailure || isErrorMessage(message)
    val fill: Color = if (isError) colors.danger else colors.confirm
    Surface(
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = TOAST_MAX_WIDTH),
        shape = CircleShape,
        color = fill,
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                null,
                Modifier.size(16.dp),
                tint = palette.neutrals.background
            )
            Text(message, color = palette.neutrals.background, fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp)
        }
    }
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun AppToastPreview() {
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
        AppToast("Full ID copied!")
    }
}
