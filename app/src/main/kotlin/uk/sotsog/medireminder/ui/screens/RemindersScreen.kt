package uk.sotsog.medireminder.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import java.util.Locale
import uk.sotsog.medireminder.data.local.IntakeLogEntity
import uk.sotsog.medireminder.data.local.MedicationEntity
import uk.sotsog.medireminder.data.local.ReminderEntity
import uk.sotsog.medireminder.data.local.ReminderWithMedications
import uk.sotsog.medireminder.shared.IntakeStatus
import uk.sotsog.medireminder.shared.ReminderType
import uk.sotsog.medireminder.ui.components.GlassBadge
import uk.sotsog.medireminder.ui.components.GlassCard
import uk.sotsog.medireminder.ui.components.WeekdaySelectorRow
import uk.sotsog.medireminder.ui.components.fadingVerticalEdges
import uk.sotsog.medireminder.ui.components.formatDaysMask

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
  reminders: List<ReminderWithMedications>,
  medications: List<MedicationEntity>,
  todayLogs: List<IntakeLogEntity>,
  currentStreakDays: Int,
  onSaveReminder: (ReminderEntity, List<Long>) -> Unit,
  onDeleteReminder: (ReminderEntity) -> Unit,
  onToggleReminder: (Long, Boolean) -> Unit,
  onConfirmMedication: (Long, Long?, Boolean) -> Unit,
  onUndoMedication: (Long, Long?) -> Unit,
  onConfirmAllInReminder: (Long, Boolean) -> Unit
) {
  var editingReminder by remember { mutableStateOf<ReminderWithMedications?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  val takenPairs = remember(todayLogs) {
    todayLogs.filter { it.status != IntakeStatus.SKIPPED }
      .map { it.medicationId to it.reminderId }
      .toSet()
  }
  val takenMedIds = remember(todayLogs) {
    todayLogs.filter { it.status != IntakeStatus.SKIPPED }
      .map { it.medicationId }
      .toSet()
  }

  val activeReminders = reminders.filter { it.reminder.isEnabled }
  val totalPlanned = activeReminders.sumOf { it.medications.size }
  val totalTaken = activeReminders.sumOf { r ->
    r.medications.count { m -> (m.id to r.reminder.id) in takenPairs || m.id in takenMedIds }
  }
  val progress = if (totalPlanned > 0) totalTaken.toFloat() / totalPlanned.toFloat() else 1f

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .fadingVerticalEdges(topFade = 24.dp, bottomFade = 104.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 128.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
          Text(
            text = "MediMinder",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "Deine heutigen Erinnerungen & Schnell-Einnahme",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      // Today Progress Hero Card
      item {
        GlassCard(
          accentColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Heute im Blick",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = if (totalPlanned == 0) {
                  "Noch keine Medikamente geplant"
                } else if (totalTaken >= totalPlanned) {
                  "Alles für heute eingenommen!"
                } else {
                  "$totalTaken von $totalPlanned Einnahmen bestätigt"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassBadge(
                  text = "Serie: $currentStreakDays Tage",
                  color = MaterialTheme.colorScheme.tertiary
                )
                GlassBadge(
                  text = "${(progress * 100).toInt()}%",
                  color = MaterialTheme.colorScheme.primary
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            ProgressRing(progress = progress, modifier = Modifier.size(72.dp))
          }
        }
      }

      if (reminders.isEmpty()) {
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Noch keine Reminder angelegt",
                style = MaterialTheme.typography.titleMedium
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Tippe auf + um Zeiten & Medikamente zu verbinden.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      items(reminders, key = { it.reminder.id }) { item ->
        ReminderCard(
          item = item,
          takenPairs = takenPairs,
          takenMedIds = takenMedIds,
          onEdit = {
            editingReminder = item
            showEditor = true
          },
          onToggleEnabled = { enabled -> onToggleReminder(item.reminder.id, enabled) },
          onToggleMedication = { medId, isTaken, isEarly ->
            if (isTaken) {
              onUndoMedication(medId, item.reminder.id)
            } else {
              onConfirmMedication(medId, item.reminder.id, isEarly)
            }
          },
          onConfirmAll = { isEarly -> onConfirmAllInReminder(item.reminder.id, isEarly) }
        )
      }
    }

    FloatingActionButton(
      onClick = {
        editingReminder = null
        showEditor = true
      },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 104.dp)
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Neuer Reminder")
    }
  }

  if (showEditor) {
    ReminderEditorSheet(
      initial = editingReminder,
      allMedications = medications,
      onDismiss = { showEditor = false },
      onSave = { reminder, medIds ->
        onSaveReminder(reminder, medIds)
        showEditor = false
      },
      onDelete = { reminder ->
        onDeleteReminder(reminder)
        showEditor = false
      }
    )
  }
}

@Composable
private fun ProgressRing(progress: Float, modifier: Modifier = Modifier) {
  val primary = MaterialTheme.colorScheme.primary
  val track = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
      drawArc(
        color = track,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = stroke
      )
      drawArc(
        color = primary,
        startAngle = -90f,
        sweepAngle = 360f * progress.coerceIn(0f, 1f),
        useCenter = false,
        style = stroke
      )
    }
    Text(
      text = "${(progress * 100).toInt()}%",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface
    )
  }
}

