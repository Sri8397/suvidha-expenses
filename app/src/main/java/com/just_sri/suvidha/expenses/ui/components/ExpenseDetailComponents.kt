package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.money
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val DELETE_SURFACE_ALPHA: Float = 0.08f
private const val DELETE_BORDER_ALPHA: Float = 0.35f

/** The ink hero of one personal expense; the sign says whether money came in or went out. */
@Composable
internal fun ExpenseHeroHeader(
    expense: Expense,
    currency: String,
    modifier: Modifier = Modifier,
    isShared: Boolean = false,
    isIncome: Boolean = false
): Unit {
    InkHeroCard(modifier) { hero: InkHeroColors ->
        InkHeroTag(if (isShared) "SHARED SPLIT" else if (isIncome) "INCOME" else "PERSONAL EXPENSE")
        Text(expense.description.ifBlank { expense.category }, color = hero.text, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
        InkHeroAmount("${if (isIncome) "+" else "−"} $currency${money(expense.amount)}", hero.text)
    }
}

@Composable
internal fun LedgerDetailRow(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isBadge: Boolean = false,
    isMono: Boolean = false,
    isValueGreen: Boolean = false,
    showDivider: Boolean = true
): Unit {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Muted
                )
                Text(
                    text = label,
                    color = Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (isBadge) {
                Box(
                    modifier = Modifier
                        .background(Ui.Mint, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = value,
                        color = Green,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Text(
                    text = value,
                    color = if (isValueGreen) Green else Ink,
                    fontSize = if (isMono) 12.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isMono) FontFamily.Monospace else null
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(color = BorderLight)
        }
    }
}

@Composable
internal fun DeleteExpenseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
): Unit {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = Danger.copy(alpha = DELETE_SURFACE_ALPHA),
        border = BorderStroke(1.dp, Danger.copy(alpha = DELETE_BORDER_ALPHA))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = null,
                tint = Danger,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Delete expense",
                color = Danger,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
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
