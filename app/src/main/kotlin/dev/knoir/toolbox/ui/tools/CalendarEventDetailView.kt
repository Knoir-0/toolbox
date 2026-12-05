package dev.knoir.toolbox.ui.tools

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
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.FloatingActionButton
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.TextButton
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Unified Full-Screen Event Detail & Create/Edit View adhering to DESIGN_LANGUAGE.md Section 5.1, 5.3 & 5.4:
 * - Read-only mode: Fixed 68.dp `ToolboxTopBar` with plain 36.dp `ArrowBack` button, Star, Duplicate, Share, and Delete actions,
 *   scrollable event metadata cards, swatch/theme color pill linking to Colors, and floating Edit FAB.
 * - Create / Edit mode: Fixed 68.dp `ToolboxTopBar` ("New Event" when creating, "Edit Event" when editing), live hero preview card,
 *   autofocused title field, schedule/calendar/color/recurrence/reminder controls, location & description inputs, and Save FAB.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CalendarEventDetailView(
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

