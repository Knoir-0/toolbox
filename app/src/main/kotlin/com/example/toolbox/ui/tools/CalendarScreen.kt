package com.example.toolbox.ui.tools

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.toolbox.ui.main.AppPermission
import com.example.toolbox.ui.main.NavigationPreferencesBridge
import com.example.toolbox.ui.main.ThemeMode
import com.example.toolbox.ui.theme.Button
import com.example.toolbox.ui.theme.CircleShape
import com.example.toolbox.ui.theme.FloatingActionButton
import com.example.toolbox.ui.theme.HorizontalHexagonShape
import com.example.toolbox.ui.theme.TextButton
import com.example.toolbox.ui.theme.ToolboxTheme
import com.example.toolbox.ui.theme.currentHexagonIconButtons
import com.example.toolbox.ui.theme.toolboxScreenBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findHostActivity()
  else -> null
}

@Composable
private fun resolveCalendarEventAccentColor(event: CalendarEvent): Color {
  return if (event.isTodoTask) {
    MaterialTheme.colorScheme.primary
  } else {
    event.color.accentColor
  }
}

@Composable
private fun resolveCalendarEventContainerColor(
  event: CalendarEvent,
  isDarkTheme: Boolean,
): Color {
  return if (event.isTodoTask) {
    if (event.isCompletedTask) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
    } else {
      MaterialTheme.colorScheme.primaryContainer
    }
  } else {
    event.color.containerColor(isDarkTheme)
  }
}

@Composable
private fun resolveCalendarEventContentColor(
  event: CalendarEvent,
  isDarkTheme: Boolean,
): Color {
  return if (event.isTodoTask) {
    if (event.isCompletedTask) {
      MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
      MaterialTheme.colorScheme.onPrimaryContainer
    }
  } else {
    event.color.contentColor(isDarkTheme)
  }
}

