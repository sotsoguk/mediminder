package uk.sotsog.medireminder.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.util.Locale
import uk.sotsog.medireminder.MainActivity
import uk.sotsog.medireminder.MediReminderApplication
import uk.sotsog.medireminder.R
import uk.sotsog.medireminder.reminder.NotificationHelper
import uk.sotsog.medireminder.shared.WearReminderItem
import uk.sotsog.medireminder.shared.WearSyncSnapshot

private val KeyReminderId = ActionParameters.Key<Long>("reminder_id")

class MediGlanceWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(
    setOf(COMPACT_SIZE, MEDIUM_SIZE, LARGE_SIZE)
  )

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val app = context.applicationContext as? MediReminderApplication
    val snapshot = app?.repository?.buildWearSyncSnapshot()

    provideContent {
      val size = LocalSize.current
      when {
        size.width < 200.dp || size.height < 95.dp -> CompactWidget(snapshot)
        size.height < 165.dp -> MediumWidget(snapshot)
        else -> LargeWidget(snapshot)
      }
    }
  }

  /**
   * Compact (e.g. 2x1 / 2x2): Shows ONLY the next open reminder time (e.g. 21:00)
   * and a clean round checkmark icon button — zero text clutter or ellipsis.
   */
  @Composable
  private fun CompactWidget(snapshot: WearSyncSnapshot?) {
    val glassBg = ColorProvider(Color(0xD60D1524))
    val primary = ColorProvider(Color(0xFF72E8F8))
    val tertiary = ColorProvider(Color(0xFF63E6BE))
    val textPrimary = ColorProvider(Color(0xFFEAF1FA))
    val textSecondary = ColorProvider(Color(0xFFB0C0DA))

    val nextOpen = snapshot?.reminders?.firstOrNull { !it.allTakenToday }
    val allDone = snapshot != null && snapshot.reminders.isNotEmpty() && nextOpen == null

    Row(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(24.dp)
        .background(glassBg)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = GlanceModifier
          .defaultWeight()
          .clickable(actionStartActivity<MainActivity>())
      ) {
        if (nextOpen != null) {
          val timeStr = String.format(Locale.getDefault(), "%02d:%02d", nextOpen.hour, nextOpen.minute)
          Text(
            text = timeStr,
            style = TextStyle(color = textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
          )
          val count = nextOpen.medications.size
          if (count > 0) {
            Text(
              text = if (count == 1) "1 Med." else "$count Med.",
              style = TextStyle(color = textSecondary, fontSize = 11.sp),
              maxLines = 1
            )
          }
        } else if (allDone) {
          Text(
            text = "100%",
            style = TextStyle(color = tertiary, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
          )
          Text(
            text = "Erledigt",
            style = TextStyle(color = textSecondary, fontSize = 11.sp),
            maxLines = 1
          )
        } else {
          Text(
            text = "--:--",
            style = TextStyle(color = textSecondary, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
          )
        }
      }

      if (nextOpen != null) {
        Spacer(modifier = GlanceModifier.width(8.dp))
        CheckIconButton(
          reminderId = nextOpen.reminderId,
          isDone = false,
          primary = primary,
          tertiary = tertiary
        )
      } else if (allDone) {
        Spacer(modifier = GlanceModifier.width(8.dp))
        Box(
          modifier = GlanceModifier
            .size(40.dp)
            .cornerRadius(20.dp)
            .background(tertiary)
            .clickable(actionStartActivity<MainActivity>()),
          contentAlignment = Alignment.Center
        ) {
          Image(
            provider = ImageProvider(R.drawable.ic_widget_check),
            contentDescription = "Erledigt",
            modifier = GlanceModifier.size(20.dp)
          )
        }
      }
    }
  }

  /**
   * Medium (e.g. 4x1 / 3x2): Next timer with time, clean single-line title, and check icon button.
   */
  @Composable
  private fun MediumWidget(snapshot: WearSyncSnapshot?) {
    val glassBg = ColorProvider(Color(0xD60D1524))
    val cardBg = ColorProvider(Color(0x22E8F1FF))
    val primary = ColorProvider(Color(0xFF72E8F8))
    val tertiary = ColorProvider(Color(0xFF63E6BE))
    val textPrimary = ColorProvider(Color(0xFFEAF1FA))
    val textSecondary = ColorProvider(Color(0xFFB0C0DA))

    val nextOpen = snapshot?.reminders?.firstOrNull { !it.allTakenToday }
      ?: snapshot?.reminders?.firstOrNull()

    Box(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(24.dp)
        .background(glassBg)
        .padding(12.dp),
      contentAlignment = Alignment.Center
    ) {
      if (nextOpen == null) {
        Text(
          text = "Keine Reminder für heute",
          style = TextStyle(color = textSecondary, fontSize = 13.sp),
          modifier = GlanceModifier.clickable(actionStartActivity<MainActivity>())
        )
      } else {
        WidgetReminderRow(
          item = nextOpen,
          cardBg = cardBg,
          primary = primary,
          tertiary = tertiary,
          textPrimary = textPrimary,
          textSecondary = textSecondary
        )
      }
    }
  }

  /**
   * Large (e.g. 4x2+): Compact header + up to 3 clean reminder rows with icon-only confirm buttons.
   */
  @Composable
  private fun LargeWidget(snapshot: WearSyncSnapshot?) {
    val glassBg = ColorProvider(Color(0xD60D1524))
    val cardBg = ColorProvider(Color(0x22E8F1FF))
    val primary = ColorProvider(Color(0xFF72E8F8))
    val tertiary = ColorProvider(Color(0xFF63E6BE))
    val textPrimary = ColorProvider(Color(0xFFEAF1FA))
    val textSecondary = ColorProvider(Color(0xFFB0C0DA))

    Column(
      modifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(24.dp)
        .background(glassBg)
        .padding(14.dp)
    ) {
      Row(
        modifier = GlanceModifier
          .fillMaxWidth()
          .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "MediMinder",
          style = TextStyle(color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
          modifier = GlanceModifier.defaultWeight()
        )
        Text(
          text = "${snapshot?.todayAdherencePercent ?: 0}%",
          style = TextStyle(color = primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        )
      }

      Spacer(modifier = GlanceModifier.height(10.dp))

      val reminders = snapshot?.reminders.orEmpty()
      if (reminders.isEmpty()) {
        Box(
          modifier = GlanceModifier
            .fillMaxWidth()
            .defaultWeight()
            .clickable(actionStartActivity<MainActivity>()),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "Keine Reminder für heute",
            style = TextStyle(color = textSecondary, fontSize = 13.sp)
          )
        }
      } else {
        reminders.take(3).forEach { item ->
          WidgetReminderRow(
            item = item,
            cardBg = cardBg,
            primary = primary,
            tertiary = tertiary,
            textPrimary = textPrimary,
            textSecondary = textSecondary
          )
          Spacer(modifier = GlanceModifier.height(8.dp))
        }
      }
    }
  }

  @Composable
  private fun WidgetReminderRow(
    item: WearReminderItem,
    cardBg: ColorProvider,
    primary: ColorProvider,
    tertiary: ColorProvider,
    textPrimary: ColorProvider,
    textSecondary: ColorProvider
  ) {
    val timeStr = String.format(Locale.getDefault(), "%02d:%02d", item.hour, item.minute)
    val subtitle = if (item.medications.isEmpty()) {
      item.title
    } else {
      item.medications.joinToString(", ") { it.name }
    }

    Row(
      modifier = GlanceModifier
        .fillMaxWidth()
        .cornerRadius(16.dp)
        .background(cardBg)
        .padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = GlanceModifier
          .defaultWeight()
          .clickable(actionStartActivity<MainActivity>())
      ) {
        Text(
          text = "$timeStr · ${item.title}",
          style = TextStyle(color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
          maxLines = 1
        )
        Text(
          text = subtitle,
          style = TextStyle(color = textSecondary, fontSize = 11.sp),
          maxLines = 1
        )
      }
      Spacer(modifier = GlanceModifier.width(10.dp))
      CheckIconButton(
        reminderId = item.reminderId,
        isDone = item.allTakenToday,
        primary = primary,
        tertiary = tertiary
      )
    }
  }

  @Composable
  private fun CheckIconButton(
    reminderId: Long,
    isDone: Boolean,
    primary: ColorProvider,
    tertiary: ColorProvider
  ) {
    val bg = if (isDone) tertiary else primary
    Box(
      modifier = GlanceModifier
        .size(40.dp)
        .cornerRadius(20.dp)
        .background(bg)
        .clickable(
          actionRunCallback<QuickTakeWidgetAction>(
            actionParametersOf(KeyReminderId to reminderId)
          )
        ),
      contentAlignment = Alignment.Center
    ) {
      Image(
        provider = ImageProvider(R.drawable.ic_widget_check),
        contentDescription = if (isDone) "Eingenommen" else "Jetzt einnehmen",
        modifier = GlanceModifier.size(20.dp)
      )
    }
  }

  companion object {
    private val COMPACT_SIZE = DpSize(110.dp, 56.dp)
    private val MEDIUM_SIZE = DpSize(220.dp, 100.dp)
    private val LARGE_SIZE = DpSize(250.dp, 180.dp)

    suspend fun updateAllWidgets(context: Context) {
      runCatching {
        if (GlanceAppWidgetManager(context).getGlanceIds(MediGlanceWidget::class.java).isNotEmpty()) {
          MediGlanceWidget().updateAll(context)
        }
      }
    }
  }
}

class QuickTakeWidgetAction : ActionCallback {
  override suspend fun onAction(
    context: Context,
    glanceId: GlanceId,
    parameters: ActionParameters
  ) {
    val reminderId = parameters[KeyReminderId] ?: return
    val app = context.applicationContext as? MediReminderApplication ?: return

    // 1. Write intake to Room immediately
    app.repository.confirmReminderIntake(
      reminderId = reminderId,
      source = "WIDGET"
    )
    NotificationHelper.cancelNotification(context, reminderId)

    // 2. Refresh this widget IMMEDIATELY (do not wait for Wear OS Data Layer)
    MediGlanceWidget().update(context, glanceId)

    // 3. Push Wear OS sync & reschedule alarms asynchronously in background
    app.syncWearAndAlarmsInBackground()
  }
}
