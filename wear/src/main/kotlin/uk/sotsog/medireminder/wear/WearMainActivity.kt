package uk.sotsog.medireminder.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.tiles.TileService
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.launch
import uk.sotsog.medireminder.shared.WearMedicationSummary
import uk.sotsog.medireminder.shared.WearReminderItem
import uk.sotsog.medireminder.shared.WearSyncSnapshot

class WearMainActivity : ComponentActivity() {

  private val hasNotificationPermission = mutableStateOf(true)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val store = WearSnapshotStore(applicationContext)
    val phoneClient = WearPhoneClient(applicationContext)

    hasNotificationPermission.value = WearNotificationHelper.hasNotificationPermission(this)
    requestNotificationPermissionIfNeeded()

    setContent {
      val snapshot by store.snapshotFlow.collectAsStateWithLifecycle(initialValue = null)
      val notifGranted by hasNotificationPermission
      val scope = rememberCoroutineScope()

      LaunchedEffect(Unit) {
        phoneClient.requestSyncFromPhone()
      }

      WearMediTheme {
        WearAppScreen(
          snapshot = snapshot,
          notificationsEnabled = notifGranted,
          onRequestNotificationPermission = { requestNotificationPermissionIfNeeded() },
          onConfirmReminder = { reminderId, isEarly ->
            scope.launch {
              phoneClient.confirmReminderIntake(reminderId, isEarly)
              runCatching {
                TileService.getUpdater(applicationContext)
                  .requestUpdate(MediWearTileService::class.java)
              }
            }
          },
          onConfirmMedication = { medId ->
            scope.launch {
              phoneClient.confirmMedicationIntake(medId, reminderId = null, isEarly = true)
            }
          },
          onSyncClick = {
            scope.launch { phoneClient.requestSyncFromPhone() }
          }
        )
      }
    }
  }

  private fun requestNotificationPermissionIfNeeded() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !WearNotificationHelper.hasNotificationPermission(this)
    ) {
      ActivityCompat.requestPermissions(
        this,
        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
        REQ_POST_NOTIFICATIONS
      )
    }
  }

  @Deprecated("Handled via ActivityCompat.requestPermissions for lightweight Wear OS activity")
  override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<String>,
    grantResults: IntArray
  ) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    if (requestCode == REQ_POST_NOTIFICATIONS) {
      hasNotificationPermission.value =
        grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
    }
  }

  companion object {
    private const val REQ_POST_NOTIFICATIONS = 1001
  }
}

