package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.vector.ImageVector
import java.io.File
import androidx.core.content.FileProvider
import androidx.compose.ui.platform.LocalContext
import com.just_sri.suvidha.expenses.constants.SheetHeight
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import com.just_sri.suvidha.expenses.ui.components.AppBottomSheet
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.InviteQrCode
import com.just_sri.suvidha.expenses.ui.components.initials
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.StylePalette
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.theme.ThemePreference
import com.just_sri.suvidha.expenses.ui.theme.Tone
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.supportedCurrencies
import com.just_sri.suvidha.expenses.ui.theme.timezoneOption
import java.time.Instant

private val PHOTO_PAGE_AVATAR_SIZE: Dp = 132.dp
private const val CAMERA_FOLDER: String = "camera"
private const val CAMERA_FILE_NAME: String = "profile_capture.jpg"
/** Must match android:authorities in AndroidManifest.xml. */
private const val CAMERA_AUTHORITY_SUFFIX: String = ".files"

private val PASS_SHAPE: RoundedCornerShape = RoundedCornerShape(28.dp)
private val PASS_MIN_HEIGHT: Dp = 176.dp
private const val PASS_INFO_FRACTION: Float = 0.6f
private val PASS_NOTCH_RADIUS: Dp = 10.dp
private val PASS_WASH_CENTER: Dp = 24.dp
private val PASS_WASH_RADIUS: Dp = 88.dp
private val AVATAR_SIZE: Dp = 64.dp
private val PASS_QR_BADGE_SIZE: Dp = 24.dp
private val ID_CHIP_SHAPE: RoundedCornerShape = RoundedCornerShape(12.dp)
private val PERFORATION_DASH: Dp = 5.dp
private val PREFERENCES_SHAPE: RoundedCornerShape = RoundedCornerShape(24.dp)
private val PREFERENCE_TILE_SHAPE: RoundedCornerShape = RoundedCornerShape(16.dp)
private const val ID_PREVIEW_MIN_VISIBLE: Int = 8
private const val ID_ELLIPSIS: String = "..."
// Advance of one 11sp monospace glyph, rounded up so the preview never overflows.
private val ID_CHAR_WIDTH: Dp = 6.8.dp
private const val AVATAR_SECONDARY_TINT_FRACTION: Float = 0.15f
private const val AVATAR_ACCENT_TINT_FRACTION: Float = 0.2f
private const val TILE_LIGHT_TINT_FRACTION: Float = 0.12f
private const val TILE_DARK_TINT_FRACTION: Float = 0.5f

internal data class IdentityPass(
    val name: String,
    val username: String?,
    val publicId: String?,
    val photo: ImageBitmap? = null,
    val avatarThemeIndex: Int = 0,
    /** False on a friend's profile: no photo badge, and no prompts to fill in your own details. */
    val isOwn: Boolean = true
)

internal data class AvatarTheme(val background: Color, val text: Color)

@Composable
internal fun avatarThemes(): List<AvatarTheme> {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val palette: StylePalette = colors.palette
    return listOf(
        AvatarTheme(colors.mint, palette.primary.dark),
        AvatarTheme(lerp(colors.canvas, palette.secondary.base, AVATAR_SECONDARY_TINT_FRACTION), palette.secondary.dark),
        AvatarTheme(lerp(colors.canvas, palette.accent.base, AVATAR_ACCENT_TINT_FRACTION), palette.accent.dark),
        AvatarTheme(palette.primary.base, palette.neutrals.background),
        AvatarTheme(palette.secondary.base, palette.neutrals.background),
        AvatarTheme(palette.accent.dark, palette.neutrals.background)
    )
}

@Composable
internal fun avatarThemeAt(index: Int): AvatarTheme {
    val themes: List<AvatarTheme> = avatarThemes()
    return themes.getOrElse(index) { themes.first() }
}

internal data class IdentityPassActions(
    val onEdit: () -> Unit,
    val onAvatar: () -> Unit,
    val onShowQr: () -> Unit,
    val onCopyId: (String) -> Unit
)

@Composable
@ReadOnlyComposable
private fun themed(light: Color, dark: Color): Color = if (LocalSuvidhaColors.current.isDark) dark else light

