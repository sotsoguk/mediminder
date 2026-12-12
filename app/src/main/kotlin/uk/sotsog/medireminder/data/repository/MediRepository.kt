package uk.sotsog.medireminder.data.repository

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import uk.sotsog.medireminder.data.local.IntakeLogEntity
import uk.sotsog.medireminder.data.local.IntakeLogWithMedication
import uk.sotsog.medireminder.data.local.MediReminderDao
import uk.sotsog.medireminder.data.local.MedicationEntity
import uk.sotsog.medireminder.data.local.ReminderEntity
import uk.sotsog.medireminder.data.local.ReminderWithMedications
import uk.sotsog.medireminder.shared.IntakeStatus
import uk.sotsog.medireminder.shared.WearMedicationSummary
import uk.sotsog.medireminder.shared.WearReminderItem
import uk.sotsog.medireminder.shared.WearSyncSnapshot

enum class StatsRange(val labelDe: String, val days: Int?) {
  WEEK("7 Tage", 7),
  MONTH("30 Tage", 30),
  QUARTER("90 Tage", 90),
  ALL("Gesamt", null)
}

data class DailyAdherencePoint(
  val date: LocalDate,
  val expectedCount: Int,
  val takenCount: Int,
  val earlyCount: Int,
  val lateCount: Int,
  val skippedCount: Int
) {
  val adherencePercent: Int
    get() = if (expectedCount <= 0) {
      if (takenCount > 0) 100 else 0
    } else {
      ((takenCount.toFloat() / expectedCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }
}

data class MedicationAdherenceStat(
  val medication: MedicationEntity,
  val takenCount: Int,
  val earlyCount: Int,
  val lateCount: Int,
  val skippedCount: Int,
  val expectedCount: Int
) {
  val adherencePercent: Int
    get() = if (expectedCount <= 0) {
      if (takenCount > 0) 100 else 0
    } else {
      ((takenCount.toFloat() / expectedCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }
}

data class StatisticsSummary(
  val range: StatsRange,
  val adherencePercent: Int,
  val currentStreakDays: Int,
  val bestStreakDays: Int,
  val totalTaken: Int,
  val totalEarly: Int,
  val totalLate: Int,
  val totalSkipped: Int,
  val dailyPoints: List<DailyAdherencePoint>,
  val perMedication: List<MedicationAdherenceStat>
)

class MediRepository(private val dao: MediReminderDao) {

  fun observeMedications(): Flow<List<MedicationEntity>> = dao.observeAllMedications()

  fun observeRemindersWithMedications(): Flow<List<ReminderWithMedications>> =
    dao.observeRemindersWithMedications()

  fun observeTodayLogs(): Flow<List<IntakeLogEntity>> =
    dao.observeIntakeLogsForDate(LocalDate.now().toString())

  fun observeRecentLogs(limit: Int = 60): Flow<List<IntakeLogWithMedication>> =
    dao.observeRecentIntakeLogs(limit)

  fun observeAllLogs(): Flow<List<IntakeLogEntity>> = dao.observeAllIntakeLogs()

  suspend fun saveMedication(medication: MedicationEntity): Long {
    return if (medication.id == 0L) {
      dao.insertMedication(medication)
    } else {
      dao.updateMedication(medication)
      medication.id
    }
  }

  suspend fun deleteMedication(medication: MedicationEntity) {
    dao.deleteMedication(medication)
  }

  suspend fun saveReminder(reminder: ReminderEntity, medicationIds: List<Long>): Long {
    val id = if (reminder.id == 0L) {
      dao.insertReminder(reminder)
    } else {
      dao.updateReminder(reminder)
      reminder.id
    }
    dao.replaceReminderMedications(id, medicationIds)
    return id
  }

  suspend fun deleteReminder(reminder: ReminderEntity) {
    dao.deleteReminder(reminder)
  }

  suspend fun setReminderEnabled(reminderId: Long, enabled: Boolean) {
    dao.setReminderEnabled(reminderId, enabled)
  }

  suspend fun getRemindersWithMedicationsOnce(): List<ReminderWithMedications> =
    dao.getRemindersWithMedicationsOnce()

  suspend fun getReminderById(reminderId: Long): ReminderWithMedications? =
    dao.getReminderWithMedicationsById(reminderId)

  /**
   * Confirms intake for a single medication (optionally linked to a reminder).
   * Automatically classifies TAKEN_EARLY (more than 15 min before scheduled time),
   * TAKEN_LATE (more than 45 min after scheduled time), or TAKEN.
   */
  suspend fun confirmMedicationIntake(
    medicationId: Long,
    reminderId: Long? = null,
    takenAtMillis: Long = System.currentTimeMillis(),
    forceEarly: Boolean = false,
    skipped: Boolean = false,
    source: String = "PHONE"
  ) {
    val todayKey = LocalDate.now().toString()
    val existing = dao.findExistingIntake(medicationId, reminderId, todayKey)
    if (existing != null && !skipped) {
      // Already logged today for this reminder/med
      return
    }

    val med = dao.getMedicationById(medicationId) ?: return
    val reminder = reminderId?.let { dao.getReminderWithMedicationsById(it)?.reminder }
    val scheduledMillis = reminder?.let { scheduledEpochMillisForToday(it.hour, it.minute) }

    val status = when {
      skipped -> IntakeStatus.SKIPPED
      forceEarly -> IntakeStatus.TAKEN_EARLY
      scheduledMillis != null -> {
        val diffMin = (takenAtMillis - scheduledMillis) / 60_000L
        when {
          diffMin < -15 -> IntakeStatus.TAKEN_EARLY
          diffMin > 45 -> IntakeStatus.TAKEN_LATE
          else -> IntakeStatus.TAKEN
        }
      }
      else -> IntakeStatus.TAKEN
    }

    dao.insertIntakeLog(
      IntakeLogEntity(
        id = existing?.id ?: 0,
        medicationId = medicationId,
        reminderId = reminderId,
        dateKey = todayKey,
        scheduledAtMillis = scheduledMillis,
        takenAtMillis = takenAtMillis,
        status = status,
        dosageTaken = med.dosage,
        source = source
      )
    )
    if (!skipped && existing == null) {
      dao.decrementStock(medicationId)
    }
  }

  suspend fun undoMedicationIntakeToday(medicationId: Long, reminderId: Long? = null) {
    dao.deleteIntakeForToday(medicationId, reminderId, LocalDate.now().toString())
  }

  /**
   * Confirms all medications attached to a reminder in one tap (e.g., from Widget, Watch, or Notification).
   */
  suspend fun confirmReminderIntake(
    reminderId: Long,
    takenAtMillis: Long = System.currentTimeMillis(),
    forceEarly: Boolean = false,
    skipped: Boolean = false,
    source: String = "PHONE"
  ) {
    val rwm = dao.getReminderWithMedicationsById(reminderId) ?: return
    rwm.medications.forEach { med ->
      confirmMedicationIntake(
        medicationId = med.id,
        reminderId = reminderId,
        takenAtMillis = takenAtMillis,
        forceEarly = forceEarly,
        skipped = skipped,
        source = source
      )
    }
  }

  fun observeStatistics(range: StatsRange): Flow<StatisticsSummary> {
    return combine(
      dao.observeAllMedications(),
      dao.observeRemindersWithMedications(),
      dao.observeAllIntakeLogs()
    ) { medications, reminders, allLogs ->
      computeStatistics(range, medications, reminders, allLogs)
    }
  }

  suspend fun buildWearSyncSnapshot(): WearSyncSnapshot {
    val today = LocalDate.now()
    val todayKey = today.toString()
    val medications = dao.getActiveMedicationsOnce()
    val reminders = dao.getRemindersWithMedicationsOnce().filter { it.reminder.isEnabled }
    val todayLogs = dao.getIntakeLogsForDateOnce(todayKey)
    val allLogs = dao.getAllIntakeLogsOnce()

    val takenSet = todayLogs
      .filter { it.status != IntakeStatus.SKIPPED }
      .map { it.medicationId to it.reminderId }
      .toSet()

    val takenMedIdsToday = todayLogs
      .filter { it.status != IntakeStatus.SKIPPED }
      .map { it.medicationId }
      .toSet()

    val todayBit = dayOfWeekBit(today.dayOfWeek)
    val todayReminders = reminders.filter { (it.reminder.daysOfWeekMask and todayBit) != 0 }

    val wearReminders = todayReminders.map { rwm ->
      val meds = rwm.medications.map { med ->
        val isTaken = (med.id to rwm.reminder.id) in takenSet || med.id in takenMedIdsToday
        WearMedicationSummary(
          id = med.id,
          name = med.name,
          dosage = med.dosage,
          form = med.form,
          colorHex = med.colorHex,
          takenToday = isTaken
        )
      }
      WearReminderItem(
        reminderId = rwm.reminder.id,
        title = rwm.reminder.title,
        hour = rwm.reminder.hour,
        minute = rwm.reminder.minute,
        reminderType = rwm.reminder.reminderType,
        medications = meds,
        allTakenToday = meds.isNotEmpty() && meds.all { it.takenToday },
        scheduledEpochMillisToday = scheduledEpochMillisForToday(rwm.reminder.hour, rwm.reminder.minute)
      )
    }

    val attachedIds = todayReminders.flatMap { it.medications.map { m -> m.id } }.toSet()
    val standalone = medications.filter { it.id !in attachedIds }.map { med ->
      WearMedicationSummary(
        id = med.id,
        name = med.name,
        dosage = med.dosage,
        form = med.form,
        colorHex = med.colorHex,
        takenToday = med.id in takenMedIdsToday
      )
    }

    val totalSlotsToday = wearReminders.sumOf { it.medications.size }
    val takenSlotsToday = wearReminders.sumOf { r -> r.medications.count { it.takenToday } }
    val todayPct = if (totalSlotsToday > 0) (takenSlotsToday * 100 / totalSlotsToday) else 100

    val stats = computeStatistics(StatsRange.MONTH, medications, reminders, allLogs)

    return WearSyncSnapshot(
      generatedAtMillis = System.currentTimeMillis(),
      todayAdherencePercent = todayPct,
      currentStreakDays = stats.currentStreakDays,
      reminders = wearReminders,
      standaloneMedications = standalone
    )
  }

  private fun computeStatistics(
    range: StatsRange,
    medications: List<MedicationEntity>,
    reminders: List<ReminderWithMedications>,
    allLogs: List<IntakeLogEntity>
  ): StatisticsSummary {
    val today = LocalDate.now()
    val logsByDate = allLogs.groupBy { it.dateKey }
    val earliestDate = allLogs.minOfOrNull { runCatching { LocalDate.parse(it.dateKey) }.getOrNull() ?: today }
      ?: today.minusDays(6)

    val startDate = when (val d = range.days) {
      null -> earliestDate
      else -> today.minusDays((d - 1).toLong())
    }

    val enabledReminders = reminders.filter { it.reminder.isEnabled }

    val dailyPoints = mutableListOf<DailyAdherencePoint>()
    var cursor = startDate
    while (!cursor.isAfter(today)) {
      val bit = dayOfWeekBit(cursor.dayOfWeek)
      val expected = enabledReminders
        .filter { (it.reminder.daysOfWeekMask and bit) != 0 }
        .sumOf { it.medications.size }
        .coerceAtLeast(if (medications.isNotEmpty()) medications.count { it.isActive } else 0)

      val dayLogs = logsByDate[cursor.toString()].orEmpty()
      val taken = dayLogs.count { it.status != IntakeStatus.SKIPPED }
      val early = dayLogs.count { it.status == IntakeStatus.TAKEN_EARLY }
      val late = dayLogs.count { it.status == IntakeStatus.TAKEN_LATE }
      val skipped = dayLogs.count { it.status == IntakeStatus.SKIPPED }

      dailyPoints += DailyAdherencePoint(
        date = cursor,
        expectedCount = expected,
        takenCount = taken,
        earlyCount = early,
        lateCount = late,
        skippedCount = skipped
      )
      cursor = cursor.plusDays(1)
    }

    val rangeLogs = allLogs.filter {
      val d = runCatching { LocalDate.parse(it.dateKey) }.getOrNull() ?: return@filter false
      !d.isBefore(startDate) && !d.isAfter(today)
    }

    val totalTaken = rangeLogs.count { it.status != IntakeStatus.SKIPPED }
    val totalEarly = rangeLogs.count { it.status == IntakeStatus.TAKEN_EARLY }
    val totalLate = rangeLogs.count { it.status == IntakeStatus.TAKEN_LATE }
    val totalSkipped = rangeLogs.count { it.status == IntakeStatus.SKIPPED }
    val totalExpected = dailyPoints.sumOf { it.expectedCount }
    val adherencePercent = if (totalExpected > 0) {
      ((totalTaken.toFloat() / totalExpected.toFloat()) * 100f).toInt().coerceIn(0, 100)
    } else if (totalTaken > 0) 100 else 0

    // Calculate streaks across all history
    var currentStreak = 0
    var bestStreak = 0
    var running = 0
    var checkDay = earliestDate
    while (!checkDay.isAfter(today)) {
      val hasTaken = logsByDate[checkDay.toString()].orEmpty().any { it.status != IntakeStatus.SKIPPED }
      if (hasTaken) {
        running++
        if (running > bestStreak) bestStreak = running
      } else if (checkDay != today) {
        running = 0
      }
      checkDay = checkDay.plusDays(1)
    }
    // Current streak: count backwards from today (or yesterday if today not yet taken)
    var streakDay = today
    if (logsByDate[today.toString()].orEmpty().none { it.status != IntakeStatus.SKIPPED }) {
      streakDay = today.minusDays(1)
    }
    while (logsByDate[streakDay.toString()].orEmpty().any { it.status != IntakeStatus.SKIPPED }) {
      currentStreak++
      streakDay = streakDay.minusDays(1)
    }

    val dayCount = dailyPoints.size.coerceAtLeast(1)
    val perMed = medications.map { med ->
      val medLogs = rangeLogs.filter { it.medicationId == med.id }
      val expectedForMed = enabledReminders
        .filter { r -> r.medications.any { it.id == med.id } }
        .size
        .coerceAtLeast(1) * dayCount
      MedicationAdherenceStat(
        medication = med,
        takenCount = medLogs.count { it.status != IntakeStatus.SKIPPED },
        earlyCount = medLogs.count { it.status == IntakeStatus.TAKEN_EARLY },
        lateCount = medLogs.count { it.status == IntakeStatus.TAKEN_LATE },
        skippedCount = medLogs.count { it.status == IntakeStatus.SKIPPED },
        expectedCount = expectedForMed
      )
    }.sortedByDescending { it.adherencePercent }

    return StatisticsSummary(
      range = range,
      adherencePercent = adherencePercent,
      currentStreakDays = currentStreak,
      bestStreakDays = bestStreak,
      totalTaken = totalTaken,
      totalEarly = totalEarly,
      totalLate = totalLate,
      totalSkipped = totalSkipped,
      dailyPoints = dailyPoints,
      perMedication = perMed
    )
  }

  companion object {
    fun dayOfWeekBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun scheduledEpochMillisForToday(hour: Int, minute: Int): Long {
      return LocalDate.now()
        .atTime(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    }
  }
}
