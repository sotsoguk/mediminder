package uk.sotsog.medireminder.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import uk.sotsog.medireminder.data.local.ReminderEntity
import uk.sotsog.medireminder.data.repository.MediRepository

class ReminderScheduler(private val context: Context) {

  private val alarmManager = context.getSystemService(AlarmManager::class.java)

  fun scheduleAll(reminders: List<ReminderEntity>) {
    reminders.forEach { reminder ->
      if (reminder.isEnabled) {
        scheduleNextOccurrence(reminder)
      } else {
        cancel(reminder.id)
      }
    }
  }

  fun scheduleNextOccurrence(reminder: ReminderEntity) {
    if (!reminder.isEnabled) {
      cancel(reminder.id)
      return
    }
    val nextTriggerMillis = computeNextTriggerMillis(reminder) ?: return
    scheduleExact(reminder.id, nextTriggerMillis)
  }

  fun scheduleSnooze(reminderId: Long, snoozeMinutes: Int) {
    val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
    scheduleExact(reminderId, triggerAt)
  }

  fun cancel(reminderId: Long) {
    alarmManager?.cancel(pendingIntentFor(reminderId))
  }

  private fun scheduleExact(reminderId: Long, triggerAtMillis: Long) {
    val am = alarmManager ?: return
    val pi = pendingIntentFor(reminderId)
    val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      am.canScheduleExactAlarms()
    } else {
      true
    }
    if (canExact) {
      am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    } else {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }
  }

  private fun pendingIntentFor(reminderId: Long): PendingIntent {
    val intent = Intent(context, ReminderReceiver::class.java).apply {
      action = ReminderReceiver.ACTION_TRIGGER_REMINDER
      putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
    }
    return PendingIntent.getBroadcast(
      context,
      reminderId.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  private fun computeNextTriggerMillis(reminder: ReminderEntity): Long? {
    val zone = ZoneId.systemDefault()
    val now = ZonedDateTime.now(zone)
    val targetTime = LocalTime.of(reminder.hour.coerceIn(0, 23), reminder.minute.coerceIn(0, 59))

    for (dayOffset in 0..7) {
      val date = LocalDate.now(zone).plusDays(dayOffset.toLong())
      val bit = MediRepository.dayOfWeekBit(date.dayOfWeek)
      if ((reminder.daysOfWeekMask and bit) == 0) continue

      val candidate = date.atTime(targetTime).atZone(zone)
      if (candidate.isAfter(now.plusSeconds(5))) {
        return candidate.toInstant().toEpochMilli()
      }
    }
    return null
  }
}
