package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.components.PhotoAvatar
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted

private val FACE_SIZE: Dp = 44.dp
private val ROW_HEIGHT: Dp = 72.dp

/** A person's or group's tile: the photo, or a coloured initial (a square with people for a group). */
@Composable
internal fun FaceTile(name: String, photo: ImageBitmap? = null, isGroup: Boolean = false, isSelected: Boolean = false) {
    val shape: Shape = if (isGroup) RoundedCornerShape(14.dp) else CircleShape
    Box(Modifier.size(FACE_SIZE).clip(shape).background(if (isSelected) LocalSuvidhaColors.current.ink else categoryTint(name)), contentAlignment = Alignment.Center) {
        when {
            isSelected -> Icon(Icons.Outlined.Check, "Selected", Modifier.size(22.dp), tint = LocalSuvidhaColors.current.canvas)
            isGroup -> Icon(Icons.Outlined.Group, null, Modifier.size(22.dp), tint = onCategoryTint())
            photo != null -> PhotoAvatar(photo, FACE_SIZE)
            else -> Text(name.take(1).uppercase(), color = onCategoryTint(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** A face, a name with an optional line under it, and what is owed on the right. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BalanceRow(title: String, detail: String?, word: String?, amount: String, isOwedToYou: Boolean, face: @Composable () -> Unit,
    onClick: () -> Unit, onLongClick: (() -> Unit)? = null, below: (@Composable () -> Unit)? = null) {
    val tone: Color = if (word == null) Muted else if (isOwedToYou) LocalSuvidhaColors.current.confirm else Danger
    Row(Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).heightIn(min = ROW_HEIGHT).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        face()
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (below != null) below() else if (detail != null) Text(detail, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (word != null) Text(word, color = tone, fontSize = 12.sp, maxLines = 1, softWrap = false)
            Text(amount, color = tone, fontSize = if (word == null) 13.sp else 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}
