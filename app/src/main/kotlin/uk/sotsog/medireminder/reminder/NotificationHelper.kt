package uk.sotsog.medireminder.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import uk.sotsog.medireminder.MainActivity
import uk.sotsog.medireminder.R
import uk.sotsog.medireminder.data.local.ReminderWithMedications
import uk.sotsog.medireminder.shared.ReminderType

object NotificationHelper {
  const val CHANNEL_NOTIFICATION = "medi_reminder_standard"
  const val CHANNEL_VIBRATION = "medi_reminder_vibration"
  const val CHANNEL_ALARM = "medi_reminder_alarm"
  const val CHANNEL_SILENT = "medi_reminder_silent"

  fun createChannels(context: Context) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return

    val standard = NotificationChannel(
      CHANNEL_NOTIFICATION,
      "Medikamenten-Erinnerungen",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "Standard-Benachrichtigungen mit Ton und Vibration"
      enableVibration(true)
      vibrationPattern = longArrayOf(0, 250, 150, 250)
    }

    val vibrationOnly = NotificationChannel(
      CHANNEL_VIBRATION,
      "Diskrete Vibration",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "Erinnerungen nur mit Vibration ohne Ton"
      setSound(null, null)
      enableVibration(true)
      vibrationPattern = longArrayOf(0, 300, 150, 300, 150, 300)
    }

    val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
      ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val alarm = NotificationChannel(
      CHANNEL_ALARM,
      "Dringende Alarme",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "Lauter Alarm für wichtige Medikamente"
      setSound(
        alarmSound,
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_ALARM)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()
      )
      enableVibration(true)
      vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
    }

    val silent = NotificationChannel(
      CHANNEL_SILENT,
      "Stille Erinnerungen",
      NotificationManager.IMPORTANCE_LOW
    ).apply {
      description = "Visuelle Erinnerung ohne Ton und Vibration"
      setSound(null, null)
      enableVibration(false)
    }

    nm.createNotificationChannels(listOf(standard, vibrationOnly, alarm, silent))
  }

  fun showReminderNotification(context: Context, rwm: ReminderWithMedications) {
    createChannels(context)
    val reminder = rwm.reminder
    val channelId = when (reminder.reminderType) {
      ReminderType.NOTIFICATION -> CHANNEL_NOTIFICATION
      ReminderType.VIBRATION_ONLY -> CHANNEL_VIBRATION
      ReminderType.ALARM -> CHANNEL_ALARM
      ReminderType.SILENT -> CHANNEL_SILENT
    }

    val medListText = if (rwm.medications.isEmpty()) {
      "Zeit für deine Einnahme"
    } else {
      rwm.medications.joinToString(" · ") { "${it.name} (${it.dosage})" }
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPending = PendingIntent.getActivity(
      context,
      reminder.id.toInt(),
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val takeIntent = Intent(context, ReminderReceiver::class.java).apply {
      action = ReminderReceiver.ACTION_MARK_TAKEN
      putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
    }
    val takePending = PendingIntent.getBroadcast(
      context,
      (reminder.id * 10 + 1).toInt(),
      takeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
      action = ReminderReceiver.ACTION_SNOOZE
      putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
      putExtra(ReminderReceiver.EXTRA_SNOOZE_MINUTES, reminder.snoozeMinutes)
    }
    val snoozePending = PendingIntent.getBroadcast(
      context,
      (reminder.id * 10 + 2).toInt(),
      snoozeIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val skipIntent = Intent(context, ReminderReceiver::class.java).apply {
      action = ReminderReceiver.ACTION_SKIP
      putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
    }
    val skipPending = PendingIntent.getBroadcast(
      context,
      (reminder.id * 10 + 3).toInt(),
      skipIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_stat_mediminder)
      .setContentTitle(reminder.title)
      .setContentText(medListText)
      .setStyle(NotificationCompat.BigTextStyle().bigText(medListText))
      .setContentIntent(openPending)
      .setAutoCancel(true)
      .setCategory(
        if (reminder.reminderType == ReminderType.ALARM) NotificationCompat.CATEGORY_ALARM
        else NotificationCompat.CATEGORY_REMINDER
      )
      .setPriority(
        if (reminder.reminderType == ReminderType.SILENT) NotificationCompat.PRIORITY_LOW
        else NotificationCompat.PRIORITY_HIGH
      )
      .addAction(0, "Eingenommen", takePending)
      .addAction(0, "${reminder.snoozeMinutes} Min. später", snoozePending)
      .addAction(0, "Überspringen", skipPending)

    if (reminder.reminderType == ReminderType.ALARM) {
      builder.setFullScreenIntent(openPending, true)
    }

    runCatching {
      NotificationManagerCompat.from(context).notify(notificationIdFor(reminder.id), builder.build())
    }
  }

  fun cancelNotification(context: Context, reminderId: Long) {
    runCatching {
      NotificationManagerCompat.from(context).cancel(notificationIdFor(reminderId))
    }
  }

  private fun notificationIdFor(reminderId: Long): Int = (2000 + reminderId).toInt()
}
