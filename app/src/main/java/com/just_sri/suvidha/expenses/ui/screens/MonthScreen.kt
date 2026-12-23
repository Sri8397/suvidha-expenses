package com.just_sri.suvidha.expenses.ui.screens

import java.time.format.TextStyle
import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.MonthScene
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.ListDivider
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalCurrency
import com.just_sri.suvidha.expenses.ui.theme.LocalZoneId
import com.just_sri.suvidha.expenses.ui.theme.Muted
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH_TITLE: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** One month: the total, each category with its share, and the records. Tapping a category shows only its records. */
@Composable
internal fun MonthScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val zoneId: ZoneId = LocalZoneId.current
    val today: LocalDate = LocalDate.now(zoneId)
    var monthsBack: Int by rememberSaveable { mutableStateOf(0) }
    var category: String? by rememberSaveable { mutableStateOf(null) }
    val month: YearMonth = YearMonth.from(today).minusMonths(monthsBack.toLong())
    val summary: MonthSummary = remember(data.expenses, model.incomeCategories, month, zoneId) { monthSummary(data.expenses, model.incomeCategories, month, zoneId) }
    val shown: List<DayGroup> = groupByDay(summary.entries.filter { category == null || (it.category == category && !isIncomeCategory(it.category, model.incomeCategories)) }, today, zoneId)
    PageColumn {
        PageHeader(month.format(MONTH_TITLE), back) {
            IconButton({ monthsBack++; category = null }, Modifier.size(48.dp)) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Earlier month", tint = Ink) }
            IconButton({ monthsBack--; category = null }, Modifier.size(48.dp), enabled = monthsBack > 0) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Later month", tint = if (monthsBack > 0) Ink else Muted) }
        }
        PageList {
            item { SpentHero(summary, month) }
            item { SectionHeading("Where it went") }
            item { CategoryShares(summary, category) { name: String -> category = name.takeUnless { it == category } } }
            category?.let { name: String -> item { SecondaryButton("$name only. Show all", { category = null }, Modifier.fillMaxWidth()) } }
            shown.forEach { group: DayGroup -> item { DayRecords(group, model.incomeCategories) { navigate("expense/${it.id}") } } }
        }
    }
}

@Composable
private fun SpentHero(summary: MonthSummary, month: YearMonth) {
    val symbol: String = LocalCurrency.current
    InkHeroCard { hero: InkHeroColors ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Spent", color = hero.muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            InkHeroChip(seasonOf(month.monthValue), hero)
        }
        InkHeroAmount(formatAmount(symbol, summary.spent), hero.text)
        Text("Earned ${formatAmount(symbol, summary.earned)}", color = hero.muted, fontSize = 14.sp)
        val largest: Double = summary.categories.firstOrNull()?.amount ?: 1.0
        MonthScene(hero, summary.categories.map { categoryTint(it.name) to (it.amount / largest).toFloat() },
            month.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()), seasonOf(month.monthValue))
    }
}

@Composable
private fun CategoryShares(summary: MonthSummary, selected: String?, onSelect: (String) -> Unit) {
    if (summary.categories.isEmpty()) {
        Text("Nothing was spent this month.", color = Muted, fontSize = 14.sp)
        return
    }
    val largest: Double = summary.categories.first().amount
    Panel {
        summary.categories.forEachIndexed { index: Int, total: CategoryTotal ->
            Row(Modifier.fillMaxWidth().clickable(onClickLabel = if (total.name == selected) "Show all" else "Show only ${total.name}") { onSelect(total.name) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CategoryTile(total.name, isIncome = false)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(total.name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Meter((total.amount / largest).toFloat(), categoryTint(total.name))
                }
                Text(formatAmount(LocalCurrency.current, total.amount), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            if (index < summary.categories.lastIndex) ListDivider()
        }
    }
}

private fun seasonOf(month: Int): String = when (month) {
    12, 1, 2 -> "Winter"
    3, 4, 5 -> "Summer"
    6, 7, 8, 9 -> "Monsoon"
    else -> "Autumn"
}
