package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.domain.SpendPeriod
import com.just_sri.suvidha.expenses.domain.recordsInPeriod
import com.just_sri.suvidha.expenses.domain.spentInPeriod
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.ChatConversation
import com.just_sri.suvidha.expenses.ui.ChatKind
import com.just_sri.suvidha.expenses.ui.buildConversations
import com.just_sri.suvidha.expenses.ui.components.Avatar
import com.just_sri.suvidha.expenses.ui.components.BalanceBadge
import com.just_sri.suvidha.expenses.ui.components.ConversationAvatar
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.components.LocalPeerPhotos
import com.just_sri.suvidha.expenses.ui.components.NicknameChip
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.SharedFilterChip
import com.just_sri.suvidha.expenses.ui.components.accentTint
import com.just_sri.suvidha.expenses.ui.components.Wordmark
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalCurrency
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.LocalZoneId
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import java.time.LocalDate
import java.time.ZoneId

private val CARD_RADIUS: Dp = 20.dp
private val HERO_PADDING: Dp = 24.dp
private val HERO_AMOUNT_SIZE: TextUnit = 36.sp
private val HERO_AMOUNT_LINE_HEIGHT: TextUnit = 44.sp
private val INNER_RADIUS: Dp = 14.dp
private val HERO_EYE_SIZE: Dp = 48.dp
private val HERO_EYE_OFFSET: Dp = 12.dp
private val HERO_BUTTON_HEIGHT: Dp = 48.dp
private val ROW_MIN_HEIGHT: Dp = 68.dp
private val SPENDING_CARD_PADDING: Dp = 16.dp
private const val HERO_MUTED_FRACTION: Float = 0.3f
private const val HERO_TILE_FRACTION: Float = 0.12f
private const val HERO_BUTTON_BORDER_FRACTION: Float = 0.2f
private const val MAX_HOME_BALANCES: Int = 6
private const val ROUTE_UNSETTLED_FRIENDS: String = "chats/unsettled"

/** Home answers one question first: who owes whom. Spending sits below it, tools at the end. */
@Composable
internal fun HomeScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit, miscellaneous: @Composable () -> Unit = {}) {
    val currencyCode: String = currencyCodeFor(LocalCurrency.current)
    val groups: List<SharedGroupEntity> = data.groups.filter { model.showLeftGroups || !data.hasLeft(it.id) }
    val open: List<ChatConversation> = remember(data, groups, currencyCode) { openBalances(buildConversations(data, groups, currencyCode), currencyCode) }
    val hero: HomeHeroUiState = homeHeroState(balanceTotals(open), currencyCode, model.hideAmounts)
    val approvals: Int = remember(data, groups) { data.approvalsWaiting(groups) }
    var namingFriend: Friend? by remember { mutableStateOf(null) }
    PageColumn {
        HomeHeader(model.profileName, model.avatarPhoto) { navigate("profile") }
        PageList {
            item { BalancesHero(hero, onToggleHidden = { model.updateHideAmounts(!model.hideAmounts) }, onAdd = { navigate("add-expense") }, onSettle = { navigate(ROUTE_UNSETTLED_FRIENDS) }) }
            if (approvals > 0) item { ApprovalsBanner(approvalsBannerTitle(approvals)) { navigate("chats") } }
            item { SectionHeading("Balances", detail = open.size.toString().takeIf { open.isNotEmpty() }, action = { SeeAllLink { navigate("chats") } }) }
            item { BalancesPanel(open.take(MAX_HOME_BALANCES), data, model.hideAmounts, navigate) { friend: Friend -> namingFriend = friend } }
            item { HelpText("Totals above count unsettled amounts only.", Modifier.padding(horizontal = 4.dp)) }
            item { SpendingSection(data, model, navigate) }
            item { miscellaneous() }
        }
    }
    namingFriend?.let { friend: Friend -> NameFriendSheet(friend, model) { namingFriend = null } }
}

@Composable
private fun HomeHeader(name: String, photo: ImageBitmap?, onProfile: () -> Unit) {
    val isDark: Boolean = LocalSuvidhaColors.current.isDark
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("suvidha.", fontFamily = Wordmark, color = if (isDark) Ink else Green, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        IconButton(onProfile, Modifier.size(48.dp)) { Avatar(name, primary = true, photo = photo) }
    }
}

