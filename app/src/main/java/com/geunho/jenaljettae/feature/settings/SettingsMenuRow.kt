package com.geunho.jenaljettae.features.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.geunho.jenaljettae.ui.theme.AppIcon
import com.geunho.jenaljettae.ui.theme.AppSpacing
import com.geunho.jenaljettae.ui.theme.AppTheme
import com.geunho.jenaljettae.ui.theme.AppTypography

// MARK: - Settings Menu Row | 설정 공통 메뉴 행
@Composable
fun SettingsMenuRow(
    @DrawableRes iconRes: Int,
    title: String,
    value: String = "",
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val clickableModifier = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)

    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(shape)
            .background(colors.textPrimary.copy(alpha = 0.045f))
            .then(clickableModifier)
            .heightIn(min = 52.dp)
            .padding(horizontal = AppSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(22.dp))

        Text(title, style = AppTypography.body, color = colors.textPrimary)

        Spacer(Modifier.weight(1f))

        if (trailingContent != null) {
            trailingContent()
        } else {
            if (value.isNotEmpty()) {
                Text(value, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }

            if (onClick != null) {
                Icon(painterResource(AppIcon.chevronRight), contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}