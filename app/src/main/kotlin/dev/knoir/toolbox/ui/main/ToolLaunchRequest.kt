package dev.knoir.toolbox.ui.main

import android.content.Context
import android.content.Intent
import dev.knoir.toolbox.ui.tools.NotesFilter
import java.io.File

const val EXTRA_UNIT_CONVERTER_VALUE = "extra_unit_converter_value"
const val EXTRA_UNIT_CONVERTER_FROM_UNIT_ID = "extra_unit_converter_from_unit_id"
const val EXTRA_CALCULATOR_VALUE = "extra_calculator_value"

/**
 * Typed representation of all incoming launch extras parsed from a shortcut, AppWidget,
 * notification, or system "Open with..." [Intent].
 */
data class ToolLaunchRequest(
  val explicitTool: Tool?,
  val incomingFile: File?,
  val folderPath: String?,
  val expandMusicPlayer: Boolean,
  val notesQuickCaptureMode: String?,
  val notesInitialFilterMode: String?,
  val notesInitialFilterLabel: String?,
  val notesOpenNoteId: String?,
  val todoQuickActionMode: String?,
  val todoRescheduleTaskId: String?,
  val todoDismissNotificationId: Int?,
  val audioRecorderQuickAction: String?,
  val screenRecorderQuickAction: String?,
  val plantScheduleMonth: Int?,
  val plantScheduleOpenSearch: Boolean,
  val cameraCaptureModeName: String?,
  val calendarDateKey: String?,
  val calendarOpenAddEvent: Boolean,
  val calendarOpenEventId: String?,
  val calendarViewModeName: String?,
  val elementsAtomicNumber: Int?,
  val elementsOpenInspector: Boolean,
  val elementsOpenSearch: Boolean,
  val elementsOpenMolarMass: Boolean,
  val guitarTunerPresetKey: String?,
  val guitarTunerOpenSearch: Boolean,
  val guitarTunerRequestMic: Boolean,
  val recipeMealTimeName: String?,
  val recipeOpenId: String?,
  val recipeOpenSearch: Boolean,
  val colorPickerHex: String?,
  val unitConverterValue: String?,
  val unitConverterFromUnitId: String?,
  val calculatorValue: String?,
) {
  val notesFilter: NotesFilter?
    get() {
      val mode = notesInitialFilterMode?.trim() ?: return null
      val label = notesInitialFilterLabel?.trim()
      return when {
        mode.equals(NOTES_FILTER_MODE_PINNED, ignoreCase = true) -> NotesFilter.Pinned
        mode.equals(NOTES_FILTER_MODE_LABEL, ignoreCase = true) && !label.isNullOrBlank() ->
          NotesFilter.Label(label)
        mode.equals(NOTES_FILTER_MODE_ALL, ignoreCase = true) -> NotesFilter.All
        else -> null
      }
    }

  val hasNotesNavigationExtras: Boolean
    get() = notesFilter != null || !notesOpenNoteId.isNullOrBlank()

  val hasElementsNavigationExtras: Boolean
    get() = elementsAtomicNumber != null ||
      elementsOpenInspector ||
      elementsOpenSearch ||
      elementsOpenMolarMass

  val hasGuitarTunerNavigationExtras: Boolean
    get() = guitarTunerPresetKey != null ||
      guitarTunerOpenSearch ||
      guitarTunerRequestMic

  val hasRecipeNavigationExtras: Boolean
    get() = recipeMealTimeName != null ||
      recipeOpenId != null ||
      recipeOpenSearch

  val hasCalendarNavigationExtras: Boolean
    get() = calendarDateKey != null ||
      calendarOpenAddEvent ||
      calendarOpenEventId != null ||
      calendarViewModeName != null

  /**
   * Resolves the effective [Tool] destination implied by explicit tool extras or tool-specific
   * deep-link payloads.
   */
  val resolvedTool: Tool?
    get() = when {
      folderPath != null -> explicitTool ?: Tool.FILES
      expandMusicPlayer -> explicitTool ?: Tool.MUSIC
      notesQuickCaptureMode != null || hasNotesNavigationExtras -> explicitTool ?: Tool.NOTES
      todoQuickActionMode != null || todoRescheduleTaskId != null -> explicitTool ?: Tool.TODO_LIST
      audioRecorderQuickAction != null -> explicitTool ?: Tool.AUDIO_RECORDER
      screenRecorderQuickAction != null -> explicitTool ?: Tool.SCREEN_RECORDER
      plantScheduleMonth != null || plantScheduleOpenSearch -> explicitTool ?: Tool.PLANT_SCHEDULE
      cameraCaptureModeName != null -> explicitTool ?: Tool.CAMERA
      hasCalendarNavigationExtras -> explicitTool ?: Tool.CALENDAR
      hasElementsNavigationExtras -> explicitTool ?: Tool.ELEMENTS
      hasGuitarTunerNavigationExtras -> explicitTool ?: Tool.GUITAR_TUNER
      hasRecipeNavigationExtras -> explicitTool ?: Tool.RECIPES
      colorPickerHex != null -> explicitTool ?: Tool.COLOR_PICKER
      unitConverterValue != null || unitConverterFromUnitId != null -> explicitTool ?: Tool.UNIT_CONVERTER
      calculatorValue != null -> explicitTool ?: Tool.CALCULATOR
      else -> explicitTool
    }

  /**
   * Copies all non-null/active launch extras onto [targetIntent] when forwarding a launch into a
   * separate standalone task.
   */
  fun copyExtrasTo(targetIntent: Intent) {
    incomingFile?.takeIf { it.isFile }?.absolutePath?.let {
      targetIntent.putExtra(EXTRA_INITIAL_FILE_PATH, it)
    }
    if (expandMusicPlayer) {
      targetIntent.putExtra(EXTRA_EXPAND_MUSIC_PLAYER, true)
    }
    notesQuickCaptureMode?.let { targetIntent.putExtra(EXTRA_NOTES_QUICK_CAPTURE_MODE, it) }
    notesInitialFilterMode?.let { targetIntent.putExtra(EXTRA_NOTES_INITIAL_FILTER_MODE, it) }
    notesInitialFilterLabel?.let { targetIntent.putExtra(EXTRA_NOTES_INITIAL_FILTER_LABEL, it) }
    notesOpenNoteId?.let { targetIntent.putExtra(EXTRA_NOTES_OPEN_NOTE_ID, it) }
    todoQuickActionMode?.let { targetIntent.putExtra(EXTRA_TODO_QUICK_ACTION_MODE, it) }
    todoRescheduleTaskId?.let { targetIntent.putExtra(EXTRA_TODO_RESCHEDULE_TASK_ID, it) }
    todoDismissNotificationId?.let { targetIntent.putExtra(EXTRA_TODO_DISMISS_NOTIFICATION_ID, it) }
    audioRecorderQuickAction?.let { targetIntent.putExtra(EXTRA_AUDIO_RECORDER_QUICK_ACTION, it) }
    screenRecorderQuickAction?.let { targetIntent.putExtra(EXTRA_SCREEN_RECORDER_QUICK_ACTION, it) }
    plantScheduleMonth?.let { targetIntent.putExtra(EXTRA_PLANT_SCHEDULE_MONTH, it) }
    if (plantScheduleOpenSearch) {
      targetIntent.putExtra(EXTRA_PLANT_SCHEDULE_OPEN_SEARCH, true)
    }
    cameraCaptureModeName?.let { targetIntent.putExtra(EXTRA_CAMERA_CAPTURE_MODE, it) }
    calendarDateKey?.let { targetIntent.putExtra(EXTRA_CALENDAR_DATE_KEY, it) }
    if (calendarOpenAddEvent) {
      targetIntent.putExtra(EXTRA_CALENDAR_OPEN_ADD_EVENT, true)
    }
    calendarOpenEventId?.let { targetIntent.putExtra(EXTRA_CALENDAR_OPEN_EVENT_ID, it) }
    calendarViewModeName?.let { targetIntent.putExtra(EXTRA_CALENDAR_VIEW_MODE, it) }
    elementsAtomicNumber?.let { targetIntent.putExtra(EXTRA_ELEMENTS_ATOMIC_NUMBER, it) }
    if (elementsOpenInspector) {
      targetIntent.putExtra(EXTRA_ELEMENTS_OPEN_INSPECTOR, true)
    }
    if (elementsOpenSearch) {
      targetIntent.putExtra(EXTRA_ELEMENTS_OPEN_SEARCH, true)
    }
    if (elementsOpenMolarMass) {
      targetIntent.putExtra(EXTRA_ELEMENTS_OPEN_MOLAR_MASS, true)
    }
    guitarTunerPresetKey?.let { targetIntent.putExtra(EXTRA_GUITAR_TUNER_PRESET, it) }
    if (guitarTunerOpenSearch) {
      targetIntent.putExtra(EXTRA_GUITAR_TUNER_OPEN_SEARCH, true)
    }
    if (guitarTunerRequestMic) {
      targetIntent.putExtra(EXTRA_GUITAR_TUNER_REQUEST_MIC, true)
    }
    recipeMealTimeName?.let { targetIntent.putExtra(EXTRA_RECIPE_MEAL_TIME, it) }
    recipeOpenId?.let { targetIntent.putExtra(EXTRA_RECIPE_OPEN_ID, it) }
    if (recipeOpenSearch) {
      targetIntent.putExtra(EXTRA_RECIPE_OPEN_SEARCH, true)
    }
    colorPickerHex?.let { targetIntent.putExtra(EXTRA_COLOR_PICKER_HEX, it) }
    unitConverterValue?.let { targetIntent.putExtra(EXTRA_UNIT_CONVERTER_VALUE, it) }
    unitConverterFromUnitId?.let { targetIntent.putExtra(EXTRA_UNIT_CONVERTER_FROM_UNIT_ID, it) }
    calculatorValue?.let { targetIntent.putExtra(EXTRA_CALCULATOR_VALUE, it) }
  }
}

