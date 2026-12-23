package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.HelpText
import kotlin.math.roundToInt
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.domain.SpendLimitDraft
import com.just_sri.suvidha.expenses.domain.SpendPeriod
import com.just_sri.suvidha.expenses.domain.toAmountText
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.IconTile
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.UnsavedChangesGuard
import com.just_sri.suvidha.expenses.ui.components.SaveHeaderButton
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.money
import com.just_sri.suvidha.expenses.ui.components.Segments
import com.just_sri.suvidha.expenses.ui.components.SharedFilterChip
import com.just_sri.suvidha.expenses.ui.components.AppSwitch
import com.just_sri.suvidha.expenses.ui.components.Panel

private const val ENABLED_ALPHA: Float = 1f
private const val DISABLED_ALPHA: Float = 0.4f

@Composable
internal fun SpendLimitScreen(model: AppViewModel, back: () -> Unit): Unit {
    val saved: SpendLimitDraft = remember(model.spendLimit) { SpendLimitDraft.from(model.spendLimit) }
    var draft: SpendLimitDraft by remember { mutableStateOf(saved) }
    var isAskingToDiscard: Boolean by remember { mutableStateOf(false) }
    val hasChanges: Boolean = draft != saved
    UnsavedChangesGuard(hasChanges, isAskingToDiscard, { isAskingToDiscard = it }, back)
    SpendLimitContent(
        draft = draft,
        currencySymbol = model.currency,
        canSave = hasChanges && draft.isSaveable(),
        onDraftChange = { draft = it },
        onSave = { saveDraft(model, draft, back) },
        onBack = { if (hasChanges) isAskingToDiscard = true else back() }
    )
}

private fun saveDraft(model: AppViewModel, draft: SpendLimitDraft, back: () -> Unit) {
    val config: SpendLimitConfig = draft.toConfig()
    model.updateSpendLimit(config)
    model.message = savedMessage(config, model.currency)
    back()
}

private fun savedMessage(config: SpendLimitConfig, currencySymbol: String): String {
    if (!config.isEnabled) return "Spending limit disabled"
    val formatted: String = formatAmount(currencySymbol, config.amountFor(config.period))
    return "${config.period.label} limit of $formatted saved"
}

internal fun formatAmount(currencySymbol: String, amount: Double): String = currencySymbol + money(amount)

@Composable
internal fun SpendLimitContent(
    draft: SpendLimitDraft,
    currencySymbol: String,
    canSave: Boolean,
    onDraftChange: (SpendLimitDraft) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
): Unit {
    val isEnabled: Boolean = draft.config.isEnabled
    val fields: @Composable () -> Unit = {
        PageList {
            item { HelpText("Get alerts as you near your limit.") }
            item { MasterSwitchCard(isEnabled) { onDraftChange(draft.withEnabled(it)) } }
            item {
                Column(Modifier.alpha(limitAlpha(isEnabled)), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeading("Limit period")
                    Segments(SpendPeriod.entries.map { it.label }, draft.config.period.label, { label: String -> onDraftChange(draft.selectPeriod(SpendPeriod.entries.first { it.label == label })) }, enabled = isEnabled)
                    AmountCard(draft.amountText, currencySymbol, draft.config.period.hint, isEnabled) { onDraftChange(draft.withAmountText(it)) }
                }
            }
            item {
                Column(Modifier.alpha(limitAlpha(isEnabled)), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeading("Suggested amounts")
                    PresetPills(draft, currencySymbol, isEnabled) { onDraftChange(draft.withAmountText(it.toAmountText())) }
                }
            }
            item {
                Column(Modifier.alpha(limitAlpha(isEnabled)), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeading("Alerts")
                    WarnThresholdCard(
                        isWarnEnabled = draft.config.isWarnThresholdEnabled,
                        percent = draft.config.warnThresholdPercent,
                        isEnabled = isEnabled,
                        onChange = { onDraftChange(draft.withWarnThreshold(it)) },
                        onPercentChange = { onDraftChange(draft.withWarnThresholdPercent(it)) }
                    )
                }
            }
        }
    }
    PageColumn {
        PageHeader("Spend limit", onBack) { SaveHeaderButton(canSave, onSave) }
        fields()
    }
}

