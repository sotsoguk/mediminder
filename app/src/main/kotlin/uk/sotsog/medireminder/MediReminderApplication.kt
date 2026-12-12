package uk.sotsog.medireminder

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import uk.sotsog.medireminder.data.local.MediReminderDatabase
import uk.sotsog.medireminder.data.preferences.UserPreferencesRepository
import uk.sotsog.medireminder.data.repository.MediRepository
import uk.sotsog.medireminder.reminder.NotificationHelper
import uk.sotsog.medireminder.reminder.ReminderScheduler
import uk.sotsog.medireminder.shared.ReminderType
import uk.sotsog.medireminder.shared.WearReminderAlert
import uk.sotsog.medireminder.wearsync.PhoneWearSyncManager
import uk.sotsog.medireminder.widget.MediGlanceWidget

class MediReminderApplication : Application() {

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: MediReminderDatabase by lazy { MediReminderDatabase.getInstance(this) }
  val repository: MediRepository by lazy { MediRepository(database.dao()) }
  val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
  val scheduler: ReminderScheduler by lazy { ReminderScheduler(this) }
  val wearSyncManager: PhoneWearSyncManager by lazy { PhoneWearSyncManager(this) }

  override fun onCreate() {
    super.onCreate()
    NotificationHelper.createChannels(this)
    appScope.launch {
      syncAllSurfaces()
    }
  }

  /**
   * Updates Home-Screen widgets immediately, then reschedules alarms and
   * pushes Wear OS sync asynchronously so UI & widgets never block on Wear.
   */
  suspend fun syncAllSurfaces() {
    MediGlanceWidget.updateAllWidgets(this)
    syncWearAndAlarmsInBackground()
  }

  fun syncWearAndAlarmsInBackground() {
    appScope.launch {
      val reminders = repository.getRemindersWithMedicationsOnce().map { it.reminder }
      scheduler.scheduleAll(reminders)
      val snapshot = repository.buildWearSyncSnapshot()
      withTimeoutOrNull(2500L) {
        wearSyncManager.pushSnapshot(snapshot)
      }
    }
  }

  suspend fun sendTestWatchAlert(): Boolean {
    val next = repository.getRemindersWithMedicationsOnce().firstOrNull()
    val alert = if (next != null) {
      WearReminderAlert(
        reminderId = next.reminder.id,
        title = next.reminder.title,
        hour = next.reminder.hour,
        minute = next.reminder.minute,
        reminderType = next.reminder.reminderType,
        medicationNames = next.medications.map { "${it.name} (${it.dosage})" }
      )
    } else {
      WearReminderAlert(
        reminderId = 0L,
        title = "MediMinder Test",
        hour = 8,
        minute = 0,
        reminderType = ReminderType.NOTIFICATION,
        medicationNames = listOf("Verbindung zur Uhr aktiv")
      )
    }
    return withTimeoutOrNull(3000L) {
      wearSyncManager.sendReminderAlert(alert)
    } ?: false
  }
}
