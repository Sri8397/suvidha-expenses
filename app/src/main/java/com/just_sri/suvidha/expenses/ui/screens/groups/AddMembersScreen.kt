package com.just_sri.suvidha.expenses.ui.screens.groups

import com.just_sri.suvidha.expenses.ui.screens.SearchKindChips
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedGroupMemberEntity
import com.just_sri.suvidha.expenses.domain.Fuzzy
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PhotoAvatar
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.RowActionButton
import com.just_sri.suvidha.expenses.ui.screens.SearchEmpty
import com.just_sri.suvidha.expenses.ui.screens.friendSubtitle
import com.just_sri.suvidha.expenses.ui.screens.SearchKind
import com.just_sri.suvidha.expenses.ui.screens.SearchPage
import com.just_sri.suvidha.expenses.ui.screens.UsernameLookup
import com.just_sri.suvidha.expenses.ui.screens.rememberUsernameLookup
import com.just_sri.suvidha.expenses.ui.screens.usernameResult
import com.just_sri.suvidha.expenses.ui.components.SectionHeading

/** Size of the friend photo shown on a candidate row. */
private val PHOTO_AVATAR_SIZE: Dp = 40.dp

/** Groups are not people, so Add members filters only friends and usernames. */
private val ADD_MEMBER_KINDS: List<SearchKind> = listOf(SearchKind.Friends, SearchKind.Username)

/** Invite state of one friend's key: null while checking, then whether the invite rule allows it. */
private typealias InviteAvailability = Map<String, Boolean>

/** Same layout as Search: friends who are not yet members get Add; a @username opens their profile to add as a friend first. */
@Composable
internal fun AddMembersScreen(group: SharedGroupEntity, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    var query: String by rememberSaveable { mutableStateOf("") }
    var picked: Set<SearchKind> by remember { mutableStateOf(emptySet<SearchKind>()) }
    val text: String = query.trim()
    val lookup: UsernameLookup = rememberUsernameLookup(text, model)
    val members: List<SharedGroupMemberEntity> = data.members.filter { it.groupId == group.id && it.isActive }
    val candidates: List<Friend> = data.friends.filter { friend -> data.friendKey(friend.id)?.let { key -> members.none { it.memberId == key } } == true }
    val availability: InviteAvailability = rememberInviteAvailability(group.id, candidates, data, model)
    val friends: List<Friend> = if (text.isEmpty()) candidates else Fuzzy.rankByNameOrKey(text, candidates, { it.name }, { data.friendKey(it.id) })
    val showFriends: Boolean = (picked.isEmpty() || SearchKind.Friends in picked) && friends.isNotEmpty()
    val showUsername: Boolean = (picked.isEmpty() || SearchKind.Username in picked) && lookup.canLookup
    SearchPage(query, { query = it }, "Add to ${group.name}", { SearchKindChips(ADD_MEMBER_KINDS, picked) { picked = it } }, back) {
        if (!showFriends && !showUsername) item { SearchEmpty(if (candidates.isEmpty()) "No friends to add" else "No matches", "Type an exact @username to find someone new.") }
        if (showFriends) {
            item { SectionHeading("Friends") }
            items(friends, key = { it.id }) { friend: Friend -> CandidateCard(friend, text, availability, group, data, model, back) }
        }
        if (showUsername) usernameResult(text, lookup, model, navigate)
        item { TextButton({ navigate("new-friend") }) { Text("Add a friend by public ID") } }
    }
}

@Composable
private fun rememberInviteAvailability(groupId: String, candidates: List<Friend>, data: AppData, model: AppViewModel): InviteAvailability {
    var availability: InviteAvailability by remember(groupId) { mutableStateOf(emptyMap()) }
    LaunchedEffect(candidates) {
        candidates.mapNotNull { data.friendKey(it.id) }.filter { it !in availability }.forEach { key: String ->
            availability = availability + (key to model.canInvite(groupId, key))
        }
    }
    return availability
}

@Composable
private fun CandidateCard(friend: Friend, query: String, availability: InviteAvailability, group: SharedGroupEntity, data: AppData, model: AppViewModel, back: () -> Unit) {
    val key: String = data.friendKey(friend.id).orEmpty()
    val isAvailable: Boolean? = availability[key]
    val photo: ImageBitmap? = model.peerPhoto(data.friendKey(friend.id))
    val leading: (@Composable () -> Unit)? = if (photo == null) null else { { PhotoAvatar(photo, PHOTO_AVATAR_SIZE) } }
    Panel {
        LedgerRow(
            title = friend.name,
            subtitle = when (isAvailable) { null -> "Checking…"; false -> "Can't be invited yet"; true -> friendSubtitle(query, key) },
            leading = leading,
            trailing = { RowActionButton("Add", enabled = isAvailable == true && !model.busy) {
                model.perform(onDone = back) { model.message = model.inviteMember(group.id, key) }
            } }
        )
    }
}
