package uk.sotsog.medireminder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uk.sotsog.medireminder.ui.theme.LocalGlassTheme

/**
 * Smoothly fades scrolling content into transparency at the top and bottom edges
 * using offscreen DstIn alpha compositing, so lists melt cleanly under the status
 * bar and floating navigation pill without hard cutoffs.
 */
fun Modifier.fadingVerticalEdges(
  topFade: Dp = 28.dp,
  bottomFade: Dp = 96.dp
): Modifier = this
  .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
  .drawWithContent {
    drawContent()
    val topPx = topFade.toPx().coerceAtMost(size.height / 3f)
    val bottomPx = bottomFade.toPx().coerceAtMost(size.height / 3f)
    if (topPx > 0f) {
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(Color.Transparent, Color.Black),
          startY = 0f,
          endY = topPx
        ),
        topLeft = Offset.Zero,
        size = Size(size.width, topPx),
        blendMode = BlendMode.DstIn
      )
    }
    if (bottomPx > 0f) {
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(Color.Black, Color.Transparent),
          startY = size.height - bottomPx,
          endY = size.height
        ),
        topLeft = Offset(0f, size.height - bottomPx),
        size = Size(size.width, bottomPx),
        blendMode = BlendMode.DstIn
      )
    }
  }

/**
 * Ambient atmospheric gradient background with soft glowing orbs so translucent
 * Material 3 glass surfaces have genuine depth and luminosity.
 */
@Composable
fun GlassBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit
) {
  val glass = LocalGlassTheme.current
  val colors = MaterialTheme.colorScheme

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(colors.background)
  ) {
    if (glass.enabled) {
      val orb1 = colors.primary.copy(alpha = if (glass.isDark) 0.22f else 0.14f)
      val orb2 = colors.secondary.copy(alpha = if (glass.isDark) 0.20f else 0.12f)
      val orb3 = colors.tertiary.copy(alpha = if (glass.isDark) 0.16f else 0.10f)

      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(orb1, Color.Transparent),
            center = Offset(size.width * 0.15f, size.height * 0.12f),
            radius = size.width * 0.78f
          ),
          radius = size.width * 0.78f,
          center = Offset(size.width * 0.15f, size.height * 0.12f)
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(orb2, Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.38f),
            radius = size.width * 0.72f
          ),
          radius = size.width * 0.72f,
          center = Offset(size.width * 0.88f, size.height * 0.38f)
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(orb3, Color.Transparent),
            center = Offset(size.width * 0.32f, size.height * 0.88f),
            radius = size.width * 0.82f
          ),
          radius = size.width * 0.82f,
          center = Offset(size.width * 0.32f, size.height * 0.88f)
        )
      }
    }
    content()
  }
}

/**
 * Frosted glass Material 3 card with harmonious translucent fill and subtle specular border.
 */
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(24.dp),
  accentColor: Color? = null,
  contentPadding: PaddingValues = PaddingValues(18.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit
) {
  val glass = LocalGlassTheme.current
  val colors = MaterialTheme.colorScheme

  val fillBrush = if (glass.enabled) {
    val baseTop = if (glass.isDark) {
      Color(0x21E8F1FF)
    } else {
      Color(0xD9FFFFFF)
    }
    val baseBottom = if (glass.isDark) {
      Color(0x0DE8F1FF)
    } else {
      Color(0xA6F2F8FE)
    }
    val tintedTop = accentColor?.copy(alpha = if (glass.isDark) 0.17f else 0.12f) ?: baseTop
    Brush.linearGradient(colors = listOf(tintedTop, baseBottom))
  } else {
    Brush.linearGradient(
      colors = listOf(
        colors.surface.copy(alpha = 0.94f),
        colors.surface.copy(alpha = 0.94f)
      )
    )
  }

  val borderBrush = if (glass.enabled) {
    val highlight = accentColor?.copy(alpha = if (glass.isDark) 0.42f else 0.34f)
      ?: if (glass.isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.92f)
    val shadow = if (glass.isDark) Color.White.copy(alpha = 0.05f) else colors.outline.copy(alpha = 0.28f)
    Brush.linearGradient(colors = listOf(highlight, shadow))
  } else {
    Brush.linearGradient(colors = listOf(colors.outline.copy(alpha = 0.35f), colors.outline.copy(alpha = 0.18f)))
  }

  Box(
    modifier = modifier
      .clip(shape)
      .background(fillBrush, shape)
      .border(width = 1.dp, brush = borderBrush, shape = shape)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(contentPadding),
    content = content
  )
}

