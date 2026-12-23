package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.notification.AlertMark
import com.just_sri.suvidha.expenses.notification.AppAlert
import com.just_sri.suvidha.expenses.ui.screens.categoryTint
import com.just_sri.suvidha.expenses.ui.screens.onCategoryTint
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors

private val ALERT_TILE_SIZE = 40.dp
private val ALERT_TILE_RADIUS = 13.dp

/** The coloured square that says at a glance what an alert is about. */
@Composable
internal fun AlertTile(alert: AppAlert) {
    val colors = LocalSuvidhaColors.current
    val icon: ImageVector = when (alert.mark) {
        AlertMark.ENTRY -> categoryIcon(alert.category)
        AlertMark.INCOME -> Icons.Outlined.ArrowDownward
        AlertMark.SPLIT -> Icons.Outlined.ReceiptLong
        AlertMark.SETTLED -> Icons.Outlined.Check
        AlertMark.LIMIT -> Icons.Outlined.Notifications
        AlertMark.MESSAGE -> Icons.Outlined.ChatBubbleOutline
    }
    val background: Color = when (alert.mark) {
        AlertMark.ENTRY -> categoryTint(alert.category)
        AlertMark.INCOME, AlertMark.SETTLED -> colors.palette.confirm.light
        AlertMark.SPLIT -> colors.palette.secondary.light
        AlertMark.LIMIT, AlertMark.MESSAGE -> colors.palette.accent.base
    }
    ColorTile(icon, background)
}

/** An icon on a filled square, in the colour that stands for its kind. */
@Composable
internal fun ColorTile(icon: ImageVector, background: Color, tint: Color = onCategoryTint()) {
    Box(Modifier.size(ALERT_TILE_SIZE).background(background, RoundedCornerShape(ALERT_TILE_RADIUS)), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(20.dp), tint = tint)
    }
}
