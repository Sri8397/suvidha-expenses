package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.ui.screens.AddExpenseHost
import com.just_sri.suvidha.expenses.ui.screens.alertRoute
import com.just_sri.suvidha.expenses.ui.components.AlertBanner
import com.just_sri.suvidha.expenses.ui.screens.NotificationsScreen
import com.just_sri.suvidha.expenses.ui.screens.AddPeopleSheet
import com.just_sri.suvidha.expenses.ui.components.AddActionButton
import com.just_sri.suvidha.expenses.ui.screens.groups.GroupPage
import androidx.compose.ui.semantics.selected
import com.just_sri.suvidha.expenses.ui.components.ListDivider
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.Ink
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import com.just_sri.suvidha.expenses.ui.components.LocalPeerPhotos
import com.just_sri.suvidha.expenses.ui.screens.IdentityPass
import com.just_sri.suvidha.expenses.ui.screens.ProfilePhotoScreen
import com.just_sri.suvidha.expenses.ui.components.safeView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.SuvidhaTheme
import com.just_sri.suvidha.expenses.ui.components.APP_TOAST_TOP_OFFSET
import com.just_sri.suvidha.expenses.ui.components.AppToast
import com.just_sri.suvidha.expenses.ui.screens.AddFriendScreen
import com.just_sri.suvidha.expenses.ui.screens.ArchivedGroupsScreen
import com.just_sri.suvidha.expenses.ui.screens.BackupScreen
import com.just_sri.suvidha.expenses.ui.screens.CANDIDATE_ROUTE_ID
import com.just_sri.suvidha.expenses.ui.screens.CategoriesScreen
import com.just_sri.suvidha.expenses.ui.screens.AdvancedScreen
import com.just_sri.suvidha.expenses.ui.screens.MonthScreen
import com.just_sri.suvidha.expenses.ui.screens.EmiCalculatorScreen
import com.just_sri.suvidha.expenses.ui.screens.TransactionsScreen
import com.just_sri.suvidha.expenses.ui.screens.DirectBreakdownRoute
import com.just_sri.suvidha.expenses.ui.screens.GroupBreakdownRoute
import com.just_sri.suvidha.expenses.ui.screens.CurrencyScreen
import com.just_sri.suvidha.expenses.ui.screens.ChatsScreen
import com.just_sri.suvidha.expenses.ui.screens.FriendChatScreen
import com.just_sri.suvidha.expenses.ui.screens.FriendProfileScreen
import com.just_sri.suvidha.expenses.ui.screens.FriendScreen
import com.just_sri.suvidha.expenses.ui.screens.HomeScreen
import com.just_sri.suvidha.expenses.ui.screens.LandingScreen
import com.just_sri.suvidha.expenses.ui.screens.AddExpenseRoute
import com.just_sri.suvidha.expenses.ui.screens.ProfileScreen
import com.just_sri.suvidha.expenses.ui.screens.RelaysScreen
import com.just_sri.suvidha.expenses.ui.screens.RestoreFromBackupScreen
import com.just_sri.suvidha.expenses.ui.screens.SearchScreen
import com.just_sri.suvidha.expenses.ui.screens.SpendLimitScreen
import com.just_sri.suvidha.expenses.ui.screens.ThemeSelectionScreen
import com.just_sri.suvidha.expenses.ui.screens.TimezoneScreen
import com.just_sri.suvidha.expenses.ui.screens.expenses.ExpenseDetailScreen
import com.just_sri.suvidha.expenses.ui.screens.groups.GroupScreen
import com.just_sri.suvidha.expenses.ui.screens.groups.MembersScreen
import com.just_sri.suvidha.expenses.ui.screens.groups.NewGroupScreen
import com.just_sri.suvidha.expenses.ui.theme.Canvas
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.LocalCurrency
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.LocalZoneId
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import kotlinx.coroutines.awaitCancellation
import com.just_sri.suvidha.expenses.ui.components.pageEntrance

