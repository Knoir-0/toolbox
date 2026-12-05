package dev.knoir.toolbox.ui.main

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Surface as AndroidSurface
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.FilledTonalIconButton
import dev.knoir.toolbox.ui.theme.HexagonShape
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.LocalHexagonIconButtons
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.runtime.CompositionLocalProvider
import dev.knoir.toolbox.ui.theme.LocalBackgroundTexture
import dev.knoir.toolbox.ui.theme.LocalHasActiveToolboxThemeMonitor
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import dev.knoir.toolbox.ui.theme.currentBackgroundTexture
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import dev.knoir.toolbox.ui.tools.ArchiveScreen
import dev.knoir.toolbox.ui.tools.AudioEditorScreen
import dev.knoir.toolbox.ui.tools.AudioRecorderScreen
import dev.knoir.toolbox.ui.tools.BluetoothGamepadScreen
import dev.knoir.toolbox.ui.tools.BluetoothRemoteScreen
import dev.knoir.toolbox.ui.tools.CalculatorScreen
import dev.knoir.toolbox.ui.tools.CalendarScreen
import dev.knoir.toolbox.ui.tools.CameraScreen
import dev.knoir.toolbox.ui.tools.ChordBookScreen
import dev.knoir.toolbox.ui.tools.ColorPickerScreen
import dev.knoir.toolbox.ui.tools.DecibelMeterScreen
import dev.knoir.toolbox.ui.tools.DiceRollerScreen
import dev.knoir.toolbox.ui.tools.ElementsScreen
import dev.knoir.toolbox.ui.tools.FileConverterScreen
import dev.knoir.toolbox.ui.tools.FilesScreen
import dev.knoir.toolbox.ui.tools.GalleryScreen
import dev.knoir.toolbox.ui.tools.GoodScreen
import java.io.File
import dev.knoir.toolbox.ui.tools.GuitarTunerScreen
import dev.knoir.toolbox.ui.tools.ImageEditorScreen
import dev.knoir.toolbox.ui.tools.ImageScreen
import dev.knoir.toolbox.ui.tools.MetronomeScreen
import dev.knoir.toolbox.ui.tools.MusicPlayerScreen
import dev.knoir.toolbox.ui.tools.NotesScreen
import dev.knoir.toolbox.ui.tools.DocumentViewerScreen
import dev.knoir.toolbox.ui.tools.Obd2ScannerScreen
import dev.knoir.toolbox.ui.tools.PlantScheduleScreen
import dev.knoir.toolbox.ui.tools.RecipeBookScreen
import dev.knoir.toolbox.ui.tools.RulerScreen
import dev.knoir.toolbox.ui.tools.ScreenRecorderScreen
import dev.knoir.toolbox.ui.tools.SearchScreen
import dev.knoir.toolbox.ui.tools.SettingsScreen
import dev.knoir.toolbox.ui.tools.StarsScreen
import dev.knoir.toolbox.ui.tools.TerminalScreen
import dev.knoir.toolbox.ui.tools.TodoListScreen
import dev.knoir.toolbox.ui.tools.UnitConverterScreen
import dev.knoir.toolbox.ui.tools.VideoEditorScreen
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Represents which edge of the current screen window corresponds to the physical bottom
 * of the device (the hardware charging-port edge in standard portrait `ROTATION_0`), so the
 * Toolbox navigation bar stays permanently anchored to the physical bottom of the device
 * regardless of screen rotation.
 */
enum class PhysicalBottomDockEdge {
  /** Standard portrait (`ROTATION_0`): physical bottom is at the bottom edge of the screen. */
  BOTTOM,

  /** Landscape (`ROTATION_90`, device rotated 90° CCW): physical bottom is at the right edge of the screen. */
  RIGHT,

  /** Reverse landscape (`ROTATION_270`, device rotated 90° CW): physical bottom is at the left edge of the screen. */
  LEFT,

  /** Upside-down portrait (`ROTATION_180`): physical bottom is at the top edge of the screen. */
  TOP,
}

/**
 * Maps an Android display rotation constant ([AndroidSurface.ROTATION_0], [AndroidSurface.ROTATION_90],
 * [AndroidSurface.ROTATION_180], [AndroidSurface.ROTATION_270]) to the [PhysicalBottomDockEdge]
 * where the physical bottom of the device is located.
 */
fun resolvePhysicalBottomDockEdge(displayRotation: Int): PhysicalBottomDockEdge = when (displayRotation) {
  AndroidSurface.ROTATION_90 -> PhysicalBottomDockEdge.RIGHT
  AndroidSurface.ROTATION_270 -> PhysicalBottomDockEdge.LEFT
  AndroidSurface.ROTATION_180 -> PhysicalBottomDockEdge.TOP
  else -> PhysicalBottomDockEdge.BOTTOM
}

/**
 * Returns the [Alignment] within the root container that anchors the navigation bar
 * to the physical bottom edge of the device.
 */
fun PhysicalBottomDockEdge.containerAlignment(): Alignment = when (this) {
  PhysicalBottomDockEdge.BOTTOM -> Alignment.BottomCenter
  PhysicalBottomDockEdge.RIGHT -> Alignment.CenterEnd
  PhysicalBottomDockEdge.LEFT -> Alignment.CenterStart
  PhysicalBottomDockEdge.TOP -> Alignment.TopCenter
}

/**
 * Returns the drag [Orientation] used to pull open or collapse the navigation panel
 * perpendicular to the physical bottom edge of the device.
 */
fun PhysicalBottomDockEdge.dragOrientation(): Orientation = when (this) {
  PhysicalBottomDockEdge.BOTTOM, PhysicalBottomDockEdge.TOP -> Orientation.Vertical
  PhysicalBottomDockEdge.RIGHT, PhysicalBottomDockEdge.LEFT -> Orientation.Horizontal
}

