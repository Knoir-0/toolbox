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
 * Modern swipeable task card supporting swipe right to complete, swipe left to delete,
 * click-text-to-edit, vertical drag handle, multi-selection, and collapsible subtasks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SwipeableTaskItem(
  task: TodoItem,
  historyVersion: Int = 0,
  isBeingDragged: Boolean,
  dragOffsetY: Float,
  isSelected: Boolean = false,
  isSelectionMode: Boolean = false,
  showDragHandle: Boolean = true,
  isEditingInline: Boolean,
  initialCursorOffset: Int = task.title.length,
  inlineEditRequestId: Long = 0L,
  onToggleSelection: () -> Unit = {},
  onScheduleClick: () -> Unit = {},
  onComplete: () -> Unit,
  onDelete: () -> Unit,
  onStartInlineEdit: (Int) -> Unit,
  onCancelInlineEdit: () -> Unit = {},
  onSaveInlineEdit: (String, Int) -> Unit,
  onSubtaskEditingChange: (Boolean) -> Unit = {},
  onToggleSubTask: (String) -> Unit,
  onToggleCollapseSubtasks: () -> Unit = {},
  onSaveAsTemplate: () -> Unit = {},
  onAddSubTask: (String) -> Unit,
  onDeleteSubTask: (String) -> Unit,
  onPromoteSubTask: (String) -> Unit = {},
  onUpdateSubTask: (String, String) -> Unit,
  draggedSubtaskId: String? = null,
  subtaskDragOffsetY: Float = 0f,
  onStartDragSubTask: (String, Float?) -> Unit = { _, _ -> },
  onDragSubTask: (String, Float, Float?) -> Unit = { _, _, _ -> },
  onEndDragSubTask: () -> Unit = {},
  onSubtaskHeightMeasured: (String, Float) -> Unit = { _, _ -> },
  onStartDrag: (Float?) -> Unit,
  onDrag: (Float, Float?) -> Unit,
  onEndDrag: () -> Unit,
  onItemHeightMeasured: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val flattenedForDragCheck = remember(task.subtasks) { flattenTodoSubTasks(task.subtasks) }
  val isSubtaskBeingDragged = draggedSubtaskId != null && flattenedForDragCheck.any { it.subtask.id == draggedSubtaskId }
  var isDragHandlePressed by remember { mutableStateOf(false) }
  var isSubtaskEditingInline by remember { mutableStateOf(false) }
  val isSwipeEnabled =
    !isBeingDragged &&
      !isSubtaskBeingDragged &&
      !isEditingInline &&
      !isSubtaskEditingInline &&
      !isDragHandlePressed &&
      !isSelectionMode

  val currentOnComplete by rememberUpdatedState(onComplete)
  val currentOnDelete by rememberUpdatedState(onDelete)

  val dismissState = remember(task.id, historyVersion) {
    SwipeToDismissBoxState(
      initialValue = SwipeToDismissBoxValue.Settled,
      positionalThreshold = { it * 0.35f },
    )
  }
  var hasDismissTriggered by remember(dismissState) { mutableStateOf(false) }

  LaunchedEffect(dismissState, dismissState.currentValue, isSwipeEnabled) {
    if (isSwipeEnabled && !hasDismissTriggered) {
      when (dismissState.currentValue) {
        SwipeToDismissBoxValue.StartToEnd -> {
          hasDismissTriggered = true
          currentOnComplete()
          dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
        SwipeToDismissBoxValue.EndToStart -> {
          hasDismissTriggered = true
          currentOnDelete()
          dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
        SwipeToDismissBoxValue.Settled -> {}
      }
    }
  }

  val dragScale by animateFloatAsState(
    targetValue = if (isBeingDragged) 1.03f else 1.0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "drag_scale",
  )

  SwipeToDismissBox(
    state = dismissState,
    enableDismissFromStartToEnd = isSwipeEnabled,
    enableDismissFromEndToStart = isSwipeEnabled,
    gesturesEnabled = isSwipeEnabled,
    backgroundContent = {
      val direction = dismissState.dismissDirection
      val isCompleteSwipe = direction == SwipeToDismissBoxValue.StartToEnd
      val isDeleteSwipe = direction == SwipeToDismissBoxValue.EndToStart

      val backgroundColor by animateColorAsState(
        targetValue = when {
          isCompleteSwipe -> MaterialTheme.colorScheme.primary
          isDeleteSwipe -> MaterialTheme.colorScheme.error
          else -> Color.Transparent
        },
        label = "swipe_bg",
      )

      val iconScale by animateFloatAsState(
        targetValue = if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) 1.25f else 0.85f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swipe_icon_scale",
      )

      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(RoundedCornerShape(14.dp))
          .background(backgroundColor)
          .padding(horizontal = 20.dp),
        contentAlignment = if (isCompleteSwipe) Alignment.CenterStart else Alignment.CenterEnd,
      ) {
        if (isCompleteSwipe) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.scale(iconScale),
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Complete",
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(26.dp),
            )
            Text(
              text = "Complete",
              color = MaterialTheme.colorScheme.onPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        } else if (isDeleteSwipe) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.scale(iconScale),
          ) {
            Text(
              text = "Delete",
              color = MaterialTheme.colorScheme.onError,
              fontWeight = FontWeight.Bold,
            )
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete",
              tint = MaterialTheme.colorScheme.onError,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }
    },
    content = {
      TaskCardContent(
        task = task,
        historyVersion = historyVersion,
        isBeingDragged = isBeingDragged,
        dragScale = dragScale,
        isSelected = isSelected,
        isSelectionMode = isSelectionMode,
        showDragHandle = showDragHandle,
        isEditingInline = isEditingInline,
        initialCursorOffset = initialCursorOffset,
        inlineEditRequestId = inlineEditRequestId,
        onToggleSelection = onToggleSelection,
        onScheduleClick = onScheduleClick,
        onCheckboxClick = onComplete,
        onStartInlineEdit = onStartInlineEdit,
        onCancelInlineEdit = onCancelInlineEdit,
        onSaveInlineEdit = onSaveInlineEdit,
        onSubtaskEditingChange = { active ->
          isSubtaskEditingInline = active
          onSubtaskEditingChange(active)
        },
        onToggleSubTask = onToggleSubTask,
        onToggleCollapseSubtasks = onToggleCollapseSubtasks,
        onSaveAsTemplate = onSaveAsTemplate,
        onAddSubTask = onAddSubTask,
        onDeleteSubTask = onDeleteSubTask,
        onPromoteSubTask = onPromoteSubTask,
        onUpdateSubTask = onUpdateSubTask,
        draggedSubtaskId = draggedSubtaskId,
        subtaskDragOffsetY = subtaskDragOffsetY,
        onStartDragSubTask = onStartDragSubTask,
        onDragSubTask = onDragSubTask,
        onEndDragSubTask = onEndDragSubTask,
        onSubtaskHeightMeasured = onSubtaskHeightMeasured,
        onStartDrag = onStartDrag,
        onDrag = onDrag,
        onEndDrag = onEndDrag,
        onDragHandlePressedChange = { isDragHandlePressed = it },
        onHeightMeasured = onItemHeightMeasured,
      )
    },
    modifier = modifier
      .zIndex(if (isBeingDragged) 2f else if (isSubtaskBeingDragged) 1.5f else 1f)
      .graphicsLayer {
        translationY = if (isBeingDragged) dragOffsetY else 0f
        scaleX = dragScale
        scaleY = dragScale
      }
      .testTag("todo_item_${task.id}"),
  )
}

