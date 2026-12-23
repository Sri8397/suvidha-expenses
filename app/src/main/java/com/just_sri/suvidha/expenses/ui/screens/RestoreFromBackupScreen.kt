package com.just_sri.suvidha.expenses.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.backup.BACKUP_MIME_TYPE
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

private const val SCREEN_HORIZONTAL_DP: Int = 24
private const val SCREEN_TOP_DP: Int = 12
private const val SCREEN_BOTTOM_DP: Int = 32
private const val BACK_BUTTON_DP: Int = 44
private const val HEADER_ICON_DP: Int = 64
private const val HEADER_ICON_RADIUS_DP: Int = 20
private const val HEADER_ICON_GLYPH_DP: Int = 30
private const val HEADER_TOP_DP: Int = 28
private const val TITLE_TOP_DP: Int = 20
private const val SUBTITLE_TOP_DP: Int = 8
private const val STEPS_TOP_DP: Int = 32
private const val STEP_GAP_DP: Int = 20
private const val STEP_LABEL_GAP_DP: Int = 10
private const val BADGE_DP: Int = 24
private const val CARD_RADIUS_DP: Int = 16
private const val CARD_PADDING_DP: Int = 16
private const val CARD_GAP_DP: Int = 14
private const val FILE_TILE_DP: Int = 44
private const val FILE_TILE_RADIUS_DP: Int = 12
private const val FILE_GLYPH_DP: Int = 22
private const val DASH_STROKE_DP: Float = 1.5f
private const val DASH_ON_DP: Float = 6f
private const val DASH_OFF_DP: Float = 4f
private const val FIELD_HEIGHT_DP: Int = 54
private const val FIELD_PADDING_DP: Int = 16
private const val FIELD_GAP_DP: Int = 10
private const val FIELD_GLYPH_DP: Int = 20
private const val ACTIONS_GAP_DP: Int = 6
private const val ACTIONS_TOP_DP: Int = 24
private const val PRIMARY_HEIGHT_DP: Int = 54
private const val LINK_HEIGHT_DP: Int = 48
private const val DISABLED_ALPHA: Float = 0.4f
private const val NO_FILE_HINT: String = "From your phone or backup folder"
private const val FILE_SELECTED_HINT: String = "Backup file selected"

private data class RestorePalette(
    val background: Color,
    val surface: Color,
    val surfaceBorder: Color,
    val title: Color,
    val muted: Color,
    val dashed: Color,
    val accentFill: Color,
    val accent: Color,
    val onAccent: Color,
    val noteFill: Color,
    val noteText: Color,
    val placeholder: Color
)

private fun buildRestorePalette(colors: SuvidhaColors): RestorePalette = RestorePalette(
    background = colors.canvas,
    surface = colors.cardSurface,
    surfaceBorder = colors.borderLight,
    title = colors.ink,
    muted = colors.muted,
    dashed = colors.mint,
    accentFill = colors.mint,
    accent = colors.green,
    onAccent = colors.onGreen,
    noteFill = colors.mint,
    noteText = colors.green,
    placeholder = colors.muted
)

@Composable
internal fun RestoreFromBackupScreen(model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    val palette: RestorePalette = buildRestorePalette(LocalSuvidhaColors.current)
    var source by remember { mutableStateOf<Uri?>(null) }
    var passphrase by remember { mutableStateOf("") }
    var isPassphraseVisible by remember { mutableStateOf(false) }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) source = uri }
    val startFresh: () -> Unit = { model.completeOnboarding(); navigate("home") }
    val startRestore: () -> Unit = {
        val secret: CharArray = passphrase.toCharArray()
        passphrase = ""
        restoreBackup(model, context, source, secret)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
        val screenHeight: Dp = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = SCREEN_HORIZONTAL_DP.dp, top = SCREEN_TOP_DP.dp, end = SCREEN_HORIZONTAL_DP.dp, bottom = SCREEN_BOTTOM_DP.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = screenHeight - (SCREEN_TOP_DP + SCREEN_BOTTOM_DP).dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    RestoreBackButton(palette, back)
                    RestoreHeader(palette)
                    Column(Modifier.padding(top = STEPS_TOP_DP.dp), verticalArrangement = Arrangement.spacedBy(STEP_GAP_DP.dp)) {
                        ChooseFileStep(palette, source) { pickFile.launch(arrayOf(BACKUP_MIME_TYPE, "application/*")) }
                        PassphraseStep(palette, passphrase, isPassphraseVisible, { passphrase = it }, { isPassphraseVisible = !isPassphraseVisible })
                    }
                }
                RestoreActions(palette, source != null && passphrase.isNotEmpty() && !model.busy, startRestore, startFresh)
            }
        }
    }
    RestorePreviewDialog(model) { model.completeOnboarding(); navigate("home") }
}

@Composable
private fun RestoreBackButton(palette: RestorePalette, onBack: () -> Unit) {
    Surface(
        onClick = onBack,
        modifier = Modifier.size(BACK_BUTTON_DP.dp),
        shape = CircleShape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.surfaceBorder)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(FIELD_GLYPH_DP.dp), tint = palette.title)
        }
    }
}