private val accent: Color @Composable @ReadOnlyComposable get() = LocalSuvidhaColors.current.green

private val titleColor: Color @Composable @ReadOnlyComposable get() = LocalSuvidhaColors.current.ink

private val subtitleColor: Color @Composable @ReadOnlyComposable get() = LocalSuvidhaColors.current.muted

private val primaryTone: Tone @Composable @ReadOnlyComposable get() = LocalSuvidhaColors.current.palette.primary

internal fun shortenPublicId(publicId: String, maxChars: Int): String {
    if (publicId.length <= maxChars) return publicId
    val visible: Int = maxOf(maxChars - ID_ELLIPSIS.length, ID_PREVIEW_MIN_VISIBLE)
    val head: Int = (visible + 1) / 2
    return publicId.take(head) + ID_ELLIPSIS + publicId.takeLast(visible - head)
}

internal fun copyPublicId(context: Context, publicId: String) {
    val clipboard: ClipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Suvidha public ID", publicId))
}

@Composable
internal fun ProfileHeaderActions(onEdit: () -> Unit, onShare: () -> Unit, canShare: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Outlined.Edit, "Edit profile", Modifier.size(24.dp), tint = accent)
        }
        IconButton(onClick = onShare, modifier = Modifier.size(40.dp), enabled = canShare) {
            Icon(Icons.Outlined.Share, "Share QR pass", Modifier.size(24.dp), tint = accent)
        }
    }
}

@Composable
internal fun IdentityPassCard(pass: IdentityPass, actions: IdentityPassActions) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val border: Color = themed(colors.palette.primary.light.copy(alpha = 0.6f), colors.borderLight.copy(alpha = 0.8f))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, PASS_SHAPE, ambientColor = Color.Transparent, spotColor = themed(colors.green.copy(alpha = 0.3f), colors.palette.primary.dark.copy(alpha = 0.3f)))
            .clip(PASS_SHAPE)
            .background(colors.cardSurface)
            .passWash(themed(colors.palette.primary.light.copy(alpha = 0.4f), colors.palette.primary.dark.copy(alpha = 0.2f)))
            .ticketNotches(colors.canvas, border)
            .border(1.dp, border, PASS_SHAPE)
            .heightIn(min = PASS_MIN_HEIGHT)
            .height(IntrinsicSize.Min)
    ) {
        PassIdentity(pass, actions, Modifier.fillMaxWidth(PASS_INFO_FRACTION))
        PassPerforation()
        PassQr(pass, actions.onShowQr, Modifier.weight(1f))
    }
}

private fun Modifier.passWash(color: Color): Modifier = drawBehind {
    val center: Offset = Offset(PASS_WASH_CENTER.toPx(), PASS_WASH_CENTER.toPx())
    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), center, PASS_WASH_RADIUS.toPx()), PASS_WASH_RADIUS.toPx(), center)
}