@OptIn(
  ExperimentalMaterial3Api::class,
  ExperimentalFoundationApi::class,
  ExperimentalLayoutApi::class,
)
@Composable
fun CalendarScreen(
  modifier: Modifier = Modifier,
  repository: CalendarRepository? = null,
  todoRepository: TodoListRepository? = null,
  initialCalendarAccessGranted: Boolean? = null,
  initialDeviceCalendars: List<DeviceCalendarInfo>? = null,
  onRequestCalendarSystemAccess: (((Boolean) -> Unit) -> Unit)? = null,
  onOpenColorPicker: ((String) -> Unit)? = null,
  onOpenNotes: (() -> Unit)? = null,
  onOpenTodoList: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val themePrimaryArgb = MaterialTheme.colorScheme.primary.toArgb()

  val isDarkTheme = when (NavigationPreferencesBridge.themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val isInMemoryTestOrPreview = isInspection || repository != null || initialDeviceCalendars != null

  val previewDeviceCalendars = remember(isInspection) {
    if (isInspection) {
      listOf(
        DeviceCalendarInfo(
          id = 1L,
          displayName = "Personal",
          accountName = "alex@example.com",
          colorArgb = 0xFF039BE5.toInt(),
          isVisible = true,
          isPrimary = true,
          accessLevel = CalendarContract.Calendars.CAL_ACCESS_OWNER,
        ),
        DeviceCalendarInfo(
          id = 2L,
          displayName = "Work",
          accountName = "alex@company.com",
          colorArgb = 0xFF3F51B5.toInt(),
          isVisible = true,
          isPrimary = false,
          accessLevel = CalendarContract.Calendars.CAL_ACCESS_EDITOR,
        ),
      )
    } else {
      emptyList()
    }
  }

  val repo = remember(repository, context, isInspection) {
    repository ?: if (isInspection) {
      val today = CalendarDay.today()
      InMemoryCalendarRepository(
        initialEvents = listOf(
          CalendarEvent(
            id = "sample_standup",
            title = "Team Design Sync",
            description = "Review Q4 roadmap and Material 3 components",
            location = "Room 302 • Meet",
            startMillis = today.withTime(10, 0),
            endMillis = today.withTime(11, 0),
            color = CalendarEventColor.PEACOCK,
            recurrence = CalendarRecurrence.WEEKDAYS,
            isFavorite = true,
            deviceCalendarId = 2L,
            deviceEventId = 101L,
            deviceCalendarName = "Work",
            deviceAccountName = "alex@company.com",
          ),
          CalendarEvent(
            id = "sample_workout",
            title = "Evening Run & Stretch",
            description = "5K neighborhood loop",
            location = "Lakeside Trail",
            startMillis = today.withTime(17, 30),
            endMillis = today.withTime(18, 30),
            color = CalendarEventColor.SAGE,
            deviceCalendarId = 1L,
            deviceEventId = 102L,
            deviceCalendarName = "Personal",
            deviceAccountName = "alex@example.com",
          ),
        ),
      )
    } else {
      SharedPreferencesCalendarRepository(context)
    }
  }

  val todoRepo = remember(todoRepository, context, isInspection) {
    todoRepository ?: if (isInspection) {
      val today = CalendarDay.today()
      InMemoryTodoListRepository(
        initialTasks = listOf(
          TodoItem(
            id = "sample_todo_1",
            title = "Prepare release notes",
            scheduledAtMillis = today.withTime(14, 0),
          ),
        ),
      )
    } else {
      SharedPreferencesTodoListRepository(context)
    }
  }

  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  val lifecycleOwner = LocalLifecycleOwner.current

  val calendarAppPermissionSettingGranted = NavigationPreferencesBridge.isPermissionGranted(AppPermission.CALENDAR)

  var userGrantedCalendarAccess by remember(repo, initialCalendarAccessGranted, isInspection) {
    mutableStateOf(
      when {
        initialCalendarAccessGranted != null -> initialCalendarAccessGranted
        isInspection -> true
        else -> repo.isDeviceCalendarAccessGranted()
      }
    )
  }
  var hasReadCalendarPermission by remember {
    mutableStateOf(
      isInspection ||
        initialCalendarAccessGranted == true ||
        repository != null ||
        DeviceCalendarHelper.hasReadPermission(context)
    )
  }
  var hasWriteCalendarPermission by remember {
    mutableStateOf(
      isInspection ||
        initialCalendarAccessGranted == true ||
        repository != null ||
        DeviceCalendarHelper.hasWritePermission(context)
    )
  }

  val isCalendarAccessGranted = if (isInMemoryTestOrPreview || initialCalendarAccessGranted != null) {
    userGrantedCalendarAccess
  } else {
    userGrantedCalendarAccess && calendarAppPermissionSettingGranted && hasReadCalendarPermission
  }

  var isPermissionPromptVisible by rememberSaveable { mutableStateOf(false) }
  var awaitingSystemSettingsGrant by rememberSaveable { mutableStateOf(false) }

  var syncDeviceCalendars by remember { mutableStateOf(repo.getSyncDeviceCalendars()) }
  var storedEnabledDeviceCalendarIds by remember { mutableStateOf(repo.getEnabledDeviceCalendarIds()) }
  var preferredTargetCalendarId by remember { mutableStateOf(repo.getPreferredTargetCalendarId()) }
  var favoriteEventKeys by remember { mutableStateOf(repo.getFavoriteEventKeys()) }
  var deviceCalendars by remember(initialDeviceCalendars, isInspection) {
    mutableStateOf(initialDeviceCalendars ?: previewDeviceCalendars)
  }
  var deviceEvents by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
  var deviceCalendarRefreshTick by remember { mutableIntStateOf(0) }

  fun completeGrantCalendarAccess() {
    userGrantedCalendarAccess = true
    repo.setDeviceCalendarAccessGranted(true)
    isPermissionPromptVisible = false
    awaitingSystemSettingsGrant = false
    if (!syncDeviceCalendars) {
      syncDeviceCalendars = true
      repo.setSyncDeviceCalendars(true)
    }
    deviceCalendarRefreshTick++
    if (!isInspection) {
      CalendarWidgets.updateAllWidgets(context)
    }
  }

  val calendarPermissionsLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { _ ->
    val readGranted = DeviceCalendarHelper.hasReadPermission(context)
    val writeGranted = DeviceCalendarHelper.hasWritePermission(context)
    hasReadCalendarPermission = readGranted
    hasWriteCalendarPermission = writeGranted
    if (readGranted) {
      completeGrantCalendarAccess()
    } else {
      val hostActivity = context.findHostActivity()
      val canShowRationale = hostActivity != null &&
        ActivityCompat.shouldShowRequestPermissionRationale(hostActivity, Manifest.permission.READ_CALENDAR)
      if (!canShowRationale && repo.hasPromptedDeviceCalendarPermission()) {
        awaitingSystemSettingsGrant = true
        openAppPermissionSystemSettings(context, AppPermission.CALENDAR)
      }
    }
  }

  fun requestCalendarPermissionPrompt() {
    isPermissionPromptVisible = true
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
  }

  fun requestDeviceCalendarAccess(openSettingsIfAlreadyDenied: Boolean = false) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    if (onRequestCalendarSystemAccess != null) {
      onRequestCalendarSystemAccess { granted ->
        if (granted) {
          hasReadCalendarPermission = true
          hasWriteCalendarPermission = true
          completeGrantCalendarAccess()
        }
      }
      return
    }
    if (isInspection) {
      completeGrantCalendarAccess()
      return
    }
    if (!NavigationPreferencesBridge.isPermissionGranted(AppPermission.CALENDAR)) {
      NavigationPreferencesBridge.activeRepository?.grantPermission(AppPermission.CALENDAR)
    }
    if (repository != null && initialCalendarAccessGranted != null) {
      hasReadCalendarPermission = true
      hasWriteCalendarPermission = true
      completeGrantCalendarAccess()
      return
    }
    val osRead = DeviceCalendarHelper.hasOsReadPermission(context)
    val osWrite = DeviceCalendarHelper.hasOsWritePermission(context)
    if (osRead && osWrite) {
      hasReadCalendarPermission = true
      hasWriteCalendarPermission = true
      completeGrantCalendarAccess()
      return
    }
    val hadPromptedBefore = repo.hasPromptedDeviceCalendarPermission()
    repo.setHasPromptedDeviceCalendarPermission(true)
    try {
      calendarPermissionsLauncher.launch(
        arrayOf(
          Manifest.permission.READ_CALENDAR,
          Manifest.permission.WRITE_CALENDAR,
        )
      )
    } catch (_: Throwable) {
      if (openSettingsIfAlreadyDenied || hadPromptedBefore) {
        awaitingSystemSettingsGrant = true
        openAppPermissionSystemSettings(context, AppPermission.CALENDAR)
      }
    }
  }

  DisposableEffect(lifecycleOwner, isInspection, isInMemoryTestOrPreview) {
    if (isInspection || isInMemoryTestOrPreview) {
      onDispose {}
    } else {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          val readGranted = DeviceCalendarHelper.hasReadPermission(context)
          val writeGranted = DeviceCalendarHelper.hasWritePermission(context)
          hasReadCalendarPermission = readGranted
          hasWriteCalendarPermission = writeGranted
          if (readGranted && awaitingSystemSettingsGrant) {
            completeGrantCalendarAccess()
          } else {
            deviceCalendarRefreshTick++
          }
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }
  }

  LaunchedEffect(Unit) {
    if (!isInspection) {
      // Clear any legacy local event alarms from older builds
      CalendarNotificationHelper.syncEventAlarms(context, repo.loadEvents())
    }
    while (true) {
      delay(30_000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  val today = remember(nowMillis) { CalendarDay.today(nowMillis) }
  var selectedYear by rememberSaveable { mutableIntStateOf(today.year) }
  var selectedMonth by rememberSaveable { mutableIntStateOf(today.month) }
  var selectedDayOfMonth by rememberSaveable { mutableIntStateOf(today.dayOfMonth) }

  val selectedDay = remember(selectedYear, selectedMonth, selectedDayOfMonth) {
    val maxDay = CalendarEngine.daysInMonth(selectedYear, selectedMonth)
    CalendarDay(selectedYear, selectedMonth.coerceIn(1, 12), selectedDayOfMonth.coerceIn(1, maxDay))
  }

  fun setSelectedDay(day: CalendarDay) {
    selectedYear = day.year
    selectedMonth = day.month
    selectedDayOfMonth = day.dayOfMonth
  }

  var inMemoryEvents by remember { mutableStateOf(repo.loadEvents()) }
  var viewMode by remember { mutableStateOf(repo.getViewMode()) }
  var showTodos by remember { mutableStateOf(repo.getShowTodos()) }

  // Load device calendars & expanded event instances off the main thread whenever permission, year, or filter changes
  LaunchedEffect(
    isInspection,
    isCalendarAccessGranted,
    hasReadCalendarPermission,
    syncDeviceCalendars,
    selectedYear,
    storedEnabledDeviceCalendarIds,
    favoriteEventKeys,
    deviceCalendarRefreshTick,
    initialDeviceCalendars,
  ) {
    if (isInspection || initialDeviceCalendars != null) {
      deviceCalendars = initialDeviceCalendars ?: previewDeviceCalendars
      return@LaunchedEffect
    }
    if (!isCalendarAccessGranted || !hasReadCalendarPermission) {
      deviceCalendars = emptyList()
      deviceEvents = emptyList()
      return@LaunchedEffect
    }
    val (loadedCalendars, loadedEvents) = withContext(Dispatchers.IO) {
      val cals = DeviceCalendarHelper.queryDeviceCalendars(context)
      if (!syncDeviceCalendars || cals.isEmpty()) {
        cals to emptyList()
      } else {
        val enabledIds = CalendarEngine.resolveActiveDeviceCalendarIds(cals, storedEnabledDeviceCalendarIds)
        if (enabledIds.isEmpty()) {
          cals to emptyList()
        } else {
          val rangeStart = CalendarDay(selectedYear - 1, 1, 1).plusDays(-7).toStartOfDayMillis()
          val rangeEnd = CalendarDay(selectedYear + 1, 12, 31).plusDays(7).toEndOfDayMillis()
          val evs = DeviceCalendarHelper.queryEventsInRange(
            context = context,
            rangeStartMillis = rangeStart,
            rangeEndMillis = rangeEnd,
            calendarsById = cals.associateBy { it.id },
            enabledCalendarIds = enabledIds,
            favoriteKeys = favoriteEventKeys,
            colorOverrides = repo.getDeviceEventColorOverrides(),
          )
          cals to evs
        }
      }
    }
    deviceCalendars = loadedCalendars
    deviceEvents = loadedEvents
  }

  val activeDeviceCalendarIds = remember(deviceCalendars, storedEnabledDeviceCalendarIds, syncDeviceCalendars) {
    if (!syncDeviceCalendars) {
      emptySet()
    } else {
      CalendarEngine.resolveActiveDeviceCalendarIds(deviceCalendars, storedEnabledDeviceCalendarIds)
    }
  }

  val writableDeviceCalendars = remember(deviceCalendars, hasWriteCalendarPermission) {
    if (!hasWriteCalendarPermission) emptyList() else deviceCalendars.filter { it.isWritable }
  }

  val projectedTodoEvents = remember(
    isCalendarAccessGranted,
    showTodos,
    selectedYear,
    selectedMonth,
    themePrimaryArgb,
    deviceCalendarRefreshTick,
  ) {
    if (!isCalendarAccessGranted || !showTodos) {
      emptyList()
    } else {
      val activeTasks = todoRepo.loadTasks()
      val completedTasks = todoRepo.loadCompletedTasks(getTodayDateKey())
      CalendarEngine.projectTodoTasksToCalendarEvents(
        tasks = activeTasks,
        completedTasks = completedTasks,
        themeColorArgb = themePrimaryArgb,
      )
    }
  }

  val allEvents = remember(
    isCalendarAccessGranted,
    inMemoryEvents,
    deviceEvents,
    projectedTodoEvents,
    syncDeviceCalendars,
  ) {
    if (!isCalendarAccessGranted) {
      emptyList()
    } else {
      val activeDeviceAndInMemory = if (syncDeviceCalendars || deviceCalendars.isEmpty()) {
        inMemoryEvents + deviceEvents
      } else {
        inMemoryEvents.filterNot { it.isDeviceCalendarEvent }
      }
      activeDeviceAndInMemory + projectedTodoEvents
    }
  }

  // Search & Catalog Overlay State (Section 5.7 of DESIGN_LANGUAGE.md)
  var isSearchActive by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var searchTodosOnly by rememberSaveable { mutableStateOf(false) }
  var searchDeviceCalendarIdFilter by rememberSaveable { mutableStateOf<Long?>(null) }
  var searchFavoritesOnly by rememberSaveable { mutableStateOf(false) }

  // Multi-selection State (Section 5.5 of DESIGN_LANGUAGE.md)
  var isSelectionMode by rememberSaveable { mutableStateOf(false) }
  var selectedEventIds by remember { mutableStateOf(setOf<String>()) }
  var showSelectionOverflowMenu by remember { mutableStateOf(false) }

  // Full-Screen Event View / Editor & Dialog States
  var isEventEditorActive by remember { mutableStateOf(false) }
  var editingEvent by remember { mutableStateOf<CalendarEvent?>(null) }
  var prefillEvent by remember { mutableStateOf<CalendarEvent?>(null) }
  var editorInitialHour by remember { mutableIntStateOf(9) }
  var inspectingEvents by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
  var pendingDeleteEvents by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
  var showFilterCalendarsDialog by remember { mutableStateOf(false) }

  fun closeSearch() {
    isSearchActive = false
    searchQuery = ""
    searchTodosOnly = false
    searchDeviceCalendarIdFilter = null
    searchFavoritesOnly = false
    focusManager.clearFocus()
  }

  fun exitSelectionMode() {
    isSelectionMode = false
    selectedEventIds = emptySet()
  }

  LaunchedEffect(isCalendarAccessGranted) {
    if (!isCalendarAccessGranted) {
      closeSearch()
      exitSelectionMode()
      inspectingEvents = emptyList()
      isEventEditorActive = false
      editingEvent = null
      prefillEvent = null
      showFilterCalendarsDialog = false
    }
  }

  val selectableUserEvents = remember(inMemoryEvents, deviceEvents) {
    (inMemoryEvents + deviceEvents).filter { !it.isReadOnlyBuiltIn }
  }

  fun persistInMemoryEvents(updated: List<CalendarEvent>) {
    val clean = updated.filter { !it.isTodoTask }
    inMemoryEvents = clean
    repo.saveEvents(clean)
    val remainingIds = (clean.filter { !it.isReadOnlyBuiltIn }.map { it.id } +
      deviceEvents.filter { !it.isReadOnlyBuiltIn }.map { it.id }).toSet()
    selectedEventIds = selectedEventIds.intersect(remainingIds)
    if (selectedEventIds.isEmpty()) {
      isSelectionMode = false
    }
  }

  fun toggleEventFavorite(event: CalendarEvent) {
    if (event.isReadOnlyBuiltIn) return
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    if (event.isDeviceCalendarEvent && !isInMemoryTestOrPreview) {
      val favKey = event.favoriteKey
      val isNowFavorite = favKey !in favoriteEventKeys
      val updatedKeys = if (isNowFavorite) favoriteEventKeys + favKey else favoriteEventKeys - favKey
      favoriteEventKeys = updatedKeys
      repo.setFavoriteEventKeys(updatedKeys)
      deviceEvents = deviceEvents.map {
        if (it.favoriteKey == favKey) it.copy(isFavorite = isNowFavorite) else it
      }
      if (!isInspection) {
        CalendarWidgets.updateAllWidgets(context)
      }
    } else {
      val updated = inMemoryEvents.map {
        if (it.id == event.id) it.copy(isFavorite = !it.isFavorite) else it
      }
      persistInMemoryEvents(updated)
    }
  }

  fun toggleEventSelection(eventId: String) {
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    val next = if (eventId in selectedEventIds) {
      selectedEventIds - eventId
    } else {
      selectedEventIds + eventId
    }
    selectedEventIds = next
    if (next.isEmpty()) {
      isSelectionMode = false
    }
  }

  fun openNewEventView(day: CalendarDay = selectedDay, initialHour: Int = 9) {
    if (!isCalendarAccessGranted) {
      requestCalendarPermissionPrompt()
      return
    }
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    setSelectedDay(day)
    inspectingEvents = emptyList()
    editingEvent = null
    prefillEvent = null
    editorInitialHour = initialHour.coerceIn(0, 23)
    isEventEditorActive = true
  }

  fun openEditEventView(event: CalendarEvent) {
    if (!isCalendarAccessGranted) {
      requestCalendarPermissionPrompt()
      return
    }
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    if (event.isReadOnlyBuiltIn) {
      // Projected To-Do task or read-only device calendar -> duplicate as editable device calendar event
      editingEvent = null
      prefillEvent = event.copy(
        id = UUID.randomUUID().toString(),
        linkedTodoTaskId = null,
        isCompletedTask = false,
        todoSubtasksSummary = "",
        deviceCalendarId = null,
        deviceEventId = null,
        deviceCalendarName = null,
        deviceAccountName = null,
        deviceCalendarColorArgb = null,
        isDeviceEventWritable = true,
        isPreExpandedInstance = false,
      )
    } else {
      editingEvent = event
      prefillEvent = null
    }
    isEventEditorActive = true
  }

  fun duplicateEvents(eventsToCopy: List<CalendarEvent>) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    val writableById = writableDeviceCalendars.associateBy { it.id }
    val fallbackCalId = CalendarEngine.resolveDefaultTargetDeviceCalendarId(
      preferredId = preferredTargetCalendarId,
      writableCalendars = writableDeviceCalendars,
      enabledDeviceCalendarIds = activeDeviceCalendarIds,
      syncEnabled = syncDeviceCalendars,
    )
    val fallbackCal = fallbackCalId?.let { writableById[it] }

    var copiedCount = 0
    val inMemoryCopies = mutableListOf<CalendarEvent>()

    eventsToCopy.forEach { orig ->
      val copyEvent = orig.copy(
        id = UUID.randomUUID().toString(),
        title = "${orig.title} (Copy)",
        linkedTodoTaskId = null,
        isCompletedTask = false,
        todoSubtasksSummary = "",
        notifiedTriggerMillis = null,
        isPreExpandedInstance = false,
      )
      val targetCal = orig.deviceCalendarId?.let { writableById[it] } ?: fallbackCal
      if (!isInMemoryTestOrPreview) {
        if (targetCal != null && DeviceCalendarHelper.hasWritePermission(context)) {
          val insertedId = DeviceCalendarHelper.insertDeviceEvent(context, copyEvent, targetCal)
          if (insertedId != null) {
            copiedCount++
          }
        }
      } else {
        inMemoryCopies.add(
          copyEvent.copy(
            deviceCalendarId = targetCal?.id ?: orig.deviceCalendarId,
            deviceCalendarName = targetCal?.displayName ?: orig.deviceCalendarName,
            deviceAccountName = targetCal?.accountName ?: orig.deviceAccountName,
            deviceCalendarColorArgb = targetCal?.colorArgb ?: orig.deviceCalendarColorArgb,
          )
        )
        copiedCount++
      }
    }

    if (inMemoryCopies.isNotEmpty()) {
      persistInMemoryEvents(inMemoryCopies + inMemoryEvents)
    }
    if (copiedCount > 0 && !isInMemoryTestOrPreview) {
      deviceCalendarRefreshTick++
      if (!isInspection) {
        CalendarWidgets.updateAllWidgets(context)
      }
    }
    if (copiedCount > 0) {
      Toast.makeText(
        context,
        if (copiedCount == 1) "Duplicated \"${eventsToCopy.first().title} (Copy)\"" else "Duplicated $copiedCount events",
        Toast.LENGTH_SHORT,
      ).show()
    } else if (!hasWriteCalendarPermission) {
      Toast.makeText(
        context,
        "Calendar write permission is required to duplicate events",
        Toast.LENGTH_SHORT,
      ).show()
    }
  }

  // Handle incoming widget / cross-tool navigation requests (deferred until user provides calendar access)
  LaunchedEffect(CalendarEngine.pendingNavigationRequest, isCalendarAccessGranted) {
    val pending = CalendarEngine.pendingNavigationRequest ?: return@LaunchedEffect
    if (!isCalendarAccessGranted) {
      isPermissionPromptVisible = true
      return@LaunchedEffect
    }
    val req = CalendarEngine.consumePendingNavigationRequest() ?: return@LaunchedEffect
    req.targetDay?.let { setSelectedDay(it) }
    req.viewMode?.let {
      viewMode = it
      repo.setViewMode(it)
    }
    if (req.openAddEvent) {
      openNewEventView(req.targetDay ?: selectedDay)
    } else if (!req.openEventId.isNullOrBlank()) {
      val target = allEvents.firstOrNull { it.id == req.openEventId }
      if (target != null) {
        setSelectedDay(target.startDay)
        isEventEditorActive = false
        editingEvent = null
        prefillEvent = null
        inspectingEvents = listOf(target)
      }
    }
  }

  val resolvedInspectingEvents = remember(inspectingEvents, allEvents) {
    inspectingEvents.map { inspected ->
      allEvents.firstOrNull { it.id == inspected.id }
        ?: allEvents.firstOrNull {
          inspected.isDeviceCalendarEvent &&
            it.deviceEventId == inspected.deviceEventId &&
            it.deviceCalendarId == inspected.deviceCalendarId &&
            it.startDay == inspected.startDay
        }
        ?: inspected
    }
  }

  BackHandler(enabled = isEventEditorActive || inspectingEvents.isNotEmpty() || isSelectionMode || isSearchActive) {
    when {
      isEventEditorActive -> {
        focusManager.clearFocus()
        isEventEditorActive = false
        editingEvent = null
        prefillEvent = null
      }
      inspectingEvents.isNotEmpty() -> inspectingEvents = emptyList()
      isSelectionMode -> exitSelectionMode()
      isSearchActive -> closeSearch()
    }
  }

  val effectiveEnabledDeviceIds: Set<Long>? = remember(
    isCalendarAccessGranted,
    deviceCalendars,
    activeDeviceCalendarIds,
  ) {
    if (!isCalendarAccessGranted || deviceCalendars.isEmpty()) null else activeDeviceCalendarIds
  }

  val selectedDayOccurrences = remember(allEvents, selectedDay, showTodos, effectiveEnabledDeviceIds) {
    CalendarEngine.occurrencesForDay(
      events = allEvents,
      day = selectedDay,
      showTodos = showTodos,
      enabledDeviceCalendarIds = effectiveEnabledDeviceIds,
    )
  }

  val topBarTitle = remember(isCalendarAccessGranted, selectedDay, viewMode) {
    if (!isCalendarAccessGranted) {
      "Calendar"
    } else {
      when (viewMode) {
        CalendarViewMode.MONTH, CalendarViewMode.SCHEDULE ->
          CalendarEngine.formatMonthYearTitle(selectedDay.year, selectedDay.month)
        CalendarViewMode.DAY ->
          "${selectedDay.monthShortName} ${selectedDay.dayOfMonth}, ${selectedDay.year}"
        CalendarViewMode.WEEK -> {
          val weekDays = CalendarEngine.buildWeekDays(selectedDay)
          val first = weekDays.first()
          val last = weekDays.last()
          if (first.month == last.month) {
            "${first.monthShortName} ${first.dayOfMonth}–${last.dayOfMonth}, ${first.year}"
          } else {
            "${first.monthShortName} ${first.dayOfMonth} – ${last.monthShortName} ${last.dayOfMonth}"
          }
        }
      }
    }
  }

  val topBarSubtext = remember(isCalendarAccessGranted, selectedDay, selectedDayOccurrences, today) {
    if (!isCalendarAccessGranted) {
      "Calendar access locked • Grant access to device calendar"
    } else {
      val countText = when (val c = selectedDayOccurrences.size) {
        0 -> "No events"
        1 -> "1 event"
        else -> "$c events"
      }
      if (selectedDay == today) {
        "Today • ${selectedDay.dayOfWeekShortLabel}, ${selectedDay.monthShortName} ${selectedDay.dayOfMonth} • $countText"
      } else {
        "${selectedDay.dayOfWeekShortLabel}, ${selectedDay.monthShortName} ${selectedDay.dayOfMonth} • $countText"
      }
    }
  }

  val hexagonEnabled = currentHexagonIconButtons()

  val resolvedDefaultTargetDeviceCalendarId = remember(
    preferredTargetCalendarId,
    writableDeviceCalendars,
    activeDeviceCalendarIds,
    syncDeviceCalendars,
  ) {
    CalendarEngine.resolveDefaultTargetDeviceCalendarId(
      preferredId = preferredTargetCalendarId,
      writableCalendars = writableDeviceCalendars,
      enabledDeviceCalendarIds = activeDeviceCalendarIds,
      syncEnabled = syncDeviceCalendars,
    )
  }

  if ((isEventEditorActive || resolvedInspectingEvents.isNotEmpty()) && isCalendarAccessGranted) {
    CalendarEventDetailView(
      modifier = modifier
        .fillMaxSize()
        .toolboxScreenBackground(MaterialTheme.colorScheme.background)
        .testTag("calendar_event_detail_view"),
      events = resolvedInspectingEvents,
      isEditing = isEventEditorActive,
      editingEvent = editingEvent,
      prefillEvent = prefillEvent,
      defaultDay = selectedDay,
      defaultStartHour = editorInitialHour,
      writableDeviceCalendars = writableDeviceCalendars,
      defaultTargetDeviceCalendarId = resolvedDefaultTargetDeviceCalendarId,
      hasWriteCalendarPermission = hasWriteCalendarPermission,
      allowInMemorySaveWithoutDeviceCalendar = isInMemoryTestOrPreview && writableDeviceCalendars.isEmpty(),
      isDarkTheme = isDarkTheme,
      onNavigateBack = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        focusManager.clearFocus()
        if (isEventEditorActive) {
          isEventEditorActive = false
          editingEvent = null
          prefillEvent = null
        } else {
          inspectingEvents = emptyList()
        }
      },
      onRequestWritePermission = {
        requestDeviceCalendarAccess(openSettingsIfAlreadyDenied = true)
      },
      onToggleFavorite = { toggleEventFavorite(it) },
      onEdit = { event -> openEditEventView(event) },
      onSave = { savedEvent, targetDeviceCalendarId ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        focusManager.clearFocus()
        if (targetDeviceCalendarId != null) {
          preferredTargetCalendarId = targetDeviceCalendarId
          repo.setPreferredTargetCalendarId(targetDeviceCalendarId)
        }

        val targetDeviceCalendar = targetDeviceCalendarId?.let { id ->
          writableDeviceCalendars.firstOrNull { it.id == id }
        }

        var writtenDeviceEventId: Long? = null
        var writeSucceeded = false

        if (!isInMemoryTestOrPreview) {
          if (targetDeviceCalendar != null && DeviceCalendarHelper.hasWritePermission(context)) {
            writtenDeviceEventId = if (
              editingEvent != null &&
              editingEvent?.isDeviceCalendarEvent == true &&
              editingEvent?.deviceEventId != null
            ) {
              DeviceCalendarHelper.updateDeviceEvent(
                context = context,
                existingEventId = editingEvent!!.deviceEventId!!,
                existingCalendarId = editingEvent!!.deviceCalendarId,
                updatedEvent = savedEvent,
                targetCalendar = targetDeviceCalendar,
                originalEvent = editingEvent,
              )
            } else {
              DeviceCalendarHelper.insertDeviceEvent(
                context = context,
                event = savedEvent,
                targetCalendar = targetDeviceCalendar,
              )
            }

            if (writtenDeviceEventId != null) {
              writeSucceeded = true
              if (!syncDeviceCalendars) {
                syncDeviceCalendars = true
                repo.setSyncDeviceCalendars(true)
              }
              val currentStoredIds = storedEnabledDeviceCalendarIds
              if (currentStoredIds != null && targetDeviceCalendar.id !in currentStoredIds) {
                val nextIds = currentStoredIds + targetDeviceCalendar.id
                storedEnabledDeviceCalendarIds = nextIds
                repo.setEnabledDeviceCalendarIds(nextIds)
              }
              deviceCalendarRefreshTick++
              CalendarWidgets.updateAllWidgets(context)
            } else {
              Toast.makeText(
                context,
                "Unable to write event to ${targetDeviceCalendar.displayName}",
                Toast.LENGTH_SHORT,
              ).show()
            }
          }
        } else {
          val updated = if (editingEvent != null) {
            inMemoryEvents.map { if (it.id == savedEvent.id) savedEvent else it }
          } else {
            listOf(savedEvent) + inMemoryEvents
          }
          persistInMemoryEvents(updated)
          writeSucceeded = true
        }

        if (writeSucceeded) {
          val resolvedDeviceEventId = writtenDeviceEventId ?: editingEvent?.deviceEventId ?: savedEvent.deviceEventId
          val finalSavedEvent = savedEvent.copy(
            deviceCalendarId = targetDeviceCalendar?.id ?: savedEvent.deviceCalendarId,
            deviceEventId = resolvedDeviceEventId,
            deviceCalendarName = targetDeviceCalendar?.displayName ?: savedEvent.deviceCalendarName,
            deviceAccountName = targetDeviceCalendar?.accountName ?: savedEvent.deviceAccountName,
            deviceCalendarColorArgb = targetDeviceCalendar?.colorArgb ?: savedEvent.deviceCalendarColorArgb,
          )
          if (!isInMemoryTestOrPreview && editingEvent != null) {
            deviceEvents = deviceEvents.map { existing ->
              if (
                existing.id == editingEvent?.id ||
                (editingEvent?.deviceEventId != null && existing.deviceEventId == editingEvent?.deviceEventId)
              ) {
                finalSavedEvent.copy(id = existing.id)
              } else {
                existing
              }
            }
          }
          if (inspectingEvents.size == 1 && (editingEvent != null || prefillEvent != null)) {
            inspectingEvents = listOf(finalSavedEvent)
          }
          setSelectedDay(savedEvent.startDay)
          isEventEditorActive = false
          editingEvent = null
          prefillEvent = null
        }
      },
      onDuplicate = { event -> duplicateEvents(listOf(event)) },
      onDelete = { event ->
        if (!event.isReadOnlyBuiltIn) {
          pendingDeleteEvents = listOf(event)
        }
      },
      onOpenColorPicker = { hex ->
        isEventEditorActive = false
        editingEvent = null
        prefillEvent = null
        inspectingEvents = emptyList()
        onOpenColorPicker?.invoke(hex)
      },
      onExportIcs = { eventsToExport ->
        val ics = CalendarEngine.exportEventsToIcs(eventsToExport)
        val fileName = if (eventsToExport.size == 1) {
          "${eventsToExport.first().title.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "event" }}.ics"
        } else {
          "calendar_events.ics"
        }
        CrossToolActions.exportTextAsFile(
          context = context,
          suggestedFileName = fileName,
          content = ics,
        )
      },
    )
  } else {
  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("calendar_screen"),
  ) {
    // 1. Unified 68.dp ToolboxTopBar (Section 5.1, 5.5, 5.7)
    ToolboxTopBar(
      title = topBarTitle,
      subtext = topBarSubtext,
      icon = Icons.Default.CalendarMonth,
      titleTestTag = "calendar_top_bar_title",
      subtextTestTag = "calendar_top_bar_subtext",
      selectionState = if (isSelectionMode && isCalendarAccessGranted) {
        val selectedItems = selectableUserEvents.filter { it.id in selectedEventIds }
        ToolboxTopBarSelectionState(
          selectedCount = selectedEventIds.size,
          totalCount = selectableUserEvents.size,
          onToggleSelectAll = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedEventIds = if (selectedEventIds.size == selectableUserEvents.size) {
              emptySet()
            } else {
              selectableUserEvents.map { it.id }.toSet()
            }
            if (selectedEventIds.isEmpty()) isSelectionMode = false
          },
          onCloseSelection = { exitSelectionMode() },
          actions = {
            // Inspect
            IconButton(
              onClick = {
                if (selectedItems.isNotEmpty()) {
                  inspectingEvents = selectedItems
                }
              },
              enabled = selectedItems.isNotEmpty(),
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_selection_inspect"),
            ) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Inspect selected events",
                modifier = Modifier.size(20.dp),
              )
            }

            // Duplicate
            IconButton(
              onClick = {
                if (selectedItems.isNotEmpty()) {
                  duplicateEvents(selectedItems)
                  exitSelectionMode()
                }
              },
              enabled = selectedItems.isNotEmpty(),
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_selection_duplicate"),
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Duplicate selected events",
                modifier = Modifier.size(20.dp),
              )
            }

            // Share / Export .ics
            IconButton(
              onClick = {
                if (selectedItems.isNotEmpty()) {
                  val summary = selectedItems.joinToString("\n\n---\n\n") {
                    CalendarEngine.formatEventPlainText(it)
                  }
                  CrossToolActions.shareText(
                    context = context,
                    title = "Calendar Events (${selectedItems.size})",
                    text = summary,
                  )
                }
              },
              enabled = selectedItems.isNotEmpty(),
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_selection_share"),
            ) {
              Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Share selected events",
                modifier = Modifier.size(20.dp),
              )
            }

            // Delete (Red error tint)
            IconButton(
              onClick = {
                if (selectedItems.isNotEmpty()) {
                  pendingDeleteEvents = selectedItems
                }
              },
              enabled = selectedItems.isNotEmpty(),
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_selection_delete"),
            ) {
              Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete selected events",
                tint = if (selectedItems.isNotEmpty()) {
                  MaterialTheme.colorScheme.error
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                },
                modifier = Modifier.size(20.dp),
              )
            }

            // Overflow Menu
            Box {
              IconButton(
                onClick = { showSelectionOverflowMenu = true },
                modifier = Modifier
                  .size(36.dp)
                  .testTag("calendar_selection_more"),
              ) {
                Icon(
                  imageVector = Icons.Default.MoreVert,
                  contentDescription = "More bulk actions",
                  modifier = Modifier.size(20.dp),
                )
              }
              DropdownMenu(
                expanded = showSelectionOverflowMenu,
                onDismissRequest = { showSelectionOverflowMenu = false },
              ) {
                DropdownMenuItem(
                  text = { Text("Export as .ics file") },
                  leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                  onClick = {
                    showSelectionOverflowMenu = false
                    if (selectedItems.isNotEmpty()) {
                      val ics = CalendarEngine.exportEventsToIcs(selectedItems)
                      CrossToolActions.exportTextAsFile(
                        context = context,
                        suggestedFileName = "toolbox_calendar.ics",
                        content = ics,
                      )
                      exitSelectionMode()
                    }
                  },
                )
                DropdownMenuItem(
                  text = { Text("Save to Notes") },
                  leadingIcon = { Icon(Icons.AutoMirrored.Filled.StickyNote2, contentDescription = null) },
                  onClick = {
                    showSelectionOverflowMenu = false
                    if (selectedItems.isNotEmpty()) {
                      val body = selectedItems.joinToString("\n\n") {
                        CalendarEngine.formatEventPlainText(it)
                      }
                      CrossToolActions.saveTextToNotes(
                        context = context,
                        title = if (selectedItems.size == 1) selectedItems.first().title else "Calendar Schedule (${selectedItems.size} events)",
                        content = body,
                        label = "calendar",
                      )
                      onOpenNotes?.invoke()
                      exitSelectionMode()
                    }
                  },
                )
                DropdownMenuItem(
                  text = { Text("Add to To Do") },
                  leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null) },
                  onClick = {
                    showSelectionOverflowMenu = false
                    selectedItems.forEach { ev ->
                      CrossToolActions.saveTaskToTodoList(
                        context = context,
                        title = ev.title,
                        notes = ev.description,
                        scheduledAtMillis = ev.startMillis,
                        showToast = false,
                      )
                    }
                    Toast.makeText(
                      context,
                      "Added ${selectedItems.size} event(s) to To Do",
                      Toast.LENGTH_SHORT,
                    ).show()
                    onOpenTodoList?.invoke()
                    exitSelectionMode()
                  },
                )
              }
            }
          },
        )
      } else {
        null
      },
      actions = {
        // Google Calendar "Today" badge button with current date number
        Surface(
          onClick = {
            if (!isCalendarAccessGranted) {
              requestCalendarPermissionPrompt()
            } else {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              setSelectedDay(today)
            }
          },
          shape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(18.dp),
          color = if (isCalendarAccessGranted && selectedDay == today) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
          },
          border = BorderStroke(
            width = 1.dp,
            color = if (isCalendarAccessGranted && selectedDay == today) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
              MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
          ),
          modifier = Modifier
            .height(32.dp)
            .graphicsLayer { alpha = if (!isCalendarAccessGranted) 0.72f else 1f }
            .testTag("calendar_action_today"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Today,
              contentDescription = "Jump to Today",
              tint = if (isCalendarAccessGranted && selectedDay == today) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = today.dayOfMonth.toString(),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (isCalendarAccessGranted && selectedDay == today) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }
      },
      searchState = ToolboxTopBarSearchState(
        isActive = isCalendarAccessGranted && isSearchActive,
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onOpenSearch = {
          if (!isCalendarAccessGranted) {
            requestCalendarPermissionPrompt()
          } else {
            isSearchActive = true
          }
        },
        onCloseSearch = { closeSearch() },
        placeholder = "Search events, tasks, locations...",
        toggleButtonTestTag = "calendar_action_search",
        inputTestTag = "calendar_search_input",
      ),
    )

    val isAnyCalendarFiltered = isCalendarAccessGranted && (
      !showTodos ||
        !syncDeviceCalendars ||
        activeDeviceCalendarIds.size < deviceCalendars.size
    )

    // 2. View Mode & Visible Calendars Pill Bar (Section 5.4 ToolboxPillNavigationBar)
    ToolboxPillNavigationBar(
      barTestTag = "calendar_view_mode_pill_bar",
      floatingButtonsCount = 1,
      floatingControls = {
        Surface(
          onClick = {
            if (!isCalendarAccessGranted) {
              requestCalendarPermissionPrompt()
            } else {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              showFilterCalendarsDialog = true
            }
          },
          shape = CircleShape,
          color = if (isAnyCalendarFiltered) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
          },
          tonalElevation = 3.dp,
          shadowElevation = 4.dp,
          border = BorderStroke(
            width = 1.dp,
            color = if (isAnyCalendarFiltered) {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
              MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
          ),
          modifier = Modifier
            .size(34.dp)
            .graphicsLayer { alpha = if (!isCalendarAccessGranted) 0.72f else 1f }
            .testTag("calendar_filter_categories_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (!isCalendarAccessGranted) Icons.Default.Lock else Icons.Default.FilterList,
              contentDescription = if (!isCalendarAccessGranted) "Unlock device calendar" else "Filter calendars",
              tint = if (isAnyCalendarFiltered) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(18.dp),
            )
          }
        }
      },
    ) {
      CalendarViewMode.entries.forEach { mode ->
        val modeIcon: ImageVector = when (mode) {
          CalendarViewMode.SCHEDULE -> Icons.AutoMirrored.Filled.ViewList
          CalendarViewMode.MONTH -> Icons.Default.CalendarMonth
          CalendarViewMode.WEEK -> Icons.Default.CalendarViewWeek
          CalendarViewMode.DAY -> Icons.Default.CalendarViewDay
        }
        val isSelected = if (!isCalendarAccessGranted) {
          mode == CalendarViewMode.SCHEDULE && isPermissionPromptVisible
        } else {
          viewMode == mode
        }
        ToolboxPillNavigationItem(
          selected = isSelected,
          onClick = {
            if (!isCalendarAccessGranted) {
              requestCalendarPermissionPrompt()
            } else {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewMode = mode
              repo.setViewMode(mode)
            }
          },
          label = mode.label,
          leadingIcon = if (isCalendarAccessGranted) modeIcon else null,
          leadingIconContent = if (!isCalendarAccessGranted) {
            {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .semantics(mergeDescendants = true) {
                    onClick {
                      requestCalendarPermissionPrompt()
                      true
                    }
                  }
                  .testTag("calendar_view_lock_icon_${mode.name.lowercase()}"),
              ) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = "Unlock device calendar for ${mode.label}",
                  modifier = Modifier
                    .size(16.dp)
                    .then(
                      if (mode == CalendarViewMode.SCHEDULE) {
                        Modifier.testTag("folder_lock_icon_Calendar")
                      } else {
                        Modifier
                      }
                    ),
                )
              }
            }
          } else {
            null
          },
          testTag = "calendar_view_pill_${mode.name.lowercase()}",
          modifier = Modifier.graphicsLayer {
            alpha = if (!isCalendarAccessGranted) 0.72f else 1f
          },
        )
      }
    }

    // 3. Main Content Box (Scoped-Storage-Style Permission Gate or Horizontally Paginated Calendar Views)
    Box(modifier = Modifier.fillMaxSize()) {
      if (!isCalendarAccessGranted) {
        if (isPermissionPromptVisible) {
          CalendarPermissionRequestView(
            onAllowAccess = {
              requestDeviceCalendarAccess(openSettingsIfAlreadyDenied = true)
            },
          )
        } else {
          CalendarLockedAccessStateView(
            onRequestPermission = {
              requestCalendarPermissionPrompt()
            },
          )
        }
      } else {
        ToolboxPillHorizontalPager(
          items = CalendarViewMode.entries,
          selectedItem = viewMode,
          enabled = !isSearchActive && !isSelectionMode,
          key = { _, mode -> mode.name },
          onSelectItem = { mode ->
            viewMode = mode
            repo.setViewMode(mode)
          },
          modifier = Modifier.fillMaxSize(),
        ) { pageMode ->
          when (pageMode) {
            CalendarViewMode.MONTH -> {
              GoogleCalendarMonthView(
                year = selectedDay.year,
                month = selectedDay.month,
                selectedDay = selectedDay,
                today = today,
                allEvents = allEvents,
                showTodos = showTodos,
                enabledDeviceCalendarIds = effectiveEnabledDeviceIds,
                isDarkTheme = isDarkTheme,
                isSelectionMode = isSelectionMode,
                selectedEventIds = selectedEventIds,
                onSelectDay = { day ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  setSelectedDay(day)
                },
                onOpenNewEvent = { day -> openNewEventView(day) },
                onEventClick = { event ->
                  if (isSelectionMode) {
                    if (!event.isReadOnlyBuiltIn) {
                      toggleEventSelection(event.id)
                    }
                  } else {
                    inspectingEvents = listOf(event)
                  }
                },
                onEventLongClick = { event ->
                  if (!event.isReadOnlyBuiltIn) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isSelectionMode = true
                    selectedEventIds = selectedEventIds + event.id
                  } else {
                    inspectingEvents = listOf(event)
                  }
                },
                onToggleFavorite = { toggleEventFavorite(it) },
              )
            }

            CalendarViewMode.DAY, CalendarViewMode.WEEK -> {
              val timelineDays = remember(selectedDay, pageMode) {
                when (pageMode) {
                  CalendarViewMode.DAY -> listOf(selectedDay)
                  CalendarViewMode.WEEK -> CalendarEngine.buildWeekDays(selectedDay)
                  else -> listOf(selectedDay)
                }
              }
              GoogleCalendarTimelineView(
                days = timelineDays,
                selectedDay = selectedDay,
                today = today,
                nowMillis = nowMillis,
                allEvents = allEvents,
                showTodos = showTodos,
                enabledDeviceCalendarIds = effectiveEnabledDeviceIds,
                isDarkTheme = isDarkTheme,
                onSelectDay = { day ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  setSelectedDay(day)
                },
                onEmptySlotClick = { day, hour ->
                  openNewEventView(day, initialHour = hour)
                },
                onEventClick = { event ->
                  if (isSelectionMode && !event.isReadOnlyBuiltIn) {
                    toggleEventSelection(event.id)
                  } else {
                    inspectingEvents = listOf(event)
                  }
                },
              )
            }

            CalendarViewMode.SCHEDULE -> {
              GoogleCalendarScheduleAgendaView(
                anchorDay = selectedDay,
                today = today,
                nowMillis = nowMillis,
                allEvents = allEvents,
                showTodos = showTodos,
                enabledDeviceCalendarIds = effectiveEnabledDeviceIds,
                isDarkTheme = isDarkTheme,
                isSelectionMode = isSelectionMode,
                selectedEventIds = selectedEventIds,
                onSelectDay = { setSelectedDay(it) },
                onEventClick = { event ->
                  if (isSelectionMode && !event.isReadOnlyBuiltIn) {
                    toggleEventSelection(event.id)
                  } else {
                    inspectingEvents = listOf(event)
                  }
                },
                onEventLongClick = { event ->
                  if (!event.isReadOnlyBuiltIn) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isSelectionMode = true
                    selectedEventIds = selectedEventIds + event.id
                  } else {
                    inspectingEvents = listOf(event)
                  }
                },
                onToggleFavorite = { toggleEventFavorite(it) },
              )
            }
          }
        }

        // Integrated Expanding Search Catalog Overlay (Section 5.7)
        this@Column.AnimatedVisibility(
          visible = isSearchActive && !isSelectionMode,
          enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)) + fadeIn(tween(180)),
          exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(180)) + fadeOut(tween(150)),
          modifier = Modifier
            .fillMaxSize()
            .zIndex(20f),
        ) {
          val enabledDeviceCalendarsForSearch = remember(deviceCalendars, activeDeviceCalendarIds) {
            deviceCalendars.filter { it.id in activeDeviceCalendarIds }
          }
          val includeTodosSearchPill = showTodos

          val totalSearchPills = 2 + enabledDeviceCalendarsForSearch.size + (if (includeTodosSearchPill) 1 else 0)
          val searchFilterPillIndices = remember(totalSearchPills) {
            (0 until totalSearchPills).toList()
          }
          val activeSearchFilterPillIndex = when {
            searchFavoritesOnly -> 1
            searchDeviceCalendarIdFilter != null -> {
              val devIdx = enabledDeviceCalendarsForSearch.indexOfFirst { it.id == searchDeviceCalendarIdFilter }
              if (devIdx >= 0) 2 + devIdx else 0
            }
            searchTodosOnly && includeTodosSearchPill -> 2 + enabledDeviceCalendarsForSearch.size
            else -> 0
          }

          Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
              .fillMaxSize()
              .testTag("calendar_search_overlay"),
          ) {
            Column(modifier = Modifier.fillMaxSize()) {
              ToolboxPillNavigationBar(
                barTestTag = "calendar_search_filter_bar",
              ) {
                ToolboxPillNavigationItem(
                  selected = !searchTodosOnly && searchDeviceCalendarIdFilter == null && !searchFavoritesOnly,
                  onClick = {
                    searchTodosOnly = false
                    searchDeviceCalendarIdFilter = null
                    searchFavoritesOnly = false
                  },
                  label = "All (${allEvents.size})",
                  testTag = "calendar_search_filter_all",
                )
                ToolboxPillNavigationItem(
                  selected = searchFavoritesOnly,
                  onClick = {
                    searchFavoritesOnly = !searchFavoritesOnly
                    if (searchFavoritesOnly) {
                      searchTodosOnly = false
                      searchDeviceCalendarIdFilter = null
                    }
                  },
                  label = "Starred",
                  leadingIcon = Icons.Default.Star,
                  testTag = "calendar_search_filter_starred",
                )
                enabledDeviceCalendarsForSearch.forEach { cal ->
                  ToolboxPillNavigationItem(
                    selected = searchDeviceCalendarIdFilter == cal.id,
                    onClick = {
                      searchFavoritesOnly = false
                      searchTodosOnly = false
                      searchDeviceCalendarIdFilter = if (searchDeviceCalendarIdFilter == cal.id) null else cal.id
                    },
                    label = cal.displayName,
                    leadingIconContent = {
                      Box(
                        modifier = Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(cal.accentColor),
                      )
                    },
                    testTag = "calendar_search_filter_device_${cal.id}",
                  )
                }
                if (includeTodosSearchPill) {
                  ToolboxPillNavigationItem(
                    selected = searchTodosOnly,
                    onClick = {
                      searchFavoritesOnly = false
                      searchDeviceCalendarIdFilter = null
                      searchTodosOnly = !searchTodosOnly
                    },
                    label = "To Do Tasks",
                    leadingIconContent = {
                      Box(
                        modifier = Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primary),
                      )
                    },
                    testTag = "calendar_search_filter_tasks",
                  )
                }
              }

              ToolboxPillHorizontalPager(
                items = searchFilterPillIndices,
                selectedItem = activeSearchFilterPillIndex,
                key = { _, idx -> idx },
                onSelectItem = { idx ->
                  val devCount = enabledDeviceCalendarsForSearch.size
                  when {
                    idx == 0 -> {
                      searchTodosOnly = false
                      searchDeviceCalendarIdFilter = null
                      searchFavoritesOnly = false
                    }
                    idx == 1 -> {
                      searchTodosOnly = false
                      searchDeviceCalendarIdFilter = null
                      searchFavoritesOnly = true
                    }
                    idx < 2 + devCount -> {
                      val devCal = enabledDeviceCalendarsForSearch.getOrNull(idx - 2)
                      if (devCal != null) {
                        searchFavoritesOnly = false
                        searchTodosOnly = false
                        searchDeviceCalendarIdFilter = devCal.id
                      }
                    }
                    else -> {
                      searchFavoritesOnly = false
                      searchDeviceCalendarIdFilter = null
                      searchTodosOnly = true
                    }
                  }
                },
                modifier = Modifier.fillMaxSize(),
              ) { pageFilterIdx ->
                val isCurrentFilterPage = pageFilterIdx == activeSearchFilterPillIndex
                val pageMatchingEvents = remember(
                  allEvents,
                  searchQuery,
                  pageFilterIdx,
                  enabledDeviceCalendarsForSearch,
                  includeTodosSearchPill,
                ) {
                  val devCount = enabledDeviceCalendarsForSearch.size
                  val pageFavoritesOnly = pageFilterIdx == 1
                  val pageDeviceCalId = if (pageFilterIdx >= 2 && pageFilterIdx < 2 + devCount) {
                    enabledDeviceCalendarsForSearch.getOrNull(pageFilterIdx - 2)?.id
                  } else {
                    null
                  }
                  val pageTodosOnly = includeTodosSearchPill && pageFilterIdx >= 2 + devCount
                  CalendarEngine.searchEvents(
                    events = allEvents,
                    query = searchQuery,
                    todosOnly = pageTodosOnly,
                    favoritesOnly = pageFavoritesOnly,
                    deviceCalendarIdFilter = pageDeviceCalId,
                  )
                }

                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  if (pageMatchingEvents.isEmpty()) {
                    item {
                      Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(top = 12.dp)
                          .then(if (isCurrentFilterPage) Modifier.testTag("calendar_search_empty_card") else Modifier),
                      ) {
                        Column(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                          horizontalAlignment = Alignment.CenterHorizontally,
                          verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp),
                          )
                          Text(
                            text = "No matching calendar events",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                          )
                          Text(
                            text = "Try searching by event title, calendar name, task, location, or month.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                          )
                        }
                      }
                    }
                  } else {
                    items(pageMatchingEvents, key = { it.id }) { event ->
                      CalendarEventListCard(
                        event = event,
                        occurrenceDay = event.startDay,
                        isDarkTheme = isDarkTheme,
                        isSelected = false,
                        isSelectionMode = false,
                        showDateInSubtitle = true,
                        onClick = {
                          setSelectedDay(event.startDay)
                          closeSearch()
                          inspectingEvents = listOf(event)
                        },
                        onLongClick = {
                          setSelectedDay(event.startDay)
                          closeSearch()
                          inspectingEvents = listOf(event)
                        },
                        onToggleFavorite = { toggleEventFavorite(event) },
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Floating Action Button (+) to create new event (Section 5.3)
        if (!isSearchActive && !isSelectionMode) {
          FloatingActionButton(
            onClick = { openNewEventView(selectedDay) },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(16.dp)
              .testTag("calendar_fab_add_event"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Create event",
            )
          }
        }
      }
    }
  }
  }

  // 4. Dialogs (Section 5.2)
  if (pendingDeleteEvents.isNotEmpty() && isCalendarAccessGranted) {
    CalendarDeleteConfirmDialog(
      events = pendingDeleteEvents,
      onDismiss = { pendingDeleteEvents = emptyList() },
      onConfirmDelete = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val deletedIds = pendingDeleteEvents.map { it.id }.toSet()
        val deletedDeviceIds = pendingDeleteEvents
          .filter { it.isDeviceCalendarEvent }
          .mapNotNull { it.deviceEventId }
          .toSet()
        val deviceEventIdsToDelete = deletedDeviceIds.toList()
        val inMemoryIdsToRemove = deletedIds

        if (!isInMemoryTestOrPreview && deviceEventIdsToDelete.isNotEmpty()) {
          deviceEventIdsToDelete.forEach { devEvId ->
            DeviceCalendarHelper.deleteDeviceEvent(context, devEvId)
          }
          deviceCalendarRefreshTick++
          CalendarWidgets.updateAllWidgets(context)
        } else if (isInMemoryTestOrPreview && inMemoryIdsToRemove.isNotEmpty()) {
          persistInMemoryEvents(inMemoryEvents.filterNot { it.id in inMemoryIdsToRemove })
        }
        inspectingEvents = inspectingEvents.filterNot {
          it.id in deletedIds || (it.isDeviceCalendarEvent && it.deviceEventId in deletedDeviceIds)
        }
        pendingDeleteEvents = emptyList()
        exitSelectionMode()
      },
    )
  }

  if (showFilterCalendarsDialog && isCalendarAccessGranted) {
    CalendarFilterCategoriesDialog(
      showTodos = showTodos,
      hasWriteCalendarPermission = hasWriteCalendarPermission,
      syncDeviceCalendars = syncDeviceCalendars,
      deviceCalendars = deviceCalendars,
      enabledDeviceCalendarIds = activeDeviceCalendarIds,
      onRequestWritePermission = {
        requestDeviceCalendarAccess(openSettingsIfAlreadyDenied = true)
      },
      onDismiss = { showFilterCalendarsDialog = false },
      onApply = { updatedTodos, updatedSyncDevice, updatedDeviceIds ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        showTodos = updatedTodos
        repo.setShowTodos(updatedTodos)

        syncDeviceCalendars = updatedSyncDevice
        repo.setSyncDeviceCalendars(updatedSyncDevice)
        if (deviceCalendars.isNotEmpty()) {
          storedEnabledDeviceCalendarIds = updatedDeviceIds
          repo.setEnabledDeviceCalendarIds(updatedDeviceIds)
        }
        if (!isInspection) {
          CalendarWidgets.updateAllWidgets(context)
        }
        showFilterCalendarsDialog = false
      },
    )
  }
}