fun parseUnitConverterValue(intent: Intent?): String? =
  intent?.getStringExtra(EXTRA_UNIT_CONVERTER_VALUE)?.trim()?.takeIf { it.isNotEmpty() }

fun parseUnitConverterFromUnitId(intent: Intent?): String? =
  intent?.getStringExtra(EXTRA_UNIT_CONVERTER_FROM_UNIT_ID)?.trim()?.takeIf { it.isNotEmpty() }

fun parseCalculatorValue(intent: Intent?): String? =
  intent?.getStringExtra(EXTRA_CALCULATOR_VALUE)?.trim()?.takeIf { it.isNotEmpty() }

fun createUnitConverterIntent(
  context: Context,
  value: String? = null,
  fromUnitId: String? = null,
): Intent = createStandaloneToolIntent(context, Tool.UNIT_CONVERTER).apply {
  value?.trim()?.takeIf { it.isNotEmpty() }?.let { putExtra(EXTRA_UNIT_CONVERTER_VALUE, it) }
  fromUnitId?.trim()?.takeIf { it.isNotEmpty() }?.let { putExtra(EXTRA_UNIT_CONVERTER_FROM_UNIT_ID, it) }
}

fun createCalculatorIntent(
  context: Context,
  value: String? = null,
): Intent = createStandaloneToolIntent(context, Tool.CALCULATOR).apply {
  value?.trim()?.takeIf { it.isNotEmpty() }?.let { putExtra(EXTRA_CALCULATOR_VALUE, it) }
}

