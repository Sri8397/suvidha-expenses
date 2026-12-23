package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import java.time.ZoneId
import com.just_sri.suvidha.expenses.ui.theme.LocalZoneId
import com.just_sri.suvidha.expenses.ui.components.IconTile
import com.just_sri.suvidha.expenses.domain.allTransactions
import com.just_sri.suvidha.expenses.domain.TransactionKind
import com.just_sri.suvidha.expenses.domain.RecentTransaction
import androidx.compose.foundation.lazy.items
import com.just_sri.suvidha.expenses.ui.components.failureText
import com.just_sri.suvidha.expenses.ui.components.HelpText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.domain.Fuzzy
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.domain.Username
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PhotoAvatar
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.SharedFilterChip
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.PAGE_MARGIN
import com.just_sri.suvidha.expenses.ui.components.Avatar
import androidx.compose.foundation.layout.offset

/** Pause after the last keystroke before asking relays, so typing does not send one query per letter. */
private const val LOOKUP_DELAY_MS = 600L

/** Characters of a public key shown in a result. */
private const val KEY_PREVIEW_LENGTH: Int = 8

/** Size of the circular avatar on the @username card. */
private val USERNAME_AVATAR_SIZE: Dp = 42.dp

internal enum class SearchKind(val label: String) { Friends("Friends"), Groups("Groups"), Username("Username") }

/** Result of looking up a typed @username or public ID on the relays. */
internal class UsernameLookup {
    var canLookup: Boolean by mutableStateOf(false)
    var found: String? by mutableStateOf(null)
    var status: String? by mutableStateOf(null)
}

@Composable
internal fun rememberUsernameLookup(text: String, model: AppViewModel): UsernameLookup {
    val lookup: UsernameLookup = remember { UsernameLookup() }
    LaunchedEffect(text) {
        lookup.found = null
        lookup.status = null
        lookup.canLookup = model.canSearchFriend(text)
        if (!lookup.canLookup) return@LaunchedEffect
        delay(LOOKUP_DELAY_MS)
        try {
            lookup.found = model.searchFriend(text)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            lookup.status = failureText(failure, "Lookup failed.")
        }
    }
    return lookup
}

/** Search bar in the header, kind filters, then the results. Shared by Search and Add members. */
@Composable
internal fun SearchPage(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    filters: @Composable () -> Unit,
    back: () -> Unit,
    results: LazyListScope.() -> Unit
) {
    PageColumn {
        SearchHeader(query, onQueryChange, placeholder, back)
        PageList {
            item { filters() }
            results()
        }
    }
}

@Composable
internal fun SearchKindChips(kinds: List<SearchKind>, picked: Set<SearchKind>, onPickedChange: (Set<SearchKind>) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SharedFilterChip("All", picked.isEmpty()) { onPickedChange(emptySet()) }
        kinds.forEach { kind: SearchKind ->
            SharedFilterChip(kind.label, kind in picked) {
                val next: Set<SearchKind> = if (kind in picked) picked - kind else picked + kind
                onPickedChange(if (next.size == kinds.size) emptySet() else next)
            }
        }
    }
}

/** The @username result: open their profile to add them as a friend. */
internal fun LazyListScope.usernameResult(text: String, lookup: UsernameLookup, model: AppViewModel, navigate: (String) -> Unit) {
    item { SectionHeading("Username") }
    item {
        val key: String? = lookup.found
        when {
            key != null -> {
                LaunchedEffect(key) { model.loadPeerPhoto(key) }
                val displayName: String = if (Username.isValid(text)) Username.clean(text) else text
                UsernameCard(if (Username.isValid(text)) "@$displayName" else text, "Key ${key.take(KEY_PREVIEW_LENGTH)}…", model.peerPhoto(key)) {
                    model.profileCandidate = InviteLink.Invite(key, displayName)
                    navigate("friend-profile/$CANDIDATE_ROUTE_ID")
                }
            }
            lookup.status?.startsWith("Not found") == true -> Text("Not found", Modifier.padding(horizontal = 4.dp, vertical = 8.dp), color = Muted, fontSize = 13.sp)
            else -> Surface(Modifier.fillMaxWidth(), color = CardSurface, shape = Ui.Radius, border = BorderStroke(1.dp, BorderLight)) {
                Text(lookup.status ?: "Looking up $text…", Modifier.padding(horizontal = 16.dp, vertical = 14.dp), color = Muted, fontSize = 13.sp)
            }
        }
    }
}

