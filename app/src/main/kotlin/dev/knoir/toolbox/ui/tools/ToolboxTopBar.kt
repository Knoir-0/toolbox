package dev.knoir.toolbox.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import dev.knoir.toolbox.ui.theme.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import dev.knoir.toolbox.ui.main.Tool
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Shared controller for the unified two-tab Settings overlay (Tool Settings + Global Settings).
 *
 * Individual tool screens can register tool-specific settings sections via [RegisterToolSettings],
 * and any toolbar or corner gear button opens the overlay via [LocalOpenToolboxSettings].
 */
class ToolboxSettingsController {
  var isOpen by mutableStateOf(false)
    private set

  var activeTool by mutableStateOf<Tool?>(null)
    private set

  var initialTab by mutableIntStateOf(0)
    private set

  private val registeredToolSettings = mutableStateMapOf<Tool, @Composable () -> Unit>()
  private val toolDataVersions = mutableStateMapOf<Tool, Int>()

  fun open(tool: Tool, initialTabIndex: Int = 0) {
    activeTool = tool
    initialTab = initialTabIndex.coerceIn(0, 1)
    isOpen = true
  }

  fun close() {
    isOpen = false
  }

  fun registerToolSettings(tool: Tool, content: @Composable () -> Unit) {
    registeredToolSettings[tool] = content
  }

  fun unregisterToolSettings(tool: Tool, content: @Composable () -> Unit) {
    if (registeredToolSettings[tool] === content) {
      registeredToolSettings.remove(tool)
    }
  }

  fun getToolSettingsContent(tool: Tool): (@Composable () -> Unit)? = registeredToolSettings[tool]

  /**
   * Monotonic revision counter for [tool]'s persisted data/preferences.
   * Keying the mounted tool screen on this value forces a clean reload immediately after a
   * per-tool restore or reset while the Settings overlay is open.
   */
  fun dataVersionFor(tool: Tool): Int = toolDataVersions[tool] ?: 0

  fun notifyToolDataChanged(tool: Tool) {
    toolDataVersions[tool] = (toolDataVersions[tool] ?: 0) + 1
  }

  fun notifyToolsDataChanged(tools: Iterable<Tool>) {
    tools.forEach { notifyToolDataChanged(it) }
  }
}

val LocalToolboxSettingsController = compositionLocalOf<ToolboxSettingsController?> { null }
val LocalOpenToolboxSettings = compositionLocalOf<(() -> Unit)?> { null }

/**
 * Registers tool-specific settings UI to be shown in the Tool Settings tab of the unified
 * Settings view whenever [tool] is active. Automatically unregisters when [tool] leaves composition.
 */
@Composable
fun RegisterToolSettings(
  tool: Tool,
  content: @Composable () -> Unit,
) {
  val controller = LocalToolboxSettingsController.current ?: return
  val latestContent by rememberUpdatedState(content)
  val stableContent: @Composable () -> Unit = remember(tool) {
    { latestContent() }
  }
  DisposableEffect(controller, tool, stableContent) {
    controller.registerToolSettings(tool, stableContent)
    onDispose {
      controller.unregisterToolSettings(tool, stableContent)
    }
  }
}

/**
 * Compact top-right corner Settings button for full-canvas tools that intentionally omit
 * [ToolboxTopBar] (e.g. Ruler, Metronome, Good, root Colors, Gamepad).
 */
