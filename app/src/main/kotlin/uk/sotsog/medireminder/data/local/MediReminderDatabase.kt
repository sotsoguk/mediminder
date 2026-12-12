package uk.sotsog.medireminder.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import uk.sotsog.medireminder.BuildConfig
import uk.sotsog.medireminder.shared.FrequencyType
import uk.sotsog.medireminder.shared.IntakeStatus
import uk.sotsog.medireminder.shared.MedicationForm
import uk.sotsog.medireminder.shared.ReminderType

class MediTypeConverters {
  @TypeConverter fun fromMedicationForm(v: MedicationForm): String = v.name
  @TypeConverter fun toMedicationForm(v: String): MedicationForm =
    runCatching { MedicationForm.valueOf(v) }.getOrDefault(MedicationForm.TABLET)

  @TypeConverter fun fromFrequencyType(v: FrequencyType): String = v.name
  @TypeConverter fun toFrequencyType(v: String): FrequencyType =
    runCatching { FrequencyType.valueOf(v) }.getOrDefault(FrequencyType.DAILY)

  @TypeConverter fun fromReminderType(v: ReminderType): String = v.name
  @TypeConverter fun toReminderType(v: String): ReminderType =
    runCatching { ReminderType.valueOf(v) }.getOrDefault(ReminderType.NOTIFICATION)

  @TypeConverter fun fromIntakeStatus(v: IntakeStatus): String = v.name
  @TypeConverter fun toIntakeStatus(v: String): IntakeStatus =
    runCatching { IntakeStatus.valueOf(v) }.getOrDefault(IntakeStatus.TAKEN)
}

@Database(
  entities = [
    MedicationEntity::class,
    ReminderEntity::class,
    ReminderMedicationCrossRef::class,
    IntakeLogEntity::class
  ],
  version = 1,
  exportSchema = false
)
@TypeConverters(MediTypeConverters::class)
abstract class MediReminderDatabase : RoomDatabase() {
  abstract fun dao(): MediReminderDao

  companion object {
    @Volatile private var INSTANCE: MediReminderDatabase? = null

    fun getInstance(context: Context): MediReminderDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
      }
    }

    private fun buildDatabase(context: Context): MediReminderDatabase {
      lateinit var database: MediReminderDatabase
      database = Room.databaseBuilder(
        context,
        MediReminderDatabase::class.java,
        "medi_reminder.db"
      )
        .addCallback(object : Callback() {
          override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            if (BuildConfig.DEBUG) {
              CoroutineScope(Dispatchers.IO).launch {
                seedInitialData(database.dao())
              }
            }
          }
        })
        .build()
      return database
    }

    private suspend fun seedInitialData(dao: MediReminderDao) {
      val vitD = dao.insertMedication(
        MedicationEntity(
          name = "Vitamin D3",
          dosage = "2000 I.E.",
          form = MedicationForm.CAPSULE,
          frequencyType = FrequencyType.DAILY,
          colorHex = 0xFFFFB74D,
          notes = "Mit dem Frühstück einnehmen",
          stockCount = 48
        )
      )
      val magnesium = dao.insertMedication(
        MedicationEntity(
          name = "Magnesium Citrat",
          dosage = "400 mg",
          form = MedicationForm.TABLET,
          frequencyType = FrequencyType.DAILY,
          colorHex = 0xFF4ECDC4,
          notes = "Abends vor dem Schlafen",
          stockCount = 30
        )
      )
      val omega3 = dao.insertMedication(
        MedicationEntity(
          name = "Omega-3 Forte",
          dosage = "1000 mg",
          form = MedicationForm.CAPSULE,
          frequencyType = FrequencyType.DAILY,
          colorHex = 0xFF7C83FD,
          notes = "Zu einer Mahlzeit",
          stockCount = 60
        )
      )

      val morningReminder = dao.insertReminder(
        ReminderEntity(
          title = "Morgen-Routine",
          hour = 8,
          minute = 0,
          reminderType = ReminderType.NOTIFICATION,
          isEnabled = true
        )
      )
      val eveningReminder = dao.insertReminder(
        ReminderEntity(
          title = "Abend-Einnahme",
          hour = 21,
          minute = 0,
          reminderType = ReminderType.VIBRATION_ONLY,
          isEnabled = true
        )
      )

      dao.replaceReminderMedications(morningReminder, listOf(vitD, omega3))
      dao.replaceReminderMedications(eveningReminder, listOf(magnesium))

      // Seed 10 days of realistic adherence history so statistics & charts shine immediately
      val today = LocalDate.now()
      val zone = ZoneId.systemDefault()
      for (daysAgo in 10 downTo 1) {
        val date = today.minusDays(daysAgo.toLong())
        val dateKey = date.toString()
        val morningTime = date.atTime(8, 5).atZone(zone).toInstant().toEpochMilli()
        val eveningTime = date.atTime(21, 2).atZone(zone).toInstant().toEpochMilli()

        dao.insertIntakeLog(
          IntakeLogEntity(
            medicationId = vitD,
            reminderId = morningReminder,
            dateKey = dateKey,
            scheduledAtMillis = date.atTime(8, 0).atZone(zone).toInstant().toEpochMilli(),
            takenAtMillis = if (daysAgo % 4 == 0) morningTime - 1800_000 else morningTime,
            status = if (daysAgo % 4 == 0) IntakeStatus.TAKEN_EARLY else IntakeStatus.TAKEN,
            dosageTaken = "2000 I.E.",
            source = if (daysAgo % 3 == 0) "WEAR" else "PHONE"
          )
        )
        dao.insertIntakeLog(
          IntakeLogEntity(
            medicationId = omega3,
            reminderId = morningReminder,
            dateKey = dateKey,
            scheduledAtMillis = date.atTime(8, 0).atZone(zone).toInstant().toEpochMilli(),
            takenAtMillis = morningTime,
            status = IntakeStatus.TAKEN,
            dosageTaken = "1000 mg",
            source = "WIDGET"
          )
        )
        if (daysAgo != 6) {
          dao.insertIntakeLog(
            IntakeLogEntity(
              medicationId = magnesium,
              reminderId = eveningReminder,
              dateKey = dateKey,
              scheduledAtMillis = date.atTime(21, 0).atZone(zone).toInstant().toEpochMilli(),
              takenAtMillis = eveningTime,
              status = if (daysAgo == 3) IntakeStatus.TAKEN_LATE else IntakeStatus.TAKEN,
              dosageTaken = "400 mg",
              source = "WEAR"
            )
          )
        }
      }
    }
  }
}
