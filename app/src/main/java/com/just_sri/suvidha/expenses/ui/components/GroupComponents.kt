package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.ui.minorMoney
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Muted
import kotlin.math.abs

@Composable
internal fun GroupBalanceStrip(netAmountMinor: Long, currencyCode: String, onClick: () -> Unit, modifier: Modifier = Modifier): Unit {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth().height(44.dp), color = CardSurface) {
        Column {
            HorizontalDivider(color = BorderLight)
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GroupBalanceLabel(netAmountMinor, currencyCode, Modifier.weight(1f, fill = false))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("View balances", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(16.dp), tint = Muted)
                }
            }
            HorizontalDivider(color = BorderLight)
        }
    }
}

@Composable
private fun GroupBalanceLabel(netAmountMinor: Long, currencyCode: String, modifier: Modifier = Modifier): Unit {
    if (netAmountMinor == 0L) {
        Text("All settled up", modifier, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        return
    }
    val isOwed: Boolean = netAmountMinor > 0
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(if (isOwed) "You're owed " else "You owe ", color = Muted, fontSize = 13.sp, maxLines = 1)
        Text(minorMoney(abs(netAmountMinor), currencyCode), color = if (isOwed) Green else Danger, fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