@Composable
fun ToolboxCornerSettingsButton(
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
  iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  contentDescription: String = "Settings",
  testTag: String = "action_open_toolbox_settings",
  onClick: (() -> Unit)? = null,
) {
  val openSettings = onClick ?: LocalOpenToolboxSettings.current ?: return
  val haptic = LocalHapticFeedback.current
  Surface(
    onClick = {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      openSettings()
    },
    shape = CircleShape,
    color = containerColor,
    tonalElevation = 2.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    modifier = modifier
      .size(36.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      Icon(
        imageVector = Icons.Default.Settings,
        contentDescription = contentDescription,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

/**
 * Configuration state for the integrated expanding search bar inside [ToolboxTopBar].
 * When provided, a Search icon button is rendered at the very far right of the toolbar,
 * and activating search expands a full-width search bar from the right edge without resizing the toolbar.
 */
data class ToolboxTopBarSearchState(
  val isActive: Boolean,
  val query: String,
  val onQueryChange: (String) -> Unit,
  val onOpenSearch: () -> Unit,
  val onCloseSearch: () -> Unit,
  val onClearQuery: () -> Unit = { onQueryChange("") },
  val placeholder: String = "Search...",
  val searchContentDescription: String = "Search",
  val closeContentDescription: String = "Close search",
  val clearContentDescription: String = "Clear search",
  val toggleButtonTestTag: String = "action_toggle_search",
  val searchBarTestTag: String = "toolbar_search_bar",
  val closeButtonTestTag: String = "action_close_search",
  val inputTestTag: String = "search_input",
  val clearButtonTestTag: String = "action_clear_search",
  val onSearchImeAction: (() -> Unit)? = null,
)

/**
 * Configuration state for the multi-selection mode inside [ToolboxTopBar].
 */
data class ToolboxTopBarSelectionState(
  val selectedCount: Int,
  val totalCount: Int,
  val onToggleSelectAll: () -> Unit,
  val onCloseSelection: () -> Unit,
  val rowTestTag: String? = null,
  val closeButtonTestTag: String = "action_close_selection",
  val selectAllRowTestTag: String = "action_select_all_checkbox",
  val checkboxTestTag: String? = null,
  val countTextTestTag: String? = null,
  val actions: @Composable RowScope.() -> Unit,
)

/**
 * Unified 68.dp top toolbar used across Toolbox screens.
 *
 * Follows DESIGN_LANGUAGE.md Section 5.1, 5.5, and 5.7:
 * - Fixed 68.dp height so transitioning between normal, search, and multi-select states never resizes the bar.
 * - 40.dp circular primaryContainer icon badge with 20.dp primary-tinted icon at root level.
 * - Plain 36.dp IconButton with ArrowBack (onSurface tint, no circular container) when navigating back/up.
 * - Title (titleLarge, Bold, onSurface) + Subtext (bodySmall, onSurfaceVariant).
 * - Custom trailing actions followed by the Search icon button at the very far right.
 * - Integrated horizontal expanding search bar (from Alignment.End) and multi-selection bar.
 */
@Composable
fun ToolboxTopBar(
  title: String,
  subtext: String?,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  badgeIconTint: Color = MaterialTheme.colorScheme.primary,
  subtextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  onNavigateBack: (() -> Unit)? = null,
  backContentDescription: String = "Back",
  backButtonTestTag: String = "action_navigate_back",
  additionalBackButtonTestTag: String? = null,
  leadingRowModifier: Modifier = Modifier,
  titleTestTag: String? = null,
  subtextTestTag: String? = null,
  searchState: ToolboxTopBarSearchState? = null,
  selectionState: ToolboxTopBarSelectionState? = null,
  showSettingsAction: Boolean = onNavigateBack == null,
  onOpenSettings: (() -> Unit)? = null,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val focusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  val haptic = LocalHapticFeedback.current
  val resolvedOpenSettings = onOpenSettings ?: LocalOpenToolboxSettings.current
  val isSearchActive = searchState?.isActive == true
  val isSelectionMode = selectionState != null

  if (searchState != null) {
    LaunchedEffect(isSearchActive) {
      if (isSearchActive) {
        runCatching { focusRequester.requestFocus() }
        delay(80)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
      } else {
        keyboardController?.hide()
      }
    }
  }

  Surface(
    color = containerColor,
    tonalElevation = 1.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(68.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      if (selectionState != null) {
        ToolboxMultiSelectBarRow(selectionState = selectionState)
      } else {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .then(leadingRowModifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (onNavigateBack != null) {
              Box(
                modifier = if (additionalBackButtonTestTag != null) {
                  Modifier.testTag(additionalBackButtonTestTag)
                } else {
                  Modifier
                },
              ) {
                IconButton(
                  onClick = onNavigateBack,
                  modifier = Modifier
                    .size(36.dp)
                    .testTag(backButtonTestTag),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = backContentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            } else {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(badgeContainerColor),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  tint = badgeIconTint,
                  modifier = Modifier.size(20.dp),
                )
              }
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (titleTestTag != null) Modifier.testTag(titleTestTag) else Modifier,
              )
              if (!subtext.isNullOrEmpty()) {
                Text(
                  text = subtext,
                  style = MaterialTheme.typography.bodySmall,
                  color = subtextColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = if (subtextTestTag != null) Modifier.testTag(subtextTestTag) else Modifier,
                )
              }
            }
          }

          if (!isSearchActive) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              actions()

              if (searchState != null) {
                IconButton(
                  onClick = searchState.onOpenSearch,
                  modifier = Modifier
                    .size(36.dp)
                    .testTag(searchState.toggleButtonTestTag),
                ) {
                  Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = searchState.searchContentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              if (showSettingsAction && resolvedOpenSettings != null) {
                IconButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    resolvedOpenSettings()
                  },
                  modifier = Modifier
                    .size(36.dp)
                    .testTag("action_open_toolbox_settings"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }

      if (searchState != null) {
        AnimatedVisibility(
          visible = isSearchActive && !isSelectionMode,
          enter = fadeIn(animationSpec = tween(220)) + expandHorizontally(
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioNoBouncy,
              stiffness = Spring.StiffnessMediumLow,
            ),
            expandFrom = Alignment.End,
          ),
          exit = fadeOut(animationSpec = tween(180)) + shrinkHorizontally(
            animationSpec = tween(200),
            shrinkTowards = Alignment.End,
          ),
          modifier = Modifier.matchParentSize(),
        ) {
          Surface(
            modifier = Modifier
              .fillMaxSize()
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
              )
              .testTag(searchState.searchBarTestTag),
            color = containerColor,
            tonalElevation = 2.dp,
          ) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = searchState.onCloseSearch,
                modifier = Modifier.testTag(searchState.closeButtonTestTag),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = searchState.closeContentDescription,
                  tint = MaterialTheme.colorScheme.onSurface,
                )
              }

              TextField(
                value = searchState.query,
                onValueChange = searchState.onQueryChange,
                placeholder = {
                  Text(
                    text = searchState.placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                  color = MaterialTheme.colorScheme.onSurface,
                ),
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = Color.Transparent,
                  unfocusedContainerColor = Color.Transparent,
                  disabledContainerColor = Color.Transparent,
                  focusedIndicatorColor = Color.Transparent,
                  unfocusedIndicatorColor = Color.Transparent,
                  disabledIndicatorColor = Color.Transparent,
                ),
                trailingIcon = {
                  if (searchState.query.isNotEmpty()) {
                    IconButton(
                      onClick = searchState.onClearQuery,
                      modifier = Modifier.testTag(searchState.clearButtonTestTag),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = searchState.clearContentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                  onSearch = {
                    if (searchState.onSearchImeAction != null) {
                      searchState.onSearchImeAction.invoke()
                    } else {
                      keyboardController?.hide()
                    }
                  },
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .focusRequester(focusRequester)
                  .testTag(searchState.inputTestTag),
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Shared Multi-Selection toolbar row matching FilesScreen's design language (Section 5.5).
 */
@Composable
fun ToolboxMultiSelectBarRow(
  selectionState: ToolboxTopBarSelectionState,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 8.dp)
      .then(
        if (selectionState.rowTestTag != null) {
          Modifier.testTag(selectionState.rowTestTag)
        } else {
          Modifier
        }
      ),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f, fill = false),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      IconButton(
        onClick = selectionState.onCloseSelection,
        modifier = Modifier
          .size(36.dp)
          .testTag(selectionState.closeButtonTestTag),
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Exit selection",
          tint = MaterialTheme.colorScheme.onSurface,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = selectionState.onToggleSelectAll)
          .padding(horizontal = 4.dp, vertical = 4.dp)
          .testTag(selectionState.selectAllRowTestTag),
      ) {
        Checkbox(
          checked = selectionState.totalCount > 0 && selectionState.selectedCount == selectionState.totalCount,
          onCheckedChange = { selectionState.onToggleSelectAll() },
          colors = CheckboxDefaults.colors(
            checkedColor = MaterialTheme.colorScheme.primary,
          ),
          modifier = Modifier
            .size(32.dp)
            .then(
              if (selectionState.checkboxTestTag != null) {
                Modifier.testTag(selectionState.checkboxTestTag)
              } else {
                Modifier
              }
            ),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "${selectionState.selectedCount} selected",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = if (selectionState.countTextTestTag != null) {
            Modifier.testTag(selectionState.countTextTestTag)
          } else {
            Modifier
          },
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      content = selectionState.actions,
    )
  }
}

/**
 * Toolbar button that cycles a tool's presentation mode through:
 * List view ([Icons.AutoMirrored.Filled.ViewList]) -> [minColumns]-column grid -> ... -> [maxColumns]-column grid -> List view.
 *
 * When in List view ([isListView] == true), displays the list icon ([Icons.AutoMirrored.Filled.ViewList]).
 * When in Grid/Card/Tile view ([isListView] == false), displays the current [columnsPerRow] count centered inside
 * an underlaid [Icons.Default.Fullscreen] corner-bracket frame.
 */
@Composable
fun ToolboxViewModeCycleButton(
  isListView: Boolean,
  columnsPerRow: Int,
  minColumns: Int = 2,
  maxColumns: Int,
  onSelectListView: () -> Unit,
  onSelectGridColumns: (Int) -> Unit,
  modifier: Modifier = Modifier,
  buttonTestTag: String = "action_toggle_view_mode",
  countTestTag: String? = null,
  listContentDescription: String = "List view",
  gridContentDescription: String = "$columnsPerRow per row",
  tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
  val safeMin = minColumns.coerceAtLeast(1)
  val safeMax = maxColumns.coerceAtLeast(safeMin)
  val coercedColumns = columnsPerRow.coerceIn(safeMin, safeMax)
  val cycleViewMode = {
    if (isListView) {
      onSelectGridColumns(safeMin)
    } else if (coercedColumns < safeMax) {
      onSelectGridColumns(coercedColumns + 1)
    } else {
      onSelectListView()
    }
  }

  Box(
    modifier = modifier.testTag(buttonTestTag),
    contentAlignment = Alignment.Center,
  ) {
    IconButton(
      onClick = cycleViewMode,
      modifier = Modifier
        .then(
          if (!isListView && countTestTag != null) {
            Modifier.testTag(countTestTag)
          } else {
            Modifier
          }
        )
        .semantics {
          this.contentDescription = if (isListView) listContentDescription else gridContentDescription
        },
    ) {
      if (isListView) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ViewList,
          contentDescription = null,
          tint = tint,
        )
      } else {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Default.Fullscreen,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(26.dp),
          )
          Text(
            text = coercedColumns.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 11.sp,
              lineHeight = 11.sp,
            ),
            fontWeight = FontWeight.ExtraBold,
            color = tint,
          )
        }
      }
    }
  }
}

/**
 * Pinch-to-zoom gesture modifier that adjusts the number of tiles per row between [minColumns] and [maxColumns],
 * and optionally transitions seamlessly between List view (1 column) and Grid view ([minColumns]..[maxColumns] columns)
 * when [onSelectListView] is provided.
 *
 * - Pinching in (two fingers moving closer together) transitions from List view (1 column) into a [minColumns]-column
 *   Grid view, and further pinching in increases the number of columns per row up to [maxColumns].
 * - Pinching out (two fingers spreading apart) decreases the number of columns per row down to [minColumns],
 *   and further pinching out transitions into List view (1 column) when [onSelectListView] is provided.
 */
@Composable
fun Modifier.pinchToChangeColumns(
  enabled: Boolean = true,
  isListView: Boolean = false,
  columnsPerRow: Int,
  minColumns: Int,
  maxColumns: Int,
  onColumnsChange: (Int) -> Unit,
  onSelectListView: (() -> Unit)? = null,
): Modifier {
  val safeMin = minColumns.coerceAtLeast(1)
  val safeMax = maxColumns.coerceAtLeast(safeMin)
  val currentIsListView by rememberUpdatedState(isListView)
  val currentColumnsState by rememberUpdatedState(columnsPerRow)
  val currentOnColumnsChange by rememberUpdatedState(onColumnsChange)
  val currentOnSelectListView by rememberUpdatedState(onSelectListView)
  return this.pointerInput(enabled, safeMin, safeMax) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
      var cumulativeZoom = 1f
      val supportsListTransition = currentOnSelectListView != null
      var liveSlot = if (supportsListTransition && currentIsListView) {
        1
      } else {
        currentColumnsState.coerceIn(safeMin, safeMax)
      }
      var multiTouchStarted = false

      do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val pressedCount = event.changes.count { it.pressed }
        if (pressedCount >= 2) {
          if (!multiTouchStarted) {
            multiTouchStarted = true
            cumulativeZoom = 1f
            liveSlot = if (currentOnSelectListView != null && currentIsListView) {
              1
            } else {
              currentColumnsState.coerceIn(safeMin, safeMax)
            }
          }
          val zoomChange = event.calculateZoom()
          if (zoomChange != 1f && zoomChange > 0f && !zoomChange.isNaN()) {
            cumulativeZoom *= zoomChange

            // Pinching in (fingers moving closer, zoom < 1f) -> transition List (1) -> safeMin -> ... -> safeMax
            while (cumulativeZoom <= 0.82f) {
              val nextSlot = if (liveSlot < safeMin) {
                safeMin
              } else {
                (liveSlot + 1).coerceIn(safeMin, safeMax)
              }
              if (nextSlot != liveSlot) {
                liveSlot = nextSlot
                currentOnColumnsChange(nextSlot)
              }
              cumulativeZoom /= 0.82f
            }

            // Pinching out (fingers spreading apart, zoom > 1f) -> decrease safeMax -> ... -> safeMin -> List (1)
            val effectiveMinSlot = if (currentOnSelectListView != null) 1 else safeMin
            while (cumulativeZoom >= 1.22f) {
              val nextSlot = if (liveSlot <= safeMin) {
                effectiveMinSlot
              } else {
                (liveSlot - 1).coerceIn(safeMin, safeMax)
              }
              if (nextSlot != liveSlot) {
                liveSlot = nextSlot
                if (nextSlot < safeMin) {
                  currentOnSelectListView?.invoke()
                } else {
                  currentOnColumnsChange(nextSlot)
                }
              }
              cumulativeZoom /= 1.22f
            }

            event.changes.forEach { it.consume() }
          }
        } else {
          multiTouchStarted = false
          cumulativeZoom = 1f
        }
      } while (event.changes.any { it.pressed })
    }
  }
}

