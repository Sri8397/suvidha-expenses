package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as DrawCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val AMBIENT_CYCLE_MILLIS: Int = 14_000
private const val AMBIENT_DRIFT: Float = 0.08f
private const val AMBIENT_ALPHA: Float = 0.22f
private const val TWO_PI: Float = (2 * PI).toFloat()
private const val HERO_HEIGHT_DP: Int = 410
private const val DESIGN_SCREEN_HEIGHT_DP: Int = 844
private const val DESIGN_SCREEN_WIDTH_DP: Int = 390
private const val MIN_HERO_SCALE: Float = 0.6f
private const val HERO_BOTTOM_RADIUS_DP: Int = 64
private const val LOGO_SIZE_DP: Int = 84
private const val LOGO_CORNER_DP: Int = 24
private const val LOGO_SHADOW_DP: Int = 14
private const val LOGO_TOP_DP: Int = 128
private const val WORDMARK_TOP_DP: Int = 14
private const val WORDMARK_SIZE_SP: Int = 46
private const val WORDMARK_LINE_SP: Int = 50
private const val WORDMARK_TRACKING_SP: Float = -1.8f
private const val MIN_SECTION_GAP_DP: Int = 24
private const val CONTENT_TOP_DP: Int = 36
private const val CONTENT_BOTTOM_DP: Int = 32
private const val CONTENT_HORIZONTAL_DP: Int = 24
private const val TITLE_SIZE_SP: Int = 26
private const val TITLE_LINE_SP: Int = 34
private const val TITLE_TRACKING_SP: Float = -0.4f
private const val TAGLINE_TOP_DP: Int = 10
private const val TAGLINE_SIZE_SP: Int = 17
private const val TAGLINE_LINE_SP: Int = 24
private const val TAGLINE_TRACKING_SP: Float = 0.4f
private const val BUTTON_GAP_DP: Int = 12
private const val BUTTON_RADIUS_DP: Int = 16
private const val PRIMARY_HEIGHT_DP: Int = 54
private const val SECONDARY_HEIGHT_DP: Int = 52
private const val PRIMARY_TEXT_SP: Int = 16
private const val SECONDARY_TEXT_SP: Int = 15
private const val NOTE_TOP_DP: Int = 4
private const val NOTE_SIZE_SP: Int = 12
private const val NOTE_LINE_SP: Int = 18
private const val SECONDARY_BORDER_DP: Int = 1
private const val PRIMARY_SHADOW_DP: Int = 8

private data class AmbientBlob(val anchorX: Float, val anchorY: Float, val radiusFraction: Float, val phaseOffset: Float)

private val AMBIENT_BLOBS: List<AmbientBlob> = listOf(
    AmbientBlob(anchorX = 0.15f, anchorY = 0.2f, radiusFraction = 0.45f, phaseOffset = 0f),
    AmbientBlob(anchorX = 0.85f, anchorY = 0.35f, radiusFraction = 0.4f, phaseOffset = 0.33f),
    AmbientBlob(anchorX = 0.5f, anchorY = 0.85f, radiusFraction = 0.5f, phaseOffset = 0.66f)
)

private data class LandingPalette(
    val background: Color,
    val hero: Color,
    val heroText: Color,
    val title: Color,
    val tagline: Color,
    val primaryFill: Color,
    val primaryText: Color,
    val secondaryFill: Color,
    val secondaryBorder: Color,
    val secondaryText: Color,
    val note: Color
)

/** Builds the landing roles from [colors]; only the hero fill differs by mode, as the design's deepest green. */
private fun buildLandingPalette(colors: SuvidhaColors): LandingPalette = LandingPalette(
    background = colors.canvas,
    hero = if (colors.isDark) colors.palette.primary.dark else colors.green,
    heroText = colors.palette.neutrals.background,
    title = colors.ink,
    tagline = colors.green,
    primaryFill = colors.green,
    primaryText = colors.onGreen,
    secondaryFill = colors.cardSurface,
    secondaryBorder = colors.borderLight,
    secondaryText = colors.ink,
    note = colors.muted
)

@Composable
internal fun LandingAmbientBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "landing-ambient")
    val progress: Float by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(AMBIENT_CYCLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "landing-ambient-progress"
    )
    val tint: Color = MaterialTheme.colorScheme.primary
    DrawCanvas(modifier.fillMaxSize()) {
        AMBIENT_BLOBS.forEach { blob -> drawAmbientBlob(blob, progress, tint) }
    }
}

private fun DrawScope.drawAmbientBlob(blob: AmbientBlob, progress: Float, tint: Color) {
    val angle: Float = (progress + blob.phaseOffset) * TWO_PI
    val center = Offset(
        x = size.width * (blob.anchorX + AMBIENT_DRIFT * sin(angle)),
        y = size.height * (blob.anchorY + AMBIENT_DRIFT * cos(angle))
    )
    val radius: Float = size.minDimension * blob.radiusFraction
    val glow: Brush = Brush.radialGradient(
        colors = listOf(tint.copy(alpha = AMBIENT_ALPHA), Color.Transparent),
        center = center,
        radius = radius
    )
    drawCircle(brush = glow, radius = radius, center = center)
}

