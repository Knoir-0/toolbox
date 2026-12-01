package com.example.toolbox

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
import com.example.toolbox.ui.main.AUDIO_RECORDER_QUICK_ACTION_START_BOTH
import com.example.toolbox.ui.main.AUDIO_RECORDER_QUICK_ACTION_START_DEVICE
import com.example.toolbox.ui.main.AUDIO_RECORDER_QUICK_ACTION_START_MIC
import com.example.toolbox.ui.main.SCREEN_RECORDER_QUICK_ACTION_START_BOTH
import com.example.toolbox.ui.main.SCREEN_RECORDER_QUICK_ACTION_START_DEVICE
import com.example.toolbox.ui.main.SCREEN_RECORDER_QUICK_ACTION_START_MIC
import com.example.toolbox.ui.main.EXTRA_AUDIO_RECORDER_QUICK_ACTION
import com.example.toolbox.ui.main.EXTRA_SCREEN_RECORDER_QUICK_ACTION
import com.example.toolbox.ui.main.EXTRA_CALENDAR_DATE_KEY
import com.example.toolbox.ui.main.EXTRA_CALENDAR_OPEN_ADD_EVENT
import com.example.toolbox.ui.main.EXTRA_CALENDAR_OPEN_EVENT_ID
import com.example.toolbox.ui.main.EXTRA_CALENDAR_VIEW_MODE
import com.example.toolbox.ui.main.EXTRA_CAMERA_CAPTURE_MODE
import com.example.toolbox.ui.main.EXTRA_ELEMENTS_ATOMIC_NUMBER
import com.example.toolbox.ui.main.EXTRA_ELEMENTS_OPEN_INSPECTOR
import com.example.toolbox.ui.main.EXTRA_ELEMENTS_OPEN_MOLAR_MASS
import com.example.toolbox.ui.main.EXTRA_ELEMENTS_OPEN_SEARCH
import com.example.toolbox.ui.main.EXTRA_GUITAR_TUNER_OPEN_SEARCH
import com.example.toolbox.ui.main.EXTRA_GUITAR_TUNER_PRESET
import com.example.toolbox.ui.main.EXTRA_GUITAR_TUNER_REQUEST_MIC
import com.example.toolbox.ui.main.EXTRA_RECIPE_MEAL_TIME
import com.example.toolbox.ui.main.EXTRA_RECIPE_OPEN_ID
import com.example.toolbox.ui.main.EXTRA_RECIPE_OPEN_SEARCH
import com.example.toolbox.ui.main.EXTRA_EXPAND_MUSIC_PLAYER
import com.example.toolbox.ui.main.EXTRA_COLOR_PICKER_HEX
import com.example.toolbox.ui.main.EXTRA_INITIAL_FILE_PATH
import com.example.toolbox.ui.main.EXTRA_NOTES_INITIAL_FILTER_LABEL
import com.example.toolbox.ui.main.EXTRA_NOTES_INITIAL_FILTER_MODE
import com.example.toolbox.ui.main.EXTRA_NOTES_OPEN_NOTE_ID
import com.example.toolbox.ui.main.EXTRA_NOTES_QUICK_CAPTURE_MODE
import com.example.toolbox.ui.main.EXTRA_PLANT_SCHEDULE_MONTH
import com.example.toolbox.ui.main.EXTRA_PLANT_SCHEDULE_OPEN_SEARCH
import androidx.core.app.NotificationManagerCompat
import com.example.toolbox.ui.main.EXTRA_TODO_DISMISS_NOTIFICATION_ID
import com.example.toolbox.ui.main.EXTRA_TODO_QUICK_ACTION_MODE
import com.example.toolbox.ui.main.EXTRA_TODO_RESCHEDULE_TASK_ID
import com.example.toolbox.ui.main.MainScreen
import com.example.toolbox.ui.main.NOTES_FILTER_MODE_ALL
import com.example.toolbox.ui.main.NOTES_FILTER_MODE_LABEL
import com.example.toolbox.ui.main.NOTES_FILTER_MODE_PINNED
import com.example.toolbox.ui.main.NOTES_QUICK_CAPTURE_CHECKLIST
import com.example.toolbox.ui.main.TODO_QUICK_ACTION_SCHEDULE
import com.example.toolbox.ui.main.Tool
import com.example.toolbox.ui.main.createFolderShortcutIntent
import com.example.toolbox.ui.main.createStandaloneToolIntent
import com.example.toolbox.ui.main.findExistingStandaloneAppTask
import com.example.toolbox.ui.main.isSameStandaloneTarget
import com.example.toolbox.ui.main.parseAudioRecorderQuickAction
import com.example.toolbox.ui.main.parseCalendarDateKey
import com.example.toolbox.ui.main.parseCalendarOpenAddEvent
import com.example.toolbox.ui.main.parseCalendarOpenEventId
import com.example.toolbox.ui.main.parseCalendarViewModeName
import com.example.toolbox.ui.main.parseCameraCaptureModeName
import com.example.toolbox.ui.main.parseElementsAtomicNumber
import com.example.toolbox.ui.main.parseElementsOpenInspector
import com.example.toolbox.ui.main.parseElementsOpenMolarMass
import com.example.toolbox.ui.main.parseElementsOpenSearch
import com.example.toolbox.ui.main.parseGuitarTunerOpenSearch
import com.example.toolbox.ui.main.parseGuitarTunerPresetKey
import com.example.toolbox.ui.main.parseGuitarTunerRequestMic
import com.example.toolbox.ui.main.parseRecipeMealTimeName
import com.example.toolbox.ui.main.parseRecipeOpenId
import com.example.toolbox.ui.main.parseRecipeOpenSearch
import com.example.toolbox.ui.main.parseExpandMusicPlayer
import com.example.toolbox.ui.main.parseColorPickerHex
import com.example.toolbox.ui.main.parseFolderShortcut
import com.example.toolbox.ui.main.parseNotesQuickCaptureMode
import com.example.toolbox.ui.main.parsePlantScheduleMonth
import com.example.toolbox.ui.main.parsePlantScheduleOpenSearch
import com.example.toolbox.ui.main.parseScreenRecorderQuickAction
import com.example.toolbox.ui.main.parseStandaloneTool
import com.example.toolbox.ui.main.parseTodoDismissNotificationId
import com.example.toolbox.ui.main.parseTodoQuickActionMode
import com.example.toolbox.ui.main.parseTodoRescheduleTaskId
import com.example.toolbox.ui.main.rememberNavigationPreferencesRepository
import com.example.toolbox.ui.main.resolveIncomingIntentFile
import com.example.toolbox.ui.main.syncPinnedHomeScreenShortcuts
import com.example.toolbox.ui.main.syncStandaloneTaskDescription
import com.example.toolbox.ui.theme.ToolboxTheme
import com.example.toolbox.ui.tools.AudioCaptureSource
import com.example.toolbox.ui.tools.AudioRecorderEngine
import com.example.toolbox.ui.tools.CalendarDay
import com.example.toolbox.ui.tools.CalendarEngine
import com.example.toolbox.ui.tools.CalendarViewMode
import com.example.toolbox.ui.tools.CameraCaptureMode
import com.example.toolbox.ui.tools.CameraEngine
import com.example.toolbox.ui.tools.CameraWidgets
import com.example.toolbox.ui.tools.ColorPickerEngine
import com.example.toolbox.ui.tools.CrossToolActions
import com.example.toolbox.ui.tools.GuitarTunerEngine
import com.example.toolbox.ui.tools.GuitarTuningPreset
import com.example.toolbox.ui.tools.MusicPlayerEngine
import com.example.toolbox.ui.tools.NotesEngine
import com.example.toolbox.ui.tools.NotesFilter
import com.example.toolbox.ui.tools.PeriodicTableEngine
import com.example.toolbox.ui.tools.PlantScheduleEngine
import com.example.toolbox.ui.tools.MealTimeOfDay
import com.example.toolbox.ui.tools.RecipeBookEngine
import com.example.toolbox.ui.tools.ScreenAudioSource
import com.example.toolbox.ui.tools.ScreenRecorderEngine
import com.example.toolbox.ui.tools.TodoListEngine
import java.io.File

