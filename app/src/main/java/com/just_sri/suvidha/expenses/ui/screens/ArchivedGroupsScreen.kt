package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Green

@Composable
internal fun ArchivedGroupsScreen(data: AppData, model: AppViewModel, back: () -> Unit) {
    val archivedGroups: List<SharedGroupEntity> = data.groups.filter { model.archivedGroupIds.contains(it.id) }.sortedByDescending { it.updatedAtMillis }
    val archivedFriends: List<Friend> = data.friends.filter { model.archivedFriendIds.contains(it.id) }.sortedBy { it.name.lowercase() }
    val archivedCount: Int = archivedGroups.size + archivedFriends.size
    PageColumn {
        PageHeader("Archived", back)
        PageList {
            item { SectionHeading("Archived", "$archivedCount") }
            if (archivedCount == 0) item { EmptyState("Nothing archived.", "Archived chats show here.") }
            items(archivedFriends, key = { "friend-${it.id}" }) { friend: Friend ->
                Panel {
                    LedgerRow(friend.name, "Friend", icon = Icons.Outlined.Person,
                        trailing = { UnarchiveButton { model.unarchiveFriends(setOf(friend.id)) } })
                }
            }
            items(archivedGroups, key = { "group-${it.id}" }) { group: SharedGroupEntity ->
                Panel {
                    LedgerRow(group.name, "${data.members.count { it.groupId == group.id && it.isActive }} members · ${group.currencyCode}",
                        icon = Icons.Outlined.DateRange,
                        trailing = { UnarchiveButton { model.unarchiveGroups(setOf(group.id)) } })
                }
            }
        }
    }
}

@Composable
private fun UnarchiveButton(onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.heightIn(min = 40.dp), shape = CircleShape, border = BorderStroke(1.dp, BorderLight),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
        Text("Unarchive", color = Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
