package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.BackHandler
import com.just_sri.suvidha.expenses.constants.SheetHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.SheetValue
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.OnGreen
import com.just_sri.suvidha.expenses.ui.theme.ThemePreference

internal val Inter = FontFamily(Font(R.font.inter_400, FontWeight.Normal), Font(R.font.inter_500, FontWeight.Medium), Font(R.font.inter_600, FontWeight.SemiBold), Font(R.font.inter_700, FontWeight.Bold))
internal val Wordmark = FontFamily(Font(R.font.manrope_bold, FontWeight.Bold))

private val FILTER_CHIP_HEIGHT: Dp = 36.dp
private val FILTER_CHIP_PADDING: Dp = 16.dp
private val FILTER_CHIP_SPACING: Dp = 8.dp
private val FILTER_CHIP_TEXT_SIZE: TextUnit = 13.sp

internal object Ui {
    val Mint: Color @Composable @ReadOnlyComposable get() = LocalSuvidhaColors.current.mint
    val Neutral: Color @Composable @ReadOnlyComposable get() = LocalSuvidhaColors.current.surfaceMuted
    val Radius = RoundedCornerShape(20.dp)
    val FieldRadius = RoundedCornerShape(16.dp)
}

@Composable
internal fun SuvidhaTheme(
    themePref: ThemePreference = ThemePreference.SYSTEM,
    colorStyle: com.just_sri.suvidha.expenses.ui.theme.ColorStyle = com.just_sri.suvidha.expenses.ui.theme.ColorStyle.DEFAULT,
    darkTheme: Boolean = when (themePref) {
        ThemePreference.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    },
    content: @Composable () -> Unit
) {
    com.just_sri.suvidha.expenses.ui.theme.SuvidhaTheme(
        themePref = themePref,
        colorStyle = colorStyle,
        darkTheme = darkTheme,
        content = content
    )
}

/** Centered on tablets, edge-to-edge on phones. Insets belong to the app shell. */
@Composable
internal fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize(), content = content)
}

@Composable
internal fun PageList(modifier: Modifier = Modifier, bottomPadding: Dp = 28.dp, content: LazyListScope.() -> Unit) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
internal fun PageHeader(title: String, onBack: (() -> Unit)? = null, leading: (@Composable () -> Unit)? = null, action: (@Composable RowScope.() -> Unit)? = null) {
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onBack != null) IconButton(onBack, Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(24.dp), tint = Green)
            }
            leading?.invoke()
            Text(title, Modifier.weight(1f), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            action?.invoke(this)
        }
        HorizontalDivider(color = BorderLight)
    }
}

/** Header save for edit pages: a filled tick when there is something valid to save, a faint outline otherwise. */
@Composable
internal fun SaveHeaderButton(enabled: Boolean, onClick: () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Surface(onClick, Modifier.size(SAVE_TICK_SIZE), enabled = enabled, shape = CircleShape,
        color = if (enabled) colors.green else Color.Transparent, border = if (enabled) null else BorderStroke(1.dp, BorderLight)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, "Save", Modifier.size(SAVE_TICK_ICON_SIZE), tint = if (enabled) colors.onGreen else Muted)
        }
    }
}

private val SAVE_TICK_SIZE: Dp = 36.dp
private val SAVE_TICK_ICON_SIZE: Dp = 20.dp

/** Back with unsaved edits asks first; [onLeave] runs on back when there is nothing to lose or after "Discard". */
@Composable
internal fun UnsavedChangesGuard(hasChanges: Boolean, isAsking: Boolean, onAskingChange: (Boolean) -> Unit, onLeave: () -> Unit) {
    BackHandler(enabled = hasChanges) { onAskingChange(true) }
    if (isAsking) ConfirmDialog("Discard changes?", "Your edits will not be saved.", "Discard", { onAskingChange(false) }, { onAskingChange(false); onLeave() })
}

@Composable
internal fun AddHeaderButton(description: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(40.dp), enabled = enabled) {
        Icon(Icons.Outlined.Add, description, Modifier.size(26.dp), tint = Green)
    }
}

