package dev.knoir.toolbox.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Shared Toolbox slim-track slider (`4.dp` track height with a `16.dp` circular `CircleShape` dot thumb),
 * conforming to `DESIGN_LANGUAGE.md` Section 5.6.
 *
 * Optionally draws discrete stop indicator dots along the track when [stopFractions] is non-empty.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlimDotSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  onValueChangeFinished: (() -> Unit)? = null,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  steps: Int = 0,
  stopFractions: List<Float> = emptyList(),
  enabled: Boolean = true,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  inactiveTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
  val sliderColors = SliderDefaults.colors(
    thumbColor = accentColor,
    activeTrackColor = accentColor,
    inactiveTrackColor = inactiveTrackColor,
  )
  val inactiveStopColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
  val activeStopColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
  val coercedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)

  Slider(
    value = coercedValue,
    onValueChange = onValueChange,
    onValueChangeFinished = onValueChangeFinished,
    modifier = modifier,
    valueRange = valueRange,
    steps = steps,
    enabled = enabled,
    colors = sliderColors,
    thumb = {
      Box(
        modifier = Modifier
          .size(16.dp)
          .shadow(2.dp, CircleShape)
          .background(accentColor, CircleShape),
      )
    },
    track = { sliderState ->
      if (stopFractions.isEmpty()) {
        SliderDefaults.Track(
          sliderState = sliderState,
          modifier = Modifier.height(4.dp),
          colors = sliderColors,
        )
      } else {
        Box(contentAlignment = Alignment.Center) {
          SliderDefaults.Track(
            sliderState = sliderState,
            modifier = Modifier.height(4.dp),
            colors = sliderColors,
          )
          val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
          val normValue = ((coercedValue - valueRange.start) / span).coerceIn(0f, 1f)
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp),
          ) {
            val cy = size.height * 0.5f
            val dotRadius = 2.2.dp.toPx()
            for (frac in stopFractions) {
              val clampedFrac = frac.coerceIn(0f, 1f)
              val cx = clampedFrac * size.width
              drawCircle(
                color = if (clampedFrac <= normValue) activeStopColor else inactiveStopColor,
                radius = dotRadius,
                center = Offset(cx, cy),
              )
            }
          }
        }
      }
    },
  )
}

/**
 * Shared Toolbox stepped stop slider (`6.dp` rounded Canvas track with `3.5.dp` stop dots and a
 * `20.dp` circular `CircleShape` thumb), conforming to `DESIGN_LANGUAGE.md` Section 5.6.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SteppedStopSlider(
  value: Int,
  minValue: Int,
  maxValue: Int,
  onValueChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  inactiveTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
  val coercedValue = value.coerceIn(minValue, maxValue)
  val stops = (minValue..maxValue).toList()
  val activeDotColor = MaterialTheme.colorScheme.onPrimary
  val inactiveDotColor = MaterialTheme.colorScheme.onSurfaceVariant

  Slider(
    value = coercedValue.toFloat(),
    onValueChange = { newValue ->
      onValueChange(newValue.roundToInt().coerceIn(minValue, maxValue))
    },
    valueRange = minValue.toFloat()..maxValue.toFloat(),
    steps = (maxValue - minValue - 1).coerceAtLeast(0),
    enabled = enabled,
    modifier = modifier
      .fillMaxWidth()
      .height(32.dp),
    thumb = {
      Surface(
        modifier = Modifier.size(20.dp),
        shape = CircleShape,
        color = accentColor,
        shadowElevation = 3.dp,
      ) {}
    },
    track = { sliderState ->
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(12.dp),
      ) {
        val trackStroke = 6.dp.toPx()
        val dotRadius = 3.5.dp.toPx()
        val centerY = size.height / 2f
        val span = (maxValue - minValue).coerceAtLeast(1).toFloat()
        val fraction = ((sliderState.value - minValue) / span).coerceIn(0f, 1f)
        val activeEndX = size.width * fraction

        drawLine(
          color = inactiveTrackColor,
          start = Offset(0f, centerY),
          end = Offset(size.width, centerY),
          strokeWidth = trackStroke,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = accentColor,
          start = Offset(0f, centerY),
          end = Offset(activeEndX, centerY),
          strokeWidth = trackStroke,
          cap = StrokeCap.Round,
        )
        if (stops.size > 1) {
          stops.forEachIndexed { index, stop ->
            val stopFraction = index.toFloat() / (stops.size - 1).toFloat()
            val dotX = size.width * stopFraction
            val isReached = stop <= coercedValue
            drawCircle(
              color = if (isReached) activeDotColor else inactiveDotColor,
              radius = dotRadius,
              center = Offset(dotX, centerY),
            )
          }
        }
      }
    },
    colors = SliderDefaults.colors(
      thumbColor = accentColor,
      activeTrackColor = accentColor,
      inactiveTrackColor = inactiveTrackColor,
    ),
  )
}
