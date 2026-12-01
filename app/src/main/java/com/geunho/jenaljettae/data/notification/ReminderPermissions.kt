package com.geunho.jenaljettae.data.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.geunho.jenaljettae.data.repository.SystemNotificationPermissionRepository
import com.geunho.jenaljettae.domain.model.NotificationPermissionStatus

// MARK: - Reminder Permissions | 알림 표시와 정확한 알람 예약 가능 여부 확인
class ReminderPermissions(private val context: Context) {
    private val notifications = context.getSystemService(NotificationManager::class.java)

    private val permissionRepository = SystemNotificationPermissionRepository(context)

    private fun appAllowsNotifications() = permissionRepository.authorizationStatus() == NotificationPermissionStatus.AUTHORIZED

    fun ensureChannel() {
        notifications.createNotificationChannel(NotificationChannel(CHANNEL_ID, "제날제때 알림", NotificationManager.IMPORTANCE_HIGH))
    }

    fun canDisplay(): Boolean = appAllowsNotifications() &&
        notifications.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    fun canSchedule(): Boolean = canDisplay() && canScheduleExact()

    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun settingsIntent(): Intent = when {
        !appAllowsNotifications() -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        !canDisplay() -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
        else -> Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
    }

    companion object {
        const val CHANNEL_ID = "item_reminders"
    }
}