private val SHEET_CORNER_RADIUS: Dp = 20.dp
private const val ACCENT_DISABLED_FILL_ALPHA: Float = 0.35f
private const val ACCENT_DISABLED_TEXT_ALPHA: Float = 0.55f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppBottomSheet(
    onDismiss: () -> Unit,
    isDismissible: Boolean = true,
    height: SheetHeight = SheetHeight.FULL,
    content: @Composable ColumnScope.() -> Unit
): Unit {
    val canDismiss: State<Boolean> = rememberUpdatedState(isDismissible)
    val screenHeight: Dp = LocalConfiguration.current.screenHeightDp.dp
    // A sheet is anchored to the bottom, so a full sheet one status bar shorter starts just below the status bar.
    // Every other height is a ceiling: a short form hugs its content instead of leaving an empty gap below it.
    val sheetHeight: Dp = if (height == SheetHeight.FULL) screenHeight - statusBarTopPadding() else screenHeight * height.fraction
    val sizing: Modifier = if (height == SheetHeight.FULL) Modifier.height(sheetHeight) else Modifier.heightIn(max = sheetHeight)
    ModalBottomSheet(
        onDismissRequest = { if (canDismiss.value) onDismiss() },
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { target: SheetValue -> target != SheetValue.Hidden || canDismiss.value }
        ),
        shape = RoundedCornerShape(topStart = SHEET_CORNER_RADIUS, topEnd = SHEET_CORNER_RADIUS),
        containerColor = Canvas,
    ) {
        Column(Modifier.fillMaxWidth().then(sizing), content = content)
    }
}

@Composable
internal fun ListDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = BorderLight)
}

@Composable
internal fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), color = CardSurface, shape = Ui.Radius, border = BorderStroke(1.dp, BorderLight)) {
        Column(content = content)
    }
}

@Composable
internal fun SectionHeading(title: String, detail: String? = null, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (detail != null) {
                val detailText: String = if (detail.all { it.isDigit() }) "· $detail" else detail
                Text(detailText, color = Muted, fontSize = 13.sp)
            }
        }
        if (action != null) {
            Spacer(Modifier.weight(1f))
            action()
        }
    }
}