/**
 * Task card content styled according to DESIGN_LANGUAGE.md Section 5.4 & 5.5:
 * - RoundedCornerShape(14.dp)
 * - surfaceVariant.copy(alpha = 0.45f) container color (primaryContainer.copy(alpha = 0.35f) when selected)
 * - 1.dp outlineVariant.copy(alpha = 0.5f) border (1.5.dp primary when selected or dragged)
 * - Leading Checkbox replacement in multi-selection mode.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TaskCardContent(
  task: TodoItem,
  historyVersion: Int = 0,
  isBeingDragged: Boolean,
  dragScale: Float = 1f,
  isSelected: Boolean = false,
  isSelectionMode: Boolean = false,
  showDragHandle: Boolean = true,
  showSubtaskDragHandle: Boolean = true,
  isEditingInline: Boolean,
  initialCursorOffset: Int = task.title.length,
  inlineEditRequestId: Long = 0L,
  onToggleSelection: () -> Unit = {},
  onScheduleClick: () -> Unit = {},
  onCheckboxClick: () -> Unit,
  onStartInlineEdit: (Int) -> Unit,
  onCancelInlineEdit: () -> Unit = {},
  onSaveInlineEdit: (String, Int) -> Unit,
  onSubtaskEditingChange: (Boolean) -> Unit = {},
  onToggleSubTask: (String) -> Unit,
  onToggleCollapseSubtasks: () -> Unit = {},
  onSaveAsTemplate: () -> Unit = {},
  onAddSubTask: (String) -> Unit,
  onDeleteSubTask: (String) -> Unit,
  onPromoteSubTask: (String) -> Unit = {},
  onUpdateSubTask: (String, String) -> Unit,
  draggedSubtaskId: String? = null,
  subtaskDragOffsetY: Float = 0f,
  onStartDragSubTask: (String, Float?) -> Unit = { _, _ -> },
  onDragSubTask: (String, Float, Float?) -> Unit = { _, _, _ -> },
  onEndDragSubTask: () -> Unit = {},
  onSubtaskHeightMeasured: (String, Float) -> Unit = { _, _ -> },
  onStartDrag: (Float?) -> Unit,
  onDrag: (Float, Float?) -> Unit,
  onEndDrag: () -> Unit,
  onDragHandlePressedChange: (Boolean) -> Unit = {},
  onHeightMeasured: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val checkScale = remember { Animatable(1f) }
  var newSubtaskInput by remember { mutableStateOf("") }
  var showAddSubtaskInput by remember { mutableStateOf(false) }
  var isAddSubtaskInputFocused by remember { mutableStateOf(false) }
  var editingSubtaskState by remember { mutableStateOf<InlineSubtaskEditRequest?>(null) }
  var subtaskEditRequestCounter by remember { mutableLongStateOf(0L) }
  var showContextMenu by remember { mutableStateOf(false) }
  val todoActions = LocalTodoItemActions.current
  val newSubtaskFocusRequester = remember { FocusRequester() }

  val currentTask by rememberUpdatedState(task)
  val currentHistoryVersion by rememberUpdatedState(historyVersion)
  val currentOnToggleSelection by rememberUpdatedState(onToggleSelection)
  val currentOnScheduleClick by rememberUpdatedState(onScheduleClick)
  val currentOnCheckboxClick by rememberUpdatedState(onCheckboxClick)
  val currentOnStartInlineEdit by rememberUpdatedState(onStartInlineEdit)
  val currentOnCancelInlineEdit by rememberUpdatedState(onCancelInlineEdit)
  val currentOnSaveInlineEdit by rememberUpdatedState(onSaveInlineEdit)
  val currentOnSubtaskEditingChange by rememberUpdatedState(onSubtaskEditingChange)
  val currentOnUpdateSubTask by rememberUpdatedState(onUpdateSubTask)
  val currentOnSaveAsTemplate by rememberUpdatedState(onSaveAsTemplate)
  val currentOnStartDrag by rememberUpdatedState(onStartDrag)
  val currentOnDrag by rememberUpdatedState(onDrag)
  val currentOnEndDrag by rememberUpdatedState(onEndDrag)
  val currentOnStartDragSubTask by rememberUpdatedState(onStartDragSubTask)
  val currentOnDragSubTask by rememberUpdatedState(onDragSubTask)
  val currentOnEndDragSubTask by rememberUpdatedState(onEndDragSubTask)
  val currentOnDragHandlePressedChange by rememberUpdatedState(onDragHandlePressedChange)
  val currentDragScale by rememberUpdatedState(dragScale)

  val isEditingOrAddingSubtask = editingSubtaskState != null || (showAddSubtaskInput && isAddSubtaskInputFocused)

  LaunchedEffect(isEditingOrAddingSubtask) {
    currentOnSubtaskEditingChange(isEditingOrAddingSubtask)
  }

  DisposableEffect(task.id) {
    onDispose {
      currentOnSubtaskEditingChange(false)
    }
  }

  LaunchedEffect(isBeingDragged, draggedSubtaskId, isSelectionMode) {
    if (isBeingDragged || draggedSubtaskId != null || isSelectionMode) {
      editingSubtaskState = null
      showAddSubtaskInput = false
      isAddSubtaskInputFocused = false
    }
  }

  LaunchedEffect(task.isSubtasksCollapsed) {
    if (task.isSubtasksCollapsed) {
      editingSubtaskState = null
      showAddSubtaskInput = false
      isAddSubtaskInputFocused = false
    }
  }

  LaunchedEffect(historyVersion) {
    if (editingSubtaskState != null) {
      editingSubtaskState = null
    }
  }

  LaunchedEffect(showAddSubtaskInput) {
    if (showAddSubtaskInput) {
      newSubtaskFocusRequester.requestFocus()
    }
  }

  val allFlattenedSubtasks = remember(task.subtasks) { flattenTodoSubTasks(task.subtasks) }
  val subtasksCount = allFlattenedSubtasks.size
  val completedSubtasksCount = allFlattenedSubtasks.count { it.subtask.isCompleted }
  val hasActiveSubtaskEdit = isEditingOrAddingSubtask

  Card(
    modifier = modifier
      .fillMaxWidth()
      .onGloballyPositioned { coords ->
        onHeightMeasured(coords.size.height.toFloat())
      }
      .pointerInput(task.id, isSelectionMode, isEditingInline, hasActiveSubtaskEdit) {
        if (!isSelectionMode && !isEditingInline && !hasActiveSubtaskEdit) {
          detectTapGestures(
            onDoubleTap = { currentOnSaveAsTemplate() },
          )
        }
      }
      .testTag("todo_item_card_${task.id}"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        isBeingDragged -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.background
      },
    ),
    border = when {
      isSelected || isBeingDragged -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
      else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    },
    elevation = CardDefaults.cardElevation(
      defaultElevation = if (isBeingDragged) 6.dp else 0.dp,
    ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Main Task Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Min)
          .heightIn(min = 52.dp)
          .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isSelectionMode) {
          Checkbox(
            checked = isSelected,
            onCheckedChange = { currentOnToggleSelection() },
            colors = CheckboxDefaults.colors(
              checkedColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier
              .size(36.dp)
              .testTag("todo_item_select_checkbox_${task.id}"),
          )
          Spacer(modifier = Modifier.width(8.dp))
        } else {
          if (showDragHandle) {
            var taskDragHandleCoords by remember(task.id) { mutableStateOf<LayoutCoordinates?>(null) }
            var lastTaskDownLocalOffset by remember(task.id) { mutableStateOf<Offset?>(null) }
            // Drag Handle to reorder tasks (on the left side) - Triple bar
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .onGloballyPositioned { taskDragHandleCoords = it }
                .pointerInput(task.id) {
                  awaitPointerEventScope {
                    while (true) {
                      val event = awaitPointerEvent(PointerEventPass.Initial)
                      val firstNewDown = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                      if (firstNewDown != null) {
                        lastTaskDownLocalOffset = firstNewDown.position
                      }
                      currentOnDragHandlePressedChange(event.changes.any { it.pressed })
                    }
                  }
                }
                .pointerInput(task.id) {
                  var draggingThis = false
                  try {
                    detectDragGestures(
                      onDragStart = { startOffset ->
                        draggingThis = true
                        val initialLocalOffset = lastTaskDownLocalOffset ?: startOffset
                        val startRootY = taskDragHandleCoords
                          ?.takeIf { it.isAttached }
                          ?.localToRoot(initialLocalOffset)
                          ?.y
                        currentOnStartDrag(startRootY)
                      },
                      onDrag = { change, dragAmount ->
                        change.consume()
                        val pointerRootY = taskDragHandleCoords
                          ?.takeIf { it.isAttached }
                          ?.localToRoot(change.position)
                          ?.y
                        currentOnDrag(dragAmount.y * currentDragScale, pointerRootY)
                      },
                      onDragEnd = {
                        draggingThis = false
                        lastTaskDownLocalOffset = null
                        currentOnDragHandlePressedChange(false)
                        currentOnEndDrag()
                      },
                      onDragCancel = {
                        draggingThis = false
                        lastTaskDownLocalOffset = null
                        currentOnDragHandlePressedChange(false)
                        currentOnEndDrag()
                      },
                    )
                  } finally {
                    if (draggingThis) {
                      lastTaskDownLocalOffset = null
                      currentOnDragHandlePressedChange(false)
                      currentOnEndDrag()
                    }
                  }
                }
                .testTag("todo_item_drag_${task.id}"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Drag to reorder",
                tint = if (isBeingDragged) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                },
                modifier = Modifier.size(20.dp),
              )
            }

            Spacer(modifier = Modifier.width(4.dp))
          }

          // Checkbox to complete task
          Box(
            modifier = Modifier
              .size(32.dp)
              .scale(checkScale.value)
              .clip(CircleShape)
              .clickable {
                currentOnCheckboxClick()
              }
              .testTag("todo_item_checkbox_${task.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.RadioButtonUnchecked,
              contentDescription = "Complete task",
              tint = MaterialTheme.colorScheme.outline,
              modifier = Modifier.size(24.dp),
            )
          }

          Spacer(modifier = Modifier.width(10.dp))
        }

        // Title or Inline Editor (blends seamlessly into background, cursor placed where user taps)
        var titleContainerCoords by remember(task.id) { mutableStateOf<LayoutCoordinates?>(null) }
        var titleTextCoords by remember(task.id) { mutableStateOf<LayoutCoordinates?>(null) }
        var titleTextLayoutResult by remember(task.id) { mutableStateOf<TextLayoutResult?>(null) }
        val titleTextStyle = LocalTextStyle.current.merge(MaterialTheme.typography.bodyLarge).copy(
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = 52.dp)
            .onGloballyPositioned { titleContainerCoords = it }
            .then(
              if (!isEditingInline || isSelectionMode) {
                Modifier
                  .pointerInput(task.id, isSelectionMode) {
                    detectTapGestures(
                      onTap = { tapOffset ->
                        if (isSelectionMode) {
                          currentOnToggleSelection()
                        } else {
                          editingSubtaskState = null
                          val cursorOffset = resolveTappedCursorOffset(
                            text = currentTask.title,
                            textLayoutResult = titleTextLayoutResult,
                            tapOffsetInContainer = tapOffset,
                            containerCoords = titleContainerCoords,
                            textCoords = titleTextCoords,
                          )
                          currentOnStartInlineEdit(cursorOffset)
                        }
                      },
                      onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnToggleSelection()
                      },
                    )
                  }
                  .semantics {
                    onClick {
                      if (isSelectionMode) {
                        currentOnToggleSelection()
                      } else {
                        editingSubtaskState = null
                        currentOnStartInlineEdit(currentTask.title.length)
                      }
                      true
                    }
                  }
                  .testTag("todo_item_title_${task.id}")
              } else {
                Modifier
              }
            )
            .padding(vertical = 10.dp, horizontal = 4.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
          if (isEditingInline && !isSelectionMode) {
            val keyboardController = LocalSoftwareKeyboardController.current
            val focusRequester = remember { FocusRequester() }
            val startedHistoryVer = remember(task.id, inlineEditRequestId) { currentHistoryVersion }
            var hasBeenFocused by remember(task.id, inlineEditRequestId) { mutableStateOf(false) }
            var hasCommitted by remember(task.id, inlineEditRequestId) { mutableStateOf(false) }
            var textFieldValue by remember(task.id, task.title) {
              val clamped = initialCursorOffset.coerceIn(0, task.title.length)
              mutableStateOf(
                TextFieldValue(
                  text = task.title,
                  selection = TextRange(clamped),
                ),
              )
            }
            val latestDraftTitle by rememberUpdatedState(textFieldValue.text)

            fun commitTaskInlineEdit(textToSave: String = textFieldValue.text) {
              if (!hasCommitted) {
                hasCommitted = true
                currentOnSaveInlineEdit(textToSave, startedHistoryVer)
              }
            }

            DisposableEffect(task.id, inlineEditRequestId) {
              onDispose {
                if (hasBeenFocused && !hasCommitted) {
                  hasCommitted = true
                  currentOnSaveInlineEdit(latestDraftTitle, startedHistoryVer)
                }
              }
            }

            LaunchedEffect(task.id, inlineEditRequestId) {
              val clamped = initialCursorOffset.coerceIn(0, textFieldValue.text.length)
              if (textFieldValue.selection != TextRange(clamped)) {
                textFieldValue = textFieldValue.copy(selection = TextRange(clamped))
              }
              runCatching { focusRequester.requestFocus() }
              keyboardController?.show()
            }

            BasicTextField(
              value = textFieldValue,
              onValueChange = { updated ->
                val (outcome, processed) = evaluateSingleParagraphEdit(textFieldValue.text, updated)
                when (outcome) {
                  SingleParagraphInputOutcome.SUBMIT -> commitTaskInlineEdit(textFieldValue.text)
                  SingleParagraphInputOutcome.SANITIZED -> textFieldValue = processed
                  SingleParagraphInputOutcome.NONE -> textFieldValue = updated
                }
              },
              textStyle = titleTextStyle,
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(
                onDone = {
                  commitTaskInlineEdit(textFieldValue.text)
                },
              ),
              modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { keyEvent ->
                  if (
                    keyEvent.type == KeyEventType.KeyDown &&
                    (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                  ) {
                    commitTaskInlineEdit(textFieldValue.text)
                    true
                  } else {
                    false
                  }
                }
                .onFocusChanged { focusState ->
                  if (focusState.isFocused) {
                    hasBeenFocused = true
                  } else if (hasBeenFocused) {
                    commitTaskInlineEdit(textFieldValue.text)
                  }
                }
                .testTag("todo_edit_title"),
            )
          } else {
            Text(
              text = task.title,
              style = titleTextStyle,
              onTextLayout = { titleTextLayoutResult = it },
              modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { titleTextCoords = it },
            )
          }

          if (task.notes.isNotBlank()) {
            Text(
              text = task.notes,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("todo_item_notes_${task.id}"),
            )
          }

          if (task.scheduledAtMillis != null) {
            val isDue = task.isDue()
            val formattedSchedule = TodoListEngine.formatScheduleLabel(
              scheduledAtMillis = task.scheduledAtMillis,
              scheduledEndMillis = task.scheduledEndMillis,
            )
            val recurrenceSuffix = task.recurrenceRule?.let { " • ${it.formatShortLabel()}" } ?: ""
            Surface(
              color = if (isDue) {
                MaterialTheme.colorScheme.tertiaryContainer
              } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
              },
              shape = CircleShape,
              modifier = Modifier
                .clip(CircleShape)
                .clickable(enabled = !isSelectionMode) { currentOnScheduleClick() }
                .testTag("todo_item_schedule_label_${task.id}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = when {
                    isDue -> Icons.Default.NotificationsActive
                    task.isRecurring -> Icons.Default.Repeat
                    else -> Icons.Default.Schedule
                  },
                  contentDescription = null,
                  tint = if (isDue) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  },
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = if (isDue) {
                    "Scheduled (Due) • $formattedSchedule$recurrenceSuffix"
                  } else {
                    "Scheduled • $formattedSchedule$recurrenceSuffix"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isDue) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                  } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Subtasks progress counter, Add subtask (+) button & MoreVert (...) menu
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (subtasksCount > 0) {
            val caretRotation by animateFloatAsState(
              targetValue = if (task.isSubtasksCollapsed) 0f else 180f,
              animationSpec = tween(durationMillis = 250),
              label = "caret_rotation_${task.id}",
            )

            Box(
              modifier = Modifier
                .clip(CircleShape)
                .clickable(enabled = !isSelectionMode) {
                  if (!task.isSubtasksCollapsed) {
                    showAddSubtaskInput = false
                    editingSubtaskState = null
                  }
                  onToggleCollapseSubtasks()
                }
                .background(
                  if (completedSubtasksCount == subtasksCount) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else {
                    MaterialTheme.colorScheme.secondaryContainer
                  },
                  CircleShape,
                )
                .padding(horizontal = 7.dp, vertical = 3.dp)
                .testTag("todo_subtask_indicator_${task.id}"),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "$completedSubtasksCount/$subtasksCount",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (completedSubtasksCount == subtasksCount) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  },
                )
                Icon(
                  imageVector = Icons.Default.KeyboardArrowDown,
                  contentDescription = if (task.isSubtasksCollapsed) "Expand subtasks" else "Collapse subtasks",
                  tint = if (completedSubtasksCount == subtasksCount) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  },
                  modifier = Modifier
                    .size(15.dp)
                    .rotate(caretRotation),
                )
              }
            }
          }

          if (!isSelectionMode) {
            IconButton(
              onClick = {
                if (task.isSubtasksCollapsed) {
                  onToggleCollapseSubtasks()
                  showAddSubtaskInput = true
                } else {
                  showAddSubtaskInput = !showAddSubtaskInput
                }
              },
              modifier = Modifier
                .size(32.dp)
                .testTag("todo_add_subtask_toggle_${task.id}"),
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add subtask",
                tint = if (showAddSubtaskInput) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                },
                modifier = Modifier.size(20.dp),
              )
            }

            Box {
              IconButton(
                onClick = { showContextMenu = true },
                modifier = Modifier
                  .size(32.dp)
                  .testTag("todo_task_more_${task.id}"),
              ) {
                Icon(
                  imageVector = Icons.Default.MoreVert,
                  contentDescription = "More options for ${task.title}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                  modifier = Modifier.size(18.dp),
                )
              }

              DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false },
                modifier = Modifier.testTag("todo_task_menu_${task.id}"),
              ) {
                DropdownMenuItem(
                  text = { Text(if (task.isScheduled) "Reschedule" else "Schedule") },
                  leadingIcon = {
                    Icon(
                      imageVector = if (task.isScheduled) Icons.Default.Update else Icons.Default.Schedule,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  },
                  onClick = {
                    showContextMenu = false
                    currentOnScheduleClick()
                  },
                  modifier = Modifier.testTag("todo_menu_schedule_${task.id}"),
                )
                if (task.isScheduled) {
                  DropdownMenuItem(
                    text = { Text("Unschedule") },
                    leadingIcon = { Icon(Icons.Default.EventBusy, contentDescription = null) },
                    onClick = {
                      showContextMenu = false
                      todoActions.onUnscheduleTask(task)
                    },
                  )
                }
                DropdownMenuItem(
                  text = { Text("Complete Task") },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  },
                  onClick = {
                    showContextMenu = false
                    currentOnCheckboxClick()
                  },
                  modifier = Modifier.testTag("todo_menu_complete_${task.id}"),
                )
                HorizontalDivider()
                DropdownMenuItem(
                  text = { Text("Save as Template") },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Default.BookmarkAdd,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  },
                  onClick = {
                    showContextMenu = false
                    onSaveAsTemplate()
                  },
                  modifier = Modifier.testTag("todo_menu_save_template_${task.id}"),
                )
                DropdownMenuItem(
                  text = { Text("Copy") },
                  leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                  onClick = {
                    showContextMenu = false
                    todoActions.onCopyTask(task)
                  },
                )
                DropdownMenuItem(
                  text = { Text("Share") },
                  leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                  onClick = {
                    showContextMenu = false
                    todoActions.onShareTask(task)
                  },
                )
                HorizontalDivider()
                DropdownMenuItem(
                  text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Default.Delete,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  },
                  onClick = {
                    showContextMenu = false
                    todoActions.onDeleteTask(task)
                  },
                )
              }
            }
          }
        }
      }

      // Subtasks Section (hidden when collapsed)
      AnimatedVisibility(
        visible = !task.isSubtasksCollapsed && (task.subtasks.isNotEmpty() || showAddSubtaskInput),
        enter = fadeIn(animationSpec = tween(250)) +
          slideInVertically(animationSpec = tween(250), initialOffsetY = { -it / 3 }) +
          expandVertically(animationSpec = tween(250)),
        exit = fadeOut(animationSpec = tween(200)) +
          slideOutVertically(animationSpec = tween(200), targetOffsetY = { -it / 3 }) +
          shrinkVertically(animationSpec = tween(200)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (showDragHandle) 18.dp else 12.dp, end = 14.dp, bottom = 10.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          // Subtask items (including nested subtasks indented by depth)
          val flattenedSubtasks = remember(task.subtasks) { flattenTodoSubTasks(task.subtasks) }
          flattenedSubtasks.forEach { (subtask, depth) ->
            key(subtask.id) {
              val isSubtaskBeingDragged = draggedSubtaskId == subtask.id
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = (depth * 18).dp)
                  .height(IntrinsicSize.Min)
                  .heightIn(min = 40.dp)
                  .zIndex(if (isSubtaskBeingDragged) 2f else 0f)
                  .graphicsLayer {
                    translationY = if (isSubtaskBeingDragged) subtaskDragOffsetY else 0f
                  }
                  .onGloballyPositioned { coords ->
                    val height = coords.size.height.toFloat()
                    if (height > 0f) {
                      onSubtaskHeightMeasured(subtask.id, height)
                    }
                  }
                  .clip(RoundedCornerShape(8.dp))
                  .background(
                    if (isSubtaskBeingDragged) {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                      Color.Transparent
                    },
                  ),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (showSubtaskDragHandle && !isSelectionMode) {
                  var subtaskDragHandleCoords by remember(subtask.id) { mutableStateOf<LayoutCoordinates?>(null) }
                  var lastSubtaskDownLocalOffset by remember(subtask.id) { mutableStateOf<Offset?>(null) }
                  // Smaller drag handle with double bar
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .clip(CircleShape)
                      .onGloballyPositioned { subtaskDragHandleCoords = it }
                      .pointerInput(subtask.id) {
                        awaitPointerEventScope {
                          while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val firstNewDown = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                            if (firstNewDown != null) {
                              lastSubtaskDownLocalOffset = firstNewDown.position
                            }
                            currentOnDragHandlePressedChange(event.changes.any { it.pressed })
                          }
                        }
                      }
                      .pointerInput(subtask.id) {
                        var draggingThisSubtask = false
                        try {
                          detectDragGestures(
                            onDragStart = { startOffset ->
                              draggingThisSubtask = true
                              val initialLocalOffset = lastSubtaskDownLocalOffset ?: startOffset
                              val startRootY = subtaskDragHandleCoords
                                ?.takeIf { it.isAttached }
                                ?.localToRoot(initialLocalOffset)
                                ?.y
                              currentOnStartDragSubTask(subtask.id, startRootY)
                            },
                            onDrag = { change, dragAmount ->
                              change.consume()
                              val pointerRootY = subtaskDragHandleCoords
                                ?.takeIf { it.isAttached }
                                ?.localToRoot(change.position)
                                ?.y
                              currentOnDragSubTask(subtask.id, dragAmount.y * currentDragScale, pointerRootY)
                            },
                            onDragEnd = {
                              draggingThisSubtask = false
                              lastSubtaskDownLocalOffset = null
                              currentOnDragHandlePressedChange(false)
                              currentOnEndDragSubTask()
                            },
                            onDragCancel = {
                              draggingThisSubtask = false
                              lastSubtaskDownLocalOffset = null
                              currentOnDragHandlePressedChange(false)
                              currentOnEndDragSubTask()
                            },
                          )
                        } finally {
                          if (draggingThisSubtask) {
                            lastSubtaskDownLocalOffset = null
                            currentOnDragHandlePressedChange(false)
                            currentOnEndDragSubTask()
                          }
                        }
                      }
                      .testTag("todo_subtask_drag_${subtask.id}"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Default.DragHandle,
                      contentDescription = "Drag to reorder subtask",
                      tint = if (isSubtaskBeingDragged) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                      },
                      modifier = Modifier.size(16.dp),
                    )
                  }

                  Spacer(modifier = Modifier.width(2.dp))
                }

                // Subtask checkbox
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isSelectionMode) { onToggleSubTask(subtask.id) }
                    .testTag("todo_subtask_checkbox_${subtask.id}"),
                  contentAlignment = Alignment.Center,
                ) {
                  if (subtask.isCompleted) {
                    Icon(
                      imageVector = Icons.Default.CheckCircle,
                      contentDescription = "Complete subtask",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Default.RadioButtonUnchecked,
                      contentDescription = "Incomplete subtask",
                      tint = MaterialTheme.colorScheme.outline,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Subtask Title or Inline Editor (cursor placed where user taps, no touch area callout)
                val currentSubtask by rememberUpdatedState(subtask)
                val activeSubtaskEdit = editingSubtaskState?.takeIf { it.subtaskId == subtask.id }
                val isEditingSubtask = activeSubtaskEdit != null && !isSelectionMode
                var subtaskContainerCoords by remember(subtask.id) { mutableStateOf<LayoutCoordinates?>(null) }
                var subtaskTextCoords by remember(subtask.id) { mutableStateOf<LayoutCoordinates?>(null) }
                var subtaskTextLayoutResult by remember(subtask.id) { mutableStateOf<TextLayoutResult?>(null) }
                val subtaskDisplayTextStyle = LocalTextStyle.current.merge(MaterialTheme.typography.bodyMedium).copy(
                  color = if (subtask.isCompleted) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                  } else {
                    MaterialTheme.colorScheme.onSurface
                  },
                  textDecoration = if (subtask.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                )

                Box(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 40.dp)
                    .onGloballyPositioned { subtaskContainerCoords = it }
                    .then(
                      if (!isEditingSubtask) {
                        Modifier
                          .pointerInput(subtask.id, isSelectionMode) {
                            if (!isSelectionMode) {
                              detectTapGestures(
                                onTap = { tapOffset ->
                                  currentOnCancelInlineEdit()
                                  val cursorOffset = resolveTappedCursorOffset(
                                    text = currentSubtask.title,
                                    textLayoutResult = subtaskTextLayoutResult,
                                    tapOffsetInContainer = tapOffset,
                                    containerCoords = subtaskContainerCoords,
                                    textCoords = subtaskTextCoords,
                                  )
                                  subtaskEditRequestCounter += 1L
                                  editingSubtaskState = InlineSubtaskEditRequest(
                                    subtaskId = currentSubtask.id,
                                    cursorOffset = cursorOffset,
                                    requestId = subtaskEditRequestCounter,
                                  )
                                },
                              )
                            }
                          }
                          .semantics {
                            if (!isSelectionMode) {
                              onClick {
                                currentOnCancelInlineEdit()
                                subtaskEditRequestCounter += 1L
                                editingSubtaskState = InlineSubtaskEditRequest(
                                  subtaskId = currentSubtask.id,
                                  cursorOffset = currentSubtask.title.length,
                                  requestId = subtaskEditRequestCounter,
                                )
                                true
                              }
                            }
                          }
                          .testTag("todo_subtask_title_${subtask.id}")
                      } else {
                        Modifier
                      }
                    )
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                  contentAlignment = Alignment.CenterStart,
                ) {
                  if (isEditingSubtask) {
                    val subtaskRequestId = activeSubtaskEdit.requestId
                    val subtaskInitialCursor = activeSubtaskEdit.cursorOffset
                    val subtaskKeyboardController = LocalSoftwareKeyboardController.current
                    val subtaskFocusRequester = remember { FocusRequester() }
                    val subtaskStartedHistoryVer = remember(subtask.id, subtaskRequestId) { currentHistoryVersion }
                    var subtaskHasBeenFocused by remember(subtask.id, subtaskRequestId) { mutableStateOf(false) }
                    var subtaskHasCommitted by remember(subtask.id, subtaskRequestId) { mutableStateOf(false) }
                    var subtaskTextFieldValue by remember(subtask.id, subtask.title) {
                      val clamped = subtaskInitialCursor.coerceIn(0, subtask.title.length)
                      mutableStateOf(
                        TextFieldValue(
                          text = subtask.title,
                          selection = TextRange(clamped),
                        ),
                      )
                    }
                    val latestSubtaskDraft by rememberUpdatedState(subtaskTextFieldValue.text)

                    fun commitSubtaskInlineEdit(textToSave: String = subtaskTextFieldValue.text) {
                      if (!subtaskHasCommitted) {
                        subtaskHasCommitted = true
                        if (subtaskStartedHistoryVer == currentHistoryVersion) {
                          val trimmed = textToSave.trim()
                          if (trimmed.isNotEmpty() && trimmed != currentSubtask.title) {
                            currentOnUpdateSubTask(currentSubtask.id, trimmed)
                          }
                        }
                        if (editingSubtaskState?.subtaskId == currentSubtask.id) {
                          editingSubtaskState = null
                        }
                      }
                    }

                    DisposableEffect(subtask.id, subtaskRequestId) {
                      onDispose {
                        if (subtaskHasBeenFocused && !subtaskHasCommitted) {
                          subtaskHasCommitted = true
                          if (subtaskStartedHistoryVer == currentHistoryVersion) {
                            val trimmed = latestSubtaskDraft.trim()
                            if (trimmed.isNotEmpty() && trimmed != currentSubtask.title) {
                              currentOnUpdateSubTask(currentSubtask.id, trimmed)
                            }
                          }
                          if (editingSubtaskState?.subtaskId == currentSubtask.id) {
                            editingSubtaskState = null
                          }
                        }
                      }
                    }

                    LaunchedEffect(subtask.id, subtaskRequestId) {
                      val clamped = subtaskInitialCursor.coerceIn(0, subtaskTextFieldValue.text.length)
                      if (subtaskTextFieldValue.selection != TextRange(clamped)) {
                        subtaskTextFieldValue = subtaskTextFieldValue.copy(selection = TextRange(clamped))
                      }
                      runCatching { subtaskFocusRequester.requestFocus() }
                      subtaskKeyboardController?.show()
                    }

                    BasicTextField(
                      value = subtaskTextFieldValue,
                      onValueChange = { updated ->
                        val (outcome, processed) = evaluateSingleParagraphEdit(subtaskTextFieldValue.text, updated)
                        when (outcome) {
                          SingleParagraphInputOutcome.SUBMIT -> commitSubtaskInlineEdit(subtaskTextFieldValue.text)
                          SingleParagraphInputOutcome.SANITIZED -> subtaskTextFieldValue = processed
                          SingleParagraphInputOutcome.NONE -> subtaskTextFieldValue = updated
                        }
                      },
                      textStyle = subtaskDisplayTextStyle.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                      ),
                      cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                      keyboardActions = KeyboardActions(
                        onDone = {
                          commitSubtaskInlineEdit(subtaskTextFieldValue.text)
                        },
                      ),
                      modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(subtaskFocusRequester)
                        .onPreviewKeyEvent { keyEvent ->
                          if (
                            keyEvent.type == KeyEventType.KeyDown &&
                            (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                          ) {
                            commitSubtaskInlineEdit(subtaskTextFieldValue.text)
                            true
                          } else {
                            false
                          }
                        }
                        .onFocusChanged { focusState ->
                          if (focusState.isFocused) {
                            subtaskHasBeenFocused = true
                          } else if (subtaskHasBeenFocused) {
                            commitSubtaskInlineEdit(subtaskTextFieldValue.text)
                          }
                        }
                        .testTag("todo_subtask_edit_${subtask.id}"),
                    )
                  } else {
                    Text(
                      text = subtask.title,
                      style = subtaskDisplayTextStyle,
                      onTextLayout = { subtaskTextLayoutResult = it },
                      modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { subtaskTextCoords = it },
                    )
                  }
                }

                if (!isSelectionMode) {
                  IconButton(
                    onClick = { onPromoteSubTask(subtask.id) },
                    modifier = Modifier
                      .size(32.dp)
                      .testTag("todo_subtask_promote_${subtask.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.CallMade,
                      contentDescription = "Move subtask to main task list",
                      tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                      modifier = Modifier.size(15.dp),
                    )
                  }

                  IconButton(
                    onClick = { onDeleteSubTask(subtask.id) },
                    modifier = Modifier
                      .size(32.dp)
                      .testTag("todo_subtask_delete_${subtask.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Clear,
                      contentDescription = "Delete subtask",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                      modifier = Modifier.size(15.dp),
                    )
                  }
                }
              }
            }
          }

          // Subtask input (shown when user presses + button, automatically focused)
          AnimatedVisibility(
            visible = showAddSubtaskInput && !isSelectionMode,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = 40.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (showSubtaskDragHandle) {
                Spacer(modifier = Modifier.width(38.dp))
              }

              val hexagonEnabled = currentHexagonIconButtons()
              Surface(
                shape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                border = BorderStroke(
                  width = 1.dp,
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("todo_subtask_input_card_${task.id}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(26.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primaryContainer)
                      .clickable {
                        if (newSubtaskInput.trim().isNotEmpty()) {
                          onAddSubTask(newSubtaskInput)
                          newSubtaskInput = ""
                        } else {
                          newSubtaskFocusRequester.requestFocus()
                        }
                      },
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Default.Add,
                      contentDescription = "Add subtask",
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.size(16.dp),
                    )
                  }

                  BasicTextField(
                    value = newSubtaskInput,
                    onValueChange = { newSubtaskInput = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = FontWeight.Medium,
                      color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                      onDone = {
                        if (newSubtaskInput.trim().isNotEmpty()) {
                          onAddSubTask(newSubtaskInput)
                          newSubtaskInput = ""
                        }
                      },
                    ),
                    decorationBox = { innerTextField ->
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                      ) {
                        if (newSubtaskInput.isEmpty()) {
                          Text(
                            text = "Add a subtask...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        innerTextField()
                      }
                    },
                    modifier = Modifier
                      .weight(1f)
                      .focusRequester(newSubtaskFocusRequester)
                      .onFocusChanged { focusState ->
                        isAddSubtaskInputFocused = focusState.isFocused
                      }
                      .testTag("todo_subtask_input_${task.id}"),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

