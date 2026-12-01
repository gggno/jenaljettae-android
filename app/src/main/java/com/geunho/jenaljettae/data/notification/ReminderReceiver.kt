package com.geunho.jenaljettae.data.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// MARK: - Reminder Receiver | 예약 시각·재부팅·시각 변경 이벤트 처리
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val fire = if (action == ReminderScheduler.ACTION_FIRE) {
            intent.data?.lastPathSegment?.toLongOrNull() ?: return
        } else null
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.update(
                    context.applicationContext,
                    receivedTime = fire,
                    discardPrevious = action == Intent.ACTION_TIMEZONE_CHANGED || action == Intent.ACTION_TIME_CHANGED
                )
            } finally {
                pending.finish()
            }
        }
    }
}