/** Spending, income, shared bills, friends, groups and settings in one place, with one filter on at a time. */
@Composable
internal fun SearchScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    var query: String by rememberSaveable { mutableStateOf("") }
    var filter: SearchFilter by rememberSaveable { mutableStateOf(SearchFilter.ALL) }
    val text: String = query.trim()
    val lookup: UsernameLookup = rememberUsernameLookup(text, model)
    val zoneId: ZoneId = LocalZoneId.current
    val all: List<RecentTransaction> = remember(data, model.showLeftGroups, model.currency, model.incomeCategories, zoneId) { allTransactions(transactionsInput(data, model, zoneId)) }
    val isPeopleShown: Boolean = filter == SearchFilter.ALL || filter == SearchFilter.FRIENDS
    val friends: List<Friend> = if (isPeopleShown) Fuzzy.rankByNameOrKey(text, data.friends, { it.name }, { data.friendKey(it.id) }) else emptyList()
    val groups: List<SharedGroupEntity> = if (isPeopleShown) Fuzzy.rank(text, data.groups) { it.name } else emptyList()
    val settings: List<SettingHit> = matchingSettings(text, filter)
    val entries: List<RecentTransaction> = matchingTransactions(all, text, filter)
    val showUsername: Boolean = isPeopleShown && lookup.canLookup && (text.startsWith("@") || lookup.found != null)
    val filters: @Composable () -> Unit = { SearchFilterChips(filter) { filter = it } }
    SearchPage(query, { query = it }, "Search bills, friends, settings…", filters, back) {
        settingResults(settings, navigate)
        peopleResults(friends, groups, text, data, model, navigate)
        entryResults("Shared bills", entries.filter { it.kind == TransactionKind.SPLIT }, navigate)
        entryResults(if (filter == SearchFilter.INCOME) "Income" else if (filter == SearchFilter.SPENDING) "Spending" else "Spending & income", entries.filter { it.kind != TransactionKind.SPLIT }, navigate)
        if (showUsername) usernameResult(text, lookup, model, navigate)
        if (settings.isEmpty() && friends.isEmpty() && groups.isEmpty() && entries.isEmpty() && !showUsername) item { SearchEmpty("No matches") }
    }
}

@Composable
private fun SearchFilterChips(selected: SearchFilter, onSelect: (SearchFilter) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SearchFilter.entries.forEach { filter: SearchFilter -> SharedFilterChip(filter.label, filter == selected) { onSelect(filter) } }
    }
}

private fun settingIcon(route: String): ImageVector = when (route) {
    "spend-limit" -> Icons.Outlined.AccountBalanceWallet
    "categories" -> Icons.Outlined.Category
    "currency" -> Icons.Outlined.Payments
    "theme" -> Icons.Outlined.BrightnessMedium
    "notifications" -> Icons.Outlined.Notifications
    "backup" -> Icons.Outlined.Shield
    "advanced" -> Icons.Outlined.Tune
    "timezone" -> Icons.Outlined.Schedule
    "relays" -> Icons.Outlined.Dns
    else -> Icons.Outlined.Archive
}

private fun LazyListScope.settingResults(settings: List<SettingHit>, navigate: (String) -> Unit) {
    if (settings.isEmpty()) return
    item { SectionHeading("Settings") }
    item { Panel { settings.forEachIndexed { index: Int, hit: SettingHit ->
        LedgerRow(hit.title, hit.detail, leading = { IconTile(settingIcon(hit.route)) }, onClick = { navigate(hit.route) }, divider = index < settings.lastIndex)
    } } }
}