@Composable
internal fun LandingScreen(onGetStarted: () -> Unit, onRestore: () -> Unit) {
    val palette: LandingPalette = buildLandingPalette(LocalSuvidhaColors.current)
    BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
        val screenHeight: Dp = maxHeight
        val heroScale: Float = minOf(screenHeight.value / DESIGN_SCREEN_HEIGHT_DP, maxWidth.value / DESIGN_SCREEN_WIDTH_DP).coerceIn(MIN_HERO_SCALE, 1f)
        val heroHeight: Dp = (HERO_HEIGHT_DP * heroScale).dp
        LandingAmbientBackground()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            LandingHero(palette, heroScale, heroHeight)
            LandingActions(palette, Modifier.defaultMinSize(minHeight = screenHeight - heroHeight), onGetStarted, onRestore)
        }
    }
}

@Composable
private fun LandingHero(palette: LandingPalette, scale: Float, height: Dp) {
    val heroShape = RoundedCornerShape(bottomStart = HERO_BOTTOM_RADIUS_DP.dp, bottomEnd = HERO_BOTTOM_RADIUS_DP.dp)
    val logoShape = RoundedCornerShape(LOGO_CORNER_DP.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(heroShape)
            .background(palette.hero)
    ) {
        Box(Modifier.requiredWidth(DESIGN_SCREEN_WIDTH_DP.dp).wrapContentHeight(Alignment.Top, unbounded = true).height(HERO_HEIGHT_DP.dp).graphicsLayer {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0f)
        }) {
        LandingStickers()
        Column(Modifier.align(Alignment.TopCenter).padding(top = LOGO_TOP_DP.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = "Suvidha logo",
                modifier = Modifier.size(LOGO_SIZE_DP.dp).shadow(LOGO_SHADOW_DP.dp, logoShape).clip(logoShape)
            )
            Text(
                "suvidha.",
                modifier = Modifier.padding(top = WORDMARK_TOP_DP.dp),
                color = palette.heroText,
                fontSize = WORDMARK_SIZE_SP.sp,
                lineHeight = WORDMARK_LINE_SP.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = WORDMARK_TRACKING_SP.sp
            )
        }
        }
    }
}

@Composable
private fun LandingActions(palette: LandingPalette, modifier: Modifier, onGetStarted: () -> Unit, onRestore: () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = CONTENT_HORIZONTAL_DP.dp, top = CONTENT_TOP_DP.dp, end = CONTENT_HORIZONTAL_DP.dp, bottom = CONTENT_BOTTOM_DP.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LandingHeadline(palette)
        Spacer(Modifier.height(MIN_SECTION_GAP_DP.dp))
        LandingButtons(palette, onGetStarted, onRestore)
    }
}

@Composable
private fun LandingHeadline(palette: LandingPalette) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Smart Money and Split App for India",
            color = palette.title,
            fontSize = TITLE_SIZE_SP.sp,
            lineHeight = TITLE_LINE_SP.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = TITLE_TRACKING_SP.sp,
            textAlign = TextAlign.Center
        )
        Text(
            "Track. Split. Chat.",
            modifier = Modifier.padding(top = TAGLINE_TOP_DP.dp),
            color = palette.tagline,
            fontSize = TAGLINE_SIZE_SP.sp,
            lineHeight = TAGLINE_LINE_SP.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = TAGLINE_TRACKING_SP.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LandingButtons(palette: LandingPalette, onGetStarted: () -> Unit, onRestore: () -> Unit) {
    val buttonShape = RoundedCornerShape(BUTTON_RADIUS_DP.dp)
    Column(verticalArrangement = Arrangement.spacedBy(BUTTON_GAP_DP.dp)) {
        Surface(
            onClick = onGetStarted,
            modifier = Modifier.fillMaxWidth().height(PRIMARY_HEIGHT_DP.dp).shadow(PRIMARY_SHADOW_DP.dp, buttonShape),
            shape = buttonShape,
            color = palette.primaryFill,
            contentColor = palette.primaryText
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Get started", fontSize = PRIMARY_TEXT_SP.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Surface(
            onClick = onRestore,
            modifier = Modifier.fillMaxWidth().height(SECONDARY_HEIGHT_DP.dp),
            shape = buttonShape,
            color = palette.secondaryFill,
            contentColor = palette.secondaryText,
            border = BorderStroke(SECONDARY_BORDER_DP.dp, palette.secondaryBorder)
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Restore from backup", fontSize = SECONDARY_TEXT_SP.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            "Already have a backup? Restore to recover your data.",
            modifier = Modifier.fillMaxWidth().padding(top = NOTE_TOP_DP.dp),
            color = palette.note,
            fontSize = NOTE_SIZE_SP.sp,
            lineHeight = NOTE_LINE_SP.sp,
            textAlign = TextAlign.Center
        )
    }
}
