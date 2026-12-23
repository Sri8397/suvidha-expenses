package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.ColorStyle
import com.just_sri.suvidha.expenses.ui.theme.StylePalette
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.ThemePreference

@Composable
internal fun ThemeSelectionScreen(
    currentTheme: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    back: () -> Unit,
    currentStyle: ColorStyle = ColorStyle.DEFAULT,
    onSelectStyle: (ColorStyle) -> Unit = {}
): Unit {
    PageColumn {
        PageHeader("Theme", back)
        PageList {
            item {
                Text(
                    text = "Choose your preferred appearance.",
                    color = Muted,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
            item {
                Panel {
                    ThemePreference.entries.forEachIndexed { index: Int, pref: ThemePreference ->
                        val isTwoLine: Boolean = !pref.subtitle.isNullOrBlank()
                        val rowMinHeight: Dp = if (isTwoLine) 68.dp else 56.dp
                        LedgerRow(
                            title = pref.title,
                            subtitle = pref.subtitle,
                            avatar = false,
                            modifier = Modifier.defaultMinSize(minHeight = rowMinHeight),
                            onClick = {
                                onSelectTheme(pref)
                                back()
                            },
                            trailing = {
                                RadioButton(
                                    selected = currentTheme == pref,
                                    onClick = {
                                        onSelectTheme(pref)
                                        back()
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = Green,
                                        unselectedColor = Muted
                                    )
                                )
                            },
                            divider = index < ThemePreference.entries.lastIndex
                        )
                    }
                }
            }
            item { SectionHeading("Color style") }
            item { ColorStylePanel(currentStyle, onSelectStyle) }
        }
    }
}

@Composable
private fun ColorStylePanel(currentStyle: ColorStyle, onSelectStyle: (ColorStyle) -> Unit): Unit {
    Panel {
        ColorStyle.entries.forEachIndexed { index: Int, style: ColorStyle ->
            LedgerRow(
                title = style.title,
                subtitle = style.description,
                leading = { StyleSwatches(style.palette) },
                onClick = { onSelectStyle(style) },
                trailing = {
                    RadioButton(
                        selected = currentStyle == style,
                        onClick = { onSelectStyle(style) },
                        colors = RadioButtonDefaults.colors(selectedColor = Green, unselectedColor = Muted)
                    )
                },
                divider = index < ColorStyle.entries.lastIndex
            )
        }
    }
}

@Composable
private fun StyleSwatches(palette: StylePalette): Unit {
    Box(Modifier.size(width = SWATCH_STRIP_WIDTH, height = SWATCH_SIZE)) {
        listOf(palette.primary.base, palette.secondary.base, palette.accent.base).forEachIndexed { index: Int, color: Color ->
            Box(
                Modifier
                    .offset(x = SWATCH_STEP * index)
                    .size(SWATCH_SIZE)
                    .border(2.dp, palette.neutrals.background, CircleShape)
                    .padding(2.dp)
                    .background(color, CircleShape)
            )
        }
    }
}

private val SWATCH_SIZE: Dp = 24.dp
private val SWATCH_STEP: Dp = 14.dp
private val SWATCH_STRIP_WIDTH: Dp = 52.dp

@Composable
internal fun ThemeSelectionScreen(model: AppViewModel, back: () -> Unit): Unit {
    ThemeSelectionScreen(
        currentTheme = model.themePreference,
        onSelectTheme = { model.updateThemePreference(it) },
        back = back,
        currentStyle = model.colorStyle,
        onSelectStyle = { model.updateColorStyle(it) }
    )
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun ThemeSelectionScreenPreview(): Unit {
    SuvidhaTheme {
        ThemeSelectionScreen(
            currentTheme = ThemePreference.SYSTEM,
            onSelectTheme = {},
            back = {}
        )
    }
}
