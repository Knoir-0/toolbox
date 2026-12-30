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
import dev.knoir.toolbox.ui.theme.Card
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
import androidx.compose.runtime.key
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
import dev.knoir.toolbox.ui.tools.CheckersScreen
import dev.knoir.toolbox.ui.tools.ChessScreen
import dev.knoir.toolbox.ui.tools.CodesScreen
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
import dev.knoir.toolbox.ui.settings.LocalAppSettingsConfig
import dev.knoir.toolbox.ui.tools.LocalOpenToolboxSettings
import dev.knoir.toolbox.ui.tools.LocalToolboxSettingsController
import dev.knoir.toolbox.ui.tools.ToolboxSettingsController
import dev.knoir.toolbox.ui.tools.ToolboxUnifiedSettingsScreen
import dev.knoir.toolbox.ui.tools.createToolboxAppSettingsConfig
import dev.knoir.toolbox.ui.tools.StarsScreen
import dev.knoir.toolbox.ui.tools.TerminalScreen
import dev.knoir.toolbox.ui.tools.TicTacToeScreen
import dev.knoir.toolbox.ui.tools.TodoListScreen
import dev.knoir.toolbox.ui.tools.UnitConverterScreen
import dev.knoir.toolbox.ui.tools.VideoEditorScreen
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Defines the background style used by each tool screen.
 */
enum class ToolBackgroundStyle {
  SURFACE_CONTAINER_LOWEST,
  SURFACE_CONTAINER,
  BACKGROUND,
}

/**
 * Returns the [ToolBackgroundStyle] for the given [tool].
 * [Tool.RULER] uses [ToolBackgroundStyle.SURFACE_CONTAINER_LOWEST] to provide high contrast
 * for screen edge measurements.
 * [Tool.TODO_LIST] uses [ToolBackgroundStyle.SURFACE_CONTAINER] so the background behind
 * the toolbox navigation drawer matches the docked quick-add bar above it.
 * Other tools use [ToolBackgroundStyle.BACKGROUND].
 */
fun toolBackgroundStyle(tool: Tool): ToolBackgroundStyle = when (tool) {
  Tool.RULER -> ToolBackgroundStyle.SURFACE_CONTAINER_LOWEST
  Tool.TODO_LIST -> ToolBackgroundStyle.SURFACE_CONTAINER
  else -> ToolBackgroundStyle.BACKGROUND
}

/**
 * Returns the matching background color for a given [tool] so that the background
 * behind the toolbox navigation drawer seamlessly matches the tool screen above it.
 */
@Composable
fun toolBackgroundColor(tool: Tool): Color {
  return when (toolBackgroundStyle(tool)) {
    ToolBackgroundStyle.SURFACE_CONTAINER_LOWEST -> MaterialTheme.colorScheme.surfaceContainerLowest
    ToolBackgroundStyle.SURFACE_CONTAINER -> MaterialTheme.colorScheme.surfaceContainer
    ToolBackgroundStyle.BACKGROUND -> MaterialTheme.colorScheme.background
  }
}

/**
 * Ensures the tools-per-row count is within [MIN_TOOLS_PER_ROW]..[MAX_TOOLS_PER_ROW].
 */

/**
 * Renders a single tool in full-screen standalone mode without any navigation bar or drawer.
 * Used when the tool is launched directly from a home screen shortcut.
 */
