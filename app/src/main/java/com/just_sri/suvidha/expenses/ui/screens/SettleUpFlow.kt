package com.just_sri.suvidha.expenses.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.domain.SettlementMethod
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.domain.UpiPayment
import com.just_sri.suvidha.expenses.domain.editableAmountText
import com.just_sri.suvidha.expenses.domain.upiAmount
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.SettleContext
import com.just_sri.suvidha.expenses.ui.SettleInputs
import com.just_sri.suvidha.expenses.ui.SettleStep
import com.just_sri.suvidha.expenses.ui.buildSettleUiState
import com.just_sri.suvidha.expenses.ui.components.SettleActions
import com.just_sri.suvidha.expenses.ui.components.SettleUpSheet
import com.just_sri.suvidha.expenses.ui.components.sanitizeAmount
import com.just_sri.suvidha.expenses.ui.settlePayMinor

private const val PAYMENT_NOTE: String = "Suvidha settle up"
private const val RECORD_FAILED_MESSAGE: String = "Could not record this settlement. Check the amount and try again."

/** Holds the settle-up sheet's typed values and where it is in the flow. */
private class SettleForm(owedText: String, savedUpiId: String?) {
    val amount: MutableState<String> = mutableStateOf(owedText)
    val savedUpiId: MutableState<String?> = mutableStateOf(savedUpiId)
    val isEditingUpi: MutableState<Boolean> = mutableStateOf(savedUpiId == null)
    val upiDraft: MutableState<String> = mutableStateOf("")
    val step: MutableState<SettleStep> = mutableStateOf(SettleStep.FORM)
    val method: MutableState<SettlementMethod?> = mutableStateOf(null)

    /** True from the moment the UPI app opens until the person is back in Suvidha. */
    val isAwaitingReturn: MutableState<Boolean> = mutableStateOf(false)
    val hasLeftApp: MutableState<Boolean> = mutableStateOf(false)

    fun inputs(isBusy: Boolean): SettleInputs = SettleInputs(amount.value, savedUpiId.value, isEditingUpi.value, upiDraft.value, step.value, method.value, isBusy)
}

/**
 * Pays back what you owe a friend. The UPI app moves the money; when you come back, Suvidha asks whether it went through
 * and only then sends the settlement to your friend, who approves or declines it.
 */
@Composable
internal fun SettleUpHost(friend: Friend, owedMinor: Long, currencyCode: String, model: AppViewModel, onDismiss: () -> Unit) {
    val context: Context = LocalContext.current
    val form: SettleForm = remember { SettleForm(editableAmountText(owedMinor, currencyCode), model.upiIdFor(friend.id)) }
    val settleContext = SettleContext(friend.name, currencyCode, owedMinor)
    ConfirmOnReturn(form)
    val actions = SettleActions(
        onAmountChange = { typed: String -> form.amount.value = sanitizeAmount(typed, SharedSplitMoney.digits(currencyCode)) },
        onUpiDraftChange = { typed: String -> form.upiDraft.value = typed.replace(" ", "") },
        onEditUpi = { editUpiId(form) },
        onSaveUpi = { saveUpiId(form, friend, model) },
        onPayByUpi = { payByUpi(context, form, settleContext, friend, model) },
        onPayCash = { record(form, settleContext, friend, model, SettlementMethod.CASH) },
        onConfirmPaid = { record(form, settleContext, friend, model, SettlementMethod.UPI) },
        onConfirmNotPaid = { form.step.value = SettleStep.FORM },
        onClose = onDismiss,
    )
    SettleUpSheet(buildSettleUiState(settleContext, form.inputs(model.busy)), actions)
}

/** After the UPI app has taken over the screen, coming back (ON_RESUME) asks whether the payment went through. */
@Composable
private fun ConfirmOnReturn(form: SettleForm) {
    val owner: LifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _: LifecycleOwner, event: Lifecycle.Event ->
            if (event == Lifecycle.Event.ON_STOP && form.isAwaitingReturn.value) form.hasLeftApp.value = true
            if (event == Lifecycle.Event.ON_RESUME && form.isAwaitingReturn.value && form.hasLeftApp.value) {
                form.isAwaitingReturn.value = false
                form.hasLeftApp.value = false
                form.step.value = SettleStep.CONFIRM
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
}

private fun editUpiId(form: SettleForm) {
    form.upiDraft.value = form.savedUpiId.value.orEmpty()
    form.isEditingUpi.value = true
}

private fun saveUpiId(form: SettleForm, friend: Friend, model: AppViewModel) {
    val upiId: String = form.upiDraft.value.trim()
    if (!UpiPayment.isValidUpiId(upiId)) return
    model.saveUpiId(friend.id, upiId)
    form.savedUpiId.value = upiId
    form.isEditingUpi.value = false
}

private fun payByUpi(context: Context, form: SettleForm, settleContext: SettleContext, friend: Friend, model: AppViewModel) {
    val upiId: String = form.savedUpiId.value ?: return
    val payMinor: Long = settlePayMinor(settleContext, form.inputs(false))
    val uri: String = UpiPayment.buildUri(upiId, friend.name, upiAmount(payMinor, settleContext.currencyCode), PAYMENT_NOTE) ?: return
    try {
        form.hasLeftApp.value = false
        form.isAwaitingReturn.value = true
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, Uri.parse(uri)), "Pay with"))
    } catch (missing: ActivityNotFoundException) {
        form.isAwaitingReturn.value = false
        model.showFailure(missing, "No UPI app found on this phone")
    }
}

/** Sends the settlement to the friend once, for their approval. The step changes first, so a second tap finds nothing left to do. */
private fun record(form: SettleForm, settleContext: SettleContext, friend: Friend, model: AppViewModel, method: SettlementMethod) {
    if (form.step.value == SettleStep.DONE) return
    val payMinor: Long = settlePayMinor(settleContext, form.inputs(false))
    if (payMinor <= 0L) return
    val previousStep: SettleStep = form.step.value
    form.step.value = SettleStep.DONE
    form.method.value = method
    val paid: String = SharedSplitMoney.format(payMinor, settleContext.currencyCode)
    if (!model.requestDirectSettlement(friend.id, method.title, paid)) {
        form.step.value = previousStep
        model.message = RECORD_FAILED_MESSAGE
    }
}
