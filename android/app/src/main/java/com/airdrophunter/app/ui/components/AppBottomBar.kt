package com.airdrophunter.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airdrophunter.app.ui.theme.AppDesignTokens

data class AppNavigationItem(val label: String, val icon: ImageVector)

@Composable
fun AppBottomBar(
    items: List<AppNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val safeSelectedIndex = selectedIndex.coerceIn(items.indices)
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Box(
        modifier = modifier.fillMaxWidth().background(colors.surface).drawBehind {
            drawLine(color = line, start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
        }
    ) {
        Row(
            Modifier.fillMaxWidth().height(AppDesignTokens.Control.TabHeight.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEachIndexed { index, item ->
                val selected = safeSelectedIndex == index
                Column(
                    modifier = Modifier.weight(1f).height(AppDesignTokens.Control.TabHeight.dp)
                        .appPressFeedback(onClick = { onSelect(index) },
                            scale = AppDesignTokens.Motion.PressButtonScale, role = Role.Tab)
                        .semantics { this.selected = selected }
                        .padding(top = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Box(
                        modifier = Modifier.width(52.dp).height(28.dp).background(
                            if (selected) colors.primaryContainer else Color.Transparent,
                            RoundedCornerShape(AppDesignTokens.Radius.Full.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.icon, contentDescription = null, modifier = Modifier.size(22.dp),
                            tint = if (selected) colors.primary else colors.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(item.label,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        fontSize = 11.sp, lineHeight = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}
