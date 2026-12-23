package com.just_sri.suvidha.expenses.ui.screens.expenses

import com.just_sri.suvidha.expenses.ui.components.heroControlSurface
import com.just_sri.suvidha.expenses.ui.components.HeroSurface
import androidx.compose.foundation.Canvas as ChartCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.domain.PeriodSpan
import com.just_sri.suvidha.expenses.domain.TrendMode
import com.just_sri.suvidha.expenses.domain.buildTrendPeriods
import com.just_sri.suvidha.expenses.domain.expenseDay
import com.just_sri.suvidha.expenses.domain.heroEyebrow
import com.just_sri.suvidha.expenses.domain.heroSubtitle
import com.just_sri.suvidha.expenses.domain.isTrendAtCurrentPeriod
import com.just_sri.suvidha.expenses.domain.trendPointLabel
import com.just_sri.suvidha.expenses.domain.trendRangeText
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.money
import java.time.LocalDate

private val TREND_NAV_BUTTON_SIZE: Dp = 20.dp
private val TREND_NAV_ICON_SIZE: Dp = 16.dp
private val TREND_NAV_GAP: Dp = 4.dp
private const val DISABLED_TREND_NAV_ALPHA: Float = 0.38f

@Composable
internal fun TotalHeroCard(
    section: String,
    onSectionChange: (String) -> Unit,
    total: Double,
    count: Int,
    currency: String,
    isToday: Boolean,
    span: PeriodSpan,
    mode: TrendMode,
    today: LocalDate,
    onSelectDate: () -> Unit,
    isTodayButtonVisible: Boolean,
    onSelectToday: () -> Unit,
    chart: (@Composable () -> Unit)? = null
): Unit {
    val eyebrowColor: Color = Green
    val amountColor: Color = Green
    val countColor: Color = Muted
    val calendarBg: Color = heroControlSurface
    val calendarBorderModifier: Modifier = Modifier.border(1.dp, BorderLight, CircleShape)
    val calendarTint: Color = Ink
    HeroSurface {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val eyebrowText: String = if (isToday) {
                    if (section == "Spend") "SPENT TODAY" else "EARNED TODAY"
                } else {
                    heroEyebrow(section == "Spend", mode, span, today, true)
                }
                Text(
                    text = eyebrowText,
                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp),
                    color = eyebrowColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.84.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ModeSegmentedToggle(
                    selected = section,
                    onSelect = onSectionChange
                )
            }
            val formattedAmount: String = "$currency${money(total)}"
            Text(
                text = formattedAmount,
                color = amountColor,
                fontSize = if (formattedAmount.length > 14) 26.sp else 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                lineHeight = 34.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val countText: String = if (isToday) {
                    if (section == "Spend") {
                        if (count == 1) "1 expense today" else "$count expenses today"
                    } else {
                        if (count == 0) "No income today" else if (count == 1) "1 income record today" else "$count income records today"
                    }
                } else {
                    heroSubtitle(count, section == "Spend", mode, span, today, true)
                }
                Text(
                    text = countText,
                    color = countColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isTodayButtonVisible) {
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(calendarBg, CircleShape)
                            .then(calendarBorderModifier)
                            .clickable(onClick = onSelectToday)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "Today", color = calendarTint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                IconButton(
                    onClick = onSelectDate,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(calendarBg, CircleShape)
                        .then(calendarBorderModifier)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Select date",
                        tint = calendarTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                }
            }
            chart?.let { content: @Composable () -> Unit ->
                HorizontalDivider(color = BorderLight)
                content()
            }
        }
    }
}

@Composable
private fun ModeSegmentedToggle(
    selected: String,
    onSelect: (String) -> Unit
): Unit {
    val isDark: Boolean = LocalSuvidhaColors.current.isDark
    val containerBg: Color = heroControlSurface
    val containerBorder: Modifier = Modifier.border(1.dp, BorderLight, CircleShape)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerBg)
            .then(containerBorder)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("Spend", "Earn").forEach { option: String ->
            val isSelected: Boolean = selected == option
            val activeBg: Color = Ui.Mint
            val activeTextColor: Color = Green
            val inactiveTextColor: Color = Muted
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) activeBg else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    color = if (isSelected) activeTextColor else inactiveTextColor,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
internal fun SpendingTrendPanel(
    mode: TrendMode,
    modeName: String,
    onModeChange: (String) -> Unit,
    anchor: LocalDate?,
    selectedDate: LocalDate?,
    source: List<Expense>,
    model: AppViewModel,
    onSelectPeriod: (LocalDate) -> Unit,
    onShiftPeriod: (Int) -> Unit
): Unit {
    val today: LocalDate = LocalDate.now(model.zone)
    val periods: List<PeriodSpan> = buildTrendPeriods(mode, today, anchor)
    val rangeText: String = trendRangeText(mode, periods)
    val canGoForward: Boolean = !isTrendAtCurrentPeriod(mode, today, anchor)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrendRangeNav(
                rangeText = rangeText,
                canGoForward = canGoForward,
                onPrevPeriod = { onShiftPeriod(1) },
                onNextPeriod = { onShiftPeriod(-1) },
                modifier = Modifier.weight(1f, fill = false)
            )
            PeriodSegmentedToggle(
                selected = modeName,
                onSelect = onModeChange
            )
        }
        ExpenseChart(
            expenses = source,
            mode = mode,
            periods = periods,
            selectedIndex = periods.indexOfFirst { selectedDate != null && selectedDate in it },
            model = model,
            onSelect = onSelectPeriod
        )
    }
}

