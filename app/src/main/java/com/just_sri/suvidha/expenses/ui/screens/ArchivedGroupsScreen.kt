package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.RowActionButton
import androidx.compose.material.icons.outlined.Groups

@Composable
internal fun ArchivedGroupsScreen(data: AppData, model: AppViewModel, back: () -> Unit) {
    val archivedGroups: List<SharedGroupEntity> = data.groups.filter { model.archivedGroupIds.contains(it.id) }.sortedByDescending { it.updatedAtMillis }
    val archivedFriends: List<Friend> = data.friends.filter { model.archivedFriendIds.contains(it.id) }.sortedBy { it.name.lowercase() }
    val archivedCount: Int = archivedGroups.size + archivedFriends.size
    PageColumn {
        PageHeader("Archived", back)
        PageList {
            if (archivedCount == 0) item { EmptyState("Nothing archived", "Archived chats and groups show here.") }
            items(archivedFriends, key = { "friend-${it.id}" }) { friend: Friend ->
                Panel {
                    LedgerRow(friend.name, "Friend", icon = Icons.Outlined.Person,
                        trailing = { RowActionButton("Unarchive", enabled = true) { model.unarchiveFriends(setOf(friend.id)) } })
                }
            }
            items(archivedGroups, key = { "group-${it.id}" }) { group: SharedGroupEntity ->
                Panel {
                    LedgerRow(group.name, "${data.members.count { it.groupId == group.id && it.isActive }} members · ${group.currencyCode}",
                        icon = Icons.Outlined.Groups,
                        trailing = { RowActionButton("Unarchive", enabled = true) { model.unarchiveGroups(setOf(group.id)) } })
                }
            }
        }
    }
}