private fun Modifier.ticketNotches(fill: Color, border: Color): Modifier = drawWithContent {
    drawContent()
    val radius: Float = PASS_NOTCH_RADIUS.toPx()
    val x: Float = size.width * PASS_INFO_FRACTION
    listOf(Offset(x, 0f), Offset(x, size.height)).forEach { center ->
        drawCircle(fill, radius, center)
        drawCircle(border, radius, center, style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun PassIdentity(pass: IdentityPass, actions: IdentityPassActions, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxHeight().padding(start = 16.dp, top = 16.dp, end = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        PassAvatar(pass, actions.onAvatar)
        PassName(pass, actions)
        PassIdChip(pass.publicId, actions.onCopyId, Modifier)
    }
}

@Composable
private fun PassAvatar(pass: IdentityPass, onAvatar: () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Box(Modifier.size(AVATAR_SIZE).clickable(onClick = onAvatar)) {
        AvatarFace(pass, AVATAR_SIZE, 20.sp, Modifier.border(2.dp, themed(colors.palette.primary.light, colors.borderLight), CircleShape))
        if (pass.isOwn) Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
                .size(24.dp)
                .background(colors.green, CircleShape)
                .border(2.dp, colors.cardSurface, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.PhotoCamera, "Change profile photo", Modifier.size(12.dp), tint = colors.onGreen)
        }
    }
}

@Composable
internal fun AvatarFace(pass: IdentityPass, size: Dp, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val theme: AvatarTheme = avatarThemeAt(pass.avatarThemeIndex)
    Box(modifier.size(size).clip(CircleShape).background(theme.background), contentAlignment = Alignment.Center) {
        if (pass.photo != null) {
            Image(pass.photo, "Profile photo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(initials(pass.name), color = theme.text, fontSize = fontSize, fontWeight = FontWeight.Bold)
        }
    }
}

/** Full page (not a sheet) so tapping the photo can open the viewer sheet without stacking sheets. */
@Composable
internal fun ProfilePhotoScreen(pass: IdentityPass, onPickPhoto: (Uri) -> Unit, onPickTheme: (Int) -> Unit, back: () -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? -> uri?.let(onPickPhoto) }
    val context: Context = LocalContext.current
    val cameraUri: Uri = remember { cameraPhotoUri(context) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { isSaved: Boolean -> if (isSaved) onPickPhoto(cameraUri) }
    var isViewing: Boolean by remember { mutableStateOf(false) }
    if (isViewing) PhotoViewerSheet(pass.name, pass.photo, isLoading = false) { isViewing = false }
    PageColumn {
        PageHeader("Profile picture", back)
        Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            AvatarFace(pass, PHOTO_PAGE_AVATAR_SIZE, 36.sp, Modifier.align(Alignment.CenterHorizontally).border(4.dp, LocalSuvidhaColors.current.mint, CircleShape)
                .clip(CircleShape).clickable(enabled = pass.photo != null) { isViewing = true })
            HelpText("Take a photo, pick one or use initials. Tap the photo to view it.", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AvatarSourceButton("Camera", Icons.Outlined.PhotoCamera, Modifier.weight(1f)) { camera.launch(cameraUri) }
                AvatarSourceButton("Gallery", Icons.Outlined.FileUpload, Modifier.weight(1f)) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            }
            AvatarThemePicker(pass, onPickTheme)
        }
    }
}

/** Full-size view of a profile photo; shows the small photo while the large one loads. */
@Composable
internal fun PhotoViewerSheet(name: String, photo: ImageBitmap?, isLoading: Boolean, onDismiss: () -> Unit) {
    AppBottomSheet(onDismiss, height = SheetHeight.SMALL) {
        Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(name.ifBlank { "Profile photo" }, color = titleColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                if (photo != null) Image(photo, "Profile photo", Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true).clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.Crop)
                else if (!isLoading) Text("No photo shared", color = subtitleColor, fontSize = 13.sp)
                if (isLoading) CircularProgressIndicator(Modifier.size(28.dp))
            }
        }
    }
}

/** A file in the app cache the camera app writes the photo into; shared through the app's FileProvider. */
private fun cameraPhotoUri(context: Context): Uri {
    val folder: File = File(context.cacheDir, CAMERA_FOLDER).apply { mkdirs() }
    return FileProvider.getUriForFile(context, "${context.packageName}$CAMERA_AUTHORITY_SUFFIX", File(folder, CAMERA_FILE_NAME))
}

