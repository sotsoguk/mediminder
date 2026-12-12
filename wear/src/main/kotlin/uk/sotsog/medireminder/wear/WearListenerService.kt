package uk.sotsog.medireminder.wear

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.wear.tiles.TileService
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import uk.sotsog.medireminder.shared.ReminderType
import uk.sotsog.medireminder.shared.WearReminderAlert
import uk.sotsog.medireminder.shared.WearSyncPaths

class WearListenerService : WearableListenerService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val json = Json { ignoreUnknownKeys = true }

  override fun onDataChanged(dataEvents: DataEventBuffer) {
    val store = WearSnapshotStore(applicationContext)
    for (event in dataEvents) {
      if (event.type == DataEvent.TYPE_CHANGED &&
        event.dataItem.uri.path == WearSyncPaths.DATA_SNAPSHOT_PATH
      ) {
        val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
        val snapshotJson = dataMap.getString(WearSyncPaths.KEY_SNAPSHOT_JSON) ?: continue
        scope.launch {
          store.saveSnapshotJson(snapshotJson)
          runCatching {
            TileService.getUpdater(applicationContext)
              .requestUpdate(MediWearTileService::class.java)
          }
        }
      }
    }
  }

  override fun onMessageReceived(messageEvent: MessageEvent) {
    if (messageEvent.path == WearSyncPaths.MSG_TRIGGER_REMINDER) {
      val raw = messageEvent.data.toString(Charsets.UTF_8)
      val alert = runCatching { json.decodeFromString<WearReminderAlert>(raw) }.getOrNull() ?: return
      WearNotificationHelper.showAlert(applicationContext, alert)
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    scope.cancel()
  }
}

object WearNotificationHelper {
  private const val CHANNEL_STANDARD = "wear_medi_standard_v2"
  private const val CHANNEL_ALARM = "wear_medi_alarm_v2"
  private const val CHANNEL_SILENT = "wear_medi_silent_v2"

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  private fun ensureChannels(context: Context) {
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    val std = NotificationChannel(
      CHANNEL_STANDARD,
      "Medikamenten-Erinnerung",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "Erinnerungen mit Vibration"
      enableVibration(true)
      vibrationPattern = longArrayOf(0, 250, 120, 250)
    }
    val alarm = NotificationChannel(
      CHANNEL_ALARM,
      "Dringender Alarm",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "Dringende Erinnerungen mit starker Vibration"
      enableVibration(true)
      vibrationPattern = longArrayOf(0, 450, 150, 450, 150, 450)
    }
    val silent = NotificationChannel(
      CHANNEL_SILENT,
      "Stille Erinnerung",
      NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
      description = "Visuelle Erinnerung ohne Vibration"
      enableVibration(false)
      setSound(null, null)
    }
    nm.createNotificationChannels(listOf(std, alarm, silent))
  }

  fun showAlert(context: Context, alert: WearReminderAlert) {
    ensureChannels(context)

    // Trigger direct haptic feedback on the watch (unless SILENT)
    if (alert.reminderType != ReminderType.SILENT) {
      vibrateWatch(context, isAlarm = alert.reminderType == ReminderType.ALARM)
    }

    if (!hasNotificationPermission(context)) {
      return
    }

    val channelId = when (alert.reminderType) {
      ReminderType.ALARM -> CHANNEL_ALARM
      ReminderType.SILENT -> CHANNEL_SILENT
      else -> CHANNEL_STANDARD
    }

    val notificationId = if (alert.reminderId > 0) (3000 + alert.reminderId).toInt() else 3999

    val openIntent = Intent(context, WearMainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPending = PendingIntent.getActivity(
      context,
      notificationId,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val text = alert.medicationNames.joinToString(" · ").ifEmpty { "Zeit für deine Einnahme" }

    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_stat_mediminder)
      .setContentTitle(alert.title)
      .setContentText(text)
      .setStyle(NotificationCompat.BigTextStyle().bigText(text))
      .setContentIntent(openPending)
      .setAutoCancel(true)
      .setCategory(
        if (alert.reminderType == ReminderType.ALARM) NotificationCompat.CATEGORY_ALARM
        else NotificationCompat.CATEGORY_REMINDER
      )
      .setPriority(
        if (alert.reminderType == ReminderType.SILENT) NotificationCompat.PRIORITY_DEFAULT
        else NotificationCompat.PRIORITY_MAX
      )

    if (alert.reminderId > 0) {
      val takeIntent = Intent(context, WearReminderActionReceiver::class.java).apply {
        action = WearReminderActionReceiver.ACTION_TAKE
        putExtra(WearReminderActionReceiver.EXTRA_REMINDER_ID, alert.reminderId)
      }
      val takePending = PendingIntent.getBroadcast(
        context,
        (alert.reminderId * 10 + 1).toInt(),
        takeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      val snoozeIntent = Intent(context, WearReminderActionReceiver::class.java).apply {
        action = WearReminderActionReceiver.ACTION_SNOOZE
        putExtra(WearReminderActionReceiver.EXTRA_REMINDER_ID, alert.reminderId)
      }
      val snoozePending = PendingIntent.getBroadcast(
        context,
        (alert.reminderId * 10 + 2).toInt(),
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      builder
        .addAction(0, "Eingenommen", takePending)
        .addAction(0, "15 Min.", snoozePending)
    }

    runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }
  }

  private fun vibrateWatch(context: Context, isAlarm: Boolean) {
    runCatching {
      val pattern = if (isAlarm) {
        longArrayOf(0, 400, 150, 400, 150, 400)
      } else {
        longArrayOf(0, 220, 120, 220)
      }
      val effect = VibrationEffect.createWaveform(pattern, -1)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(VibratorManager::class.java)
        vm?.defaultVibrator?.vibrate(effect)
      } else {
        @Suppress("DEPRECATION")
        val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        vib?.vibrate(effect)
      }
    }
  }

  fun cancel(context: Context, reminderId: Long) {
    runCatching {
      NotificationManagerCompat.from(context).cancel((3000 + reminderId).toInt())
    }
  }
}

class WearReminderActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
    if (reminderId <= 0) return
    val pending = goAsync()
    val client = WearPhoneClient(context.applicationContext)
    CoroutineScope(Dispatchers.IO).launch {
      try {
        when (intent.action) {
          ACTION_TAKE -> {
            client.confirmReminderIntake(reminderId)
            WearNotificationHelper.cancel(context, reminderId)
          }
          ACTION_SNOOZE -> {
            client.snoozeReminder(reminderId, 15)
            WearNotificationHelper.cancel(context, reminderId)
          }
        }
        runCatching {
          TileService.getUpdater(context.applicationContext)
            .requestUpdate(MediWearTileService::class.java)
        }
      } finally {
        pending.finish()
      }
    }
  }

  companion object {
    const val ACTION_TAKE = "uk.sotsog.medireminder.wear.ACTION_TAKE"
    const val ACTION_SNOOZE = "uk.sotsog.medireminder.wear.ACTION_SNOOZE"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
  }
}
