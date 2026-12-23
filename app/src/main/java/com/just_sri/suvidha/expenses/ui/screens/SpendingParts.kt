package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import com.just_sri.suvidha.expenses.ui.components.ListDivider
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.categoryIcon
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalCurrency
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

private val TILE_SIZE: Dp = 44.dp
private val TILE_RADIUS: Dp = 14.dp
private val METER_HEIGHT: Dp = 8.dp
private const val TINT_STRENGTH: Float = 0.75f

/** Category colours are mixes of the style's own colours, so every colour style stays inside its palette. The same name always gets the same one. */
@Composable
internal fun categoryTint(category: String): Color {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val base: Color = colors.palette.neutrals.background
    val tints: List<Color> = listOf(colors.palette.accent.base, colors.palette.confirm.light, colors.palette.secondary.light, colors.palette.accent.light, colors.palette.primary.light)
    return lerp(base, tints[category.lowercase().hashCode().mod(tints.size)], TINT_STRENGTH)
}

/** What is written or drawn on a [categoryTint]. The tints are light in every style, so this is the darker of the style's text and background. */
@Composable
internal fun onCategoryTint(): Color = LocalSuvidhaColors.current.palette.neutrals.text

@Composable
internal fun CategoryTile(category: String, isIncome: Boolean) {
    val background: Color = if (isIncome) LocalSuvidhaColors.current.palette.confirm.light else categoryTint(category)
    Box(Modifier.size(TILE_SIZE).clip(RoundedCornerShape(TILE_RADIUS)).background(background), contentAlignment = Alignment.Center) {
        Icon(if (isIncome) Icons.Outlined.ArrowDownward else categoryIcon(category), null, Modifier.size(22.dp), tint = onCategoryTint())
    }
}

/** A thin bar showing [fraction] of a whole. */
@Composable
internal fun Meter(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(METER_HEIGHT).clip(CircleShape).background(LocalSuvidhaColors.current.surfaceMuted)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(color))
    }
}

/** One day's records under its heading, sharing one panel. */
@Composable
internal fun DayRecords(group: DayGroup, incomeCategories: Collection<String>, onOpen: (Expense) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading(group.heading)
        Panel {
            group.entries.forEachIndexed { index: Int, expense: Expense ->
                RecordRow(expense, isIncomeCategory(expense.category, incomeCategories)) { onOpen(expense) }
                if (index < group.entries.lastIndex) ListDivider()
            }
        }
    }
}

@Composable
private fun RecordRow(expense: Expense, isIncome: Boolean, onClick: () -> Unit) {
    val amount: String = (if (isIncome) "+" else "−") + formatAmount(LocalCurrency.current, expense.amount)
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CategoryTile(expense.category, isIncome)
        Column(Modifier.weight(1f)) {
            Text(expense.description.ifBlank { expense.category }, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(expense.category, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(amount, color = if (isIncome) LocalSuvidhaColors.current.confirm else Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}
