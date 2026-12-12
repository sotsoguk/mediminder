package uk.sotsog.medireminder.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import uk.sotsog.medireminder.data.local.IntakeLogWithMedication
import uk.sotsog.medireminder.data.repository.DailyAdherencePoint
import uk.sotsog.medireminder.data.repository.StatisticsSummary
import uk.sotsog.medireminder.data.repository.StatsRange
import uk.sotsog.medireminder.shared.IntakeStatus
import uk.sotsog.medireminder.ui.components.GlassBadge
import uk.sotsog.medireminder.ui.components.GlassCard
import uk.sotsog.medireminder.ui.components.fadingVerticalEdges

private val LogDateFormatter = DateTimeFormatter.ofPattern("dd.MM. · HH:mm")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatisticsScreen(
  selectedRange: StatsRange,
  summary: StatisticsSummary?,
  recentLogs: List<IntakeLogWithMedication>,
  onSelectRange: (StatsRange) -> Unit
) {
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
          text = "Langzeitstatistik",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground
        )
        Text(
          text = "Einnahmetreue, Serien & Verlauf",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }

    // Range Selector
    item {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        StatsRange.entries.forEach { range ->
          FilterChip(
            selected = range == selectedRange,
            onClick = { onSelectRange(range) },
            label = { Text(range.labelDe) }
          )
        }
      }
    }

    if (summary != null) {
      // KPI Summary Card
      item {
        GlassCard(
          accentColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              StatMetric("Einnahmetreue", "${summary.adherencePercent}%", MaterialTheme.colorScheme.primary)
              StatMetric("Aktuelle Serie", "${summary.currentStreakDays} T.", MaterialTheme.colorScheme.tertiary)
              StatMetric("Rekord-Serie", "${summary.bestStreakDays} T.", MaterialTheme.colorScheme.secondary)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              GlassBadge(text = "Eingenommen: ${summary.totalTaken}", color = MaterialTheme.colorScheme.primary)
              GlassBadge(text = "Früher: ${summary.totalEarly}", color = MaterialTheme.colorScheme.tertiary)
              if (summary.totalLate > 0) {
                GlassBadge(text = "Spät: ${summary.totalLate}", color = Color(0xFFFFB74D))
              }
            }
          }
        }
      }

      // Adherence Bar Chart
      item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Täglicher Verlauf (${summary.range.labelDe})",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
            AdherenceBarChart(
              points = summary.dailyPoints.takeLast(30),
              modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              val first = summary.dailyPoints.takeLast(30).firstOrNull()?.date?.format(DateTimeFormatter.ofPattern("dd.MM.")) ?: ""
              val last = summary.dailyPoints.lastOrNull()?.date?.format(DateTimeFormatter.ofPattern("dd.MM.")) ?: ""
              Text(first, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text("100% Ziel", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
              Text(last, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }

      // 28-Day Heatmap Grid
      item {
        val last28 = summary.dailyPoints.takeLast(28)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              "Aktivitäts-Heatmap (letzte ${last28.size} Tage)",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
            val rows = last28.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              rows.forEach { week ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  week.forEach { point ->
                    val pct = point.adherencePercent
                    val tileColor = when {
                      pct >= 90 -> MaterialTheme.colorScheme.primary
                      pct >= 50 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.52f)
                      pct > 0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                      else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    }
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1.4f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tileColor)
                    )
                  }
                  repeat(7 - week.size) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }

      // Per Medication Breakdown
      if (summary.perMedication.isNotEmpty()) {
        item {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                "Pro Medikament",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
              )
              summary.perMedication.forEach { stat ->
                val medColor = Color(stat.medication.colorHex)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier = Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(medColor)
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = "${stat.medication.name} (${stat.medication.dosage})",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                      )
                    }
                    Text(
                      text = "${stat.adherencePercent}% (${stat.takenCount}×)",
                      style = MaterialTheme.typography.labelLarge,
                      color = medColor
                    )
                  }
                  LinearProgressIndicator(
                    progress = { (stat.adherencePercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(7.dp)
                      .clip(RoundedCornerShape(50)),
                    color = medColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                  )
                }
              }
            }
          }
        }
      }
    }

    // Recent Logs
    item {
      Text(
        text = "Letzte Einnahmen",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
      )
    }

    items(recentLogs.take(20), key = { it.log.id }) { entry ->
      val medName = entry.medication?.name ?: "Medikament"
      val medColor = Color(entry.medication?.colorHex ?: 0xFF4ECDC4)
      val formattedTime = Instant.ofEpochMilli(entry.log.takenAtMillis)
        .atZone(ZoneId.systemDefault())
        .format(LogDateFormatter)
      val sourceLabel = when (entry.log.source) {
        "WEAR" -> "Watch"
        "WIDGET" -> "Widget"
        "NOTIFICATION" -> "Hinweis"
        else -> "App"
      }

      GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(medColor)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = medName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "$formattedTime · ${entry.log.dosageTaken}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassBadge(
              text = entry.log.status.labelDe,
              color = when (entry.log.status) {
                IntakeStatus.TAKEN_EARLY -> MaterialTheme.colorScheme.tertiary
                IntakeStatus.TAKEN_LATE -> Color(0xFFFFB74D)
                IntakeStatus.SKIPPED -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
              }
            )
            GlassBadge(text = sourceLabel, color = MaterialTheme.colorScheme.secondary)
          }
        }
      }
    }
  }
}

@Composable
private fun StatMetric(label: String, value: String, color: Color) {
  Column {
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
      color = color
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}

@Composable
private fun AdherenceBarChart(
  points: List<DailyAdherencePoint>,
  modifier: Modifier = Modifier
) {
  val primary = MaterialTheme.colorScheme.primary
  val tertiary = MaterialTheme.colorScheme.tertiary
  val track = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)

  Canvas(modifier = modifier) {
    if (points.isEmpty()) return@Canvas
    val spacing = 5.dp.toPx()
    val totalSpacing = spacing * (points.size - 1).coerceAtLeast(0)
    val barWidth = ((size.width - totalSpacing) / points.size).coerceAtLeast(3.dp.toPx())

    points.forEachIndexed { idx, point ->
      val x = idx * (barWidth + spacing)
      val ratio = (point.adherencePercent / 100f).coerceIn(0f, 1f)
      val barHeight = (size.height * ratio).coerceAtLeast(if (ratio > 0f) 6.dp.toPx() else 0f)

      // Background track
      drawRoundRect(
        color = track,
        topLeft = Offset(x, 0f),
        size = Size(barWidth, size.height),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
      )
      // Value bar
      if (barHeight > 0f) {
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(primary, tertiary)),
          topLeft = Offset(x, size.height - barHeight),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
      }
    }
  }
}