@Composable
fun GlassBadge(
  text: String,
  color: Color = MaterialTheme.colorScheme.primary,
  modifier: Modifier = Modifier
) {
  val glass = LocalGlassTheme.current
  val bg = color.copy(alpha = if (glass.isDark) 0.18f else 0.13f)
  val border = color.copy(alpha = if (glass.isDark) 0.38f else 0.30f)
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(bg)
      .border(1.dp, border, RoundedCornerShape(50))
      .padding(horizontal = 10.dp, vertical = 4.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = if (glass.isDark) color else color.copy(alpha = 0.92f),
      fontWeight = FontWeight.SemiBold
    )
  }
}

data class NavDestination(
  val id: String,
  val label: String,
  val icon: ImageVector,
  val selectedIcon: ImageVector
)

@Composable
fun GlassBottomNavBar(
  destinations: List<NavDestination>,
  selectedId: String,
  showLabels: Boolean = true,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val glass = LocalGlassTheme.current
  val colors = MaterialTheme.colorScheme
  val pillShape = RoundedCornerShape(32.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = if (showLabels) 16.dp else 36.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center
  ) {
    val bgColor = if (glass.enabled) {
      if (glass.isDark) Color(0xD6121A2B) else Color(0xE8F8FBFF)
    } else {
      colors.surface
    }
    val borderColor = if (glass.isDark) Color.White.copy(alpha = 0.16f) else colors.outline.copy(alpha = 0.38f)

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(pillShape)
        .background(bgColor)
        .border(1.dp, borderColor, pillShape)
        .padding(horizontal = 8.dp, vertical = if (showLabels) 8.dp else 7.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically
    ) {
      destinations.forEach { dest ->
        val selected = dest.id == selectedId
        val pillBg by animateColorAsState(
          targetValue = if (selected) colors.primary.copy(alpha = if (glass.isDark) 0.22f else 0.15f) else Color.Transparent,
          label = "navPill"
        )
        val contentColor by animateColorAsState(
          targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
          label = "navColor"
        )

        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(24.dp))
            .background(pillBg)
            .clickable { onSelect(dest.id) }
            .padding(vertical = if (showLabels) 8.dp else 10.dp, horizontal = 4.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Icon(
            imageVector = if (selected) dest.selectedIcon else dest.icon,
            contentDescription = dest.label,
            tint = contentColor,
            modifier = Modifier.size(if (showLabels) 22.dp else 25.dp)
          )
          if (showLabels) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = dest.label,
              style = MaterialTheme.typography.labelMedium,
              color = contentColor,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

private val WeekdayLabels = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

@Composable
fun WeekdaySelectorRow(
  mask: Int,
  onMaskChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 38.dp
) {
  val colors = MaterialTheme.colorScheme
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    WeekdayLabels.forEachIndexed { index, label ->
      val bit = 1 shl index
      val selected = (mask and bit) != 0
      Surface(
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceVariant.copy(alpha = 0.55f),
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        modifier = Modifier
          .size(size)
          .clip(CircleShape)
          .clickable {
            val updated = if (selected) mask and bit.inv() else mask or bit
            if (updated != 0) onMaskChange(updated)
          }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

fun formatDaysMask(mask: Int): String {
  if (mask == 0b1111111) return "Täglich"
  if (mask == 0b0011111) return "Mo–Fr"
  if (mask == 0b1100000) return "Wochenende"
  return WeekdayLabels.filterIndexed { idx, _ -> (mask and (1 shl idx)) != 0 }.joinToString(", ")
}