@Composable
private fun RestoreHeader(palette: RestorePalette) {
    Column(Modifier.padding(top = HEADER_TOP_DP.dp)) {
        Box(
            Modifier.size(HEADER_ICON_DP.dp).clip(RoundedCornerShape(HEADER_ICON_RADIUS_DP.dp)).background(palette.accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Restore, null, Modifier.size(HEADER_ICON_GLYPH_DP.dp), tint = palette.onAccent)
        }
        Text(
            "Restore from backup",
            modifier = Modifier.padding(top = TITLE_TOP_DP.dp),
            color = palette.title,
            fontSize = 30.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1).sp
        )
        Text(
            "Bring back your expenses, friends and groups in two quick steps.",
            modifier = Modifier.padding(top = SUBTITLE_TOP_DP.dp),
            color = palette.muted,
            fontSize = 15.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun StepLabel(palette: RestorePalette, number: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(STEP_LABEL_GAP_DP.dp)) {
        Box(Modifier.size(BADGE_DP.dp).clip(CircleShape).background(palette.accentFill), contentAlignment = Alignment.Center) {
            Text(number, color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = palette.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChooseFileStep(palette: RestorePalette, source: Uri?, onPick: () -> Unit) {
    val cardShape = RoundedCornerShape(CARD_RADIUS_DP.dp)
    Column(verticalArrangement = Arrangement.spacedBy(STEP_LABEL_GAP_DP.dp)) {
        StepLabel(palette, "1", "Choose your backup file")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(palette.surface)
                .dashedBorder(palette.dashed, CARD_RADIUS_DP.dp)
                .clickable(onClick = onPick)
                .padding(CARD_PADDING_DP.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP_DP.dp)
        ) {
            Box(
                Modifier.size(FILE_TILE_DP.dp).clip(RoundedCornerShape(FILE_TILE_RADIUS_DP.dp)).background(palette.accentFill),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.UploadFile, null, Modifier.size(FILE_GLYPH_DP.dp), tint = palette.accent)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Select backup file", color = palette.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(fileHint(source), color = palette.muted, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun PassphraseStep(palette: RestorePalette, passphrase: String, isVisible: Boolean, onChange: (String) -> Unit, onToggle: () -> Unit) {
    val fieldShape = RoundedCornerShape(CARD_RADIUS_DP.dp)
    val transformation: VisualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation()
    Column(verticalArrangement = Arrangement.spacedBy(STEP_LABEL_GAP_DP.dp)) {
        StepLabel(palette, "2", "Enter your passphrase")
        Row(
            Modifier
                .fillMaxWidth()
                .height(FIELD_HEIGHT_DP.dp)
                .clip(fieldShape)
                .background(palette.surface)
                .border(1.dp, palette.surfaceBorder, fieldShape)
                .padding(start = FIELD_PADDING_DP.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FIELD_GAP_DP.dp)
        ) {
            Icon(Icons.Outlined.Lock, null, Modifier.size(FIELD_GLYPH_DP.dp), tint = palette.muted)
            BasicTextField(
                value = passphrase,
                onValueChange = onChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = TextStyle(color = palette.title, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(palette.accent),
                visualTransformation = transformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                decorationBox = { inner ->
                    if (passphrase.isEmpty()) Text("Backup passphrase", color = palette.placeholder, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    inner()
                }
            )
            IconButton(onToggle) {
                Icon(
                    painterResource(if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    if (isVisible) "Hide passphrase" else "Show passphrase",
                    Modifier.size(FIELD_GLYPH_DP.dp),
                    tint = palette.muted
                )
            }
        }
    }
}

@Composable
private fun RestoreActions(palette: RestorePalette, canRestore: Boolean, onRestore: () -> Unit, onStartFresh: () -> Unit) {
    val buttonShape = RoundedCornerShape(CARD_RADIUS_DP.dp)
    Column(Modifier.padding(top = ACTIONS_TOP_DP.dp), verticalArrangement = Arrangement.spacedBy(ACTIONS_GAP_DP.dp)) {
        Surface(
            onClick = onRestore,
            enabled = canRestore,
            modifier = Modifier.fillMaxWidth().height(PRIMARY_HEIGHT_DP.dp),
            shape = buttonShape,
            color = if (canRestore) palette.accent else palette.accent.copy(alpha = DISABLED_ALPHA),
            contentColor = palette.onAccent
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Restore data", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Surface(
            onClick = onStartFresh,
            modifier = Modifier.fillMaxWidth().heightIn(min = LINK_HEIGHT_DP.dp),
            color = Color.Transparent,
            contentColor = palette.accent
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Start fresh instead", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun fileHint(source: Uri?): String {
    if (source == null) return NO_FILE_HINT
    return source.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: FILE_SELECTED_HINT
}

private fun Modifier.dashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(
            width = DASH_STROKE_DP.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_ON_DP.dp.toPx(), DASH_OFF_DP.dp.toPx()))
        )
    )
}