/**
 * Converts a raw pointer drag delta along [dragOrientation] into an inward panel-expansion delta
 * (where negative values expand the panel inward toward the center of the screen and positive
 * values collapse it toward the physical bottom edge, matching `dragStartHeightPx - dragDeltaSumPx`).
 */
fun PhysicalBottomDockEdge.toSheetDragDelta(rawDragDelta: Float): Float = when (this) {
  PhysicalBottomDockEdge.BOTTOM, PhysicalBottomDockEdge.RIGHT -> rawDragDelta
  PhysicalBottomDockEdge.LEFT, PhysicalBottomDockEdge.TOP -> -rawDragDelta
}

/**
 * Returns the content [PaddingValues] that reserves space for the collapsed navigation bar
 * along the physical bottom edge of the device so tool content is never obscured.
 */
fun PhysicalBottomDockEdge.toolContentPadding(inset: Dp): PaddingValues = when (this) {
  PhysicalBottomDockEdge.BOTTOM -> PaddingValues(bottom = inset)
  PhysicalBottomDockEdge.RIGHT -> PaddingValues(end = inset)
  PhysicalBottomDockEdge.LEFT -> PaddingValues(start = inset)
  PhysicalBottomDockEdge.TOP -> PaddingValues(top = inset)
}

/**
 * Reads the current display rotation (`Surface.ROTATION_*`) from the active [Context] / [LocalView],
 * falling back to [AndroidSurface.ROTATION_90] when the viewport is landscape and no display
 * rotation is available.
 */
@Composable
fun rememberCurrentDisplayRotation(
  isLandscapeViewport: Boolean = false,
): Int {
  val context = LocalContext.current
  val view = LocalView.current
  val configuration = LocalConfiguration.current
  return remember(context, view, configuration, isLandscapeViewport) {
    val rawRotation = runCatching {
      view.display?.rotation
        ?: context.findDisplayRotation()
    }.getOrNull()
    when {
      rawRotation != null &&
        (rawRotation != AndroidSurface.ROTATION_0 || !isLandscapeViewport) -> rawRotation
      isLandscapeViewport -> AndroidSurface.ROTATION_90
      else -> rawRotation ?: AndroidSurface.ROTATION_0
    }
  }
}

private tailrec fun Context.findDisplayRotation(): Int? {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
    val displayFromContext = runCatching { display.rotation }.getOrNull()
    if (displayFromContext != null) return displayFromContext
  }
  val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
  @Suppress("DEPRECATION")
  val wmRotation = runCatching { wm?.defaultDisplay?.rotation }.getOrNull()
  if (wmRotation != null) return wmRotation
  return (this as? ContextWrapper)?.baseContext?.findDisplayRotation()
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

/**
 * Synchronizes the host [Activity.setRequestedOrientation] with [tool]'s [Tool.screenOrientation].
 * When [restorePreviousOnDispose] is true (e.g. for temporary inline sub-screens), the previous
 * requestedOrientation is restored when this composable leaves composition.
 */
@Composable
fun SyncToolScreenOrientation(
  tool: Tool,
  enabled: Boolean = true,
  restorePreviousOnDispose: Boolean = false,
) {
  if (!enabled || LocalInspectionMode.current) return
  val context = LocalContext.current
  DisposableEffect(context, tool, restorePreviousOnDispose) {
    val activity = context.findActivity()
    val previousOrientation = activity?.requestedOrientation
    if (activity != null && activity.requestedOrientation != tool.screenOrientation) {
      activity.requestedOrientation = tool.screenOrientation
    }
    onDispose {
      if (restorePreviousOnDispose && activity != null && previousOrientation != null) {
        if (activity.requestedOrientation != previousOrientation) {
          activity.requestedOrientation = previousOrientation
        }
      }
    }
  }
}

/**
 * Rotates a composable that is laid out horizontally along a physical edge of length [edgeSpanPx]
 * so that it docks flush against [dockEdge] (with its pull handle facing the screen interior and its
 * bottom edge anchored to the physical bottom of the device).
 */
fun Modifier.orientToPhysicalBottomEdge(
  dockEdge: PhysicalBottomDockEdge,
  edgeSpanPx: Int,
  fixedThicknessPx: Int? = null,
): Modifier = when (dockEdge) {
  PhysicalBottomDockEdge.BOTTOM -> this
  PhysicalBottomDockEdge.TOP -> this.graphicsLayer { rotationZ = 180f }
  PhysicalBottomDockEdge.RIGHT, PhysicalBottomDockEdge.LEFT -> this
    .layout { measurable, constraints ->
      val span = edgeSpanPx.coerceAtLeast(1)
      val maxThickness = constraints.maxWidth.coerceAtLeast(1)
      val childConstraints = if (fixedThicknessPx != null) {
        val clampedThickness = fixedThicknessPx.coerceIn(0, maxThickness)
        androidx.compose.ui.unit.Constraints.fixed(width = span, height = clampedThickness)
      } else {
        androidx.compose.ui.unit.Constraints(
          minWidth = span,
          maxWidth = span,
          minHeight = 0,
          maxHeight = maxThickness,
        )
      }
      val placeable = measurable.measure(childConstraints)
      val w = placeable.height
      val h = placeable.width
      layout(w, h) {
        placeable.placeWithLayer(
          x = (w - placeable.width) / 2,
          y = (h - placeable.height) / 2,
        ) {
          rotationZ = if (dockEdge == PhysicalBottomDockEdge.RIGHT) -90f else 90f
        }
      }
    }
}