class MainActivity : ComponentActivity() {
  private val standaloneToolState = mutableStateOf<Tool?>(null)
  private val initialFileState = mutableStateOf<File?>(null)
  private val initialFolderState = mutableStateOf<String?>(null)
  private val expandMusicPlayerState = mutableStateOf(false)
  private val initialColorPickerHexState = mutableStateOf<String?>(null)

  private fun parseNotesFilterFromIntent(intent: Intent?): NotesFilter? {
    val mode = intent?.getStringExtra(EXTRA_NOTES_INITIAL_FILTER_MODE)?.trim() ?: return null
    val label = intent.getStringExtra(EXTRA_NOTES_INITIAL_FILTER_LABEL)?.trim()
    return when {
      mode.equals(NOTES_FILTER_MODE_PINNED, ignoreCase = true) -> NotesFilter.Pinned
      mode.equals(NOTES_FILTER_MODE_LABEL, ignoreCase = true) && !label.isNullOrBlank() ->
        NotesFilter.Label(label)
      mode.equals(NOTES_FILTER_MODE_ALL, ignoreCase = true) -> NotesFilter.All
      else -> null
    }
  }

  private fun applyIncomingToolActions(
    intent: Intent?,
    targetTool: Tool? = null,
    incomingFile: File? = null,
    expandMusicPlayer: Boolean,
    notesQuickCaptureMode: String?,
    todoQuickActionMode: String?,
    audioRecorderQuickAction: String? = parseAudioRecorderQuickAction(intent),
    screenRecorderQuickAction: String? = parseScreenRecorderQuickAction(intent),
    plantScheduleMonth: Int? = parsePlantScheduleMonth(intent),
    plantScheduleOpenSearch: Boolean = parsePlantScheduleOpenSearch(intent),
    cameraCaptureModeName: String? = parseCameraCaptureModeName(intent),
    calendarDateKey: String? = parseCalendarDateKey(intent),
    calendarOpenAddEvent: Boolean = parseCalendarOpenAddEvent(intent),
    calendarOpenEventId: String? = parseCalendarOpenEventId(intent),
    calendarViewModeName: String? = parseCalendarViewModeName(intent),
    elementsAtomicNumber: Int? = parseElementsAtomicNumber(intent),
    elementsOpenInspector: Boolean = parseElementsOpenInspector(intent),
    elementsOpenSearch: Boolean = parseElementsOpenSearch(intent),
    elementsOpenMolarMass: Boolean = parseElementsOpenMolarMass(intent),
    guitarTunerPresetKey: String? = parseGuitarTunerPresetKey(intent),
    guitarTunerOpenSearch: Boolean = parseGuitarTunerOpenSearch(intent),
    guitarTunerRequestMic: Boolean = parseGuitarTunerRequestMic(intent),
    recipeMealTimeName: String? = parseRecipeMealTimeName(intent),
    recipeOpenId: String? = parseRecipeOpenId(intent),
    recipeOpenSearch: Boolean = parseRecipeOpenSearch(intent),
    colorPickerHex: String? = parseColorPickerHex(intent),
  ) {
    if (expandMusicPlayer) {
      MusicPlayerEngine.requestExpandFullPlayer()
    }
    val notesFilter = parseNotesFilterFromIntent(intent)
    val openNoteId = intent?.getStringExtra(EXTRA_NOTES_OPEN_NOTE_ID)?.takeIf { it.isNotBlank() }
    val filterLabel = (notesFilter as? NotesFilter.Label)?.name
    val filterPinned = notesFilter == NotesFilter.Pinned
    if (targetTool == Tool.NOTES && incomingFile != null && incomingFile.isFile) {
      val importedNote = CrossToolActions.saveFileToNotes(
        context = this,
        file = incomingFile,
        showToast = true,
      )
      if (importedNote != null) {
        NotesEngine.requestWidgetNavigation(
          filter = notesFilter,
          openNoteId = importedNote.id,
        )
      }
    } else if (notesQuickCaptureMode != null) {
      NotesEngine.requestQuickCapture(
        isChecklist = notesQuickCaptureMode == NOTES_QUICK_CAPTURE_CHECKLIST,
        initialPinned = filterPinned,
        initialLabel = filterLabel,
      )
    } else if (notesFilter != null || openNoteId != null) {
      NotesEngine.requestWidgetNavigation(
        filter = notesFilter,
        openNoteId = openNoteId,
      )
    }
    parseTodoDismissNotificationId(intent)?.let { notifId ->
      runCatching { NotificationManagerCompat.from(this).cancel(notifId) }
    }
    val todoRescheduleTaskId = parseTodoRescheduleTaskId(intent)
    if (todoQuickActionMode != null || todoRescheduleTaskId != null) {
      TodoListEngine.requestQuickAction(
        openSchedule = todoQuickActionMode == TODO_QUICK_ACTION_SCHEDULE || todoRescheduleTaskId != null,
        rescheduleTaskId = todoRescheduleTaskId,
      )
    }
    if (audioRecorderQuickAction != null) {
      val source = when (audioRecorderQuickAction) {
        AUDIO_RECORDER_QUICK_ACTION_START_DEVICE -> AudioCaptureSource.DEVICE_AUDIO
        AUDIO_RECORDER_QUICK_ACTION_START_BOTH -> AudioCaptureSource.DEVICE_AND_MIC
        else -> AudioCaptureSource.MICROPHONE
      }
      AudioRecorderEngine.requestQuickRecord(startRecording = true, source = source)
    }
    if (screenRecorderQuickAction != null) {
      val source = when (screenRecorderQuickAction) {
        SCREEN_RECORDER_QUICK_ACTION_START_DEVICE -> ScreenAudioSource.DEVICE_AUDIO
        SCREEN_RECORDER_QUICK_ACTION_START_BOTH -> ScreenAudioSource.DEVICE_AND_MIC
        else -> ScreenAudioSource.MICROPHONE
      }
      ScreenRecorderEngine.requestQuickRecord(startRecording = true, source = source)
    }
    if (plantScheduleMonth != null || plantScheduleOpenSearch) {
      PlantScheduleEngine.requestWidgetNavigation(
        monthNumber = plantScheduleMonth,
        openCatalogSearch = plantScheduleOpenSearch,
      )
    }
    if (cameraCaptureModeName != null) {
      val mode = CameraCaptureMode.fromNameOrDefault(cameraCaptureModeName)
      CameraWidgets.saveActiveCaptureMode(this, mode)
      CameraEngine.requestCaptureMode(mode)
    }
    if (calendarDateKey != null || calendarOpenAddEvent || calendarOpenEventId != null || calendarViewModeName != null) {
      CalendarEngine.requestNavigation(
        targetDay = CalendarDay.fromDateKeyOrNull(calendarDateKey),
        openAddEvent = calendarOpenAddEvent,
        openEventId = calendarOpenEventId,
        viewMode = calendarViewModeName?.let { CalendarViewMode.fromNameOrDefault(it) },
      )
    }
    if (elementsAtomicNumber != null || elementsOpenInspector || elementsOpenSearch || elementsOpenMolarMass) {
      PeriodicTableEngine.requestWidgetNavigation(
        atomicNumber = elementsAtomicNumber,
        openInspector = elementsOpenInspector,
        openSearch = elementsOpenSearch,
        openMolarMass = elementsOpenMolarMass,
      )
    }
    val guitarTunerPreset = guitarTunerPresetKey?.let { GuitarTuningPreset.fromKey(it) }
    if (guitarTunerPreset != null || guitarTunerOpenSearch || guitarTunerRequestMic) {
      GuitarTunerEngine.requestWidgetNavigation(
        preset = guitarTunerPreset,
        openSearch = guitarTunerOpenSearch,
        requestMicPermission = guitarTunerRequestMic,
      )
    }
    val recipeMealTime = MealTimeOfDay.fromNameOrNull(recipeMealTimeName)
    if (recipeMealTime != null || !recipeOpenId.isNullOrBlank() || recipeOpenSearch) {
      RecipeBookEngine.requestWidgetNavigation(
        mealTime = recipeMealTime,
        openRecipeId = recipeOpenId,
        openCatalogSearch = recipeOpenSearch,
      )
    }
    if (!colorPickerHex.isNullOrBlank()) {
      ColorPickerEngine.requestColor(colorPickerHex)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    CameraEngine.initializeVisionContext(applicationContext)
    syncPinnedHomeScreenShortcuts(this)
    MusicPlayerEngine.ensureSystemMediaMonitoring(this)
    MusicPlayerEngine.syncExternalSystemMediaSessions(this)
    val parsedTool = parseStandaloneTool(intent)
    val incomingFile = resolveIncomingIntentFile(this, intent)
    val parsedFolder = parseFolderShortcut(intent)
      ?: if (parsedTool == Tool.FILES && incomingFile != null) {
        if (incomingFile.isDirectory) incomingFile.absolutePath else incomingFile.parentFile?.absolutePath
      } else {
        null
      }
    val expandMusicPlayer = parseExpandMusicPlayer(intent)
    val notesQuickCaptureMode = parseNotesQuickCaptureMode(intent)
    val todoQuickActionMode = parseTodoQuickActionMode(intent)
    val todoRescheduleTaskId = parseTodoRescheduleTaskId(intent)
    val audioRecorderQuickAction = parseAudioRecorderQuickAction(intent)
    val screenRecorderQuickAction = parseScreenRecorderQuickAction(intent)
    val plantScheduleMonth = parsePlantScheduleMonth(intent)
    val plantScheduleOpenSearch = parsePlantScheduleOpenSearch(intent)
    val cameraCaptureModeName = parseCameraCaptureModeName(intent)
    val calendarDateKey = parseCalendarDateKey(intent)
    val calendarOpenAddEvent = parseCalendarOpenAddEvent(intent)
    val calendarOpenEventId = parseCalendarOpenEventId(intent)
    val calendarViewModeName = parseCalendarViewModeName(intent)
    val elementsAtomicNumber = parseElementsAtomicNumber(intent)
    val elementsOpenInspector = parseElementsOpenInspector(intent)
    val elementsOpenSearch = parseElementsOpenSearch(intent)
    val elementsOpenMolarMass = parseElementsOpenMolarMass(intent)
    val hasElementsNavigationExtras = elementsAtomicNumber != null ||
      elementsOpenInspector ||
      elementsOpenSearch ||
      elementsOpenMolarMass
    val guitarTunerPresetKey = parseGuitarTunerPresetKey(intent)
    val guitarTunerOpenSearch = parseGuitarTunerOpenSearch(intent)
    val guitarTunerRequestMic = parseGuitarTunerRequestMic(intent)
    val hasGuitarTunerNavigationExtras = guitarTunerPresetKey != null ||
      guitarTunerOpenSearch ||
      guitarTunerRequestMic
    val recipeMealTimeName = parseRecipeMealTimeName(intent)
    val recipeOpenId = parseRecipeOpenId(intent)
    val recipeOpenSearch = parseRecipeOpenSearch(intent)
    val hasRecipeNavigationExtras = recipeMealTimeName != null ||
      recipeOpenId != null ||
      recipeOpenSearch
    val hasNotesNavigationExtras = parseNotesFilterFromIntent(intent) != null ||
      !intent?.getStringExtra(EXTRA_NOTES_OPEN_NOTE_ID).isNullOrBlank()
    val colorPickerHex = parseColorPickerHex(intent)
    val resolvedTool = when {
      parsedFolder != null -> parsedTool ?: Tool.FILES
      expandMusicPlayer -> parsedTool ?: Tool.MUSIC
      notesQuickCaptureMode != null || hasNotesNavigationExtras -> parsedTool ?: Tool.NOTES
      todoQuickActionMode != null || todoRescheduleTaskId != null -> parsedTool ?: Tool.TODO_LIST
      audioRecorderQuickAction != null -> parsedTool ?: Tool.AUDIO_RECORDER
      screenRecorderQuickAction != null -> parsedTool ?: Tool.SCREEN_RECORDER
      plantScheduleMonth != null || plantScheduleOpenSearch -> parsedTool ?: Tool.PLANT_SCHEDULE
      cameraCaptureModeName != null -> parsedTool ?: Tool.CAMERA
      calendarDateKey != null || calendarOpenAddEvent || calendarOpenEventId != null || calendarViewModeName != null -> parsedTool ?: Tool.CALENDAR
      hasElementsNavigationExtras -> parsedTool ?: Tool.ELEMENTS
      hasGuitarTunerNavigationExtras -> parsedTool ?: Tool.GUITAR_TUNER
      hasRecipeNavigationExtras -> parsedTool ?: Tool.RECIPES
      colorPickerHex != null -> parsedTool ?: Tool.COLOR_PICKER
      else -> parsedTool
    }
    if (savedInstanceState == null &&
      (resolvedTool != null || parsedFolder != null) &&
      (incomingFile == null || resolvedTool == Tool.NOTES)
    ) {
      val existingTask = findExistingStandaloneAppTask(
        context = this,
        targetTool = resolvedTool,
        targetFolder = parsedFolder,
        excludeTaskId = taskId,
      )
      if (existingTask != null) {
        try {
          existingTask.moveToFront()
          applyIncomingToolActions(
            intent = intent,
            targetTool = resolvedTool,
            incomingFile = incomingFile,
            expandMusicPlayer = expandMusicPlayer,
            notesQuickCaptureMode = notesQuickCaptureMode,
            todoQuickActionMode = todoQuickActionMode,
          )
          finishAndRemoveTask()
          return
        } catch (_: Exception) {
          // Fall through if moving existing task fails
        }
      }
    }
    standaloneToolState.value = resolvedTool
    initialFileState.value = incomingFile?.takeIf { it.isFile }
    initialFolderState.value = parsedFolder
    expandMusicPlayerState.value = if (savedInstanceState == null) expandMusicPlayer else false
    initialColorPickerHexState.value = colorPickerHex
    if (savedInstanceState == null) {
      applyIncomingToolActions(
        intent = intent,
        targetTool = resolvedTool,
        incomingFile = incomingFile,
        expandMusicPlayer = expandMusicPlayer,
        notesQuickCaptureMode = notesQuickCaptureMode,
        todoQuickActionMode = todoQuickActionMode,
      )
    }
    syncStandaloneTaskDescription(
      activity = this,
      standaloneTool = resolvedTool,
      initialFolder = parsedFolder,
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
            preferencesRepository = preferencesRepository,
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    val parsedTool = parseStandaloneTool(intent)
    val incomingFile = resolveIncomingIntentFile(this, intent)
    val parsedFolder = parseFolderShortcut(intent)
      ?: if (parsedTool == Tool.FILES && incomingFile != null) {
        if (incomingFile.isDirectory) incomingFile.absolutePath else incomingFile.parentFile?.absolutePath
      } else {
        null
      }
    val expandMusicPlayer = parseExpandMusicPlayer(intent)
    val notesQuickCaptureMode = parseNotesQuickCaptureMode(intent)
    val todoQuickActionMode = parseTodoQuickActionMode(intent)
    val todoRescheduleTaskId = parseTodoRescheduleTaskId(intent)
    val audioRecorderQuickAction = parseAudioRecorderQuickAction(intent)
    val screenRecorderQuickAction = parseScreenRecorderQuickAction(intent)
    val plantScheduleMonth = parsePlantScheduleMonth(intent)
    val plantScheduleOpenSearch = parsePlantScheduleOpenSearch(intent)
    val cameraCaptureModeName = parseCameraCaptureModeName(intent)
    val calendarDateKey = parseCalendarDateKey(intent)
    val calendarOpenAddEvent = parseCalendarOpenAddEvent(intent)
    val calendarOpenEventId = parseCalendarOpenEventId(intent)
    val calendarViewModeName = parseCalendarViewModeName(intent)
    val elementsAtomicNumber = parseElementsAtomicNumber(intent)
    val elementsOpenInspector = parseElementsOpenInspector(intent)
    val elementsOpenSearch = parseElementsOpenSearch(intent)
    val elementsOpenMolarMass = parseElementsOpenMolarMass(intent)
    val hasElementsNavigationExtras = elementsAtomicNumber != null ||
      elementsOpenInspector ||
      elementsOpenSearch ||
      elementsOpenMolarMass
    val guitarTunerPresetKey = parseGuitarTunerPresetKey(intent)
    val guitarTunerOpenSearch = parseGuitarTunerOpenSearch(intent)
    val guitarTunerRequestMic = parseGuitarTunerRequestMic(intent)
    val hasGuitarTunerNavigationExtras = guitarTunerPresetKey != null ||
      guitarTunerOpenSearch ||
      guitarTunerRequestMic
    val recipeMealTimeName = parseRecipeMealTimeName(intent)
    val recipeOpenId = parseRecipeOpenId(intent)
    val recipeOpenSearch = parseRecipeOpenSearch(intent)
    val hasRecipeNavigationExtras = recipeMealTimeName != null ||
      recipeOpenId != null ||
      recipeOpenSearch
    val hasNotesNavigationExtras = parseNotesFilterFromIntent(intent) != null ||
      !intent.getStringExtra(EXTRA_NOTES_OPEN_NOTE_ID).isNullOrBlank()
    val colorPickerHex = parseColorPickerHex(intent)
    val incomingTool = when {
      parsedFolder != null -> parsedTool ?: Tool.FILES
      expandMusicPlayer -> parsedTool ?: Tool.MUSIC
      notesQuickCaptureMode != null || hasNotesNavigationExtras -> parsedTool ?: Tool.NOTES
      todoQuickActionMode != null || todoRescheduleTaskId != null -> parsedTool ?: Tool.TODO_LIST
      audioRecorderQuickAction != null -> parsedTool ?: Tool.AUDIO_RECORDER
      screenRecorderQuickAction != null -> parsedTool ?: Tool.SCREEN_RECORDER
      plantScheduleMonth != null || plantScheduleOpenSearch -> parsedTool ?: Tool.PLANT_SCHEDULE
      cameraCaptureModeName != null -> parsedTool ?: Tool.CAMERA
      calendarDateKey != null || calendarOpenAddEvent || calendarOpenEventId != null || calendarViewModeName != null -> parsedTool ?: Tool.CALENDAR
      hasElementsNavigationExtras -> parsedTool ?: Tool.ELEMENTS
      hasGuitarTunerNavigationExtras -> parsedTool ?: Tool.GUITAR_TUNER
      hasRecipeNavigationExtras -> parsedTool ?: Tool.RECIPES
      colorPickerHex != null -> parsedTool ?: Tool.COLOR_PICKER
      else -> parsedTool
    }
    if ((incomingTool != null || parsedFolder != null) &&
      !isSameStandaloneTarget(
        firstTool = standaloneToolState.value,
        firstFolder = initialFolderState.value,
        secondTool = incomingTool,
        secondFolder = parsedFolder,
      )
    ) {
      applyIncomingToolActions(
        intent = intent,
        targetTool = incomingTool,
        incomingFile = incomingFile,
        expandMusicPlayer = expandMusicPlayer,
        notesQuickCaptureMode = notesQuickCaptureMode,
        todoQuickActionMode = todoQuickActionMode,
      )
      if (incomingFile == null || incomingTool == Tool.NOTES) {
        val existingTask = findExistingStandaloneAppTask(
          context = this,
          targetTool = incomingTool,
          targetFolder = parsedFolder,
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
        val launchIntent = if (parsedFolder != null) {
          createFolderShortcutIntent(this, File(parsedFolder))
        } else {
          createStandaloneToolIntent(this, incomingTool!!).apply {
            incomingFile?.takeIf { it.isFile }?.absolutePath?.let {
              putExtra(EXTRA_INITIAL_FILE_PATH, it)
            }
            if (expandMusicPlayer) {
              putExtra(EXTRA_EXPAND_MUSIC_PLAYER, true)
            }
            if (notesQuickCaptureMode != null) {
              putExtra(EXTRA_NOTES_QUICK_CAPTURE_MODE, notesQuickCaptureMode)
            }
            intent.getStringExtra(EXTRA_NOTES_INITIAL_FILTER_MODE)?.let {
              putExtra(EXTRA_NOTES_INITIAL_FILTER_MODE, it)
            }
            intent.getStringExtra(EXTRA_NOTES_INITIAL_FILTER_LABEL)?.let {
              putExtra(EXTRA_NOTES_INITIAL_FILTER_LABEL, it)
            }
            intent.getStringExtra(EXTRA_NOTES_OPEN_NOTE_ID)?.let {
              putExtra(EXTRA_NOTES_OPEN_NOTE_ID, it)
            }
            if (todoQuickActionMode != null) {
              putExtra(EXTRA_TODO_QUICK_ACTION_MODE, todoQuickActionMode)
            }
            if (todoRescheduleTaskId != null) {
              putExtra(EXTRA_TODO_RESCHEDULE_TASK_ID, todoRescheduleTaskId)
            }
            parseTodoDismissNotificationId(intent)?.let { notifId ->
              putExtra(EXTRA_TODO_DISMISS_NOTIFICATION_ID, notifId)
            }
            if (audioRecorderQuickAction != null) {
              putExtra(EXTRA_AUDIO_RECORDER_QUICK_ACTION, audioRecorderQuickAction)
            }
            if (screenRecorderQuickAction != null) {
              putExtra(EXTRA_SCREEN_RECORDER_QUICK_ACTION, screenRecorderQuickAction)
            }
            if (plantScheduleMonth != null) {
              putExtra(EXTRA_PLANT_SCHEDULE_MONTH, plantScheduleMonth)
            }
            if (plantScheduleOpenSearch) {
              putExtra(EXTRA_PLANT_SCHEDULE_OPEN_SEARCH, true)
            }
            if (cameraCaptureModeName != null) {
              putExtra(EXTRA_CAMERA_CAPTURE_MODE, cameraCaptureModeName)
            }
            if (calendarDateKey != null) {
              putExtra(EXTRA_CALENDAR_DATE_KEY, calendarDateKey)
            }
            if (calendarOpenAddEvent) {
              putExtra(EXTRA_CALENDAR_OPEN_ADD_EVENT, true)
            }
            if (calendarOpenEventId != null) {
              putExtra(EXTRA_CALENDAR_OPEN_EVENT_ID, calendarOpenEventId)
            }
            if (calendarViewModeName != null) {
              putExtra(EXTRA_CALENDAR_VIEW_MODE, calendarViewModeName)
            }
            if (elementsAtomicNumber != null) {
              putExtra(EXTRA_ELEMENTS_ATOMIC_NUMBER, elementsAtomicNumber)
            }
            if (elementsOpenInspector) {
              putExtra(EXTRA_ELEMENTS_OPEN_INSPECTOR, true)
            }
            if (elementsOpenSearch) {
              putExtra(EXTRA_ELEMENTS_OPEN_SEARCH, true)
            }
            if (elementsOpenMolarMass) {
              putExtra(EXTRA_ELEMENTS_OPEN_MOLAR_MASS, true)
            }
            if (guitarTunerPresetKey != null) {
              putExtra(EXTRA_GUITAR_TUNER_PRESET, guitarTunerPresetKey)
            }
            if (guitarTunerOpenSearch) {
              putExtra(EXTRA_GUITAR_TUNER_OPEN_SEARCH, true)
            }
            if (guitarTunerRequestMic) {
              putExtra(EXTRA_GUITAR_TUNER_REQUEST_MIC, true)
            }
            if (recipeMealTimeName != null) {
              putExtra(EXTRA_RECIPE_MEAL_TIME, recipeMealTimeName)
            }
            if (recipeOpenId != null) {
              putExtra(EXTRA_RECIPE_OPEN_ID, recipeOpenId)
            }
            if (recipeOpenSearch) {
              putExtra(EXTRA_RECIPE_OPEN_SEARCH, true)
            }
            if (colorPickerHex != null) {
              putExtra(EXTRA_COLOR_PICKER_HEX, colorPickerHex)
            }
          }
        }
        startActivity(launchIntent)
        return
      } catch (_: Exception) {
        // Fall through if starting separate task fails
      }
    }
    setIntent(intent)
    initialFileState.value = incomingFile?.takeIf { it.isFile }
    expandMusicPlayerState.value = expandMusicPlayer
    if (colorPickerHex != null) {
      initialColorPickerHexState.value = colorPickerHex
    }
    if (parsedFolder != null) {
      initialFolderState.value = parsedFolder
      standaloneToolState.value = parsedTool ?: Tool.FILES
    } else if (expandMusicPlayer) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.MUSIC
    } else if (notesQuickCaptureMode != null || hasNotesNavigationExtras) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.NOTES
    } else if (todoQuickActionMode != null || todoRescheduleTaskId != null) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.TODO_LIST
    } else if (audioRecorderQuickAction != null) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.AUDIO_RECORDER
    } else if (screenRecorderQuickAction != null) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.SCREEN_RECORDER
    } else if (plantScheduleMonth != null || plantScheduleOpenSearch) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.PLANT_SCHEDULE
    } else if (cameraCaptureModeName != null) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.CAMERA
    } else if (calendarDateKey != null || calendarOpenAddEvent || calendarOpenEventId != null || calendarViewModeName != null) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.CALENDAR
    } else if (hasElementsNavigationExtras) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.ELEMENTS
    } else if (hasGuitarTunerNavigationExtras) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.GUITAR_TUNER
    } else if (hasRecipeNavigationExtras) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.RECIPES
    } else if (colorPickerHex != null) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool ?: Tool.COLOR_PICKER
    } else if (parsedTool != null) {
      initialFolderState.value = null
      standaloneToolState.value = parsedTool
    }
    applyIncomingToolActions(
      intent = intent,
      targetTool = standaloneToolState.value,
      incomingFile = incomingFile,
      expandMusicPlayer = expandMusicPlayer,
      notesQuickCaptureMode = notesQuickCaptureMode,
      todoQuickActionMode = todoQuickActionMode,
    )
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
