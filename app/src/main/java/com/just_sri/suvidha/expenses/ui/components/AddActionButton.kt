package com.just_sri.suvidha.expenses.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors

private val ADD_BUTTON_SIZE: Dp = 60.dp
private val ADD_BUTTON_RADIUS: Dp = 20.dp

/** The floating add button, an accent square (lime in Pop). */
@Composable
internal fun AddActionButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    FloatingActionButton(onClick, modifier.size(ADD_BUTTON_SIZE), shape = RoundedCornerShape(ADD_BUTTON_RADIUS),
        containerColor = colors.palette.accent.base, contentColor = colors.palette.neutrals.text) {
        Icon(Icons.Outlined.Add, label, Modifier.size(28.dp))
    }
}