@Composable
private fun AvatarSourceButton(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp), color = colors.green, shadowElevation = 1.dp) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(16.dp), tint = colors.onGreen)
            Spacer(Modifier.width(8.dp))
            Text(label, color = colors.onGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AvatarThemePicker(pass: IdentityPass, onPickTheme: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Or choose initials theme", color = subtitleColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            avatarThemes().forEachIndexed { index, theme ->
                val isSelected: Boolean = pass.photo == null && index == pass.avatarThemeIndex
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(theme.background)
                        .border(2.dp, if (isSelected) theme.text else Color.Transparent, CircleShape)
                        .clickable { onPickTheme(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials(pass.name), color = theme.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PassName(pass: IdentityPass, actions: IdentityPassActions) {
    Column(Modifier.fillMaxWidth().clickable(onClick = actions.onEdit)) {
        Text(
            text = pass.name.ifBlank { if (pass.isOwn) "Add your name" else "Friend" },
            color = titleColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 21.sp,
            letterSpacing = (-0.4).sp
        )
        Text(
            text = pass.username?.let { "@$it" } ?: if (pass.isOwn) "Choose a username" else "No username saved",
            modifier = Modifier.padding(top = 2.dp),
            color = accent.copy(alpha = 0.8f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PassIdChip(publicId: String?, onCopyId: (String) -> Unit, modifier: Modifier) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ID_CHIP_SHAPE)
            .background(themed(colors.surfaceMuted, colors.canvas.copy(alpha = 0.9f)))
            .border(1.dp, colors.borderLight.copy(alpha = 0.8f), ID_CHIP_SHAPE)
            .clickable(enabled = publicId != null) { publicId?.let(onCopyId) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "ID",
            modifier = Modifier.background(accent.copy(alpha = 0.1f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp),
            color = accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.45.sp
        )
        // Measured with onSizeChanged: the pass card uses intrinsic height, which BoxWithConstraints cannot report.
        val density: Density = LocalDensity.current
        var textWidthPx: Int by remember { mutableIntStateOf(0) }
        val maxChars: Int = with(density) { (textWidthPx.toDp() / ID_CHAR_WIDTH).toInt() }
        Box(Modifier.weight(1f).onSizeChanged { textWidthPx = it.width }) {
            Text(
                text = publicId?.let { shortenPublicId(it, maxChars) } ?: "Preparing…",
                color = colors.ink,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Outlined.ContentCopy, "Copy public ID", Modifier.size(12.dp), tint = subtitleColor)
    }
}

@Composable
private fun PassPerforation() {
    val color: Color = LocalSuvidhaColors.current.borderLight
    Canvas(Modifier.fillMaxHeight().padding(vertical = 12.dp).width(1.5.dp)) {
        val x: Float = size.width / 2f
        val dash: Float = PERFORATION_DASH.toPx()
        drawLine(color, Offset(x, 0f), Offset(x, size.height), size.width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
    }
}

@Composable
private fun PassQr(pass: IdentityPass, onShowQr: () -> Unit, modifier: Modifier) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val gradient: Brush = Brush.verticalGradient(
        listOf(
            themed(colors.surfaceMuted.copy(alpha = 0.6f), colors.cardSurface.copy(alpha = 0.5f)),
            themed(colors.mint.copy(alpha = 0.4f), colors.canvas.copy(alpha = 0.4f))
        )
    )
    val frameBorder: Color = themed(colors.palette.primary.light.copy(alpha = 0.8f), colors.borderLight)
    Box(
        modifier = modifier.fillMaxHeight().background(gradient).clickable(enabled = pass.publicId != null, onClick = onShowQr).padding(horizontal = 8.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        InviteQrCode(pass.publicId, pass.name, PASS_QR_BADGE_SIZE, frameBorder, Modifier.fillMaxWidth(), framePadding = 6.dp)
    }
}

@Composable
internal fun PreferencesSection(model: AppViewModel, navigate: (String) -> Unit, onTheme: () -> Unit, onSpendLimit: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "YOUR PREFERENCES",
            modifier = Modifier.padding(horizontal = 6.dp),
            color = subtitleColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        PreferencesCard(model, navigate, onTheme, onSpendLimit)
    }
}

@Composable
private fun PreferencesCard(model: AppViewModel, navigate: (String) -> Unit, onTheme: () -> Unit, onSpendLimit: () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val divider: Color = themed(colors.surfaceHover, colors.borderLight.copy(alpha = 0.6f))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(PREFERENCES_SHAPE)
            .background(colors.cardSurface)
            .border(1.dp, colors.borderLight.copy(alpha = 0.6f), PREFERENCES_SHAPE)
    ) {
        ThemePreferenceRow(model.themePreference, model.colorStyle.title) { onTheme() }
        HorizontalDivider(color = divider)
        CurrencyPreferenceRow(model.currency) { navigate("currency") }
        HorizontalDivider(color = divider)
        SpendLimitPreferenceRow(model, onSpendLimit)
        HorizontalDivider(color = divider)
        TimezonePreferenceRow(model) { navigate("timezone") }
        HorizontalDivider(color = divider)
        CategoriesPreferenceRow(model.categories.size) { navigate("categories") }
        HorizontalDivider(color = divider)
        GroupInvitationPreferenceRow(model.groupInvitationsEnabled, model::toggleGroupInvitations)
        HorizontalDivider(color = divider)
        PhotoSharingPreferenceRow(model.isPhotoShared, model::updatePhotoShared)
        HorizontalDivider(color = divider)
        HideAmountsPreferenceRow(model.hideAmounts, model::updateHideAmounts)
    }
}

@Composable
private fun ThemePreferenceRow(preference: ThemePreference, styleTitle: String, onClick: () -> Unit) {
    val modeLabel: String = when (preference) {
        ThemePreference.SYSTEM -> "Follow device appearance"
        ThemePreference.LIGHT -> "Crisp daylight surface"
        ThemePreference.DARK -> "High-contrast night mode"
    }
    PreferenceRow(
        title = "Theme",
        subtitle = "$modeLabel · $styleTitle",
        onClick = onClick,
        leading = { PreferenceIconTile(rememberIcon(Icons.Outlined.BrightnessMedium), toneTileBackground(primaryTone), toneTileForeground(primaryTone)) },
        trailing = {
            Text(
                text = if (preference == ThemePreference.SYSTEM) "System" else preference.title,
                modifier = Modifier.background(LocalSuvidhaColors.current.surfaceHover, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                color = LocalSuvidhaColors.current.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    )
}

@Composable
private fun CurrencyPreferenceRow(currency: String, onClick: () -> Unit) {
    PreferenceRow(
        title = "Currency",
        subtitle = supportedCurrencies.find { it.first == currency }?.second ?: currency,
        onClick = onClick,
        leading = { SymbolTile(currency) },
        trailing = { Text(currencyCodeFor(currency), color = LocalSuvidhaColors.current.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
    )
}

@Composable
private fun SpendLimitPreferenceRow(model: AppViewModel, onClick: () -> Unit) {
    val limit = model.spendLimit
    PreferenceRow(
        title = "Spend limit",
        subtitle = if (limit.isEnabled) "${limit.period.label} budget target" else null,
        onClick = onClick,
        leading = { PreferenceIconTile(rememberIcon(Icons.Outlined.AccountBalanceWallet), mintTileBackground(), accent) },
        trailing = {
            Text(
                text = if (limit.isEnabled) formatAmount(model.currency, limit.amountFor(limit.period)) else "Off",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    )
}

@Composable
private fun TimezonePreferenceRow(model: AppViewModel, onClick: () -> Unit) {
    PreferenceRow(
        title = "Time zone",
        subtitle = "${model.zone.id.replace('_', ' ')} • ${model.zone.rules.getOffset(Instant.now())}",
        onClick = onClick,
        leading = {
            PreferenceTile(toneTileBackground(primaryTone)) {
                Text("TZ", color = toneTileForeground(primaryTone), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
            }
        },
        trailing = { TrailingValue(if (model.timezone == "AUTO") "Auto" else timezoneOption(model.timezone).city) }
    )
}

@Composable
private fun CategoriesPreferenceRow(count: Int, onClick: () -> Unit) {
    PreferenceRow(
        title = "Categories",
        subtitle = "Organise your spending",
        onClick = onClick,
        leading = { PreferenceIconTile(rememberIcon(Icons.Outlined.Category), mintTileBackground(), accent) },
        trailing = { TrailingValue("$count tags") }
    )
}

@Composable
private fun GroupInvitationPreferenceRow(isEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    PreferenceRow(
        title = "Enable group invitation",
        subtitle = if (isEnabled) "Active · Friends can invite you" else "Inactive",
        onClick = { onToggle(!isEnabled) },
        leading = { PreferenceIconTile(painterResource(R.drawable.ic_friends), mintTileBackground(), accent) },
        trailing = { PreferenceSwitch(isEnabled, onToggle) },
        hasChevron = false
    )
}

@Composable
private fun PhotoSharingPreferenceRow(isEnabled: Boolean, onToggle: (Boolean) -> Unit) {
    PreferenceRow(
        title = "Share profile photo",
        subtitle = if (isEnabled) "Public · Anyone with your @username sees it" else "Only on this device",
        onClick = { onToggle(!isEnabled) },
        leading = { PreferenceIconTile(rememberIcon(Icons.Outlined.PhotoCamera), mintTileBackground(), accent) },
        trailing = { PreferenceSwitch(isEnabled, onToggle) },
        hasChevron = false
    )
}

@Composable
private fun HideAmountsPreferenceRow(isHidden: Boolean, onToggle: (Boolean) -> Unit) {
    PreferenceRow(
        title = "Hide amounts",
        subtitle = if (isHidden) "Balances show •••• until you tap the eye on Home" else "Balances are shown on Home and Friends",
        onClick = { onToggle(!isHidden) },
        leading = { PreferenceIconTile(rememberIcon(Icons.Outlined.VisibilityOff), mintTileBackground(), accent) },
        trailing = { PreferenceSwitch(isHidden, onToggle) },
        hasChevron = false
    )
}

@Composable
private fun PreferenceSwitch(isChecked: Boolean, onToggle: (Boolean) -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Switch(
        checked = isChecked,
        onCheckedChange = onToggle,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onGreen,
            checkedTrackColor = colors.green,
            uncheckedThumbColor = colors.cardSurface,
            uncheckedTrackColor = colors.borderLight,
            uncheckedBorderColor = Color.Transparent,
            checkedBorderColor = Color.Transparent
        )
    )
}

@Composable
private fun PreferenceRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    hasChevron: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            leading()
            Column {
                Text(title, color = titleColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp)
                subtitle?.let { Text(it, color = subtitleColor, fontSize = 12.sp, lineHeight = 16.sp) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            trailing()
            if (hasChevron) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(16.dp), tint = subtitleColor)
        }
    }
}

@Composable
private fun TrailingValue(text: String) {
    Text(text, color = subtitleColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
}

@Composable
@ReadOnlyComposable
private fun mintTileBackground(): Color = LocalSuvidhaColors.current.mint.copy(alpha = 0.8f)

@Composable
@ReadOnlyComposable
private fun toneTileBackground(tone: Tone): Color {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    return if (colors.isDark) lerp(colors.canvas, tone.dark, TILE_DARK_TINT_FRACTION) else lerp(colors.canvas, tone.base, TILE_LIGHT_TINT_FRACTION)
}

@Composable
@ReadOnlyComposable
private fun toneTileForeground(tone: Tone): Color = if (LocalSuvidhaColors.current.isDark) tone.light else tone.base

@Composable
private fun SymbolTile(symbol: String) {
    PreferenceTile(mintTileBackground()) {
        Text(symbol, color = accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PreferenceIconTile(icon: Painter, background: Color, tint: Color) {
    PreferenceTile(background) { Icon(icon, null, Modifier.size(20.dp), tint = tint) }
}

@Composable
private fun PreferenceTile(background: Color, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(40.dp).background(background, PREFERENCE_TILE_SHAPE), contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun rememberIcon(icon: androidx.compose.ui.graphics.vector.ImageVector): Painter =
    androidx.compose.ui.graphics.vector.rememberVectorPainter(icon)

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun IdentityPassCardPreview() {
    SuvidhaTheme(themePref = ThemePreference.LIGHT) {
        Box(Modifier.fillMaxSize().background(LocalSuvidhaColors.current.canvas).padding(16.dp)) {
            IdentityPassCard(
                IdentityPass("Asha Rao", "asha", "0123456789abcdef0123456789abcdef0123456789abcdef"),
                IdentityPassActions({}, {}, {}, {})
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun IdentityPassCardDarkPreview() {
    SuvidhaTheme(themePref = ThemePreference.DARK) {
        Box(Modifier.fillMaxSize().background(LocalSuvidhaColors.current.canvas).padding(16.dp)) {
            IdentityPassCard(
                IdentityPass("Asha Rao", null, "0123456789abcdef0123456789abcdef0123456789abcdef"),
                IdentityPassActions({}, {}, {}, {})
            )
        }
    }
}
