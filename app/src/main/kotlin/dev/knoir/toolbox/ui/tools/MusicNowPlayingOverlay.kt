package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import dev.knoir.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BottomSheetScaffold
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import dev.knoir.toolbox.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.knoir.toolbox.ui.theme.FilledIconButton
import dev.knoir.toolbox.ui.theme.FilledTonalButton
import dev.knoir.toolbox.ui.theme.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import dev.knoir.toolbox.ui.theme.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import dev.knoir.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.Dp
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import dev.knoir.toolbox.ui.theme.resolveIconButtonShape
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
internal fun DockedMiniMusicPlayerSection(
  session: MusicPlaybackSession,
  track: MusicTrack,
  externalMedia: SystemMediaPlayingInfo? = null,
  externalProgressFraction: Float = 0f,
  isPlaying: Boolean,
  isFavorite: Boolean,
  dominantColor: Color,
  darkSurfaceColor: Color,
  accentColor: Color,
  dominantHex: String,
  currentDragRangePx: Float = 640f,
  playerExpandAnimatable: Animatable<Float, *>? = null,
  onExpand: () -> Unit,
  onSetExpandedFromDrag: (Boolean) -> Unit = { if (it) onExpand() },
  onToggleFavorite: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
) {
  val currentPositionMs = session.currentPositionMs
  val trackDurationMs = session.trackDurationMs
  val progressFraction = if (externalMedia != null) {
    externalProgressFraction.coerceIn(0f, 1f)
  } else if (trackDurationMs > 0L) {
    (currentPositionMs.toFloat() / trackDurationMs.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }
  CollapsedMiniMusicPlayer(
    track = track,
    externalMedia = externalMedia,
    isPlaying = isPlaying,
    isFavorite = isFavorite,
    progressFraction = progressFraction,
    dominantColor = dominantColor,
    darkSurfaceColor = darkSurfaceColor,
    accentColor = accentColor,
    dominantHex = dominantHex,
    currentDragRangePx = currentDragRangePx,
    playerExpandAnimatable = playerExpandAnimatable,
    onExpand = onExpand,
    onSetExpandedFromDrag = onSetExpandedFromDrag,
    onToggleFavorite = onToggleFavorite,
    onPrevious = onPrevious,
    onPlayPause = onPlayPause,
    onNext = onNext,
  )
}

/**
 * Collapsible Mini-Player docked at the bottom of the Music Player screen.
 * Supports 1:1 vertical finger drag-up to smoothly lift the full Now Playing sheet.
 * Its background dynamically follows the current song's album art colors (or active external
 * Android system media player session).
 */
@Composable
internal fun CollapsedMiniMusicPlayer(
  track: MusicTrack,
  externalMedia: SystemMediaPlayingInfo? = null,
  isPlaying: Boolean,
  isFavorite: Boolean,
  progressFraction: Float,
  dominantColor: Color,
  darkSurfaceColor: Color,
  accentColor: Color,
  dominantHex: String,
  currentDragRangePx: Float = 640f,
  playerExpandAnimatable: Animatable<Float, *>? = null,
  onExpand: () -> Unit,
  onSetExpandedFromDrag: (Boolean) -> Unit = { if (it) onExpand() },
  onToggleFavorite: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  var miniPlayerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
  val isExternal = externalMedia != null
  val displayTitle = externalMedia?.title ?: track.title
  val displaySubtitle = if (externalMedia != null) {
    listOf(externalMedia.artist, externalMedia.album, externalMedia.sourceAppName)
      .filter { it.isNotBlank() }
      .distinct()
      .joinToString(" • ")
      .ifBlank { "Android Media Player" }
  } else {
    "${track.artist} • ${track.album}"
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 6.dp)
      .onGloballyPositioned { miniPlayerCoords = it }
      .pointerInput(playerExpandAnimatable) {
        if (playerExpandAnimatable != null) {
          var dragStartFraction = 0f
          var dragStartRootY = 0f
          var totalRootDragY = 0f
          var lastStepRootDeltaY = 0f
          detectVerticalDragGestures(
            onDragStart = { startOffset ->
              dragStartFraction = playerExpandAnimatable.value
              dragStartRootY = miniPlayerCoords?.localToRoot(startOffset)?.y ?: startOffset.y
              totalRootDragY = 0f
              lastStepRootDeltaY = 0f
              coroutineScope.launch {
                playerExpandAnimatable.stop()
              }
            },
            onVerticalDrag = { change, dragAmount ->
              change.consume()
              val currentRootY = miniPlayerCoords?.localToRoot(change.position)?.y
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
              val rangePx = currentDragRangePx.coerceAtLeast(1f)
              val nextFraction = (dragStartFraction - (totalRootDragY / rangePx)).coerceIn(0f, 1f)
              coroutineScope.launch {
                playerExpandAnimatable.snapTo(nextFraction)
              }
            },
            onDragEnd = {
              val cur = playerExpandAnimatable.value
              val shouldExpand = when {
                lastStepRootDeltaY < -6f || (totalRootDragY < -32f && lastStepRootDeltaY <= 0f) -> true
                lastStepRootDeltaY > 6f || (totalRootDragY > 32f && lastStepRootDeltaY >= 0f) -> false
                else -> cur >= 0.35f
              }
              onSetExpandedFromDrag(shouldExpand)
            },
            onDragCancel = {
              onSetExpandedFromDrag(playerExpandAnimatable.value >= 0.35f)
            },
          )
        }
      }
      .clickable(onClick = onExpand)
      .testTag("music_player_collapsed")
      .semantics {
        contentDescription = "Mini music player background $dominantHex"
      },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            colors = listOf(darkSurfaceColor, lerp(dominantColor, Color(0xFF14141F), 0.38f)),
          )
        ),
    ) {
      LinearProgressIndicator(
        progress = { progressFraction.coerceIn(0f, 1f) },
        color = accentColor,
        trackColor = Color.White.copy(alpha = 0.16f),
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp),
      )

      // Subtle centered pull-up drag handle pill
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .width(32.dp)
            .height(3.dp)
            .background(Color.White.copy(alpha = 0.38f), CircleShape)
            .testTag("mini_player_drag_handle"),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TrackArtworkThumbnail(
          track = track,
          overrideBitmap = externalMedia?.artworkBitmap,
          overridePalette = externalMedia?.palette,
          size = 44.dp,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .clickable(onClick = onExpand)
            .testTag("mini_player_album_art"),
        )

        Column(
          modifier = Modifier
            .weight(1f)
            .then(
              if (isExternal) {
                Modifier.semantics {
                  contentDescription = "$displayTitle • $displaySubtitle"
                }
              } else {
                Modifier.clearAndSetSemantics {
                  contentDescription = "$displayTitle • $displaySubtitle"
                }
              }
            ),
        ) {
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("mini_player_title"),
          )
          Text(
            text = displaySubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("mini_player_subtitle"),
          )
        }

        if (!isExternal) {
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier
              .size(32.dp)
              .testTag("mini_player_favorite_button"),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
              contentDescription = "Favorite",
              tint = if (isFavorite) accentColor else Color.White.copy(alpha = 0.8f),
              modifier = Modifier.size(18.dp),
            )
          }
        }

        IconButton(
          onClick = onPrevious,
          modifier = Modifier
            .size(34.dp)
            .testTag("mini_player_prev_button"),
        ) {
          Icon(
            imageVector = Icons.Default.SkipPrevious,
            contentDescription = "Previous track",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }

        FilledIconButton(
          onClick = onPlayPause,
          shape = CircleShape,
          modifier = Modifier
            .size(38.dp)
            .testTag("mini_player_play_pause_button"),
          colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = accentColor,
            contentColor = if (accentColor.red * 0.299f + accentColor.green * 0.587f + accentColor.blue * 0.114f > 0.55f) {
              Color(0xFF101018)
            } else {
              Color.White
            },
          ),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            modifier = Modifier.size(20.dp),
          )
        }

        IconButton(
          onClick = onNext,
          modifier = Modifier
            .size(34.dp)
            .testTag("mini_player_next_button"),
        ) {
          Icon(
            imageVector = Icons.Default.SkipNext,
            contentDescription = "Next track",
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

/**
 * Full-Screen Collapsible Music Player Sheet.
 * Renders a multi-stop vertical gradient derived directly from the active song's album art colors
 * with an integrated grab handle at the bottom of the player view. Dragging the handle up slides up
 * the queue view while pushing the album art out of the way, leaving the controls and title visible.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExpandedMusicPlayerOverlay(
  track: MusicTrack,
  externalMedia: SystemMediaPlayingInfo? = null,
  isPlaying: Boolean,
  isFavorite: Boolean,
  shuffleMode: MusicShuffleMode,
  repeatMode: MusicRepeatMode,
  seekFraction: Float,
  currentPositionMs: Long,
  durationMs: Long,
  playbackSpeed: Float,
  sleepTimerPreset: SleepTimerPreset,
  sleepRemainingMs: Long,
  queue: List<MusicTrack>,
  currentQueueIndex: Int,
  initialQueueSheetValue: SheetValue = SheetValue.PartiallyExpanded,
  openQueueRequestToken: Int = 0,
  currentTrackLyrics: MusicLyricsDocument? = null,
  isTranscribingLyrics: Boolean = false,
  dominantColor: Color,
  secondaryColor: Color,
  accentColor: Color,
  deepBackgroundColor: Color,
  dominantHex: String,
  accentHex: String,
  onCollapse: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSeekChange: (Float) -> Unit,
  onSeekFinished: () -> Unit,
  onSeekToLyricMs: (Long) -> Unit = {},
  onGenerateLyrics: (Boolean) -> Unit = {},
  onEditLyrics: () -> Unit = {},
  onToggleShuffle: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onCycleRepeat: () -> Unit,
  onCycleSpeed: () -> Unit,
  onCycleSleepTimer: () -> Unit,
  onSelectQueueIndex: (Int) -> Unit,
  onMoveQueueItem: (fromIndex: Int, toIndex: Int) -> Unit,
  onSaveQueueAsPlaylist: () -> Unit,
  onOpenTrackInfo: () -> Unit,
  isSystemMediaListenerEnabled: Boolean = true,
  onGrantSystemMediaAccess: (() -> Unit)? = null,
  onOpenExternalApp: (() -> Unit)? = null,
  onTriggerExternalCustomAction: (SystemMediaCustomAction) -> Unit = {},
  onNavigateToArtist: () -> Unit,
  onNavigateToAlbum: () -> Unit,
  onNavigateToGenre: () -> Unit = {},
) {
  val isExternal = externalMedia != null
  val queueSize = queue.size
  val artworkScale by animateFloatAsState(
    targetValue = if (isPlaying) 1.0f else 0.93f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "artworkScale",
  )

  val coroutineScope = rememberCoroutineScope()
  val initialExpandedFraction = if (!isExternal && initialQueueSheetValue == SheetValue.Expanded) 1f else 0f
  val queueExpandAnimatable = remember(isExternal) { Animatable(initialExpandedFraction) }
  var queueTargetExpanded by remember(isExternal, initialQueueSheetValue) {
    mutableStateOf(!isExternal && initialQueueSheetValue == SheetValue.Expanded)
  }
  val queueFraction = if (isExternal) 0f else queueExpandAnimatable.value.coerceIn(0f, 1f)
  val isQueueExpanded = !isExternal && (queueTargetExpanded || queueFraction > 0.5f)
  val isSheetSettledExpanded = !isExternal && queueTargetExpanded && queueFraction >= 0.98f
  var queueOpenCount by remember {
    mutableIntStateOf(if (initialQueueSheetValue == SheetValue.Expanded) 1 else 0)
  }
  var isLyricsVisible by rememberSaveable { mutableStateOf(false) }

  fun animateQueueTo(expanded: Boolean) {
    if (isExternal) return
    if (expanded && !queueTargetExpanded) {
      queueOpenCount++
    }
    queueTargetExpanded = expanded
    coroutineScope.launch {
      queueExpandAnimatable.animateTo(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  fun toggleQueueSheet() {
    animateQueueTo(!queueTargetExpanded)
  }

  LaunchedEffect(openQueueRequestToken) {
    if (openQueueRequestToken > 0 && !isExternal) {
      animateQueueTo(true)
    }
  }

  BackHandler(enabled = isQueueExpanded) {
    animateQueueTo(false)
  }

  BackHandler(enabled = !isExternal && isLyricsVisible && !isQueueExpanded) {
    isLyricsVisible = false
  }

  val topGradientColor = lerp(dominantColor, Color(0xFF12121A), 0.25f)
  val midGradientColor = lerp(secondaryColor, Color(0xFF0E0E16), 0.45f)

  val density = LocalDensity.current
  val dismissThresholdPx = with(density) { 64.dp.toPx() }
  val defaultDragRangePx = with(density) { 300.dp.toPx() }
  val collapsedHandleBottomPaddingPx = with(density) { 6.dp.toPx() }
  var maxAlbumArtHeightPx by remember { mutableFloatStateOf(0f) }
  var settledQueueHeightPx by remember { mutableIntStateOf(0) }
  val queueDragRangePx = when {
    maxAlbumArtHeightPx > 80f -> maxAlbumArtHeightPx + collapsedHandleBottomPaddingPx
    settledQueueHeightPx > 80 -> settledQueueHeightPx.toFloat()
    else -> defaultDragRangePx
  }
  val currentQueueDragRangePx by rememberUpdatedState(queueDragRangePx)
  val targetQueueHeightPx = when {
    settledQueueHeightPx > 0 -> settledQueueHeightPx
    maxAlbumArtHeightPx > 0f -> (maxAlbumArtHeightPx + collapsedHandleBottomPaddingPx).roundToInt()
    else -> 0
  }
  var swipeDismissOffsetPx by remember { mutableFloatStateOf(0f) }
  val animatedDismissOffsetPx by animateFloatAsState(
    targetValue = swipeDismissOffsetPx,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "expandedPlayerSwipeDismissOffset",
  )
  val currentOnCollapse by rememberUpdatedState(onCollapse)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .graphicsLayer {
        translationY = animatedDismissOffsetPx
      }
      .toolboxScreenBackground(
        Brush.verticalGradient(
          colors = listOf(topGradientColor, midGradientColor, deepBackgroundColor),
        )
      )
      .pointerInput(isQueueExpanded, dismissThresholdPx) {
        if (!isQueueExpanded) {
          detectVerticalDragGestures(
            onDragStart = {
              swipeDismissOffsetPx = 0f
            },
            onVerticalDrag = { change, dragAmount ->
              val nextOffset = (swipeDismissOffsetPx + dragAmount).coerceAtLeast(0f)
              if (nextOffset > 0f || dragAmount > 0f) {
                change.consume()
              }
              swipeDismissOffsetPx = nextOffset
            },
            onDragEnd = {
              val shouldDismiss = swipeDismissOffsetPx >= dismissThresholdPx
              swipeDismissOffsetPx = 0f
              if (shouldDismiss) {
                currentOnCollapse()
              }
            },
            onDragCancel = {
              swipeDismissOffsetPx = 0f
            },
          )
        }
      }
      .pointerInput(Unit) {
        detectTapGestures {}
      } // Consume touches behind overlay
      .testTag("music_player_expanded")
      .semantics {
        contentDescription = "Expanded player background $dominantHex accent $accentHex"
      },
  ) {
    val showAlbumArt = isExternal || queueFraction < 0.999f
    val showQueuePanel = !isExternal && queueFraction > 0.001f
    val artworkWeight = (1f - queueFraction).coerceAtLeast(0.0001f)
    val queueWeight = queueFraction.coerceAtLeast(0.0001f)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // 1. Top Header with Collapse Button, Now Playing Context, and Track Info Button
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onCollapse,
          modifier = Modifier
            .size(40.dp)
            .testTag("music_player_collapse_button"),
        ) {
          Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = "Collapse player",
            tint = Color.White,
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = if (externalMedia != null) {
              val appName = externalMedia.sourceAppName.trim()
              if (appName.isNotEmpty()) "PLAYING FROM ${appName.uppercase()}" else "ANDROID MEDIA PLAYER"
            } else {
              "NOW PLAYING"
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.72f),
          )
          Text(
            text = if (externalMedia != null) {
              externalMedia.album.ifBlank {
                externalMedia.sourceAppName.ifBlank { "Android Media Player" }
              }
            } else {
              "${track.album} (${currentQueueIndex + 1}/$queueSize)"
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (!isExternal) {
          IconButton(
            onClick = onOpenTrackInfo,
            modifier = Modifier
              .size(40.dp)
              .testTag("expanded_player_info_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Info,
              contentDescription = "Track details",
              tint = Color.White.copy(alpha = 0.85f),
              modifier = Modifier.size(20.dp),
            )
          }
        } else {
          Spacer(modifier = Modifier.size(40.dp))
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // 2. Large Album Art Card — smoothly pushed out of the way as the queue slides up.
      // Shares flexible height directly with the slide-up queue panel so player controls never collapse or snap.
      if (showAlbumArt) {
        val artVisibilityFraction = (1f - queueFraction).coerceIn(0f, 1f)
        Box(
          modifier = Modifier
            .weight(artworkWeight)
            .fillMaxWidth()
            .padding(
              start = 20.dp,
              end = 20.dp,
              top = (2f * artVisibilityFraction).dp,
              bottom = (10f * artVisibilityFraction).dp,
            )
            .onSizeChanged { size ->
              if (queueFraction <= 0.001f && size.height > 0) {
                maxAlbumArtHeightPx = size.height.toFloat()
              }
            }
            .graphicsLayer {
              alpha = (1f - queueFraction * 1.15f).coerceIn(0f, 1f)
              val collapseScale = 0.72f + 0.28f * artVisibilityFraction
              scaleX = collapseScale
              scaleY = collapseScale
            },
          contentAlignment = Alignment.Center,
        ) {
          if (!isExternal && isLyricsVisible) {
            ExpandedPlayerSyncedLyricsCard(
              track = track,
              lyrics = currentTrackLyrics,
              currentPositionMs = currentPositionMs,
              isTranscribing = isTranscribingLyrics,
              isFavorite = isFavorite,
              accentColor = accentColor,
              onToggleFavorite = onToggleFavorite,
              onSeekToLyricMs = onSeekToLyricMs,
              onGenerateLyrics = onGenerateLyrics,
              onEditLyrics = onEditLyrics,
            )
          } else {
            Card(
              shape = RoundedCornerShape(24.dp),
              elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
              border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
              modifier = Modifier
                .aspectRatio(1f)
                .fillMaxSize()
                .scale(artworkScale)
                .testTag("expanded_player_album_art"),
            ) {
              Box(modifier = Modifier.fillMaxSize()) {
                TrackArtworkBanner(
                  track = track,
                  overrideBitmap = externalMedia?.artworkBitmap,
                  overridePalette = externalMedia?.palette,
                  modifier = Modifier.fillMaxSize(),
                )
                if (!isExternal) {
                  IconButton(
                    onClick = onToggleFavorite,
                    colors = IconButtonDefaults.iconButtonColors(
                      containerColor = ArtworkOverlayButtonBackground,
                    ),
                    modifier = Modifier
                      .align(Alignment.BottomEnd)
                      .padding(8.dp)
                      .size(30.dp)
                      .testTag("expanded_player_favorite_button"),
                  ) {
                    Icon(
                      imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                      contentDescription = if (isFavorite) "Unfavorite" else "Favorite",
                      tint = if (isFavorite) accentColor else Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Fixed-height Player Controls Section (Title/Metadata, Seek, Transport, Speed/Sleep, Grab Handle)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // 3. Track Title, Artist, Album & Genre / Source Badge
        val displayTitle = externalMedia?.title ?: track.title
        val displayArtist = if (externalMedia != null) {
          externalMedia.artist.ifBlank {
            externalMedia.sourceAppName.ifBlank { "Android Media Player" }
          }
        } else {
          track.artist
        }
        val displayAlbum = if (externalMedia != null) {
          externalMedia.album
        } else {
          track.album
        }
        Column(
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = displayTitle,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .weight(1f)
                .testTag("expanded_player_title"),
            )
            if (!isExternal && !showAlbumArt) {
              IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                  .size(32.dp)
                  .testTag("expanded_player_favorite_button"),
              ) {
                Icon(
                  imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                  contentDescription = if (isFavorite) "Unfavorite" else "Favorite",
                  tint = if (isFavorite) accentColor else Color.White.copy(alpha = 0.85f),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = displayArtist,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = accentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .then(
                  if (!isExternal) Modifier.clickable(onClick = onNavigateToArtist)
                  else Modifier
                )
                .testTag("expanded_player_artist"),
            )
            if (displayAlbum.isNotBlank()) {
              Text(
                text = "•",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f),
              )
              Text(
                text = displayAlbum,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                  .then(
                    if (!isExternal) Modifier.clickable(onClick = onNavigateToAlbum)
                    else Modifier
                  )
                  .testTag("expanded_player_album"),
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          val displayGenre = track.genre.trim().ifBlank { "Unknown Genre" }
          val badgeText = if (externalMedia != null) {
            listOf(
              externalMedia.sourceAppName.ifBlank { "Android Media Player" },
              externalMedia.genre,
            ).filter { it.isNotBlank() }.distinct().joinToString(" • ")
          } else {
            "$displayGenre • ${track.year}"
          }
          val hexagonEnabled = currentHexagonIconButtons()
          val badgePillShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(12.dp)
          val badgeHorizontalPadding = if (hexagonEnabled) 10.dp else 8.dp
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = badgePillShape,
              color = Color.White.copy(alpha = 0.15f),
              modifier = if (isExternal) {
                Modifier
                  .clip(badgePillShape)
                  .then(
                    if (onOpenExternalApp != null) {
                      Modifier.clickable(onClick = onOpenExternalApp)
                    } else {
                      Modifier
                    }
                  )
                  .semantics {
                    val appLabel = externalMedia.sourceAppName.takeIf { it.isNotBlank() } ?: "Android Media Player"
                    contentDescription = "Open $appLabel ($badgeText)"
                  }
                  .testTag("expanded_player_external_source_badge")
              } else {
                Modifier
                  .clip(badgePillShape)
                  .clickable(onClick = onNavigateToGenre)
                  .testTag("expanded_player_genre_pill")
              },
            ) {
              Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(horizontal = badgeHorizontalPadding, vertical = 2.dp),
              )
            }
            if (isExternal && !isSystemMediaListenerEnabled && onGrantSystemMediaAccess != null) {
              Surface(
                shape = badgePillShape,
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                  .clip(badgePillShape)
                  .clickable(onClick = onGrantSystemMediaAccess)
                  .testTag("expanded_player_grant_media_access_banner"),
              ) {
                Text(
                  text = "Grant Access",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = accentColor,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = badgeHorizontalPadding, vertical = 2.dp),
                )
              }
            }
          }
        }

        // 4. Seek Slider (SlimDotSlider per DESIGN_LANGUAGE.md) + Elapsed / Total Time
        // Always reserve the row space even when hidden for external media with unknown duration.
        val isSeekBarVisible = !isExternal || durationMs > 0L
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_player_seek_row"),
        ) {
          if (isSeekBarVisible) {
            Column(modifier = Modifier.fillMaxWidth()) {
              SlimDotSlider(
                value = seekFraction,
                onValueChange = onSeekChange,
                onValueChangeFinished = onSeekFinished,
                accentColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(28.dp)
                  .testTag("expanded_player_seek_slider"),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = AudioRecorderEngine.formatDurationMs(currentPositionMs),
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = FontFamily.Monospace,
                  color = Color.White.copy(alpha = 0.82f),
                  modifier = Modifier.testTag("expanded_player_current_time"),
                )
                Text(
                  text = AudioRecorderEngine.formatDurationMs(durationMs),
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = FontFamily.Monospace,
                  color = Color.White.copy(alpha = 0.82f),
                  modifier = Modifier.testTag("expanded_player_total_time"),
                )
              }
            }
          } else {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .alpha(0f)
                .clearAndSetSemantics {},
            ) {
              Spacer(modifier = Modifier.height(28.dp))
              Text(
                text = "00:00",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
              )
            }
          }
        }

        // 5. Primary Transport Controls (Shuffle / External Action 1, Previous, Play/Pause, Next, Repeat / External Action 2)
        val externalLeftAction = externalMedia?.customActions?.getOrNull(0)
        val externalRightAction = externalMedia?.customActions?.getOrNull(1)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!isExternal) {
            IconButton(
              onClick = onToggleShuffle,
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (shuffleMode.isEnabled) accentColor.copy(alpha = 0.25f) else Color.Transparent,
              ),
              modifier = Modifier
                .size(40.dp)
                .testTag("expanded_player_shuffle_button"),
            ) {
              Icon(
                imageVector = if (shuffleMode == MusicShuffleMode.SMART_SHUFFLE) Icons.Default.AutoAwesome else Icons.Default.Shuffle,
                contentDescription = shuffleMode.displayName,
                tint = if (shuffleMode.isEnabled) accentColor else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
              )
            }
          } else if (externalLeftAction != null) {
            ExternalCustomActionButton(
              customAction = externalLeftAction,
              accentColor = accentColor,
              testTag = "expanded_player_external_action_left",
              onClick = { onTriggerExternalCustomAction(externalLeftAction) },
            )
          } else {
            Spacer(modifier = Modifier.size(40.dp))
          }

          IconButton(
            onClick = onPrevious,
            modifier = Modifier
              .size(44.dp)
              .testTag("expanded_player_prev_button"),
          ) {
            Icon(
              imageVector = Icons.Default.SkipPrevious,
              contentDescription = "Previous track",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }

          FilledIconButton(
            onClick = onPlayPause,
            modifier = Modifier
              .size(64.dp)
              .testTag("expanded_player_play_pause_button"),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
              containerColor = accentColor,
              contentColor = if (accentColor.red * 0.299f + accentColor.green * 0.587f + accentColor.blue * 0.114f > 0.55f) {
                Color(0xFF101018)
              } else {
                Color.White
              },
            ),
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = if (isPlaying) "Pause" else "Play",
              modifier = Modifier.size(34.dp),
            )
          }

          IconButton(
            onClick = onNext,
            modifier = Modifier
              .size(44.dp)
              .testTag("expanded_player_next_button"),
          ) {
            Icon(
              imageVector = Icons.Default.SkipNext,
              contentDescription = "Next track",
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }

          if (!isExternal) {
            IconButton(
              onClick = onCycleRepeat,
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (repeatMode != MusicRepeatMode.OFF) accentColor.copy(alpha = 0.25f) else Color.Transparent,
              ),
              modifier = Modifier
                .size(40.dp)
                .testTag("expanded_player_repeat_button"),
            ) {
              Icon(
                imageVector = if (repeatMode == MusicRepeatMode.REPEAT_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                contentDescription = repeatMode.displayName,
                tint = if (repeatMode != MusicRepeatMode.OFF) accentColor else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
              )
            }
          } else if (externalRightAction != null) {
            ExternalCustomActionButton(
              customAction = externalRightAction,
              accentColor = accentColor,
              testTag = "expanded_player_external_action_right",
              onClick = { onTriggerExternalCustomAction(externalRightAction) },
            )
          } else {
            Spacer(modifier = Modifier.size(40.dp))
          }
        }

        // 6. Secondary Utility Bar: Speed & Sleep Timer
        // Hidden when controlling external Android system media, while reserving the row space.
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("expanded_player_speed_sleep_row"),
        ) {
          if (!isExternal) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable(onClick = onCycleSpeed)
                  .testTag("expanded_player_speed_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "${playbackSpeed}x",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                  )
                }
              }

              Surface(
                shape = CircleShape,
                color = if (sleepTimerPreset != SleepTimerPreset.OFF) accentColor.copy(alpha = 0.28f)
                else Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable(onClick = onCycleSleepTimer)
                  .testTag("expanded_player_sleep_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = if (sleepTimerPreset == SleepTimerPreset.OFF) {
                      "Sleep"
                    } else {
                      AudioRecorderEngine.formatDurationMs(sleepRemainingMs)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                  )
                }
              }

              val hasAvailableLyrics = currentTrackLyrics?.hasLyrics == true
              Surface(
                shape = CircleShape,
                color = if (isLyricsVisible) accentColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable {
                    val nextVisible = !isLyricsVisible
                    isLyricsVisible = nextVisible
                    if (nextVisible && isQueueExpanded) {
                      animateQueueTo(false)
                    }
                  }
                  .semantics { selected = isLyricsVisible }
                  .testTag("expanded_player_lyrics_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Lyrics,
                    contentDescription = null,
                    tint = if (isLyricsVisible || hasAvailableLyrics) accentColor else Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Lyrics",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                  )
                }
              }
            }
          } else {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .alpha(0f)
                .clearAndSetSemantics {},
            ) {
              Spacer(modifier = Modifier.size(16.dp))
              Text(
                text = "1.0x",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        // 7. Integrated Queue Grab Handle Bar at the bottom of the Player View
        if (!isExternal) {
          val arrowRotation by animateFloatAsState(
            targetValue = if (isQueueExpanded) 180f else 0f,
            label = "QueueChevronRotation",
          )
          val handlePrimaryTextColor = Color.White
          val handleSecondaryTextColor = Color.White.copy(alpha = 0.72f)
          val handlePillColor = Color.White.copy(alpha = 0.45f)
          var handleLayoutCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = ((1f - queueFraction) * 6f).dp)
              .onGloballyPositioned { coords ->
                handleLayoutCoordinates = coords
              }
              .pointerInput(Unit) {
                var dragStartFraction = 0f
                var dragStartRootY = 0f
                var totalRootDragY = 0f
                var lastStepRootDeltaY = 0f
                detectVerticalDragGestures(
                  onDragStart = { startOffset ->
                    dragStartFraction = queueExpandAnimatable.value
                    dragStartRootY = handleLayoutCoordinates?.localToRoot(startOffset)?.y ?: startOffset.y
                    totalRootDragY = 0f
                    lastStepRootDeltaY = 0f
                    coroutineScope.launch {
                      queueExpandAnimatable.stop()
                    }
                  },
                  onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    val currentRootY = handleLayoutCoordinates?.localToRoot(change.position)?.y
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
                    val rangePx = currentQueueDragRangePx.coerceAtLeast(1f)
                    val nextFraction = (dragStartFraction - (totalRootDragY / rangePx)).coerceIn(0f, 1f)
                    coroutineScope.launch {
                      queueExpandAnimatable.snapTo(nextFraction)
                    }
                  },
                  onDragEnd = {
                    val cur = queueExpandAnimatable.value
                    val shouldExpand = when {
                      lastStepRootDeltaY < -6f || (totalRootDragY < -24f && lastStepRootDeltaY <= 0f) -> true
                      lastStepRootDeltaY > 6f || (totalRootDragY > 24f && lastStepRootDeltaY >= 0f) -> false
                      else -> cur >= 0.5f
                    }
                    animateQueueTo(shouldExpand)
                  },
                  onDragCancel = {
                    animateQueueTo(queueExpandAnimatable.value >= 0.5f)
                  },
                )
              }
              .pointerInput(Unit) {
                detectTapGestures(
                  onTap = { toggleQueueSheet() },
                )
              }
              .semantics {
                onClick {
                  toggleQueueSheet()
                  true
                }
              }
              .testTag("music_queue_panel_toggle"),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp)
                .heightIn(min = 22.dp)
                .testTag("expanded_player_up_next_button"),
              contentAlignment = Alignment.Center,
            ) {
              // Left: Queue icon, label, and song count badge
              Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "Queue",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = handlePrimaryTextColor,
                )
                if (queue.isNotEmpty()) {
                  Badge(
                    containerColor = accentColor.copy(alpha = 0.25f),
                    contentColor = handlePrimaryTextColor,
                  ) {
                    Text(
                      text = queue.size.toString(),
                      modifier = Modifier.padding(horizontal = 4.dp),
                    )
                  }
                }
              }

              // Center: Drag bar pill aligned vertically with the middle of the queue drag handle
              Box(
                modifier = Modifier
                  .align(Alignment.Center)
                  .width(36.dp)
                  .height(4.dp)
                  .background(
                    color = handlePillColor,
                    shape = CircleShape,
                  )
                  .testTag("music_queue_grab_handle"),
              )

              // Right: Next track preview & chevron
              Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (!isQueueExpanded && queue.isNotEmpty()) {
                  val nextTrack = queue.getOrNull((currentQueueIndex + 1) % queue.size)
                  val previewText = if (queue.size > 1 && nextTrack != null) {
                    "Next: ${nextTrack.title}"
                  } else {
                    "Track ${currentQueueIndex + 1}/${queue.size}"
                  }
                  Text(
                    text = previewText,
                    style = MaterialTheme.typography.labelSmall,
                    color = handleSecondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp),
                  )
                }
                Icon(
                  imageVector = Icons.Default.KeyboardArrowUp,
                  contentDescription = "Toggle queue panel",
                  modifier = Modifier
                    .size(18.dp)
                    .rotate(arrowRotation),
                  tint = handleSecondaryTextColor,
                )
              }
            }
          }
        } else {
          Spacer(modifier = Modifier.height(8.dp))
        }
      }

      // 8. Slide-Up Queue Panel (shares flexible height directly with Album Art while keeping controls intact)
      if (showQueuePanel) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(queueWeight)
            .onSizeChanged { size ->
              if (queueFraction >= 0.999f && size.height > 0) {
                settledQueueHeightPx = size.height
              }
            }
            .clipToBounds()
            .graphicsLayer {
              alpha = (queueFraction * 1.35f).coerceIn(0f, 1f)
            }
            .layout { measurable, constraints ->
              val hasBoundedHeight = constraints.hasBoundedHeight
              val boxHeight = if (hasBoundedHeight) constraints.maxHeight else 0
              val desiredHeight = if (hasBoundedHeight && targetQueueHeightPx > 0 && queueFraction < 0.999f) {
                targetQueueHeightPx.coerceAtLeast(boxHeight)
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
          PlaybackQueueSheetContent(
            queue = queue,
            currentQueueIndex = currentQueueIndex,
            currentTrackId = track.id,
            isPlaying = isPlaying,
            shuffleMode = shuffleMode,
            isExpanded = isQueueExpanded,
            isSheetSettledExpanded = isSheetSettledExpanded,
            queueOpenCount = queueOpenCount,
            accentColor = accentColor,
            usePlayerBackground = true,
            onSelectQueueIndex = onSelectQueueIndex,
            onMoveQueueItem = onMoveQueueItem,
            onSaveQueueAsPlaylist = onSaveQueueAsPlaylist,
          )
        }
      }
    }
  }
}

@Composable
internal fun ExpandedPlayerSyncedLyricsCard(
  track: MusicTrack,
  lyrics: MusicLyricsDocument?,
  currentPositionMs: Long,
  isTranscribing: Boolean,
  isFavorite: Boolean,
  accentColor: Color,
  onToggleFavorite: () -> Unit,
  onSeekToLyricMs: (Long) -> Unit,
  onGenerateLyrics: (Boolean) -> Unit,
  onEditLyrics: () -> Unit = {},
) {
  val activeLineIndex = remember(lyrics, currentPositionMs) {
    if (lyrics != null && lyrics.hasLyrics) {
      MusicPlayerEngine.resolveActiveLyricLineIndex(lyrics.lines, currentPositionMs)
    } else {
      -1
    }
  }
  val lyricsListState = rememberLazyListState()

  LaunchedEffect(track.id, activeLineIndex) {
    if (lyrics != null && lyrics.hasLyrics && activeLineIndex in lyrics.lines.indices) {
      val scrollTarget = (activeLineIndex - 1).coerceAtLeast(0)
      lyricsListState.animateScrollToItem(scrollTarget)
    }
  }

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(
      containerColor = Color.Black.copy(alpha = 0.28f),
    ),
    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.22f)),
    modifier = Modifier
      .fillMaxSize()
      .testTag("expanded_player_lyrics_panel"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = if (currentHexagonIconButtons()) HorizontalHexagonShape else CircleShape,
          color = Color.White.copy(alpha = 0.14f),
        ) {
          val badgeLabel = when {
            isTranscribing -> "Whisper STT (Experimental) • Generating…"
            lyrics != null && lyrics.isInstrumental -> "${lyrics.sourceFormat} • Instrumental"
            lyrics != null && lyrics.lines.isNotEmpty() -> {
              val lineCount = lyrics.lines.size
              val countText = if (lineCount == 1) "1 line" else "$lineCount lines"
              "${lyrics.sourceFormat} • $countText"
            }
            else -> "Synced Lyrics"
          }
          Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (!track.isSampleTrack && track.file != null && !isTranscribing && lyrics != null) {
            IconButton(
              onClick = { onGenerateLyrics(true) },
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArtworkOverlayButtonBackground,
              ),
              modifier = Modifier
                .size(30.dp)
                .testTag("expanded_player_regenerate_lyrics_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Regenerate lyrics with Whisper (Experimental)",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp),
              )
            }

            IconButton(
              onClick = onEditLyrics,
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArtworkOverlayButtonBackground,
              ),
              modifier = Modifier
                .size(30.dp)
                .testTag("expanded_player_edit_lyrics_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit lyrics",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp),
              )
            }
          }

          IconButton(
            onClick = onToggleFavorite,
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = ArtworkOverlayButtonBackground,
            ),
            modifier = Modifier
              .size(30.dp)
              .testTag("expanded_player_favorite_button"),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
              contentDescription = if (isFavorite) "Unfavorite" else "Favorite",
              tint = if (isFavorite) accentColor else Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      when {
        isTranscribing -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .padding(16.dp)
              .testTag("expanded_player_lyrics_transcribing"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Lyrics,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(32.dp),
              )
              Surface(
                shape = if (currentHexagonIconButtons()) HorizontalHexagonShape else CircleShape,
                color = accentColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = "Experimental",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = Color.White.copy(alpha = 0.92f),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
              }
              Text(
                text = "Generating synced .lrc lyrics with Whisper…",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center,
              )
              Text(
                text = "Runs completely offline on device • Accuracy may vary and this may take a while",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        lyrics != null && lyrics.hasLyrics -> {
          LazyColumn(
            state = lyricsListState,
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .testTag("expanded_player_lyrics_list"),
            contentPadding = PaddingValues(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            itemsIndexed(lyrics.lines, key = { idx, line -> "${idx}_${line.startMs}" }) { index, line ->
              val isCurrentLine = index == activeLineIndex
              val isPastLine = activeLineIndex >= 0 && index < activeLineIndex
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isCurrentLine) accentColor.copy(alpha = 0.24f) else Color.Transparent,
                border = if (isCurrentLine) BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)) else null,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onSeekToLyricMs(line.startMs) }
                  .semantics { selected = isCurrentLine }
                  .testTag("lyric_line_$index"),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = line.text,
                    style = if (isCurrentLine) {
                      MaterialTheme.typography.titleMedium
                    } else {
                      MaterialTheme.typography.bodyLarge
                    },
                    fontWeight = if (isCurrentLine) FontWeight.Bold else FontWeight.Medium,
                    color = when {
                      isCurrentLine -> Color.White
                      isPastLine -> Color.White.copy(alpha = 0.48f)
                      else -> Color.White.copy(alpha = 0.78f)
                    },
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          }
        }

        lyrics != null && lyrics.isInstrumental -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .padding(16.dp)
              .testTag("expanded_player_lyrics_instrumental"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = MusicPlayerEngine.INSTRUMENTAL_LYRIC_MARKER,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
              )
              Text(
                text = "No vocal speech detected in this song",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        else -> {
          val canGenerateLyrics = !track.isSampleTrack && track.file != null
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .clip(RoundedCornerShape(18.dp))
              .then(
                if (canGenerateLyrics) {
                  Modifier.clickable { onGenerateLyrics(false) }
                } else {
                  Modifier
                }
              )
              .padding(16.dp)
              .testTag("expanded_player_lyrics_empty"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(52.dp)
                  .clip(CircleShape)
                  .background(
                    if (canGenerateLyrics) {
                      accentColor.copy(alpha = 0.22f)
                    } else {
                      Color.White.copy(alpha = 0.12f)
                    }
                  ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Lyrics,
                  contentDescription = null,
                  tint = if (canGenerateLyrics) accentColor else Color.White.copy(alpha = 0.65f),
                  modifier = Modifier.size(26.dp),
                )
              }
              Text(
                text = if (canGenerateLyrics) {
                  "Tap to generate lyrics"
                } else if (track.isSampleTrack) {
                  "Synthesized sample track (Instrumental)"
                } else {
                  "No lyric file (.lrc / .srt) found"
                },
                style = if (canGenerateLyrics) {
                  MaterialTheme.typography.titleMedium
                } else {
                  MaterialTheme.typography.bodyMedium
                },
                fontWeight = if (canGenerateLyrics) FontWeight.Bold else FontWeight.Normal,
                color = Color.White.copy(alpha = if (canGenerateLyrics) 0.96f else 0.85f),
                textAlign = TextAlign.Center,
              )
              if (canGenerateLyrics) {
                Surface(
                  shape = if (currentHexagonIconButtons()) HorizontalHexagonShape else CircleShape,
                  color = accentColor.copy(alpha = 0.22f),
                  border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                ) {
                  Text(
                    text = "Experimental",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                  )
                }
                Text(
                  text = "No .lrc or .srt file found • Runs offline with Whisper (accuracy may vary and this may take a while)",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.7f),
                  textAlign = TextAlign.Center,
                )
                FilledTonalButton(
                  onClick = { onGenerateLyrics(false) },
                  shape = CircleShape,
                  colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = accentColor.copy(alpha = 0.28f),
                    contentColor = Color.White,
                  ),
                  modifier = Modifier.testTag("expanded_player_generate_lyrics_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Lyrics,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Generate .lrc with Whisper",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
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

internal data class LyricsEditorSessionRequest(
  val sessionId: Long,
  val track: MusicTrack,
  val initialLyrics: MusicLyricsDocument?,
  val initialPositionMs: Long,
)

internal class EditableLyricLineState(
  val uid: Long,
  startMs: Long,
  endMs: Long,
  val hasExplicitEnd: Boolean,
  initialText: String,
  initialCursorAtEnd: Boolean = false,
) {
  var startMs by mutableLongStateOf(startMs)
  var endMs by mutableLongStateOf(endMs)
  var textFieldValue by mutableStateOf(
    TextFieldValue(
      text = initialText,
      selection = if (initialCursorAtEnd) TextRange(initialText.length) else TextRange.Zero,
    )
  )
}

@Composable
internal fun FullScreenLyricsEditorOverlay(
  request: LyricsEditorSessionRequest,
  isPlayingThisTrack: Boolean,
  isPlaying: Boolean,
  currentPositionMs: Long,
  durationMs: Long,
  seekFraction: Float,
  onPlayPause: () -> Unit,
  onSeekChange: (Float) -> Unit,
  onSeekFinished: () -> Unit,
  onSeekToLyricMs: (Long) -> Unit,
  onSaveLyrics: (List<MusicLyricLine>) -> Unit,
  onClose: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val hexagonEnabled = currentHexagonIconButtons()
  val pillShape = if (hexagonEnabled) HorizontalHexagonShape else CircleShape

  val initialFocusIndex = remember(request.sessionId) {
    val lines = request.initialLyrics?.takeIf { it.hasLyrics }?.lines.orEmpty()
    if (lines.isEmpty()) {
      0
    } else {
      val resolved = MusicPlayerEngine.resolveActiveLyricLineIndex(lines, request.initialPositionMs)
      if (resolved in lines.indices) {
        resolved
      } else {
        lines.indexOfLast { it.startMs <= request.initialPositionMs }.takeIf { it >= 0 } ?: 0
      }
    }
  }

  var nextRowUid by remember(request.sessionId) { mutableLongStateOf(1_000L) }
  val editableRows = remember(request.sessionId) {
    val sourceLines = request.initialLyrics?.takeIf { it.hasLyrics }?.lines.orEmpty()
    mutableStateListOf<EditableLyricLineState>().apply {
      if (sourceLines.isEmpty()) {
        val start = request.initialPositionMs.coerceAtLeast(0L)
        add(
          EditableLyricLineState(
            uid = 1L,
            startMs = start,
            endMs = (start + 4_000L).coerceAtMost(durationMs.coerceAtLeast(start + 4_000L)),
            hasExplicitEnd = false,
            initialText = "",
            initialCursorAtEnd = true,
          )
        )
      } else {
        sourceLines.forEachIndexed { index, line ->
          add(
            EditableLyricLineState(
              uid = (index + 1).toLong(),
              startMs = line.startMs,
              endMs = line.endMs,
              hasExplicitEnd = line.hasExplicitEnd,
              initialText = line.text,
              initialCursorAtEnd = index == initialFocusIndex,
            )
          )
        }
      }
    }
  }

  val rowFocusRequesters = remember(request.sessionId) { HashMap<Long, FocusRequester>() }
  fun focusRequesterFor(uid: Long): FocusRequester =
    rowFocusRequesters.getOrPut(uid) { FocusRequester() }

  val listState = rememberLazyListState(
    initialFirstVisibleItemIndex = (initialFocusIndex - 1).coerceAtLeast(0),
  )

  var pendingFocusRowUid by remember(request.sessionId) { mutableStateOf<Long?>(null) }
  var hasUnsavedChanges by remember(request.sessionId) { mutableStateOf(false) }
  var editRevision by remember(request.sessionId) { mutableIntStateOf(0) }
  val currentOnSaveLyrics by rememberUpdatedState(onSaveLyrics)

  fun buildLinesSnapshot(): List<MusicLyricLine> {
    return editableRows.mapIndexed { idx, row ->
      val nextStart = editableRows.getOrNull(idx + 1)?.startMs
      val resolvedEnd = when {
        row.hasExplicitEnd && row.endMs > row.startMs -> row.endMs
        nextStart != null && nextStart > row.startMs -> nextStart
        durationMs > row.startMs -> durationMs
        else -> row.startMs + 4_000L
      }
      MusicLyricLine(
        startMs = row.startMs,
        endMs = resolvedEnd,
        text = row.textFieldValue.text,
        hasExplicitEnd = row.hasExplicitEnd,
      )
    }
  }

  fun flushUnsavedEditsNow() {
    if (hasUnsavedChanges) {
      currentOnSaveLyrics(buildLinesSnapshot())
      hasUnsavedChanges = false
    }
  }

  fun saveAndClose() {
    flushUnsavedEditsNow()
    onClose()
  }

  // Focus the current lyric once on opening without moving cursor or scrolling afterward as music plays
  LaunchedEffect(request.sessionId) {
    val targetRow = editableRows.getOrNull(initialFocusIndex)
    if (targetRow != null) {
      val scrollTarget = (initialFocusIndex - 1).coerceAtLeast(0)
      listState.scrollToItem(scrollTarget)
      withFrameNanos { }
      if (listState.layoutInfo.visibleItemsInfo.none { it.index == initialFocusIndex }) {
        listState.scrollToItem(initialFocusIndex)
        withFrameNanos { }
      }
      runCatching { focusRequesterFor(targetRow.uid).requestFocus() }
    }
  }

  // Focus newly added line when user explicitly taps "+ Add line"
  LaunchedEffect(pendingFocusRowUid) {
    val uid = pendingFocusRowUid ?: return@LaunchedEffect
    val idx = editableRows.indexOfFirst { it.uid == uid }
    if (idx >= 0) {
      if (listState.layoutInfo.visibleItemsInfo.none { it.index == idx }) {
        listState.animateScrollToItem((idx - 1).coerceAtLeast(0))
      }
      withFrameNanos { }
      runCatching { focusRequesterFor(uid).requestFocus() }
    }
    pendingFocusRowUid = null
  }

  // Debounced auto-save while editing so changes persist seamlessly without disturbing cursor state
  LaunchedEffect(editRevision) {
    if (hasUnsavedChanges && editRevision > 0) {
      delay(300L)
      flushUnsavedEditsNow()
    }
  }

  DisposableEffect(request.sessionId) {
    onDispose {
      flushUnsavedEditsNow()
    }
  }

  BackHandler(onBack = ::saveAndClose)

  val liveLines = buildLinesSnapshot()
  val liveActiveLineIndex = if (isPlayingThisTrack) {
    MusicPlayerEngine.resolveActiveLyricLineIndex(liveLines, currentPositionMs)
  } else {
    -1
  }

  Surface(
    color = MaterialTheme.colorScheme.background,
    modifier = Modifier
      .fillMaxSize()
      .pointerInput(Unit) {
        detectTapGestures {}
      }
      .testTag("full_lyrics_editor_view"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .toolboxScreenBackground()
        .navigationBarsPadding()
        .imePadding(),
    ) {
      ToolboxTopBar(
        title = "Edit Lyrics",
        subtext = "${request.track.title} • ${request.track.artist}",
        icon = Icons.Default.Lyrics,
        onNavigateBack = ::saveAndClose,
        backContentDescription = "Back to player",
        backButtonTestTag = "lyrics_editor_back_button",
        actions = {
          IconButton(
            onClick = {
              val stampMs = currentPositionMs.coerceAtLeast(0L)
              val newUid = nextRowUid++
              val insertIdx = editableRows.indexOfFirst { it.startMs > stampMs }
                .let { if (it < 0) editableRows.size else it }
              editableRows.add(
                insertIdx,
                EditableLyricLineState(
                  uid = newUid,
                  startMs = stampMs,
                  endMs = stampMs + 4_000L,
                  hasExplicitEnd = false,
                  initialText = "",
                  initialCursorAtEnd = true,
                ),
              )
              hasUnsavedChanges = true
              editRevision++
              pendingFocusRowUid = newUid
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            modifier = Modifier
              .size(36.dp)
              .testTag("lyrics_editor_add_line_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Add lyric line at current time",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = {
              currentOnSaveLyrics(buildLinesSnapshot())
              hasUnsavedChanges = false
              onClose()
            },
            modifier = Modifier
              .size(36.dp)
              .testTag("lyrics_editor_save_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Save lyrics",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        },
      )

      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .testTag("lyrics_editor_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        itemsIndexed(
          items = editableRows,
          key = { _, row -> row.uid },
        ) { index, row ->
          val isCurrentPlayingLine = index == liveActiveLineIndex
          val formattedTimestamp = MusicPlayerEngine.formatLrcTimestamp(row.startMs)
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isCurrentPlayingLine) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
            ),
            border = BorderStroke(
              width = if (isCurrentPlayingLine) 2.dp else 1.dp,
              color = if (isCurrentPlayingLine) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
              },
            ),
            modifier = Modifier
              .fillMaxWidth()
              .semantics { selected = isCurrentPlayingLine }
              .testTag("lyric_editor_row_$index"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Surface(
                    shape = pillShape,
                    color = if (isCurrentPlayingLine) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                      .clip(pillShape)
                      .clickable { onSeekToLyricMs(row.startMs) }
                      .testTag("lyric_editor_timestamp_$index"),
                  ) {
                    Text(
                      text = formattedTimestamp,
                      style = MaterialTheme.typography.labelMedium,
                      fontFamily = FontFamily.Monospace,
                      fontWeight = FontWeight.SemiBold,
                      color = if (isCurrentPlayingLine) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                      },
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }

                  if (isCurrentPlayingLine) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = "Current lyric",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }

                if (editableRows.size > 1) {
                  IconButton(
                    onClick = {
                      rowFocusRequesters.remove(row.uid)
                      editableRows.remove(row)
                      hasUnsavedChanges = true
                      editRevision++
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    modifier = Modifier
                      .size(28.dp)
                      .testTag("lyric_editor_delete_$index"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Close,
                      contentDescription = "Remove lyric line",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }

              OutlinedTextField(
                value = row.textFieldValue,
                onValueChange = { updated ->
                  row.textFieldValue = updated
                  hasUnsavedChanges = true
                  editRevision++
                },
                placeholder = {
                  Text(
                    text = "Lyric text…",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                },
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                  fontWeight = if (isCurrentPlayingLine) FontWeight.SemiBold else FontWeight.Normal,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .focusRequester(focusRequesterFor(row.uid))
                  .testTag("lyric_editor_input_$index"),
              )
            }
          }
        }
      }

      Surface(
        tonalElevation = 3.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("lyrics_editor_playback_bar"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledIconButton(
            onClick = onPlayPause,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier
              .size(38.dp)
              .testTag("lyrics_editor_play_pause_button"),
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = if (isPlaying) "Pause" else "Play",
              modifier = Modifier.size(20.dp),
            )
          }

          SlimDotSlider(
            value = seekFraction,
            onValueChange = onSeekChange,
            onValueChangeFinished = onSeekFinished,
            accentColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
              .weight(1f)
              .height(28.dp),
          )

          Text(
            text = "${AudioRecorderEngine.formatDurationMs(currentPositionMs)} / ${AudioRecorderEngine.formatDurationMs(durationMs)}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("lyrics_editor_playback_time"),
          )
        }
      }
    }
  }
}

@Composable
internal fun ExternalCustomActionButton(
  customAction: SystemMediaCustomAction,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  val isHighlighted = MusicPlayerEngine.isExternalCustomActionHighlighted(customAction)
  val tintColor = if (isHighlighted) accentColor else Color.White.copy(alpha = 0.7f)
  val imageBitmap = remember(customAction.iconBitmap) {
    customAction.iconBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
  }
  IconButton(
    onClick = onClick,
    colors = IconButtonDefaults.iconButtonColors(
      containerColor = if (isHighlighted) accentColor.copy(alpha = 0.25f) else Color.Transparent,
    ),
    modifier = Modifier
      .size(40.dp)
      .testTag(testTag),
  ) {
    if (imageBitmap != null) {
      Image(
        bitmap = imageBitmap,
        contentDescription = customAction.label,
        colorFilter = ColorFilter.tint(tintColor),
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(22.dp),
      )
    } else {
      Icon(
        imageVector = resolveExternalCustomActionVector(customAction, isHighlighted),
        contentDescription = customAction.label,
        tint = tintColor,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

internal fun resolveExternalCustomActionVector(
  customAction: SystemMediaCustomAction,
  isHighlighted: Boolean,
): androidx.compose.ui.graphics.vector.ImageVector {
  val combined = "${customAction.action} ${customAction.label}".lowercase(Locale.ROOT)
  return when {
    combined.contains("smart") && combined.contains("shuffle") -> Icons.Default.AutoAwesome
    combined.contains("shuffle") || combined.contains("random") -> Icons.Default.Shuffle
    combined.contains("repeat_one") || combined.contains("repeat one") || combined.contains("repeat 1") -> Icons.Default.RepeatOne
    combined.contains("repeat") || combined.contains("loop") -> Icons.Default.Repeat
    combined.contains("dislike") ||
      combined.contains("thumb_down") ||
      combined.contains("thumbs_down") ||
      combined.contains("thumbs down") ||
      combined.contains("ban") ||
      combined.contains("hide") -> Icons.Default.RemoveCircleOutline
    combined.contains("favorite") ||
      combined.contains("fav") ||
      combined.contains("star") ||
      combined.contains("heart") ||
      combined.contains("like") ||
      combined.contains("love") ||
      combined.contains("thumb_up") ||
      combined.contains("thumbs_up") ||
      combined.contains("thumbs up") -> if (isHighlighted) Icons.Default.Star else Icons.Default.StarBorder
    combined.contains("speed") || combined.contains("rate") -> Icons.Default.Speed
    combined.contains("sleep") || combined.contains("timer") -> Icons.Default.Timer
    combined.contains("queue") || combined.contains("playlist") -> Icons.AutoMirrored.Filled.QueueMusic
    combined.contains("add") || combined.contains("plus") -> Icons.Default.Add
    combined.contains("share") -> Icons.Default.Share
    else -> Icons.Default.Tune
  }
}

/**
 * Manages smooth, continuous drag-and-drop reordering for playback queue lists.
 *
 * Assigns each queue slot a stable, index-independent `Long` key that moves with the item across
 * reorders (including when duplicate tracks appear in the queue), so `LazyColumn` neither disposes
 * the dragged row nor cancels its `pointerInput` gesture after moving 1 step. Also coordinates
 * smooth edge auto-scrolling, overscroll clamping, and first-visible-item scroll anchoring.
 */
internal class QueueDragReorderController(
  private val listState: LazyListState,
  private val haptic: androidx.compose.ui.hapticfeedback.HapticFeedback,
  private val defaultItemHeightPx: Float,
  private val itemSpacingPx: Float,
  private val maxOverscrollPx: Float,
  private val autoScrollEdgeThresholdPx: Float,
  private val maxAutoScrollStepPx: Float,
) {
  private var entries: List<Pair<Long, String>> = emptyList()
  private var nextKey: Long = 1L

  var onMoveQueueItem: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> }

  var draggedKey by mutableStateOf<Long?>(null)
    private set
  var dragOffsetY by mutableFloatStateOf(0f)
    private set
  var isDragHandlePressed by mutableStateOf(false)
  var listCoordinates: LayoutCoordinates? = null
  var autoScrollSpeedPx by mutableFloatStateOf(0f)

  private var dragPointerRootY: Float? = null
  private var dragTopEdgeTriggerY: Float? = null
  private var dragBottomEdgeTriggerY: Float? = null

  val itemHeightsPx = mutableMapOf<Long, Float>()

  val isDragging: Boolean
    get() = draggedKey != null

  fun sync(queue: List<MusicTrack>) {
    val (updatedEntries, updatedNextKey) = MusicPlayerEngine.syncQueueStableKeys(
      existingEntries = entries,
      queue = queue,
      nextKey = nextKey,
    )
    entries = updatedEntries
    nextKey = updatedNextKey
    val activeKey = draggedKey
    if (activeKey != null && entries.none { it.first == activeKey }) {
      endDrag()
    }
  }

  fun keyForIndex(index: Int): Long {
    return entries.getOrNull(index)?.first ?: -(index.toLong() + 1L)
  }

  fun startDrag(itemKey: Long, startRootY: Float?) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    draggedKey = itemKey
    dragOffsetY = 0f
    dragPointerRootY = startRootY
    autoScrollSpeedPx = 0f
    val bounds = listCoordinates?.takeIf { it.isAttached }?.boundsInRoot()
    if (bounds != null && startRootY != null && bounds.bottom > bounds.top) {
      dragTopEdgeTriggerY = minOf(startRootY, bounds.top + autoScrollEdgeThresholdPx)
      dragBottomEdgeTriggerY = maxOf(startRootY, bounds.bottom - autoScrollEdgeThresholdPx)
    } else {
      dragTopEdgeTriggerY = null
      dragBottomEdgeTriggerY = null
    }
  }

  fun onDragDelta(itemKey: Long, deltaY: Float, pointerRootY: Float?) {
    if (draggedKey != itemKey) return
    if (pointerRootY != null) {
      dragPointerRootY = pointerRootY
    }
    var curIdx = entries.indexOfFirst { it.first == itemKey }
    if (curIdx !in entries.indices) return

    val firstVisibleIndex = listState.firstVisibleItemIndex
    val firstVisibleOffset = listState.firstVisibleItemScrollOffset

    var offset = dragOffsetY + deltaY
    var minMovedIdx = Int.MAX_VALUE
    var maxMovedIdx = Int.MIN_VALUE
    var movedAny = false
    val mutableEntries = entries.toMutableList()

    while (true) {
      if (offset > 0f && curIdx < mutableEntries.lastIndex) {
        val neighborKey = mutableEntries[curIdx + 1].first
        val stepPx = (itemHeightsPx[neighborKey] ?: itemHeightsPx[itemKey] ?: defaultItemHeightPx) + itemSpacingPx
        val threshold = stepPx * 0.5f
        if (offset > threshold) {
          val moved = mutableEntries.removeAt(curIdx)
          mutableEntries.add(curIdx + 1, moved)
          entries = mutableEntries.toList()
          onMoveQueueItem(curIdx, curIdx + 1)
          minMovedIdx = minOf(minMovedIdx, curIdx)
          maxMovedIdx = maxOf(maxMovedIdx, curIdx + 1)
          curIdx += 1
          offset -= stepPx
          movedAny = true
        } else {
          break
        }
      } else if (offset < 0f && curIdx > 0) {
        val neighborKey = mutableEntries[curIdx - 1].first
        val stepPx = (itemHeightsPx[neighborKey] ?: itemHeightsPx[itemKey] ?: defaultItemHeightPx) + itemSpacingPx
        val threshold = stepPx * 0.5f
        if (offset < -threshold) {
          val moved = mutableEntries.removeAt(curIdx)
          mutableEntries.add(curIdx - 1, moved)
          entries = mutableEntries.toList()
          onMoveQueueItem(curIdx, curIdx - 1)
          minMovedIdx = minOf(minMovedIdx, curIdx - 1)
          maxMovedIdx = maxOf(maxMovedIdx, curIdx)
          curIdx -= 1
          offset += stepPx
          movedAny = true
        } else {
          break
        }
      } else {
        break
      }
    }

    if (curIdx == 0 && offset < -maxOverscrollPx) {
      offset = -maxOverscrollPx
    } else if (curIdx == mutableEntries.lastIndex && offset > maxOverscrollPx) {
      offset = maxOverscrollPx
    }

    dragOffsetY = offset

    if (movedAny && firstVisibleIndex in minMovedIdx..maxMovedIdx) {
      listState.requestScrollToItem(firstVisibleIndex, firstVisibleOffset)
    }

    updateAutoScrollSpeed(
      pointerRootY = pointerRootY ?: dragPointerRootY,
      isPointerMove = pointerRootY != null,
    )
  }

  private fun updateAutoScrollSpeed(pointerRootY: Float?, isPointerMove: Boolean) {
    val activeKey = draggedKey
    if (activeKey == null || pointerRootY == null) {
      autoScrollSpeedPx = 0f
      return
    }
    val bounds = listCoordinates?.takeIf { it.isAttached }?.boundsInRoot() ?: run {
      autoScrollSpeedPx = 0f
      return
    }
    if (bounds.bottom <= bounds.top) {
      autoScrollSpeedPx = 0f
      return
    }
    val currentIndex = entries.indexOfFirst { it.first == activeKey }
    val canMoveBackward = currentIndex > 0
    val canMoveForward = currentIndex in 0 until entries.lastIndex

    val defaultTopTrigger = bounds.top + autoScrollEdgeThresholdPx
    val defaultBottomTrigger = bounds.bottom - autoScrollEdgeThresholdPx
    val topTrigger = dragTopEdgeTriggerY ?: defaultTopTrigger
    val bottomTrigger = dragBottomEdgeTriggerY ?: defaultBottomTrigger

    autoScrollSpeedPx = MusicPlayerEngine.calculateQueueDragAutoScrollSpeed(
      pointerY = pointerRootY,
      viewportTop = bounds.top,
      viewportBottom = bounds.bottom,
      edgeThresholdPx = autoScrollEdgeThresholdPx,
      maxScrollStepPx = maxAutoScrollStepPx,
      canScrollBackward = listState.canScrollBackward,
      canScrollForward = listState.canScrollForward,
      canMoveItemBackward = canMoveBackward,
      canMoveItemForward = canMoveForward,
      topEdgeTriggerY = topTrigger,
      bottomEdgeTriggerY = bottomTrigger,
    )

    if (isPointerMove) {
      dragTopEdgeTriggerY = minOf(defaultTopTrigger, maxOf(topTrigger, pointerRootY))
      dragBottomEdgeTriggerY = maxOf(defaultBottomTrigger, minOf(bottomTrigger, pointerRootY))
    }
  }

  fun endDrag() {
    draggedKey = null
    dragOffsetY = 0f
    isDragHandlePressed = false
    dragPointerRootY = null
    dragTopEdgeTriggerY = null
    dragBottomEdgeTriggerY = null
    autoScrollSpeedPx = 0f
  }
}

