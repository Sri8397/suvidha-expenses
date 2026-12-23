package com.just_sri.suvidha.expenses.data

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.just_sri.suvidha.expenses.domain.ProfilePhoto
import java.io.File

private const val PEER_PHOTO_FOLDER: String = "peer_photos"
private val HEX_KEY: Regex = Regex("[0-9a-f]{64}")

/** Other people's public profile photos, cached as files named by their public key and size. */
internal class PeerPhotoStore(context: Context) {
    private val folder: File = File(context.filesDir, PEER_PHOTO_FOLDER)

    fun load(key: String, size: ProfilePhoto.Size): ImageBitmap? = fileFor(key, size)?.takeIf { it.exists() }
        ?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }

    /** All cached small photos, keyed by public key. */
    fun loadAllSmall(): Map<String, ImageBitmap> = folder.listFiles().orEmpty()
        .filter { it.name.endsWith(suffix(ProfilePhoto.Size.SMALL)) }
        .mapNotNull { file: File -> BitmapFactory.decodeFile(file.path)?.asImageBitmap()?.let { file.name.removeSuffix(suffix(ProfilePhoto.Size.SMALL)) to it } }
        .toMap()

    /** Saves the photo, or deletes the cached one when the owner removed it. */
    fun save(key: String, size: ProfilePhoto.Size, jpeg: ByteArray?) {
        val file: File = fileFor(key, size) ?: return
        if (jpeg == null) { file.delete(); return }
        folder.mkdirs()
        file.writeBytes(jpeg)
    }

    fun clear() {
        folder.deleteRecursively()
    }

    private fun suffix(size: ProfilePhoto.Size): String = "_${size.name.lowercase()}.jpg"

    /** Null for anything that is not a plain hex key, so a key can never name a path outside the folder. */
    private fun fileFor(key: String, size: ProfilePhoto.Size): File? = key.lowercase().takeIf { HEX_KEY.matches(it) }?.let { File(folder, it + suffix(size)) }
}
