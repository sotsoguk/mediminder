package uk.sotsog.medireminder.wearsync

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import uk.sotsog.medireminder.MediReminderApplication
import uk.sotsog.medireminder.reminder.NotificationHelper
import uk.sotsog.medireminder.shared.WearIntakeAction
import uk.sotsog.medireminder.shared.WearSnoozeAction
import uk.sotsog.medireminder.shared.WearSyncPaths

class PhoneWearListenerService : WearableListenerService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val json = Json { ignoreUnknownKeys = true }

  override fun onMessageReceived(messageEvent: MessageEvent) {
    val app = applicationContext as? MediReminderApplication ?: return

    serviceScope.launch {
      when (messageEvent.path) {
        WearSyncPaths.MSG_CONFIRM_INTAKE -> {
          val payload = messageEvent.data.toString(Charsets.UTF_8)
          val action = runCatching { json.decodeFromString<WearIntakeAction>(payload) }.getOrNull()
            ?: return@launch

          if (action.medicationId != null) {
            app.repository.confirmMedicationIntake(
              medicationId = action.medicationId!!,
              reminderId = action.reminderId,
              takenAtMillis = action.takenAtMillis,
              forceEarly = action.isEarly,
              skipped = action.skipped,
              source = "WEAR"
            )
          } else if (action.reminderId != null) {
            app.repository.confirmReminderIntake(
              reminderId = action.reminderId!!,
              takenAtMillis = action.takenAtMillis,
              forceEarly = action.isEarly,
              skipped = action.skipped,
              source = "WEAR"
            )
            NotificationHelper.cancelNotification(applicationContext, action.reminderId!!)
          }
          app.syncAllSurfaces()
        }

        WearSyncPaths.MSG_SNOOZE_REMINDER -> {
          val payload = messageEvent.data.toString(Charsets.UTF_8)
          val snooze = runCatching { json.decodeFromString<WearSnoozeAction>(payload) }.getOrNull()
            ?: return@launch
          NotificationHelper.cancelNotification(applicationContext, snooze.reminderId)
          app.scheduler.scheduleSnooze(snooze.reminderId, snooze.snoozeMinutes)
        }

        WearSyncPaths.MSG_REQUEST_SYNC -> {
          app.syncAllSurfaces()
        }
      }
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    serviceScope.cancel()
  }
}
