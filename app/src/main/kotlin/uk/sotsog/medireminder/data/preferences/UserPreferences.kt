package uk.sotsog.medireminder.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "medi_reminder_prefs")

enum class ThemeMode(val labelDe: String) {
  SYSTEM("System"),
  DARK("Dunkel"),
  LIGHT("Hell")
}

enum class AppAccentColor(
  val labelDe: String,
  val darkPrimary: Long,
  val darkSecondary: Long,
  val darkTertiary: Long,
  val lightPrimary: Long,
  val lightSecondary: Long,
  val lightTertiary: Long
) {
  AURORA_CYAN("Cyan", 0xFF72E8F8, 0xFFB4BFFC, 0xFF63E6BE, 0xFF0B6E7D, 0xFF4F46B5, 0xFF0D7D67),
  EMERALD_MINT("Smaragd", 0xFF5EEAD4, 0xFF7DD3FC, 0xFFA7F3D0, 0xFF0D7D67, 0xFF0B6E7D, 0xFF15803D),
  INDIGO_GLOW("Indigo", 0xFFA5B4FC, 0xFF72E8F8, 0xFFC4B5FD, 0xFF4338CA, 0xFF0B6E7D, 0xFF6D28D9),
  CORAL_ROSE("Koralle", 0xFFFF8FA3, 0xFFFDBA74, 0xFF72E8F8, 0xFFBE185D, 0xFFC2410C, 0xFF0B6E7D),
  AMBER_GOLD("Bernstein", 0xFFFFCA6B, 0xFFFB923C, 0xFF63E6BE, 0xFFB45309, 0xFFC2410C, 0xFF0D7D67),
  VIOLET_NEBULA("Violett", 0xFFC4B5FD, 0xFFF472B6, 0xFF72E8F8, 0xFF6D28D9, 0xFFBE185D, 0xFF0B6E7D)
}

data class UserSettings(
  val biometricLockEnabled: Boolean = false,
  val lockTimeoutSeconds: Int = 0, // 0 = sofort beim Wechsel in den Hintergrund
  val themeMode: ThemeMode = ThemeMode.DARK,
  val glassEffectsEnabled: Boolean = true,
  val dynamicColorEnabled: Boolean = false, // Curated Aurora Glass palette by default
  val accentColor: AppAccentColor = AppAccentColor.AURORA_CYAN,
  val compactNavBar: Boolean = false,       // Icon-only bottom navigation bar
  val defaultSnoozeMinutes: Int = 15
)

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
    val LOCK_TIMEOUT = intPreferencesKey("lock_timeout_seconds")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val GLASS_EFFECTS = booleanPreferencesKey("glass_effects_enabled")
    val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
    val ACCENT_COLOR = stringPreferencesKey("accent_color")
    val COMPACT_NAV_BAR = booleanPreferencesKey("compact_nav_bar")
    val DEFAULT_SNOOZE = intPreferencesKey("default_snooze_minutes")
  }

  val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
    UserSettings(
      biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
      lockTimeoutSeconds = prefs[Keys.LOCK_TIMEOUT] ?: 0,
      themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }
        .getOrDefault(ThemeMode.DARK),
      glassEffectsEnabled = prefs[Keys.GLASS_EFFECTS] ?: true,
      dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
      accentColor = runCatching {
        AppAccentColor.valueOf(prefs[Keys.ACCENT_COLOR] ?: AppAccentColor.AURORA_CYAN.name)
      }.getOrDefault(AppAccentColor.AURORA_CYAN),
      compactNavBar = prefs[Keys.COMPACT_NAV_BAR] ?: false,
      defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE] ?: 15
    )
  }

  suspend fun setBiometricLockEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
  }

  suspend fun setLockTimeoutSeconds(seconds: Int) {
    context.dataStore.edit { it[Keys.LOCK_TIMEOUT] = seconds }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setGlassEffectsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.GLASS_EFFECTS] = enabled }
  }

  suspend fun setDynamicColorEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
  }

  suspend fun setAccentColor(accent: AppAccentColor) {
    context.dataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
  }

  suspend fun setCompactNavBar(compact: Boolean) {
    context.dataStore.edit { it[Keys.COMPACT_NAV_BAR] = compact }
  }

  suspend fun setDefaultSnoozeMinutes(minutes: Int) {
    context.dataStore.edit { it[Keys.DEFAULT_SNOOZE] = minutes }
  }
}
