package dev.knoir.toolbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.app.NotificationManagerCompat
import dev.knoir.toolbox.ui.main.AUDIO_RECORDER_QUICK_ACTION_START_BOTH
import dev.knoir.toolbox.ui.main.AUDIO_RECORDER_QUICK_ACTION_START_DEVICE
import dev.knoir.toolbox.ui.main.MainScreen
import dev.knoir.toolbox.ui.main.NOTES_QUICK_CAPTURE_CHECKLIST
import dev.knoir.toolbox.ui.main.SCREEN_RECORDER_QUICK_ACTION_START_BOTH
import dev.knoir.toolbox.ui.main.SCREEN_RECORDER_QUICK_ACTION_START_DEVICE
import dev.knoir.toolbox.ui.main.TODO_QUICK_ACTION_SCHEDULE
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolLaunchRequest
import dev.knoir.toolbox.ui.main.createFolderShortcutIntent
import dev.knoir.toolbox.ui.main.createStandaloneToolIntent
import dev.knoir.toolbox.ui.main.findExistingStandaloneAppTask
import dev.knoir.toolbox.ui.main.isSameStandaloneTarget
import dev.knoir.toolbox.ui.main.parseToolLaunchRequest
import dev.knoir.toolbox.ui.main.rememberNavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.syncPinnedHomeScreenShortcuts
import dev.knoir.toolbox.ui.main.syncStandaloneTaskDescription
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import dev.knoir.toolbox.ui.tools.AudioCaptureSource
import dev.knoir.toolbox.ui.tools.AudioRecorderEngine
import dev.knoir.toolbox.ui.tools.CalendarDay
import dev.knoir.toolbox.ui.tools.CalendarEngine
import dev.knoir.toolbox.ui.tools.CalendarViewMode
import dev.knoir.toolbox.ui.tools.CameraCaptureMode
import dev.knoir.toolbox.ui.tools.CameraEngine
import dev.knoir.toolbox.ui.tools.ToolboxOcrEngine
import dev.knoir.toolbox.ui.tools.CameraWidgets
import dev.knoir.toolbox.ui.tools.ColorPickerEngine
import dev.knoir.toolbox.ui.tools.CrossToolActions
import dev.knoir.toolbox.ui.tools.GuitarTunerEngine
import dev.knoir.toolbox.ui.tools.GuitarTuningPreset
import dev.knoir.toolbox.ui.tools.MealTimeOfDay
import dev.knoir.toolbox.ui.tools.MusicPlayerEngine
import dev.knoir.toolbox.ui.tools.NotesEngine
import dev.knoir.toolbox.ui.tools.NotesFilter
import dev.knoir.toolbox.ui.tools.PeriodicTableEngine
import dev.knoir.toolbox.ui.tools.PlantScheduleEngine
import dev.knoir.toolbox.ui.tools.RecipeBookEngine
import dev.knoir.toolbox.ui.tools.ScreenAudioSource
import dev.knoir.toolbox.ui.tools.ScreenRecorderEngine
import dev.knoir.toolbox.ui.tools.TodoListEngine
import java.io.File

class MainActivity : ComponentActivity() {
  private val standaloneToolState = mutableStateOf<Tool?>(null)
  private val initialFileState = mutableStateOf<File?>(null)
  private val initialFolderState = mutableStateOf<String?>(null)
  private val expandMusicPlayerState = mutableStateOf(false)
  private val initialColorPickerHexState = mutableStateOf<String?>(null)
  private val initialUnitConverterValueState = mutableStateOf<String?>(null)
  private val initialUnitConverterFromUnitIdState = mutableStateOf<String?>(null)
  private val initialCalculatorValueState = mutableStateOf<String?>(null)