/**
 * Masks the right edge of a horizontally scrolling pill row so pills smoothly fade into the
 * background as they slide toward the floating [# per row] and [Sort/Filter] buttons, and are
 * completely transparent directly underneath and between the floating buttons.
 *
 * Place this modifier BEFORE `.horizontalScroll(...)` on the pill Row so the fade zone remains
 * anchored to the right edge of the viewport while pills scroll.
 */
fun Modifier.fadingPillRowUnderFloatingControls(
  hasColumnsButton: Boolean,
  fadeWidth: Dp = 32.dp,
  extraControlButtonsCount: Int = 0,
): Modifier = this
  .graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
  }
  .drawWithContent {
    drawContent()
    val baseOccupiedWidth = if (hasColumnsButton) 86.dp else 46.dp
    val controlsOccupiedWidthPx = (baseOccupiedWidth + (extraControlButtonsCount * 40).dp).toPx()
    val fadeWidthPx = fadeWidth.toPx()
    val fadeEndPx = (size.width - controlsOccupiedWidthPx + 2.dp.toPx()).coerceAtLeast(0f)
    val fadeStartPx = (fadeEndPx - fadeWidthPx).coerceAtLeast(0f)
    if (size.width > 0f && fadeEndPx > 0f) {
      val startFraction = (fadeStartPx / size.width).coerceIn(0f, 1f)
      val endFraction = (fadeEndPx / size.width).coerceIn(startFraction, 1f)
      drawRect(
        brush = Brush.horizontalGradient(
          0f to Color.Black,
          startFraction to Color.Black,
          endFraction to Color.Transparent,
          1f to Color.Transparent,
        ),
        blendMode = BlendMode.DstIn,
      )
    }
  }

