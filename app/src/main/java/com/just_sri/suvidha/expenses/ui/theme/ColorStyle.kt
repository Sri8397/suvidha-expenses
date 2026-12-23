package com.just_sri.suvidha.expenses.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Immutable
data class Tone(val base: Color, val light: Color, val dark: Color)

@Immutable
data class Neutrals(val background: Color, val text: Color, val textSecondary: Color, val card: Color = background)

/** Every colour a style may use. Screens never use a colour outside it; tints are mixes of these colours. */
@Immutable
data class StylePalette(val primary: Tone, val secondary: Tone, val accent: Tone, val confirm: Tone, val neutrals: Neutrals)

/** Failures and destructive actions. No palette has a red, so this one fixed red is shared by every style. */
private val FAILURE_RED_LIGHT: Color = Color(0xFFC83E37)
private val FAILURE_RED_DARK: Color = Color(0xFFFF7A70)

/** The colour styles offered in Settings. Values are exactly as designed; nothing else is added. */
enum class ColorStyle(val title: String, val description: String, val palette: StylePalette) {
    POP(
        "Pop",
        "Warm cream with white cards and a deep ink hero: lime for highlights and the main action, money owed in green, money you owe in red.",
        StylePalette(
            primary = Tone(Color(0xFF1F1B3A), Color(0xFFC6F432), Color(0xFF14112B)),
            secondary = Tone(Color(0xFF5E5A78), Color(0xFFB9B5D6), Color(0xFF14112B)),
            accent = Tone(Color(0xFFC6F432), Color(0xFFEAF9B8), Color(0xFF4F6300)),
            confirm = Tone(Color(0xFF1E7E48), Color(0xFF4CC37F), Color(0xFF14301F)),
            neutrals = Neutrals(Color(0xFFF3F0E8), Color(0xFF1F1B3A), Color(0xFF5E5A78), Color(0xFFFFFFFF)),
        ),
    ),
    MARIGOLD(
        "Marigold",
        "Daylight cream with sand cards and a charcoal hero: marigold for the main action, money owed in green, money you owe in terracotta.",
        StylePalette(
            primary = Tone(Color(0xFF1C1B18), Color(0xFFF5A623), Color(0xFF2E2D29)),
            secondary = Tone(Color(0xFF5F5C55), Color(0xFFB8B3A8), Color(0xFF2E2D29)),
            accent = Tone(Color(0xFFF5A623), Color(0xFFFBE3B6), Color(0xFF7A4A00)),
            confirm = Tone(Color(0xFF1E7E48), Color(0xFF4CC37F), Color(0xFF14301F)),
            neutrals = Neutrals(Color(0xFFFAF7F0), Color(0xFF1C1B18), Color(0xFF5F5C55), Color(0xFFF3EFE6)),
        ),
    ),
    EMERALD_LEDGER(
        "Emerald Ledger",
        "Deep emerald greens for growth and stability, with warm neutrals for daily tracking.",
        StylePalette(
            primary = Tone(Color(0xFF1B7A5A), Color(0xFF2EAD80), Color(0xFF0F4F3A)),
            secondary = Tone(Color(0xFF2D6A8F), Color(0xFF4A9BC2), Color(0xFF1A3F57)),
            accent = Tone(Color(0xFFF4A623), Color(0xFFF7C46A), Color(0xFFC07D0A)),
            confirm = Tone(Color(0xFF2D6A8F), Color(0xFF4A9BC2), Color(0xFF1A3F57)),
            neutrals = Neutrals(Color(0xFFF5F7F5), Color(0xFF1A2420), Color(0xFF5A6E68)),
        ),
    ),
    SLATE_VIOLET(
        "Slate & Violet",
        "Deep slate for local-first privacy, with a soft violet for the encrypted layer beneath.",
        StylePalette(
            primary = Tone(Color(0xFF4C5F8A), Color(0xFF7389BE), Color(0xFF2A3550)),
            secondary = Tone(Color(0xFF6B4E9B), Color(0xFF9A7DC8), Color(0xFF2A3550)),
            accent = Tone(Color(0xFF3DBFA8), Color(0xFF72D9C9), Color(0xFF227A6D)),
            confirm = Tone(Color(0xFF6B4E9B), Color(0xFF9A7DC8), Color(0xFF2A3550)),
            neutrals = Neutrals(Color(0xFFF4F5F9), Color(0xFF1C1E2E), Color(0xFF636B8A)),
        ),
    ),
    WARM_COPPER(
        "Warm Copper",
        "Terracotta and copper that make splitting feel friendly, on soft off-white backgrounds.",
        StylePalette(
            primary = Tone(Color(0xFFC0633A), Color(0xFFE08A65), Color(0xFF7A3218)),
            secondary = Tone(Color(0xFF8A7355), Color(0xFFB5A07D), Color(0xFF7A3218)),
            accent = Tone(Color(0xFF4A90A4), Color(0xFF79BDD1), Color(0xFF2E6070)),
            confirm = Tone(Color(0xFF4A90A4), Color(0xFF79BDD1), Color(0xFF2E6070)),
            neutrals = Neutrals(Color(0xFFFBF7F2), Color(0xFF231812), Color(0xFF7A6558)),
        ),
    );

    companion object {
        val DEFAULT: ColorStyle = POP

        fun from(value: String?): ColorStyle = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}

/** [fraction] of [over] mixed into [base]: tints stay inside the palette instead of adding new colours. */
private fun mix(base: Color, over: Color, fraction: Float): Color = lerp(base, over, fraction)

fun StylePalette.lightColors(): SuvidhaColors = SuvidhaColors(
    canvas = neutrals.background,
    cardSurface = neutrals.card,
    surfaceMuted = mix(neutrals.background, primary.base, 0.06f),
    surfaceHover = mix(neutrals.background, primary.base, 0.10f),
    ink = neutrals.text,
    muted = neutrals.textSecondary,
    green = primary.base,
    onGreen = neutrals.background,
    mint = mix(neutrals.background, primary.light, 0.18f),
    borderLight = mix(neutrals.background, neutrals.textSecondary, 0.18f),
    danger = FAILURE_RED_LIGHT,
    confirm = confirm.base,
    isDark = false,
    palette = this,
)

fun StylePalette.darkColors(): SuvidhaColors = SuvidhaColors(
    canvas = neutrals.text,
    cardSurface = mix(neutrals.text, neutrals.textSecondary, 0.15f),
    surfaceMuted = mix(neutrals.text, neutrals.textSecondary, 0.08f),
    surfaceHover = mix(neutrals.text, neutrals.textSecondary, 0.25f),
    ink = neutrals.background,
    muted = mix(neutrals.textSecondary, neutrals.background, 0.45f),
    green = primary.light,
    onGreen = neutrals.text,
    mint = mix(neutrals.text, primary.dark, 0.55f),
    borderLight = mix(neutrals.text, neutrals.textSecondary, 0.35f),
    danger = FAILURE_RED_DARK,
    confirm = confirm.light,
    isDark = true,
    palette = this,
)