@Composable
fun StandaloneToolScreen(
  tool: Tool,
  initialFile: File? = null,
  initialDirectory: File? = null,
  initialExpandMusicPlayer: Boolean = false,
  initialColorPickerHex: String? = null,
  initialUnitConverterValue: String? = null,
  initialUnitConverterFromUnitId: String? = null,
  initialCalculatorValue: String? = null,
  modifier: Modifier = Modifier,
  preferencesRepository: NavigationPreferencesRepository = rememberNavigationPreferencesRepository(),
) {
  val context = LocalContext.current
  SyncToolScreenOrientation(tool = tool)

  LaunchedEffect(tool) {
    preferencesRepository.incrementToolUsage(tool)
  }

  fun launchStandaloneTarget(targetTool: Tool) {
    preferencesRepository.incrementToolUsage(targetTool)
    runCatching {
      context.startActivity(createStandaloneToolIntent(context, targetTool))
    }
  }

  val bgColor = toolBackgroundColor(tool)
  val backgroundTexture by preferencesRepository.backgroundTextureFlow.collectAsState()
  val settingsController = remember { ToolboxSettingsController() }
  val resolvedAppSettingsConfig = LocalAppSettingsConfig.current ?: remember { createToolboxAppSettingsConfig() }
  val openSettingsCallback: (() -> Unit)? = if (tool != Tool.SETTINGS) {
    { settingsController.open(tool) }
  } else {
    null
  }
  CompositionLocalProvider(
    LocalBackgroundTexture provides backgroundTexture,
    LocalAppSettingsConfig provides resolvedAppSettingsConfig,
    LocalToolboxSettingsController provides settingsController,
    LocalOpenToolboxSettings provides openSettingsCallback,
  ) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .toolboxScreenBackground(bgColor, texture = backgroundTexture)
        .statusBarsPadding()
        .navigationBarsPadding()
        .testTag("standalone_tool_screen"),
      contentAlignment = Alignment.Center,
    ) {
      key(tool, settingsController.dataVersionFor(tool)) {
        ToolContentView(
          tool = tool,
          bottomPadding = 0.dp,
          initialFile = initialFile,
          initialDirectory = initialDirectory,
          initialExpandMusicPlayer = initialExpandMusicPlayer,
          initialColorPickerHex = initialColorPickerHex,
          initialUnitConverterValue = initialUnitConverterValue,
          initialUnitConverterFromUnitId = initialUnitConverterFromUnitId,
          initialCalculatorValue = initialCalculatorValue,
          onOpenColorPicker = { hex ->
            preferencesRepository.incrementToolUsage(Tool.COLOR_PICKER)
            dev.knoir.toolbox.ui.tools.ColorPickerEngine.requestColor(hex)
            runCatching {
              context.startActivity(createColorPickerIntent(context, hex))
            }
          },
          onOpenUnitConverter = { value, fromUnitId ->
            preferencesRepository.incrementToolUsage(Tool.UNIT_CONVERTER)
            runCatching {
              context.startActivity(createUnitConverterIntent(context, value, fromUnitId))
            }
          },
          onOpenCalculator = { value ->
            preferencesRepository.incrementToolUsage(Tool.CALCULATOR)
            runCatching {
              context.startActivity(createCalculatorIntent(context, value))
            }
          },
          onSelectTool = { targetTool ->
            if (targetTool == Tool.SETTINGS && tool != Tool.SETTINGS) {
              settingsController.open(tool, initialTabIndex = 1)
            } else {
              launchStandaloneTarget(targetTool)
            }
          },
          preferencesRepository = preferencesRepository,
          modifier = Modifier.testTag("standalone_tool_screen_${tool.name}"),
        )
      }

      if (settingsController.isOpen && tool != Tool.SETTINGS) {
        val settingsTool = settingsController.activeTool ?: tool
        Box(
          modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
            .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture),
        ) {
          ToolboxUnifiedSettingsScreen(
            tool = settingsTool,
            onDismiss = { settingsController.close() },
            config = resolvedAppSettingsConfig,
            toolSettingsContent = settingsController.getToolSettingsContent(settingsTool),
            preferencesRepository = preferencesRepository,
            onSelectTool = { targetTool ->
              settingsController.close()
              if (targetTool != Tool.SETTINGS) {
                launchStandaloneTarget(targetTool)
              }
            },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolContentView(
  tool: Tool,
  bottomPadding: Dp = 0.dp,
  initialFile: File? = null,
  initialDirectory: File? = null,
  initialExpandMusicPlayer: Boolean = false,
  initialColorPickerHex: String? = null,
  initialUnitConverterValue: String? = null,
  initialUnitConverterFromUnitId: String? = null,
  initialCalculatorValue: String? = null,
  onOpenColorPicker: ((String) -> Unit)? = null,
  onOpenUnitConverter: ((value: String, fromUnitId: String?) -> Unit)? = null,
  onOpenCalculator: ((String) -> Unit)? = null,
  onSelectTool: ((Tool) -> Unit)? = null,
  modifier: Modifier = Modifier,
  preferencesRepository: NavigationPreferencesRepository? = null,
) {
  val bgColor = toolBackgroundColor(tool)
  val activeTexture = preferencesRepository?.backgroundTextureFlow?.collectAsState()?.value
    ?: currentBackgroundTexture()
  val effectiveDirectory = initialDirectory ?: initialFile?.let { if (it.isDirectory) it else it.parentFile }
  CompositionLocalProvider(LocalBackgroundTexture provides activeTexture) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(bgColor, texture = activeTexture),
  ) {
    when (tool) {
      Tool.DICE_ROLLER -> DiceRollerScreen(modifier = Modifier.padding(bottom = bottomPadding))
      Tool.UNIT_CONVERTER -> UnitConverterScreen(
        initialValue = initialUnitConverterValue,
        initialFromUnitId = initialUnitConverterFromUnitId,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.GUITAR_TUNER -> GuitarTunerScreen(modifier = Modifier.padding(bottom = bottomPadding))
      Tool.METRONOME -> MetronomeScreen(modifier = Modifier.padding(bottom = bottomPadding))
      Tool.COLOR_PICKER -> {
        val resolvedHex = remember(initialColorPickerHex, initialFile?.absolutePath) {
          initialColorPickerHex
            ?: initialFile?.takeIf { it.isFile }?.let {
              dev.knoir.toolbox.ui.tools.FileManagerEngine.extractDominantColorHex(it)
            }
        }
        ColorPickerScreen(
          initialHexColor = resolvedHex,
          modifier = Modifier.padding(bottom = bottomPadding),
        )
      }
      Tool.RULER -> RulerScreen(
        onOpenCalculator = onOpenCalculator,
        onOpenUnitConverter = onOpenUnitConverter,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.BLUETOOTH_REMOTE -> BluetoothRemoteScreen(modifier = Modifier.padding(bottom = bottomPadding))
      Tool.CALCULATOR -> CalculatorScreen(
        bottomPadding = bottomPadding,
        initialValue = initialCalculatorValue,
        onOpenUnitConverter = onOpenUnitConverter?.let { openConverter ->
          { value -> openConverter(value, null) }
        },
        modifier = Modifier,
      )
      Tool.IMAGE -> ImageScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        onOpenImageEditor = { preferencesRepository?.incrementToolUsage(Tool.IMAGE_EDITOR) },
        onOpenVideoEditor = { preferencesRepository?.incrementToolUsage(Tool.VIDEO_EDITOR) },
        onOpenColorPicker = onOpenColorPicker,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.IMAGE_EDITOR -> ImageEditorScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.TODO_LIST -> TodoListScreen(modifier = Modifier.padding(bottom = bottomPadding))
      Tool.FILES -> {
        FilesScreen(
          initialDirectory = effectiveDirectory,
          rootDirectory = effectiveDirectory,
          onOpenFileConverter = { preferencesRepository?.incrementToolUsage(Tool.FILE_CONVERTER) },
          onOpenImage = { preferencesRepository?.incrementToolUsage(Tool.IMAGE) },
          onOpenImageEditor = { preferencesRepository?.incrementToolUsage(Tool.IMAGE_EDITOR) },
          onOpenVideoEditor = { preferencesRepository?.incrementToolUsage(Tool.VIDEO_EDITOR) },
          onOpenAudioEditor = { preferencesRepository?.incrementToolUsage(Tool.AUDIO_EDITOR) },
          onOpenArchive = { preferencesRepository?.incrementToolUsage(Tool.ARCHIVE) },
          onOpenPdfViewer = { preferencesRepository?.incrementToolUsage(Tool.PDF_VIEWER) },
          onOpenMusicPlayer = { preferencesRepository?.incrementToolUsage(Tool.MUSIC) },
          onOpenGallery = { preferencesRepository?.incrementToolUsage(Tool.GALLERY) },
          onOpenColorPicker = { preferencesRepository?.incrementToolUsage(Tool.COLOR_PICKER) },
          onOpenNotes = { preferencesRepository?.incrementToolUsage(Tool.NOTES) },
          onOpenTodoList = { preferencesRepository?.incrementToolUsage(Tool.TODO_LIST) },
          modifier = Modifier.padding(bottom = bottomPadding),
        )
      }
      Tool.AUDIO_RECORDER -> AudioRecorderScreen(
        initialDirectory = effectiveDirectory,
        onOpenAudioEditor = { preferencesRepository?.incrementToolUsage(Tool.AUDIO_EDITOR) },
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.FILE_CONVERTER -> FileConverterScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.GALLERY -> GalleryScreen(
        rootDirectory = effectiveDirectory,
        initialAlbumDirectory = effectiveDirectory,
        initialPhotoFile = initialFile?.takeIf { it.isFile },
        onOpenImage = { preferencesRepository?.incrementToolUsage(Tool.IMAGE) },
        onOpenImageEditor = { preferencesRepository?.incrementToolUsage(Tool.IMAGE_EDITOR) },
        onOpenVideoEditor = { preferencesRepository?.incrementToolUsage(Tool.VIDEO_EDITOR) },
        onOpenColorPicker = onOpenColorPicker,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.NOTES -> NotesScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.CHORD_BOOK -> ChordBookScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.CAMERA -> CameraScreen(
        initialDirectory = effectiveDirectory,
        onOpenGallery = { preferencesRepository?.incrementToolUsage(Tool.GALLERY) },
        onOpenNotes = { preferencesRepository?.incrementToolUsage(Tool.NOTES) },
        onOpenColorPicker = onOpenColorPicker,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.AUDIO_EDITOR -> AudioEditorScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.VIDEO_EDITOR -> VideoEditorScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.TEXT_EDITOR -> dev.knoir.toolbox.ui.tools.TextEditorScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.SCREEN_RECORDER -> ScreenRecorderScreen(
        initialDirectory = effectiveDirectory,
        onOpenVideoEditor = { preferencesRepository?.incrementToolUsage(Tool.VIDEO_EDITOR) },
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.PLANT_SCHEDULE -> PlantScheduleScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.BLUETOOTH_GAMEPAD -> BluetoothGamepadScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.DECIBEL_METER -> DecibelMeterScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.ARCHIVE -> ArchiveScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.MUSIC -> MusicPlayerScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        initialPlayerExpanded = initialExpandMusicPlayer || initialFile?.isFile == true,
        onOpenColorPicker = onOpenColorPicker,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.PDF_VIEWER -> DocumentViewerScreen(
        initialFile = initialFile?.takeIf { it.isFile },
        initialDirectory = effectiveDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.RECIPES -> RecipeBookScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.OBD2_SCANNER -> Obd2ScannerScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.ELEMENTS -> ElementsScreen(
        onOpenCalculator = onOpenCalculator,
        onOpenUnitConverter = onOpenUnitConverter,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.GOOD -> GoodScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.CODES -> CodesScreen(
        initialDirectory = effectiveDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.CHESS -> ChessScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.CHECKERS -> CheckersScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.TIC_TAC_TOE -> TicTacToeScreen(
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.STARS -> StarsScreen(
        onOpenColorPicker = onOpenColorPicker,
        onOpenNotes = { preferencesRepository?.incrementToolUsage(Tool.NOTES) },
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.CALENDAR -> CalendarScreen(
        onOpenColorPicker = onOpenColorPicker,
        onOpenNotes = { preferencesRepository?.incrementToolUsage(Tool.NOTES) },
        onOpenTodoList = { preferencesRepository?.incrementToolUsage(Tool.TODO_LIST) },
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.SEARCH -> SearchScreen(
        onSelectTool = onSelectTool,
        onOpenColorPicker = { hex ->
          if (hex != null && onOpenColorPicker != null) {
            onOpenColorPicker(hex)
          } else {
            onSelectTool?.invoke(Tool.COLOR_PICKER)
          }
        },
        preferencesRepository = preferencesRepository,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.TERMINAL -> TerminalScreen(
        initialDirectory = initialDirectory,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
      Tool.SETTINGS -> SettingsScreen(
        preferencesRepository = preferencesRepository ?: rememberNavigationPreferencesRepository(),
        onSelectTool = onSelectTool,
        modifier = Modifier.padding(bottom = bottomPadding),
      )
    }
  }
  }
}

