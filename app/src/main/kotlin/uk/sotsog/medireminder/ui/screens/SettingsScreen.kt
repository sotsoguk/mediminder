package uk.sotsog.medireminder.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uk.sotsog.medireminder.data.preferences.AppAccentColor
import uk.sotsog.medireminder.data.preferences.ThemeMode
import uk.sotsog.medireminder.data.preferences.UserSettings
import uk.sotsog.medireminder.ui.components.GlassCard
import uk.sotsog.medireminder.ui.components.fadingVerticalEdges
import uk.sotsog.medireminder.ui.theme.LocalGlassTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: UserSettings,
  biometricAvailable: Boolean,
  onToggleBiometric: (Boolean) -> Unit,
  onSelectLockTimeout: (Int) -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onToggleGlassEffects: (Boolean) -> Unit,
  onToggleDynamicColor: (Boolean) -> Unit,
  onSelectAccentColor: (AppAccentColor) -> Unit,
  onToggleCompactNavBar: (Boolean) -> Unit,
  onSelectSnoozeMinutes: (Int) -> Unit,
  onSyncNow: () -> Unit,
  onSendTestWatchAlert: () -> Unit
) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .fadingVerticalEdges(topFade = 24.dp, bottomFade = 104.dp),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 128.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Column(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Text(
          text = "Einstellungen",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = "Biometrie, Design & Wear OS Companion",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    // Security & Biometric Lock
    item {
      GlassCard(
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
          SectionHeader(Icons.Rounded.Fingerprint, "Sicherheit & Biometrie")
          SettingToggleRow(
            title = "App per Biometrie sperren",
            subtitle = if (biometricAvailable) {
              "Schützt deine Daten per Fingerabdruck, Gesichtserkennung oder Geräte-PIN"
            } else {
              "Keine Biometrie oder Displaysperre auf diesem Gerät eingerichtet"
            },
            checked = settings.biometricLockEnabled,
            enabled = biometricAvailable,
            onCheckedChange = onToggleBiometric
          )

          if (settings.biometricLockEnabled) {
            SubtleDivider()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Sperr-Verzögerung",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                listOf(0 to "Sofort", 60 to "1 Min.", 300 to "5 Min.").forEach { (sec, label) ->
                  FilterChip(
                    selected = settings.lockTimeoutSeconds == sec,
                    onClick = { onSelectLockTimeout(sec) },
                    label = { Text(label) }
                  )
                }
              }
            }
          }
        }
      }
    }

    // Appearance & Glassmorphism
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
          SectionHeader(Icons.Rounded.AutoAwesome, "Optik & Navigation")

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Farbschema",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              ThemeMode.entries.forEach { mode ->
                FilterChip(
                  selected = settings.themeMode == mode,
                  onClick = { onSelectThemeMode(mode) },
                  label = { Text(mode.labelDe) }
                )
              }
            }
          }

          SubtleDivider()

          SettingToggleRow(
            title = "Transparenz- & Glaseffekte",
            subtitle = "Atmosphärischer Verlauf & lichtdurchlässige Karten",
            checked = settings.glassEffectsEnabled,
            onCheckedChange = onToggleGlassEffects
          )

          SubtleDivider()

          SettingToggleRow(
            title = "Nur Symbole in der Navigationsleiste",
            subtitle = "Blendet die Beschriftungen unten aus für eine besonders cleane Leiste",
            checked = settings.compactNavBar,
            onCheckedChange = onToggleCompactNavBar
          )

          SubtleDivider()

          SettingToggleRow(
            title = "Dynamische Material You Farben",
            subtitle = "Übernimmt Systemfarben deines Hintergrundbilds",
            checked = settings.dynamicColorEnabled,
            onCheckedChange = onToggleDynamicColor
          )

          if (!settings.dynamicColorEnabled) {
            SubtleDivider()
            val isDark = LocalGlassTheme.current.isDark
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Wähle Akzentfarbe",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                AppAccentColor.entries.forEach { accent ->
                  val swatchColor = Color(if (isDark) accent.darkPrimary else accent.lightPrimary)
                  val selected = settings.accentColor == accent
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(
                          width = if (selected) 2.5.dp else 1.dp,
                          color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                          shape = CircleShape
                        )
                        .clickable { onSelectAccentColor(accent) },
                      contentAlignment = Alignment.Center
                    ) {
                      if (selected) {
                        Icon(
                          imageVector = Icons.Rounded.Check,
                          contentDescription = accent.labelDe,
                          tint = if (isDark) Color(0xFF041A20) else Color.White,
                          modifier = Modifier.size(20.dp)
                        )
                      }
                    }
                    Text(
                      text = accent.labelDe,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Wear OS Companion & Widget
    item {
      GlassCard(
        accentColor = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          SectionHeader(Icons.Rounded.Watch, "Wear OS & Widget")
          Text(
            text = "Medikamente, Reminder und Einnahmen werden automatisch mit der Wear OS Companion-App und dem Home-Screen-Widget synchronisiert.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            FilledTonalButton(
              onClick = onSyncNow,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Sync")
            }
            OutlinedButton(
              onClick = onSendTestWatchAlert,
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(14.dp)
            ) {
              Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Uhr testen")
            }
          }
        }
      }
    }

    // Reminder defaults
    item {
      GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          SectionHeader(Icons.Rounded.NotificationsActive, "Erinnerungen")
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Standard-Schlummerzeit (Snooze)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf(5, 10, 15, 30).forEach { min ->
                FilterChip(
                  selected = settings.defaultSnoozeMinutes == min,
                  onClick = { onSelectSnoozeMinutes(min) },
                  label = { Text("$min Min.") }
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
        }
      }
    }
  }
}

@Composable
private fun SubtleDivider() {
  HorizontalDivider(
    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
    thickness = 1.dp
  )
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(22.dp)
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean = true,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(end = 16.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
  }
}
