package com.geunho.jenaljettae.domain.usecase

import com.geunho.jenaljettae.domain.model.ItemReminder
import com.geunho.jenaljettae.domain.model.ManagedItem
import com.geunho.jenaljettae.domain.model.ManagedItemType
import com.geunho.jenaljettae.domain.model.SubscriptionCycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// MARK: - Reminder Dates | 저장한 기준일과 시각에서 다음 발송 시각 계산
object ReminderDatesUseCase {
    fun next(item: ManagedItem, after: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): Instant? {
        val reminder = item.reminder ?: return null
        if (item.type == ManagedItemType.SUBSCRIPTION) {
            return subscriptionOccurrence(item.startDate, item.subscriptionCycle, reminder, after, zone)?.second
        }

        val anchor = when (item.type) {
            ManagedItemType.COUPON, ManagedItemType.PASS -> item.endDate ?: return null
            else -> item.startDate
        }
        val fire = fireAt(anchor, reminder, zone)
        val startMinute = item.scheduleTimeMinutes
        if (item.type == ManagedItemType.SCHEDULE && startMinute != null) {
            val start = anchor.atStartOfDay().plusMinutes(startMinute.toLong()).atZone(zone).toInstant()
            if (!fire.isBefore(start)) return null
        }
        return fire.takeIf { it.isAfter(after) }
    }

    internal fun subscriptionOccurrence(start: LocalDate, cycle: SubscriptionCycle?, reminder: ItemReminder, after: Instant, zone: ZoneId): Pair<LocalDate, Instant>? {
        val firstDay = after.atZone(zone).toLocalDate().plusDays(reminder.daysBefore.toLong())
        return cycle?.upcomingBillingDates(start, count = 2, referenceDate = firstDay)
            ?.firstNotNullOfOrNull { date ->
                val fire = fireAt(date, reminder, zone)
                if (fire.isAfter(after)) date to fire else null
            }
    }

    private fun fireAt(anchor: LocalDate, reminder: ItemReminder, zone: ZoneId): Instant =
        anchor.minusDays(reminder.daysBefore.toLong()).atStartOfDay()
            .plusMinutes(reminder.timeMinutes.toLong()).atZone(zone).toInstant()
}

fun subscriptionReminderAnchor(start: LocalDate?, cycle: SubscriptionCycle, reminder: ItemReminder?): LocalDate? =
    start?.let {
        if (reminder == null) cycle.upcomingBillingDates(it, count = 1).firstOrNull()
        else ReminderDatesUseCase.subscriptionOccurrence(it, cycle, reminder, Instant.now(), ZoneId.systemDefault())?.first
    }