/** The ink hero card. In dark mode it lifts to the raised surface so it still reads as the most important thing on Home. */
@Composable
private fun BalancesHero(state: HomeHeroUiState, onToggleHidden: () -> Unit, onAdd: () -> Unit, onSettle: () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val heroBackground: Color = if (colors.isDark) colors.surfaceHover else colors.ink
    val heroText: Color = colors.palette.neutrals.background
    val heroMuted: Color = lerp(heroText, heroBackground, HERO_MUTED_FRACTION)
    val tileColor: Color = lerp(heroBackground, heroText, HERO_TILE_FRACTION)
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(CARD_RADIUS), color = heroBackground) {
        Column(Modifier.padding(HERO_PADDING)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(state.label, color = heroMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                IconButton(onToggleHidden, Modifier.size(HERO_EYE_SIZE).offset(x = HERO_EYE_OFFSET)) {
                    Icon(if (state.isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, state.eyeLabel, tint = heroMuted)
                }
            }
            Text(state.netText, color = heroText, fontSize = HERO_AMOUNT_SIZE, lineHeight = HERO_AMOUNT_LINE_HEIGHT, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp, maxLines = 1, softWrap = false)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroTile("You're owed", state.owedText, colors.confirm, tileColor, heroMuted, heroText, Modifier.weight(1f))
                HeroTile("You owe", state.oweText, Danger, tileColor, heroMuted, heroText, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HeroButton("Settle up", colors.palette.accent.base, colors.palette.neutrals.text, null, FontWeight.Bold, Modifier.weight(1f), onSettle)
                HeroButton("Add expense", tileColor, heroText, lerp(heroBackground, heroText, HERO_BUTTON_BORDER_FRACTION), FontWeight.SemiBold, Modifier.weight(1f), onAdd)
            }
            PrivacyNote(heroMuted, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun HeroTile(label: String, amount: String, dot: Color, background: Color, labelColor: Color, amountColor: Color, modifier: Modifier) {
    Column(modifier.background(background, RoundedCornerShape(INNER_RADIUS)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).background(dot, CircleShape))
            Text(label, color = labelColor, fontSize = 12.sp, maxLines = 1, softWrap = false)
        }
        Text(amount, color = amountColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun HeroButton(text: String, background: Color, content: Color, outline: Color?, weight: FontWeight, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min = HERO_BUTTON_HEIGHT), shape = CircleShape, color = background, border = outline?.let { BorderStroke(1.dp, it) }) {
        Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(text, color = content, fontSize = 14.sp, fontWeight = weight, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun PrivacyNote(tint: Color, modifier: Modifier) {
    Row(modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Outlined.Lock, null, Modifier.size(14.dp), tint = tint)
        Text("End-to-end encrypted", color = tint, fontSize = 12.sp, maxLines = 1, softWrap = false)
    }
}

/** Tells the person that splits are waiting for them, and that those splits are not counted yet. */
@Composable
private fun ApprovalsBanner(title: String, onOpen: () -> Unit) {
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(INNER_RADIUS), color = accentTint(LocalSuvidhaColors.current)) {
        Row(Modifier.heightIn(min = ROW_MIN_HEIGHT).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("They count only once you approve.", color = Ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp), tint = Ink)
        }
    }
}

private val BALANCE_CARD_SPACING: Dp = 10.dp

@Composable
private fun BalancesPanel(rows: List<ChatConversation>, data: AppData, isMasked: Boolean, navigate: (String) -> Unit, onNameFriend: (Friend) -> Unit) {
    if (rows.isEmpty()) {
        EmptyState("No open balances", "Add an expense with a friend or a group and it shows up here.") {
            SecondaryButton("Add a friend", { navigate("new-friend") })
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(BALANCE_CARD_SPACING)) {
        rows.forEach { row: ChatConversation ->
            Panel { BalanceRow(row, data, isMasked, onClick = { navigate(row.route) }, onNameFriend = onNameFriend) }
        }
    }
}

@Composable
private fun BalanceRow(row: ChatConversation, data: AppData, isMasked: Boolean, onClick: () -> Unit, onNameFriend: (Friend) -> Unit) {
    val photos: Map<String, ImageBitmap> = LocalPeerPhotos.current
    val photo: ImageBitmap? = if (row.kind == ChatKind.FRIEND) data.friendKey(row.id)?.let { key: String -> photos[key] } else null
    val unnamedFriend: Friend? = if (row.kind == ChatKind.FRIEND) data.friends.firstOrNull { it.id == row.id && isUnnamed(it) } else null
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = ROW_MIN_HEIGHT).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ConversationAvatar(row.title, row.kind, photo)
        Column(Modifier.weight(1f)) {
            Text(row.title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (unnamedFriend != null) NicknameChip({ onNameFriend(unnamedFriend) })
            else Text(rowSubtitle(row, data), color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BalanceBadge(row.balance, row.currencyCode, isMasked = isMasked)
    }
}

private fun rowSubtitle(row: ChatConversation, data: AppData): String {
    if (row.kind == ChatKind.FRIEND) return "Friend"
    val peopleCount: Int = data.members.count { it.groupId == row.id && it.isActive }
    return if (peopleCount > 0) "Group · $peopleCount ${if (peopleCount == 1) "person" else "people"}" else "Group"
}

@Composable
private fun SeeAllLink(onClick: () -> Unit) {
    Text("See all", Modifier.clickable(onClick = onClick).padding(vertical = 8.dp), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun SpendingSection(data: AppData, model: AppViewModel, navigate: (String) -> Unit) {
    val spendLimit: SpendLimitConfig = model.spendLimit
    val symbol: String = LocalCurrency.current
    val zoneId: ZoneId = LocalZoneId.current
    val today: LocalDate = LocalDate.now(zoneId)
    var period: SpendPeriod by remember(spendLimit.period) { mutableStateOf(spendLimit.period) }
    val state: SpendingCardUiState = remember(data.expenses, spendLimit, period, zoneId, today, model.incomeCategories, model.hideAmounts) {
        spendingCardState(period, spentInPeriod(data.expenses, period, today, zoneId, model.incomeCategories), recordsInPeriod(data.expenses, period, today, zoneId, model.incomeCategories), spendLimit, symbol, model.hideAmounts)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeading("Your spending", action = {
            Text("Set limits", Modifier.clickable { navigate("spend-limit") }.padding(vertical = 8.dp), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpendPeriod.entries.forEach { option: SpendPeriod -> SharedFilterChip(option.chipLabel, option == period) { period = option } }
        }
        SpendingSummaryCard(state) { navigate("expenses") }
    }
}

@Composable
private fun SpendingSummaryCard(state: SpendingCardUiState, onOpen: () -> Unit) {
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(CARD_RADIUS), color = CardSurface, border = BorderStroke(1.dp, BorderLight)) {
        Row(Modifier.heightIn(min = 48.dp).padding(SPENDING_CARD_PADDING), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(state.caption, color = if (state.isOver) Danger else Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(state.amountText, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    Text(state.recordsText, Modifier.weight(1f, fill = false), color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(20.dp), tint = Muted)
        }
    }
}
