package uk.sotsog.medireminder.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uk.sotsog.medireminder.data.local.IntakeLogEntity
import uk.sotsog.medireminder.data.local.IntakeLogWithMedication
import uk.sotsog.medireminder.data.local.MedicationEntity
import uk.sotsog.medireminder.data.local.ReminderEntity
import uk.sotsog.medireminder.data.local.ReminderWithMedications
import uk.sotsog.medireminder.data.preferences.AppAccentColor
import uk.sotsog.medireminder.data.preferences.ThemeMode
import uk.sotsog.medireminder.data.preferences.UserPreferencesRepository
import uk.sotsog.medireminder.data.preferences.UserSettings
import uk.sotsog.medireminder.data.repository.MediRepository
import uk.sotsog.medireminder.data.repository.StatisticsSummary
import uk.sotsog.medireminder.data.repository.StatsRange

@OptIn(ExperimentalCoroutinesApi::class)
class MediViewModel(
  private val repository: MediRepository,
  private val prefs: UserPreferencesRepository,
  private val onDataChanged: suspend () -> Unit,
  private val onSendTestWatchAlert: suspend () -> Boolean
) : ViewModel() {

  val medications: StateFlow<List<MedicationEntity>> = repository.observeMedications()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val reminders: StateFlow<List<ReminderWithMedications>> = repository.observeRemindersWithMedications()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val todayLogs: StateFlow<List<IntakeLogEntity>> = repository.observeTodayLogs()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val recentLogs: StateFlow<List<IntakeLogWithMedication>> = repository.observeRecentLogs(60)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val settings: StateFlow<UserSettings> = prefs.settingsFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

  private val _selectedStatsRange = MutableStateFlow(StatsRange.MONTH)
  val selectedStatsRange: StateFlow<StatsRange> = _selectedStatsRange.asStateFlow()

  val statistics: StateFlow<StatisticsSummary?> = _selectedStatsRange
    .flatMapLatest { range -> repository.observeStatistics(range) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun selectStatsRange(range: StatsRange) {
    _selectedStatsRange.value = range
  }

  fun saveMedication(medication: MedicationEntity) {
    viewModelScope.launch {
      repository.saveMedication(medication)
      onDataChanged()
      _snackbarMessage.value = "${medication.name} gespeichert"
    }
  }

  fun deleteMedication(medication: MedicationEntity) {
    viewModelScope.launch {
      repository.deleteMedication(medication)
      onDataChanged()
      _snackbarMessage.value = "${medication.name} gelöscht"
    }
  }

  fun saveReminder(reminder: ReminderEntity, medicationIds: List<Long>) {
    viewModelScope.launch {
      repository.saveReminder(reminder, medicationIds)
      onDataChanged()
      _snackbarMessage.value = "Reminder „${reminder.title}“ gespeichert"
    }
  }

  fun deleteReminder(reminder: ReminderEntity) {
    viewModelScope.launch {
      repository.deleteReminder(reminder)
      onDataChanged()
      _snackbarMessage.value = "Reminder gelöscht"
    }
  }

  fun toggleReminderEnabled(reminderId: Long, enabled: Boolean) {
    viewModelScope.launch {
      repository.setReminderEnabled(reminderId, enabled)
      onDataChanged()
    }
  }

  fun confirmMedicationIntake(
    medicationId: Long,
    reminderId: Long? = null,
    forceEarly: Boolean = false
  ) {
    viewModelScope.launch {
      repository.confirmMedicationIntake(
        medicationId = medicationId,
        reminderId = reminderId,
        forceEarly = forceEarly,
        source = "PHONE"
      )
      onDataChanged()
      _snackbarMessage.value = if (forceEarly) "Vorzeitige Einnahme bestätigt" else "Einnahme bestätigt"
    }
  }

  fun undoMedicationIntakeToday(medicationId: Long, reminderId: Long? = null) {
    viewModelScope.launch {
      repository.undoMedicationIntakeToday(medicationId, reminderId)
      onDataChanged()
      _snackbarMessage.value = "Einnahme rückgängig gemacht"
    }
  }

  fun confirmAllForReminder(reminderId: Long, forceEarly: Boolean = false) {
    viewModelScope.launch {
      repository.confirmReminderIntake(
        reminderId = reminderId,
        forceEarly = forceEarly,
        source = "PHONE"
      )
      onDataChanged()
      _snackbarMessage.value = "Alle Medikamente als eingenommen markiert"
    }
  }

  // Settings actions
  fun setBiometricLockEnabled(enabled: Boolean) {
    viewModelScope.launch { prefs.setBiometricLockEnabled(enabled) }
  }

  fun setLockTimeoutSeconds(seconds: Int) {
    viewModelScope.launch { prefs.setLockTimeoutSeconds(seconds) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefs.setThemeMode(mode) }
  }

  fun setGlassEffectsEnabled(enabled: Boolean) {
    viewModelScope.launch { prefs.setGlassEffectsEnabled(enabled) }
  }

  fun setDynamicColorEnabled(enabled: Boolean) {
    viewModelScope.launch { prefs.setDynamicColorEnabled(enabled) }
  }

  fun setAccentColor(accent: AppAccentColor) {
    viewModelScope.launch { prefs.setAccentColor(accent) }
  }

  fun setCompactNavBar(compact: Boolean) {
    viewModelScope.launch { prefs.setCompactNavBar(compact) }
  }

  fun setDefaultSnoozeMinutes(minutes: Int) {
    viewModelScope.launch { prefs.setDefaultSnoozeMinutes(minutes) }
  }

  fun triggerManualSync() {
    viewModelScope.launch {
      onDataChanged()
      _snackbarMessage.value = "Mit Widget & Wear OS synchronisiert"
    }
  }

  fun sendTestWatchAlert() {
    viewModelScope.launch {
      val ok = onSendTestWatchAlert()
      _snackbarMessage.value = if (ok) {
        "Test-Erinnerung an Wear OS gesendet"
      } else {
        "Keine gekoppelte Wear OS Uhr gefunden"
      }
    }
  }

  class Factory(
    private val repository: MediRepository,
    private val prefs: UserPreferencesRepository,
    private val onDataChanged: suspend () -> Unit,
    private val onSendTestWatchAlert: suspend () -> Boolean
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MediViewModel(repository, prefs, onDataChanged, onSendTestWatchAlert) as T
    }
  }
}
