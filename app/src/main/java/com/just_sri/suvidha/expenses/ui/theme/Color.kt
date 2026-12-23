package com.just_sri.suvidha.expenses.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The semantic colours screens use, all derived from the chosen [ColorStyle] (see `lightColors` / `darkColors`). */
@Immutable
data class SuvidhaColors(
    val canvas: Color,
    val cardSurface: Color,
    val surfaceMuted: Color,
    val surfaceHover: Color,
    val ink: Color,
    val muted: Color,
    val green: Color,
    val onGreen: Color,
    val mint: Color,
    val borderLight: Color,
    val danger: Color,
    val confirm: Color,
    val isDark: Boolean,
    val palette: StylePalette,
)

val LocalSuvidhaColors = staticCompositionLocalOf { ColorStyle.DEFAULT.palette.lightColors() }
