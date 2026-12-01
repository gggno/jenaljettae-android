package com.geunho.jenaljettae.features.home.registration

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.geunho.jenaljettae.data.notification.ReminderPermissions
import com.geunho.jenaljettae.domain.model.ItemReminder
import com.geunho.jenaljettae.domain.model.ManagedItemType
import com.geunho.jenaljettae.ui.theme.AppSpacing
import com.geunho.jenaljettae.ui.theme.AppRadius
import com.geunho.jenaljettae.ui.theme.AppTypography
import com.geunho.jenaljettae.ui.theme.AppIcon
import java.time.LocalDateTime
import java.util.Locale
import com.geunho.jenaljettae.ui.theme.AppTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// MARK: - Registration Reminder | 네 가지 등록·수정 화면에서 권한과 알림 편집 공유
@Composable
fun RegistrationReminderSection(
    reminder: ItemReminder?,
    onChange: (ItemReminder?) -> Unit,
    anchor: LocalDate?,
    defaultDaysBefore: Int,
    itemType: ManagedItemType,
    scheduleTimeMinutes: Int? = null
) {
    val dateLabel = when (itemType) {
        ManagedItemType.COUPON -> "만료일"
        ManagedItemType.PASS -> "종료일"
        ManagedItemType.SUBSCRIPTION -> "구독 시작일"
        ManagedItemType.SCHEDULE -> "일정 시작일"
    }
    val previewHint = if (itemType == ManagedItemType.SUBSCRIPTION) {
        "구독 시작일을 선택하면 다음 결제 알림을 확인할 수 있어요."
    } else {
        "${dateLabel}을 선택하면 알림 예정일을 확인할 수 있어요."
    }
    val context = LocalContext.current
    val permissions = remember(context) { ReminderPermissions(context) }
    var canDisplay by remember { mutableStateOf(permissions.canDisplay()) }
    var canSchedule by remember { mutableStateOf(permissions.canSchedule()) }
    LifecycleResumeEffect(permissions) {
        canDisplay = permissions.canDisplay()
        canSchedule = permissions.canSchedule()
        onPauseOrDispose {}
    }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("알림", style = AppTypography.sectionTitle, color = AppTheme.colors.textPrimary)
            Row(
                modifier = Modifier.weight(1f).padding(horizontal = AppSpacing.xSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!canSchedule) {
                    val message = if (!canDisplay) "알림 권한이 꺼져 있어요." else "정확한 알람 권한이 꺼져 있어요."
                    val linkColor = AppTheme.colors.primaryForeground
                    Text(
                        text = buildAnnotatedString {
                            append(message)
                            append(" ")
                            withLink(LinkAnnotation.Clickable(
                                tag = "notification_settings",
                                styles = TextLinkStyles(style = SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold)),
                                linkInteractionListener = { context.startActivity(permissions.settingsIntent()) }
                            )) { append("알림 설정 열기") }
                        },
                        style = AppTypography.caption,
                        color = AppTheme.colors.textSecondary
                    )
                }
            }
            Switch(
                checked = canSchedule && reminder != null,
                enabled = canSchedule,
                colors = SwitchDefaults.colors(
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = AppTheme.colors.textSecondary,
                    uncheckedBorderColor = Color.Transparent,
                    disabledUncheckedThumbColor = Color.White,
                    disabledUncheckedTrackColor = AppTheme.colors.textSecondary.copy(alpha = 0.55f),
                    disabledUncheckedBorderColor = Color.Transparent
                ),
                onCheckedChange = { enabled ->
                    onChange(if (!enabled) null else if (scheduleTimeMinutes != null) {
                        val minutes = scheduleTimeMinutes - 60
                        ItemReminder(if (minutes < 0) 1 else 0, Math.floorMod(minutes, 1440))
                    } else ItemReminder(defaultDaysBefore, 540))
                }
            )
        }
        if (!canSchedule && reminder != null) {
            TextButton(onClick = { onChange(null) }) { Text("이 항목의 알림 끄기") }
        }
        if (canSchedule && reminder != null) {
            val day = anchor?.minusDays(reminder.daysBefore.toLong())
            val time = LocalTime.ofSecondOfDay(reminder.timeMinutes * 60L)
            val locale = Locale.KOREA
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(AppTheme.colors.inputSurface, RoundedCornerShape(AppRadius.card))
                    .padding(AppSpacing.medium)
            ) {
                ReminderInputRow("알림 시점") {
                    if (day == null || anchor == null) {
                        Text("${dateLabel}을 먼저 선택해 주세요", style = AppTypography.caption, color = AppTheme.colors.textSecondary)
                    } else {
                        TextButton(onClick = {
                            DatePickerDialog(context, { _, year, month, date ->
                                val offset = ChronoUnit.DAYS.between(LocalDate.of(year, month + 1, date), anchor).toInt()
                                onChange(reminder.copy(daysBefore = offset.coerceIn(0, 30)))
                            }, day.year, day.monthValue - 1, day.dayOfMonth).apply {
                                val zone = ZoneId.systemDefault()
                                datePicker.minDate = anchor.minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()
                                datePicker.maxDate = anchor.atStartOfDay(zone).toInstant().toEpochMilli()
                            }.show()
                        }) { Text(day.format(DateTimeFormatter.ofPattern("M월 d일", locale))) }
                    }
                }
                ReminderInputRow("알림 시간") {
                    TextButton(onClick = {
                        TimePickerDialog(context, { _, hour, minute ->
                            onChange(reminder.copy(timeMinutes = hour * 60 + minute))
                        }, time.hour, time.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
                    }) { Text(time.format(DateTimeFormatter.ofPattern("a h:mm", locale))) }
                }
                Row(
                    modifier = Modifier.heightIn(min = 38.dp),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (day == null) {
                        Text(previewHint, style = AppTypography.caption)
                    } else {
                        val dateTime = day.atTime(time)
                        val suffix = if (!dateTime.isAfter(LocalDateTime.now())) " · 지난 시각" else "에 알림"
                        Icon(painterResource(AppIcon.calendar), contentDescription = null, tint = AppTheme.colors.primaryForeground)
                        Text(
                            dateTime.format(DateTimeFormatter.ofPattern("M월 d일 (E) a h:mm", locale)) + suffix,
                            style = AppTypography.caption,
                            color = AppTheme.colors.primaryForeground
                        )
                    }
                }
            }
        }
    }
}