/**
 * Shared horizontal pill navigation / filter bar component (`Section 5.4` of `DESIGN_LANGUAGE.md`).
 *
 * Enforces consistent pill bar styling across all tools that display a horizontal row of navigation
 * or filter pills beneath [ToolboxTopBar] (or inside a search catalog overlay):
 * - Horizontally scrollable [Row] with `12.dp` horizontal padding (`6.dp` top/bottom padding) and `8.dp` pill spacing.
 * - Optional pinned floating right-edge control slot ([floatingControls]) with automatic offscreen `BlendMode.DstIn`
 *   alpha-fade masking ([fadingPillRowUnderFloatingControls]) so scrolling pills smoothly dissolve under the leading
 *   edge of the fixed buttons without painting an opaque solid-color scrim over gradients or background textures.
 * - Optional [overlayContent] slot inside the outer [Box] for drag-and-drop ghost pills.
 */
@Composable
fun ToolboxPillNavigationBar(
  modifier: Modifier = Modifier,
  barTestTag: String? = null,
  rowTestTag: String? = null,
  floatingControlsTestTag: String? = null,
  scrollState: ScrollState = rememberScrollState(),
  scrollEnabled: Boolean = true,
  floatingButtonsCount: Int = 0,
  startPadding: Dp = 12.dp,
  endPadding: Dp = when {
    floatingButtonsCount <= 0 -> 12.dp
    else -> (16 + floatingButtonsCount * 40).dp
  },
  verticalPadding: Dp = 6.dp,
  pillSpacing: Dp = 8.dp,
  floatingControls: (@Composable RowScope.() -> Unit)? = null,
  overlayContent: (@Composable BoxScope.() -> Unit)? = null,
  pills: @Composable RowScope.() -> Unit,
) {
  val hasFloatingControls = floatingControls != null && floatingButtonsCount > 0
  Box(
    modifier = modifier
      .fillMaxWidth()
      .then(if (barTestTag != null) Modifier.testTag(barTestTag) else Modifier),
    contentAlignment = Alignment.CenterStart,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .then(
          if (hasFloatingControls) {
            Modifier.fadingPillRowUnderFloatingControls(
              hasColumnsButton = floatingButtonsCount >= 2,
              extraControlButtonsCount = (floatingButtonsCount - 2).coerceAtLeast(0),
            )
          } else {
            Modifier
          }
        )
        .horizontalScroll(scrollState, enabled = scrollEnabled)
        .padding(
          start = startPadding,
          end = endPadding,
          top = verticalPadding,
          bottom = verticalPadding,
        )
        .then(if (rowTestTag != null) Modifier.testTag(rowTestTag) else Modifier),
      horizontalArrangement = Arrangement.spacedBy(pillSpacing),
      verticalAlignment = Alignment.CenterVertically,
      content = pills,
    )

    if (floatingControls != null) {
      Row(
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .padding(end = 12.dp)
          .zIndex(10f)
          .then(
            if (floatingControlsTestTag != null) {
              Modifier.testTag(floatingControlsTestTag)
            } else {
              Modifier
            }
          ),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = floatingControls,
      )
    }

    if (overlayContent != null) {
      overlayContent()
    }
  }
}

