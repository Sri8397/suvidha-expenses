package com.just_sri.suvidha.expenses.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.just_sri.suvidha.expenses.domain.ProfilePhoto
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AVATAR_FILE_NAME: String = "profile_avatar.jpg"
private const val AVATAR_THEME_KEY: String = "profile_avatar_theme"
/** Your photo is kept at the large shared size, so both shared sizes can be made from it. */
private val AVATAR_PIXELS: Int = ProfilePhoto.Size.LARGE.pixels
private const val AVATAR_JPEG_QUALITY: Int = 88
private const val QUALITY_STEP: Int = 10
private const val MIN_QUALITY: Int = 30

/** Keeps your profile photo and initials colour; the photo is shared publicly only when the Settings switch is on. */
internal class ProfileAvatarStore(context: Context, private val prefs: SharedPreferences) {
    private val resolver = context.contentResolver
    private val photoFile: File = File(context.filesDir, AVATAR_FILE_NAME)

    fun loadPhoto(): ImageBitmap? = if (photoFile.exists()) BitmapFactory.decodeFile(photoFile.path)?.asImageBitmap() else null

    fun loadThemeIndex(): Int = prefs.getInt(AVATAR_THEME_KEY, 0)

    fun saveThemeIndex(index: Int) {
        prefs.edit().putInt(AVATAR_THEME_KEY, index).apply()
    }

    suspend fun savePhoto(uri: Uri): ImageBitmap = withContext(Dispatchers.IO) {
        val source: Bitmap = decodeSampled(uri) ?: error("Could not read this photo.")
        val square: Bitmap = cropToSquare(source)
        val scaled: Bitmap = Bitmap.createScaledBitmap(square, AVATAR_PIXELS, AVATAR_PIXELS, true)
        photoFile.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, AVATAR_JPEG_QUALITY, it) }
        scaled.asImageBitmap()
    }

    /** Your photo as a JPEG of [size], lowering quality until it fits; null when there is no photo. */
    suspend fun encode(size: ProfilePhoto.Size): ByteArray? = withContext(Dispatchers.IO) {
        val source: Bitmap = (if (photoFile.exists()) BitmapFactory.decodeFile(photoFile.path) else null) ?: return@withContext null
        val side: Int = minOf(size.pixels, source.width)
        val scaled: Bitmap = Bitmap.createScaledBitmap(source, side, side, true)
        generateSequence(size.startQuality) { it - QUALITY_STEP }.takeWhile { it >= MIN_QUALITY }
            .map { quality: Int -> compress(scaled, quality) }
            .firstOrNull { it.size <= size.maxBytes }
    }

    private fun compress(bitmap: Bitmap, quality: Int): ByteArray =
        ByteArrayOutputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out); out.toByteArray() }

    fun clearPhoto() {
        photoFile.delete()
    }

    fun clear() {
        clearPhoto()
        prefs.edit().remove(AVATAR_THEME_KEY).apply()
    }

    private fun decodeSampled(uri: Uri): Bitmap? {
        val bounds: BitmapFactory.Options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val shortSide: Int = minOf(bounds.outWidth, bounds.outHeight)
        if (shortSide <= 0) return null
        val options: BitmapFactory.Options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(shortSide) }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    /** Largest power of two that keeps the short side at least [AVATAR_PIXELS]; 1 for photos already that small. */
    private fun sampleSizeFor(shortSide: Int): Int = generateSequence(1) { it * 2 }.takeWhile { shortSide / it >= AVATAR_PIXELS }.lastOrNull() ?: 1

    private fun cropToSquare(source: Bitmap): Bitmap {
        val side: Int = minOf(source.width, source.height)
        return Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
    }
}
