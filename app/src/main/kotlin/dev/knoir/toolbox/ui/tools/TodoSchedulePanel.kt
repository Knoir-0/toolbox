package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import dev.knoir.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.AlertDialog
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.knoir.toolbox.ui.theme.FilledIconButton
import dev.knoir.toolbox.ui.theme.FilterChip
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import dev.knoir.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * In-app notification card that pops up when a scheduled note's date/time is reached,
 * displaying the note title and contents alongside quick Mark completed, Reschedule, and Dismiss actions.
 */
@Composable
internal fun DueNotificationPopupCard(
  task: TodoItem,
  onMarkCompleted: () -> Unit,
  onReschedule: () -> Unit,
  onDismiss: () -> Unit,
) {
  val contentBody = task.buildNotificationContent()
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag("todo_due_notification_banner"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.tertiaryContainer,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.tertiary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Tool.TODO_LIST.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiary,
            modifier = Modifier.size(20.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Scheduled Note Reached",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
          )
          Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.testTag("todo_due_notification_title"),
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(28.dp)
            .testTag("todo_due_notification_dismiss"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss notification",
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Text(
        text = contentBody,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.testTag("todo_due_notification_content"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = onMarkCompleted,
          shape = CircleShape,
          modifier = Modifier.testTag("todo_due_notification_complete"),
        ) {
          Icon(
            imageVector = Icons.Default.TaskAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Mark completed",
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            fontWeight = FontWeight.SemiBold,
          )
        }

        TextButton(
          onClick = onReschedule,
          shape = CircleShape,
          modifier = Modifier.testTag("todo_due_notification_reschedule"),
        ) {
          Icon(
            imageVector = Icons.Default.Update,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Reschedule",
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

private fun localMillisToUtcDateMillis(localMillis: Long): Long {
  val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    clear()
    set(
      localCal.get(Calendar.YEAR),
      localCal.get(Calendar.MONTH),
      localCal.get(Calendar.DAY_OF_MONTH),
      0,
      0,
      0,
    )
  }
  return utcCal.timeInMillis
}

private fun applyUtcDateToLocalMillis(utcDateMillis: Long, existingLocalMillis: Long): Long {
  val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
    timeInMillis = utcDateMillis
  }
  val localCal = Calendar.getInstance().apply {
    timeInMillis = existingLocalMillis
    set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
    set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  return localCal.timeInMillis
}

private fun applyHourMinuteToLocalMillis(hourOfDay: Int, minute: Int, existingLocalMillis: Long): Long {
  val localCal = Calendar.getInstance().apply {
    timeInMillis = existingLocalMillis
    set(Calendar.HOUR_OF_DAY, hourOfDay)
    set(Calendar.MINUTE, minute)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  return localCal.timeInMillis
}

private fun addCalendarOffset(baseMillis: Long, field: Int, amount: Int): Long {
  return Calendar.getInstance().apply {
    timeInMillis = baseMillis
    add(field, amount)
  }.timeInMillis
}

/**
 * Panel that slides up inside the floating 28.dp bottom pill bar for scheduling or rescheduling tasks,
 * with multi-row quick shortcuts and custom date/time pickers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduleTaskPanel(
  taskTitle: String,
  isExistingScheduled: Boolean,
  startMillis: Long?,
  defaultStartMillis: Long = System.currentTimeMillis() + 3_600_000L,
  onStartMillisChange: (Long) -> Unit,
  recurrenceRule: TodoRecurrenceRule? = null,
  onRecurrenceRuleChange: (TodoRecurrenceRule?) -> Unit = {},
  selectedPreset: TodoRecurrenceRule = TodoRecurrenceRule(
    interval = 1,
    unit = TodoRecurrenceUnit.HOUR,
    presetLabel = "1 hr",
  ),
  onSelectedPresetChange: (TodoRecurrenceRule) -> Unit = {},
  onPresetSelected: () -> Unit = {},
  onConfirmSchedule: () -> Unit,
  onUnschedule: () -> Unit,
  onDismiss: () -> Unit,
) {
  val displayStartMillis = startMillis ?: defaultStartMillis
  val haptic = LocalHapticFeedback.current
  var showStartDatePicker by remember { mutableStateOf(false) }
  var showStartTimePicker by remember { mutableStateOf(false) }
  var showCustomRecurrenceDialog by remember { mutableStateOf(false) }

  val dateFormatter = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.US) }
  val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.US) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("todo_schedule_dialog"),
  ) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)
        .heightIn(max = 500.dp)
        .verticalScroll(rememberScrollState())
        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Context Preview Card
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = taskTitle,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val scheduleAnchorDay = CalendarDay.fromMillis(displayStartMillis)
          val scheduleLabelText = TodoListEngine.formatScheduleLabel(
            scheduledAtMillis = displayStartMillis,
            scheduledEndMillis = null,
          )
          val recurrenceSummary = recurrenceRule?.let { " • ${it.formatLabel(scheduleAnchorDay)}" } ?: ""
          Text(
            text = "Scheduled: $scheduleLabelText$recurrenceSummary",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("todo_schedule_preview_label"),
          )
        }
      }

      // Grouped Horizontally Scrollable Schedule Quick Preset Pill Bars
      CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TODO_SCHEDULE_PRESET_GROUPS.forEach { group ->
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Text(
                text = group.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("todo_schedule_group_${group.id}"),
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .testTag("todo_schedule_row_${group.id}"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                group.presets.forEach { presetOption ->
                  val presetRule = presetOption.toPresetRule()
                  val isPresetSelected = selectedPreset.unit == presetRule.unit &&
                    selectedPreset.interval == presetRule.interval &&
                    selectedPreset.presetLabel == presetRule.presetLabel
                  ToolboxPillNavigationItem(
                    selected = isPresetSelected,
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onStartMillisChange(
                        addCalendarOffset(
                          System.currentTimeMillis(),
                          presetOption.calendarField,
                          presetOption.amount,
                        ),
                      )
                      onSelectedPresetChange(presetRule)
                      onPresetSelected()
                    },
                    label = presetOption.label,
                    testTag = "todo_schedule_preset_${presetOption.label.replace(' ', '_')}",
                  )
                }
              }
            }
          }
        }
      }

      // Recurrence / Repeat Quick Presets Section
      val activeAnchorDay = CalendarDay.fromMillis(displayStartMillis)
      val activeRepeatPreset = TodoRepeatQuickPreset.activePresetFor(recurrenceRule)
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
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
              tint = if (recurrenceRule != null) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Repeat",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = recurrenceRule?.formatLabel(activeAnchorDay) ?: "Does not repeat",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (recurrenceRule != null) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .padding(start = 8.dp)
              .testTag("todo_schedule_recurrence_status"),
          )
        }

        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .testTag("todo_recurrence_row"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TodoRepeatQuickPreset.entries.forEach { repeatPreset ->
              val isSelected = activeRepeatPreset == repeatPreset
              val tag = when (repeatPreset) {
                TodoRepeatQuickPreset.DOES_NOT_REPEAT -> "todo_recurrence_none"
                TodoRepeatQuickPreset.DAILY -> "todo_recurrence_day"
                TodoRepeatQuickPreset.WEEKLY -> "todo_recurrence_week"
                TodoRepeatQuickPreset.MONTHLY -> "todo_recurrence_month"
                TodoRepeatQuickPreset.CUSTOM -> "todo_recurrence_custom"
              }
              ToolboxPillNavigationItem(
                selected = isSelected,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  when (repeatPreset) {
                    TodoRepeatQuickPreset.DOES_NOT_REPEAT -> {
                      onRecurrenceRuleChange(null)
                    }
                    TodoRepeatQuickPreset.DAILY,
                    TodoRepeatQuickPreset.WEEKLY,
                    TodoRepeatQuickPreset.MONTHLY,
                    -> {
                      val rule = repeatPreset.builtInRule ?: return@ToolboxPillNavigationItem
                      onRecurrenceRuleChange(rule)
                      if (startMillis == null) {
                        onSelectedPresetChange(rule)
                        onStartMillisChange(rule.nextScheduledAtMillis(System.currentTimeMillis()))
                      }
                    }
                    TodoRepeatQuickPreset.CUSTOM -> {
                      showCustomRecurrenceDialog = true
                    }
                  }
                },
                label = repeatPreset.label,
                leadingIcon = if (repeatPreset == TodoRepeatQuickPreset.CUSTOM && isSelected) {
                  Icons.Default.Repeat
                } else {
                  null
                },
                testTag = tag,
              )
            }
          }
        }
      }

      // Date & Time Pickers
      Text(
        text = "Date & Time",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { showStartDatePicker = true },
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier
            .weight(1f)
            .height(28.dp)
            .testTag("todo_schedule_start_date_button"),
        ) {
          Icon(
            imageVector = Icons.Default.CalendarToday,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = dateFormatter.format(Date(displayStartMillis)),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = { showStartTimePicker = true },
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier
            .height(28.dp)
            .testTag("todo_schedule_start_time_button"),
        ) {
          Icon(
            imageVector = Icons.Default.AccessTime,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = timeFormatter.format(Date(displayStartMillis)),
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }

    // Bottom Action Buttons (pinned below the scrollable content so they are never squished or resized)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .requiredSize(28.dp)
            .testTag("todo_schedule_cancel_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Cancel",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.requiredSize(18.dp),
          )
        }
        if (isExistingScheduled) {
          TextButton(
            onClick = onUnschedule,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            modifier = Modifier
              .requiredHeight(28.dp)
              .testTag("todo_schedule_clear_button"),
          ) {
            Text(
              text = "Unschedule",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      FilledIconButton(
        onClick = onConfirmSchedule,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .requiredSize(28.dp)
          .testTag("todo_schedule_confirm_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = if (isExistingScheduled) "Reschedule" else "Schedule",
          modifier = Modifier.requiredSize(18.dp),
        )
      }
    }
  }

  if (showStartDatePicker) {
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = localMillisToUtcDateMillis(displayStartMillis),
    )
    DatePickerDialog(
      onDismissRequest = { showStartDatePicker = false },
      shape = RoundedCornerShape(28.dp),
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { utcMillis ->
              onStartMillisChange(applyUtcDateToLocalMillis(utcMillis, displayStartMillis))
            }
            showStartDatePicker = false
          },
          shape = CircleShape,
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showStartDatePicker = false },
          shape = CircleShape,
        ) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showStartTimePicker) {
    val cal = remember(displayStartMillis) { Calendar.getInstance().apply { timeInMillis = displayStartMillis } }
    val timePickerState = rememberTimePickerState(
      initialHour = cal.get(Calendar.HOUR_OF_DAY),
      initialMinute = cal.get(Calendar.MINUTE),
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
              text = "Choose when this task reminder should trigger",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      text = {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          TimePicker(state = timePickerState)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onStartMillisChange(applyHourMinuteToLocalMillis(timePickerState.hour, timePickerState.minute, displayStartMillis))
            showStartTimePicker = false
          },
          shape = CircleShape,
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showStartTimePicker = false },
          shape = CircleShape,
        ) {
          Text("Cancel")
        }
      },
    )
  }

  if (showCustomRecurrenceDialog) {
    val anchorDay = remember(displayStartMillis) { CalendarDay.fromMillis(displayStartMillis) }
    val initialCustomRule = remember(recurrenceRule, anchorDay) {
      recurrenceRule?.toCustomRecurrenceRule(anchorDay) ?: CustomRecurrenceRule.defaultForDay(anchorDay)
    }
    CustomRecurrenceModalDialog(
      initialRule = initialCustomRule,
      anchorDay = anchorDay,
      taskTitle = taskTitle,
      allowSubDailyUnits = true,
      confirmButtonTestTag = "todo_custom_recurrence_confirm",
      intervalInputTestTag = "todo_custom_recurrence_interval_input",
      onDismiss = { showCustomRecurrenceDialog = false },
      onConfirm = { customRule ->
        val todoRule = TodoRecurrenceRule.fromCustomRecurrenceRule(customRule)
        onRecurrenceRuleChange(todoRule)
        onStartMillisChange(todoRule.alignStartMillisForSchedule(displayStartMillis))
        showCustomRecurrenceDialog = false
      },
    )
  }
}

