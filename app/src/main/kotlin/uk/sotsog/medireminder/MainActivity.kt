package uk.sotsog.medireminder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.sotsog.medireminder.security.BiometricLockManager
import uk.sotsog.medireminder.ui.MediViewModel
import uk.sotsog.medireminder.ui.components.GlassBackdrop
import uk.sotsog.medireminder.ui.components.GlassBottomNavBar
import uk.sotsog.medireminder.ui.components.GlassCard
import uk.sotsog.medireminder.ui.components.NavDestination
import uk.sotsog.medireminder.ui.screens.MedicationsScreen
import uk.sotsog.medireminder.ui.screens.RemindersScreen
import uk.sotsog.medireminder.ui.screens.SettingsScreen
import uk.sotsog.medireminder.ui.screens.StatisticsScreen
import uk.sotsog.medireminder.ui.theme.MediReminderTheme

class MainActivity : FragmentActivity() {

  private val viewModel: MediViewModel by viewModels {
    val app = application as MediReminderApplication
    MediViewModel.Factory(
      repository = app.repository,
      prefs = app.preferences,
      onDataChanged = { app.syncAllSurfaces() },
      onSendTestWatchAlert = { app.sendTestWatchAlert() }
    )
  }

  private val isLocked = mutableStateOf(false)
  private var lastPausedAtMillis: Long = 0L

  private val notificationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { /* handled gracefully */ }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    requestNotificationPermissionIfNeeded()