@Composable
internal fun rememberQueueDragReorderController(
  queue: List<MusicTrack>,
  listState: LazyListState,
  defaultItemHeightDp: Dp,
  itemSpacingDp: Dp,
  onMoveQueueItem: (fromIndex: Int, toIndex: Int) -> Unit,
): QueueDragReorderController {
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val defaultItemHeightPx = with(density) { defaultItemHeightDp.toPx() }
  val itemSpacingPx = with(density) { itemSpacingDp.toPx() }
  val maxOverscrollPx = with(density) { 16.dp.toPx() }
  val autoScrollEdgeThresholdPx = with(density) { 56.dp.toPx() }
  val maxAutoScrollStepPx = with(density) { 18.dp.toPx() }

  val controller = remember(listState, defaultItemHeightPx, itemSpacingPx) {
    QueueDragReorderController(
      listState = listState,
      haptic = haptic,
      defaultItemHeightPx = defaultItemHeightPx,
      itemSpacingPx = itemSpacingPx,
      maxOverscrollPx = maxOverscrollPx,
      autoScrollEdgeThresholdPx = autoScrollEdgeThresholdPx,
      maxAutoScrollStepPx = maxAutoScrollStepPx,
    )
  }
  controller.onMoveQueueItem = onMoveQueueItem
  controller.sync(queue)

  LaunchedEffect(controller, controller.draggedKey, controller.autoScrollSpeedPx) {
    val activeKey = controller.draggedKey ?: return@LaunchedEffect
    if (controller.autoScrollSpeedPx == 0f) return@LaunchedEffect
    while (isActive && controller.draggedKey == activeKey && controller.autoScrollSpeedPx != 0f) {
      val speed = controller.autoScrollSpeedPx
      val canScroll = if (speed < 0f) listState.canScrollBackward else listState.canScrollForward
      if (!canScroll) {
        controller.autoScrollSpeedPx = 0f
        break
      }
      val consumed = listState.scrollBy(speed)
      if (consumed != 0f) {
        controller.onDragDelta(activeKey, consumed, pointerRootY = null)
      } else {
        controller.autoScrollSpeedPx = 0f
        break
      }
      delay(16L)
    }
  }

  return controller
}