/**
 * Parses an incoming [Intent] into a structured [ToolLaunchRequest].
 */
fun parseToolLaunchRequest(
  context: Context,
  intent: Intent?,
): ToolLaunchRequest {
  val parsedTool = parseStandaloneTool(intent)
  val incomingFile = resolveIncomingIntentFile(context, intent)
  val parsedFolder = parseFolderShortcut(intent)
    ?: if (parsedTool == Tool.FILES && incomingFile != null) {
      if (incomingFile.isDirectory) incomingFile.absolutePath else incomingFile.parentFile?.absolutePath
    } else {
      null
    }
  return ToolLaunchRequest(
    explicitTool = parsedTool,
    incomingFile = incomingFile,
    folderPath = parsedFolder,
    expandMusicPlayer = parseExpandMusicPlayer(intent),
    notesQuickCaptureMode = parseNotesQuickCaptureMode(intent),
    notesInitialFilterMode = intent?.getStringExtra(EXTRA_NOTES_INITIAL_FILTER_MODE)?.trim()?.takeIf { it.isNotEmpty() },
    notesInitialFilterLabel = intent?.getStringExtra(EXTRA_NOTES_INITIAL_FILTER_LABEL)?.trim()?.takeIf { it.isNotEmpty() },
    notesOpenNoteId = intent?.getStringExtra(EXTRA_NOTES_OPEN_NOTE_ID)?.takeIf { it.isNotBlank() },
    todoQuickActionMode = parseTodoQuickActionMode(intent),
    todoRescheduleTaskId = parseTodoRescheduleTaskId(intent),
    todoDismissNotificationId = parseTodoDismissNotificationId(intent),
    audioRecorderQuickAction = parseAudioRecorderQuickAction(intent),
    screenRecorderQuickAction = parseScreenRecorderQuickAction(intent),
    plantScheduleMonth = parsePlantScheduleMonth(intent),
    plantScheduleOpenSearch = parsePlantScheduleOpenSearch(intent),
    cameraCaptureModeName = parseCameraCaptureModeName(intent),
    calendarDateKey = parseCalendarDateKey(intent),
    calendarOpenAddEvent = parseCalendarOpenAddEvent(intent),
    calendarOpenEventId = parseCalendarOpenEventId(intent),
    calendarViewModeName = parseCalendarViewModeName(intent),
    elementsAtomicNumber = parseElementsAtomicNumber(intent),
    elementsOpenInspector = parseElementsOpenInspector(intent),
    elementsOpenSearch = parseElementsOpenSearch(intent),
    elementsOpenMolarMass = parseElementsOpenMolarMass(intent),
    guitarTunerPresetKey = parseGuitarTunerPresetKey(intent),
    guitarTunerOpenSearch = parseGuitarTunerOpenSearch(intent),
    guitarTunerRequestMic = parseGuitarTunerRequestMic(intent),
    recipeMealTimeName = parseRecipeMealTimeName(intent),
    recipeOpenId = parseRecipeOpenId(intent),
    recipeOpenSearch = parseRecipeOpenSearch(intent),
    colorPickerHex = parseColorPickerHex(intent),
    unitConverterValue = parseUnitConverterValue(intent),
    unitConverterFromUnitId = parseUnitConverterFromUnitId(intent),
    calculatorValue = parseCalculatorValue(intent),
  )
}
