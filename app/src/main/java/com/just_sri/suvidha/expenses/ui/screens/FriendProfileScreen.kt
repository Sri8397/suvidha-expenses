package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.Danger

/** Route id used by `friend-profile/{id}` when the profile is for a searched @username that is not saved yet. */
internal const val CANDIDATE_ROUTE_ID: String = "candidate"


@Composable
internal fun FriendProfileScreen(friend: Friend?, candidate: InviteLink.Invite?, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val savedFriend: Friend? = friend ?: candidate?.let { invite: InviteLink.Invite -> data.friends.find { data.friendKey(it.id) == invite.publicId } }
    val name: String = savedFriend?.name ?: candidate?.name.orEmpty()
    val publicId: String? = savedFriend?.let { data.friendKey(it.id) } ?: candidate?.publicId
    var editOpen: Boolean by remember { mutableStateOf(false) }
    var removeOpen: Boolean by remember { mutableStateOf(false) }
    var qrOpen: Boolean by remember { mutableStateOf(false) }
    var photoOpen: Boolean by remember { mutableStateOf(false) }
    var draftName: String by remember { mutableStateOf("") }
    PageColumn {
        PageHeader("Friend profile", back)
        PageList {
            if (savedFriend == null && candidate == null) {
                item { EmptyState("Friend not found", "This friend is no longer in your list.") }
            } else {
                item { FriendPassCard(name, publicId, model, onEdit = { if (savedFriend != null) { draftName = savedFriend.name; editOpen = true } },
                    onPhoto = { photoOpen = true }, onShowQr = { qrOpen = true }) }
                item { SectionHeading("Friend settings") }
                item {
                    Panel {
                        if (savedFriend != null) {
                            LedgerRow("Edit name", "Change how this friend appears in your ledger", icon = Icons.Outlined.Edit,
                                onClick = { draftName = savedFriend.name; editOpen = true }, divider = true)
                            LedgerRow("Direct chat", "Message and split expenses 1-to-1", icon = Icons.Outlined.Email,
                                onClick = { navigate("friend-chat/${savedFriend.id}") }, divider = true)
                            LedgerRow("View ledger & balances","See transactions and split history", icon = Icons.Outlined.DateRange,
                                onClick = { navigate("friend/${savedFriend.id}") }, divider = true)
                            LedgerRow("Remove friend", "Group history stays available", icon = Icons.Outlined.Delete,
                                onClick = { removeOpen = true }, titleColor = Danger)
                        } else {
                            LedgerRow("Add friend", "Add this person to split expenses and share ledgers", icon = Icons.Outlined.PersonAdd,
                                onClick = { model.perform("Friend added") { model.addFriend(name, publicId.orEmpty()) } })
                        }
                    }
                }
            }
        }
    }
    if (editOpen && savedFriend != null) ConfirmDialog("Edit friend", "Choose the name you want to see in your ledger.", "Save", { editOpen = false },
        { if (draftName.isNotBlank()) model.perform("Name updated", { editOpen = false }) { model.renameFriend(savedFriend.id, draftName) } },
        model.busy, content = { InputField(draftName, { draftName = it.take(NameLimits.PERSON_NAME) }, "Friend's name") })
    if (removeOpen && savedFriend != null) ConfirmDialog("Remove friend?", "Group history stays available.", "Remove",
        { removeOpen = false }, { model.perform("Friend removed", back) { model.removeFriend(savedFriend.id) } }, model.busy)
    if (photoOpen && publicId != null) FriendPhotoViewer(name, publicId, model) { photoOpen = false }
    if (qrOpen && publicId != null) PublicIdQrDialog(name = name, publicId = publicId, onDismiss = { qrOpen = false }, onCopied = { model.message = "Public ID copied" }, photo = model.peerPhoto(publicId))
}

/** The same ticket card as your own profile, filled with the friend's name, @username, photo and ID. */
@Composable
private fun FriendPassCard(name: String, publicId: String?, model: AppViewModel, onEdit: () -> Unit, onPhoto: () -> Unit, onShowQr: () -> Unit) {
    val context: Context = LocalContext.current
    val username: String? = publicId?.let { model.usernames.usernameFor(it) }
    val pass: IdentityPass = IdentityPass(name, username, publicId, model.peerPhoto(publicId), isOwn = false)
    IdentityPassCard(pass, IdentityPassActions(onEdit = onEdit, onAvatar = onPhoto, onShowQr = onShowQr,
        onCopyId = { copyPublicId(context, it); model.message = "Public ID copied" }))
}

/** Shows the cached photo at once, then the large one when it arrives. */
@Composable
private fun FriendPhotoViewer(name: String, publicId: String, model: AppViewModel, onDismiss: () -> Unit) {
    var photo: ImageBitmap? by remember(publicId) { mutableStateOf(model.cachedLargePhoto(publicId)) }
    var isLoading: Boolean by remember(publicId) { mutableStateOf(true) }
    LaunchedEffect(publicId) {
        photo = model.fetchLargePhoto(publicId) ?: photo
        isLoading = false
    }
    PhotoViewerSheet(name, photo, isLoading, onDismiss)
}
