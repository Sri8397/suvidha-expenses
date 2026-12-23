package com.just_sri.suvidha.expenses.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.components.Inter

enum class ThemePreference(val title: String, val subtitle: String? = null) {
    SYSTEM("System default", "Follow device appearance"),
    LIGHT("Light", null),
    DARK("Dark", null);

    companion object {
        fun from(value: String?): ThemePreference = when (value?.uppercase()) {
            "LIGHT" -> LIGHT
            "DARK" -> DARK
            else -> SYSTEM
        }
    }
}

typealias ThemeConfig = ThemePreference

private const val MAX_FONT_SCALE: Float = 1.15f

private fun SuvidhaColors.toColorScheme(): ColorScheme {
    val base: ColorScheme = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = green,
        onPrimary = onGreen,
        primaryContainer = mint,
        onPrimaryContainer = green,
        secondary = palette.secondary.base,
        onSecondary = palette.neutrals.background,
        tertiary = palette.accent.base,
        onTertiary = palette.neutrals.text,
        background = canvas,
        onBackground = ink,
        surface = cardSurface,
        onSurface = ink,
        surfaceVariant = surfaceMuted,
        onSurfaceVariant = muted,
        surfaceContainer = cardSurface,
        surfaceContainerLow = cardSurface,
        surfaceContainerHigh = cardSurface,
        surfaceContainerHighest = surfaceHover,
        surfaceContainerLowest = canvas,
        inverseSurface = ink,
        inverseOnSurface = canvas,
        outlineVariant = borderLight,
        outline = muted,
        // Every role is set from the style: Material's defaults are purple and would leak into chips, menus and elevated surfaces.
        secondaryContainer = if (isDark) lerp(canvas, palette.secondary.dark, 0.5f) else lerp(canvas, palette.secondary.base, 0.18f),
        onSecondaryContainer = ink,
        tertiaryContainer = if (isDark) lerp(canvas, palette.accent.dark, 0.5f) else lerp(canvas, palette.accent.light, 0.3f),
        onTertiaryContainer = ink,
        surfaceTint = green,
        inversePrimary = green,
        surfaceBright = cardSurface,
        surfaceDim = canvas,
        error = danger,
        onError = canvas,
        errorContainer = lerp(canvas, danger, 0.2f),
        onErrorContainer = ink,
        scrim = palette.neutrals.text,
    )
}

@Composable
fun SuvidhaTheme(
    themePref: ThemePreference = ThemePreference.SYSTEM,
    colorStyle: ColorStyle = ColorStyle.DEFAULT,
    darkTheme: Boolean = when (themePref) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    },
    content: @Composable () -> Unit,
) {
    val colors: SuvidhaColors = if (darkTheme) colorStyle.palette.darkColors() else colorStyle.palette.lightColors()
    val colorScheme: ColorScheme = colors.toColorScheme()

    val density: Density = LocalDensity.current
    val cappedDensity: Density = Density(density.density, minOf(density.fontScale, MAX_FONT_SCALE))
    CompositionLocalProvider(LocalSuvidhaColors provides colors, LocalDensity provides cappedDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography(
                bodyLarge = TextStyle(fontFamily = Inter, fontSize = 15.sp, lineHeight = 22.sp),
                bodyMedium = TextStyle(fontFamily = Inter, fontSize = 14.sp, lineHeight = 20.sp),
                labelLarge = TextStyle(fontFamily = Inter, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            ),
            content = content
        )
    }
}

