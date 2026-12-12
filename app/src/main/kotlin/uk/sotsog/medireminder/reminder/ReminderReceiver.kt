package uk.sotsog.medireminder.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import uk.sotsog.medireminder.MediReminderApplication
import uk.sotsog.medireminder.shared.WearReminderAlert

class ReminderReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val app = context.applicationContext as? MediReminderApplication ?: return
    val pendingResult = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        when (intent.action) {
          Intent.ACTION_BOOT_COMPLETED,
          Intent.ACTION_MY_PACKAGE_REPLACED,
          Intent.ACTION_TIME_CHANGED,
          Intent.ACTION_TIMEZONE_CHANGED -> {
            val reminders = app.repository.getRemindersWithMedicationsOnce().map { it.reminder }
            app.scheduler.scheduleAll(reminders)
          }

          ACTION_TRIGGER_REMINDER -> {
            val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
            if (reminderId > 0) {
              val rwm = app.repository.getReminderById(reminderId)
              if (rwm != null && rwm.reminder.isEnabled) {
                NotificationHelper.showReminderNotification(context, rwm)
                // Forward live alert to Wear OS companion watch
                app.wearSyncManager.sendReminderAlert(
                  WearReminderAlert(
                    reminderId = rwm.reminder.id,
                    title = rwm.reminder.title,
                    hour = rwm.reminder.hour,
                    minute = rwm.reminder.minute,
                    reminderType = rwm.reminder.reminderType,
                    medicationNames = rwm.medications.map { "${it.name} (${it.dosage})" }
                  )
                )
                // Schedule next recurrence
                app.scheduler.scheduleNextOccurrence(rwm.reminder)
              }
            }
          }

          ACTION_MARK_TAKEN -> {
            val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
            if (reminderId > 0) {
              app.repository.confirmReminderIntake(
                reminderId = reminderId,
                source = "NOTIFICATION"
              )
              NotificationHelper.cancelNotification(context, reminderId)
              app.syncAllSurfaces()
            }
          }

          ACTION_SNOOZE -> {
            val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
            val minutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 15)
            if (reminderId > 0) {
              NotificationHelper.cancelNotification(context, reminderId)
              app.scheduler.scheduleSnooze(reminderId, minutes)
            }
          }

          ACTION_SKIP -> {
            val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
            if (reminderId > 0) {
              app.repository.confirmReminderIntake(
                reminderId = reminderId,
                skipped = true,
                source = "NOTIFICATION"
              )
              NotificationHelper.cancelNotification(context, reminderId)
              app.syncAllSurfaces()
            }
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_TRIGGER_REMINDER = "uk.sotsog.medireminder.ACTION_TRIGGER_REMINDER"
    const val ACTION_MARK_TAKEN = "uk.sotsog.medireminder.ACTION_MARK_TAKEN"
    const val ACTION_SNOOZE = "uk.sotsog.medireminder.ACTION_SNOOZE"
    const val ACTION_SKIP = "uk.sotsog.medireminder.ACTION_SKIP"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
  }
}