private val CHART_HEIGHT: Dp = 96.dp
private const val SELECTION_LINE_ALPHA: Float = 0.45f

@Composable
private fun TrendRangeNav(
    rangeText: String,
    canGoForward: Boolean,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    modifier: Modifier = Modifier
): Unit {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TREND_NAV_GAP)
    ) {
        TrendNavButton(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Previous period", true, onPrevPeriod)
        Text(
            text = rangeText,
            color = Ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        TrendNavButton(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next period", canGoForward, onNextPeriod)
    }
}

@Composable
private fun TrendNavButton(
    icon: ImageVector,
    contentDescription: String,
    isEnabled: Boolean,
    onClick: () -> Unit
): Unit {
    val tint: Color = if (isEnabled) Muted else Muted.copy(alpha = DISABLED_TREND_NAV_ALPHA)
    IconButton(onClick = onClick, enabled = isEnabled, modifier = Modifier.size(TREND_NAV_BUTTON_SIZE)) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(TREND_NAV_ICON_SIZE))
    }
}

@Composable
private fun PeriodSegmentedToggle(
    selected: String,
    onSelect: (String) -> Unit
): Unit {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val isDark: Boolean = colors.isDark
    val borderLightColor: Color = BorderLight
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Ui.Neutral)
            .then(if (isDark) Modifier.border(1.dp, borderLightColor, CircleShape) else Modifier)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrendMode.entries.forEach { mode: TrendMode ->
            val option: String = mode.name
            val isSelected: Boolean = selected == option
            val activeBg: Color = if (isDark) colors.surfaceHover else Green
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isSelected) activeBg else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    color = if (isSelected) (if (isDark) Ink else colors.onGreen) else Muted,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ExpenseChart(
    expenses: List<Expense>,
    mode: TrendMode,
    periods: List<PeriodSpan>,
    selectedIndex: Int,
    model: AppViewModel,
    onSelect: (LocalDate) -> Unit
): Unit {
    val values: List<Double> = periods.map { period: PeriodSpan ->
        expenses.filter { expenseDay(it.date, model.zone) in period }.sumOf { it.amount }
    }
    val maximum: Double = (values.maxOrNull() ?: 0.0).coerceAtLeast(100.0)
    val borderLightColor: Color = BorderLight
    val greenColor: Color = Green
    val cardSurfaceColor: Color = LocalSuvidhaColors.current.cardSurface
    val isDark: Boolean = LocalSuvidhaColors.current.isDark
    Column {
        ChartCanvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(CHART_HEIGHT)
                .pointerInput(periods) {
                    detectTapGestures { tap: Offset ->
                        val colWidth: Float = size.width / periods.size.coerceAtLeast(1).toFloat()
                        val index: Int = (tap.x / colWidth).toInt().coerceIn(periods.indices)
                        onSelect(periods[index].start)
                    }
                }
        ) {
            val top: Float = 6.dp.toPx()
            val mid: Float = size.height / 2f
            val base: Float = size.height - 8.dp.toPx()
            val colWidth: Float = size.width / values.size.coerceAtLeast(1).toFloat()
            listOf(top, mid, base).forEach { y: Float ->
                drawLine(
                    color = borderLightColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            val points: List<Offset> = values.mapIndexed { i: Int, value: Double ->
                val x: Float = (i + 0.5f) * colWidth
                val y: Float = base - ((value / maximum).toFloat() * (base - top))
                Offset(x, y)
            }
            if (points.isNotEmpty()) {
                val linePath: Path = Path().apply {
                    points.forEachIndexed { i: Int, pt: Offset -> if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y) }
                }
                drawPath(
                    path = linePath,
                    color = greenColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                points.getOrNull(selectedIndex)?.let { pt: Offset ->
                    drawLine(color = greenColor.copy(alpha = SELECTION_LINE_ALPHA), start = Offset(pt.x, pt.y), end = Offset(pt.x, base), strokeWidth = 1.dp.toPx())
                }
                points.forEachIndexed { i: Int, pt: Offset ->
                    if (i == selectedIndex) {
                        drawCircle(color = greenColor, radius = 5.dp.toPx(), center = pt)
                    } else {
                        drawCircle(color = greenColor, radius = 3.5.dp.toPx(), center = pt)
                        drawCircle(color = cardSurfaceColor, radius = 2.dp.toPx(), center = pt)
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            periods.forEachIndexed { i: Int, span: PeriodSpan ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = trendPointLabel(mode, span, i),
                        color = if (i == selectedIndex) Ink else Muted,
                        fontSize = 11.sp,
                        fontWeight = if (i == selectedIndex) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun TotalHeroCardPreview(): Unit {
    SuvidhaTheme {
        TotalHeroCard(
            section = "Spend",
            onSectionChange = {},
            total = 300.0,
            count = 1,
            currency = "₹",
            isToday = true,
            span = PeriodSpan(LocalDate.now(), LocalDate.now()),
            mode = TrendMode.Week,
            today = LocalDate.now(),
            onSelectDate = {},
            isTodayButtonVisible = false,
            onSelectToday = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 411)
@Composable
private fun SpendingTrendPanelPreview(): Unit {
    SuvidhaTheme {
        Panel {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Spending trend",
                            color = Ink,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "1–30 Oct",
                            color = Muted,
                            fontSize = 11.sp
                        )
                    }
                    PeriodSegmentedToggle(
                        selected = "Week",
                        onSelect = {}
                    )
                }
            }
        }
    }
}
