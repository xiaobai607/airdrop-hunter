package com.airdrophunter.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.airdrophunter.app.ui.theme.AppDesignTokens

@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    haptic: AppHaptic = AppHaptic.LIGHT
) {
    Box(
        modifier = modifier.size(40.dp)
            .background(MaterialTheme.colorScheme.surface,
                RoundedCornerShape(AppDesignTokens.Radius.Full.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(AppDesignTokens.Radius.Full.dp))
            .appPressFeedback(
                onClick = onClick,
                scale = AppDesignTokens.Motion.PressButtonScale,
                enabled = enabled,
                haptic = haptic,
                role = Role.Button
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(21.dp)
        )
    }
}