/**
 * Standard pill item inside [ToolboxPillNavigationBar].
 *
 * Enforces the unified `RoundedCornerShape(20.dp)` geometry, `labelMedium` typography
 * (`FontWeight.Bold` when selected, `FontWeight.Medium` when unselected), `16.dp` leading icon size,
 * and `primaryContainer` / `onPrimaryContainer` / `primary` color tokens across all tools.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolboxPillNavigationItem(
  selected: Boolean,
  onClick: () -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: ImageVector? = null,
  leadingIconContent: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  testTag: String? = null,
) {
  val pillShape = if (currentHexagonIconButtons()) {
    HorizontalHexagonShape
  } else {
    RoundedCornerShape(20.dp)
  }
  val bringIntoViewRequester = remember { BringIntoViewRequester() }
  var pillSize by remember { mutableStateOf(IntSize.Zero) }
  val density = LocalDensity.current
  var wasSelected by remember { mutableStateOf(selected) }
  LaunchedEffect(selected) {
    if (selected && !wasSelected) {
      val clearancePx = with(density) { 48.dp.toPx() }
      val targetRect = if (pillSize.width > 0 && pillSize.height > 0) {
        Rect(
          left = -clearancePx,
          top = 0f,
          right = pillSize.width.toFloat() + clearancePx,
          bottom = pillSize.height.toFloat(),
        )
      } else {
        null
      }
      bringIntoViewRequester.bringIntoView(targetRect)
    }
    wasSelected = selected
  }

  FilterChip(
    selected = selected,
    onClick = onClick,
    enabled = enabled,
    shape = pillShape,
    leadingIcon = when {
      leadingIconContent != null -> leadingIconContent
      leadingIcon != null -> {
        {
          Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      else -> null
    },
    trailingIcon = trailingIcon,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
      selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
      selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ),
    modifier = modifier
      .bringIntoViewRequester(bringIntoViewRequester)
      .onSizeChanged { pillSize = it }
      .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  )
}

/**
 * Horizontal swipe gesture modifier that switches between views or filter categories
 * controlled by a [ToolboxPillNavigationBar] (`Section 5.4` of `DESIGN_LANGUAGE.md`).
 *
 * - Swiping left (finger moving right-to-left) advances to the next pill view ([onSwipeToNext]).
 * - Swiping right (finger moving left-to-right) returns to the previous pill view ([onSwipeToPrevious]).
 * - Bubbles gestures upwards from all child elements that do not handle horizontal swipes (including clickable
 *   cards, list/grid items, buttons, text, and non-scrolling or boundary-resting horizontal scroll rows via
 *   [NestedScrollConnection]), while yielding to child sliders, swipe-to-dismiss rows, active horizontal
 *   scrollables, vertical scrolling, and two-finger pinch-to-zoom.
 */
