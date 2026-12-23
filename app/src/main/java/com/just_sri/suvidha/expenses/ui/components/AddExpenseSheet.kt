package com.just_sri.suvidha.expenses.ui.components

import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CheckboxDefaults
import com.just_sri.suvidha.expenses.ui.EARN_KIND_ID
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.constants.SheetHeight
import com.just_sri.suvidha.expenses.ui.AddExpenseUiState
import com.just_sri.suvidha.expenses.ui.ChipUiState
import com.just_sri.suvidha.expenses.ui.MemberRowUiState
import com.just_sri.suvidha.expenses.ui.SummaryTone
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

/** Every way the person can change the add-expense sheet. The sheet only reports taps; the host decides what they do. */
internal class AddExpenseActions(
    val onAmountChange: (String) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onKindSelect: (String) -> Unit,
    val onCategorySelect: (String) -> Unit,
    val onPayerSelect: (String) -> Unit,
    val onModeSelect: (String) -> Unit,
    val onEntryChange: (String, String) -> Unit,
    val onIncludedChange: (String, Boolean) -> Unit,
    val onSave: () -> Unit,
    val onCancel: () -> Unit,
)

private val SHEET_PADDING: Dp = 20.dp
private val SECTION_GAP: Dp = 12.dp
private val CHIP_GAP: Dp = 8.dp
private val CHIP_HEIGHT: Dp = 48.dp
private val CHIP_ICON_SIZE: Dp = 18.dp
private val MEMBER_ROW_HEIGHT: Dp = 56.dp
private val ENTRY_WIDTH: Dp = 104.dp
private val ENTRY_HEIGHT: Dp = 44.dp
private val INNER_RADIUS: Dp = 14.dp
private const val NO_SHARE: String = "—"

/** A split as its own page: who it is with in the header, the same fields, and Save held at the bottom. */
@Composable
internal fun SplitPage(state: AddExpenseUiState, actions: AddExpenseActions, face: @Composable () -> Unit) {
    PageColumn {
        PageHeader(state.heading, actions.onCancel, leading = face)
        Column(Modifier.fillMaxSize().imePadding()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = PAGE_MARGIN, vertical = SECTION_GAP),
                verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
            ) { AddExpenseFields(state, actions) }
            SheetFooter(state, actions)
        }
    }
}

/** The add-expense sheet: what it is, the amount, what it was for, how it splits and Save. */
@Composable
internal fun AddExpenseSheet(state: AddExpenseUiState, actions: AddExpenseActions) {
    AppBottomSheet(actions.onCancel, isDismissible = !state.isBusy, height = SheetHeight.LARGE, containerColor = LocalSuvidhaColors.current.cardSurface) {
        Column(Modifier.fillMaxWidth().imePadding()) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = SHEET_PADDING),
                verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
            ) {
                SheetHeading(state.heading, !state.isBusy, actions.onCancel)
                AddExpenseFields(state, actions)
            }
            SheetFooter(state, actions)
        }
    }
}

@Composable
private fun AddExpenseFields(state: AddExpenseUiState, actions: AddExpenseActions) {
    val isSplit: Boolean = state.kindChips.isEmpty()
    ChipSection("Type", state.kindChips, actions.onKindSelect) { id: String -> if (id == EARN_KIND_ID) Icons.Outlined.Add else Icons.Outlined.Remove }
    LabelledField("${if (isSplit) "Total bill" else "Amount"} in ${state.currencySymbol}") {
        AmountInput(state.amountText, actions.onAmountChange, state.fractionDigits)
    }
    LabelledField("What for?") {
        InputField(state.note, { actions.onNoteChange(it.take(state.noteMaxLength)) }, noteExample(state), fill = Canvas)
    }
    ChipSection("Category", state.categoryChips, actions.onCategorySelect, ::categoryIcon)
    ChipSection("Who paid?", state.payerChips, actions.onPayerSelect)
    ChipSection("How to split?", state.modeChips, actions.onModeSelect)
    if (state.members.isNotEmpty()) {
        LabelledField("Split between") {
            Column { state.members.forEach { row: MemberRowUiState -> MemberRow(row, state.entryAllowsDecimal, actions) } }
            SummaryNote(state.summaryText, state.summaryTone)
        }
    }
}

private fun noteExample(state: AddExpenseUiState): String = when {
    state.kindChips.isEmpty() -> "Dinner"
    state.kindChips.any { it.id == EARN_KIND_ID && it.isSelected } -> "Shop sales"
    else -> "Chai"
}