/**
 * Slide-up Playback Queue Sheet Panel inside the Full Music Player.
 */
@Composable
internal fun PlaybackQueueSheetContent(
  queue: List<MusicTrack>,
  currentQueueIndex: Int,
  currentTrackId: String? = null,
  isPlaying: Boolean,
  shuffleMode: MusicShuffleMode = MusicShuffleMode.OFF,
  isExpanded: Boolean,
  isSheetSettledExpanded: Boolean = isExpanded,
  queueOpenCount: Int = 0,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  usePlayerBackground: Boolean = false,
  onSelectQueueIndex: (Int) -> Unit,
  onMoveQueueItem: (fromIndex: Int, toIndex: Int) -> Unit,
  onSaveQueueAsPlaylist: () -> Unit,
) {
  val focusedQueueIndex = remember(queue, currentQueueIndex, currentTrackId) {
    MusicPlayerEngine.resolveFocusedQueueIndex(
      queue = queue,
      currentQueueIndex = currentQueueIndex,
      currentTrackId = currentTrackId,
    )
  }
  val queueListState = rememberLazyListState(
    initialFirstVisibleItemIndex = focusedQueueIndex.coerceAtLeast(0),
  )

  val reorderController = rememberQueueDragReorderController(
    queue = queue,
    listState = queueListState,
    defaultItemHeightDp = 64.dp,
    itemSpacingDp = 8.dp,
    onMoveQueueItem = onMoveQueueItem,
  )

  val primaryTextColor = if (usePlayerBackground) Color.White else MaterialTheme.colorScheme.onSurface
  val secondaryTextColor = if (usePlayerBackground) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
  val activeHighlightColor = if (usePlayerBackground) accentColor else MaterialTheme.colorScheme.primary

  LaunchedEffect(isExpanded, isSheetSettledExpanded, queueOpenCount) {
    if ((isExpanded || isSheetSettledExpanded) && focusedQueueIndex in queue.indices && !reorderController.isDragging) {
      queueListState.scrollToItem(focusedQueueIndex)
    }
  }

  LaunchedEffect(focusedQueueIndex, queue.size) {
    if (focusedQueueIndex in queue.indices && !reorderController.isDragging) {
      if (!isExpanded || !queueListState.isItemFullyVisible(focusedQueueIndex)) {
        queueListState.scrollToItem(focusedQueueIndex)
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("music_queue_sheet"),
  ) {
    // Top of Song Queue Action Bar: Save Queue as Playlist
    if (queue.isNotEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (shuffleMode.isEnabled) {
            "${queue.size} songs in queue • ${shuffleMode.displayName}"
          } else {
            "${queue.size} songs in queue"
          },
          style = MaterialTheme.typography.bodySmall,
          color = secondaryTextColor,
        )
        FilledTonalButton(
          onClick = onSaveQueueAsPlaylist,
          shape = CircleShape,
          colors = if (usePlayerBackground) {
            ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.16f),
              contentColor = Color.White,
            )
          } else {
            ButtonDefaults.filledTonalButtonColors()
          },
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("save_queue_as_playlist_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Save as Playlist",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }

    // Expanded Queue Content
    if (queue.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No songs in queue — select a track or album to start listening!",
          style = MaterialTheme.typography.bodyMedium,
          color = secondaryTextColor,
          textAlign = TextAlign.Center,
        )
      }
    } else {
      LazyColumn(
        state = queueListState,
        userScrollEnabled = !reorderController.isDragging && !reorderController.isDragHandlePressed,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .onGloballyPositioned { reorderController.listCoordinates = it }
          .testTag("music_queue_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        itemsIndexed(queue, key = { idx, _ -> reorderController.keyForIndex(idx) }) { index, item ->
          val itemKey = reorderController.keyForIndex(index)
          val isCurrent = index == focusedQueueIndex
          val isDragging = reorderController.draggedKey == itemKey
          val dragScale by animateFloatAsState(
            targetValue = if (isDragging) 1.02f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "queueSheetItemDragScale",
          )
          val currentDragScale by rememberUpdatedState(dragScale)
          var dragHandleCoords by remember(itemKey) { mutableStateOf<LayoutCoordinates?>(null) }
          var lastDownLocalOffset by remember(itemKey) { mutableStateOf<Offset?>(null) }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (usePlayerBackground) {
              if (isCurrent) accentColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f)
            } else {
              if (isCurrent) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceContainer
              }
            },
            shadowElevation = if (isDragging) 8.dp else 0.dp,
            border = if (isCurrent || isDragging) {
              BorderStroke(1.dp, activeHighlightColor.copy(alpha = if (usePlayerBackground) 0.7f else 0.6f))
            } else if (usePlayerBackground) {
              BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            } else {
              null
            },
            modifier = Modifier
              .fillMaxWidth()
              .animateItem(
                fadeInSpec = null,
                fadeOutSpec = null,
                placementSpec = if (isDragging) {
                  null
                } else {
                  spring(
                    stiffness = Spring.StiffnessMediumLow,
                    visibilityThreshold = IntOffset.VisibilityThreshold,
                  )
                },
              )
              .zIndex(if (isDragging) 1f else 0f)
              .onSizeChanged { size ->
                if (size.height > 0) {
                  reorderController.itemHeightsPx[itemKey] = size.height.toFloat()
                }
              }
              .graphicsLayer {
                translationY = if (isDragging) reorderController.dragOffsetY else 0f
                scaleX = dragScale
                scaleY = dragScale
              }
              .clip(RoundedCornerShape(14.dp))
              .clickable(enabled = !reorderController.isDragging) { onSelectQueueIndex(index) }
              .semantics { selected = isCurrent }
              .testTag("music_queue_item_$index"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .semantics(mergeDescendants = true) {}
                    .onGloballyPositioned { dragHandleCoords = it }
                    .pointerInput(itemKey) {
                      awaitPointerEventScope {
                        while (true) {
                          val event = awaitPointerEvent(PointerEventPass.Initial)
                          val firstNewDown = event.changes.firstOrNull { it.pressed && !it.previousPressed }
                          if (firstNewDown != null) {
                            lastDownLocalOffset = firstNewDown.position
                          }
                          reorderController.isDragHandlePressed = event.changes.any { it.pressed }
                        }
                      }
                    }
                    .pointerInput(itemKey) {
                      var draggingThis = false
                      try {
                        detectDragGestures(
                          onDragStart = { startOffset ->
                            draggingThis = true
                            val initialLocalOffset = lastDownLocalOffset ?: startOffset
                            val startRootY = dragHandleCoords
                              ?.takeIf { it.isAttached }
                              ?.localToRoot(initialLocalOffset)
                              ?.y
                            reorderController.startDrag(itemKey, startRootY)
                          },
                          onDrag = { change, dragAmount ->
                            change.consume()
                            val pointerRootY = dragHandleCoords
                              ?.takeIf { it.isAttached }
                              ?.localToRoot(change.position)
                              ?.y
                            reorderController.onDragDelta(
                              itemKey = itemKey,
                              deltaY = dragAmount.y * currentDragScale,
                              pointerRootY = pointerRootY,
                            )
                          },
                          onDragEnd = {
                            draggingThis = false
                            lastDownLocalOffset = null
                            reorderController.endDrag()
                          },
                          onDragCancel = {
                            draggingThis = false
                            lastDownLocalOffset = null
                            reorderController.endDrag()
                          },
                        )
                      } finally {
                        if (draggingThis) {
                          lastDownLocalOffset = null
                          reorderController.endDrag()
                        }
                      }
                    }
                    .testTag("music_queue_drag_handle_$index"),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = "Drag to reorder",
                    tint = if (isDragging) activeHighlightColor else secondaryTextColor,
                    modifier = Modifier.size(20.dp),
                  )
                }

                Box(contentAlignment = Alignment.Center) {
                  TrackArtworkThumbnail(
                    track = item,
                    size = 40.dp,
                    shape = RoundedCornerShape(10.dp),
                  )
                  if (isCurrent) {
                    Box(
                      modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.42f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Now Playing" else "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = "#${index + 1}",
                      style = MaterialTheme.typography.labelSmall,
                      fontFamily = FontFamily.Monospace,
                      fontWeight = FontWeight.Bold,
                      color = if (isCurrent) {
                        activeHighlightColor
                      } else {
                        secondaryTextColor
                      },
                    )
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.Bold,
                      color = if (isCurrent) {
                        activeHighlightColor
                      } else {
                        primaryTextColor
                      },
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false),
                    )
                  }
                  Text(
                    text = "${item.artist} • ${item.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = item.durationFormatted,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = if (isCurrent) {
                  activeHighlightColor
                } else {
                  primaryTextColor
                },
              )
            }
          }
        }
      }
    }
  }
}