@Composable
fun Modifier.swipeToSwitchPillView(
  enabled: Boolean = true,
  canSwipeToPrevious: Boolean = true,
  canSwipeToNext: Boolean = true,
  onSwipeToPrevious: () -> Unit,
  onSwipeToNext: () -> Unit,
): Modifier {
  val currentCanSwipeToPrevious by rememberUpdatedState(canSwipeToPrevious)
  val currentCanSwipeToNext by rememberUpdatedState(canSwipeToNext)
  val currentOnSwipeToPrevious by rememberUpdatedState(onSwipeToPrevious)
  val currentOnSwipeToNext by rememberUpdatedState(onSwipeToNext)
  val density = LocalDensity.current

  val minLockSlopPx = with(density) { 8.dp.toPx() }
  val commitDistancePx = with(density) { 48.dp.toPx() }
  val minFlingDistancePx = with(density) { 24.dp.toPx() }
  val flingVelocityPx = with(density) { 320.dp.toPx() }

  val nestedSwipeState = remember {
    object {
      var childConsumedAnyScroll = false
      var unconsumedDx = 0f
      var unconsumedDy = 0f

      fun reset() {
        childConsumedAnyScroll = false
        unconsumedDx = 0f
        unconsumedDy = 0f
      }
    }
  }

  val nestedScrollConnection = remember(enabled, commitDistancePx, minFlingDistancePx, flingVelocityPx) {
    object : NestedScrollConnection {
      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (!enabled || source != NestedScrollSource.UserInput) return Offset.Zero
        if (abs(consumed.x) > 0.5f || abs(consumed.y) > 0.5f) {
          nestedSwipeState.childConsumedAnyScroll = true
          return Offset.Zero
        }
        if (!nestedSwipeState.childConsumedAnyScroll) {
          nestedSwipeState.unconsumedDx += available.x
          nestedSwipeState.unconsumedDy += available.y
          if (abs(nestedSwipeState.unconsumedDx) > abs(nestedSwipeState.unconsumedDy) * 1.25f) {
            val swipingNext = nestedSwipeState.unconsumedDx < 0f
            val swipingPrev = nestedSwipeState.unconsumedDx > 0f
            if ((swipingNext && currentCanSwipeToNext) || (swipingPrev && currentCanSwipeToPrevious)) {
              return Offset(x = available.x, y = 0f)
            }
          }
        }
        return Offset.Zero
      }

      override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        val dx = nestedSwipeState.unconsumedDx
        val dy = nestedSwipeState.unconsumedDy
        val childScrolled = nestedSwipeState.childConsumedAnyScroll
        nestedSwipeState.reset()

        if (!enabled || childScrolled || abs(dx) <= abs(dy) * 1.25f) {
          return Velocity.Zero
        }

        val triggeredNext = currentCanSwipeToNext &&
          (dx <= -commitDistancePx || (dx <= -minFlingDistancePx && available.x <= -flingVelocityPx))
        val triggeredPrev = currentCanSwipeToPrevious &&
          (dx >= commitDistancePx || (dx >= minFlingDistancePx && available.x >= flingVelocityPx))

        return when {
          triggeredNext -> {
            currentOnSwipeToNext()
            Velocity(x = available.x, y = 0f)
          }
          triggeredPrev -> {
            currentOnSwipeToPrevious()
            Velocity(x = available.x, y = 0f)
          }
          else -> Velocity.Zero
        }
      }
    }
  }

  return this
    .then(if (enabled) Modifier.nestedScroll(nestedScrollConnection) else Modifier)
    .pointerInput(enabled) {
      if (!enabled) return@pointerInput

      awaitEachGesture {
        // Use requireUnconsumed = false and do NOT abort if down.isConsumed is true:
        // clickable / combinedClickable cards, list rows, and buttons always consume DOWN on press,
        // while leaving horizontal MOVE events unconsumed so they bubble up here on PointerEventPass.Main.
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
        nestedSwipeState.reset()

        val pointerId = down.id
        val touchSlop = maxOf(viewConfiguration.touchSlop, with(density) { 10.dp.toPx() })
        val lockSlop = maxOf(touchSlop * 1.1f, minLockSlopPx)
        val velocityTracker = VelocityTracker()
        velocityTracker.addPointerInputChange(down)

        var totalDx = 0f
        var totalDy = 0f
        var lockedHorizontal = false

        while (true) {
          val event = awaitPointerEvent(PointerEventPass.Main)
          val pressedCount = event.changes.count { it.pressed }
          if (pressedCount > 1) {
            return@awaitEachGesture
          }

          val change = event.changes.firstOrNull { it.id == pointerId } ?: return@awaitEachGesture
          velocityTracker.addPointerInputChange(change)
          val isUp = change.changedToUpIgnoreConsumed()

          if (!lockedHorizontal && !isUp && change.isConsumed) {
            // A child component with its own drag/scroll handler (e.g. Slider, SwipeToDismissBox,
            // horizontalScroll, or vertical LazyColumn scroll) consumed the movement first.
            return@awaitEachGesture
          }

          val delta = change.positionChange()
          totalDx += delta.x
          totalDy += delta.y

          if (!lockedHorizontal) {
            if (abs(totalDy) > touchSlop && abs(totalDy) >= abs(totalDx) * 0.85f) {
              return@awaitEachGesture
            }
            if (abs(totalDx) > lockSlop && abs(totalDx) > abs(totalDy) * 1.25f) {
              val swipingNext = totalDx < 0f
              val swipingPrev = totalDx > 0f
              if ((swipingNext && !currentCanSwipeToNext) || (swipingPrev && !currentCanSwipeToPrevious)) {
                return@awaitEachGesture
              }
              lockedHorizontal = true
              change.consume()
            }
          } else {
            change.consume()
          }

          if (isUp) {
            if (lockedHorizontal) {
              val velocityX = velocityTracker.calculateVelocity().x
              if (
                currentCanSwipeToNext &&
                (totalDx <= -commitDistancePx || (totalDx <= -minFlingDistancePx && velocityX <= -flingVelocityPx))
              ) {
                currentOnSwipeToNext()
              } else if (
                currentCanSwipeToPrevious &&
                (totalDx >= commitDistancePx || (totalDx >= minFlingDistancePx && velocityX >= flingVelocityPx))
              ) {
                currentOnSwipeToPrevious()
              }
            }
            return@awaitEachGesture
          }
        }
      }
    }
}

