package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.notification.AppAlert
import com.just_sri.suvidha.expenses.notification.AlertStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material.icons.outlined.Notifications
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.domain.SpendPeriod
import com.just_sri.suvidha.expenses.domain.spentInPeriod
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.FeatureShape
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SceneStrip
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.TabHeader
import com.just_sri.suvidha.expenses.ui.components.accentTint
import com.just_sri.suvidha.expenses.ui.components.categoryIcon
import com.just_sri.suvidha.expenses.ui.components.inkHeroColors
import com.just_sri.suvidha.expenses.ui.components.rememberCountedAmount
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalCurrency
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.LocalZoneId
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle as MonthTextStyle
import java.util.Locale

private val HERO_PADDING: Dp = 20.dp
private val HERO_AMOUNT_SIZE: TextUnit = 44.sp
private val HERO_SCENE_HEIGHT: Dp = 130.dp
private val CARD_PADDING: Dp = 16.dp
private val BLOCK_HEIGHT: Dp = 64.dp
private val BLOCK_RADIUS: Dp = 12.dp
private const val BLOCK_NAME_SHARE: Double = 0.2
private const val MIN_BLOCK_WEIGHT: Float = 0.12f
private const val RECENT_RECORDS: Int = 5

/** Home answers "what did I spend this month": the total, how much of the limit is left, where it went and the latest records. */
@Composable
internal fun HomeScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit) {
    val zoneId: ZoneId = LocalZoneId.current
    val today: LocalDate = LocalDate.now(zoneId)
    val month: MonthSummary = remember(data.expenses, model.incomeCategories, today, zoneId) { monthSummary(data.expenses, model.incomeCategories, YearMonth.from(today), zoneId) }
    val recent: List<DayGroup> = remember(data.expenses, today, zoneId) { groupByDay(data.expenses.sortedByDescending { it.date }.take(RECENT_RECORDS), today, zoneId) }
    val groups: List<SharedGroupEntity> = data.groups.filter { model.showLeftGroups || !data.hasLeft(it.id) }
    val approvals: Int = remember(data, groups) { data.approvalsWaiting(groups) }
    val period: SpendPeriod = model.spendLimit.period
    val limit: Double = if (model.spendLimit.isEnabled) model.spendLimit.amountFor(period) else 0.0
    val spentInLimit: Double = remember(data.expenses, period, today, zoneId, model.incomeCategories) { spentInPeriod(data.expenses, period, today, zoneId, model.incomeCategories) }
    PageColumn {
        TabHeader("Suvidha") {
            NotificationBell { navigate("notifications") }
            IconButton({ navigate("search") }, Modifier.size(48.dp)) { Icon(Icons.Outlined.Search, "Search", tint = Ink) }
        }
        PageList(bottomPadding = 96.dp) {
            item { MonthHero(month, today) { navigate("month") } }
            if (approvals > 0) item { ApprovalsBanner(approvalsBannerTitle(approvals)) { navigate("chats") } }
            if (limit > 0.0 || month.categories.isNotEmpty()) item { MonthCard(month, period, spentInLimit, limit) { navigate("month") } }
            if (recent.isEmpty()) item { Text("Nothing yet. Tap + to add your first one.", color = Muted, fontSize = 14.sp) }
            recent.forEach { group: DayGroup -> item { DayRecords(group, model.incomeCategories) { navigate("expense/${it.id}") } } }
            if (data.expenses.size > RECENT_RECORDS) item { SecondaryButton("See all by month", { navigate("month") }, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun MonthHero(month: MonthSummary, today: LocalDate, onOpen: () -> Unit) {
    val hero: InkHeroColors = inkHeroColors(LocalSuvidhaColors.current)
    val symbol: String = LocalCurrency.current
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = FeatureShape, color = hero.background) {
        Column {
            Column(Modifier.padding(start = HERO_PADDING, top = HERO_PADDING, end = HERO_PADDING), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Spent this month", color = hero.muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text(today.month.getDisplayName(MonthTextStyle.FULL, Locale.ENGLISH), color = hero.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(formatAmount(symbol, rememberCountedAmount(month.spent)), color = hero.text, fontSize = HERO_AMOUNT_SIZE, fontWeight = FontWeight.Bold,
                    maxLines = 1, softWrap = false, style = TextStyle(fontFeatureSettings = "tnum"))
                if (month.earned > 0.0) EarnedAndSaved(month, hero)
            }
            SceneStrip(Modifier.fillMaxWidth().height(HERO_SCENE_HEIGHT), background = hero.background, line = hero.text)
        }
    }
}

@Composable
private fun EarnedAndSaved(month: MonthSummary, hero: InkHeroColors) {
    val symbol: String = LocalCurrency.current
    val saved: Double = month.earned - month.spent
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("Earned", color = hero.muted, fontSize = 13.sp)
            Text(formatAmount(symbol, month.earned), color = hero.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(if (saved < 0.0) "Short by" else "Saved", color = hero.muted, fontSize = 13.sp)
            Text((if (saved < 0.0) "−" else "+") + formatAmount(symbol, kotlin.math.abs(saved)), color = hero.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** What is left of the monthly limit, and the month's categories as blocks sized by what each took. */
@Composable
private fun MonthCard(month: MonthSummary, period: SpendPeriod, spentInLimit: Double, limit: Double, onOpen: () -> Unit) {
    Panel {
        Column(Modifier.clickable(onClickLabel = "See this month by category", onClick = onOpen).padding(CARD_PADDING), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (limit > 0.0) LimitBar(period, spentInLimit, limit)
            if (month.categories.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Where it went", Modifier.weight(1f), color = Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("See all", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = Ink)
                }
                CategoryBlocks(month)
            }
        }
    }
}

@Composable
private fun LimitBar(period: SpendPeriod, spent: Double, limit: Double) {
    val symbol: String = LocalCurrency.current
    val left: Double = limit - spent
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatAmount(symbol, kotlin.math.abs(left)) + if (left < 0.0) " over" else " left", color = if (left < 0.0) Danger else Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("of ${formatAmount(symbol, limit)} ${period.label.lowercase()} limit", color = Muted, fontSize = 13.sp)
        }
        Meter((spent / limit).toFloat(), if (left < 0.0) colors.danger else colors.palette.accent.base)
    }
}

@Composable
private fun CategoryBlocks(month: MonthSummary) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        month.categories.take(RECENT_RECORDS + 1).forEach { total: CategoryTotal ->
            val share: Double = total.amount / month.spent
            Column(Modifier.weight(share.toFloat().coerceAtLeast(MIN_BLOCK_WEIGHT)).height(BLOCK_HEIGHT).clip(RoundedCornerShape(BLOCK_RADIUS))
                .background(categoryTint(total.name)).semantics { contentDescription = total.name }.padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Icon(categoryIcon(total.name), null, Modifier.size(18.dp), tint = onCategoryTint())
                if (share > BLOCK_NAME_SHARE) Text(total.name, color = onCategoryTint(), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Tells the person that splits are waiting for them, and that those splits are not counted yet. */
@Composable
private fun ApprovalsBanner(title: String, onOpen: () -> Unit) {
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(BLOCK_RADIUS), color = accentTint(LocalSuvidhaColors.current)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("They count only once you approve.", color = Ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp), tint = Ink)
        }
    }
}

/** Opens Notifications; a dot says something is unread. */
@Composable
private fun NotificationBell(onClick: () -> Unit) {
    val context: Context = LocalContext.current
    val alerts: List<AppAlert> by remember { AlertStore.alerts(context) }.collectAsState()
    val unread: Int = alerts.count { !it.isRead }
    val dot: Color = LocalSuvidhaColors.current.palette.accent.base
    IconButton(onClick, Modifier.size(48.dp)) {
        BadgedBox(badge = { if (unread > 0) Badge(containerColor = dot) }) {
            Icon(Icons.Outlined.Notifications, if (unread > 0) "Notifications, $unread unread" else "Notifications", tint = Ink)
        }
    }
}