private fun LazyListScope.peopleResults(friends: List<Friend>, groups: List<SharedGroupEntity>, text: String, data: AppData, model: AppViewModel, navigate: (String) -> Unit) {
    if (friends.isEmpty() && groups.isEmpty()) return
    item { SectionHeading("Friends & groups") }
    items(friends, key = { "friend-${it.id}" }) { friend: Friend -> Panel {
        LedgerRow(friend.name, friendSubtitle(text, data.friendKey(friend.id)), onClick = { navigate("friend/${friend.id}") },
            leading = { Avatar(friend.name, photo = model.peerPhoto(data.friendKey(friend.id))) })
    } }
    items(groups, key = { "group-${it.id}" }) { group: SharedGroupEntity -> Panel {
        LedgerRow(group.name, "Group", icon = Icons.Outlined.Groups, onClick = { navigate("group/${group.id}") })
    } }
}

private fun LazyListScope.entryResults(heading: String, entries: List<RecentTransaction>, navigate: (String) -> Unit) {
    if (entries.isEmpty()) return
    item { SectionHeading(heading) }
    item { Panel { entries.forEachIndexed { index: Int, entry: RecentTransaction -> TransactionRow(entry, index < entries.lastIndex, navigate) } } }
}

/** "Friend", or the matching key when the friend was found by a public-key prefix. */
internal fun friendSubtitle(query: String, key: String?): String =
    if (key != null && Fuzzy.isKeyPrefix(query, key)) "Key ${key.take(KEY_PREVIEW_LENGTH)}…" else "Friend"

@Composable
private fun SearchHeader(query: String, onChange: (String) -> Unit, placeholder: String, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    var focused: Boolean by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = PAGE_MARGIN),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClose, Modifier.size(48.dp).offset(x = -12.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Close search", Modifier.size(24.dp), tint = Ink)
        }
        BasicTextField(
            value = query,
            onValueChange = onChange,
            modifier = Modifier.weight(1f).height(48.dp).focusRequester(focus).onFocusChanged { focused = it.isFocused },
            singleLine = true,
            textStyle = TextStyle(color = Ink, fontSize = 14.sp, lineHeight = 20.sp),
            cursorBrush = SolidColor(Green),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            decorationBox = { inner ->
                Row(Modifier.fillMaxSize().clip(CircleShape).background(CardSurface)
                    .border(if (focused) 2.dp else 1.dp, if (focused) Green else BorderLight, CircleShape)
                    .padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(placeholder, color = Muted, fontSize = 14.sp, maxLines = 1)
                        inner()
                    }
                    if (query.isNotEmpty()) IconButton({ onChange("") }, Modifier.size(28.dp).background(Ui.Neutral, CircleShape)) {
                        Icon(Icons.Outlined.Close, "Clear search", Modifier.size(14.dp), tint = Muted)
                    }
                }
            }
        )
    }
}

@Composable
internal fun SearchEmpty(title: String, description: String? = null, icon: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (icon) Box(Modifier.size(56.dp).background(Ui.Neutral, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Search, null, Modifier.size(28.dp), tint = Muted)
        }
        if (icon) Spacer(Modifier.height(16.dp))
        Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (description != null) {
            Spacer(Modifier.height(6.dp))
            HelpText(description, Modifier.widthIn(max = 290.dp), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun UsernameCard(name: String, key: String, photo: ImageBitmap?, onOpen: () -> Unit) {
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), color = CardSurface, shape = Ui.Radius, border = BorderStroke(1.dp, BorderLight)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (photo != null) PhotoAvatar(photo, USERNAME_AVATAR_SIZE)
                else Box(Modifier.size(USERNAME_AVATAR_SIZE).background(Ui.Mint, CircleShape), contentAlignment = Alignment.Center) {
                    Text("@", color = Green, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(key, color = Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                }
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = Muted)
        }
    }
}
