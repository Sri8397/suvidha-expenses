package com.just_sri.suvidha.expenses.ui.screens.groups

import androidx.compose.foundation.lazy.items
import com.just_sri.suvidha.expenses.ui.components.PhotoAvatar
import com.just_sri.suvidha.expenses.ui.components.photoFor
import androidx.activity.compose.BackHandler
import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import com.just_sri.suvidha.expenses.ui.components.SheetButtons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedGroupMemberEntity
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.PrimaryButton
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Muted

private const val DELETE_SURFACE_ALPHA: Float = 0.08f
private const val DELETE_BORDER_ALPHA: Float = 0.35f

private val MEMBER_PHOTO_SIZE: androidx.compose.ui.unit.Dp = 40.dp

private enum class GroupAction { Rename, OwnerLeave, Transfer, Close, Leave }

@Composable
internal fun MembersScreen(group: SharedGroupEntity, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val members = data.members.filter { it.groupId == group.id && it.isActive }
    val owner = members.any { it.memberId == data.ownId && it.role == "owner" }
    val otherMembers: List<SharedGroupMemberEntity> = members.filter { it.memberId != data.ownId }
    var groupAction by remember { mutableStateOf<GroupAction?>(null) }
    var newGroupName by remember(group.id) { mutableStateOf(group.name) }
    var newOwnerId by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf<SharedGroupMemberEntity?>(null) }
    var linking by remember { mutableStateOf<SharedGroupMemberEntity?>(null) }
    var newName by rememberSaveable { mutableStateOf("") }
    if (adding) {
        BackHandler { adding = false }
        AddMembersScreen(group, data, model, navigate) { adding = false }
        return
    }
    PageColumn {
        PageHeader("Group settings", back)
        PageList {
            item {
                Text(group.name, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(4.dp))
            }
            item { SectionHeading("Group", null) }
            item { Panel {
                if (owner) LedgerRow("Rename group", "Change the name everyone sees", icon = Icons.Outlined.Edit,
                    onClick = { newGroupName = group.name; groupAction = GroupAction.Rename }, divider = true)
                if (owner && otherMembers.isNotEmpty()) LedgerRow("Transfer ownership", "Hand the group to another member", icon = Icons.Outlined.SwapHoriz,
                    onClick = { newOwnerId = null; groupAction = GroupAction.Transfer }, divider = true)
                if (owner) LedgerRow("Close group", "Remove everyone and close the group", icon = Icons.Outlined.Lock,
                    onClick = { groupAction = GroupAction.Close }, divider = true)
                if (data.isActiveMember(group.id)) LedgerRow("Leave group", "You will be removed from this group", icon = Icons.AutoMirrored.Outlined.ExitToApp,
                    onClick = { groupAction = if (owner && otherMembers.isNotEmpty()) GroupAction.OwnerLeave else GroupAction.Leave })
            } }
            item { SectionHeading("Members", "${members.size} people") }
            items(members, key = { it.memberId }) { member: SharedGroupMemberEntity -> Panel {
                LedgerRow(data.label(member.memberId), if (member.role == "owner") "Group admin" else "Member",
                    leading = photoFor(member.memberId)?.let { photo -> { PhotoAvatar(photo, MEMBER_PHOTO_SIZE) } },
                    onClick = if (member.memberId != data.ownId) {{ linking = member; newName = data.label(member.memberId).takeUnless { it.contains('…') }.orEmpty() }} else null,
                    trailing = if (owner && member.memberId != data.ownId) {{
                        IconButton(
                            onClick = { remove = member },
                            enabled = !model.busy,
                            modifier = Modifier
                                .size(34.dp)
                                .background(color = Danger.copy(alpha = DELETE_SURFACE_ALPHA), shape = CircleShape)
                                .border(1.dp, Danger.copy(alpha = DELETE_BORDER_ALPHA), CircleShape)
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Remove ${data.label(member.memberId)}",
                                tint = Danger,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }} else null)
            } }
            if (owner) item { PrimaryButton("+ Add members", { adding = true }, enabled = !model.busy) }
        }
    }
    if (groupAction == GroupAction.Rename) ConfirmDialog("Rename group", "All members will see the new name.", "Save", { groupAction = null }, {
        if (newGroupName.isNotBlank()) model.renameGroup(group.id, newGroupName) { groupAction = null }
    }, model.busy, content = { InputField(newGroupName, { newGroupName = it.take(80) }, "Group name") })
    if (groupAction == GroupAction.OwnerLeave) ConfirmDialog("Transfer ownership or close the group",
        "As the owner you can't leave while other members remain. Hand the group to another member, or close it for everyone.", "Transfer ownership", { groupAction = null },
        { newOwnerId = null; groupAction = GroupAction.Transfer }, model.busy,
        content = { TextButton({ groupAction = GroupAction.Close }) { Text("Close group", color = Danger) } })
    if (groupAction == GroupAction.Transfer) ConfirmDialog("Transfer ownership", "They can rename and remove members. You become a member.", "Transfer", { groupAction = null },
        { newOwnerId?.let { id -> model.perform("Ownership transferred", { groupAction = null }) { model.transferOwnership(group.id, id) } } },
        model.busy, content = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                otherMembers.forEach { member ->
                    Row(Modifier.fillMaxWidth().clickable { newOwnerId = member.memberId }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(newOwnerId == member.memberId, { newOwnerId = member.memberId })
                        Text(data.label(member.memberId))
                    }
                }
            }
        })
    if (groupAction == GroupAction.Close) {
        var closeBlocker: String? by remember { mutableStateOf(null) }
        LaunchedEffect(group.id, data.events) { closeBlocker = model.closeGroupBlocker(group.id) }
        ConfirmDialog("Close group?",
            closeBlocker ?: "All members will be removed and the group will close. Earlier history stays readable for former members.",
            "Close group", { groupAction = null },
            { if (closeBlocker == null) model.perform("Group closed", { groupAction = null; back() }) { model.closeGroup(group.id) } },
            model.busy)
    }
    if (groupAction == GroupAction.Leave) ConfirmDialog("Leave group?",
        "You will be removed from this group. You must settle your balance first.", "Leave group", { groupAction = null },
        { groupAction = null; model.perform("Left group", back) { model.leaveGroup(group.id) } }, model.busy)
    remove?.let { member -> ConfirmDialog("Remove member?", "Their balance must be settled first.", "Remove", { remove = null },
        { model.perform("Member removed", { remove = null }) { model.removeMember(group.id, member.memberId) } }, model.busy) }
    linking?.let { member ->
        val saveName: () -> Unit = { model.perform("Friend saved", { linking = null }) {
            val current = data.links.find { it.memberId == member.memberId }?.let { link -> data.friends.find { it.id == link.friendId } }
            if (current != null) model.renameFriend(current.id, newName) else model.addFriend(newName, groupId = group.id, memberId = member.memberId)
        } }
        AppSheet("Name this member", { linking = null }, "Save a name for this public ID on your device.", model.busy,
            actions = { SheetButtons("Save name", saveName, { linking = null }, model.busy, isConfirmEnabled = newName.isNotBlank()) }) {
            InputField(newName, { newName = it.take(NameLimits.PERSON_NAME) }, "Friend's name")
            if (data.friends.isNotEmpty()) { HelpText("Or link an existing friend")
                Column(Modifier.heightIn(max = 180.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    data.friends.forEach { friend -> TextButton({ model.perform("Friend linked", { linking = null }) { model.linkGroupMember(group.id, member.memberId, friend.id) } }, enabled = !model.busy) { Text(friend.name) } }
                }
            }
        }
    }
}