@Composable
private fun LabelledField(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CHIP_GAP)) {
        Text(label, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun SheetHeading(title: String, isCloseEnabled: Boolean, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton(onClose, enabled = isCloseEnabled) { Icon(Icons.Outlined.Close, "Close", tint = Ink) }
    }
}

@Composable
private fun ChipSection(label: String, chips: List<ChipUiState>, onSelect: (String) -> Unit, iconFor: ((String) -> ImageVector)? = null) {
    if (chips.isEmpty()) return
    LabelledField(label) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(CHIP_GAP)) {
            chips.forEach { chip: ChipUiState -> ChoiceChip(chip, iconFor?.invoke(chip.id)) { onSelect(chip.id) } }
        }
    }
}

/** A filled pill: accent when chosen, quiet otherwise. */
@Composable
private fun ChoiceChip(chip: ChipUiState, icon: ImageVector?, onClick: () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val onAccent: Color = if (colors.isDark) colors.canvas else colors.palette.neutrals.text
    val content: Color = if (chip.isSelected) onAccent else Ink
    Surface(onClick, Modifier.semantics { selected = chip.isSelected }, shape = CircleShape, color = if (chip.isSelected) colors.palette.accent.base else Ui.Neutral) {
        Row(
            Modifier.heightIn(min = CHIP_HEIGHT).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
        ) {
            if (icon != null) Icon(icon, null, Modifier.size(CHIP_ICON_SIZE), tint = content)
            Text(chip.label, color = content, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun MemberRow(row: MemberRowUiState, entryAllowsDecimal: Boolean, actions: AddExpenseActions) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = MEMBER_ROW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Checkbox(
            row.isIncluded, { actions.onIncludedChange(row.id, it) }, enabled = row.canToggle,
            colors = CheckboxDefaults.colors(checkedColor = LocalSuvidhaColors.current.palette.accent.base, checkmarkColor = Canvas, disabledCheckedColor = LocalSuvidhaColors.current.palette.accent.base),
        )
        Text(
            row.name, Modifier.weight(1f), color = if (row.isIncluded) Ink else Muted, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (row.showsEntry) EntryField(row, entryAllowsDecimal) { actions.onEntryChange(row.id, it) }
        Text(row.shareText.ifEmpty { NO_SHARE }, color = if (row.shareText.isEmpty()) Muted else Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
    HorizontalDivider(color = BorderLight)
}

@Composable
private fun EntryField(row: MemberRowUiState, allowsDecimal: Boolean, onChange: (String) -> Unit) {
    Surface(Modifier.width(ENTRY_WIDTH).heightIn(min = ENTRY_HEIGHT), shape = RoundedCornerShape(INNER_RADIUS), color = Canvas, border = BorderStroke(1.dp, BorderLight)) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (row.entryPrefix.isNotEmpty()) Text(row.entryPrefix, color = Muted, fontSize = 15.sp)
            BasicTextField(
                value = row.entryText,
                onValueChange = onChange,
                modifier = Modifier.weight(1f).semantics { contentDescription = row.name },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End),
                keyboardOptions = KeyboardOptions(keyboardType = if (allowsDecimal) KeyboardType.Decimal else KeyboardType.Number),
                cursorBrush = SolidColor(LocalSuvidhaColors.current.palette.accent.base),
                decorationBox = { inner: @Composable () -> Unit ->
                    Box(contentAlignment = Alignment.CenterEnd) {
                        if (row.entryText.isEmpty()) Text(row.entryPlaceholder, color = Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        inner()
                    }
                },
            )
        }
    }
}

@Composable
private fun SheetFooter(state: AddExpenseUiState, actions: AddExpenseActions) {
    Column(
        Modifier.fillMaxWidth().padding(start = SHEET_PADDING, top = SECTION_GAP, end = SHEET_PADDING, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
    ) {
        AccentButton(if (state.isBusy) "Saving…" else "Save", actions.onSave, enabled = state.canSave, shape = Ui.FieldRadius)
    }
}

/** The live net effect under the split rows, announced politely to screen readers whenever it changes. */
@Composable
private fun SummaryNote(text: String, tone: SummaryTone) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val content: Color = when (tone) {
        SummaryTone.NEUTRAL -> Muted
        SummaryTone.OWED -> colors.confirm
        SummaryTone.OWE, SummaryTone.ERROR -> colors.danger
    }
    Text(text, Modifier.padding(top = CHIP_GAP).semantics { liveRegion = LiveRegionMode.Polite }, color = content, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}
