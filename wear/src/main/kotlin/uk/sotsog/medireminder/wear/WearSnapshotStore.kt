package uk.sotsog.medireminder.wear

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import uk.sotsog.medireminder.shared.WearSyncSnapshot

private val Context.wearDataStore: DataStore<Preferences> by preferencesDataStore(name = "medi_wear_cache")

class WearSnapshotStore(private val context: Context) {
  private val json = Json { ignoreUnknownKeys = true }
  private val keySnapshot = stringPreferencesKey("cached_snapshot_json")

  val snapshotFlow: Flow<WearSyncSnapshot?> = context.wearDataStore.data.map { prefs ->
    prefs[keySnapshot]?.let { raw ->
      runCatching { json.decodeFromString<WearSyncSnapshot>(raw) }.getOrNull()
    }
  }

  suspend fun getSnapshotOnce(): WearSyncSnapshot? = snapshotFlow.firstOrNull()

  suspend fun saveSnapshotJson(rawJson: String) {
    context.wearDataStore.edit { it[keySnapshot] = rawJson }
  }

  suspend fun saveSnapshot(snapshot: WearSyncSnapshot) {
    saveSnapshotJson(json.encodeToString(snapshot))
  }

  suspend fun markReminderTakenOptimistically(reminderId: Long) {
    val current = getSnapshotOnce() ?: return
    val updatedReminders = current.reminders.map { item ->
      if (item.reminderId == reminderId) {
        item.copy(
          allTakenToday = true,
          medications = item.medications.map { it.copy(takenToday = true) }
        )
      } else {
        item
      }
    }
    val totalSlots = updatedReminders.sumOf { it.medications.size }
    val takenSlots = updatedReminders.sumOf { r -> r.medications.count { it.takenToday } }
    val pct = if (totalSlots > 0) (takenSlots * 100 / totalSlots) else 100

    saveSnapshot(
      current.copy(
        generatedAtMillis = System.currentTimeMillis(),
        todayAdherencePercent = pct,
        reminders = updatedReminders
      )
    )
  }

  suspend fun markMedicationTakenOptimistically(medicationId: Long, reminderId: Long?) {
    val current = getSnapshotOnce() ?: return
    val updatedReminders = current.reminders.map { item ->
      if (reminderId == null || item.reminderId == reminderId) {
        val meds = item.medications.map { m ->
          if (m.id == medicationId) m.copy(takenToday = true) else m
        }
        item.copy(medications = meds, allTakenToday = meds.isNotEmpty() && meds.all { it.takenToday })
      } else {
        item
      }
    }
    val updatedStandalone = current.standaloneMedications.map { m ->
      if (m.id == medicationId) m.copy(takenToday = true) else m
    }
    saveSnapshot(
      current.copy(
        generatedAtMillis = System.currentTimeMillis(),
        reminders = updatedReminders,
        standaloneMedications = updatedStandalone
      )
    )
  }
}
