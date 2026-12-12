package uk.sotsog.medireminder.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import uk.sotsog.medireminder.data.local.IntakeLogEntity
import uk.sotsog.medireminder.data.local.MedicationEntity
import uk.sotsog.medireminder.shared.FrequencyType
import uk.sotsog.medireminder.shared.IntakeStatus
import uk.sotsog.medireminder.shared.MedicationForm
import uk.sotsog.medireminder.ui.components.GlassBadge
import uk.sotsog.medireminder.ui.components.GlassCard
import uk.sotsog.medireminder.ui.components.WeekdaySelectorRow
import uk.sotsog.medireminder.ui.components.fadingVerticalEdges
import uk.sotsog.medireminder.ui.theme.MedicationColorPalette

@Composable
fun MedicationsScreen(
  medications: List<MedicationEntity>,
  todayLogs: List<IntakeLogEntity>,
  onSaveMedication: (MedicationEntity) -> Unit,
  onDeleteMedication: (MedicationEntity) -> Unit,
  onQuickTakeMedication: (Long) -> Unit
) {
  var editingMed by remember { mutableStateOf<MedicationEntity?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  val takenCountByMed = remember(todayLogs) {
    todayLogs.filter { it.status != IntakeStatus.SKIPPED }
      .groupingBy { it.medicationId }
      .eachCount()
  }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .fadingVerticalEdges(topFade = 24.dp, bottomFade = 104.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 128.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
          Text(
            text = "Medikamente",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )
          Text(
            text = "Dosierung, Häufigkeit & Bestand verwalten",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      if (medications.isEmpty()) {
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(
                imageVector = Icons.Rounded.Medication,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text("Keine Medikamente vorhanden", style = MaterialTheme.typography.titleMedium)
              Text(
                text = "Füge dein erstes Medikament mit + hinzu.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      items(medications, key = { it.id }) { med ->
        val takenToday = takenCountByMed[med.id] ?: 0
        val accent = Color(med.colorHex)

        GlassCard(
          modifier = Modifier.fillMaxWidth(),
          accentColor = accent,
          onClick = {
            editingMed = med
            showEditor = true
          }
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Medication,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = med.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = "${med.dosage} · ${med.form.labelDe}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }

              FilledTonalButton(
                onClick = { onQuickTakeMedication(med.id) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp)
              ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (takenToday > 0) "Nochmal" else "Einnehmen")
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val freqLabel = if (med.frequencyType == FrequencyType.EVERY_X_DAYS) {
                "Alle ${med.intervalDays} Tage"
              } else {
                med.frequencyType.labelDe
              }
              GlassBadge(text = freqLabel, color = accent)
              if (med.stockCount != null) {
                val stockColor = if (med.stockCount <= 7) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                GlassBadge(text = "Vorrat: ${med.stockCount}", color = stockColor)
              }
              if (takenToday > 0) {
                GlassBadge(text = "Heute: ${takenToday}×", color = MaterialTheme.colorScheme.tertiary)
              }
            }

            if (med.notes.isNotBlank()) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = med.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = {
        editingMed = null
        showEditor = true
      },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 20.dp, bottom = 104.dp)
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Medikament hinzufügen")
    }
  }

  if (showEditor) {
    MedicationEditorSheet(
      initial = editingMed,
      onDismiss = { showEditor = false },
      onSave = { med ->
        onSaveMedication(med)
        showEditor = false
      },
      onDelete = { med ->
        onDeleteMedication(med)
        showEditor = false
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MedicationEditorSheet(
  initial: MedicationEntity?,
  onDismiss: () -> Unit,
  onSave: (MedicationEntity) -> Unit,
  onDelete: (MedicationEntity) -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var dosage by remember { mutableStateOf(initial?.dosage ?: "") }
  var form by remember { mutableStateOf(initial?.form ?: MedicationForm.TABLET) }
  var frequencyType by remember { mutableStateOf(initial?.frequencyType ?: FrequencyType.DAILY) }
  var intervalDays by remember { mutableIntStateOf(initial?.intervalDays ?: 2) }
  var daysMask by remember { mutableIntStateOf(initial?.daysOfWeekMask ?: 0b1111111) }
  var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: MedicationColorPalette.first()) }
  var stockText by remember { mutableStateOf(initial?.stockCount?.toString() ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }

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
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (initial == null) "Neues Medikament" else "Medikament bearbeiten",
          style = MaterialTheme.typography.headlineSmall
        )
        if (initial != null) {
          IconButton(onClick = { onDelete(initial) }) {
            Icon(Icons.Rounded.Delete, contentDescription = "Löschen", tint = MaterialTheme.colorScheme.error)
          }
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Name (z.B. Ibuprofen, Vitamin D3)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
      )

      OutlinedTextField(
        value = dosage,
        onValueChange = { dosage = it },
        label = { Text("Dosierung (z.B. 400 mg, 1 Tablette)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
      )

      // Form
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Darreichungsform", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          MedicationForm.entries.forEach { f ->
            FilterChip(
              selected = form == f,
              onClick = { form = f },
              label = { Text(f.labelDe) }
            )
          }
        }
      }

      // Frequency
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Häufigkeit", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FrequencyType.entries.forEach { freq ->
            FilterChip(
              selected = frequencyType == freq,
              onClick = { frequencyType = freq },
              label = { Text(freq.labelDe) }
            )
          }
        }
        if (frequencyType == FrequencyType.SPECIFIC_DAYS) {
          Spacer(modifier = Modifier.height(6.dp))
          WeekdaySelectorRow(mask = daysMask, onMaskChange = { daysMask = it })
        }
        if (frequencyType == FrequencyType.EVERY_X_DAYS) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Text("Intervall (Tage):")
            OutlinedButton(onClick = { if (intervalDays > 2) intervalDays-- }) { Text("-") }
            Text("$intervalDays", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { if (intervalDays < 30) intervalDays++ }) { Text("+") }
          }
        }
      }

      // Color Swatches
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Farbe", style = MaterialTheme.typography.titleMedium)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          MedicationColorPalette.forEach { swatch ->
            val selected = swatch == colorHex
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(swatch))
                .border(
                  width = if (selected) 3.dp else 0.dp,
                  color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                  shape = CircleShape
                )
                .clickable { colorHex = swatch }
            )
          }
        }
      }

      OutlinedTextField(
        value = stockText,
        onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
        label = { Text("Vorrat / Stückzahl (optional)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
      )

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Hinweise (z.B. nach dem Essen)") },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        minLines = 2
      )

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text("Abbrechen")
        }
        Button(
          onClick = {
            if (name.isBlank()) return@Button
            val entity = (initial ?: MedicationEntity(
              name = name.trim(),
              dosage = dosage.trim().ifEmpty { "1 ${form.unitDe}" }
            )).copy(
              name = name.trim(),
              dosage = dosage.trim().ifEmpty { "1 ${form.unitDe}" },
              form = form,
              frequencyType = frequencyType,
              intervalDays = intervalDays,
              daysOfWeekMask = daysMask,
              colorHex = colorHex,
              stockCount = stockText.toIntOrNull(),
              notes = notes.trim()
            )
            onSave(entity)
          },
          enabled = name.isNotBlank(),
          modifier = Modifier.weight(1f)
        ) {
          Text("Speichern")
        }
      }
    }
  }
}
