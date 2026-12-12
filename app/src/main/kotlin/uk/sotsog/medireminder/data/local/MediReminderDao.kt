package uk.sotsog.medireminder.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MediReminderDao {

  // --- Medications ---
  @Query("SELECT * FROM medications ORDER BY isActive DESC, name ASC")
  fun observeAllMedications(): Flow<List<MedicationEntity>>

  @Query("SELECT * FROM medications WHERE isActive = 1 ORDER BY name ASC")
  suspend fun getActiveMedicationsOnce(): List<MedicationEntity>

  @Query("SELECT * FROM medications WHERE id = :id")
  suspend fun getMedicationById(id: Long): MedicationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMedication(medication: MedicationEntity): Long

  @Update
  suspend fun updateMedication(medication: MedicationEntity)

  @Delete
  suspend fun deleteMedication(medication: MedicationEntity)

  @Query("UPDATE medications SET stockCount = CASE WHEN stockCount > 0 THEN stockCount - 1 ELSE 0 END WHERE id = :medicationId AND stockCount IS NOT NULL")
  suspend fun decrementStock(medicationId: Long)

  // --- Reminders ---
  @Transaction
  @Query("SELECT * FROM reminders ORDER BY hour ASC, minute ASC")
  fun observeRemindersWithMedications(): Flow<List<ReminderWithMedications>>

  @Transaction
  @Query("SELECT * FROM reminders ORDER BY hour ASC, minute ASC")
  suspend fun getRemindersWithMedicationsOnce(): List<ReminderWithMedications>

  @Transaction
  @Query("SELECT * FROM reminders WHERE id = :id")
  suspend fun getReminderWithMedicationsById(id: Long): ReminderWithMedications?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReminder(reminder: ReminderEntity): Long

  @Update
  suspend fun updateReminder(reminder: ReminderEntity)

  @Delete
  suspend fun deleteReminder(reminder: ReminderEntity)

  @Query("UPDATE reminders SET isEnabled = :enabled WHERE id = :reminderId")
  suspend fun setReminderEnabled(reminderId: Long, enabled: Boolean)

  // --- CrossRefs ---
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertCrossRefs(refs: List<ReminderMedicationCrossRef>)

  @Query("DELETE FROM reminder_medication_cross_ref WHERE reminderId = :reminderId")
  suspend fun clearMedicationsForReminder(reminderId: Long)

  @Transaction
  suspend fun replaceReminderMedications(reminderId: Long, medicationIds: List<Long>) {
    clearMedicationsForReminder(reminderId)
    if (medicationIds.isNotEmpty()) {
      insertCrossRefs(medicationIds.distinct().map { ReminderMedicationCrossRef(reminderId, it) })
    }
  }

  // --- Intake Logs ---
  @Query("SELECT * FROM intake_logs WHERE dateKey = :dateKey ORDER BY takenAtMillis DESC")
  fun observeIntakeLogsForDate(dateKey: String): Flow<List<IntakeLogEntity>>

  @Query("SELECT * FROM intake_logs WHERE dateKey = :dateKey")
  suspend fun getIntakeLogsForDateOnce(dateKey: String): List<IntakeLogEntity>

  @Transaction
  @Query("SELECT * FROM intake_logs ORDER BY takenAtMillis DESC LIMIT :limit")
  fun observeRecentIntakeLogs(limit: Int = 100): Flow<List<IntakeLogWithMedication>>

  @Query("SELECT * FROM intake_logs WHERE dateKey >= :fromDateKey ORDER BY dateKey ASC, takenAtMillis ASC")
  fun observeIntakeLogsSince(fromDateKey: String): Flow<List<IntakeLogEntity>>

  @Query("SELECT * FROM intake_logs ORDER BY dateKey ASC, takenAtMillis ASC")
  fun observeAllIntakeLogs(): Flow<List<IntakeLogEntity>>

  @Query("SELECT * FROM intake_logs ORDER BY dateKey ASC, takenAtMillis ASC")
  suspend fun getAllIntakeLogsOnce(): List<IntakeLogEntity>

  @Query("SELECT * FROM intake_logs WHERE medicationId = :medicationId AND dateKey = :dateKey AND (:reminderId IS NULL OR reminderId = :reminderId) LIMIT 1")
  suspend fun findExistingIntake(medicationId: Long, reminderId: Long?, dateKey: String): IntakeLogEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertIntakeLog(log: IntakeLogEntity): Long

  @Query("DELETE FROM intake_logs WHERE id = :logId")
  suspend fun deleteIntakeLog(logId: Long)

  @Query("DELETE FROM intake_logs WHERE medicationId = :medicationId AND dateKey = :dateKey AND (:reminderId IS NULL OR reminderId = :reminderId)")
  suspend fun deleteIntakeForToday(medicationId: Long, reminderId: Long?, dateKey: String)
}
