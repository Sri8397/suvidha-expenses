package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.just_sri.suvidha.expenses.ui.SettleStep
import com.just_sri.suvidha.expenses.ui.SettleUiState
import com.just_sri.suvidha.expenses.ui.SummaryTone
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

internal class SettleActions(
    val onAmountChange: (String) -> Unit,
    val onUpiDraftChange: (String) -> Unit,
    val onEditUpi: () -> Unit,
    val onSaveUpi: () -> Unit,
    val onPayByUpi: () -> Unit,
    val onPayCash: () -> Unit,
    val onConfirmPaid: () -> Unit,
    val onConfirmNotPaid: () -> Unit,
    val onClose: () -> Unit,
)

private val SHEET_PADDING: Dp = 24.dp
private val AMOUNT_FIELD_WIDTH: Dp = 150.dp
private val UNDERLINE_THICKNESS: Dp = 2.dp
private val DONE_ICON_SIZE: Dp = 48.dp
private const val TINT_FILL_ALPHA: Float = 0.10f
private const val TINT_OUTLINE_ALPHA: Float = 0.35f

/** Settle up with a friend: the amount to pay, their UPI ID, then a prompt when you come back from the UPI app. */
@Composable
internal fun SettleUpSheet(state: SettleUiState, actions: SettleActions) {
    AppBottomSheet(actions.onClose, isDismissible = !state.isBusy, height = SheetHeight.LARGE) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(start = SHEET_PADDING, end = SHEET_PADDING, bottom = SHEET_PADDING),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state.step) {
                SettleStep.FORM -> SettleForm(state, actions)
                SettleStep.CONFIRM -> SettleConfirm(state, actions)
                SettleStep.DONE -> SettleDone(state, actions)
            }
        }
    }
}

@Composable
private fun SettleForm(state: SettleUiState, actions: SettleActions) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(state.heading, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(state.subtitle, color = Muted, fontSize = 14.sp)
    }
    AmountToPay(state, actions.onAmountChange)
    if (state.showsUpi) UpiIdCard(state, actions)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.showsUpi) PrimaryButton(state.payLabel, actions.onPayByUpi, enabled = state.canPayByUpi)
        SecondaryButton("Paid in cash", actions.onPayCash, enabled = state.canPayCash)
    }
    if (state.showsUpi) Text("Suvidha opens your UPI app. It never touches your money or PIN.", Modifier.fillMaxWidth(), color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
}

@Composable
private fun AmountToPay(state: SettleUiState, onChange: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Amount to pay", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(state.currencySymbol, color = Muted, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Column(Modifier.width(AMOUNT_FIELD_WIDTH)) {
                BasicTextField(
                    value = state.amountText,
                    onValueChange = { typed: String -> onChange(sanitizeAmount(typed, state.fractionDigits)) },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Amount to pay" },
                    singleLine = true,
                    textStyle = TextStyle(color = Ink, fontSize = 44.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(LocalSuvidhaColors.current.palette.accent.base),
                )
                HorizontalDivider(thickness = UNDERLINE_THICKNESS, color = LocalSuvidhaColors.current.palette.accent.base)
            }
        }
        Text(
            state.hintText, Modifier.heightIn(min = 18.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = toneColor(state.hintTone), fontSize = 13.sp, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UpiIdCard(state: SettleUiState, actions: SettleActions) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = CardSurface, border = BorderStroke(1.dp, BorderLight)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            if (state.isEditingUpi) UpiIdEditor(state, actions) else UpiIdLine(state, actions.onEditUpi)
        }
    }
}

@Composable
private fun UpiIdLine(state: SettleUiState, onEdit: () -> Unit) {
    Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("${state.upiLabel}: ${state.upiId}", Modifier.weight(1f), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        TextButton(onEdit, Modifier.heightIn(min = 44.dp)) { Text("Edit", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun UpiIdEditor(state: SettleUiState, actions: SettleActions) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InputField(
                state.upiDraft, actions.onUpiDraftChange, "name@bank", state.upiLabel, Modifier.weight(1f),
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Email), error = state.upiError != null,
            )
            PrimaryButton("Done", actions.onSaveUpi, Modifier.width(96.dp), enabled = state.canSaveUpi)
        }
        ErrorText(state.upiError)
    }
}

@Composable
private fun SettleConfirm(state: SettleUiState, actions: SettleActions) {
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Back from your UPI app", color = Muted, fontSize = 13.sp)
        Text(state.confirmTitle, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PrimaryButton("Yes, record it", actions.onConfirmPaid, enabled = !state.isBusy)
        SecondaryButton("No, try again", actions.onConfirmNotPaid, enabled = !state.isBusy)
    }
}

@Composable
private fun SettleDone(state: SettleUiState, actions: SettleActions) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(Modifier.size(DONE_ICON_SIZE), shape = CircleShape, color = colors.confirm.copy(alpha = TINT_FILL_ALPHA)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Check, null, tint = colors.confirm) }
        }
        Text("Sent for approval", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = colors.confirm.copy(alpha = TINT_FILL_ALPHA), border = BorderStroke(1.dp, colors.confirm.copy(alpha = TINT_OUTLINE_ALPHA))) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(state.doneCardTitle, Modifier.weight(1f), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(state.doneCardAmount, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
                Text(state.doneCardSubtitle, color = Muted, fontSize = 12.sp)
            }
        }
        Text(state.doneLine, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
    PrimaryButton("Back to chat", actions.onClose)
}

@Composable
private fun toneColor(tone: SummaryTone): Color {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    return when (tone) {
        SummaryTone.NEUTRAL -> Muted
        SummaryTone.OWED -> colors.confirm
        SummaryTone.OWE, SummaryTone.ERROR -> colors.danger
    }
}
