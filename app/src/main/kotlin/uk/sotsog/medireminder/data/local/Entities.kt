package uk.sotsog.medireminder.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import uk.sotsog.medireminder.shared.FrequencyType
import uk.sotsog.medireminder.shared.IntakeStatus
import uk.sotsog.medireminder.shared.MedicationForm
import uk.sotsog.medireminder.shared.ReminderType

@Entity(tableName = "medications")
data class MedicationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val dosage: String,
  val form: MedicationForm = MedicationForm.TABLET,
  val frequencyType: FrequencyType = FrequencyType.DAILY,
  val intervalDays: Int = 1,
  val daysOfWeekMask: Int = 0b1111111, // Bit 0 = Mon .. Bit 6 = Sun
  val colorHex: Long = 0xFF4ECDC4,
  val notes: String = "",
  val stockCount: Int? = null,
  val isActive: Boolean = true,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val hour: Int,
  val minute: Int,
  val daysOfWeekMask: Int = 0b1111111, // Bit 0 = Mon .. Bit 6 = Sun
  val reminderType: ReminderType = ReminderType.NOTIFICATION,
  val isEnabled: Boolean = true,
  val snoozeMinutes: Int = 15,
  val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "reminder_medication_cross_ref",
  primaryKeys = ["reminderId", "medicationId"],
  foreignKeys = [
    ForeignKey(
      entity = ReminderEntity::class,
      parentColumns = ["id"],
      childColumns = ["reminderId"],
      onDelete = ForeignKey.CASCADE
    ),
    ForeignKey(
      entity = MedicationEntity::class,
      parentColumns = ["id"],
      childColumns = ["medicationId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("reminderId"), Index("medicationId")]
)
data class ReminderMedicationCrossRef(
  val reminderId: Long,
  val medicationId: Long
)

@Entity(
  tableName = "intake_logs",
  foreignKeys = [
    ForeignKey(
      entity = MedicationEntity::class,
      parentColumns = ["id"],
      childColumns = ["medicationId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("medicationId"), Index("reminderId"), Index("dateKey")]
)
data class IntakeLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val medicationId: Long,
  val reminderId: Long? = null,
  val dateKey: String, // YYYY-MM-DD in local timezone
  val scheduledAtMillis: Long? = null,
  val takenAtMillis: Long = System.currentTimeMillis(),
  val status: IntakeStatus = IntakeStatus.TAKEN,
  val dosageTaken: String = "",
  val source: String = "PHONE" // PHONE, WIDGET, NOTIFICATION, WEAR
)

data class ReminderWithMedications(
  @Embedded val reminder: ReminderEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "id",
    associateBy = Junction(
      value = ReminderMedicationCrossRef::class,
      parentColumn = "reminderId",
      entityColumn = "medicationId"
    )
  )
  val medications: List<MedicationEntity>
)

data class IntakeLogWithMedication(
  @Embedded val log: IntakeLogEntity,
  @Relation(
    parentColumn = "medicationId",
    entityColumn = "id"
  )
  val medication: MedicationEntity?
)
