package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.service.CONTACT_NAME_PREFIX
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import com.just_sri.suvidha.expenses.ui.components.SheetButtons
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import com.just_sri.suvidha.expenses.ui.components.PAGE_MARGIN

/**
 * The next step in a 1-to-1 chat, under the balance strip: name an unnamed contact. It also hosts the settle up sheet that the strip opens.
 * Shows nothing when there is nothing to do. Positive [balance] means the friend owes you.
 */
@Composable
internal fun FriendQuickActions(friend: Friend, balance: Double, currencyCode: String, model: AppViewModel, isSettleOpen: Boolean, onSettleClose: () -> Unit) {
    var isNameOpen: Boolean by rememberSaveable(friend.id) { mutableStateOf(false) }
    val amountOwed: Double = if (balance < 0) abs(balance) else 0.0
    if (isSettleOpen) SettleUpHost(friend, owedMinor(amountOwed, currencyCode), currencyCode, model, onSettleClose)
    if (!isUnnamed(friend)) return
    Column(Modifier.fillMaxWidth().padding(start = PAGE_MARGIN, end = PAGE_MARGIN, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isUnnamed(friend)) SecondaryButton("Who is this? Save a nickname", { isNameOpen = true })
    }
    if (isNameOpen) NameFriendSheet(friend, model) { isNameOpen = false }
}

/** The debt in whole minor units, so the sheet starts from the exact amount shown in the chat. */
internal fun owedMinor(amountOwed: Double, currencyCode: String): Long =
    SharedSplitMoney.parseMinor(BigDecimal.valueOf(amountOwed).setScale(SharedSplitMoney.digits(currencyCode), RoundingMode.HALF_UP).toPlainString(), currencyCode) ?: 0L

/** Contacts made from a first message carry a placeholder name until the user names them. */
internal fun isUnnamed(friend: Friend): Boolean = friend.name.startsWith(CONTACT_NAME_PREFIX)

@Composable
internal fun NameFriendSheet(friend: Friend, model: AppViewModel, onClose: () -> Unit) {
    var draftName: String by rememberSaveable(friend.id) { mutableStateOf("") }
    val save: () -> Unit = { model.perform("Name saved", onClose) { model.renameFriend(friend.id, draftName.trim()) } }
    AppSheet("Who is this?", onClose, "They messaged you on Suvidha. Save the name you know them by; it stays on this phone.", model.busy,
        actions = { SheetButtons("Save", save, onClose, model.busy, isConfirmEnabled = draftName.isNotBlank()) }) {
        InputField(draftName, { draftName = it.take(NameLimits.PERSON_NAME) }, "Name you know them by")
    }
}
