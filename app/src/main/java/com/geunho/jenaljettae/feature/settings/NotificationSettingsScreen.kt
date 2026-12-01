package com.geunho.jenaljettae.features.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.geunho.jenaljettae.data.notification.ReminderPermissions
import com.geunho.jenaljettae.ui.components.AppNavigationHeader
import com.geunho.jenaljettae.ui.theme.AppIcon
import com.geunho.jenaljettae.ui.theme.AppSpacing
import com.geunho.jenaljettae.ui.theme.AppTheme
import com.geunho.jenaljettae.ui.theme.AppTypography
import androidx.compose.ui.graphics.Color

// MARK: - Notification Settings Screen | 전체 알림 허용 및 해제
@Composable
fun NotificationSettingsScreen(
    uiState: SettingsUiState,
    onEnabledChange: (Boolean) -> Unit,
    onRefreshPermission: () -> Unit,
    onDismissPermissionAlert: () -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val permissions = remember(context) { ReminderPermissions(context) }
    var requestingPermission by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        requestingPermission = false
        onRefreshPermission()
        onEnabledChange(true)
    }
    val openSettings: () -> Unit = { context.startActivity(permissions.settingsIntent()) }
    val canToggle = uiState.notificationsEnabled != null && uiState.notificationStatus != null && !uiState.isUpdatingNotifications && !requestingPermission

    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        AppNavigationHeader(title = "알림 설정", onBack = onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.screenHorizontal)
                .padding(top = AppSpacing.large, bottom = AppSpacing.large),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            SettingsMenuRow(
                iconRes = AppIcon.bell,
                title = "전체 알림",
                trailingContent = {
                    Switch(
                        checked = uiState.isNotificationOn,
                        enabled = canToggle,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                requestingPermission = true
                                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onEnabledChange(enabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = colors.primary,
                            checkedThumbColor = colors.onPrimary,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = colors.textSecondary,
                            uncheckedBorderColor = Color.Transparent,
                            disabledUncheckedThumbColor = Color.White,
                            disabledUncheckedTrackColor = colors.textSecondary.copy(alpha = 0.55f),
                            disabledUncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )

            Text(
                if (uiState.isNotificationOn) "등록한 쿠폰, 이용권, 정기 구독 및 일정의 알림을 받아요."
                else "전체 알림이 발송되지 않아요. 등록한 항목의 알림 설정은 유지돼요.",
                style = AppTypography.caption, color = colors.textSecondary
            )
            if (uiState.notificationStatus != null && !uiState.canScheduleNotifications) {
                Text(
                    if (!permissions.canDisplay()) "알림 권한이 꺼져 있어요." else "정확한 알람 권한이 꺼져 있어요.",
                    style = AppTypography.caption, color = colors.textSecondary
                )
                TextButton(onClick = openSettings) {
                    Text("알림 설정 열기", style = AppTypography.caption, color = colors.primaryForeground)
                }
            }
        }
    }

    if (uiState.showsNotificationPermissionAlert) {
        AlertDialog(
            onDismissRequest = onDismissPermissionAlert,
            title = { Text("알림 권한이 필요해요") },
            text = { Text(if (!permissions.canDisplay()) "알림을 받으려면 시스템 설정에서 알림 권한을 허용해 주세요." else "알림을 제시간에 받으려면 정확한 알람 권한을 허용해 주세요.") },
            confirmButton = { TextButton(onClick = { onDismissPermissionAlert(); openSettings() }) { Text("설정 열기") } },
            dismissButton = { TextButton(onClick = onDismissPermissionAlert) { Text("닫기") } }
        )
    }
    uiState.notificationError?.let { error ->
        AlertDialog(
            onDismissRequest = onDismissError,
            title = { Text("알림 설정을 확인해 주세요") },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = onDismissError) { Text("확인") } }
        )
    }
}
