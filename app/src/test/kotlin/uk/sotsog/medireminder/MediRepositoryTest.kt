package uk.sotsog.medireminder

import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.sotsog.medireminder.data.local.IntakeLogEntity
import uk.sotsog.medireminder.data.local.IntakeLogWithMedication
import uk.sotsog.medireminder.data.local.MediReminderDao
import uk.sotsog.medireminder.data.local.MedicationEntity
import uk.sotsog.medireminder.data.local.ReminderEntity
import uk.sotsog.medireminder.data.local.ReminderMedicationCrossRef
import uk.sotsog.medireminder.data.local.ReminderWithMedications
import uk.sotsog.medireminder.data.repository.MediRepository
import uk.sotsog.medireminder.data.repository.StatsRange
import uk.sotsog.medireminder.shared.IntakeStatus
import uk.sotsog.medireminder.shared.ReminderType

class MediRepositoryTest {

  @Test
  fun earlyIntakeAndWearSnapshotWorkCorrectly() = runTest {
    val fakeDao = FakeMediReminderDao()
    val repo = MediRepository(fakeDao)

    val medId = repo.saveMedication(
      MedicationEntity(name = "Magnesium", dosage = "400 mg", stockCount = 10)
    )
    val remId = repo.saveReminder(
      ReminderEntity(
        title = "Abends",
        hour = 22,
        minute = 0,
        reminderType = ReminderType.VIBRATION_ONLY
      ),
      listOf(medId)
    )

    // Confirm early intake (from Watch)
    repo.confirmReminderIntake(
      reminderId = remId,
      forceEarly = true,
      source = "WEAR"
    )

    val todayLogs = repo.observeTodayLogs().first()
    assertEquals(1, todayLogs.size)
    assertEquals(IntakeStatus.TAKEN_EARLY, todayLogs.first().status)
    assertEquals("WEAR", todayLogs.first().source)

    // Stock decremented from 10 -> 9
    assertEquals(9, fakeDao.getMedicationById(medId)?.stockCount)

    // Wear sync snapshot reflects completion
    val snapshot = repo.buildWearSyncSnapshot()
    assertEquals(1, snapshot.reminders.size)
    assertTrue(snapshot.reminders.first().allTakenToday)
    assertEquals(100, snapshot.todayAdherencePercent)

    // Statistics reflect streak & early intake count
    val stats = repo.observeStatistics(StatsRange.WEEK).first()
    assertEquals(1, stats.totalTaken)
    assertEquals(1, stats.totalEarly)
    assertEquals(1, stats.currentStreakDays)
  }

  @Test
  fun dayOfWeekBitMapsAllSevenDaysUniquely() {
    val allBits = DayOfWeek.entries.fold(0) { acc, d -> acc or MediRepository.dayOfWeekBit(d) }
    assertEquals(0b1111111, allBits)
  }
}

private class FakeMediReminderDao : MediReminderDao {
  private var nextMedId = 1L
  private var nextRemId = 1L
  private var nextLogId = 1L

  private val meds = MutableStateFlow<List<MedicationEntity>>(emptyList())
  private val rems = MutableStateFlow<List<ReminderEntity>>(emptyList())
  private val refs = MutableStateFlow<List<ReminderMedicationCrossRef>>(emptyList())
  private val logs = MutableStateFlow<List<IntakeLogEntity>>(emptyList())

  override fun observeAllMedications(): Flow<List<MedicationEntity>> = meds
  override suspend fun getActiveMedicationsOnce(): List<MedicationEntity> = meds.value.filter { it.isActive }
  override suspend fun getMedicationById(id: Long): MedicationEntity? = meds.value.find { it.id == id }

  override suspend fun insertMedication(medication: MedicationEntity): Long {
    val id = if (medication.id == 0L) nextMedId++ else medication.id
    val saved = medication.copy(id = id)
    meds.value = meds.value.filterNot { it.id == id } + saved
    return id
  }

  override suspend fun updateMedication(medication: MedicationEntity) {
    meds.value = meds.value.map { if (it.id == medication.id) medication else it }
  }

