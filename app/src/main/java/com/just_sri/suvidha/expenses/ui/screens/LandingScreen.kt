package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.components.AccentButton
import com.just_sri.suvidha.expenses.ui.components.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.components.Wordmark
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.ThemePreference
import com.just_sri.suvidha.expenses.ui.components.LandingScene
import com.just_sri.suvidha.expenses.ui.components.SCENE_DURATION
import com.just_sri.suvidha.expenses.ui.components.SCENE_HEIGHT
import com.just_sri.suvidha.expenses.ui.components.SCENE_WIDTH
import com.just_sri.suvidha.expenses.ui.components.rememberPlayTime
import com.just_sri.suvidha.expenses.ui.components.riseIn

private val PAGE_PADDING: Dp = 24.dp
private val SECTION_GAP: Dp = 24.dp
private val SCENE_MAX_HEIGHT: Dp = 280.dp
private val BUTTON_HEIGHT: Dp = 56.dp
private const val HEADLINE_START: Float = 120f
private const val BUTTONS_START: Float = 320f

/** The first screen: what the app does, told by a short animated picture, and two ways in. */
@Composable
internal fun LandingScreen(onGetStarted: () -> Unit, onRestore: () -> Unit) {
    val time: () -> Float = rememberPlayTime(SCENE_DURATION)
    BoxWithConstraints(Modifier.fillMaxSize().background(Canvas)) {
        val pageHeight: Dp = maxHeight
        val sceneHeight: Dp = (maxWidth * (SCENE_HEIGHT / SCENE_WIDTH)).coerceAtMost(SCENE_MAX_HEIGHT)
        Column(
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = pageHeight).statusBarsPadding().navigationBarsPadding()
                .padding(top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.padding(horizontal = PAGE_PADDING), verticalArrangement = Arrangement.spacedBy(SECTION_GAP * 2)) {
                Text("suvidha.", Modifier.riseIn(time, 0f), color = Ink, fontFamily = Wordmark, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp)
                Box(Modifier.riseIn(time, HEADLINE_START)) { LandingHeadline() }
            }
            LandingScene(time, Modifier.padding(vertical = SECTION_GAP).fillMaxWidth().height(sceneHeight).clipToBounds())
            Box(Modifier.padding(horizontal = PAGE_PADDING).riseIn(time, BUTTONS_START)) { LandingButtons(onGetStarted, onRestore) }
        }
    }
}

@Composable
private fun LandingHeadline() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Split bills.\nStay friends.", color = Ink, fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.2).sp)
        Text("Track what you spend, share costs and settle up. Your data stays on your phone, and what you share is encrypted.",
            color = Muted, fontSize = 16.sp, lineHeight = 24.sp)
    }
}

@Composable
private fun LandingButtons(onGetStarted: () -> Unit, onRestore: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AccentButton("Get started", onGetStarted, Modifier.heightIn(min = BUTTON_HEIGHT))
        TextButton(onRestore, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Restore from backup", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 785)
@Composable
internal fun LandingScreenPreview() {
    SuvidhaTheme(themePref = ThemePreference.LIGHT) { LandingScreen({}, {}) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 785)
@Composable
internal fun LandingScreenDarkPreview() {
    SuvidhaTheme(themePref = ThemePreference.DARK) { LandingScreen({}, {}) }
}
