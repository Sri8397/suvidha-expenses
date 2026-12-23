package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.theme.Green

private val SENDER_PHOTO_SIZE: Dp = 20.dp

/** Small profile photos by public key (yours included), provided once at the app root for any screen to read. */
internal val LocalPeerPhotos = staticCompositionLocalOf<Map<String, ImageBitmap>> { emptyMap() }

/** The small photo for [key], or null to show initials. */
@Composable
internal fun photoFor(key: String?): ImageBitmap? = key?.let { LocalPeerPhotos.current[it] }

/** Sender name above the first bubble of a run in a group chat, with their photo when they share one. */
@Composable
internal fun SenderLabel(name: String, key: String?) {
    Row(Modifier.padding(start = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SenderAvatar(name, photoFor(key))
        Text(name, color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Photo when shared, otherwise the first letter on the soft tint, so every sender has a face. */
@Composable
private fun SenderAvatar(name: String, photo: ImageBitmap?) {
    if (photo != null) { PhotoAvatar(photo, SENDER_PHOTO_SIZE); return }
    Box(Modifier.size(SENDER_PHOTO_SIZE).background(Ui.Mint, CircleShape), contentAlignment = Alignment.Center) {
        Text(name.trim().take(1).uppercase(), color = Green, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}