/**
 * Convenience overload of [swipeToSwitchPillView] that switches horizontally across an ordered list of
 * pill items ([items]) based on the currently active [selectedItem].
 */
@Composable
fun <T> Modifier.swipeToSwitchPillView(
  items: List<T>,
  selectedItem: T,
  enabled: Boolean = true,
  performHaptic: Boolean = true,
  onFallbackSwipeToPrevious: (() -> Unit)? = null,
  onFallbackSwipeToNext: (() -> Unit)? = null,
  onSelectItem: (T) -> Unit,
): Modifier {
  val haptic = LocalHapticFeedback.current
  val currentIndex = items.indexOf(selectedItem)
  val hasPrev = currentIndex > 0
  val hasNext = currentIndex >= 0 && currentIndex < items.lastIndex

  return this.swipeToSwitchPillView(
    enabled = enabled && items.size > 1 && currentIndex >= 0,
    canSwipeToPrevious = hasPrev || onFallbackSwipeToPrevious != null,
    canSwipeToNext = hasNext || onFallbackSwipeToNext != null,
    onSwipeToPrevious = {
      if (hasPrev) {
        if (performHaptic) {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onSelectItem(items[currentIndex - 1])
      } else {
        onFallbackSwipeToPrevious?.invoke()
      }
    },
    onSwipeToNext = {
      if (hasNext) {
        if (performHaptic) {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onSelectItem(items[currentIndex + 1])
      } else {
        onFallbackSwipeToNext?.invoke()
      }
    },
  )
}

/**
 * Shared horizontally paginated container ([HorizontalPager]) synchronized with a [ToolboxPillNavigationBar]
 * (`Section 5.4` of `DESIGN_LANGUAGE.md`).
 *
 * Renders each pill's view on its own horizontal page (`pageContent(item)`) so swiping horizontally anywhere
 * across the tool's content (clickable cards, lists, grids, buttons, or background) smoothly slides the views
 * 1:1 with the user's finger and snaps between pages, while yielding to child sliders, swipe-to-dismiss rows,
 * active child horizontal scrollables (automatically bubbling into page sliding at scroll edges), vertical
 * scrolling, and two-finger pinch-to-zoom.
 */
@Composable
fun <T> ToolboxPillHorizontalPager(
  items: List<T>,
  selectedItem: T,
  onSelectItem: (T) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  beyondViewportPageCount: Int = 0,
  performHapticOnSwipe: Boolean = true,
  key: ((index: Int, item: T) -> Any)? = null,
  pageContent: @Composable (item: T) -> Unit,
) {
  if (items.size <= 1) {
    Box(modifier = modifier) {
      pageContent(selectedItem)
    }
    return
  }

  val selectedIndex = items.indexOf(selectedItem)
  val clampedInitialPage = if (selectedIndex >= 0) {
    selectedIndex.coerceIn(0, items.lastIndex)
  } else {
    0
  }

  val pagerState = rememberPagerState(
    initialPage = clampedInitialPage,
  ) {
    items.size
  }

  val haptic = LocalHapticFeedback.current
  val currentItems by rememberUpdatedState(items)
  val currentSelectedItem by rememberUpdatedState(selectedItem)
  val currentOnSelectItem by rememberUpdatedState(onSelectItem)
  val currentPerformHaptic by rememberUpdatedState(performHapticOnSwipe)

  var programmaticTargetPage by remember { mutableIntStateOf(-1) }
  var lastSyncedItem by remember { mutableStateOf<Any?>(selectedItem) }

  // Sync external pill tap / programmatic state changes -> HorizontalPager
  LaunchedEffect(selectedIndex, items.size, selectedItem) {
    val target = if (selectedIndex >= 0) {
      selectedIndex.coerceIn(0, items.lastIndex)
    } else {
      pagerState.currentPage.coerceIn(0, items.lastIndex)
    }
    val itemChanged = lastSyncedItem != selectedItem
    lastSyncedItem = selectedItem
    if (pagerState.currentPage != target || pagerState.settledPage != target) {
      programmaticTargetPage = target
      try {
        if (itemChanged && selectedIndex >= 0) {
          pagerState.animateScrollToPage(target)
        } else {
          // Items reordered while keeping the same active item, or clamping out-of-list selection
          pagerState.scrollToPage(target)
        }
      } finally {
        if (programmaticTargetPage == target) {
          programmaticTargetPage = -1
        }
      }
    }
  }

  // Sync user horizontal swipe -> selectedItem state & pill bar
  LaunchedEffect(pagerState) {
    snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
      .collect { (settled, scrolling) ->
        if (programmaticTargetPage != -1) return@collect
        if (currentSelectedItem != lastSyncedItem) return@collect
        if (!scrolling) {
          val list = currentItems
          if (settled in list.indices) {
            val nextItem = list[settled]
            if (nextItem != currentSelectedItem) {
              lastSyncedItem = nextItem
              if (currentPerformHaptic) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
              currentOnSelectItem(nextItem)
            }
          }
        }
      }
  }

  HorizontalPager(
    state = pagerState,
    userScrollEnabled = enabled,
    beyondViewportPageCount = beyondViewportPageCount,
    key = if (key != null) {
      { idx ->
        if (idx in items.indices) key(idx, items[idx]) else idx
      }
    } else {
      null
    },
    modifier = modifier,
  ) { pageIndex ->
    if (pageIndex in items.indices) {
      Box(modifier = Modifier.fillMaxSize()) {
        pageContent(items[pageIndex])
      }
    }
  }
}
