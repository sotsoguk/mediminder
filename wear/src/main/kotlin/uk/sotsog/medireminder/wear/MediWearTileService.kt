package uk.sotsog.medireminder.wear

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.util.Locale
import kotlinx.coroutines.runBlocking

class MediWearTileService : TileService() {

  override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
    val store = WearSnapshotStore(applicationContext)
    val snapshot = runBlocking { store.getSnapshotOnce() }

    val nextReminder = snapshot?.reminders?.firstOrNull { !it.allTakenToday }
      ?: snapshot?.reminders?.firstOrNull()

    val headline = if (nextReminder != null) {
      String.format(Locale.getDefault(), "%02d:%02d · %s", nextReminder.hour, nextReminder.minute, nextReminder.title)
    } else {
      "MediMinder"
    }

    val subtitle = when {
      nextReminder == null -> "Tippen zum Synchronisieren"
      nextReminder.allTakenToday -> "Alles eingenommen ✓"
      else -> nextReminder.medications.joinToString(", ") { it.name }.ifEmpty { "Einnahme bestätigen" }
    }

    val launchAction = ActionBuilders.LaunchAction.Builder()
      .setAndroidActivity(
        ActionBuilders.AndroidActivity.Builder()
          .setPackageName(packageName)
          .setClassName(WearMainActivity::class.java.name)
          .build()
      )
      .build()

    val clickable = ModifiersBuilders.Clickable.Builder()
      .setId("open_app")
      .setOnClick(launchAction)
      .build()

    val column = LayoutElementBuilders.Column.Builder()
      .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
      .addContent(
        LayoutElementBuilders.Text.Builder()
          .setText("MediMinder")
          .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
              .setSize(androidx.wear.protolayout.DimensionBuilders.sp(13f))
              .setColor(argb(0xFF67E8F9.toInt()))
              .build()
          )
          .build()
      )
      .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(8f)).build())
      .addContent(
        LayoutElementBuilders.Text.Builder()
          .setText(headline)
          .setMaxLines(1)
          .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
              .setSize(androidx.wear.protolayout.DimensionBuilders.sp(17f))
              .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
              .setColor(argb(0xFFE6EDF7.toInt()))
              .build()
          )
          .build()
      )
      .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(4f)).build())
      .addContent(
        LayoutElementBuilders.Text.Builder()
          .setText(subtitle)
          .setMaxLines(2)
          .setFontStyle(
            LayoutElementBuilders.FontStyle.Builder()
              .setSize(androidx.wear.protolayout.DimensionBuilders.sp(13f))
              .setColor(argb(0xFFA9B7D0.toInt()))
              .build()
          )
          .build()
      )
      .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(12f)).build())
      .addContent(
        LayoutElementBuilders.Box.Builder()
          .setModifiers(
            ModifiersBuilders.Modifiers.Builder()
              .setBackground(
                ModifiersBuilders.Background.Builder()
                  .setColor(argb(0xFF67E8F9.toInt()))
                  .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(18f)).build())
                  .build()
              )
              .setPadding(
                ModifiersBuilders.Padding.Builder()
                  .setStart(dp(16f))
                  .setEnd(dp(16f))
                  .setTop(dp(8f))
                  .setBottom(dp(8f))
                  .build()
              )
              .setClickable(clickable)
              .build()
          )
          .addContent(
            LayoutElementBuilders.Text.Builder()
              .setText(if (nextReminder?.allTakenToday == true) "Übersicht" else "Jetzt nehmen")
              .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                  .setSize(androidx.wear.protolayout.DimensionBuilders.sp(13f))
                  .setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
                  .setColor(argb(0xFF00363D.toInt()))
                  .build()
              )
              .build()
          )
          .build()
      )
      .build()

    val root = LayoutElementBuilders.Box.Builder()
      .setWidth(expand())
      .setHeight(expand())
      .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
      .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
      .setModifiers(
        ModifiersBuilders.Modifiers.Builder()
          .setBackground(
            ModifiersBuilders.Background.Builder()
              .setColor(argb(0xFF090D16.toInt()))
              .build()
          )
          .setPadding(ModifiersBuilders.Padding.Builder().setAll(dp(16f)).build())
          .setClickable(clickable)
          .build()
      )
      .addContent(column)
      .build()

    val layout = LayoutElementBuilders.Layout.Builder().setRoot(root).build()
    val timeline = TimelineBuilders.Timeline.Builder()
      .addTimelineEntry(TimelineBuilders.TimelineEntry.Builder().setLayout(layout).build())
      .build()

    val tile = TileBuilders.Tile.Builder()
      .setResourcesVersion("1")
      .setFreshnessIntervalMillis(15 * 60 * 1000L)
      .setTileTimeline(timeline)
      .build()

    return Futures.immediateFuture(tile)
  }

  override fun onTileResourcesRequest(
    requestParams: RequestBuilders.ResourcesRequest
  ): ListenableFuture<ResourceBuilders.Resources> {
    return Futures.immediateFuture(
      ResourceBuilders.Resources.Builder().setVersion("1").build()
    )
  }
}
