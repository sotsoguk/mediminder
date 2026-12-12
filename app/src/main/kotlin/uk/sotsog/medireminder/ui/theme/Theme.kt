package uk.sotsog.medireminder.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import uk.sotsog.medireminder.data.preferences.AppAccentColor
import uk.sotsog.medireminder.data.preferences.ThemeMode

private fun buildDarkColorScheme(accent: AppAccentColor) = darkColorScheme(
  primary = Color(accent.darkPrimary),
  onPrimary = DarkOnPrimary,
  primaryContainer = Color(accent.darkPrimary).copy(alpha = 0.24f),
  onPrimaryContainer = Color(accent.darkPrimary),
  secondary = Color(accent.darkSecondary),
  onSecondary = DarkOnSecondary,
  secondaryContainer = Color(accent.darkSecondary).copy(alpha = 0.22f),
  onSecondaryContainer = Color(accent.darkSecondary),
  tertiary = Color(accent.darkTertiary),
  onTertiary = DarkOnTertiary,
  tertiaryContainer = Color(accent.darkTertiary).copy(alpha = 0.22f),
  onTertiaryContainer = Color(accent.darkTertiary),
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  outline = DarkOutline,
  error = DarkError
)

private fun buildLightColorScheme(accent: AppAccentColor) = lightColorScheme(
  primary = Color(accent.lightPrimary),
  onPrimary = LightOnPrimary,
  primaryContainer = Color(accent.lightPrimary).copy(alpha = 0.14f),
  onPrimaryContainer = Color(accent.lightPrimary),
  secondary = Color(accent.lightSecondary),
  onSecondary = LightOnSecondary,
  secondaryContainer = Color(accent.lightSecondary).copy(alpha = 0.14f),
  onSecondaryContainer = Color(accent.lightSecondary),
  tertiary = Color(accent.lightTertiary),
  onTertiary = LightOnTertiary,
  tertiaryContainer = Color(accent.lightTertiary).copy(alpha = 0.14f),
  onTertiaryContainer = Color(accent.lightTertiary),
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  outline = LightOutline,
  error = LightError
)

data class GlassThemeConfig(
  val enabled: Boolean = true,
  val isDark: Boolean = true
)

val LocalGlassTheme = staticCompositionLocalOf { GlassThemeConfig() }

@Composable
fun MediReminderTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  dynamicColor: Boolean = false,
  accentColor: AppAccentColor = AppAccentColor.AURORA_CYAN,
  glassEnabled: Boolean = true,
  content: @Composable () -> Unit
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
  }

  val context = LocalContext.current
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> buildDarkColorScheme(accentColor)
    else -> buildLightColorScheme(accentColor)
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = MediTypography
  ) {
    // Ensure all Text & Icons inside Box/GlassCard inherit the dynamic theme's onSurface color
    CompositionLocalProvider(
      LocalGlassTheme provides GlassThemeConfig(enabled = glassEnabled, isDark = isDark),
      LocalContentColor provides colorScheme.onSurface,
      content = content
    )
  }
}
