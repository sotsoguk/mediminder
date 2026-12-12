package uk.sotsog.medireminder.shared

import kotlinx.serialization.Serializable

@Serializable
enum class ReminderType(val labelDe: String, val subtitleDe: String) {
  NOTIFICATION("Benachrichtigung", "Standard-Ton & Vibration"),
  VIBRATION_ONLY("Nur Vibration", "Diskret ohne Ton"),
  ALARM("Alarm (Dringend)", "Vollbild-Alarm & Weckton"),
  SILENT("Still", "Nur visuelle Anzeige")
}

@Serializable
enum class MedicationForm(val labelDe: String, val unitDe: String) {
  TABLET("Tablette", "Stk."),
  CAPSULE("Kapsel", "Stk."),
  DROPS("Tropfen", "Tropfen"),
  SPRAY("Spray", "Sprühstöße"),
  INJECTION("Injektion", "ml"),
  POWDER("Pulver", "Beutel"),
  OTHER("Sonstiges", "Einheit")
}

@Serializable
enum class FrequencyType(val labelDe: String) {
  DAILY("Täglich"),
  TWICE_DAILY("2× täglich"),
  THREE_TIMES_DAILY("3× täglich"),
  SPECIFIC_DAYS("Bestimmte Wochentage"),
  EVERY_X_DAYS("Alle X Tage"),
  AS_NEEDED("Bei Bedarf")
}

@Serializable
enum class IntakeStatus(val labelDe: String) {
  TAKEN("Pünktlich"),
  TAKEN_EARLY("Früher eingenommen"),
  TAKEN_LATE("Verspätet"),
  SKIPPED("Übersprungen")
}

object WearSyncPaths {
  const val DATA_SNAPSHOT_PATH = "/medireminder/snapshot"
  const val KEY_SNAPSHOT_JSON = "snapshot_json"
  const val KEY_TIMESTAMP = "timestamp"

  const val MSG_CONFIRM_INTAKE = "/medireminder/confirm_intake"
  const val MSG_SNOOZE_REMINDER = "/medireminder/snooze"
  const val MSG_TRIGGER_REMINDER = "/medireminder/trigger_reminder"
  const val MSG_REQUEST_SYNC = "/medireminder/request_sync"
}

@Serializable
data class WearMedicationSummary(
  val id: Long,
  val name: String,
  val dosage: String,
  val form: MedicationForm,
  val colorHex: Long,
  val takenToday: Boolean = false
)

@Serializable
data class WearReminderItem(
  val reminderId: Long,
  val title: String,
  val hour: Int,
  val minute: Int,
  val reminderType: ReminderType,
  val medications: List<WearMedicationSummary>,
  val allTakenToday: Boolean,
  val scheduledEpochMillisToday: Long
)

@Serializable
data class WearSyncSnapshot(
  val generatedAtMillis: Long,
  val todayAdherencePercent: Int,
  val currentStreakDays: Int,
  val reminders: List<WearReminderItem>,
  val standaloneMedications: List<WearMedicationSummary> = emptyList()
)

@Serializable
data class WearIntakeAction(
  val reminderId: Long? = null,
  val medicationId: Long? = null, // null => confirm all medications in reminderId
  val takenAtMillis: Long = System.currentTimeMillis(),
  val isEarly: Boolean = false,
  val skipped: Boolean = false
)

@Serializable
data class WearSnoozeAction(
  val reminderId: Long,
  val snoozeMinutes: Int = 15
)

@Serializable
data class WearReminderAlert(
  val reminderId: Long,
  val title: String,
  val hour: Int,
  val minute: Int,
  val reminderType: ReminderType,
  val medicationNames: List<String>
)
