package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextAlign


/** One fact about an expense or a member: what it is on the left, its value on the right. */
@Composable
internal fun LedgerDetailRow(label: String, value: String, icon: ImageVector, isMono: Boolean = false, showDivider: Boolean = true) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(20.dp), tint = Muted)
        Text(label, color = Muted, fontSize = 14.sp)
        Text(value, Modifier.weight(1f), color = Ink, fontSize = if (isMono) 12.sp else 14.sp, fontWeight = FontWeight.SemiBold,
            fontFamily = if (isMono) FontFamily.Monospace else null, textAlign = TextAlign.End)
    }
    if (showDivider) ListDivider()
}

internal fun categoryIcon(category: String): ImageVector = when (category.trim().lowercase(Locale.ROOT)) {
    "shopping" -> Icons.Outlined.ShoppingBag
    "household", "home" -> Icons.Outlined.Home
    "cart", "groceries" -> Icons.Outlined.ShoppingCart
    "food", "food & drinks", "coffee", "cafe" -> Icons.Outlined.LocalCafe
    "travel", "commute", "transport" -> Icons.Outlined.DirectionsCar
    "bills", "utilities" -> Icons.Outlined.Receipt
    "salary", "earn" -> Icons.Outlined.AccountBalanceWallet
    else -> Icons.AutoMirrored.Outlined.ReceiptLong
}

internal fun displayDate(timestamp: Long, model: AppViewModel): String =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()).withZone(model.zone).format(Instant.ofEpochMilli(timestamp))