@Composable
internal fun SuvidhaApp(model: AppViewModel, initialRoute: String = "home", invite: InviteLink.Invite? = null, onInviteHandled: () -> Unit = {}) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            model.onResume()
            awaitCancellation()
        }
    }
    val db = model.database
    val expenses by remember(db) { db.expenses().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val friends by remember(db) { db.friends().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val splits by remember(db) { db.splitTransactions().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val groups by remember(db) { db.sharedGroups().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val members by remember(db) { db.sharedGroupMembers().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val events by remember(db) { db.sharedLedgerEvents().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val links by remember(db) { db.sharedMemberFriendLinks().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val directMessages by remember(db) { db.directMessages().observeAll() }.collectAsStateWithLifecycle(emptyList())
    val displayExpenses: List<Expense> = remember(expenses, model.currency, model.exchangeRates) { convertExpenses(expenses, currencyCodeFor(model.currency), model.exchangeRates) }
    val data = remember(displayExpenses, friends, splits, groups, members, events, links, model.publicId, directMessages, model.hiddenEntryIds) { AppData(displayExpenses, friends, splits, groups, members, events, links, model.publicId, directMessages, model.hiddenEntryIds) }
    var routes by rememberSaveable { mutableStateOf<List<String>>(listOf(initialRoute)) }
    LaunchedEffect(initialRoute) { if (initialRoute != "home") routes = listOf(initialRoute) }
    LaunchedEffect(invite) {
        if (invite != null) {
            model.invitePrefill = invite
            routes = listOf("chats", "new-friend")
            onInviteHandled()
        }
    }
    val route = routes.last()
    val destinations = listOf("home", "chats", "profile")
    val main: Boolean = route in destinations
    val navigate: (String) -> Unit = { target ->
        routes = when {
            target in destinations || target == "landing" -> listOf(target)
            routes.last() == "new-group" && target.startsWith("group/") -> listOf("chats", target)
            else -> routes + target
        }
    }
    val back: () -> Unit = { if (routes.last() == route) routes = if (routes.size > 1) routes.dropLast(1) else listOf("home") }
    BackHandler(enabled = routes.size > 1 || (route != "home" && route != "landing"), onBack = back)
    var isAddingPeople: Boolean by rememberSaveable { mutableStateOf(false) }
    val showsNavigation: Boolean = main || route == "month" || route == "notifications" || NAV_PAGE_PREFIXES.any(route::startsWith)
    val navigationTab: String = when {
        route in destinations -> route
        route.startsWith("friend/") || route.startsWith("group-home/") -> "chats"
        else -> "home"
    }
    val snackbar = remember { SnackbarHostState() }
    val message: String? = model.message
    var isToastFailure: Boolean by remember { mutableStateOf(false) }
    // Friends and everyone in your groups, so group chats and member lists show photos too.
    val peerKeys: List<String> = (data.friends.mapNotNull { data.friendKey(it.id) } + data.members.map { it.memberId }).filter { it != data.ownId }.distinct()
    LaunchedEffect(peerKeys) { model.refreshPeerPhotos(peerKeys) }
    val photos: Map<String, ImageBitmap> = model.peerPhotos + listOfNotNull(data.ownId?.let { id -> model.avatarPhoto?.let { id to it } })
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        isToastFailure = model.isMessageFailure
        snackbar.showSnackbar(message)
        if (model.message == message) model.message = null
    }
    CompositionLocalProvider(LocalCurrency provides model.currency, LocalZoneId provides model.zone, LocalPeerPhotos provides photos) {
        SuvidhaTheme(themePref = model.themePreference, colorStyle = model.colorStyle) {
            Surface(Modifier.fillMaxSize(), color = Canvas) {
                Box(if (route == "landing") Modifier.fillMaxSize() else Modifier.fillMaxSize().safeView(), contentAlignment = Alignment.TopCenter) {
                    Scaffold(Modifier.widthIn(max = 560.dp).fillMaxSize(), containerColor = Canvas,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = { if (showsNavigation) MainNavigation(navigationTab, navigate) },
                        floatingActionButton = {
                            if (route == "chats") AddActionButton("Add a friend or group") { isAddingPeople = true }
                            if (route == "home") AddActionButton("Add spending or income") { navigate("add-expense") }
                        },
                        ) { padding ->
                        Column(Modifier.padding(padding).fillMaxSize()) {
                            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
                            Box(Modifier.weight(1f)) {
                                key(route) {
                                    Box(if (route == "landing") Modifier.fillMaxSize() else Modifier.fillMaxSize().pageEntrance()) {
                                    val id = route.substringAfter('/', "")
                                    val group = groups.find { it.id == id }
                                    val friend = friends.find { it.id == id }
                                    when {
                                        route == "landing" -> LandingScreen(
                                            onGetStarted = { model.completeOnboarding(); navigate("home") },
                                            onRestore = { navigate("restore") }
                                        )
                                        route == "restore" -> RestoreFromBackupScreen(model, navigate, back)
                                        route == "home" -> HomeScreen(data, model, navigate)
                                        route == "month" -> MonthScreen(data, model, navigate, back)
                                        route == "notifications" -> NotificationsScreen(model, navigate, back)
                                        route == "advanced" -> AdvancedScreen(model, navigate, back)
                                        route == "chats" -> ChatsScreen(data, model, navigate)
                                        route == "transactions" -> TransactionsScreen(data, model, navigate, back)
                                        route == "emi-calculator" -> EmiCalculatorScreen(model, back)
                                        route == "search" -> SearchScreen(data, model, navigate, back)
                                        route == "archived-groups" -> ArchivedGroupsScreen(data, model, back)
                                        route == "profile" -> ProfileScreen(data, model, navigate, back)
                                        route == "profile-photo" -> ProfilePhotoScreen(
                                            IdentityPass(model.profileName, model.username, model.publicId, model.avatarPhoto, model.avatarThemeIndex),
                                            model::updateAvatarPhoto, model::updateAvatarTheme, back)
                                        route == "new-friend" -> AddFriendScreen(model, back)
                                        route == "new-group" -> NewGroupScreen(data, model, navigate, back)
                                        route == "add-expense" -> AddExpenseRoute(data, model, back)
                                        route.startsWith("split-friend/") && friend != null -> AddExpenseHost(data, model, back, friend = friend)
                                        route.startsWith("split-group/") && group != null -> AddExpenseHost(data, model, back, group = group)
                                        route == "currency" -> CurrencyScreen(model, back)
                                        route == "theme" -> ThemeSelectionScreen(model, back)
                                        route == "spend-limit" -> SpendLimitScreen(model, back)
                                        route == "timezone" -> TimezoneScreen(model, back)
                                        route == "categories" -> CategoriesScreen(model, back)
                                        route == "relays" -> RelaysScreen(model, back)
                                        route == "backup" -> BackupScreen(model, back)
                                        route.startsWith("group-home/") && group != null -> GroupPage(group, data, model, navigate, back)
                                        route.startsWith("group/") && group != null -> GroupScreen(group, data, model, navigate, back)
                                        route.startsWith("members/") && group != null -> MembersScreen(group, data, model, navigate, back)
                                        route.startsWith("direct-split-detail/") -> DirectBreakdownRoute(data, id, model, navigate, back)
                                        route.startsWith("split-detail/") -> {
                                            val parts: List<String> = route.removePrefix("split-detail/").split("/")
                                            GroupBreakdownRoute(data, parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" }, model, navigate, back)
                                        }
                                        route.startsWith("friend-chat/") && friend != null -> FriendChatScreen(friend, data, model, navigate, back)
                                        route.startsWith("friend/") && friend != null -> FriendScreen(friend, data, model, navigate, back)
                                        route.startsWith("friend-profile/") -> FriendProfileScreen(friend, model.profileCandidate.takeIf { id == CANDIDATE_ROUTE_ID }, data, model, navigate, back)
                                        route.startsWith("expense/") -> {
                                            val expenseId: String = route.removePrefix("expense/")
                                            val expense: Expense? = expenses.find { it.id == expenseId }
                                            if (expense != null) {
                                                ExpenseDetailScreen(
                                                    expense = expense,
                                                    data = data,
                                                    model = model,
                                                    back = back,
                                                    onDelete = {
                                                        model.perform("Record deleted", { back() }) {
                                                            model.repository.deleteExpense(expense.id)
                                                        }
                                                    }
                                                )
                                            } else {
                                                PageColumn {
                                                    PageHeader("Expense details", back)
                                                    PageList { item { EmptyState("Expense not found", "It may have been removed.") } }
                                                }
                                            }
                                        }
                                        else -> PageColumn { PageHeader("Suvidha", back); PageList { item { EmptyState("No longer available", "It may have been removed.") } } }
                                    }
                                    }
                                }
                            }
                        }
                    }
                    if (isAddingPeople) AddPeopleSheet({ isAddingPeople = false }, navigate)
                    // Stacked, so a refresh that brings an alert shows both cards instead of one over the other.
                    Column(Modifier.widthIn(max = 560.dp).padding(top = APP_TOAST_TOP_OFFSET)) {
                        if (route != "landing") AlertBanner { alert -> navigate(alertRoute(alert.destination)) }
                        SnackbarHost(snackbar) { data: SnackbarData -> key(data) { AppToast(data.visuals.message, isToastFailure, data::dismiss) } }
                    }
                }
            }
        }
    }
}

private val NAV_PAGE_PREFIXES: List<String> = listOf("friend/", "group-home/", "expense/", "split-detail/", "direct-split-detail/")
/** Bottom tabs: route to label. Routes stay stable; only the words people see changed. */
private val MAIN_TABS: List<Pair<String, String>> = listOf("home" to "Home", "chats" to "Friends", "profile" to "You")
private val NAV_PILL_WIDTH: Dp = 56.dp
private val NAV_PILL_HEIGHT: Dp = 32.dp
private val NAV_ICON_SIZE: Dp = 22.dp

/** A full-width bar: every tab keeps its name, and the open one has an accent pill behind its icon. */
@Composable
private fun MainNavigation(selected: String, onSelect: (String) -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Column(Modifier.fillMaxWidth().background(CardSurface)) {
        ListDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            MAIN_TABS.forEach { (route: String, title: String) ->
                val isSelected: Boolean = selected == route
                Column(Modifier.weight(1f).clickable(onClickLabel = title) { onSelect(route) }.semantics(mergeDescendants = true) { this.selected = isSelected },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(NAV_PILL_WIDTH, NAV_PILL_HEIGHT).clip(CircleShape).background(if (isSelected) colors.palette.accent.base else Color.Transparent), contentAlignment = Alignment.Center) {
                        AppIcon(route, if (isSelected) colors.palette.neutrals.text else Muted, size = NAV_ICON_SIZE)
                    }
                    Text(title, color = if (isSelected) Ink else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun AppIcon(name: String, tint: Color = Green, size: Dp = 24.dp) {
    when (name) {
        "home" -> Icon(Icons.Outlined.Home, null, Modifier.size(size), tint)
        "chats" -> Icon(Icons.Outlined.Group, null, Modifier.size(size), tint)
        "emi" -> Icon(Icons.Outlined.Calculate, null, Modifier.size(size), tint)
        "transactions" -> Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(size), tint)
        "search" -> Icon(Icons.Outlined.Search, null, Modifier.size(size), tint)
        "profile" -> Icon(Icons.Outlined.Person, null, Modifier.size(size), tint)
        "add" -> Icon(Icons.Outlined.Add, null, Modifier.size(size), tint)
        "share" -> Icon(Icons.Outlined.Share, null, Modifier.size(size), tint)
        else -> Icon(painterResource(R.drawable.ic_community), null, Modifier.size(size), tint)
    }
}
