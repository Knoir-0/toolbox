package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import dev.knoir.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NewLabel
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import dev.knoir.toolbox.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Full-screen single note view for viewing and editing an existing note when tapped on the board,
 * containing all of the content of the old add a note panel.
 */
@Composable
internal fun SingleNoteView(
  initialNote: NoteItem,
  availableLabels: List<String>,
  imeBottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
  onAutoSave: (NoteItem, List<String>) -> Unit = { _, _ -> },
  onSaveAndDismiss: (NoteItem, List<String>) -> Unit,
  onMoveToTrash: (String) -> Unit,
  onDeletePermanently: (String) -> Unit,
  onRestoreFromTrash: (String) -> Unit,
) {
  var historyState by remember(initialNote.id) {
    mutableStateOf(NoteEditorHistoryState(current = initialNote))
  }
  var isChecklistDragActive by remember(initialNote.id) { mutableStateOf(false) }
  val draft = historyState.current
  val canUndo = historyState.canUndo
  val canRedo = historyState.canRedo
  var newlyCreatedLabels by remember(initialNote.id) { mutableStateOf(listOf<String>()) }
  var newChecklistItemText by remember(initialNote.id) { mutableStateOf("") }
  var isChecklistInputFocused by remember(initialNote.id) { mutableStateOf(false) }
  var focusContentAtEndAction by remember(initialNote.id) { mutableStateOf<(() -> Unit)?>(null) }
  var isColorSelectorOpen by remember(initialNote.id) { mutableStateOf(false) }
  var isLabelControlsOpen by remember(initialNote.id) { mutableStateOf(false) }
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val editorCoroutineScope = rememberCoroutineScope()
  val checklistInputFocusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  val currentDraft by rememberUpdatedState(draft)
  val currentNewlyCreatedLabels by rememberUpdatedState(newlyCreatedLabels)
  val currentOnAutoSave by rememberUpdatedState(onAutoSave)

  val hasCheckedItems = draft.isChecklist && draft.checkedItems.isNotEmpty()
  var checkedSheetTargetExpanded by rememberSaveable(initialNote.id) { mutableStateOf(false) }
  val checkedSheetExpandAnimatable = remember(initialNote.id) {
    Animatable(if (checkedSheetTargetExpanded) 1f else 0f)
  }
  val checkedSheetFraction = checkedSheetExpandAnimatable.value.coerceIn(0f, 1f)
  val isCheckedSheetExpanded = checkedSheetTargetExpanded || checkedSheetFraction > 0.5f

  fun animateCheckedSheetTo(expanded: Boolean) {
    if (checkedSheetTargetExpanded != expanded) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    if (expanded) {
      isColorSelectorOpen = false
      isLabelControlsOpen = false
      focusManager.clearFocus()
    }
    checkedSheetTargetExpanded = expanded
    editorCoroutineScope.launch {
      checkedSheetExpandAnimatable.animateTo(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  fun toggleCheckedSheet() {
    animateCheckedSheetTo(!checkedSheetTargetExpanded)
  }

  LaunchedEffect(hasCheckedItems) {
    if (!hasCheckedItems && (checkedSheetTargetExpanded || checkedSheetExpandAnimatable.value > 0f)) {
      checkedSheetTargetExpanded = false
      checkedSheetExpandAnimatable.snapTo(0f)
    }
  }

  fun updateDraft(nextDraft: NoteItem) {
    historyState = NotesEngine.recordEditorChange(
      state = historyState,
      nextDraft = nextDraft,
      isChecklistDragActive = isChecklistDragActive,
    )
  }

  fun undoDraft() {
    if (!historyState.canUndo) return
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    historyState = NotesEngine.undoEditorChange(historyState)
  }

  fun redoDraft() {
    if (!historyState.canRedo) return
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    historyState = NotesEngine.redoEditorChange(historyState)
  }
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, initialNote.id) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        currentOnAutoSave(currentDraft, currentNewlyCreatedLabels)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }
  val handleEmptySpaceTap: () -> Unit = {
    if (draft.isChecklist) {
      if (!draft.isTrashed) {
        runCatching { checklistInputFocusRequester.requestFocus() }
        keyboardController?.show()
      }
    } else {
      focusContentAtEndAction?.invoke()
    }
  }

  BackHandler {
    if (isCheckedSheetExpanded) {
      focusManager.clearFocus()
      animateCheckedSheetTo(false)
    } else {
      onSaveAndDismiss(draft, newlyCreatedLabels)
    }
  }

  val backgroundColor = resolveNoteCardColor(draft.color, isElevatedSurface = false)
  val topBarColor = resolveNoteCardColor(draft.color, isElevatedSurface = true)
  val density = LocalDensity.current
  val defaultCheckedDragRangePx = with(density) { 280.dp.toPx() }
  val collapsedCheckedHandleBottomPaddingPx = with(density) { 4.dp.toPx() }
  var maxEditorZoneHeightPx by remember(initialNote.id) { mutableFloatStateOf(0f) }
  var settledCheckedSheetHeightPx by remember(initialNote.id) { mutableIntStateOf(0) }
  val checkedSheetDragRangePx = when {
    maxEditorZoneHeightPx > 80f -> maxEditorZoneHeightPx + collapsedCheckedHandleBottomPaddingPx
    settledCheckedSheetHeightPx > 80 -> settledCheckedSheetHeightPx.toFloat()
    else -> defaultCheckedDragRangePx
  }
  val currentCheckedSheetDragRangePx by rememberUpdatedState(checkedSheetDragRangePx)
  val targetCheckedSheetHeightPx = when {
    settledCheckedSheetHeightPx > 0 -> settledCheckedSheetHeightPx
    maxEditorZoneHeightPx > 0f -> (maxEditorZoneHeightPx + collapsedCheckedHandleBottomPaddingPx).roundToInt()
    else -> 0
  }
  val targetEditorZoneHeightPx = maxEditorZoneHeightPx.roundToInt()
  var singleNoteCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
  var editorViewportCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
  var editorBottomChromeInsetPx by remember { mutableIntStateOf(0) }

  fun syncEditorBottomChromeInset() {
    val outer = singleNoteCoordinates?.takeIf { it.isAttached } ?: return
    val viewport = editorViewportCoordinates?.takeIf { it.isAttached } ?: return
    val outerBottom = outer.positionInRoot().y + outer.size.height
    val viewportBottom = viewport.positionInRoot().y + viewport.size.height
    editorBottomChromeInsetPx = (outerBottom - viewportBottom).roundToInt().coerceAtLeast(0)
  }

  val effectiveImeBottomPadding = (
    imeBottomPadding - with(density) { editorBottomChromeInsetPx.toDp() }
  ).coerceAtLeast(0.dp)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(backgroundColor)
      .onGloballyPositioned {
        singleNoteCoordinates = it
        syncEditorBottomChromeInset()
      }
      .testTag("single_note_view"),
  ) {
    ToolboxTopBar(
      title = "",
      subtext = null,
      icon = Icons.AutoMirrored.Filled.StickyNote2,
      containerColor = topBarColor,
      onNavigateBack = { onSaveAndDismiss(draft, newlyCreatedLabels) },
      backContentDescription = "Back to notes",
      backButtonTestTag = "single_note_back_button",
      actions = {
        if (draft.isTrashed) {
          IconButton(
            onClick = { onRestoreFromTrash(draft.id) },
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_restore_button"),
          ) {
            Icon(
              imageVector = Icons.Default.RestoreFromTrash,
              contentDescription = "Restore note",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = { onDeletePermanently(draft.id) },
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_delete_forever_button"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteForever,
              contentDescription = "Delete forever",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
          }
        } else {
          IconButton(
            onClick = { undoDraft() },
            enabled = canUndo,
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_undo_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = "Undo",
              tint = if (canUndo) {
                MaterialTheme.colorScheme.onSurfaceVariant
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = { redoDraft() },
            enabled = canRedo,
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_redo_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Redo,
              contentDescription = "Redo",
              tint = if (canRedo) {
                MaterialTheme.colorScheme.onSurfaceVariant
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = {
              val newPinned = !draft.isPinned
              updateDraft(
                draft.copy(
                  isPinned = newPinned,
                  isArchived = if (newPinned) false else draft.isArchived,
                ),
              )
            },
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_pin_button"),
          ) {
            Icon(
              imageVector = if (draft.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
              contentDescription = if (draft.isPinned) "Unpin note" else "Pin note",
              tint = if (draft.isPinned) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = { updateDraft(NotesEngine.toggleChecklistMode(draft)) },
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_checklist_toggle"),
          ) {
            Icon(
              imageVector = Icons.Default.CheckBox,
              contentDescription = if (draft.isChecklist) {
                "Hide checkboxes"
              } else {
                "Show checkboxes"
              },
              tint = if (draft.isChecklist) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = {
              val newArchived = !draft.isArchived
              updateDraft(
                draft.copy(
                  isArchived = newArchived,
                  isPinned = if (newArchived) false else draft.isPinned,
                ),
              )
            },
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_archive_button"),
          ) {
            Icon(
              imageVector = if (draft.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
              contentDescription = if (draft.isArchived) "Unarchive" else "Archive",
              tint = if (draft.isArchived) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = { onMoveToTrash(draft.id) },
            modifier = Modifier
              .size(36.dp)
              .testTag("editor_delete_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Move to trash",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      },
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    val editorScrollState = rememberScrollState()
    var floatingChecklistBarCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val currentHandleEmptySpaceTap by rememberUpdatedState(handleEmptySpaceTap)
    var editorContentCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val showFloatingChecklistInput = draft.isChecklist && !draft.isTrashed
    LaunchedEffect(showFloatingChecklistInput) {
      if (!showFloatingChecklistInput) {
        isChecklistInputFocused = false
      }
    }
    val floatingChecklistBottomClearance = if (showFloatingChecklistInput) 88.dp else 0.dp
    val checklistInputImeBottomPadding = if (isChecklistInputFocused) effectiveImeBottomPadding else 0.dp
    val effectiveCheckedFraction = if (hasCheckedItems) checkedSheetFraction else 0f
    val showEditorZone = effectiveCheckedFraction < 0.999f
    val showCheckedSheet = hasCheckedItems && effectiveCheckedFraction > 0.001f
    val editorZoneWeight = (1f - effectiveCheckedFraction).coerceAtLeast(0.0001f)
    val checkedSheetWeight = effectiveCheckedFraction.coerceAtLeast(0.0001f)
    val hideCheckedHandleWhileImeOpen = effectiveImeBottomPadding > 0.dp && !isCheckedSheetExpanded

    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .onGloballyPositioned {
          editorViewportCoordinates = it
          syncEditorBottomChromeInset()
        },
    ) {
      // Upper Flexible Zone: Note/Checklist Editor + Floating List Item Input
      if (showEditorZone) {
        val editorVisibilityFraction = (1f - effectiveCheckedFraction).coerceIn(0f, 1f)
        Box(
          modifier = Modifier
            .weight(editorZoneWeight)
            .fillMaxWidth()
            .onSizeChanged { size ->
              if (effectiveCheckedFraction <= 0.001f && size.height > 0) {
                maxEditorZoneHeightPx = size.height.toFloat()
              }
            }
            .clipToBounds()
            .graphicsLayer {
              alpha = (1f - effectiveCheckedFraction * 1.15f).coerceIn(0f, 1f)
              val collapseScale = 0.96f + 0.04f * editorVisibilityFraction
              scaleX = collapseScale
              scaleY = collapseScale
            }
            .layout { measurable, constraints ->
              val hasBoundedHeight = constraints.hasBoundedHeight
              val boxHeight = if (hasBoundedHeight) constraints.maxHeight else 0
              val desiredHeight = if (hasBoundedHeight && targetEditorZoneHeightPx > 0 && effectiveCheckedFraction > 0.001f) {
                targetEditorZoneHeightPx.coerceAtLeast(boxHeight)
              } else {
                boxHeight
              }
              val childConstraints = if (hasBoundedHeight) {
                constraints.copy(
                  minHeight = desiredHeight.coerceAtLeast(0),
                  maxHeight = desiredHeight.coerceAtLeast(0),
                )
              } else {
                constraints
              }
              val placeable = measurable.measure(childConstraints)
              val layoutHeight = if (hasBoundedHeight) boxHeight else placeable.height
              layout(placeable.width, layoutHeight) {
                placeable.placeRelative(0, 0)
              }
            }
            .pointerInput(Unit) {
              val touchSlop = viewConfiguration.touchSlop
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                val viewportCoords = editorViewportCoordinates?.takeIf { it.isAttached }
                val floatingCoords = floatingChecklistBarCoordinates?.takeIf { it.isAttached }
                if (floatingCoords != null && viewportCoords != null) {
                  val floatingBoundsInViewport = viewportCoords.localBoundingBoxOf(floatingCoords, clipBounds = false)
                  if (floatingBoundsInViewport.contains(down.position)) {
                    return@awaitEachGesture
                  }
                }
                val contentCoords = editorContentCoordinates?.takeIf { it.isAttached }
                if (contentCoords != null && viewportCoords != null) {
                  val contentBottomInViewport = viewportCoords.localBoundingBoxOf(contentCoords, clipBounds = false).bottom
                  if (down.position.y <= contentBottomInViewport) {
                    return@awaitEachGesture
                  }
                }
                var isTap = true
                while (true) {
                  val event = awaitPointerEvent(PointerEventPass.Main)
                  val change = event.changes.firstOrNull { it.id == down.id } ?: break
                  if (change.isConsumed || (change.position - down.position).getDistance() > touchSlop) {
                    isTap = false
                    break
                  }
                  if (change.changedToUpIgnoreConsumed()) {
                    change.consume()
                    break
                  }
                }
                if (isTap) {
                  currentHandleEmptySpaceTap()
                }
              }
            }
            .testTag("single_note_editor_empty_space"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .verticalScroll(editorScrollState),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { editorContentCoordinates = it }
                .padding(
                  start = 16.dp,
                  end = 16.dp,
                  top = 12.dp,
                  bottom = 12.dp,
                ),
            ) {
              NoteEditorContent(
                draft = draft,
                onDraftChange = { updateDraft(it) },
                autoFocusTitle = false,
                minContentLines = 1,
                showInlineChecklistInput = false,
                showCheckedSectionInline = false,
                scrollState = editorScrollState,
                viewportCoordinates = editorViewportCoordinates,
                bottomOverlayCoordinates = if (showFloatingChecklistInput) floatingChecklistBarCoordinates else null,
                imeBottomPadding = effectiveImeBottomPadding,
                onChecklistDragActiveChange = { active ->
                  isChecklistDragActive = active
                  if (!active) {
                    historyState = NotesEngine.finishEditorChecklistDrag(historyState)
                  }
                },
                onProvideFocusContentAtEnd = { focusContentAtEndAction = it },
              )
            }
            val bottomContentClearance = if (isChecklistInputFocused) {
              floatingChecklistBottomClearance + effectiveImeBottomPadding
            } else {
              maxOf(floatingChecklistBottomClearance, effectiveImeBottomPadding)
            }
            if (bottomContentClearance > 0.dp) {
              Spacer(modifier = Modifier.height(bottomContentClearance))
            }
          }

          if (showFloatingChecklistInput) {
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                  start = 14.dp,
                  end = 14.dp,
                  top = 12.dp,
                  bottom = (if (hasCheckedItems && !hideCheckedHandleWhileImeOpen) 4.dp else 12.dp) + checklistInputImeBottomPadding,
                )
                .onGloballyPositioned { floatingChecklistBarCoordinates = it }
                .testTag("single_note_bottom_checklist_input_bar"),
            ) {
              ChecklistItemInputRow(
                text = newChecklistItemText,
                onTextChange = { newChecklistItemText = it },
                onAddItem = { itemText ->
                  val parsedItems = NotesEngine.parseChecklistItems(itemText)
                  if (parsedItems.isNotEmpty()) {
                    updateDraft(
                      draft.copy(
                        checklistItems = draft.checklistItems + parsedItems,
                      ),
                    )
                  }
                  newChecklistItemText = ""
                },
                checkedSuggestions = NotesEngine.getCheckedItemSuggestions(draft, newChecklistItemText),
                onSelectCheckedSuggestion = { suggestedItem ->
                  updateDraft(NotesEngine.applyCheckedItemSuggestion(draft, suggestedItem.id))
                  newChecklistItemText = ""
                },
                suggestionsAbove = true,
                inputFocusRequester = checklistInputFocusRequester,
                onInputFocusChanged = { isChecklistInputFocused = it },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      // Grab Handle Bar for Checked Items (placed between list item input and bottom color/label bar)
      if (hasCheckedItems && !hideCheckedHandleWhileImeOpen) {
        val checkedArrowRotation by animateFloatAsState(
          targetValue = if (isCheckedSheetExpanded) 180f else 0f,
          label = "CheckedItemsChevronRotation",
        )
        var checkedHandleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(
              start = 16.dp,
              end = 16.dp,
              bottom = ((1f - effectiveCheckedFraction) * 4f).dp,
            )
            .onGloballyPositioned { coords ->
              checkedHandleCoordinates = coords
            }
            .pointerInput(Unit) {
              var dragStartFraction = 0f
              var dragStartRootY = 0f
              var totalRootDragY = 0f
              var lastStepRootDeltaY = 0f
              detectVerticalDragGestures(
                onDragStart = { startOffset ->
                  dragStartFraction = checkedSheetExpandAnimatable.value
                  dragStartRootY = checkedHandleCoordinates?.localToRoot(startOffset)?.y ?: startOffset.y
                  totalRootDragY = 0f
                  lastStepRootDeltaY = 0f
                  editorCoroutineScope.launch {
                    checkedSheetExpandAnimatable.stop()
                  }
                },
                onVerticalDrag = { change, dragAmount ->
                  change.consume()
                  val currentRootY = checkedHandleCoordinates?.localToRoot(change.position)?.y
                  val newTotalRootDragY = if (currentRootY != null) {
                    currentRootY - dragStartRootY
                  } else {
                    totalRootDragY + dragAmount
                  }
                  val stepDelta = newTotalRootDragY - totalRootDragY
                  if (abs(stepDelta) > 0.5f) {
                    lastStepRootDeltaY = stepDelta
                  }
                  totalRootDragY = newTotalRootDragY
                  val rangePx = currentCheckedSheetDragRangePx.coerceAtLeast(1f)
                  val nextFraction = (dragStartFraction - (totalRootDragY / rangePx)).coerceIn(0f, 1f)
                  editorCoroutineScope.launch {
                    checkedSheetExpandAnimatable.snapTo(nextFraction)
                  }
                },
                onDragEnd = {
                  val cur = checkedSheetExpandAnimatable.value
                  val shouldExpand = when {
                    lastStepRootDeltaY < -6f || (totalRootDragY < -24f && lastStepRootDeltaY <= 0f) -> true
                    lastStepRootDeltaY > 6f || (totalRootDragY > 24f && lastStepRootDeltaY >= 0f) -> false
                    else -> cur >= 0.5f
                  }
                  animateCheckedSheetTo(shouldExpand)
                },
                onDragCancel = {
                  animateCheckedSheetTo(checkedSheetExpandAnimatable.value >= 0.5f)
                },
              )
            }
            .pointerInput(Unit) {
              detectTapGestures(
                onTap = { toggleCheckedSheet() },
              )
            }
            .semantics {
              contentDescription = if (isCheckedSheetExpanded) {
                "Collapse checked items"
              } else {
                "Expand checked items"
              }
              onClick {
                toggleCheckedSheet()
                true
              }
            }
            .testTag("editor_checked_items_panel_toggle"),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp, vertical = 8.dp)
              .heightIn(min = 22.dp),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              modifier = Modifier.align(Alignment.CenterStart),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.CheckBox,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Checked",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Box(
              modifier = Modifier
                .align(Alignment.Center)
                .width(36.dp)
                .height(4.dp)
                .background(
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                  shape = CircleShape,
                )
                .testTag("editor_checked_items_drag_handle"),
            )

            Row(
              modifier = Modifier.align(Alignment.CenterEnd),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              val checkedCount = draft.checkedItems.size
              val checkedCountLabel = if (checkedCount == 1) {
                "1 checked"
              } else {
                "$checkedCount checked"
              }
              Text(
                text = checkedCountLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 124.dp),
              )
              Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = "Toggle checked items panel",
                modifier = Modifier
                  .size(18.dp)
                  .rotate(checkedArrowRotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Lower Flexible Zone: Integrated Slide-Up Checked Items View
      if (showCheckedSheet) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(checkedSheetWeight)
            .onSizeChanged { size ->
              if (effectiveCheckedFraction >= 0.999f && size.height > 0) {
                settledCheckedSheetHeightPx = size.height
              }
            }
            .clipToBounds()
            .graphicsLayer {
              alpha = (effectiveCheckedFraction * 1.35f).coerceIn(0f, 1f)
            }
            .layout { measurable, constraints ->
              val hasBoundedHeight = constraints.hasBoundedHeight
              val boxHeight = if (hasBoundedHeight) constraints.maxHeight else 0
              val desiredHeight = if (hasBoundedHeight && targetCheckedSheetHeightPx > 0 && effectiveCheckedFraction < 0.999f) {
                targetCheckedSheetHeightPx.coerceAtLeast(boxHeight)
              } else {
                boxHeight
              }
              val childConstraints = if (hasBoundedHeight) {
                constraints.copy(
                  minHeight = desiredHeight.coerceAtLeast(0),
                  maxHeight = desiredHeight.coerceAtLeast(0),
                )
              } else {
                constraints
              }
              val placeable = measurable.measure(childConstraints)
              val layoutHeight = if (hasBoundedHeight) boxHeight else placeable.height
              layout(placeable.width, layoutHeight) {
                placeable.placeRelative(0, 0)
              }
            },
        ) {
          CheckedChecklistItemsSheet(
            draft = draft,
            onDraftChange = { updateDraft(it) },
            onDismiss = {
              focusManager.clearFocus()
              animateCheckedSheetTo(false)
            },
          )
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Surface(
      color = topBarColor,
      tonalElevation = 2.dp,
      modifier = Modifier
        .fillMaxWidth()
        .onGloballyPositioned { syncEditorBottomChromeInset() }
        .testTag("single_note_bottom_color_bar"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
          visible = isColorSelectorOpen,
          enter = slideInVertically(initialOffsetY = { it }) +
            expandVertically(expandFrom = Alignment.Bottom) +
            fadeIn(),
          exit = slideOutVertically(targetOffsetY = { it }) +
            shrinkVertically(shrinkTowards = Alignment.Bottom) +
            fadeOut(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("single_note_color_selector_panel"),
          ) {
            NoteColorPickerSection(
              selectedColor = draft.color,
              onSelectColor = { newColor ->
                val updated = draft.copy(color = newColor)
                updateDraft(updated)
                onAutoSave(updated, newlyCreatedLabels)
              },
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }

        AnimatedVisibility(
          visible = isLabelControlsOpen,
          enter = slideInVertically(initialOffsetY = { it }) +
            expandVertically(expandFrom = Alignment.Bottom) +
            fadeIn(),
          exit = slideOutVertically(targetOffsetY = { it }) +
            shrinkVertically(shrinkTowards = Alignment.Bottom) +
            fadeOut(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("single_note_label_controls_panel"),
          ) {
            NoteLabelsSection(
              draft = draft,
              onDraftChange = { updateDraft(it) },
              availableLabels = availableLabels,
              newlyCreatedLabels = newlyCreatedLabels,
              onNewlyCreatedLabelsChange = { newlyCreatedLabels = it },
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              val nextState = !isColorSelectorOpen
              isColorSelectorOpen = nextState
              if (nextState) {
                isLabelControlsOpen = false
              }
            },
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(
                if (isColorSelectorOpen) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  Color.Transparent
                },
              )
              .testTag("single_note_palette_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Palette,
              contentDescription = if (isColorSelectorOpen) "Hide color selector" else "Show color selector",
              tint = if (isColorSelectorOpen) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(20.dp),
            )
          }

          Text(
            text = "Edited ${NotesEngine.formatTimestamp(draft.updatedAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("single_note_timestamp"),
          )

          IconButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              val nextState = !isLabelControlsOpen
              isLabelControlsOpen = nextState
              if (nextState) {
                isColorSelectorOpen = false
              }
            },
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(
                if (isLabelControlsOpen) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  Color.Transparent
                },
              )
              .testTag("single_note_label_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Label,
              contentDescription = if (isLabelControlsOpen) "Hide label controls" else "Show label controls",
              tint = if (isLabelControlsOpen) {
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
}

@Composable
private fun ChecklistItemInputRow(
  text: String,
  onTextChange: (String) -> Unit,
  onAddItem: (String) -> Unit,
  checkedSuggestions: List<NoteChecklistItem> = emptyList(),
  onSelectCheckedSuggestion: (NoteChecklistItem) -> Unit = {},
  suggestionsAbove: Boolean = false,
  inputFocusRequester: FocusRequester = remember { FocusRequester() },
  onInputFocusChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val trimmed = text.trim()
  val canAdd = trimmed.isNotEmpty()
  val submit = {
    if (canAdd) {
      onAddItem(text)
    }
  }
  val handleInputTextChange: (String) -> Unit = { updatedText ->
    if (updatedText.contains('\n') || updatedText.contains('\r')) {
      val parsed = NotesEngine.parseChecklistItems(updatedText)
      if (parsed.isNotEmpty()) {
        onAddItem(updatedText)
      } else {
        onTextChange("")
      }
    } else {
      onTextChange(updatedText)
    }
  }
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (suggestionsAbove && checkedSuggestions.isNotEmpty()) {
      CheckedChecklistSuggestionsList(
        suggestions = checkedSuggestions,
        onSelectSuggestion = onSelectCheckedSuggestion,
      )
    }

    val hexagonEnabled = currentHexagonIconButtons()
    Surface(
      shape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      shadowElevation = 4.dp,
      border = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("editor_checklist_input_card"),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(
                if (canAdd) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.primaryContainer
                },
              )
              .clickable {
                if (canAdd) {
                  submit()
                } else {
                  inputFocusRequester.requestFocus()
                }
              }
              .testTag("editor_add_checklist_item"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Add list item",
              tint = if (canAdd) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.onPrimaryContainer
              },
              modifier = Modifier.size(18.dp),
            )
          }

          BasicTextField(
            value = text,
            onValueChange = handleInputTextChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            decorationBox = { innerTextField ->
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 6.dp),
                contentAlignment = Alignment.CenterStart,
              ) {
                if (text.isEmpty()) {
                  Text(
                    text = "List item...",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                innerTextField()
              }
            },
            modifier = Modifier
              .weight(1f)
              .focusRequester(inputFocusRequester)
              .onFocusChanged { onInputFocusChanged(it.isFocused) }
              .testTag("editor_new_checklist_input"),
          )
        }

        if (text.isNotEmpty()) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .clickable { onTextChange("") },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Clear,
              contentDescription = "Clear list item input",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    if (!suggestionsAbove && checkedSuggestions.isNotEmpty()) {
      CheckedChecklistSuggestionsList(
        suggestions = checkedSuggestions,
        onSelectSuggestion = onSelectCheckedSuggestion,
      )
    }
  }
}

@Composable
private fun CheckedChecklistSuggestionsList(
  suggestions: List<NoteChecklistItem>,
  onSelectSuggestion: (NoteChecklistItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (suggestions.isEmpty()) return
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    tonalElevation = 3.dp,
    shadowElevation = 4.dp,
    border = BorderStroke(
      width = 1.dp,
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    ),
    modifier = modifier
      .fillMaxWidth()
      .testTag("editor_checked_suggestions"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp),
    ) {
      suggestions.forEach { item ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectSuggestion(item) }
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("editor_checked_suggestion_${item.id}"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.CheckBox,
            contentDescription = "Restore checked item ${item.text}",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = item.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun NoteColorPickerSection(
  selectedColor: NoteColor,
  onSelectColor: (NoteColor) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = "Card Color (${selectedColor.displayName})",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      NoteColor.entries.forEach { colorOption ->
        val isSelected = selectedColor == colorOption
        val swatch = resolveNoteSwatchColor(colorOption)
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(swatch)
            .border(
              width = if (isSelected) 2.dp else 1.dp,
              color = if (isSelected) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.outlineVariant
              },
              shape = CircleShape,
            )
            .clickable { onSelectColor(colorOption) }
            .testTag("editor_color_${colorOption.name}"),
          contentAlignment = Alignment.Center,
        ) {
          if (isSelected) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "${colorOption.displayName} selected",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(15.dp),
            )
          } else if (colorOption == NoteColor.DEFAULT) {
            Icon(
              imageVector = Icons.Default.FormatColorReset,
              contentDescription = colorOption.displayName,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }
    }
  }
}

private data class PendingChecklistItemFocusRequest(
  val itemId: String,
  val cursorOffset: Int = 0,
  val requestId: Long = System.nanoTime(),
)

@Composable
internal fun NoteEditorContent(
  draft: NoteItem,
  onDraftChange: (NoteItem) -> Unit,
  autoFocusTitle: Boolean,
  minContentLines: Int = 5,
  showInlineChecklistInput: Boolean = true,
  showCheckedSectionInline: Boolean = true,
  scrollState: ScrollState? = null,
  viewportCoordinates: LayoutCoordinates? = null,
  bottomOverlayCoordinates: LayoutCoordinates? = null,
  imeBottomPadding: Dp = 0.dp,
  onChecklistDragActiveChange: (Boolean) -> Unit = {},
  onProvideFocusContentAtEnd: ((() -> Unit) -> Unit)? = null,
) {
  var newChecklistItemText by remember(draft.id) { mutableStateOf("") }
  var isCheckedSectionExpanded by remember(draft.id) { mutableStateOf(true) }
  var pendingChecklistFocusRequest by remember(draft.id) {
    mutableStateOf<PendingChecklistItemFocusRequest?>(null)
  }

  // Drag-and-drop reorder and horizontal nesting state for checklist items
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val itemSpacingPx = with(density) { 2.dp.toPx() }
  val defaultItemHeightPx = with(density) { 36.dp.toPx() }
  val indentStepPx = with(density) { CHECKLIST_INDENT_STEP_DP.dp.toPx() }
  val axisLockThresholdPx = with(density) { 2.dp.toPx() }
  val maxOverscrollPx = with(density) { 4.dp.toPx() }
  val autoScrollEdgeThresholdPx = with(density) { 56.dp.toPx() }
  val maxAutoScrollStepPx = with(density) { 14.dp.toPx() }
  val imeBottomPaddingPx = with(density) { imeBottomPadding.toPx() }
  var editorCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
  var draggedChecklistItemId by remember(draft.id) { mutableStateOf<String?>(null) }
  var isChecklistHandlePressed by remember(draft.id) { mutableStateOf(false) }
  var checklistDragAxis by remember(draft.id) { mutableStateOf(ChecklistDragAxis.UNDECIDED) }
  var checklistDragStartRootPos by remember(draft.id) { mutableStateOf<Offset?>(null) }
  var checklistDragAccumulatedDx by remember(draft.id) { mutableFloatStateOf(0f) }
  var checklistDragAccumulatedDy by remember(draft.id) { mutableFloatStateOf(0f) }
  var checklistDragOffsetX by remember(draft.id) { mutableFloatStateOf(0f) }
  var checklistDragOffsetY by remember(draft.id) { mutableFloatStateOf(0f) }
  var checklistDragLastRootX by remember(draft.id) { mutableStateOf<Float?>(null) }
  var checklistDragPointerRootY by remember(draft.id) { mutableStateOf<Float?>(null) }
  var checklistTopEdgeTriggerY by remember(draft.id) { mutableStateOf<Float?>(null) }
  var checklistBottomEdgeTriggerY by remember(draft.id) { mutableStateOf<Float?>(null) }
  var checklistAutoScrollSpeedPx by remember(draft.id) { mutableFloatStateOf(0f) }
  val checklistItemHeightsPx = remember(draft.id) { mutableStateMapOf<String, Float>() }
  val latestDraftRef = remember(draft.id) {
    object {
      var value: NoteItem = draft
    }
  }
  latestDraftRef.value = draft
  val currentDraft by rememberUpdatedState(draft)
  val currentOnDraftChange by rememberUpdatedState(onDraftChange)
  val currentOnChecklistDragActiveChange by rememberUpdatedState(onChecklistDragActiveChange)

  LaunchedEffect(draggedChecklistItemId, isChecklistHandlePressed) {
    currentOnChecklistDragActiveChange(draggedChecklistItemId != null || isChecklistHandlePressed)
  }

  fun resolveVisibleChecklistViewportBounds(): Pair<Float, Float>? {
    val activeCoords = viewportCoordinates?.takeIf { it.isAttached }
      ?: editorCoordinates?.takeIf { it.isAttached }
      ?: return null
    val bounds = activeCoords.boundsInRoot()
    val imeCutoffY = if (imeBottomPaddingPx > 0f) {
      bounds.bottom - imeBottomPaddingPx
    } else {
      Float.MAX_VALUE
    }
    val visibleTop = bounds.top
    val overlayTop = bottomOverlayCoordinates
      ?.takeIf { it.isAttached }
      ?.boundsInRoot()
      ?.top
    val effectiveBottom = if (
      overlayTop != null &&
      overlayTop > visibleTop + autoScrollEdgeThresholdPx * 2f &&
      overlayTop < bounds.bottom
    ) {
      overlayTop
    } else {
      bounds.bottom
    }
    val visibleBottom = minOf(effectiveBottom, imeCutoffY)
    return if (visibleBottom > visibleTop) visibleTop to visibleBottom else null
  }

  fun updateChecklistAutoScrollSpeed(
    pointerRootY: Float?,
    isPointerMove: Boolean,
    canMoveBackwardOverride: Boolean? = null,
    canMoveForwardOverride: Boolean? = null,
  ) {
    val activeScrollState = scrollState
    val activeItemId = draggedChecklistItemId
    if (
      activeScrollState == null ||
      activeItemId == null ||
      pointerRootY == null ||
      checklistDragAxis != ChecklistDragAxis.VERTICAL
    ) {
      checklistAutoScrollSpeedPx = 0f
      return
    }
    val (visibleTop, visibleBottom) = resolveVisibleChecklistViewportBounds() ?: run {
      checklistAutoScrollSpeedPx = 0f
      return
    }
    val liveDraft = latestDraftRef.value
    val item = liveDraft.checklistItems.firstOrNull { it.id == activeItemId } ?: run {
      checklistAutoScrollSpeedPx = 0f
      return
    }
    val sectionItems = if (item.isChecked) liveDraft.checkedItems else liveDraft.uncheckedItems
    val (canMoveBackward, canMoveForward) = if (canMoveBackwardOverride != null && canMoveForwardOverride != null) {
      canMoveBackwardOverride to canMoveForwardOverride
    } else if (item.indentLevel == 0) {
      val blocks = NotesEngine.partitionChecklistBlocks(sectionItems)
      val blockIdx = blocks.indexOfFirst { it.firstOrNull()?.id == activeItemId }
      (blockIdx > 0) to (blockIdx in 0 until blocks.lastIndex)
    } else {
      val sectionIndex = sectionItems.indexOfFirst { it.id == activeItemId }
      (sectionIndex > 0) to (sectionIndex in 0 until sectionItems.lastIndex)
    }

    val defaultTopTrigger = visibleTop + autoScrollEdgeThresholdPx
    val defaultBottomTrigger = visibleBottom - autoScrollEdgeThresholdPx
    val topTrigger = checklistTopEdgeTriggerY ?: defaultTopTrigger
    val bottomTrigger = checklistBottomEdgeTriggerY ?: defaultBottomTrigger

    checklistAutoScrollSpeedPx = TodoListEngine.calculateDragAutoScrollSpeed(
      pointerY = pointerRootY,
      viewportTop = visibleTop,
      viewportBottom = visibleBottom,
      edgeThresholdPx = autoScrollEdgeThresholdPx,
      maxScrollStepPx = maxAutoScrollStepPx,
      canScrollBackward = activeScrollState.canScrollBackward,
      canScrollForward = activeScrollState.canScrollForward,
      canMoveItemBackward = canMoveBackward,
      canMoveItemForward = canMoveForward,
      topEdgeTriggerY = topTrigger,
      bottomEdgeTriggerY = bottomTrigger,
    )

    if (isPointerMove) {
      checklistTopEdgeTriggerY = minOf(defaultTopTrigger, maxOf(topTrigger, pointerRootY))
      checklistBottomEdgeTriggerY = maxOf(defaultBottomTrigger, minOf(bottomTrigger, pointerRootY))
    }
  }

  fun startDraggingChecklistItem(itemId: String, startRootPos: Offset? = null) {
    focusManager.clearFocus()
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    draggedChecklistItemId = itemId
    checklistDragAxis = ChecklistDragAxis.UNDECIDED
    checklistDragStartRootPos = startRootPos
    checklistDragAccumulatedDx = 0f
    checklistDragAccumulatedDy = 0f
    checklistDragOffsetX = 0f
    checklistDragOffsetY = 0f
    checklistDragLastRootX = startRootPos?.x
    val startRootY = startRootPos?.y
    checklistDragPointerRootY = startRootY
    checklistAutoScrollSpeedPx = 0f
    val viewportBounds = resolveVisibleChecklistViewportBounds()
    if (viewportBounds != null && startRootY != null) {
      val (visibleTop, visibleBottom) = viewportBounds
      checklistTopEdgeTriggerY = minOf(startRootY, visibleTop + autoScrollEdgeThresholdPx)
      checklistBottomEdgeTriggerY = maxOf(startRootY, visibleBottom - autoScrollEdgeThresholdPx)
    } else {
      checklistTopEdgeTriggerY = null
      checklistBottomEdgeTriggerY = null
    }
  }

  fun onDragChecklistItemDelta(
    itemId: String,
    dragDelta: Offset,
    pointerRootPos: Offset? = null,
  ) {
    if (draggedChecklistItemId != itemId) return
    val pointerRootX = pointerRootPos?.x
    val pointerRootY = pointerRootPos?.y
    if (pointerRootY != null) {
      checklistDragPointerRootY = pointerRootY
    }
    val effectiveDeltaX = when {
      pointerRootX != null && checklistDragLastRootX != null -> {
        val dx = pointerRootX - checklistDragLastRootX!!
        checklistDragLastRootX = pointerRootX
        dx
      }
      pointerRootX != null -> {
        checklistDragLastRootX = pointerRootX
        dragDelta.x
      }
      else -> dragDelta.x
    }

    checklistDragAccumulatedDx += effectiveDeltaX
    checklistDragAccumulatedDy += dragDelta.y
    val startPos = checklistDragStartRootPos
    val (axisDx, axisDy, axisThreshold) = if (pointerRootPos != null && startPos != null) {
      Triple(pointerRootPos.x - startPos.x, pointerRootPos.y - startPos.y, axisLockThresholdPx)
    } else {
      Triple(checklistDragAccumulatedDx, checklistDragAccumulatedDy, 0f)
    }

    val resolvedAxis = NotesEngine.resolveChecklistDragAxis(
      currentAxis = checklistDragAxis,
      accumulatedDx = axisDx,
      accumulatedDy = axisDy,
      axisLockThresholdPx = axisThreshold,
    )
    if (resolvedAxis != checklistDragAxis) {
      checklistDragAxis = resolvedAxis
      if (resolvedAxis == ChecklistDragAxis.HORIZONTAL) {
        checklistDragOffsetY = 0f
        checklistAutoScrollSpeedPx = 0f
      } else if (resolvedAxis == ChecklistDragAxis.VERTICAL) {
        checklistDragOffsetX = 0f
      }
    }

    if (checklistDragAxis == ChecklistDragAxis.UNDECIDED) {
      if (effectiveDeltaX != 0f) {
        checklistDragOffsetX += effectiveDeltaX
      }
      if (dragDelta.y != 0f) {
        checklistDragOffsetY += dragDelta.y
      }
      return
    }

    var liveDraft = latestDraftRef.value
    var draftChanged = false

    if (checklistDragAxis == ChecklistDragAxis.HORIZONTAL) {
      // Lock vertically while sliding horizontally, snapping strictly to 0 or 1 tab width.
      checklistDragOffsetY = 0f
      checklistAutoScrollSpeedPx = 0f
      if (effectiveDeltaX != 0f || checklistDragOffsetX != 0f) {
        val currentItem = liveDraft.checklistItems.firstOrNull { it.id == itemId } ?: return
        val indentStepResult = NotesEngine.calculateChecklistDragIndent(
          currentIndentLevel = currentItem.indentLevel,
          currentOffsetX = checklistDragOffsetX + effectiveDeltaX,
          indentStepPx = indentStepPx,
          maxIndentLevel = MAX_CHECKLIST_INDENT_LEVEL,
          maxOverscrollPx = 0f,
        )
        checklistDragOffsetX = indentStepResult.remainingOffsetX
        if (indentStepResult.changed) {
          liveDraft = NotesEngine.adjustChecklistItemIndent(
            note = liveDraft,
            itemId = itemId,
            delta = indentStepResult.indentDelta,
            maxIndentLevel = MAX_CHECKLIST_INDENT_LEVEL,
          )
          draftChanged = true
        }
      }
      if (draftChanged) {
        latestDraftRef.value = liveDraft
        currentOnDraftChange(liveDraft)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
      return
    }

    // ChecklistDragAxis.VERTICAL: lock horizontally and move collapsed nested items together when dragging top item.
    checklistDragOffsetX = 0f
    val item = liveDraft.checklistItems.firstOrNull { it.id == itemId } ?: return
    val sectionItems = if (item.isChecked) liveDraft.checkedItems else liveDraft.uncheckedItems

    val stepResult = NotesEngine.calculateChecklistVerticalDragReorder(
      sectionItems = sectionItems,
      draggedItemId = itemId,
      currentOffsetY = checklistDragOffsetY + dragDelta.y,
      itemHeightsPx = checklistItemHeightsPx,
      defaultItemHeightPx = defaultItemHeightPx,
      itemSpacingPx = itemSpacingPx,
      maxOverscrollPx = maxOverscrollPx,
    )

    checklistDragOffsetY = stepResult.remainingOffsetY
    if (stepResult.moved) {
      liveDraft = NotesEngine.applyChecklistSectionReorder(
        note = liveDraft,
        reorderedSectionItems = stepResult.items,
        isCheckedSection = item.isChecked,
      )
      draftChanged = true
    }

    if (draftChanged) {
      latestDraftRef.value = liveDraft
      currentOnDraftChange(liveDraft)
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    updateChecklistAutoScrollSpeed(
      pointerRootY = pointerRootY ?: checklistDragPointerRootY,
      isPointerMove = pointerRootY != null,
      canMoveBackwardOverride = stepResult.canMoveBackward,
      canMoveForwardOverride = stepResult.canMoveForward,
    )
  }

  fun endDraggingChecklistItem() {
    draggedChecklistItemId = null
    checklistDragAxis = ChecklistDragAxis.UNDECIDED
    checklistDragStartRootPos = null
    checklistDragAccumulatedDx = 0f
    checklistDragAccumulatedDy = 0f
    checklistDragOffsetX = 0f
    checklistDragOffsetY = 0f
    checklistDragLastRootX = null
    checklistDragPointerRootY = null
    checklistTopEdgeTriggerY = null
    checklistBottomEdgeTriggerY = null
    checklistAutoScrollSpeedPx = 0f
  }

  LaunchedEffect(draggedChecklistItemId, checklistAutoScrollSpeedPx, scrollState) {
    val activeScrollState = scrollState ?: return@LaunchedEffect
    val activeItemId = draggedChecklistItemId ?: return@LaunchedEffect
    if (checklistAutoScrollSpeedPx == 0f) return@LaunchedEffect
    while (isActive && draggedChecklistItemId == activeItemId && checklistAutoScrollSpeedPx != 0f) {
      val canScroll = if (checklistAutoScrollSpeedPx < 0f) {
        activeScrollState.canScrollBackward
      } else {
        activeScrollState.canScrollForward
      }
      if (!canScroll) {
        checklistAutoScrollSpeedPx = 0f
        break
      }
      val consumed = activeScrollState.scrollBy(checklistAutoScrollSpeedPx)
      if (consumed != 0f) {
        onDragChecklistItemDelta(activeItemId, Offset(0f, consumed), pointerRootPos = null)
      } else {
        checklistAutoScrollSpeedPx = 0f
        break
      }
      delay(16L)
    }
  }

  val titleFocusRequester = remember { FocusRequester() }
  val contentFocusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  var contentFieldValue by remember(draft.id) {
    mutableStateOf(
      TextFieldValue(
        text = draft.content,
        selection = TextRange.Zero,
      ),
    )
  }
  if (contentFieldValue.text != draft.content) {
    val start = contentFieldValue.selection.start.coerceIn(0, draft.content.length)
    val end = contentFieldValue.selection.end.coerceIn(0, draft.content.length)
    contentFieldValue = contentFieldValue.copy(
      text = draft.content,
      selection = TextRange(start, end),
    )
  }
  val focusContentAtEnd = remember(draft.id, contentFocusRequester, keyboardController) {
    {
      val liveDraft = currentDraft
      if (!liveDraft.isChecklist) {
        contentFieldValue = TextFieldValue(
          text = liveDraft.content,
          selection = TextRange(liveDraft.content.length),
        )
        runCatching { contentFocusRequester.requestFocus() }
        keyboardController?.show()
      }
    }
  }
  SideEffect {
    onProvideFocusContentAtEnd?.invoke(focusContentAtEnd)
  }

  LaunchedEffect(autoFocusTitle, draft.id) {
    if (autoFocusTitle) {
      runCatching { titleFocusRequester.requestFocus() }
      delay(80)
      runCatching { titleFocusRequester.requestFocus() }
      keyboardController?.show()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .onGloballyPositioned { editorCoordinates = it },
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    // Title Field (borderless / no outline)
    BasicTextField(
      value = draft.title,
      onValueChange = { onDraftChange(draft.copy(title = it)) },
      textStyle = MaterialTheme.typography.titleLarge.copy(
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      ),
      singleLine = true,
      cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
      decorationBox = { innerTextField ->
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        ) {
          if (draft.title.isEmpty()) {
            Text(
              text = "Title",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
          }
          innerTextField()
        }
      },
      modifier = Modifier
        .fillMaxWidth()
        .focusRequester(titleFocusRequester)
        .testTag("editor_title_input"),
    )

    // Body Content or Checklist Items
    if (draft.isChecklist) {
      val uncheckedItems = draft.uncheckedItems
      val checkedItems = draft.checkedItems
      val isVerticalChecklistDrag = draggedChecklistItemId != null && checklistDragAxis == ChecklistDragAxis.VERTICAL
      val collapsedUncheckedChildIds = if (isVerticalChecklistDrag) {
        NotesEngine.getNestedChecklistChildIds(uncheckedItems, draggedChecklistItemId.orEmpty())
      } else {
        emptySet()
      }
      val collapsedCheckedChildIds = if (isVerticalChecklistDrag) {
        NotesEngine.getNestedChecklistChildIds(checkedItems, draggedChecklistItemId.orEmpty())
      } else {
        emptySet()
      }

      val applyChecklistEditResult: (NotesEngine.ChecklistTextEditResult) -> Unit = { editResult ->
        latestDraftRef.value = editResult.note
        currentOnDraftChange(editResult.note)
        val insertedId = editResult.newlyInsertedItemId
        if (insertedId != null) {
          pendingChecklistFocusRequest = PendingChecklistItemFocusRequest(
            itemId = insertedId,
            cursorOffset = editResult.newCursorOffset,
          )
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        uncheckedItems.forEach { item ->
          key(item.id) {
            if (item.id !in collapsedUncheckedChildIds) {
              val isDraggingThis = draggedChecklistItemId == item.id
              ChecklistEditorRow(
                item = item,
                isBeingDragged = isDraggingThis,
                dragOffsetY = if (isDraggingThis && checklistDragAxis == ChecklistDragAxis.VERTICAL) checklistDragOffsetY else 0f,
                collapsedNestedCount = if (isDraggingThis) collapsedUncheckedChildIds.size else 0,
                pendingFocusRequest = pendingChecklistFocusRequest,
                onConsumeFocusRequest = { requestId ->
                  if (pendingChecklistFocusRequest?.requestId == requestId) {
                    pendingChecklistFocusRequest = null
                  }
                },
                onDragHandlePressedChange = { isChecklistHandlePressed = it },
                onStartDrag = { startRootPos -> startDraggingChecklistItem(item.id, startRootPos) },
                onDrag = { dragDelta, pointerRootPos -> onDragChecklistItemDelta(item.id, dragDelta, pointerRootPos) },
                onEndDrag = { endDraggingChecklistItem() },
                onHeightMeasured = { heightPx ->
                  if (heightPx > 0f) {
                    checklistItemHeightsPx[item.id] = heightPx
                  }
                },
                onToggleChecked = {
                  val baseDraft = latestDraftRef.value
                  val nextDraft = baseDraft.copy(
                    checklistItems = baseDraft.checklistItems.map {
                      if (it.id == item.id) it.copy(isChecked = !it.isChecked) else it
                    },
                  )
                  latestDraftRef.value = nextDraft
                  currentOnDraftChange(nextDraft)
                },
                onTextChange = { updatedText ->
                  applyChecklistEditResult(
                    NotesEngine.editChecklistItemText(latestDraftRef.value, item.id, updatedText),
                  )
                },
                onSplitAtCursor = { currentText, selStart, selEnd ->
                  applyChecklistEditResult(
                    NotesEngine.splitChecklistItemAtCursor(
                      note = latestDraftRef.value,
                      itemId = item.id,
                      selectionStart = selStart,
                      selectionEnd = selEnd,
                      currentText = currentText,
                    ),
                  )
                },
                onDelete = {
                  val baseDraft = latestDraftRef.value
                  val nextDraft = baseDraft.copy(
                    checklistItems = baseDraft.checklistItems.filterNot { it.id == item.id },
                  )
                  latestDraftRef.value = nextDraft
                  currentOnDraftChange(nextDraft)
                },
                checkedSuggestions = NotesEngine.getCheckedItemSuggestions(draft, item.text),
                onSelectCheckedSuggestion = { suggestedItem ->
                  val nextDraft = NotesEngine.applyCheckedItemSuggestion(
                    note = latestDraftRef.value,
                    checkedItemId = suggestedItem.id,
                    replacingUncheckedItemId = item.id,
                  )
                  latestDraftRef.value = nextDraft
                  currentOnDraftChange(nextDraft)
                },
              )
            }
          }
        }

        // Add new checklist item row (shown inline in add-note view; in full edit view, show an
        // inline plus + empty input row aligned with checkboxes that spawns & focuses a new item)
        if (showInlineChecklistInput) {
          ChecklistItemInputRow(
            text = newChecklistItemText,
            onTextChange = { newChecklistItemText = it },
            onAddItem = { itemText ->
              val parsedItems = NotesEngine.parseChecklistItems(itemText)
              if (parsedItems.isNotEmpty()) {
                onDraftChange(
                  draft.copy(
                    checklistItems = draft.checklistItems + parsedItems,
                  ),
                )
              }
              newChecklistItemText = ""
            },
            checkedSuggestions = NotesEngine.getCheckedItemSuggestions(draft, newChecklistItemText),
            onSelectCheckedSuggestion = { suggestedItem ->
              onDraftChange(NotesEngine.applyCheckedItemSuggestion(draft, suggestedItem.id))
              newChecklistItemText = ""
            },
          )
        } else if (!draft.isTrashed) {
          InlineChecklistAddRow(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              val baseDraft = latestDraftRef.value
              val existingTrailingEmpty = baseDraft.uncheckedItems.lastOrNull()?.takeIf { it.text.isEmpty() }
              if (existingTrailingEmpty != null) {
                pendingChecklistFocusRequest = PendingChecklistItemFocusRequest(
                  itemId = existingTrailingEmpty.id,
                  cursorOffset = 0,
                )
              } else {
                val newItem = NoteChecklistItem(text = "", isChecked = false, indentLevel = 0)
                val nextDraft = baseDraft.copy(
                  checklistItems = baseDraft.checklistItems + newItem,
                )
                latestDraftRef.value = nextDraft
                currentOnDraftChange(nextDraft)
                pendingChecklistFocusRequest = PendingChecklistItemFocusRequest(
                  itemId = newItem.id,
                  cursorOffset = 0,
                )
              }
            },
          )
        }

        // Checked items section (inline in add-note view; pulled up from bottom in SingleNoteView)
        if (showCheckedSectionInline && checkedItems.isNotEmpty()) {
          HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(vertical = 2.dp),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { isCheckedSectionExpanded = !isCheckedSectionExpanded }
                .padding(vertical = 2.dp),
            ) {
              Icon(
                imageVector = if (isCheckedSectionExpanded) {
                  Icons.Default.ExpandLess
                } else {
                  Icons.Default.ExpandMore
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${checkedItems.size} checked",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { onDraftChange(NotesEngine.uncheckAllItems(draft)) },
                modifier = Modifier
                  .size(36.dp)
                  .testTag("editor_uncheck_all_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.CheckBoxOutlineBlank,
                  contentDescription = "Uncheck all",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
              IconButton(
                onClick = { onDraftChange(NotesEngine.deleteCheckedItems(draft)) },
                modifier = Modifier
                  .size(36.dp)
                  .testTag("editor_delete_checked_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteSweep,
                  contentDescription = "Delete checked",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          if (isCheckedSectionExpanded) {
            checkedItems.forEach { item ->
              key(item.id) {
                if (item.id !in collapsedCheckedChildIds) {
                  val isDraggingThis = draggedChecklistItemId == item.id
                  ChecklistEditorRow(
                    item = item,
                    isBeingDragged = isDraggingThis,
                    dragOffsetY = if (isDraggingThis && checklistDragAxis == ChecklistDragAxis.VERTICAL) checklistDragOffsetY else 0f,
                    collapsedNestedCount = if (isDraggingThis) collapsedCheckedChildIds.size else 0,
                    pendingFocusRequest = pendingChecklistFocusRequest,
                    onConsumeFocusRequest = { requestId ->
                      if (pendingChecklistFocusRequest?.requestId == requestId) {
                        pendingChecklistFocusRequest = null
                      }
                    },
                    onDragHandlePressedChange = { isChecklistHandlePressed = it },
                    onStartDrag = { startRootPos -> startDraggingChecklistItem(item.id, startRootPos) },
                    onDrag = { dragDelta, pointerRootPos -> onDragChecklistItemDelta(item.id, dragDelta, pointerRootPos) },
                    onEndDrag = { endDraggingChecklistItem() },
                    onHeightMeasured = { heightPx ->
                      if (heightPx > 0f) {
                        checklistItemHeightsPx[item.id] = heightPx
                      }
                    },
                    onToggleChecked = {
                      val baseDraft = latestDraftRef.value
                      val nextDraft = baseDraft.copy(
                        checklistItems = baseDraft.checklistItems.map {
                          if (it.id == item.id) it.copy(isChecked = !it.isChecked) else it
                        },
                      )
                      latestDraftRef.value = nextDraft
                      currentOnDraftChange(nextDraft)
                    },
                    onTextChange = { updatedText ->
                      applyChecklistEditResult(
                        NotesEngine.editChecklistItemText(latestDraftRef.value, item.id, updatedText),
                      )
                    },
                    onSplitAtCursor = { currentText, selStart, selEnd ->
                      applyChecklistEditResult(
                        NotesEngine.splitChecklistItemAtCursor(
                          note = latestDraftRef.value,
                          itemId = item.id,
                          selectionStart = selStart,
                          selectionEnd = selEnd,
                          currentText = currentText,
                        ),
                      )
                    },
                    onDelete = {
                      val baseDraft = latestDraftRef.value
                      val nextDraft = baseDraft.copy(
                        checklistItems = baseDraft.checklistItems.filterNot { it.id == item.id },
                      )
                      latestDraftRef.value = nextDraft
                      currentOnDraftChange(nextDraft)
                    },
                  )
                }
              }
            }
          }
        }
      }
    } else {
      BasicTextField(
        value = contentFieldValue,
        onValueChange = { updatedValue ->
          contentFieldValue = updatedValue
          if (updatedValue.text != draft.content) {
            onDraftChange(draft.copy(content = updatedValue.text))
          }
        },
        textStyle = MaterialTheme.typography.bodyLarge.copy(
          color = MaterialTheme.colorScheme.onSurface,
        ),
        minLines = minContentLines,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
          ) {
            if (contentFieldValue.text.isEmpty()) {
              Text(
                text = "Take a note...",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
              )
            }
            innerTextField()
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .focusRequester(contentFocusRequester)
          .testTag("editor_content_input"),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteLabelsSection(
  draft: NoteItem,
  onDraftChange: (NoteItem) -> Unit,
  availableLabels: List<String>,
  newlyCreatedLabels: List<String>,
  onNewlyCreatedLabelsChange: (List<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  var newLabelInput by remember(draft.id) { mutableStateOf("") }
  var showLabelPicker by remember(draft.id) { mutableStateOf(false) }
  val keyboardController = LocalSoftwareKeyboardController.current

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Labels",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      TextButton(
        onClick = { showLabelPicker = !showLabelPicker },
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
        modifier = Modifier
          .height(28.dp)
          .testTag("editor_toggle_label_picker"),
      ) {
        Icon(
          imageVector = Icons.Default.NewLabel,
          contentDescription = null,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (showLabelPicker) "Hide label input" else "Add label",
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }

    val combinedLabels = (availableLabels + newlyCreatedLabels + draft.labels)
      .map { NotesEngine.normalizeLabelName(it) }
      .filter { it.isNotEmpty() }
      .distinct()

    if (combinedLabels.isNotEmpty()) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        combinedLabels.forEach { label ->
          val isAttached = draft.labels.any { it.equals(label, ignoreCase = true) }
          FilterChip(
            selected = isAttached,
            onClick = {
              onDraftChange(
                if (isAttached) {
                  draft.copy(labels = draft.labels.filterNot { it.equals(label, ignoreCase = true) })
                } else {
                  draft.copy(labels = draft.labels + label)
                },
              )
            },
            label = { Text(label) },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.testTag("editor_label_chip_$label"),
          )
        }
      }
    }

    AnimatedVisibility(visible = showLabelPicker) {
      val newLabelFocusRequester = remember { FocusRequester() }
      val trimmedInlineLabel = NotesEngine.normalizeLabelName(newLabelInput)
      val canAttachInlineLabel = trimmedInlineLabel.isNotEmpty()
      val attachInlineLabel = {
        if (canAttachInlineLabel) {
          if (draft.labels.none { it.equals(trimmedInlineLabel, ignoreCase = true) }) {
            onDraftChange(draft.copy(labels = draft.labels + trimmedInlineLabel))
          }
          if (newlyCreatedLabels.none { it.equals(trimmedInlineLabel, ignoreCase = true) }) {
            onNewlyCreatedLabelsChange(newlyCreatedLabels + trimmedInlineLabel)
          }
          newLabelInput = ""
        }
      }
      val hexagonEnabled = currentHexagonIconButtons()
      Surface(
        shape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        border = BorderStroke(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("editor_new_label_input_card"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                  if (canAttachInlineLabel) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.primaryContainer
                  },
                )
                .clickable {
                  if (canAttachInlineLabel) {
                    attachInlineLabel()
                  } else {
                    newLabelFocusRequester.requestFocus()
                  }
                }
                .testTag("editor_add_label_confirm"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Attach label",
                tint = if (canAttachInlineLabel) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.size(18.dp),
              )
            }

            BasicTextField(
              value = newLabelInput,
              onValueChange = { newLabelInput = it },
              textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = { attachInlineLabel() }),
              decorationBox = { innerTextField ->
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                  contentAlignment = Alignment.CenterStart,
                ) {
                  if (newLabelInput.isEmpty()) {
                    Text(
                      text = "New label name...",
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.Medium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  innerTextField()
                }
              },
              modifier = Modifier
                .weight(1f)
                .focusRequester(newLabelFocusRequester)
                .testTag("editor_new_label_input"),
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (newLabelInput.isNotEmpty()) {
              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .clickable { newLabelInput = "" },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Clear,
                  contentDescription = "Clear label input",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Box(
              modifier = Modifier.size(28.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Label,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .size(18.dp)
                  .testTag("editor_new_label_icon"),
              )
            }
          }
        }
      }
      LaunchedEffect(Unit) {
        try {
          newLabelFocusRequester.requestFocus()
          keyboardController?.show()
        } catch (_: Exception) {}
      }
    }
  }
}

@Composable
private fun ChecklistEditorRow(
  item: NoteChecklistItem,
  isBeingDragged: Boolean = false,
  dragOffsetY: Float = 0f,
  collapsedNestedCount: Int = 0,
  pendingFocusRequest: PendingChecklistItemFocusRequest? = null,
  onConsumeFocusRequest: (Long) -> Unit = {},
  onDragHandlePressedChange: (Boolean) -> Unit = {},
  onStartDrag: (Offset?) -> Unit = {},
  onDrag: (Offset, Offset?) -> Unit = { _, _ -> },
  onEndDrag: () -> Unit = {},
  onHeightMeasured: (Float) -> Unit = {},
  onToggleChecked: () -> Unit,
  onTextChange: (String) -> Unit,
  onSplitAtCursor: (String, Int, Int) -> Unit = { _, _, _ -> },
  onDelete: () -> Unit,
  checkedSuggestions: List<NoteChecklistItem> = emptyList(),
  onSelectCheckedSuggestion: (NoteChecklistItem) -> Unit = {},
) {
  val currentOnDragHandlePressedChange by rememberUpdatedState(onDragHandlePressedChange)
  val currentOnStartDrag by rememberUpdatedState(onStartDrag)
  val currentOnDrag by rememberUpdatedState(onDrag)
  val currentOnEndDrag by rememberUpdatedState(onEndDrag)
  val currentOnSplitAtCursor by rememberUpdatedState(onSplitAtCursor)
  val itemFocusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  var isInputFocused by remember(item.id) { mutableStateOf(false) }
  var hasTypedWhileFocused by remember(item.id) { mutableStateOf(false) }
  var dragHandleCoords by remember(item.id) { mutableStateOf<LayoutCoordinates?>(null) }
  var lastDownLocalOffset by remember(item.id) { mutableStateOf<Offset?>(null) }
  var textFieldValue by remember(item.id) {
    val initialCursor = if (pendingFocusRequest?.itemId == item.id) {
      pendingFocusRequest.cursorOffset.coerceIn(0, item.text.length)
    } else {
      item.text.length
    }
    mutableStateOf(
      TextFieldValue(
        text = item.text,
        selection = TextRange(initialCursor),
      ),
    )
  }
  if (textFieldValue.text != item.text) {
    val clampedStart = textFieldValue.selection.start.coerceIn(0, item.text.length)
    val clampedEnd = textFieldValue.selection.end.coerceIn(0, item.text.length)
    textFieldValue = TextFieldValue(
      text = item.text,
      selection = TextRange(clampedStart, clampedEnd),
    )
  }
  LaunchedEffect(item.id, pendingFocusRequest?.requestId) {
    if (pendingFocusRequest != null && pendingFocusRequest.itemId == item.id) {
      val targetCursor = pendingFocusRequest.cursorOffset.coerceIn(0, item.text.length)
      if (textFieldValue.selection != TextRange(targetCursor)) {
        textFieldValue = textFieldValue.copy(selection = TextRange(targetCursor))
      }
      runCatching { itemFocusRequester.requestFocus() }
      keyboardController?.show()
      onConsumeFocusRequest(pendingFocusRequest.requestId)
    }
  }
  val indentStartPadding = (item.indentLevel.coerceIn(0, MAX_CHECKLIST_INDENT_LEVEL) * CHECKLIST_INDENT_STEP_DP).dp

  Column(modifier = Modifier.fillMaxWidth()) {
    Surface(
      shape = CircleShape,
      color = if (isBeingDragged) {
        MaterialTheme.colorScheme.surfaceContainerHigh
      } else {
        Color.Transparent
      },
      tonalElevation = if (isBeingDragged) 4.dp else 0.dp,
      border = if (isBeingDragged) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
      } else {
        null
      },
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = indentStartPadding)
        .zIndex(if (isBeingDragged) 2f else 0f)
        .graphicsLayer {
          translationX = 0f
          translationY = if (isBeingDragged) dragOffsetY else 0f
        }
        .onGloballyPositioned { coords ->
          val height = coords.size.height.toFloat()
          if (height > 0f) {
            onHeightMeasured(height)
          }
        }
        .testTag("editor_checklist_row_${item.id}"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(width = 20.dp, height = 28.dp)
            .clip(CircleShape)
            .onGloballyPositioned { dragHandleCoords = it }
            .pointerInput(item.id) {
              awaitPointerEventScope {
                while (true) {
                  val event = awaitPointerEvent(PointerEventPass.Initial)
                  val firstNewDown = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                  if (firstNewDown != null) {
                    lastDownLocalOffset = firstNewDown.position
                  }
                  currentOnDragHandlePressedChange(event.changes.any { it.pressed })
                }
              }
            }
            .pointerInput(item.id) {
              var draggingThis = false
              try {
                detectDragGestures(
                  onDragStart = { startOffset ->
                    draggingThis = true
                    val initialLocalOffset = lastDownLocalOffset ?: startOffset
                    val startRootPos = dragHandleCoords
                      ?.takeIf { it.isAttached }
                      ?.localToRoot(initialLocalOffset)
                    currentOnStartDrag(startRootPos)
                  },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    val pointerRootPos = dragHandleCoords
                      ?.takeIf { it.isAttached }
                      ?.localToRoot(change.position)
                    currentOnDrag(dragAmount, pointerRootPos)
                  },
                  onDragEnd = {
                    draggingThis = false
                    lastDownLocalOffset = null
                    currentOnDragHandlePressedChange(false)
                    currentOnEndDrag()
                  },
                  onDragCancel = {
                    draggingThis = false
                    lastDownLocalOffset = null
                    currentOnDragHandlePressedChange(false)
                    currentOnEndDrag()
                  },
                )
              } finally {
                if (draggingThis) {
                  lastDownLocalOffset = null
                  currentOnDragHandlePressedChange(false)
                  currentOnEndDrag()
                }
              }
            }
            .testTag("editor_checklist_drag_${item.id}"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.DragHandle,
            contentDescription = "Drag to reorder or slide horizontally to nest item",
            tint = if (isBeingDragged) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            },
            modifier = Modifier.size(16.dp),
          )
        }

        Checkbox(
          checked = item.isChecked,
          onCheckedChange = { onToggleChecked() },
          modifier = Modifier
            .size(28.dp)
            .testTag("editor_checkbox_${item.id}"),
        )
        BasicTextField(
          value = textFieldValue,
          onValueChange = { updated ->
            if (updated.text.contains('\n') || updated.text.contains('\r')) {
              hasTypedWhileFocused = false
              val firstLine = updated.text
                .lineSequence()
                .firstOrNull()
                .orEmpty()
                .trimEnd()
              textFieldValue = TextFieldValue(
                text = firstLine,
                selection = TextRange(firstLine.length),
              )
              onTextChange(updated.text)
            } else {
              val textChanged = updated.text != textFieldValue.text
              textFieldValue = updated
              if (textChanged) {
                hasTypedWhileFocused = true
                onTextChange(updated.text)
              }
            }
          },
          keyboardActions = KeyboardActions(
            onAny = {
              hasTypedWhileFocused = false
              val minSel = minOf(textFieldValue.selection.start, textFieldValue.selection.end)
                .coerceIn(0, textFieldValue.text.length)
              val beforeText = textFieldValue.text.substring(0, minSel).trimEnd()
              val rawText = textFieldValue.text
              val selStart = textFieldValue.selection.start
              val selEnd = textFieldValue.selection.end
              textFieldValue = TextFieldValue(
                text = beforeText,
                selection = TextRange(beforeText.length),
              )
              currentOnSplitAtCursor(rawText, selStart, selEnd)
            },
          ),
          textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = if (item.isChecked) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurface
            },
            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
          ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier = Modifier
            .weight(1f)
            .focusRequester(itemFocusRequester)
            .onPreviewKeyEvent { keyEvent ->
              if (
                keyEvent.type == KeyEventType.KeyDown &&
                (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
              ) {
                hasTypedWhileFocused = false
                val minSel = minOf(textFieldValue.selection.start, textFieldValue.selection.end)
                  .coerceIn(0, textFieldValue.text.length)
                val beforeText = textFieldValue.text.substring(0, minSel).trimEnd()
                val rawText = textFieldValue.text
                val selStart = textFieldValue.selection.start
                val selEnd = textFieldValue.selection.end
                textFieldValue = TextFieldValue(
                  text = beforeText,
                  selection = TextRange(beforeText.length),
                )
                currentOnSplitAtCursor(rawText, selStart, selEnd)
                true
              } else {
                false
              }
            }
            .onFocusChanged { focusState ->
              isInputFocused = focusState.isFocused
              if (!focusState.isFocused) {
                hasTypedWhileFocused = false
              }
            }
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag("editor_checklist_text_${item.id}"),
        )
        if (isBeingDragged && collapsedNestedCount > 0) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
              .padding(horizontal = 4.dp)
              .testTag("editor_checklist_collapsed_badge_${item.id}"),
          ) {
            Text(
              text = "+$collapsedNestedCount",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.size(24.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Remove item",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }

    if (!item.isChecked && isInputFocused && hasTypedWhileFocused && checkedSuggestions.isNotEmpty()) {
      CheckedChecklistSuggestionsList(
        suggestions = checkedSuggestions,
        onSelectSuggestion = { suggestedItem ->
          hasTypedWhileFocused = false
          onSelectCheckedSuggestion(suggestedItem)
        },
        modifier = Modifier.padding(start = 28.dp + indentStartPadding, end = 0.dp, top = 2.dp, bottom = 4.dp),
      )
    }
  }
}

@Composable
private fun InlineChecklistAddRow(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val iconInteractionSource = remember { MutableInteractionSource() }
  val inputInteractionSource = remember { MutableInteractionSource() }
  Row(
    modifier = modifier
      .fillMaxWidth()
      .testTag("editor_checklist_inline_add_row"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Spacer(modifier = Modifier.width(20.dp))
    Box(
      modifier = Modifier
        .size(28.dp)
        .clickable(
          interactionSource = iconInteractionSource,
          indication = null,
          onClick = onClick,
        )
        .testTag("editor_checklist_inline_add_icon"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Default.Add,
        contentDescription = "Add checklist item",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
    Box(
      modifier = Modifier
        .weight(1f)
        .clickable(
          interactionSource = inputInteractionSource,
          indication = null,
          onClick = onClick,
        )
        .padding(horizontal = 2.dp, vertical = 4.dp)
        .testTag("editor_checklist_inline_add_input"),
      contentAlignment = Alignment.CenterStart,
    ) {
      Text(
        text = "",
        style = MaterialTheme.typography.bodyLarge,
      )
    }
    Spacer(modifier = Modifier.width(24.dp))
  }
}

@Composable
private fun CheckedChecklistItemsSheet(
  draft: NoteItem,
  onDraftChange: (NoteItem) -> Unit,
  onDismiss: () -> Unit,
) {
  val checkedItems = draft.checkedItems
  val scrollState = rememberScrollState()
  val haptic = LocalHapticFeedback.current
  val currentDraft by rememberUpdatedState(draft)
  val currentOnDraftChange by rememberUpdatedState(onDraftChange)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("editor_checked_items_sheet"),
  ) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "${checkedItems.size} checked",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnDraftChange(NotesEngine.uncheckAllItems(currentDraft))
          },
          modifier = Modifier
            .size(36.dp)
            .testTag("editor_uncheck_all_button"),
        ) {
          Icon(
            imageVector = Icons.Default.CheckBoxOutlineBlank,
            contentDescription = "Uncheck all",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnDraftChange(NotesEngine.deleteCheckedItems(currentDraft))
          },
          modifier = Modifier
            .size(36.dp)
            .testTag("editor_delete_checked_button"),
        ) {
          Icon(
            imageVector = Icons.Default.DeleteSweep,
            contentDescription = "Delete checked",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(32.dp)
            .testTag("editor_checked_items_close"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close checked items",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      checkedItems.forEach { item ->
        key(item.id) {
          ChecklistEditorRow(
            item = item,
            onToggleChecked = {
              val base = currentDraft
              currentOnDraftChange(
                base.copy(
                  checklistItems = base.checklistItems.map {
                    if (it.id == item.id) it.copy(isChecked = !it.isChecked) else it
                  },
                ),
              )
            },
            onTextChange = { updatedText ->
              val result = NotesEngine.editChecklistItemText(currentDraft, item.id, updatedText)
              currentOnDraftChange(result.note)
            },
            onSplitAtCursor = { currentText, selStart, selEnd ->
              val result = NotesEngine.splitChecklistItemAtCursor(
                note = currentDraft,
                itemId = item.id,
                selectionStart = selStart,
                selectionEnd = selEnd,
                currentText = currentText,
              )
              currentOnDraftChange(result.note)
            },
            onDelete = {
              val base = currentDraft
              currentOnDraftChange(
                base.copy(
                  checklistItems = base.checklistItems.filterNot { it.id == item.id },
                ),
              )
            },
          )
        }
      }
    }
  }
}

