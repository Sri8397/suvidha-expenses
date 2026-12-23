package com.just_sri.suvidha.expenses.ui.screens.groups

import com.just_sri.suvidha.expenses.ui.screens.CHAT_HEADER_AVATAR_SIZE
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.components.Avatar
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Ink

private val CHAT_HEADER_HEIGHT: Dp = 64.dp
private val CHAT_ACTION_SIZE: Dp = 40.dp

@Composable
internal fun GroupChatHeader(
    name: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    actions: @Composable () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().height(CHAT_HEADER_HEIGHT).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(CHAT_ACTION_SIZE)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = Ink)
            }
            Row(
                modifier = Modifier.weight(1f).clickable(onClick = onOpenSettings).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Avatar(name, primary = true, modifier = Modifier.size(CHAT_HEADER_AVATAR_SIZE))
                Text(
                    text = name,
                    modifier = Modifier.weight(1f),
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            actions()
        }
        HorizontalDivider(color = BorderLight)
    }
}