  override suspend fun deleteMedication(medication: MedicationEntity) {
    meds.value = meds.value.filterNot { it.id == medication.id }
  }

  override suspend fun decrementStock(medicationId: Long) {
    meds.value = meds.value.map { m ->
      if (m.id == medicationId && m.stockCount != null) m.copy(stockCount = (m.stockCount - 1).coerceAtLeast(0)) else m
    }
  }

  private fun buildRwm(): List<ReminderWithMedications> = rems.value.map { r ->
    val attachedIds = refs.value.filter { it.reminderId == r.id }.map { it.medicationId }.toSet()
    ReminderWithMedications(r, meds.value.filter { it.id in attachedIds })
  }

  override fun observeRemindersWithMedications(): Flow<List<ReminderWithMedications>> =
    rems.map { buildRwm() }

  override suspend fun getRemindersWithMedicationsOnce(): List<ReminderWithMedications> = buildRwm()
  override suspend fun getReminderWithMedicationsById(id: Long): ReminderWithMedications? =
    buildRwm().find { it.reminder.id == id }

  override suspend fun insertReminder(reminder: ReminderEntity): Long {
    val id = if (reminder.id == 0L) nextRemId++ else reminder.id
    val saved = reminder.copy(id = id)
    rems.value = rems.value.filterNot { it.id == id } + saved
    return id
  }

  override suspend fun updateReminder(reminder: ReminderEntity) {
    rems.value = rems.value.map { if (it.id == reminder.id) reminder else it }
  }

  override suspend fun deleteReminder(reminder: ReminderEntity) {
    rems.value = rems.value.filterNot { it.id == reminder.id }
  }

  override suspend fun setReminderEnabled(reminderId: Long, enabled: Boolean) {
    rems.value = rems.value.map { if (it.id == reminderId) it.copy(isEnabled = enabled) else it }
  }

  override suspend fun insertCrossRefs(refs: List<ReminderMedicationCrossRef>) {
    this.refs.value = (this.refs.value + refs).distinct()
  }

  override suspend fun clearMedicationsForReminder(reminderId: Long) {
    refs.value = refs.value.filterNot { it.reminderId == reminderId }
  }

  override fun observeIntakeLogsForDate(dateKey: String): Flow<List<IntakeLogEntity>> =
    logs.map { list -> list.filter { it.dateKey == dateKey } }

  override suspend fun getIntakeLogsForDateOnce(dateKey: String): List<IntakeLogEntity> =
    logs.value.filter { it.dateKey == dateKey }

  override fun observeRecentIntakeLogs(limit: Int): Flow<List<IntakeLogWithMedication>> =
    logs.map { list -> list.take(limit).map { l -> IntakeLogWithMedication(l, meds.value.find { it.id == l.medicationId }) } }

  override fun observeIntakeLogsSince(fromDateKey: String): Flow<List<IntakeLogEntity>> =
    logs.map { list -> list.filter { it.dateKey >= fromDateKey } }

  override fun observeAllIntakeLogs(): Flow<List<IntakeLogEntity>> = logs
  override suspend fun getAllIntakeLogsOnce(): List<IntakeLogEntity> = logs.value

  override suspend fun findExistingIntake(medicationId: Long, reminderId: Long?, dateKey: String): IntakeLogEntity? =
    logs.value.find { it.medicationId == medicationId && it.dateKey == dateKey && (reminderId == null || it.reminderId == reminderId) }

  override suspend fun insertIntakeLog(log: IntakeLogEntity): Long {
    val id = if (log.id == 0L) nextLogId++ else log.id
    val saved = log.copy(id = id)
    logs.value = logs.value.filterNot { it.id == id } + saved
    return id
  }

  override suspend fun deleteIntakeLog(logId: Long) {
    logs.value = logs.value.filterNot { it.id == logId }
  }

  override suspend fun deleteIntakeForToday(medicationId: Long, reminderId: Long?, dateKey: String) {
    logs.value = logs.value.filterNot {
      it.medicationId == medicationId && it.dateKey == dateKey && (reminderId == null || it.reminderId == reminderId)
    }
  }
}