    setContent {
      val settings by viewModel.settings.collectAsStateWithLifecycle()
      val medications by viewModel.medications.collectAsStateWithLifecycle()
      val reminders by viewModel.reminders.collectAsStateWithLifecycle()
      val todayLogs by viewModel.todayLogs.collectAsStateWithLifecycle()
      val recentLogs by viewModel.recentLogs.collectAsStateWithLifecycle()
      val selectedStatsRange by viewModel.selectedStatsRange.collectAsStateWithLifecycle()
      val statistics by viewModel.statistics.collectAsStateWithLifecycle()
      val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

      val biometricAvailable = remember { BiometricLockManager.canAuthenticate(this) }
      val locked by isLocked
      var hasCheckedInitialLock by remember { mutableStateOf(false) }

      LaunchedEffect(settings.biometricLockEnabled) {
        if (!hasCheckedInitialLock && settings.biometricLockEnabled && biometricAvailable) {
          hasCheckedInitialLock = true
          isLocked.value = true
          triggerBiometricPrompt()
        } else if (!settings.biometricLockEnabled) {
          isLocked.value = false
        }
      }

      val snackbarHostState = remember { SnackbarHostState() }
      LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
          snackbarHostState.showSnackbar(msg)
          viewModel.clearSnackbar()
        }
      }

      MediReminderTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColorEnabled,
        accentColor = settings.accentColor,
        glassEnabled = settings.glassEffectsEnabled
      ) {
        GlassBackdrop {
          if (locked) {
            BiometricLockScreen(onUnlockClick = { triggerBiometricPrompt() })
          } else {
            val destinations = remember {
              listOf(
                NavDestination("reminders", "Reminder", Icons.Outlined.Notifications, Icons.Rounded.NotificationsActive),
                NavDestination("medications", "Medikamente", Icons.Outlined.Medication, Icons.Rounded.Medication),
                NavDestination("stats", "Statistik", Icons.Outlined.BarChart, Icons.Rounded.BarChart),
                NavDestination("settings", "Optionen", Icons.Outlined.Settings, Icons.Rounded.Settings)
              )
            }
            var selectedTab by rememberSaveable { mutableStateOf("reminders") }

            Box(modifier = Modifier.fillMaxSize()) {
              AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                  (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                    .togetherWith(fadeOut(animationSpec = tween(160)))
                },
                label = "tabTransition"
              ) { tab ->
                when (tab) {
                  "reminders" -> RemindersScreen(
                    reminders = reminders,
                    medications = medications,
                    todayLogs = todayLogs,
                    currentStreakDays = statistics?.currentStreakDays ?: 0,
                    onSaveReminder = viewModel::saveReminder,
                    onDeleteReminder = viewModel::deleteReminder,
                    onToggleReminder = viewModel::toggleReminderEnabled,
                    onConfirmMedication = viewModel::confirmMedicationIntake,
                    onUndoMedication = viewModel::undoMedicationIntakeToday,
                    onConfirmAllInReminder = viewModel::confirmAllForReminder
                  )

                  "medications" -> MedicationsScreen(
                    medications = medications,
                    todayLogs = todayLogs,
                    onSaveMedication = viewModel::saveMedication,
                    onDeleteMedication = viewModel::deleteMedication,
                    onQuickTakeMedication = { medId ->
                      viewModel.confirmMedicationIntake(medId, reminderId = null, forceEarly = true)
                    }
                  )

                  "stats" -> StatisticsScreen(
                    selectedRange = selectedStatsRange,
                    summary = statistics,
                    recentLogs = recentLogs,
                    onSelectRange = viewModel::selectStatsRange
                  )

                  "settings" -> SettingsScreen(
                    settings = settings,
                    biometricAvailable = biometricAvailable,
                    onToggleBiometric = { enable ->
                      if (enable) {
                        BiometricLockManager.authenticate(
                          activity = this@MainActivity,
                          title = "Biometrie aktivieren",
                          subtitle = "Bestätige deine Identität, um die App-Sperre einzuschalten",
                          onSuccess = { viewModel.setBiometricLockEnabled(true) }
                        )
                      } else {
                        viewModel.setBiometricLockEnabled(false)
                      }
                    },
                    onSelectLockTimeout = viewModel::setLockTimeoutSeconds,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onToggleGlassEffects = viewModel::setGlassEffectsEnabled,
                    onToggleDynamicColor = viewModel::setDynamicColorEnabled,
                    onSelectAccentColor = viewModel::setAccentColor,
                    onToggleCompactNavBar = viewModel::setCompactNavBar,
                    onSelectSnoozeMinutes = viewModel::setDefaultSnoozeMinutes,
                    onSyncNow = viewModel::triggerManualSync,
                    onSendTestWatchAlert = viewModel::sendTestWatchAlert
                  )
                }
              }

              SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
              )

              GlassBottomNavBar(
                destinations = destinations,
                selectedId = selectedTab,
                showLabels = !settings.compactNavBar,
                onSelect = { selectedTab = it },
                modifier = Modifier.align(Alignment.BottomCenter)
              )
            }
          }
        }
      }
    }
  }

  override fun onPause() {
    super.onPause()
    lastPausedAtMillis = System.currentTimeMillis()
  }

  override fun onResume() {
    super.onResume()
    val currentSettings = viewModel.settings.value
    if (currentSettings.biometricLockEnabled &&
      BiometricLockManager.canAuthenticate(this) &&
      lastPausedAtMillis > 0L
    ) {
      val elapsedSec = (System.currentTimeMillis() - lastPausedAtMillis) / 1000L
      if (elapsedSec >= currentSettings.lockTimeoutSeconds && !isLocked.value) {
        isLocked.value = true
        triggerBiometricPrompt()
      }
    }
  }

  private fun triggerBiometricPrompt() {
    BiometricLockManager.authenticate(
      activity = this,
      onSuccess = { isLocked.value = false }
    )
  }

  private fun requestNotificationPermissionIfNeeded() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }
}

@Composable
private fun BiometricLockScreen(onUnlockClick: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    GlassCard(accentColor = MaterialTheme.colorScheme.primary) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(12.dp)
      ) {
        Icon(
          imageVector = Icons.Rounded.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(48.dp)
        )
        Text(
          text = "MediMinder gesperrt",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = "Entsperre die App mit Fingerabdruck, Gesichtserkennung oder Geräte-PIN.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onUnlockClick,
          shape = RoundedCornerShape(16.dp)
        ) {
          Icon(Icons.Rounded.Fingerprint, contentDescription = null)
          Spacer(modifier = Modifier.size(8.dp))
          Text("Jetzt entsperren")
        }
      }
    }
  }
}