@Composable
internal fun Avatar(
    name: String,
    icon: ImageVector? = null,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
    showBadge: Boolean = false,
    photo: ImageBitmap? = null
): Unit {
    Box(modifier.size(RowIconTileSize).background(if (primary) Green else Ui.Mint, if (icon == null) CircleShape else RowIconTileShape),
        contentAlignment = Alignment.Center) {
        if (photo != null) Image(photo, null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
        else if (icon != null) Icon(icon, null, Modifier.size(RowIconGlyphSize), tint = if (primary) OnGreen else Green)
        else Text(initials(name), color = if (primary) OnGreen else Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (showBadge) {
            val colors: SuvidhaColors = LocalSuvidhaColors.current
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(20.dp)
                    .background(colors.palette.primary.dark, CircleShape)
                    .border(2.dp, colors.cardSurface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Profile badge",
                    tint = colors.palette.neutrals.background,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

private val RowIconTileSize = 40.dp
private val RowIconGlyphSize = 21.dp
private val RowIconTileShape = RoundedCornerShape(13.dp)

/** Leading icon tile for list rows; same footprint as [Avatar] so every row's text lines up. */
@Composable
internal fun IconTile(icon: ImageVector, background: Color = Ui.Mint, tint: Color = Green, modifier: Modifier = Modifier): Unit =
    IconTile(rememberVectorPainter(icon), background, tint, modifier)

@Composable
internal fun IconTile(icon: Painter, background: Color = Ui.Mint, tint: Color = Green, modifier: Modifier = Modifier): Unit {
    Box(modifier.size(RowIconTileSize).background(background, RowIconTileShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(RowIconGlyphSize), tint = tint)
    }
}

internal fun initials(name: String): String = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "S" }

@Composable
internal fun PreferenceRow(
    title: String,
    subtitle: String? = null,
    icon: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    divider: Boolean = false
): Unit {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) icon()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 21.sp
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            if (trailingContent != null) trailingContent()
        }
        if (divider) ListDivider()
    }
}

/** A person's photo cropped to a circle of [size]. */
@Composable
internal fun PhotoAvatar(photo: ImageBitmap, size: Dp, modifier: Modifier = Modifier) {
    Image(photo, null, modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
}

@Composable
internal fun LedgerRow(
    title: String,
    subtitle: String? = null,
    amount: String? = null,
    amountLabel: String? = null,
    amountColor: Color = Color.Unspecified,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    divider: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    avatar: Boolean = true,
    titleColor: Color = Color.Unspecified
): Unit {
    val finalAmountColor: Color = if (amountColor != Color.Unspecified) amountColor else Ink
    Column {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .then(if (selected) Modifier.background(Ui.Mint) else Modifier)
                .then(if (onClick != null || onLongClick != null) Modifier.combinedClickable(onClick = onClick ?: {}, onLongClick = onLongClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selected) {
                Box(Modifier.size(40.dp).background(Green, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Check, null, Modifier.size(20.dp), tint = OnGreen)
                }
            } else if (leading != null) {
                leading()
            } else if (avatar) {
                Avatar(title, icon)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Text(title, Modifier.weight(1f), color = if (titleColor != Color.Unspecified) titleColor else Ink, fontSize = 14.sp, lineHeight = 21.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (amount != null && amount.length <= 17) Text(amount, color = finalAmountColor, fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                if (amount != null && amount.length > 17) Text(amount, color = finalAmountColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                if (!subtitle.isNullOrBlank()) Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                if (amountLabel != null) Text(amountLabel, color = finalAmountColor, fontSize = 12.sp)
            }
            if (trailing != null) {
                trailing()
            } else if (onClick != null && amount == null) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }
        if (divider) ListDivider()
    }
}

/** Compact pill action at the end of a list row (e.g. Add); disabled shows only muted text. */
@Composable
internal fun RowActionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, shape = CircleShape, color = if (enabled) Ui.Mint else Color.Transparent) {
        Text(label, Modifier.padding(horizontal = 14.dp, vertical = 7.dp), color = if (enabled) Green else Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = enabled, shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The accent call to action (lime in Pop): accent fill, dark text, faded when disabled. */
@Composable
internal fun AccentButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val container: Color = colors.palette.accent.base
    val content: Color = if (colors.isDark) colors.canvas else colors.palette.neutrals.text
    Button(onClick, modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = enabled, shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content,
            disabledContainerColor = container.copy(alpha = ACCENT_DISABLED_FILL_ALPHA), disabledContentColor = content.copy(alpha = ACCENT_DISABLED_TEXT_ALPHA)),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(onClick, modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = enabled, shape = CircleShape,
        border = BorderStroke(1.dp, BorderLight), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Text(text, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun InputField(value: String, onChange: (String) -> Unit, placeholder: String = "", label: String? = null,
    modifier: Modifier = Modifier, multiline: Boolean = false, keyboard: KeyboardOptions = KeyboardOptions.Default,
    error: Boolean = false, transformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    labelTrailing: (@Composable () -> Unit)? = null) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null || labelTrailing != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (label != null) Text(label, modifier = Modifier.weight(1f), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) else Spacer(Modifier.weight(1f))
                labelTrailing?.invoke()
            }
        }
        OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), placeholder = { Text(placeholder, color = Muted, fontSize = 14.sp) },
            singleLine = !multiline, minLines = if (multiline) 3 else 1, maxLines = if (multiline) 5 else 1,
            shape = Ui.FieldRadius, keyboardOptions = keyboard, isError = error, visualTransformation = transformation,
            trailingIcon = trailing, textStyle = TextStyle(color = Ink, fontSize = 16.sp, lineHeight = 22.sp),
            colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = BorderLight, focusedBorderColor = Green,
                unfocusedContainerColor = CardSurface, focusedContainerColor = CardSurface))
    }
}

/** Outlined field with a floating label, a status line on the left and the character count on the right. */
@Composable
internal fun CountedTextField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    maxLength: Int,
    status: String? = null,
    statusColor: Color = Muted,
    isError: Boolean = false,
    prefix: String? = null,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= maxLength) onChange(it) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        prefix = prefix?.let { text: String -> { Text(text, color = Muted) } },
        singleLine = true,
        isError = isError,
        shape = Ui.FieldRadius,
        keyboardOptions = keyboard,
        keyboardActions = keyboardActions,
        supportingText = { FieldStatusLine(status, if (isError) Danger else statusColor, "${value.length}/$maxLength") }
    )
}

