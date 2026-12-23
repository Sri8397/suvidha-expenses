package com.just_sri.suvidha.expenses.ui.components

import com.just_sri.suvidha.expenses.constants.SheetHeight
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.StylePalette

internal object QrCodeUtils {
    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        quietZoneModules: Int = 1,
        darkColor: Int,
        lightColor: Int
    ): ImageBitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to quietZoneModules,
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) darkColor else lightColor
                }
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            bitmap.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
internal fun QrCodeDialog(
    name: String,
    publicId: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    photo: ImageBitmap? = null
): Unit {
    val contentPadding: PaddingValues = PaddingValues(start = 22.dp, end = 22.dp, bottom = 22.dp)
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Share profile", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Muted)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Avatar(name, primary = true, modifier = Modifier.size(44.dp), photo = photo)
                Column(Modifier.weight(1f)) {
                    Text(name.ifBlank { "Your profile" }, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Friends can scan this to add you", color = Muted, fontSize = 12.sp)
                }
            }

            // The QR takes whatever height is left, so the sheet has no empty band under the buttons.
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                InviteQrCode(publicId, name, SHEET_QR_BADGE_SIZE, BorderLight, Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SecondaryButton("Copy ID", onCopy, Modifier.weight(1f))
                PrimaryButton("Share", onShare, Modifier.weight(1f))
            }
        }
    }
    AppBottomSheet(onDismiss, height = SheetHeight.MEDIUM) { content() }
}

private val QR_FRAME_SHAPE: RoundedCornerShape = RoundedCornerShape(16.dp)
private const val QR_BITMAP_PIXELS: Int = 600
private const val QR_BADGE_TEXT_RATIO: Float = 0.375f
private val SHEET_QR_BADGE_SIZE: Dp = 40.dp

@Composable
internal fun InviteQrCode(
    publicId: String?,
    name: String,
    badgeSize: Dp,
    borderColor: Color,
    modifier: Modifier = Modifier,
    framePadding: Dp = 8.dp
) {
    val palette: StylePalette = LocalSuvidhaColors.current.palette
    val moduleArgb: Int = palette.neutrals.text.toArgb()
    val backgroundArgb: Int = palette.neutrals.background.toArgb()
    val qrBitmap: ImageBitmap? = remember(publicId, name, moduleArgb, backgroundArgb) {
        publicId?.let { QrCodeUtils.generateQrBitmap(InviteLink.build(it, name), QR_BITMAP_PIXELS, darkColor = moduleArgb, lightColor = backgroundArgb) }
    }
    Box(
        modifier = modifier
            .shadow(1.dp, QR_FRAME_SHAPE)
            .background(palette.neutrals.background, QR_FRAME_SHAPE)
            .border(1.dp, borderColor, QR_FRAME_SHAPE)
            .padding(framePadding),
        contentAlignment = Alignment.Center
    ) {
        if (qrBitmap != null) {
            Image(qrBitmap, "Invite QR code", Modifier.fillMaxWidth().aspectRatio(1f), filterQuality = FilterQuality.None)
        } else {
            Spacer(Modifier.fillMaxWidth().aspectRatio(1f))
        }
        InviteQrBadge(name, badgeSize)
    }
}

@Composable
private fun InviteQrBadge(name: String, size: Dp) {
    val shape: RoundedCornerShape = RoundedCornerShape(size / 3)
    val palette: StylePalette = LocalSuvidhaColors.current.palette
    Box(Modifier.size(size).background(palette.primary.dark, shape).border(2.dp, palette.neutrals.background, shape), contentAlignment = Alignment.Center) {
        Text(initials(name), color = palette.neutrals.background, fontSize = (size.value * QR_BADGE_TEXT_RATIO).sp, fontWeight = FontWeight.Bold)
    }
}
