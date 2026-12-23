package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.photoFor
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.BillParty
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.Icons
import com.just_sri.suvidha.expenses.ui.components.SceneShare
import com.just_sri.suvidha.expenses.ui.components.BillScene
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.BreakdownRowUiState
import com.just_sri.suvidha.expenses.ui.ExpenseBreakdownUiState
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.DangerButton
import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.ListDivider
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted

/** One bill as a page: the total on the hero, its facts, who owes what and cancel. */
@Composable
internal fun BillPage(state: ExpenseBreakdownUiState, party: BillParty, ownName: String, isBusy: Boolean, back: () -> Unit, open: (String) -> Unit, onCancelEntry: () -> Unit) {
    var isAsking: Boolean by rememberSaveable { mutableStateOf(false) }
    PageColumn {
        PageHeader("Bill details", back)
        PageList {
            item {
                InkHeroCard { hero: InkHeroColors ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (state.isCancelled) "Cancelled" else "Bill", Modifier.weight(1f), color = hero.muted, fontSize = 14.sp)
                        InkHeroChip(state.contextLabel, hero)
                    }
                    InkHeroAmount(state.amountText, hero.text)
                    Text(state.title, color = hero.muted, fontSize = 14.sp)
                    BillScene("${state.title} · ${state.amountText}", state.rows.map { SceneShare("${it.label} ${it.amountText}", it.isSelf) }, hero.background, hero.text)
                }
            }
            item { SectionHeading("Details") }
            item { Panel { PartyRow(party) { open(party.route) }
                state.facts.forEachIndexed { index: Int, fact -> DetailLine(fact.label, fact.value, index < state.facts.lastIndex) } } }
            if (state.rows.isNotEmpty()) item { SectionHeading(state.rowsHeading) }
            if (state.rows.isNotEmpty()) item { Panel { state.rows.forEachIndexed { index: Int, row: BreakdownRowUiState -> ShareRow(row, ownName, if (row.isSelf || party.isGroup) row.memberId else party.photoKey, index < state.rows.lastIndex) } } }
            if (state.canCancel) item { DangerButton("Cancel this entry", { isAsking = true }, Modifier.fillMaxWidth()) }
        }
    }
    if (isAsking) ConfirmDialog("Cancel this entry?", "It is removed from the balance for everyone.", "Cancel entry", { isAsking = false },
        { isAsking = false; onCancelEntry() }, isBusy)
}

@Composable
private fun PartyRow(party: BillParty, onClick: () -> Unit) {
    LedgerRow(party.name, party.kind, leading = { FaceTile(party.name, photoFor(party.photoKey), party.isGroup) }, onClick = onClick, divider = true,
        trailing = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = Muted) })
}

@Composable
private fun ShareRow(row: BreakdownRowUiState, ownName: String, photoKey: String?, hasDivider: Boolean) {
    val name: String = if (row.isSelf) ownName.ifBlank { row.label } else row.label
    LedgerRow(if (row.isSelf && name != row.label) "$name (You)" else name, row.note, leading = { FaceTile(name, photoFor(photoKey)) }, divider = hasDivider,
        trailing = { Text(row.amountText, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold) })
}

/** A fact's name on the left and its value on the right. */
@Composable
internal fun DetailLine(label: String, value: String, hasDivider: Boolean) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = Muted, fontSize = 14.sp)
        Text(value, Modifier.weight(1f), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
    }
    if (hasDivider) ListDivider()
}