@Composable
private fun FieldStatusLine(status: String?, color: Color, count: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(status.orEmpty(), color = color, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(count, color = Muted)
    }
}

@Composable
internal fun SearchField(query: String, onChange: (String) -> Unit, placeholder: String) {
    OutlinedTextField(query, onChange, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
        placeholder = { Text(placeholder, color = Muted, fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Muted, modifier = Modifier.size(20.dp)) },
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = BorderLight,
            focusedBorderColor = Green, unfocusedContainerColor = CardSurface, focusedContainerColor = CardSurface))
}

@Composable
internal fun Segments(options: List<String>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.clip(CircleShape).background(Ui.Neutral).padding(4.dp)) {
        options.forEach { option ->
            Surface(onClick = { onSelect(option) }, color = if (selected == option) Green else Color.Transparent,
                shape = CircleShape, modifier = Modifier.weight(1f)) {
                Box(Modifier.heightIn(min = 38.dp).padding(horizontal = 10.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text(option, color = if (selected == option) OnGreen else Muted, fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun FilterChips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(FILTER_CHIP_SPACING)) {
        options.forEach { value ->
            SharedFilterChip(label = value, selected = value == selected, onClick = { onSelect(value) })
        }
    }
}

@Composable
internal fun SharedFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick, shape = CircleShape, color = if (selected) Ui.Mint else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) Green else BorderLight)) {
        Box(Modifier.heightIn(min = FILTER_CHIP_HEIGHT).padding(horizontal = FILTER_CHIP_PADDING), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) Green else Muted, fontSize = FILTER_CHIP_TEXT_SIZE, maxLines = 1,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

@Composable
internal fun EmptyState(title: String, description: String, action: (@Composable () -> Unit)? = null) {
    Panel {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            HelpText(description)
            action?.invoke()
        }
    }
}

/** The one style for hints, sheet messages and empty-state descriptions. Keep the copy to one short line. */
@Composable
internal fun HelpText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(text, modifier, color = Muted, fontSize = HELP_TEXT_SIZE, lineHeight = HELP_TEXT_LINE_HEIGHT, textAlign = textAlign)
}

private val HELP_TEXT_SIZE: TextUnit = 12.sp
private val HELP_TEXT_LINE_HEIGHT: TextUnit = 17.sp

@Composable
internal fun ErrorText(message: String?) {
    if (message != null) Text(message, color = Danger, fontSize = 13.sp, lineHeight = 20.sp)
}

/** The app's single popup style: a bottom sheet with a title, an optional description, a body and an optional button row. */
@Composable
internal fun AppSheet(
    title: String,
    onDismiss: () -> Unit,
    message: String? = null,
    busy: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    height: SheetHeight = SheetHeight.MEDIUM,
    content: @Composable ColumnScope.() -> Unit = {}
): Unit {
    AppBottomSheet(onDismiss, isDismissible = !busy, height = height) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).imePadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                message?.let { HelpText(it) }
            }
            content()
            actions?.let { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), content = it) }
        }
    }
}

@Composable
internal fun RowScope.SheetButtons(confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit, busy: Boolean = false, isConfirmEnabled: Boolean = true, dismiss: String = "Cancel"): Unit {
    SecondaryButton(dismiss, onDismiss, Modifier.weight(1f), enabled = !busy)
    PrimaryButton(if (busy) "Saving…" else confirm, onConfirm, Modifier.weight(1f), enabled = !busy && isConfirmEnabled)
}

@Composable
internal fun ConfirmDialog(title: String, message: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit,
    busy: Boolean = false, error: String? = null, dismiss: String = "Cancel", content: (@Composable () -> Unit)? = null) {
    // A plain confirmation is EXTRA_SMALL; one that also asks for input gets MEDIUM room for the field and keyboard.
    val height: SheetHeight = if (content == null) SheetHeight.EXTRA_SMALL else SheetHeight.MEDIUM
    AppSheet(title, onDismiss, message, busy, actions = { SheetButtons(confirm, onConfirm, onDismiss, busy, dismiss = dismiss) }, height = height) {
        content?.invoke()
        ErrorText(error)
    }
}
