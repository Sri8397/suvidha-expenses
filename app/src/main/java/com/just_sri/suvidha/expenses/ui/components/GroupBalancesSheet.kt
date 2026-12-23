package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.constants.SheetHeight
import com.just_sri.suvidha.expenses.ui.BalancesView
import com.just_sri.suvidha.expenses.ui.ClaimRowUiState
import com.just_sri.suvidha.expenses.ui.GroupBalancesUiState
import com.just_sri.suvidha.expenses.ui.NetBalanceRowUiState
import com.just_sri.suvidha.expenses.ui.SummaryTone
import com.just_sri.suvidha.expenses.ui.TransferRowUiState
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

internal class GroupBalancesActions(
    val onViewChange: (BalancesView) -> Unit,
    val onMember: (String) -> Unit,
    val onPay: (String) -> Unit,
    val onAnswer: (claimEventId: String, isApproved: Boolean) -> Unit,
    val onClose: () -> Unit,
)

private val SHEET_PADDING: Dp = 20.dp
private val ROW_HEIGHT: Dp = 64.dp
private val CARD_SPACING: Dp = 10.dp

/** Group balances: who is ahead or behind, or the fewest payments that settle the group. */
@Composable
internal fun GroupBalancesSheet(state: GroupBalancesUiState, actions: GroupBalancesActions) {
    AppBottomSheet(actions.onClose, height = SheetHeight.LARGE) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = SHEET_PADDING, end = SHEET_PADDING, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Group balances", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Segments(BalancesView.entries.map { it.label }, state.view.label, { label: String -> actions.onViewChange(BalancesView.entries.first { it.label == label }) })
            if (state.claims.isNotEmpty()) ClaimRows(state.claims, actions.onAnswer)
            Text(state.intro, color = Muted, fontSize = 14.sp)
            if (state.view == BalancesView.NET) NetRows(state.nets, actions.onMember) else TransferRows(state.transfers, actions.onPay)
        }
    }
}

@Composable
private fun ClaimRows(rows: List<ClaimRowUiState>, onAnswer: (String, Boolean) -> Unit) {
    CardStack {
        rows.forEach { row: ClaimRowUiState ->
            Panel {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(row.text, Modifier.weight(1f), color = Ink, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(row.amountText, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    if (row.canAnswer) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("Decline", { onAnswer(row.claimEventId, false) }, Modifier.weight(1f))
                        PrimaryButton("Approve", { onAnswer(row.claimEventId, true) }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NetRows(rows: List<NetBalanceRowUiState>, onMember: (String) -> Unit) {
    CardStack {
        rows.forEach { row: NetBalanceRowUiState ->
            Panel {
                Surface(onClick = { onMember(row.memberId) }, color = Color.Transparent) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Avatar(row.name)
                        Text(row.name, Modifier.weight(1f), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (row.tone == SummaryTone.NEUTRAL) AmountPill(null, "Settled", toneColor(row.tone)) else AmountPill(row.word, row.amountText, toneColor(row.tone))
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferRows(rows: List<TransferRowUiState>, onPay: (String) -> Unit) {
    CardStack {
        rows.forEach { row: TransferRowUiState ->
            Panel {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).padding(start = 16.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(transferText(row), Modifier.weight(1f), color = Ink, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(row.amountText, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    row.payDebtUnitId?.let { debtUnitId: String ->
                        TextButton({ onPay(debtUnitId) }, Modifier.heightIn(min = 44.dp)) { Text("Pay", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

/** Each person or payment sits on its own card, like the balances on Home. */
@Composable
private fun CardStack(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CARD_SPACING), content = content)
}

private fun transferText(row: TransferRowUiState): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(row.fromName) }
    append(" ${row.verb} ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(row.toName) }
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
