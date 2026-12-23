package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.constants.SheetHeight
import com.just_sri.suvidha.expenses.ui.BreakdownFact
import com.just_sri.suvidha.expenses.ui.BreakdownRowUiState
import com.just_sri.suvidha.expenses.ui.BreakdownStep
import com.just_sri.suvidha.expenses.ui.ExpenseBreakdownUiState
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted

internal class BreakdownActions(
    val onAskCancel: () -> Unit,
    val onKeep: () -> Unit,
    val onCancelEntry: () -> Unit,
    val onClose: () -> Unit,
)

private const val CANCELLED_ALPHA: Float = 0.65f
private val SHEET_PADDING: Dp = 20.dp
private val ROW_HEIGHT: Dp = 44.dp
private val FACT_ROW_HEIGHT: Dp = 32.dp

/** The audit view of one expense: who paid, when, what each person owes, and a way to cancel the entry. */
@Composable
internal fun ExpenseBreakdownSheet(state: ExpenseBreakdownUiState, step: BreakdownStep, isBusy: Boolean, actions: BreakdownActions) {
    val contentAlpha: Float = if (state.isCancelled || step == BreakdownStep.CANCELLED) CANCELLED_ALPHA else 1f
    val isCancelled: Boolean = state.isCancelled || step == BreakdownStep.CANCELLED
    AppBottomSheet(actions.onClose, isDismissible = !isBusy, height = SheetHeight.LARGE) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = SHEET_PADDING, end = SHEET_PADDING, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BreakdownHeader(state)
            BreakdownHero(state, isCancelled, contentAlpha)
            if (state.rows.isNotEmpty()) BreakdownRows(state, contentAlpha)
            BreakdownFooter(state, step, isBusy, actions)
        }
    }
}

@Composable
private fun BreakdownHeader(state: ExpenseBreakdownUiState) {
    Column {
        Text(state.contextLabel, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(state.title, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** The ink hero card: the amount, the CANCELLED pill when cancelled, and who paid, when and how it was split. */
@Composable
private fun BreakdownHero(state: ExpenseBreakdownUiState, isCancelled: Boolean, contentAlpha: Float) {
    InkHeroCard { hero: InkHeroColors ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            InkHeroAmount(state.amountText, hero.text, Modifier.weight(1f).alpha(contentAlpha))
            if (isCancelled) StatusPill("CANCELLED", Danger)
        }
        Column(Modifier.alpha(contentAlpha)) { state.facts.forEach { fact: BreakdownFact -> FactRow(fact, hero.muted, hero.text) } }
    }
}

@Composable
private fun FactRow(fact: BreakdownFact, labelColor: Color, valueColor: Color) {
    Row(Modifier.fillMaxWidth().heightIn(min = FACT_ROW_HEIGHT), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(fact.label, color = labelColor, fontSize = 14.sp)
        Text(fact.value, Modifier.weight(1f), color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BreakdownRows(state: ExpenseBreakdownUiState, contentAlpha: Float) {
    Text(state.rowsHeading.uppercase(), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
    Surface(Modifier.fillMaxWidth().alpha(contentAlpha), shape = RoundedCornerShape(20.dp), color = CardSurface, border = BorderStroke(1.dp, BorderLight)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            state.rows.forEachIndexed { index: Int, row: BreakdownRowUiState -> AmountRow(row, index > 0) }
        }
    }
}

@Composable
private fun AmountRow(row: BreakdownRowUiState, hasDivider: Boolean) {
    if (hasDivider) HorizontalDivider(color = BorderLight)
    Row(Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (row.note == null) row.label else "${row.label} · ${row.note}", Modifier.weight(1f), color = Ink, fontSize = 14.sp,
            fontWeight = if (row.isTotal) FontWeight.SemiBold else FontWeight.Normal,
        )
        Text(row.amountText, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun BreakdownFooter(state: ExpenseBreakdownUiState, step: BreakdownStep, isBusy: Boolean, actions: BreakdownActions) {
    when (step) {
        BreakdownStep.VIEW -> if (state.canCancel) {
            OutlinedButton(
                actions.onAskCancel, Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = !isBusy, shape = CircleShape,
                border = BorderStroke(1.dp, Danger),
            ) { Text("Cancel entry", color = Danger, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
        BreakdownStep.CONFIRM -> CancelConfirm(isBusy, actions)
        BreakdownStep.CANCELLED -> Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Entry cancelled · balances recalculated", Modifier.fillMaxWidth(), color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
            PrimaryButton("Back to chat", actions.onClose)
        }
    }
}

@Composable
private fun CancelConfirm(isBusy: Boolean, actions: BreakdownActions) {
    Surface(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, shape = RoundedCornerShape(20.dp), color = CardSurface, border = BorderStroke(1.dp, BorderLight)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Cancel this entry?", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("The other side sees it as cancelled and balances are recalculated. The entry stays in the chat for the record.", color = Muted, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Keep it", actions.onKeep, Modifier.weight(1f), enabled = !isBusy)
                Button(
                    actions.onCancelEntry, Modifier.weight(1f).heightIn(min = 50.dp), enabled = !isBusy, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = LocalSuvidhaColors.current.canvas),
                ) { Text(if (isBusy) "Cancelling…" else "Cancel entry", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
            }
        }
    }
}