  private fun applyIncomingToolActions(
    request: ToolLaunchRequest,
    targetTool: Tool? = request.resolvedTool,
  ) {
    if (request.expandMusicPlayer) {
      MusicPlayerEngine.requestExpandFullPlayer()
    }
    val notesFilter = request.notesFilter
    val filterLabel = (notesFilter as? NotesFilter.Label)?.name
    val filterPinned = notesFilter == NotesFilter.Pinned
    if (targetTool == Tool.NOTES && request.incomingFile != null && request.incomingFile.isFile) {
      val importedNote = CrossToolActions.saveFileToNotes(
        context = this,
        file = request.incomingFile,
        showToast = true,
      )
      if (importedNote != null) {
        NotesEngine.requestWidgetNavigation(
          filter = notesFilter,
          openNoteId = importedNote.id,
        )
      }
    } else if (request.notesQuickCaptureMode != null) {
      NotesEngine.requestQuickCapture(
        isChecklist = request.notesQuickCaptureMode == NOTES_QUICK_CAPTURE_CHECKLIST,
        initialPinned = filterPinned,
        initialLabel = filterLabel,
      )
    } else if (notesFilter != null || request.notesOpenNoteId != null) {
      NotesEngine.requestWidgetNavigation(
        filter = notesFilter,
        openNoteId = request.notesOpenNoteId,
      )
    }
    request.todoDismissNotificationId?.let { notifId ->
      runCatching { NotificationManagerCompat.from(this).cancel(notifId) }
    }
    if (request.todoQuickActionMode != null || request.todoRescheduleTaskId != null) {
      TodoListEngine.requestQuickAction(
        openSchedule = request.todoQuickActionMode == TODO_QUICK_ACTION_SCHEDULE ||
          request.todoRescheduleTaskId != null,
        rescheduleTaskId = request.todoRescheduleTaskId,
      )
    }
    request.audioRecorderQuickAction?.let { action ->
      val source = when (action) {
        AUDIO_RECORDER_QUICK_ACTION_START_DEVICE -> AudioCaptureSource.DEVICE_AUDIO
        AUDIO_RECORDER_QUICK_ACTION_START_BOTH -> AudioCaptureSource.DEVICE_AND_MIC
        else -> AudioCaptureSource.MICROPHONE
      }
      AudioRecorderEngine.requestQuickRecord(startRecording = true, source = source)
    }
    request.screenRecorderQuickAction?.let { action ->
      val source = when (action) {
        SCREEN_RECORDER_QUICK_ACTION_START_DEVICE -> ScreenAudioSource.DEVICE_AUDIO
        SCREEN_RECORDER_QUICK_ACTION_START_BOTH -> ScreenAudioSource.DEVICE_AND_MIC
        else -> ScreenAudioSource.MICROPHONE
      }
      ScreenRecorderEngine.requestQuickRecord(startRecording = true, source = source)
    }
    if (request.plantScheduleMonth != null || request.plantScheduleOpenSearch) {
      PlantScheduleEngine.requestWidgetNavigation(
        monthNumber = request.plantScheduleMonth,
        openCatalogSearch = request.plantScheduleOpenSearch,
      )
    }
    request.cameraCaptureModeName?.let { modeName ->
      val mode = CameraCaptureMode.fromNameOrDefault(modeName)
      CameraWidgets.saveActiveCaptureMode(this, mode)
      CameraEngine.requestCaptureMode(mode)
    }
    if (request.hasCalendarNavigationExtras) {
      CalendarEngine.requestNavigation(
        targetDay = CalendarDay.fromDateKeyOrNull(request.calendarDateKey),
        openAddEvent = request.calendarOpenAddEvent,
        openEventId = request.calendarOpenEventId,
        viewMode = request.calendarViewModeName?.let { CalendarViewMode.fromNameOrDefault(it) },
      )
    }
    if (request.hasElementsNavigationExtras) {
      PeriodicTableEngine.requestWidgetNavigation(
        atomicNumber = request.elementsAtomicNumber,
        openInspector = request.elementsOpenInspector,
        openSearch = request.elementsOpenSearch,
        openMolarMass = request.elementsOpenMolarMass,
      )
    }
    val guitarTunerPreset = request.guitarTunerPresetKey?.let { GuitarTuningPreset.fromKey(it) }
    if (guitarTunerPreset != null || request.guitarTunerOpenSearch || request.guitarTunerRequestMic) {
      GuitarTunerEngine.requestWidgetNavigation(
        preset = guitarTunerPreset,
        openSearch = request.guitarTunerOpenSearch,
        requestMicPermission = request.guitarTunerRequestMic,
      )
    }
    val recipeMealTime = MealTimeOfDay.fromNameOrNull(request.recipeMealTimeName)
    if (recipeMealTime != null || !request.recipeOpenId.isNullOrBlank() || request.recipeOpenSearch) {
      RecipeBookEngine.requestWidgetNavigation(
        mealTime = recipeMealTime,
        openRecipeId = request.recipeOpenId,
        openCatalogSearch = request.recipeOpenSearch,
      )
    }
    if (!request.colorPickerHex.isNullOrBlank()) {
      ColorPickerEngine.requestColor(request.colorPickerHex)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    CameraEngine.initializeVisionContext(applicationContext)
    ToolboxOcrEngine.initialize(applicationContext)
    syncPinnedHomeScreenShortcuts(this)
    MusicPlayerEngine.ensureSystemMediaMonitoring(this)
    MusicPlayerEngine.syncExternalSystemMediaSessions(this)

    val request = parseToolLaunchRequest(this, intent)
    val resolvedTool = request.resolvedTool
    if (savedInstanceState == null &&
      (resolvedTool != null || request.folderPath != null) &&
      (request.incomingFile == null || resolvedTool == Tool.NOTES)
    ) {
      val existingTask = findExistingStandaloneAppTask(
        context = this,
        targetTool = resolvedTool,
        targetFolder = request.folderPath,
        excludeTaskId = taskId,
      )
      if (existingTask != null) {
        try {
          existingTask.moveToFront()
          applyIncomingToolActions(request = request, targetTool = resolvedTool)
          finishAndRemoveTask()
          return
        } catch (_: Exception) {
          // Fall through if moving existing task fails
        }
      }
    }

    standaloneToolState.value = resolvedTool
    initialFileState.value = request.incomingFile?.takeIf { it.isFile }
    initialFolderState.value = request.folderPath
    expandMusicPlayerState.value = if (savedInstanceState == null) request.expandMusicPlayer else false
    initialColorPickerHexState.value = request.colorPickerHex
    initialUnitConverterValueState.value = request.unitConverterValue
    initialUnitConverterFromUnitIdState.value = request.unitConverterFromUnitId
    initialCalculatorValueState.value = request.calculatorValue
    if (savedInstanceState == null) {
      applyIncomingToolActions(request = request, targetTool = resolvedTool)
    }
    syncStandaloneTaskDescription(
      activity = this,
      standaloneTool = resolvedTool,
      initialFolder = request.folderPath,
    )

    onBackPressedDispatcher.addCallback(
      this,
      object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
          if (standaloneToolState.value != null && isTaskRoot) {
            moveTaskToBack(true)
          } else {
            isEnabled = false
            onBackPressedDispatcher.onBackPressed()
            isEnabled = true
          }
        }
      },
    )

