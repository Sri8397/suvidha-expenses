package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.HelpText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.domain.LoanCalculator
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import com.just_sri.suvidha.expenses.ui.theme.money

private val DECIMAL_KEYBOARD: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
private val WHOLE_NUMBER_KEYBOARD: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)

@Composable
internal fun EmiCalculatorScreen(model: AppViewModel, back: () -> Unit): Unit {
    var principalText: String by rememberSaveable { mutableStateOf("") }
    var rateText: String by rememberSaveable { mutableStateOf("") }
    var monthsText: String by rememberSaveable { mutableStateOf("") }
    val symbol: String = currencySymbol(model.currency)
    val principal: Double = principalText.toDoubleOrNull() ?: 0.0
    val rate: Double = rateText.toDoubleOrNull() ?: 0.0
    val months: Int = monthsText.toIntOrNull() ?: 0
    val monthly: Double = LoanCalculator.monthlyPayment(principal, rate, months)
    PageColumn {
        PageHeader("EMI calculator", back)
        PageList {
            item { HelpText("Monthly payment for a loan.") }
            item { InputField(principalText, { principalText = it }, "0", "Loan amount ($symbol)", keyboard = DECIMAL_KEYBOARD) }
            item { InputField(rateText, { rateText = it }, "0", "Annual interest (%)", keyboard = DECIMAL_KEYBOARD) }
            item { InputField(monthsText, { monthsText = it }, "0", "Months", keyboard = WHOLE_NUMBER_KEYBOARD) }
            item { ResultRow("Monthly payment", "$symbol${money(monthly)}") }
            item { ResultRow("Total interest", "$symbol${money(LoanCalculator.totalInterest(principal, rate, months))}") }
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String): Unit {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 14.sp)
        Text(value, color = Green, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}