/**
 * View displayed in the Calendar tool when device calendar access has not been granted yet,
 * matching the scoped-storage locked views in Notes, To Do, Gallery, Audio Recorder, and Music Player.
 */
@Composable
private fun CalendarLockedAccessStateView(
  onRequestPermission: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    modifier = modifier
      .fillMaxSize()
      .padding(16.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onRequestPermission)
      .testTag("locked_calendar_state"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "Calendar access is locked",
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Tap the lock icon on a navigation pill above to grant permission to access your device calendar.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

/**
 * View displayed when the user taps a locked navigation pill, lock icon, or locked card in Calendar,
 * asking for permission to access the device calendar and launching the Android system calendar
 * permission prompt when the user taps "Allow".
 */
@Composable
private fun CalendarPermissionRequestView(
  onAllowAccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = modifier
      .fillMaxSize()
      .padding(16.dp)
      .testTag("calendar_permission_view"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = "Allow access to device calendar?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("calendar_permission_title"),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Calendar needs permission to access your device calendars to view, filter, create, and edit events.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("calendar_permission_message"),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Button(
        onClick = onAllowAccess,
        shape = CircleShape,
        modifier = Modifier.testTag("allow_calendar_permission_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Allow",
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

/**
 * Google Calendar-inspired Month View:
 * Top 6×7 month grid with weekday headers, circular today badge, and colored event chips/dots,
 * paired with the selected day's scrollable agenda list below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GoogleCalendarMonthView(
  year: Int,
  month: Int,
  selectedDay: CalendarDay,
  today: CalendarDay,
  allEvents: List<CalendarEvent>,
  showTodos: Boolean,
  enabledDeviceCalendarIds: Set<Long>? = null,
  isDarkTheme: Boolean,
  isSelectionMode: Boolean,
  selectedEventIds: Set<String>,
  onSelectDay: (CalendarDay) -> Unit,
  onOpenNewEvent: (CalendarDay) -> Unit,
  onEventClick: (CalendarEvent) -> Unit,
  onEventLongClick: (CalendarEvent) -> Unit,
  onToggleFavorite: (CalendarEvent) -> Unit,
) {
  val gridDays = remember(year, month) {
    CalendarEngine.buildMonthGridDays(year, month)
  }
  val occurrencesByDay = remember(allEvents, gridDays, showTodos, enabledDeviceCalendarIds) {
    CalendarEngine.occurrencesForDays(allEvents, gridDays, showTodos, enabledDeviceCalendarIds)
  }
  val selectedOccurrences = occurrencesByDay[selectedDay].orEmpty()
  val weekdayHeaders = remember { listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat") }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("calendar_month_view"),
    contentPadding = PaddingValues(bottom = 88.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // 1. Month Grid Card
    item {
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp)
          .testTag("calendar_month_grid_card"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp),
        ) {
          // Weekday Header Row (S M T W T F S)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 4.dp),
          ) {
            weekdayHeaders.forEachIndexed { idx, label ->
              val isWeekendCol = idx == 0 || idx == 6
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isWeekendCol) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
              )
            }
          }

          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            modifier = Modifier.padding(bottom = 4.dp),
          )

          // 6 Weeks × 7 Days Grid
          val weeks = gridDays.chunked(7)
          weeks.forEach { weekDays ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              weekDays.forEach { day ->
                val isCurrentMonth = day.month == month && day.year == year
                val isToday = day == today
                val isSelected = day == selectedDay
                val dayOccurrences = occurrencesByDay[day].orEmpty()

                val cellBgColor = when {
                  isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                  isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                  else -> Color.Transparent
                }
                val cellBorderColor = when {
                  isSelected -> MaterialTheme.colorScheme.primary
                  isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                  else -> Color.Transparent
                }

                Column(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(cellBgColor)
                    .then(
                      if (cellBorderColor != Color.Transparent) {
                        Modifier.border(1.dp, cellBorderColor, RoundedCornerShape(10.dp))
                      } else {
                        Modifier
                      }
                    )
                    .combinedClickable(
                      onClick = { onSelectDay(day) },
                      onLongClick = { onOpenNewEvent(day) },
                    )
                    .padding(horizontal = 2.dp, vertical = 3.dp)
                    .testTag("calendar_day_cell_${day.dateKey}"),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  // Day number badge (Google Calendar filled primary circle on Today)
                  Box(
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(
                        when {
                          isToday -> MaterialTheme.colorScheme.primary
                          isSelected -> MaterialTheme.colorScheme.primaryContainer
                          else -> Color.Transparent
                        }
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = day.dayOfMonth.toString(),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                      color = when {
                        isToday -> MaterialTheme.colorScheme.onPrimary
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        isCurrentMonth -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                      },
                    )
                  }

                  Spacer(modifier = Modifier.height(2.dp))

                  // Up to 2 miniature event chips inside the cell + overflow indicator
                  val previewOccurrences = dayOccurrences.take(2)
                  previewOccurrences.forEach { occ ->
                    val ev = occ.event
                    val chipContainer = resolveCalendarEventContainerColor(ev, isDarkTheme)
                    val chipContent = resolveCalendarEventContentColor(ev, isDarkTheme)
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 0.5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(chipContainer)
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    ) {
                      Text(
                        text = ev.title,
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontSize = 8.5.sp,
                          lineHeight = 10.sp,
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = chipContent,
                        textDecoration = if (ev.isCompletedTask) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  if (dayOccurrences.size > 2) {
                    Text(
                      text = "+${dayOccurrences.size - 2} more",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                      ),
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 2. Selected Day Header & Quick Add Row
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = CalendarEngine.formatDayHeader(selectedDay, today),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (selectedOccurrences.isEmpty()) {
              "No events scheduled • Tap + to add an event"
            } else {
              "${selectedOccurrences.size} scheduled ${if (selectedOccurrences.size == 1) "item" else "items"}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        TextButton(
          onClick = { onOpenNewEvent(selectedDay) },
          shape = CircleShape,
          modifier = Modifier.testTag("calendar_selected_day_quick_add"),
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Add event")
        }
      }
    }

    // 3. Selected Day Events List
    if (selectedOccurrences.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .testTag("calendar_selected_day_empty_card"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenNewEvent(selectedDay) }
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Nothing planned for ${selectedDay.monthShortName} ${selectedDay.dayOfMonth}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Tap to schedule an event on your device calendar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    } else {
      items(selectedOccurrences, key = { it.instanceId }) { occurrence ->
        val ev = occurrence.event
        Box(modifier = Modifier.padding(horizontal = 14.dp)) {
          CalendarEventListCard(
            event = ev,
            occurrenceDay = occurrence.occurrenceDay,
            occurrence = occurrence,
            isDarkTheme = isDarkTheme,
            isSelected = ev.id in selectedEventIds,
            isSelectionMode = isSelectionMode && !ev.isReadOnlyBuiltIn,
            showDateInSubtitle = false,
            onClick = { onEventClick(ev) },
            onLongClick = { onEventLongClick(ev) },
            onToggleFavorite = { onToggleFavorite(ev) },
          )
        }
      }
    }
  }
}

/**
 * Google Calendar-inspired 24-Hour Vertical Timeline Grid for Day (1 col) and Week (7 cols):
 * - Sticky top header with day letters, circular day numbers, and all-day event banners.
 * - Scrollable 24-hour grid (`00:00` to `23:00`) with positioned color-coded event blocks and a live
 *   Google Calendar current-time indicator line + dot on Today.
 */
@Composable
private fun GoogleCalendarTimelineView(
  days: List<CalendarDay>,
  selectedDay: CalendarDay,
  today: CalendarDay,
  nowMillis: Long,
  allEvents: List<CalendarEvent>,
  showTodos: Boolean,
  enabledDeviceCalendarIds: Set<Long>? = null,
  isDarkTheme: Boolean,
  onSelectDay: (CalendarDay) -> Unit,
  onEmptySlotClick: (CalendarDay, Int) -> Unit,
  onEventClick: (CalendarEvent) -> Unit,
) {
  val occurrencesByDay = remember(allEvents, days, showTodos, enabledDeviceCalendarIds) {
    CalendarEngine.occurrencesForDays(allEvents, days, showTodos, enabledDeviceCalendarIds)
  }
  val hourHeightDp = 56.dp
  val timeGutterWidth = 54.dp
  val scrollState = rememberScrollState()

  val currentHourFraction = remember(nowMillis) {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    cal.get(Calendar.HOUR_OF_DAY) + (cal.get(Calendar.MINUTE) / 60f)
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("calendar_timeline_view"),
  ) {
    // 1. Sticky Day Headers & All-Day Event Strip
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 1.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 6.dp, end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Spacer(modifier = Modifier.width(timeGutterWidth))
          days.forEach { day ->
            val isToday = day == today
            val isSelected = day == selectedDay
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelectDay(day) }
                .padding(vertical = 4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = day.dayOfWeekShortLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isToday) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
              )
              Spacer(modifier = Modifier.height(2.dp))
              Box(
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .background(
                    when {
                      isToday -> MaterialTheme.colorScheme.primary
                      isSelected -> MaterialTheme.colorScheme.primaryContainer
                      else -> Color.Transparent
                    }
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = day.dayOfMonth.toString(),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = when {
                    isToday -> MaterialTheme.colorScheme.onPrimary
                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                  },
                )
              }
            }
          }
        }

        // All-Day events row (if any day has all-day events)
        val hasAnyAllDay = days.any { d -> occurrencesByDay[d].orEmpty().any { it.event.isAllDay } }
        if (hasAnyAllDay) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 6.dp, end = 8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(
              modifier = Modifier.width(timeGutterWidth),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "All day",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            days.forEach { day ->
              val allDayOccs = occurrencesByDay[day].orEmpty().filter { it.event.isAllDay }
              Column(
                modifier = Modifier
                  .weight(1f)
                  .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                allDayOccs.forEach { occ ->
                  val ev = occ.event
                  val evAccent = resolveCalendarEventAccentColor(ev)
                  val evContainer = resolveCalendarEventContainerColor(ev, isDarkTheme)
                  val evContent = resolveCalendarEventContentColor(ev, isDarkTheme)
                  Surface(
                    onClick = { onEventClick(ev) },
                    shape = RoundedCornerShape(6.dp),
                    color = evContainer,
                    border = BorderStroke(1.dp, evAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = ev.title,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = evContent,
                      textDecoration = if (ev.isCompletedTask) TextDecoration.LineThrough else TextDecoration.None,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      }
    }

    // 2. Scrollable 24-Hour Grid
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(bottom = 88.dp),
    ) {
      val totalGridHeight = hourHeightDp * 24
      val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
      val currentTimeLineColor = MaterialTheme.colorScheme.tertiary

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(totalGridHeight)
          .padding(end = 8.dp),
      ) {
        // Left Time Label Gutter (12 AM .. 11 PM)
        Column(
          modifier = Modifier
            .width(timeGutterWidth)
            .fillMaxHeight(),
        ) {
          for (hour in 0 until 24) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(hourHeightDp)
                .padding(end = 6.dp, top = 2.dp),
              contentAlignment = Alignment.TopEnd,
            ) {
              if (hour > 0) {
                Text(
                  text = CalendarEngine.formatHourSlotLabel(hour),
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Day Columns
        days.forEach { day ->
          val timedOccurrences = occurrencesByDay[day].orEmpty().filter { !it.event.isAllDay }
          val isToday = day == today

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .border(
                width = 0.5.dp,
                color = dividerColor,
              ),
          ) {
            // Tappable Hour Slots
            Column(modifier = Modifier.fillMaxSize()) {
              for (hour in 0 until 24) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(hourHeightDp)
                    .clickable { onEmptySlotClick(day, hour) },
                ) {
                  HorizontalDivider(
                    color = dividerColor,
                    modifier = Modifier.align(Alignment.TopStart),
                  )
                }
              }
            }

            // Positioned Timed Event Blocks
            timedOccurrences.forEach { occ ->
              val ev = occ.event
              val evAccent = resolveCalendarEventAccentColor(ev)
              val evContainer = resolveCalendarEventContainerColor(ev, isDarkTheme)
              val evContent = resolveCalendarEventContentColor(ev, isDarkTheme)
              val topOffset = hourHeightDp * occ.startHourFraction
              val blockHeight = (hourHeightDp * (occ.endHourFraction - occ.startHourFraction))
                .coerceAtLeast(24.dp)

              Surface(
                onClick = { onEventClick(ev) },
                shape = RoundedCornerShape(8.dp),
                color = evContainer,
                border = BorderStroke(1.dp, evAccent),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 2.dp)
                  .offset(y = topOffset)
                  .height(blockHeight)
                  .testTag("calendar_timeline_event_${ev.id}"),
              ) {
                Row(modifier = Modifier.fillMaxSize()) {
                  // Left accent bar (follows theme color for To Do tasks)
                  Box(
                    modifier = Modifier
                      .width(4.dp)
                      .fillMaxHeight()
                      .background(evAccent),
                  )
                  Column(
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                  ) {
                    Text(
                      text = ev.title,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = evContent,
                      textDecoration = if (ev.isCompletedTask) TextDecoration.LineThrough else TextDecoration.None,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (blockHeight >= 38.dp) {
                      Text(
                        text = CalendarEngine.formatTimeRange(
                          occ.instanceStartMillis,
                          occ.instanceEndMillis,
                          false,
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = evContent.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }

            // Google Calendar Current Time Indicator (Line + Leading Circle Dot) on Today
            if (isToday) {
              val nowOffset = hourHeightDp * currentHourFraction
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .offset(y = nowOffset)
                  .height(2.dp),
              ) {
                drawCircle(
                  color = currentTimeLineColor,
                  radius = 4.5.dp.toPx(),
                  center = Offset(4.dp.toPx(), size.height / 2f),
                )
                drawLine(
                  color = currentTimeLineColor,
                  start = Offset(4.dp.toPx(), size.height / 2f),
                  end = Offset(size.width, size.height / 2f),
                  strokeWidth = 2.dp.toPx(),
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Google Calendar-inspired Schedule (Agenda) View:
 * Chronological stream of upcoming days starting from [today] / [anchorDay] (never showing past days
 * or past events) with Google Calendar-style left date badge column (weekday + circular date number)
 * and right event cards.
 */
@Composable
private fun GoogleCalendarScheduleAgendaView(
  anchorDay: CalendarDay,
  today: CalendarDay,
  nowMillis: Long,
  allEvents: List<CalendarEvent>,
  showTodos: Boolean,
  enabledDeviceCalendarIds: Set<Long>? = null,
  isDarkTheme: Boolean,
  isSelectionMode: Boolean,
  selectedEventIds: Set<String>,
  onSelectDay: (CalendarDay) -> Unit,
  onEventClick: (CalendarEvent) -> Unit,
  onEventLongClick: (CalendarEvent) -> Unit,
  onToggleFavorite: (CalendarEvent) -> Unit,
) {
  val occurrencesByDay = remember(allEvents, anchorDay, today, nowMillis, showTodos, enabledDeviceCalendarIds) {
    CalendarEngine.buildUpcomingScheduleDays(
      events = allEvents,
      anchorDay = anchorDay,
      today = today,
      nowMillis = nowMillis,
      showTodos = showTodos,
      enabledDeviceCalendarIds = enabledDeviceCalendarIds,
    )
  }
  val activeDaysWithEvents = remember(occurrencesByDay) {
    occurrencesByDay.keys.toList()
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("calendar_schedule_view"),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(activeDaysWithEvents, key = { it.dateKey }) { day ->
      val dayOccurrences = occurrencesByDay[day].orEmpty()
      val isToday = day == today

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("calendar_schedule_day_row_${day.dateKey}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Left Date Column (Google Calendar Schedule style)
        Column(
          modifier = Modifier
            .width(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectDay(day) }
            .padding(vertical = 2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = day.dayOfWeekShortLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isToday) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
          Spacer(modifier = Modifier.height(2.dp))
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(
                if (isToday) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                }
              ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = day.dayOfMonth.toString(),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (isToday) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.onSurface
              },
            )
          }
        }

        // Right Events Column
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (dayOccurrences.isEmpty()) {
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
              ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = if (isToday) "No events scheduled for Today" else "No events scheduled",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              )
            }
          } else {
            dayOccurrences.forEach { occ ->
              val ev = occ.event
              CalendarEventListCard(
                event = ev,
                occurrenceDay = day,
                occurrence = occ,
                isDarkTheme = isDarkTheme,
                isSelected = ev.id in selectedEventIds,
                isSelectionMode = isSelectionMode && !ev.isReadOnlyBuiltIn,
                showDateInSubtitle = false,
                onClick = { onEventClick(ev) },
                onLongClick = { onEventLongClick(ev) },
                onToggleFavorite = { onToggleFavorite(ev) },
              )
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(72.dp))
    }
  }
}

/**
 * Rounded 14.dp Calendar Event Card (Section 5.4, 5.5, 5.7):
 * - Color-coded border and circular badge (following `MaterialTheme.colorScheme` for To Do tasks,
 *   or Checkbox during multi-select mode).
 * - Title, time range, calendar source, recurrence, and location metadata separated by `•`.
 * - Trailing Star favorite toggle button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarEventListCard(
  event: CalendarEvent,
  occurrenceDay: CalendarDay,
  isDarkTheme: Boolean,
  isSelected: Boolean,
  isSelectionMode: Boolean,
  showDateInSubtitle: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  occurrence: CalendarEventOccurrence? = null,
) {
  val eventAccent = resolveCalendarEventAccentColor(event)
  val eventContainer = resolveCalendarEventContainerColor(event, isDarkTheme)
  val eventBadgeIconTint = if (event.isTodoTask) {
    MaterialTheme.colorScheme.primary
  } else {
    event.color.contentColor(isDarkTheme)
  }

  val containerBg = if (isSelected) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  }

  val metadataParts = remember(event, occurrenceDay, occurrence, showDateInSubtitle) {
    val startMillis = occurrence?.instanceStartMillis ?: event.startMillis
    val endMillis = occurrence?.instanceEndMillis ?: event.endMillis
    buildList {
      if (showDateInSubtitle) {
        add("${occurrenceDay.monthShortName} ${occurrenceDay.dayOfMonth}, ${occurrenceDay.year}")
      }
      add(CalendarEngine.formatTimeRange(startMillis, endMillis, event.isAllDay))
      add(event.calendarSourceLabel)
      if (event.isRecurring) {
        add(event.recurrenceShortLabel)
      }
      if (event.location.isNotBlank()) {
        add(event.location)
      }
    }.joinToString(" • ")
  }

  val thirdLineText = if (event.isTodoTask) {
    event.todoSubtasksSummary
  } else {
    event.description
  }

  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = containerBg),
    border = BorderStroke(
      width = if (isSelected) 1.5.dp else 1.dp,
      color = if (isSelected) {
        MaterialTheme.colorScheme.primary
      } else {
        eventAccent.copy(alpha = 0.45f)
      },
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .testTag("calendar_event_card_${event.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (isSelectionMode) {
        Checkbox(
          checked = isSelected,
          onCheckedChange = { onClick() },
          modifier = Modifier.size(36.dp),
        )
      } else {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(eventContainer)
            .border(1.5.dp, eventAccent, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (event.isTodoTask) Icons.Default.Checklist else Icons.Default.Event,
            contentDescription = null,
            tint = eventBadgeIconTint,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = event.title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          textDecoration = if (event.isCompletedTask) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = metadataParts,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (thirdLineText.isNotBlank()) {
          Text(
            text = thirdLineText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (!event.isReadOnlyBuiltIn) {
        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .size(34.dp)
            .testTag("calendar_event_star_${event.id}"),
        ) {
          Icon(
            imageVector = if (event.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = if (event.isFavorite) "Remove from starred" else "Star event",
            tint = if (event.isFavorite) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

/**
 * Unified Full-Screen Event Detail & Create/Edit View adhering to DESIGN_LANGUAGE.md Section 5.1, 5.3 & 5.4:
 * - Read-only mode: Fixed 68.dp `ToolboxTopBar` with plain 36.dp `ArrowBack` button, Star, Duplicate, Share, and Delete actions,
 *   scrollable event metadata cards, swatch/theme color pill linking to Colors, and floating Edit FAB.
 * - Create / Edit mode: Fixed 68.dp `ToolboxTopBar` ("New Event" when creating, "Edit Event" when editing), live hero preview card,
 *   autofocused title field, schedule/calendar/color/recurrence/reminder controls, location & description inputs, and Save FAB.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CalendarEventDetailView(
  events: List<CalendarEvent>,
  isEditing: Boolean,
  editingEvent: CalendarEvent?,
  prefillEvent: CalendarEvent?,
  defaultDay: CalendarDay,
  defaultStartHour: Int,
  writableDeviceCalendars: List<DeviceCalendarInfo> = emptyList(),
  defaultTargetDeviceCalendarId: Long? = null,
  hasWriteCalendarPermission: Boolean = true,
  allowInMemorySaveWithoutDeviceCalendar: Boolean = false,
  isDarkTheme: Boolean,
  onNavigateBack: () -> Unit,
  onRequestWritePermission: () -> Unit = {},
  onToggleFavorite: (CalendarEvent) -> Unit,
  onEdit: (CalendarEvent) -> Unit,
  onSave: (CalendarEvent, Long?) -> Unit,
  onDuplicate: (CalendarEvent) -> Unit,
  onDelete: (CalendarEvent) -> Unit,
  onOpenColorPicker: (String) -> Unit,
  onExportIcs: (List<CalendarEvent>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val single = events.singleOrNull()
  val hexagonEnabled = currentHexagonIconButtons()
  val themePrimaryHex = String.format(
    Locale.US,
    "#%06X",
    MaterialTheme.colorScheme.primary.toArgb() and 0xFFFFFF,
  )

  // Editor state keyed on active edit session so opening "+" starts completely empty and tapping Edit populates from source
  val source = if (isEditing) (editingEvent ?: prefillEvent) else null
  val editorSessionKey = Triple(isEditing, editingEvent?.id ?: prefillEvent?.id, Pair(defaultDay, defaultStartHour))
  val initialTitle = source?.title.orEmpty()
  val initialTargetCalendarId = remember(editorSessionKey, writableDeviceCalendars, defaultTargetDeviceCalendarId) {
    val existingCalId = editingEvent?.deviceCalendarId
    when {
      existingCalId != null && writableDeviceCalendars.any { it.id == existingCalId } -> existingCalId
      defaultTargetDeviceCalendarId != null && writableDeviceCalendars.any { it.id == defaultTargetDeviceCalendarId } ->
        defaultTargetDeviceCalendarId
      else -> writableDeviceCalendars.firstOrNull()?.id
    }
  }
  var selectedTargetDeviceCalendarId by remember(editorSessionKey, writableDeviceCalendars) {
    mutableStateOf(initialTargetCalendarId)
  }
  val activeTargetDeviceCalendar = remember(selectedTargetDeviceCalendarId, writableDeviceCalendars) {
    selectedTargetDeviceCalendarId?.let { id -> writableDeviceCalendars.firstOrNull { it.id == id } }
  }

  var titleField by remember(editorSessionKey) {
    mutableStateOf(
      TextFieldValue(
        text = initialTitle,
        selection = TextRange(0, initialTitle.length),
      )
    )
  }
  var locationText by remember(editorSessionKey) { mutableStateOf(source?.location.orEmpty()) }
  var descriptionText by remember(editorSessionKey) { mutableStateOf(source?.description.orEmpty()) }
  var isAllDay by remember(editorSessionKey) { mutableStateOf(source?.isAllDay ?: false) }
  var selectedColor by remember(editorSessionKey) {
    mutableStateOf(
      source?.color?.takeUnless { source.isTodoTask }
        ?: activeTargetDeviceCalendar?.closestSwatch
        ?: CalendarEventColor.PEACOCK
    )
  }
  var selectedRecurrence by remember(editorSessionKey) {
    mutableStateOf(source?.recurrence ?: CalendarRecurrence.NONE)
  }
  var selectedCustomRecurrence by remember(editorSessionKey) {
    mutableStateOf(source?.customRecurrence)
  }
  var showCustomRecurrenceDialog by remember(editorSessionKey) { mutableStateOf(false) }
  var selectedReminder by remember(editorSessionKey) {
    mutableStateOf(source?.reminderOption ?: CalendarReminderOption.THIRTY_MINUTES)
  }

  val initialDay = remember(editorSessionKey) {
    source?.startDay ?: defaultDay
  }
  var eventDay by remember(editorSessionKey) { mutableStateOf(initialDay) }
  // Track the end day separately so editing a multi-day event never collapses it onto its start day.
  var endDay by remember(editorSessionKey) {
    mutableStateOf(source?.endDay?.let { maxOf(initialDay, it) } ?: initialDay)
  }
  val updateEventDay: (CalendarDay) -> Unit = { newDay ->
    if (newDay != eventDay) {
      endDay = CalendarEngine.shiftEndDayPreservingSpan(eventDay, endDay, newDay)
      eventDay = newDay
    }
  }

  val initialStartCal = remember(editorSessionKey) {
    Calendar.getInstance().apply {
      timeInMillis = source?.startMillis ?: defaultDay.withTime(defaultStartHour, 0)
    }
  }
  val initialEndCal = remember(editorSessionKey) {
    Calendar.getInstance().apply {
      timeInMillis = source?.endMillis ?: defaultDay.withTime((defaultStartHour + 1).coerceAtMost(23), 0)
    }
  }

  var startHour by remember(editorSessionKey) { mutableIntStateOf(initialStartCal.get(Calendar.HOUR_OF_DAY)) }
  var startMinute by remember(editorSessionKey) { mutableIntStateOf(initialStartCal.get(Calendar.MINUTE)) }
  var endHour by remember(editorSessionKey) { mutableIntStateOf(initialEndCal.get(Calendar.HOUR_OF_DAY)) }
  var endMinute by remember(editorSessionKey) { mutableIntStateOf(initialEndCal.get(Calendar.MINUTE)) }

  var showDatePicker by remember(editorSessionKey) { mutableStateOf(false) }
  var showStartTimePicker by remember(editorSessionKey) { mutableStateOf(false) }
  var showEndTimePicker by remember(editorSessionKey) { mutableStateOf(false) }

  val focusRequester = remember { FocusRequester() }
  val scrollState = rememberScrollState()
  LaunchedEffect(isEditing) {
    scrollState.scrollTo(0)
    if (isEditing) {
      delay(80)
      runCatching { focusRequester.requestFocus() }
    }
  }

  val startMillis = remember(eventDay, isAllDay, startHour, startMinute) {
    if (isAllDay) eventDay.toStartOfDayMillis() else eventDay.withTime(startHour, startMinute)
  }
  val endMillis = remember(eventDay, endDay, isAllDay, endHour, endMinute, startMillis) {
    val safeEndDay = maxOf(eventDay, endDay)
    if (isAllDay) {
      safeEndDay.toEndOfDayMillis()
    } else {
      safeEndDay.withTime(endHour, endMinute)
    }
  }

  val trimmedTitle = titleField.text.trim()
  val trimmedLocation = locationText.trim()
  val trimmedDescription = descriptionText.trim()
  val isTimeRangeValid = isAllDay || endMillis >= startMillis
  val hasValidTargetCalendar = activeTargetDeviceCalendar != null || allowInMemorySaveWithoutDeviceCalendar
  val isUnchanged = editingEvent != null &&
    editingEvent.title == trimmedTitle &&
    editingEvent.location == trimmedLocation &&
    editingEvent.description == trimmedDescription &&
    editingEvent.isAllDay == isAllDay &&
    editingEvent.deviceCalendarId == selectedTargetDeviceCalendarId &&
    editingEvent.color == selectedColor &&
    editingEvent.recurrence == (if (selectedCustomRecurrence != null) CalendarRecurrence.NONE else selectedRecurrence) &&
    editingEvent.customRecurrence == selectedCustomRecurrence &&
    editingEvent.reminderMinutesBefore == selectedReminder.minutesBefore &&
    editingEvent.startMillis == startMillis &&
    editingEvent.endMillis == maxOf(startMillis, endMillis)
  val canConfirm = trimmedTitle.isNotEmpty() && isTimeRangeValid && hasValidTargetCalendar && !isUnchanged
  val destinationSubtitle = activeTargetDeviceCalendar?.displayName ?: "Device Calendar"

  val commitSave: () -> Unit = {
    if (canConfirm) {
      val result = CalendarEvent(
        id = editingEvent?.id ?: UUID.randomUUID().toString(),
        title = trimmedTitle,
        description = trimmedDescription,
        location = trimmedLocation,
        startMillis = startMillis,
        endMillis = maxOf(startMillis, endMillis),
        isAllDay = isAllDay,
        color = selectedColor,
        recurrence = if (selectedCustomRecurrence != null) CalendarRecurrence.NONE else selectedRecurrence,
        customRecurrence = selectedCustomRecurrence,
        reminderMinutesBefore = selectedReminder.minutesBefore,
        isFavorite = editingEvent?.isFavorite ?: false,
        deviceCalendarId = activeTargetDeviceCalendar?.id,
        deviceEventId = editingEvent?.deviceEventId?.takeIf { activeTargetDeviceCalendar != null },
        deviceCalendarName = activeTargetDeviceCalendar?.displayName,
        deviceAccountName = activeTargetDeviceCalendar?.accountName,
        deviceCalendarColorArgb = activeTargetDeviceCalendar?.colorArgb,
      )
      onSave(result, selectedTargetDeviceCalendarId)
    }
  }

  Column(modifier = modifier) {
    ToolboxTopBar(
      title = when {
        isEditing && editingEvent != null -> "Edit Event"
        isEditing -> "New Event"
        single != null -> single.title
        else -> "${events.size} Calendar Events"
      },
      subtext = when {
        isEditing -> "${eventDay.monthShortName} ${eventDay.dayOfMonth}, ${eventDay.year} • $destinationSubtitle"
        single != null -> "${single.calendarSourceLabel} • ${CalendarEngine.formatDayHeader(single.startDay)}"
        else -> "Selected events summary & actions"
      },
      icon = if (!isEditing && single?.isTodoTask == true) Icons.Default.Checklist else Icons.Default.Event,
      onNavigateBack = onNavigateBack,
      backContentDescription = if (isEditing && events.isNotEmpty()) "Cancel editing" else "Back to calendar",
      backButtonTestTag = "calendar_event_detail_back",
      titleTestTag = "calendar_event_detail_title",
      subtextTestTag = "calendar_event_detail_subtext",
      actions = {
        if (!isEditing) {
          if (single != null) {
            if (!single.isReadOnlyBuiltIn) {
              IconButton(
                onClick = { onToggleFavorite(single) },
                modifier = Modifier
                  .size(36.dp)
                  .testTag("calendar_event_detail_star"),
              ) {
                Icon(
                  imageVector = if (single.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                  contentDescription = if (single.isFavorite) "Remove from starred" else "Star event",
                  tint = if (single.isFavorite) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            IconButton(
              onClick = { onDuplicate(single) },
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_event_detail_duplicate"),
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Duplicate event",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }

            IconButton(
              onClick = {
                CrossToolActions.shareText(
                  context = context,
                  title = single.title,
                  text = CalendarEngine.formatEventPlainText(single),
                )
              },
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_event_detail_share"),
            ) {
              Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Share event",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }

            if (!single.isReadOnlyBuiltIn) {
              IconButton(
                onClick = { onDelete(single) },
                modifier = Modifier
                  .size(36.dp)
                  .testTag("calendar_inspector_delete_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = "Delete event",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          } else {
            IconButton(
              onClick = {
                val summary = events.joinToString("\n\n---\n\n") {
                  CalendarEngine.formatEventPlainText(it)
                }
                CrossToolActions.shareText(
                  context = context,
                  title = "Calendar Events (${events.size})",
                  text = summary,
                )
              },
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_event_detail_share"),
            ) {
              Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Share selected events",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }

            IconButton(
              onClick = { onExportIcs(events) },
              modifier = Modifier
                .size(36.dp)
                .testTag("calendar_event_detail_export_ics"),
            ) {
              Icon(
                imageVector = Icons.Default.FileDownload,
                contentDescription = "Export .ics",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      },
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Box(
      modifier = Modifier
        .fillMaxSize()
        .imePadding(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (isEditing) {
          // 1. Live Hero Preview Card
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, selectedColor.accentColor.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(selectedColor.containerColor(isDarkTheme))
                  .border(1.5.dp, selectedColor.accentColor, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Event,
                  contentDescription = null,
                  tint = selectedColor.contentColor(isDarkTheme),
                  modifier = Modifier.size(24.dp),
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = trimmedTitle.ifEmpty { "Untitled event" },
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (trimmedTitle.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  } else {
                    MaterialTheme.colorScheme.onSurface
                  },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val previewRecurrenceSuffix = when {
                  selectedCustomRecurrence != null ->
                    " • ${selectedCustomRecurrence!!.formatShortLabel(eventDay)}"
                  selectedRecurrence != CalendarRecurrence.NONE ->
                    " • ${selectedRecurrence.shortLabel}"
                  else -> ""
                }
                val previewDateHeader = if (endDay > eventDay) {
                  "${CalendarEngine.formatDayHeader(eventDay)} – ${CalendarEngine.formatDayHeader(endDay)}"
                } else {
                  CalendarEngine.formatDayHeader(eventDay)
                }
                Text(
                  text = "$previewDateHeader • ${
                    CalendarEngine.formatTimeRange(startMillis, maxOf(startMillis, endMillis), isAllDay)
                  }$previewRecurrenceSuffix",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          // 2. Event Title Input
          OutlinedTextField(
            value = titleField,
            onValueChange = { titleField = it },
            label = { Text("Event title") },
            placeholder = { Text("Add title, meeting, or appointment...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = {
              Icon(Icons.Default.Event, contentDescription = null)
            },
            trailingIcon = {
              if (titleField.text.isNotEmpty()) {
                IconButton(onClick = { titleField = TextFieldValue("") }) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear title")
                }
              }
            },
            isError = titleField.text.isNotEmpty() && trimmedTitle.isEmpty(),
            supportingText = if (titleField.text.isNotEmpty() && trimmedTitle.isEmpty()) {
              { Text("Event title cannot be blank") }
            } else if (!isTimeRangeValid) {
              { Text("End time must be at or after start time", color = MaterialTheme.colorScheme.error) }
            } else {
              null
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
              .fillMaxWidth()
              .focusRequester(focusRequester)
              .testTag("calendar_editor_title_input"),
          )

          // 3. Schedule, Calendar, Color, Recurrence & Reminder Card
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // All-Day Switch
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = "All-day",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Switch(
                  checked = isAllDay,
                  onCheckedChange = { isAllDay = it },
                  modifier = Modifier.testTag("calendar_editor_all_day_switch"),
                )
              }

              // Date & Time Selector Row
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  onClick = { showDatePicker = true },
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                  modifier = Modifier.weight(1.2f),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.CalendarToday,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = if (endDay > eventDay) {
                        "${eventDay.monthShortName} ${eventDay.dayOfMonth} – ${endDay.monthShortName} ${endDay.dayOfMonth}, ${endDay.year}"
                      } else {
                        "${eventDay.monthShortName} ${eventDay.dayOfMonth}, ${eventDay.year}"
                      },
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                    )
                  }
                }

                if (!isAllDay) {
                  Surface(
                    onClick = { showStartTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(0.9f),
                  ) {
                    Box(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = CalendarEngine.formatTime(startMillis),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }

                  Surface(
                    onClick = { showEndTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                      1.dp,
                      if (isTimeRangeValid) {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                      } else {
                        MaterialTheme.colorScheme.error
                      },
                    ),
                    modifier = Modifier.weight(0.9f),
                  ) {
                    Box(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = CalendarEngine.formatTime(endMillis),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isTimeRangeValid) {
                          MaterialTheme.colorScheme.onSurface
                        } else {
                          MaterialTheme.colorScheme.error
                        },
                      )
                    }
                  }
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

              // Save Destination Device Calendar Picker
              if (writableDeviceCalendars.isNotEmpty()) {
                Text(
                  text = "Save to Calendar",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  writableDeviceCalendars.forEach { cal ->
                    ToolboxPillNavigationItem(
                      selected = selectedTargetDeviceCalendarId == cal.id,
                      onClick = {
                        selectedTargetDeviceCalendarId = cal.id
                        selectedColor = cal.closestSwatch
                      },
                      label = cal.displayName,
                      leadingIconContent = {
                        Box(
                          modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(cal.accentColor),
                        )
                      },
                      testTag = "calendar_editor_target_device_${cal.id}",
                    )
                  }
                }
              } else if (!allowInMemorySaveWithoutDeviceCalendar) {
                Card(
                  shape = RoundedCornerShape(14.dp),
                  colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                  ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = if (!hasWriteCalendarPermission) {
                        "Write permission required"
                      } else {
                        "No writable device calendar found"
                      },
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                      text = if (!hasWriteCalendarPermission) {
                        "Grant calendar write permission to create and edit events on your device calendars."
                      } else {
                        "Add or enable a writable calendar account in your device settings to save events."
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    if (!hasWriteCalendarPermission) {
                      Button(
                        onClick = onRequestWritePermission,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      ) {
                        Text("Grant Write Access", style = MaterialTheme.typography.labelMedium)
                      }
                    }
                  }
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

              // Google Calendar 11 Color Swatches
              Text(
                text = "Event Color (${selectedColor.displayName})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CalendarEventColor.entries.forEach { swatch ->
                  val isSwatchSelected = selectedColor == swatch
                  Box(
                    modifier = Modifier
                      .size(32.dp)
                      .clip(CircleShape)
                      .background(swatch.accentColor)
                      .border(
                        width = if (isSwatchSelected) 2.5.dp else 1.dp,
                        color = if (isSwatchSelected) {
                          MaterialTheme.colorScheme.onSurface
                        } else {
                          Color.Transparent
                        },
                        shape = CircleShape,
                      )
                      .clickable { selectedColor = swatch }
                      .testTag("calendar_editor_color_${swatch.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isSwatchSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = swatch.displayName,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

              // Recurrence Header & Pills + Custom Recurrence Trigger
              val activeRecurrenceSummary = selectedCustomRecurrence?.formatLabel(eventDay) ?: selectedRecurrence.label
              val isAnyRecurrenceActive = selectedCustomRecurrence != null || selectedRecurrence != CalendarRecurrence.NONE
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = null,
                    tint = if (isAnyRecurrenceActive) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Recurrence",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = activeRecurrenceSummary,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isAnyRecurrenceActive) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier
                    .padding(start = 8.dp)
                    .testTag("calendar_editor_recurrence_status"),
                )
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                CalendarRecurrence.entries.forEach { rule ->
                  ToolboxPillNavigationItem(
                    selected = selectedCustomRecurrence == null && selectedRecurrence == rule,
                    onClick = {
                      selectedCustomRecurrence = null
                      selectedRecurrence = rule
                    },
                    label = rule.shortLabel,
                    leadingIcon = if (rule != CalendarRecurrence.NONE) Icons.Default.Repeat else null,
                    testTag = "calendar_editor_recurrence_${rule.name.lowercase()}",
                  )
                }
                val isCustomRecurrenceSelected = selectedCustomRecurrence != null
                ToolboxPillNavigationItem(
                  selected = isCustomRecurrenceSelected,
                  onClick = { showCustomRecurrenceDialog = true },
                  label = if (isCustomRecurrenceSelected) {
                    "Custom (${selectedCustomRecurrence!!.formatShortLabel(eventDay)})"
                  } else {
                    "Custom..."
                  },
                  leadingIcon = Icons.Default.Repeat,
                  testTag = "calendar_editor_recurrence_custom",
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

              // Reminder Notification Pills
              Text(
                text = "Notification Reminder",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                CalendarReminderOption.entries.forEach { rem ->
                  ToolboxPillNavigationItem(
                    selected = selectedReminder == rem,
                    onClick = { selectedReminder = rem },
                    label = rem.label,
                    leadingIcon = if (rem != CalendarReminderOption.NONE) Icons.Default.NotificationsActive else null,
                  )
                }
              }
            }
          }

          // 4. Location Input
          OutlinedTextField(
            value = locationText,
            onValueChange = { locationText = it },
            label = { Text("Location") },
            placeholder = { Text("Add location or meeting link") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
            trailingIcon = {
              if (locationText.isNotEmpty()) {
                IconButton(onClick = { locationText = "" }) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear location")
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("calendar_editor_location_input"),
          )

          // 5. Notes / Description Input
          OutlinedTextField(
            value = descriptionText,
            onValueChange = { descriptionText = it },
            label = { Text("Description & notes") },
            placeholder = { Text("Add agenda, guests, or notes...") },
            minLines = 3,
            maxLines = 8,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("calendar_editor_description_input"),
          )
        } else if (single != null) {
          val pillAccent = resolveCalendarEventAccentColor(single)
          val pillContainer = resolveCalendarEventContainerColor(single, isDarkTheme)
          val pillContent = resolveCalendarEventContentColor(single, isDarkTheme)
          val pillHex = if (single.isTodoTask) themePrimaryHex else single.color.hex
          val pillName = if (single.isTodoTask) "Theme Color" else single.color.displayName
          val badgeIconTint = if (single.isTodoTask) {
            MaterialTheme.colorScheme.primary
          } else {
            pillContent
          }

          // 1. Hero Event Card
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, pillAccent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Box(
                  modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(pillContainer)
                    .border(1.5.dp, pillAccent, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = if (single.isTodoTask) Icons.Default.Checklist else Icons.Default.Event,
                    contentDescription = null,
                    tint = badgeIconTint,
                    modifier = Modifier.size(24.dp),
                  )
                }

                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = single.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (single.isCompletedTask) TextDecoration.LineThrough else TextDecoration.None,
                  )
                  val dateHeader = if (single.endDay > single.startDay) {
                    "${CalendarEngine.formatDayHeader(single.startDay)} – ${CalendarEngine.formatDayHeader(single.endDay)}"
                  } else {
                    CalendarEngine.formatDayHeader(single.startDay)
                  }
                  Text(
                    text = "$dateHeader • ${
                      CalendarEngine.formatTimeRange(single.startMillis, single.endMillis, single.isAllDay)
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              // Swatch / Theme Color Pill Linking to Colors Tool
              Surface(
                onClick = { onOpenColorPicker(pillHex) },
                shape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(20.dp),
                color = pillContainer,
                border = BorderStroke(1.dp, pillAccent),
                modifier = Modifier.testTag("calendar_inspector_color_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(12.dp)
                      .clip(CircleShape)
                      .background(pillAccent),
                  )
                  Text(
                    text = "$pillName • $pillHex",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = pillContent,
                  )
                  Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = "Open in Colors",
                    tint = pillContent,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }

          // 2. Schedule & Calendar Metadata Card
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              // Time Row
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Schedule,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = CalendarEngine.formatTimeRange(
                      single.startMillis,
                      single.endMillis,
                      single.isAllDay,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = if (single.endDay > single.startDay) {
                      "${CalendarEngine.formatDayHeader(single.startDay)} – ${CalendarEngine.formatDayHeader(single.endDay)}"
                    } else {
                      CalendarEngine.formatDayHeader(single.startDay)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

              // Calendar Source Row
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = if (single.isTodoTask) Icons.Default.Checklist else Icons.Default.CalendarMonth,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                val accountSuffix = single.deviceAccountName
                  ?.takeIf { it.isNotBlank() && !it.equals(single.calendarSourceLabel, ignoreCase = true) }
                val sourceSubtitle = buildList {
                  if (accountSuffix != null) add(accountSuffix)
                  if (single.isTodoTask) {
                    add(if (single.isCompletedTask) "Completed task from To Do" else "Scheduled task from To Do")
                  } else if (!single.isDeviceEventWritable) {
                    add("Read-only calendar")
                  } else {
                    add("Device calendar")
                  }
                }.joinToString(" • ")

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = single.calendarSourceLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = sourceSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              if (single.isRecurring) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Repeat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = single.recurrenceLabel,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Repeating schedule",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              if (single.reminderOption != CalendarReminderOption.NONE) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = single.reminderOption.label,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Notification reminder",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              if (single.location.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = single.location,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "Location",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(
                    onClick = {
                      CrossToolActions.copyTextToClipboard(
                        context = context,
                        label = "Location",
                        text = single.location,
                      )
                    },
                    modifier = Modifier.size(34.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.ContentCopy,
                      contentDescription = "Copy location",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          // 3. Description & Notes Card
          if (single.description.isNotBlank()) {
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Description & Notes",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = single.description,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        } else {
          events.forEach { ev ->
            val evAccent = resolveCalendarEventAccentColor(ev)
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
              border = BorderStroke(1.dp, evAccent.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = ev.title,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${ev.calendarSourceLabel} • ${CalendarEngine.formatDayHeader(ev.startDay)} • ${
                    CalendarEngine.formatTimeRange(ev.startMillis, ev.endMillis, ev.isAllDay)
                  }",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val evThirdLine = if (ev.isTodoTask) ev.todoSubtasksSummary else ev.description
                if (evThirdLine.isNotBlank()) {
                  Text(
                    text = evThirdLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }

      if (isEditing) {
        FloatingActionButton(
          onClick = { commitSave() },
          shape = CircleShape,
          containerColor = if (canConfirm) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
          contentColor = if (canConfirm) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
          },
          elevation = if (canConfirm) {
            FloatingActionButtonDefaults.elevation()
          } else {
            FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
          },
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp)
            .testTag("calendar_editor_save_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Check,
            contentDescription = if (editingEvent != null) "Save event" else "Create event",
          )
        }
      } else {
        FloatingActionButton(
          onClick = {
            if (single != null) {
              onEdit(single)
            } else {
              onExportIcs(events)
            }
          },
          shape = CircleShape,
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp)
            .testTag("calendar_event_detail_fab"),
        ) {
          Icon(
            imageVector = if (single != null) Icons.Default.Edit else Icons.Default.FileDownload,
            contentDescription = if (single != null) {
              if (single.isReadOnlyBuiltIn) "Customize copy" else "Edit event"
            } else {
              "Export .ics"
            },
          )
        }
      }
    }
  }

  if (isEditing && showCustomRecurrenceDialog) {
    val seedCustomRule = remember(selectedCustomRecurrence, selectedRecurrence, eventDay) {
      selectedCustomRecurrence ?: CustomRecurrenceRule.fromCalendarPreset(selectedRecurrence, eventDay)
    }
    CustomRecurrenceDialog(
      initialRule = seedCustomRule,
      anchorDay = eventDay,
      allowSubDailyUnits = false,
      confirmButtonTestTag = "calendar_custom_recurrence_confirm",
      intervalInputTestTag = "calendar_custom_recurrence_interval_input",
      onDismiss = { showCustomRecurrenceDialog = false },
      onConfirm = { customRule ->
        updateEventDay(CustomRecurrenceEngine.firstMatchingDayOnOrAfter(eventDay, customRule))
        selectedCustomRecurrence = customRule
        selectedRecurrence = CalendarRecurrence.NONE
        showCustomRecurrenceDialog = false
      },
    )
  }

  if (isEditing && showDatePicker) {
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = CalendarEngine.calendarDayToDatePickerUtcMillis(eventDay),
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      shape = RoundedCornerShape(28.dp),
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { utcMillis ->
              updateEventDay(CalendarEngine.datePickerUtcMillisToCalendarDay(utcMillis))
            }
            showDatePicker = false
          },
          shape = CircleShape,
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDatePicker = false },
          shape = CircleShape,
        ) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (isEditing && showStartTimePicker) {
    val timeState = rememberTimePickerState(
      initialHour = startHour,
      initialMinute = startMinute,
    )
    AlertDialog(
      onDismissRequest = { showStartTimePicker = false },
      shape = RoundedCornerShape(28.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.AccessTime,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
          Column {
            Text(
              text = "Select Start Time",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Choose when this event begins on ${eventDay.monthShortName} ${eventDay.dayOfMonth}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      text = {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          TimePicker(state = timeState)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            startHour = timeState.hour
            startMinute = timeState.minute
            if (endHour < startHour || (endHour == startHour && endMinute < startMinute)) {
              endHour = (startHour + 1).coerceAtMost(23)
              endMinute = startMinute
            }
            showStartTimePicker = false
          },
          shape = CircleShape,
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Confirm")
        }
      },
      dismissButton = {
        TextButton(onClick = { showStartTimePicker = false }, shape = CircleShape) {
          Text("Cancel")
        }
      },
    )
  }

  if (isEditing && showEndTimePicker) {
    val timeState = rememberTimePickerState(
      initialHour = endHour,
      initialMinute = endMinute,
    )
    AlertDialog(
      onDismissRequest = { showEndTimePicker = false },
      shape = RoundedCornerShape(28.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.AccessTime,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
          Column {
            Text(
              text = "Select End Time",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Choose when this event finishes on ${endDay.monthShortName} ${endDay.dayOfMonth}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      text = {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          TimePicker(state = timeState)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            endHour = timeState.hour
            endMinute = timeState.minute
            showEndTimePicker = false
          },
          shape = CircleShape,
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Confirm")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEndTimePicker = false }, shape = CircleShape) {
          Text("Cancel")
        }
      },
    )
  }
}

/**
 * Destructive Delete Confirmation Dialog (Section 5.2).
 */
@Composable
private fun CalendarDeleteConfirmDialog(
  events: List<CalendarEvent>,
  onDismiss: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
  val single = events.singleOrNull()
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.errorContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = if (single != null) "Delete Event?" else "Delete ${events.size} Events?",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "This action cannot be undone",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = if (single != null) {
            "Are you sure you want to delete \"${single.title}\"? It will be permanently removed from your calendar."
          } else {
            "Are you sure you want to permanently delete these ${events.size} events from your calendar?"
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              if (single != null) {
                Text(
                  text = single.title,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${CalendarEngine.formatDayHeader(single.startDay)} • ${
                    CalendarEngine.formatTimeRange(single.startMillis, single.endMillis, single.isAllDay)
                  }",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                Text(
                  text = events.take(4).joinToString("\n") { "• ${it.title}" },
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (events.size > 4) {
                  Text(
                    text = "...and ${events.size - 4} more",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirmDelete,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier.testTag("calendar_confirm_delete_button"),
      ) {
        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Delete")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        shape = CircleShape,
      ) {
        Text("Cancel")
      }
    },
  )
}

/**
 * Filter Calendars Dialog (Device Calendars + theme-colored To Do Tasks).
 */
@Composable
private fun CalendarFilterCategoriesDialog(
  showTodos: Boolean,
  hasWriteCalendarPermission: Boolean = false,
  syncDeviceCalendars: Boolean = true,
  deviceCalendars: List<DeviceCalendarInfo> = emptyList(),
  enabledDeviceCalendarIds: Set<Long> = emptySet(),
  onRequestWritePermission: () -> Unit = {},
  onDismiss: () -> Unit,
  onApply: (Boolean, Boolean, Set<Long>) -> Unit,
) {
  var todosChecked by remember { mutableStateOf(showTodos) }
  var syncDeviceChecked by remember(syncDeviceCalendars) { mutableStateOf(syncDeviceCalendars) }
  var selectedDeviceIds by remember(enabledDeviceCalendarIds) { mutableStateOf(enabledDeviceCalendarIds) }

  val isUnchanged = todosChecked == showTodos &&
    syncDeviceChecked == syncDeviceCalendars &&
    selectedDeviceIds == enabledDeviceCalendarIds

  val activeDeviceCount = if (syncDeviceChecked) {
    deviceCalendars.count { it.id in selectedDeviceIds }
  } else {
    0
  }
  val totalVisibleSources = activeDeviceCount + (if (todosChecked) 1 else 0)
  val totalAvailableSources = deviceCalendars.size + 1

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.FilterList,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Visible Calendars",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Filter device calendars & To Do tasks",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 440.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Context Preview Card
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "$totalVisibleSources of $totalAvailableSources calendars active",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              val summaryNames = buildList {
                if (syncDeviceChecked) {
                  deviceCalendars.filter { it.id in selectedDeviceIds }.forEach { add(it.displayName) }
                }
                if (todosChecked) add("To Do Tasks")
              }
              Text(
                text = if (summaryNames.isEmpty()) {
                  "No calendar layers visible"
                } else {
                  summaryNames.joinToString(" • ")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // 1. Device Calendars Section
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Device Calendars",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (syncDeviceChecked && deviceCalendars.size > 1) {
            val allDeviceSelected = deviceCalendars.all { it.id in selectedDeviceIds }
            TextButton(
              onClick = {
                selectedDeviceIds = if (allDeviceSelected) {
                  emptySet()
                } else {
                  deviceCalendars.map { it.id }.toSet()
                }
              },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            ) {
              Text(
                text = if (allDeviceSelected) "Deselect All" else "Select All",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }

        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Show Device Calendars",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (!hasWriteCalendarPermission) {
                  "Read-only access • Grant write permission to save events"
                } else if (deviceCalendars.isEmpty()) {
                  "No synced calendars found on this device"
                } else {
                  "${deviceCalendars.size} ${if (deviceCalendars.size == 1) "calendar" else "calendars"} available"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = syncDeviceChecked,
              onCheckedChange = { syncDeviceChecked = it },
              modifier = Modifier.testTag("calendar_sync_device_switch"),
            )
          }
        }

        if (!hasWriteCalendarPermission) {
          TextButton(
            onClick = onRequestWritePermission,
            shape = CircleShape,
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Grant Write Access")
          }
        }

        if (syncDeviceChecked && deviceCalendars.isNotEmpty()) {
          deviceCalendars.forEach { cal ->
            val isCalChecked = cal.id in selectedDeviceIds
            val subParts = buildList {
              add(cal.accountSubtitle)
              if (cal.isPrimary) add("Primary")
              if (!cal.isWritable) add("Read-only")
            }.joinToString(" • ")

            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  selectedDeviceIds = if (isCalChecked) selectedDeviceIds - cal.id else selectedDeviceIds + cal.id
                }
                .testTag("calendar_filter_device_${cal.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(cal.accentColor),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = cal.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = subParts,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Checkbox(
                  checked = isCalChecked,
                  onCheckedChange = { checked ->
                    selectedDeviceIds = if (checked) selectedDeviceIds + cal.id else selectedDeviceIds - cal.id
                  },
                )
              }
            }
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // 2. To Do Layer Section (follows active theme color)
        Text(
          text = "Toolbox Layer",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
              todosChecked = !todosChecked
            }
            .testTag("calendar_filter_todo_tasks"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "To Do Tasks",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Scheduled tasks from To Do",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Checkbox(
              checked = todosChecked,
              onCheckedChange = { checked ->
                todosChecked = checked
              },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onApply(todosChecked, syncDeviceChecked, selectedDeviceIds) },
        enabled = !isUnchanged,
        shape = CircleShape,
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Apply")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Preview(showBackground = true)
@Composable
private fun CalendarScreenPreview() {
  ToolboxTheme {
    CalendarScreen()
  }
}
