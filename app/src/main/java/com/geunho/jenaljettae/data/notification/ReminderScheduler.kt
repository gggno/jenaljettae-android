package com.geunho.jenaljettae.data.notification

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import com.geunho.jenaljettae.MainActivity
import com.geunho.jenaljettae.R
import com.geunho.jenaljettae.data.local.AppDatabase
import com.geunho.jenaljettae.data.repository.RoomManagedItemRepository
import com.geunho.jenaljettae.data.repository.DataStoreNotificationSettingsRepository
import com.geunho.jenaljettae.domain.model.ManagedItem
import com.geunho.jenaljettae.domain.model.ManagedItemType
import com.geunho.jenaljettae.domain.usecase.ReminderDatesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

// MARK: - Reminder Scheduler | 가장 가까운 발송 시각 하나를 예약하고 수신 후 다음 예약 연결
object ReminderScheduler {
    const val EXTRA_ITEM_IDS = "com.geunho.jenaljettae.REMINDER_ITEM_IDS"
    const val ACTION_FIRE = "com.geunho.jenaljettae.FIRE_REMINDER"
    private const val TAG = "JNT_REMINDER"
    private const val KEY_NEXT = "next_fire"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    fun refresh(context: Context) {
        val app = context.applicationContext
        scope.launch { update(app) }
    }

    suspend fun update(context: Context, receivedTime: Long? = null, discardPrevious: Boolean = false) {
        try {
            mutex.withLock { reconcile(context, receivedTime, discardPrevious) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "알림 예약을 갱신하지 못했어요.", error)
        }
    }

    // MARK: - Global Settings | 전체 알림 변경과 예약 갱신을 한 큐에서 처리
    suspend fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        val app = context.applicationContext
        withContext(Dispatchers.IO + NonCancellable) {
            mutex.withLock {
                DataStoreNotificationSettingsRepository(app).setEnabled(enabled)
                reconcile(app, receivedTime = null, discardPrevious = true)
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private suspend fun reconcile(context: Context, receivedTime: Long?, discardPrevious: Boolean) {
        val state = context.getSharedPreferences("reminder_scheduler", Context.MODE_PRIVATE)
        val previous = state.getLong(KEY_NEXT, 0L)
        if (receivedTime != null && receivedTime != previous) return

        val permissions = ReminderPermissions(context)
        permissions.ensureChannel()
        val alarms = context.getSystemService(AlarmManager::class.java)

        val enabled = DataStoreNotificationSettingsRepository(context).isEnabled.first()
        if (!enabled || !permissions.canSchedule()) {
            if (previous != 0L) alarms.cancel(alarmIntent(context, previous))
            check(state.edit().remove(KEY_NEXT).commit()) { "알림 예약 상태 초기화 실패" }
            return
        }

        val database = AppDatabase.getInstance(context)
        val items = RoomManagedItemRepository(database.managedItemDao()).fetchItems()
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val due = previous.takeIf { !discardPrevious && it != 0L && it <= now.toEpochMilli() }
        val next = items.mapNotNull { ReminderDatesUseCase.next(it, now, zone) }.minOrNull()?.toEpochMilli()

        // MARK: - Reconcile | 새 예약을 등록한 뒤 이전 시각을 취소
        if (next != null) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, alarmIntent(context, next))
        check(state.edit().putLong(KEY_NEXT, next ?: 0L).commit()) { "다음 알림 시각 저장 실패" }
        if (previous != 0L && previous != next) alarms.cancel(alarmIntent(context, previous))

        if (due != null) {
            val cutoff = Instant.ofEpochMilli(due).minusMillis(1)
            val matching = items.filter { ReminderDatesUseCase.next(it, cutoff, zone)?.toEpochMilli() == due }
            if (matching.isNotEmpty()) show(context, due, matching)
        }
    }

    private fun alarmIntent(context: Context, time: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE)
            .setData(Uri.parse("jenaljettae://reminder/$time"))
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun show(context: Context, time: Long, items: List<ManagedItem>) {
        val item = items.first()
        val (title, body) = if (items.size > 1) {
            val shown = items.take(3).joinToString(" · ") { it.title }
            val suffix = if (items.size > 3) " 외 ${items.size - 3}개" else ""
            "제날제때 알림" to "오늘 확인할 항목이 ${items.size}개 있어요.\n$shown$suffix"
        } else when (item.type) {
            ManagedItemType.COUPON -> "쿠폰 만료 알림" to "${item.title} 쿠폰의 만료일이 다가오고 있어요."
            ManagedItemType.PASS -> "이용권 종료 알림" to "${item.title} 이용권의 종료일이 다가오고 있어요."
            ManagedItemType.SUBSCRIPTION -> "정기 구독 결제 알림" to "${item.title} 구독의 다음 결제일을 확인해 주세요."
            ManagedItemType.SCHEDULE -> "일정 알림" to "${item.title} 일정이 다가오고 있어요."
        }
        val open = Intent(context, MainActivity::class.java)
            .setData(Uri.parse("jenaljettae://notification/$time"))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putStringArrayListExtra(EXTRA_ITEM_IDS, ArrayList(items.map { it.id }))
        val tap = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, ReminderPermissions.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_jnt_bell)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify("reminder:$time", 1, notification)
    }
}