    enableEdgeToEdge()
    setContent {
      val preferencesRepository = rememberNavigationPreferencesRepository()
      val themeSettings by preferencesRepository.themeSettingsFlow.collectAsState()
      val standaloneTool by standaloneToolState
      val initialFile by initialFileState
      val initialFolder by initialFolderState
      val expandMusicPlayerInitial by expandMusicPlayerState
      val initialColorPickerHex by initialColorPickerHexState
      val initialUnitConverterValue by initialUnitConverterValueState
      val initialUnitConverterFromUnitId by initialUnitConverterFromUnitIdState
      val initialCalculatorValue by initialCalculatorValueState

      LaunchedEffect(standaloneTool, initialFolder) {
        syncStandaloneTaskDescription(
          activity = this@MainActivity,
          standaloneTool = standaloneTool,
          initialFolder = initialFolder,
        )
      }

      ToolboxTheme(themeSettings = themeSettings) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          MainScreen(
            standaloneTool = standaloneTool,
            initialFile = initialFile,
            initialDirectory = initialFolder?.let { File(it) },
            initialExpandMusicPlayer = expandMusicPlayerInitial,
            initialColorPickerHex = initialColorPickerHex,
            initialUnitConverterValue = initialUnitConverterValue,
            initialUnitConverterFromUnitId = initialUnitConverterFromUnitId,
            initialCalculatorValue = initialCalculatorValue,
            preferencesRepository = preferencesRepository,
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    val request = parseToolLaunchRequest(this, intent)
    val incomingTool = request.resolvedTool
    if ((incomingTool != null || request.folderPath != null) &&
      !isSameStandaloneTarget(
        firstTool = standaloneToolState.value,
        firstFolder = initialFolderState.value,
        secondTool = incomingTool,
        secondFolder = request.folderPath,
      )
    ) {
      applyIncomingToolActions(request = request, targetTool = incomingTool)
      if (request.incomingFile == null || incomingTool == Tool.NOTES) {
        val existingTask = findExistingStandaloneAppTask(
          context = this,
          targetTool = incomingTool,
          targetFolder = request.folderPath,
          excludeTaskId = taskId,
        )
        if (existingTask != null) {
          try {
            existingTask.moveToFront()
            return
          } catch (_: Exception) {
            // Fall through to startActivity below
          }
        }
      }
      try {
        val launchIntent = if (request.folderPath != null) {
          createFolderShortcutIntent(this, File(request.folderPath))
        } else {
          createStandaloneToolIntent(this, incomingTool!!).apply {
            request.copyExtrasTo(this)
          }
        }
        startActivity(launchIntent)
        return
      } catch (_: Exception) {
        // Fall through if starting separate task fails
      }
    }

    setIntent(intent)
    initialFileState.value = request.incomingFile?.takeIf { it.isFile }
    expandMusicPlayerState.value = request.expandMusicPlayer
    if (request.colorPickerHex != null) {
      initialColorPickerHexState.value = request.colorPickerHex
    }
    if (request.unitConverterValue != null) {
      initialUnitConverterValueState.value = request.unitConverterValue
    }
    if (request.unitConverterFromUnitId != null) {
      initialUnitConverterFromUnitIdState.value = request.unitConverterFromUnitId
    }
    if (request.calculatorValue != null) {
      initialCalculatorValueState.value = request.calculatorValue
    }
    if (request.folderPath != null) {
      initialFolderState.value = request.folderPath
      standaloneToolState.value = incomingTool ?: Tool.FILES
    } else if (incomingTool != null) {
      initialFolderState.value = null
      standaloneToolState.value = incomingTool
    }
    applyIncomingToolActions(request = request, targetTool = standaloneToolState.value)
    syncStandaloneTaskDescription(
      activity = this,
      standaloneTool = standaloneToolState.value,
      initialFolder = initialFolderState.value,
    )
  }

  override fun onResume() {
    super.onResume()
    MusicPlayerEngine.syncExternalSystemMediaSessions(this)
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      MusicPlayerEngine.syncExternalSystemMediaSessions(this)
    }
  }
}