// MARK: - Reminder Input Row | 왼쪽 레이블과 오른쪽 선택값 배치
@Composable
private fun ReminderInputRow(label: String, content: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = AppTypography.caption, color = AppTheme.colors.textSecondary)
        content()
    }
}

// MARK: - Reminder Save Guard | 권한을 다시 확인하고 알림 설정을 보존
@Composable
internal fun rememberReminderSaveGuard(reminder: ItemReminder?): () -> Boolean {
    val context = LocalContext.current
    val permissions = remember(context) { ReminderPermissions(context) }
    var showWarning by remember { mutableStateOf(false) }

    if (showWarning) {
        AlertDialog(
            onDismissRequest = { showWarning = false },
            title = { Text("알림 권한이 필요해요") },
            text = { Text("알림을 포함해 저장하려면 설정에서 권한을 허용해 주세요. 알림 없이 저장하려면 이 항목의 알림을 꺼 주세요.") },
            confirmButton = {
                TextButton(onClick = {
                    showWarning = false
                    context.startActivity(permissions.settingsIntent())
                }) { Text("설정 열기") }
            },
            dismissButton = { TextButton(onClick = { showWarning = false }) { Text("닫기") } }
        )
    }

    return {
        val allowed = reminder == null || permissions.canSchedule()
        if (!allowed) showWarning = true
        allowed
    }
}
