package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.MAX_SETTLEMENT_MINOR
import com.just_sri.suvidha.expenses.domain.SettleHint
import com.just_sri.suvidha.expenses.domain.SettleHintKind
import com.just_sri.suvidha.expenses.domain.SettlementMethod
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.domain.UpiPayment
import com.just_sri.suvidha.expenses.domain.minorAmountText
import com.just_sri.suvidha.expenses.domain.settleHint
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol

internal enum class SettleStep { FORM, CONFIRM, DONE }

/** Who is being paid, in which currency, and how much is owed. */
internal data class SettleContext(val friendName: String, val currencyCode: String, val owedMinor: Long)

internal data class SettleInputs(
    val amountText: String,
    val savedUpiId: String?,
    val isEditingUpi: Boolean,
    val upiDraft: String,
    val step: SettleStep,
    val method: SettlementMethod?,
    val isBusy: Boolean,
)

/** The settle-up sheet draws exactly this. Every sentence and amount is decided here. */
internal data class SettleUiState(
    val step: SettleStep,
    val heading: String,
    val subtitle: String,
    val currencySymbol: String,
    val fractionDigits: Int,
    val amountText: String,
    val hintText: String,
    val hintTone: SummaryTone,
    val showsUpi: Boolean,
    val upiLabel: String,
    val upiId: String,
    val isEditingUpi: Boolean,
    val upiDraft: String,
    val upiError: String?,
    val canSaveUpi: Boolean,
    val payLabel: String,
    val canPayByUpi: Boolean,
    val canPayCash: Boolean,
    val confirmTitle: String,
    val doneCardTitle: String,
    val doneCardAmount: String,
    val doneCardSubtitle: String,
    val doneLine: String,
    val isBusy: Boolean,
)

private const val UPI_ERROR_TEXT: String = "Enter a UPI ID like name@bank"

internal fun settlePayMinor(context: SettleContext, inputs: SettleInputs): Long =
    (SharedSplitMoney.parseMinor(inputs.amountText, context.currencyCode) ?: 0L).takeIf { it <= MAX_SETTLEMENT_MINOR } ?: 0L

internal fun buildSettleUiState(context: SettleContext, inputs: SettleInputs): SettleUiState {
    val payMinor: Long = settlePayMinor(context, inputs)
    val hint: SettleHint = settleHint(context.owedMinor, payMinor)
    val upiId: String = (if (inputs.isEditingUpi) inputs.upiDraft else inputs.savedUpiId.orEmpty()).trim()
    val isUpiValid: Boolean = UpiPayment.isValidUpiId(upiId)
    val showsUpi: Boolean = context.currencyCode == UpiPayment.CURRENCY_CODE
    val payText: String = minorAmountText(payMinor, context.currencyCode)
    val method: SettlementMethod = inputs.method ?: SettlementMethod.UPI
    return SettleUiState(
        step = inputs.step,
        heading = "Settle up with ${context.friendName}",
        subtitle = "You owe ${minorAmountText(context.owedMinor, context.currencyCode)}. Change the amount to pay part of it.",
        currencySymbol = currencySymbol(context.currencyCode),
        fractionDigits = SharedSplitMoney.digits(context.currencyCode),
        amountText = inputs.amountText,
        hintText = hintText(hint, context),
        hintTone = hintTone(hint),
        showsUpi = showsUpi,
        upiLabel = "${context.friendName}'s UPI ID",
        upiId = upiId,
        isEditingUpi = inputs.isEditingUpi,
        upiDraft = inputs.upiDraft,
        upiError = if (inputs.isEditingUpi && upiId.isNotEmpty() && !isUpiValid) UPI_ERROR_TEXT else null,
        canSaveUpi = inputs.isEditingUpi && isUpiValid,
        payLabel = "Pay $payText with UPI app",
        canPayByUpi = !inputs.isBusy && showsUpi && !inputs.isEditingUpi && isUpiValid && payMinor > 0L,
        canPayCash = !inputs.isBusy && payMinor > 0L,
        confirmTitle = "Did your $payText payment go through?",
        doneCardTitle = "${method.title} ✓",
        doneCardAmount = payText,
        doneCardSubtitle = "Waiting for ${context.friendName} to approve",
        doneLine = "Your balance updates when ${context.friendName} approves",
        isBusy = inputs.isBusy,
    )
}

private fun hintText(hint: SettleHint, context: SettleContext): String = when (hint.kind) {
    SettleHintKind.ENTER_AMOUNT -> "Enter an amount"
    SettleHintKind.PARTIAL -> "${minorAmountText(hint.differenceMinor, context.currencyCode)} still owed after this"
    SettleHintKind.FULL -> "Settles everything with ${context.friendName}"
    SettleHintKind.OVERPAY -> "That's ${minorAmountText(hint.differenceMinor, context.currencyCode)} more than you owe. ${context.friendName} will owe you the difference."
}

private fun hintTone(hint: SettleHint): SummaryTone = when (hint.kind) {
    SettleHintKind.ENTER_AMOUNT, SettleHintKind.PARTIAL -> SummaryTone.NEUTRAL
    SettleHintKind.FULL -> SummaryTone.OWED
    SettleHintKind.OVERPAY -> SummaryTone.ERROR
}