private fun limitAlpha(isEnabled: Boolean): Float = if (isEnabled) ENABLED_ALPHA else DISABLED_ALPHA

@Composable
private fun LimitCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Panel(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun MasterSwitchCard(isEnabled: Boolean, onChange: (Boolean) -> Unit) {
    LimitCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Enable spending limit", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                HelpText("Track spending against a target")
            }
            AppSwitch(isEnabled, onChange)
        }
    }
}

@Composable
private fun AmountCard(amountText: String, currencySymbol: String, hint: String, isEnabled: Boolean, onAmountChange: (String) -> Unit) {
    LimitCard {
        Text("Target amount ($currencySymbol)", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(currencySymbol, color = Green, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            BasicTextField(
                value = amountText,
                onValueChange = onAmountChange,
                modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                enabled = isEnabled,
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(Green)
            )
        }
        Text(hint, color = Muted, fontSize = 12.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetPills(draft: SpendLimitDraft, currencySymbol: String, isEnabled: Boolean, onSelect: (Double) -> Unit) {
    val selectedAmount: Double? = draft.parsedAmount()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        draft.config.period.presets.forEach { preset: Double ->
            SharedFilterChip(formatAmount(currencySymbol, preset), preset == selectedAmount, isEnabled) { onSelect(preset) }
        }
    }
}

@Composable
private fun WarnThresholdCard(
    isWarnEnabled: Boolean,
    percent: Int,
    isEnabled: Boolean,
    onChange: (Boolean) -> Unit,
    onPercentChange: (Int) -> Unit
) {
    val canEditPercent: Boolean = isEnabled && isWarnEnabled
    LimitCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                IconTile(Icons.Outlined.Notifications, Ui.Mint, Green)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Warn at $percent% of limit", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    HelpText("Alert before you pass the limit")
                }
                AppSwitch(isWarnEnabled, onChange, isEnabled)
            }
            if (isWarnEnabled) {
                Slider(
                    value = percent.toFloat(),
                    onValueChange = { value: Float -> onPercentChange(snapToStep(value)) },
                    valueRange = SpendLimitConfig.MIN_WARN_THRESHOLD_PERCENT.toFloat()..SpendLimitConfig.MAX_WARN_THRESHOLD_PERCENT.toFloat(),
                    steps = warnThresholdSteps(),
                    enabled = canEditPercent,
                    colors = SliderDefaults.colors(
                        thumbColor = Green,
                        activeTrackColor = Green,
                        inactiveTrackColor = BorderLight,
                        disabledThumbColor = Muted,
                        disabledActiveTrackColor = Muted,
                        disabledInactiveTrackColor = BorderLight
                    )
                )
            }
        }
    }
}

private fun snapToStep(value: Float): Int {
    val stepped: Int = (value / SpendLimitConfig.WARN_THRESHOLD_STEP_PERCENT).roundToInt() * SpendLimitConfig.WARN_THRESHOLD_STEP_PERCENT
    return stepped.coerceIn(SpendLimitConfig.MIN_WARN_THRESHOLD_PERCENT, SpendLimitConfig.MAX_WARN_THRESHOLD_PERCENT)
}

/** Slider steps are the gaps between positions, not the positions themselves. */
private fun warnThresholdSteps(): Int =
    (SpendLimitConfig.MAX_WARN_THRESHOLD_PERCENT - SpendLimitConfig.MIN_WARN_THRESHOLD_PERCENT) / SpendLimitConfig.WARN_THRESHOLD_STEP_PERCENT - 1

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SpendLimitEnabledPreview() {
    SuvidhaTheme {
        SpendLimitContent(
            draft = SpendLimitDraft.from(SpendLimitConfig.DEFAULT),
            currencySymbol = "₹",
            canSave = true,
            onDraftChange = {},
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SpendLimitDisabledPreview() {
    SuvidhaTheme {
        SpendLimitContent(
            draft = SpendLimitDraft.from(SpendLimitConfig.DEFAULT.copy(isEnabled = false)),
            currencySymbol = "₹",
            canSave = true,
            onDraftChange = {},
            onSave = {},
            onBack = {}
        )
    }
}