@Composable
private fun ReminderCard(
  item: ReminderWithMedications,
  takenPairs: Set<Pair<Long, Long?>>,
  takenMedIds: Set<Long>,
  onEdit: () -> Unit,
  onToggleEnabled: (Boolean) -> Unit,
  onToggleMedication: (Long, Boolean, Boolean) -> Unit,
  onConfirmAll: (Boolean) -> Unit
) {
  val reminder = item.reminder
  val timeFormatted = String.format(Locale.getDefault(), "%02d:%02d", reminder.hour, reminder.minute)
  val now = LocalTime.now()
  val scheduledTime = LocalTime.of(reminder.hour, reminder.minute)
  val isEarlyWindow = now.isBefore(scheduledTime.minusMinutes(15))

  val allTaken = item.medications.isNotEmpty() && item.medications.all { med ->
    (med.id to reminder.id) in takenPairs || med.id in takenMedIds
  }

  GlassCard(
    modifier = Modifier.fillMaxWidth(),
    accentColor = if (allTaken) MaterialTheme.colorScheme.tertiary else null,
    onClick = onEdit
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = timeFormatted,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = if (reminder.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = reminder.title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
            Text(
              text = formatDaysMask(reminder.daysOfWeekMask),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onEdit) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Bearbeiten",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp)
            )
          }
          Switch(
            checked = reminder.isEnabled,
            onCheckedChange = onToggleEnabled
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Reminder type pill
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Icon(
            imageVector = reminderTypeIcon(reminder.reminderType),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = reminder.reminderType.labelDe,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary
          )
        }
        if (allTaken) {
          GlassBadge(text = "Erledigt", color = MaterialTheme.colorScheme.tertiary)
        } else if (isEarlyWindow && item.medications.isNotEmpty()) {
          GlassBadge(text = "Früher einnehmbar", color = MaterialTheme.colorScheme.primary)
        }
      }

      if (item.medications.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          item.medications.forEach { med ->
            val isTaken = (med.id to reminder.id) in takenPairs || med.id in takenMedIds
            val checkBg by animateColorAsState(
              targetValue = if (isTaken) MaterialTheme.colorScheme.tertiary else Color.Transparent,
              label = "medCheckBg"
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f))
                .clickable { onToggleMedication(med.id, isTaken, isEarlyWindow) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(med.colorHex))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = med.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (isTaken) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (isTaken) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "${med.dosage} · ${med.form.labelDe}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(checkBg)
                  .border(
                    width = 1.5.dp,
                    color = if (isTaken) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                  ),
                contentAlignment = Alignment.Center
              ) {
                if (isTaken) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Eingenommen",
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
          }
        }

        if (!allTaken && reminder.isEnabled) {
          Spacer(modifier = Modifier.height(12.dp))
          FilledTonalButton(
            onClick = { onConfirmAll(isEarlyWindow) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
          ) {
            Icon(
              imageVector = if (isEarlyWindow) Icons.Rounded.CheckCircle else Icons.Rounded.DoneAll,
              contentDescription = null,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isEarlyWindow) "Jetzt schon einnehmen" else "Alle als eingenommen bestätigen"
            )
          }
        }
      } else {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Tippe zum Bearbeiten, um Medikamente hinzuzufügen.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

fun reminderTypeIcon(type: ReminderType): ImageVector = when (type) {
  ReminderType.NOTIFICATION -> Icons.Rounded.NotificationsActive
  ReminderType.VIBRATION_ONLY -> Icons.Rounded.Vibration
  ReminderType.ALARM -> Icons.Rounded.Alarm
  ReminderType.SILENT -> Icons.Rounded.NotificationsOff
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderEditorSheet(
  initial: ReminderWithMedications?,
  allMedications: List<MedicationEntity>,
  onDismiss: () -> Unit,
  onSave: (ReminderEntity, List<Long>) -> Unit,
  onDelete: (ReminderEntity) -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember { mutableStateOf(initial?.reminder?.title ?: "") }
  var hour by remember { mutableIntStateOf(initial?.reminder?.hour ?: 8) }
  var minute by remember { mutableIntStateOf(initial?.reminder?.minute ?: 0) }
  var daysMask by remember { mutableIntStateOf(initial?.reminder?.daysOfWeekMask ?: 0b1111111) }
  var reminderType by remember { mutableStateOf(initial?.reminder?.reminderType ?: ReminderType.NOTIFICATION) }
  var selectedMedIds by remember {
    mutableStateOf(initial?.medications?.map { it.id }?.toSet() ?: emptySet())
  }
  var showTimeDialog by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (initial == null) "Neuer Reminder" else "Reminder bearbeiten",
          style = MaterialTheme.typography.headlineSmall
        )
        if (initial != null) {
          IconButton(onClick = { onDelete(initial.reminder) }) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = "Löschen",
              tint = MaterialTheme.colorScheme.error
            )
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Bezeichnung (z.B. Morgen-Routine)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
      )

      // Time Selector
      GlassCard(
        onClick = { showTimeDialog = true },
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text("Uhrzeit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
              text = String.format(Locale.getDefault(), "%02d:%02d Uhr", hour, minute),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.primary
            )
          }
          OutlinedButton(onClick = { showTimeDialog = true }) {
            Text("Ändern")
          }
        }
      }

      // Weekdays
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Wochentage", style = MaterialTheme.typography.titleMedium)
        WeekdaySelectorRow(mask = daysMask, onMaskChange = { daysMask = it })
      }

      // Reminder Type
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Art des Reminders", style = MaterialTheme.typography.titleMedium)
        ReminderType.entries.forEach { type ->
          val selected = type == reminderType
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
              )
              .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
              )
              .clickable { reminderType = type }
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = reminderTypeIcon(type),
              contentDescription = null,
              tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(type.labelDe, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
              Text(type.subtitleDe, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }

      // Attach Medications
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Medikamente zuordnen", style = MaterialTheme.typography.titleMedium)
        if (allMedications.isEmpty()) {
          Text(
            text = "Lege zuerst Medikamente im Medikamente-Tab an.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        } else {
          allMedications.forEach { med ->
            val checked = med.id in selectedMedIds
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .clickable {
                  selectedMedIds = if (checked) selectedMedIds - med.id else selectedMedIds + med.id
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = {
                  selectedMedIds = if (it) selectedMedIds + med.id else selectedMedIds - med.id
                }
              )
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(Color(med.colorHex))
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(med.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("${med.dosage} · ${med.form.labelDe}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text("Abbrechen")
        }
        Button(
          onClick = {
            val cleanTitle = title.trim().ifEmpty {
              String.format(Locale.getDefault(), "Erinnerung %02d:%02d", hour, minute)
            }
            val entity = (initial?.reminder ?: ReminderEntity(
              title = cleanTitle,
              hour = hour,
              minute = minute
            )).copy(
              title = cleanTitle,
              hour = hour,
              minute = minute,
              daysOfWeekMask = daysMask,
              reminderType = reminderType
            )
            onSave(entity, selectedMedIds.toList())
          },
          modifier = Modifier.weight(1f)
        ) {
          Text("Speichern")
        }
      }
    }
  }

  if (showTimeDialog) {
    val timePickerState = rememberTimePickerState(
      initialHour = hour,
      initialMinute = minute,
      is24Hour = true
    )
    AlertDialog(
      onDismissRequest = { showTimeDialog = false },
      title = { Text("Uhrzeit wählen") },
      text = { TimePicker(state = timePickerState) },
      confirmButton = {
        TextButton(onClick = {
          hour = timePickerState.hour
          minute = timePickerState.minute
          showTimeDialog = false
        }) {
          Text("Übernehmen")
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimeDialog = false }) {
          Text("Abbrechen")
        }
      }
    )
  }
}