@Composable
private fun WearMediTheme(content: @Composable () -> Unit) {
  val scheme = remember {
    ColorScheme(
      primary = Color(0xFF72E8F8),
      onPrimary = Color(0xFF022F36),
      primaryContainer = Color(0xFF0A4B56),
      onPrimaryContainer = Color(0xFFC2F6FF),
      secondary = Color(0xFFB4BFFC),
      onSecondary = Color(0xFF1A1D4D),
      secondaryContainer = Color(0xFF2D3168),
      onSecondaryContainer = Color(0xFFE5E9FF),
      tertiary = Color(0xFF63E6BE),
      onTertiary = Color(0xFF023629),
      tertiaryContainer = Color(0xFF0A503E),
      onTertiaryContainer = Color(0xFFC7F9E8),
      background = Color(0xFF080D17),
      onBackground = Color(0xFFEAF1FA),
      surfaceContainer = Color(0xFF162135),
      surfaceContainerLow = Color(0xFF111A2B),
      surfaceContainerHigh = Color(0xFF1E2B44),
      onSurface = Color(0xFFEAF1FA),
      onSurfaceVariant = Color(0xFFB0C0DA)
    )
  }
  MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
private fun WearAppScreen(
  snapshot: WearSyncSnapshot?,
  notificationsEnabled: Boolean,
  onRequestNotificationPermission: () -> Unit,
  onConfirmReminder: (Long, Boolean) -> Unit,
  onConfirmMedication: (Long) -> Unit,
  onSyncClick: () -> Unit
) {
  val listState = rememberTransformingLazyColumnState()
  val transformationSpec = rememberTransformationSpec()

  AppScaffold(
    timeText = { TimeText() }
  ) {
    ScreenScaffold(
      scrollState = listState,
      contentPadding = PaddingValues(top = 36.dp, bottom = 52.dp, start = 10.dp, end = 10.dp),
      edgeButton = {
        EdgeButton(
          onClick = onSyncClick,
          buttonSize = EdgeButtonSize.Small
        ) {
          Icon(
            imageVector = Icons.Rounded.Sync,
            contentDescription = "Synchronisieren",
            modifier = Modifier.size(18.dp)
          )
        }
      }
    ) { contentPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(Color(0xFF112338), Color(0xFF080D17))
            )
          )
      ) {
        TransformingLazyColumn(
          state = listState,
          contentPadding = contentPadding,
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxSize()
        ) {
          item {
            ListHeader(
              transformation = SurfaceTransformation(transformationSpec),
              modifier = Modifier
                .fillMaxWidth()
                .transformedHeight(this, transformationSpec)
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "MediMinder",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary
                )
                if (snapshot != null) {
                  Text(
                    text = "${snapshot.todayAdherencePercent}% heute · Serie ${snapshot.currentStreakDays}T",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }

          if (!notificationsEnabled) {
            item {
              FilledTonalButton(
                onClick = onRequestNotificationPermission,
                transformation = SurfaceTransformation(transformationSpec),
                modifier = Modifier
                  .fillMaxWidth()
                  .transformedHeight(this, transformationSpec)
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Hinweise erlauben", fontSize = 12.sp)
              }
            }
          }

          val reminders = snapshot?.reminders.orEmpty()
          if (reminders.isEmpty()) {
            item {
              Card(
                onClick = onSyncClick,
                transformation = SurfaceTransformation(transformationSpec),
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .transformedHeight(this, transformationSpec)
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Medication,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "Öffne MediMinder am Handy zum Synchronisieren.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          } else {
            items(reminders, key = { it.reminderId }) { item ->
              WearReminderMaterialCard(
                item = item,
                transformation = SurfaceTransformation(transformationSpec),
                modifier = Modifier
                  .fillMaxWidth()
                  .transformedHeight(this, transformationSpec),
                onConfirm = { isEarly -> onConfirmReminder(item.reminderId, isEarly) }
              )
            }
          }

          val standalone = snapshot?.standaloneMedications.orEmpty()
          if (standalone.isNotEmpty()) {
            item {
              ListHeader(
                transformation = SurfaceTransformation(transformationSpec),
                modifier = Modifier
                  .fillMaxWidth()
                  .transformedHeight(this, transformationSpec)
              ) {
                Text(
                  text = "Schnell-Einnahme",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
            items(standalone, key = { it.id }) { med ->
              WearStandaloneMedChip(
                med = med,
                transformation = SurfaceTransformation(transformationSpec),
                modifier = Modifier
                  .fillMaxWidth()
                  .transformedHeight(this, transformationSpec),
                onTake = { onConfirmMedication(med.id) }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WearReminderMaterialCard(
  item: WearReminderItem,
  transformation: SurfaceTransformation,
  modifier: Modifier = Modifier,
  onConfirm: (Boolean) -> Unit
) {
  val timeStr = String.format(Locale.getDefault(), "%02d:%02d", item.hour, item.minute)
  val isEarly = LocalTime.now().isBefore(LocalTime.of(item.hour, item.minute).minusMinutes(15))

  Card(
    onClick = { if (!item.allTakenToday) onConfirm(isEarly) },
    transformation = transformation,
    colors = CardDefaults.cardColors(
      containerColor = if (item.allTakenToday) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.surfaceContainer
      }
    ),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = timeStr,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = if (item.allTakenToday) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        )
        Text(
          text = item.title,
          style = MaterialTheme.typography.labelMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          color = MaterialTheme.colorScheme.onSurface
        )
      }

      val medText = item.medications.joinToString(" · ") { "${it.name} ${it.dosage}" }
      if (medText.isNotEmpty()) {
        Text(
          text = medText,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      if (item.allTakenToday) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.20f))
            .padding(vertical = 6.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = "Eingenommen",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.tertiary
          )
        }
      } else {
        Button(
          onClick = { onConfirm(isEarly) },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
          )
        ) {
          Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = if (isEarly) "Früher nehmen" else "Eingenommen",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@Composable
private fun WearStandaloneMedChip(
  med: WearMedicationSummary,
  transformation: SurfaceTransformation,
  modifier: Modifier = Modifier,
  onTake: () -> Unit
) {
  FilledTonalButton(
    onClick = onTake,
    transformation = transformation,
    modifier = modifier
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(Color(med.colorHex))
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = "${med.name} (${med.dosage})",
      fontSize = 12.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}
