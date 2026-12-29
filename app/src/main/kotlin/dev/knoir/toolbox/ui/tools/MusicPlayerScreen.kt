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
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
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
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.PushPin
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
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class MusicItemActionDispatcher(
  val onPlayTracks: (List<MusicTrack>) -> Unit = {},
  val onShuffleTracks: (List<MusicTrack>) -> Unit = {},
  val onPlayMix: (MusicMixSeed) -> Unit = {},
  val onPlayNext: (List<MusicTrack>) -> Unit = {},
  val onAddToQueue: (List<MusicTrack>) -> Unit = {},
  val onAddToPlaylist: (List<MusicTrack>) -> Unit = {},
  val onRemoveFromPlaylist: ((MusicTrack) -> Unit)? = null,
  val onGoToArtist: (MusicTrack) -> Unit = {},
  val onGoToAlbum: (MusicTrack) -> Unit = {},
  val onTrackDetails: (MusicTrack) -> Unit = {},
  val onEditAudio: (MusicTrack) -> Unit = {},
  val onConvertTrack: (MusicTrack) -> Unit = {},
  val onArchiveTracks: (List<MusicTrack>) -> Unit = {},
  val onSaveToNotes: (String, List<MusicTrack>) -> Unit = { _, _ -> },
  val onOpenInFiles: (MusicTrack) -> Unit = {},
  val onOpenWith: (MusicTrack) -> Unit = {},
  val onShareTracks: (List<MusicTrack>) -> Unit = {},
  val onDuplicateTrack: (MusicTrack) -> Unit = {},
  val onRenameTrack: (MusicTrack) -> Unit = {},
  val onDeleteTrack: (MusicTrack) -> Unit = {},
  val onRenameArtist: (MusicArtist) -> Unit = {},
  val onDeleteArtist: (MusicArtist) -> Unit = {},
  val onRenameAlbum: (MusicAlbum) -> Unit = {},
  val onDeleteAlbum: (MusicAlbum) -> Unit = {},
  val onRenameGenre: (MusicGenre) -> Unit = {},
  val onDeleteGenre: (MusicGenre) -> Unit = {},
  val onRenamePlaylist: (MusicPlaylist) -> Unit = {},
  val onDeletePlaylist: (MusicPlaylist) -> Unit = {},
)

internal enum class BulkDeleteCollectionKind(val label: String) {
  ARTIST("Artist"),
  ALBUM("Album"),
  GENRE("Genre"),
}

internal data class BulkDeleteMusicCollectionTarget(
  val kind: BulkDeleteCollectionKind,
  val name: String,
  val artistScope: String = "",
  val songCount: Int,
  val subtitle: String,
)

internal val LocalMusicItemActions = compositionLocalOf { MusicItemActionDispatcher() }

internal data class MusicSelectionController(
  val isSelectionMode: Boolean = false,
  val selectedKeys: Set<String> = emptySet(),
  val onToggleSelection: (String) -> Unit = {},
  val onLongPressSelect: (String) -> Unit = {},
) {
  fun isSelected(key: String): Boolean = key in selectedKeys
}

internal val LocalMusicSelectionController = compositionLocalOf { MusicSelectionController() }

internal val ArtworkOverlayButtonBackground = Color.Black.copy(alpha = 0.45f)

internal val MusicFavoriteHeartColor = Color(0xFFFF80AB)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MusicPlayerScreen(
  modifier: Modifier = Modifier,
  initialFile: File? = null,
  initialDirectory: File? = null,
  initialTracks: List<MusicTrack>? = null,
  initialTab: MusicLibraryTab? = null,
  initialViewMode: MusicViewMode? = null,
  initialPlayerExpanded: Boolean = false,
  initialQueueExpanded: Boolean = false,
  initialGrantedFolderPaths: Set<String>? = null,
  onRequestFolderSystemAccess: ((MusicFolder, (Boolean) -> Unit) -> Unit)? = null,
  onRequestAddCustomFolder: (((MusicFolder?) -> Unit) -> Unit)? = null,
  onOpenColorPicker: ((String) -> Unit)? = null,
  onNavigateBack: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val haptic = LocalHapticFeedback.current
  val activity = remember(context) { context.findActivity() }
  val effectiveInitialDir = initialDirectory ?: initialFile?.parentFile

  val session = remember(
    context,
    activity,
    effectiveInitialDir,
    initialTracks,
    initialTab,
    initialViewMode,
    initialPlayerExpanded,
    initialQueueExpanded,
    initialGrantedFolderPaths,
    isInspection,
  ) {
    MusicPlayerEngine.getOrCreatePlaybackSession(
      context = context,
      activity = activity,
      initialDirectory = effectiveInitialDir,
      initialTracks = initialTracks,
      initialTab = initialTab,
      initialViewMode = initialViewMode,
      initialPlayerExpanded = initialPlayerExpanded,
      initialQueueExpanded = initialQueueExpanded,
      initialGrantedFolderPaths = initialGrantedFolderPaths,
      isInspection = isInspection,
    )
  }

  LaunchedEffect(initialPlayerExpanded) {
    if (initialPlayerExpanded) {
      session.expandFullPlayer()
    }
  }

  // Scoped Storage & Custom Folders State
  val isMusicFolderGranted = session.isMusicFolderGranted
  val pendingPermissionFolderPath = session.pendingPermissionFolderPath
  val customFolders = session.customFolders
  val selectedCustomFolderPath = session.selectedCustomFolderPath
  val selectedCustomFolder = session.selectedCustomFolder
  val isSortSavedForCurrentScope = session.isSortSavedForCurrentScope
  val currentSortSaveLabel = session.currentSortSaveLabel

  var folderAwaitingSystemResult by remember { mutableStateOf<MusicFolder?>(null) }

  val folderAccessLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    val targetFolder = folderAwaitingSystemResult
    folderAwaitingSystemResult = null
    if (targetFolder != null && result.resultCode == Activity.RESULT_OK) {
      val treeUri = result.data?.data
      if (treeUri != null) {
        try {
          val takeFlags = (result.data?.flags ?: 0) and
            (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
          context.contentResolver.takePersistableUriPermission(
            treeUri,
            if (takeFlags != 0) takeFlags else (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION),
          )
        } catch (_: Throwable) {}
      }
      session.grantFolderAccess(targetFolder)
    }
  }

  val addCustomFolderLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
      val treeUri = result.data?.data
      if (treeUri != null) {
        try {
          val takeFlags = (result.data?.flags ?: 0) and
            (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
          context.contentResolver.takePersistableUriPermission(
            treeUri,
            if (takeFlags != 0) takeFlags else (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION),
          )
        } catch (_: Throwable) {}
        val resolvedFolder = MusicPlayerEngine.resolveCustomFolderFromTreeUri(treeUri)
        if (resolvedFolder != null) {
          session.addCustomFolder(resolvedFolder)
        }
      }
    }
  }

  fun requestSystemFolderAccess(folder: MusicFolder = MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER) {
    if (onRequestFolderSystemAccess != null) {
      onRequestFolderSystemAccess(folder) { granted ->
        if (granted) {
          session.grantFolderAccess(folder)
        }
      }
      return
    }
    try {
      folderAwaitingSystemResult = folder
      folderAccessLauncher.launch(MusicPlayerEngine.createFolderAccessIntent(folder))
    } catch (_: Throwable) {
      folderAwaitingSystemResult = null
      session.grantFolderAccess(folder)
    }
  }

  fun requestAddCustomFolder() {
    if (onRequestAddCustomFolder != null) {
      onRequestAddCustomFolder { addedFolder ->
        if (addedFolder != null) {
          session.addCustomFolder(addedFolder)
        }
      }
      return
    }
    try {
      addCustomFolderLauncher.launch(MusicPlayerEngine.createAddCustomFolderIntent())
    } catch (_: Throwable) {}
  }

  // Library Tab Order & Selected Tab: Artists, Albums, Songs, Genres, Playlists
  val tabOrder = session.tabOrder
  val selectedTab = session.selectedTab
  var sectionFocusVersion by remember { mutableIntStateOf(0) }

  fun updateTab(tab: MusicLibraryTab) {
    session.updateTab(tab)
    sectionFocusVersion++
  }

  fun moveSectionTab(fromIndex: Int, toIndex: Int) {
    if (session.reorderTabs(fromIndex, toIndex)) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  // View Mode: List vs Card
  val viewMode = session.viewMode
  val cardsPerRow = session.cardsPerRow

  fun updateViewMode(mode: MusicViewMode) {
    session.updateViewMode(mode)
    sectionFocusVersion++
  }

  fun updateCardsPerRow(count: Int) {
    session.updateCardsPerRow(count)
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
  }

  // Sort & Group Order
  val sortOrder = session.sortOrder
  val groupOption = session.groupOption
  val randomSortSeed = session.randomSortSeed

  fun updateSortOrder(order: MusicSortOrder) {
    session.updateSortOrder(order)
    sectionFocusVersion++
  }

  fun updateGroupOption(option: MusicGroupOption) {
    session.updateGroupOption(option)
    sectionFocusVersion++
  }

  fun toggleSaveSortForCurrentScope() {
    session.toggleSaveSortForCurrentScope()
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
  }

  // Shuffle & Repeat
  val shuffleMode = session.shuffleMode
  val isShuffleEnabled = session.isShuffleEnabled

  fun cycleShuffleMode() {
    session.cycleShuffleMode()
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  val repeatMode = session.repeatMode

  fun cycleRepeatMode() {
    session.cycleRepeatMode()
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  // Favorites (Songs, Artists, Albums, and Genres — only song favoriteIds populate the default Favorites playlist)
  val favoriteIds = session.favoriteIds
  val favoriteArtists = session.favoriteArtists
  val favoriteAlbums = session.favoriteAlbums
  val favoriteGenres = session.favoriteGenres

  fun toggleFavorite(trackId: String) {
    session.toggleFavorite(trackId)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun toggleFavoriteArtist(artistName: String) {
    session.toggleFavoriteArtist(artistName)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun toggleFavoriteAlbum(album: MusicAlbum) {
    session.toggleFavoriteAlbum(album)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun toggleFavoriteGenre(genreName: String) {
    session.toggleFavoriteGenre(genreName)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  var showFavoriteArtistsOnly by session::showFavoriteArtistsOnly
  var showFavoriteAlbumsOnly by session::showFavoriteAlbumsOnly
  var showFavoriteSongsOnly by session::showFavoriteSongsOnly
  var showFavoriteGenresOnly by session::showFavoriteGenresOnly

  // Frozen UI snapshots of play statistics so views and playlists do not reorder or update live
  // while music is playing and the user is viewing them.
  val viewPlayStats = session.viewPlayStats
  val homePlayStats = session.homePlayStats

  // Playlists (persisted in SharedPreferences; Favorites, Most Played & Recently Played are built-in dynamic playlists)
  val savedPlaylistEntries = session.savedPlaylistEntries

  fun saveQueueAsPlaylist(name: String, tracksToSave: List<MusicTrack>) {
    session.saveQueueAsPlaylist(name, tracksToSave)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun deletePlaylist(playlistId: String) {
    if (MusicPlayerEngine.isProtectedPlaylistId(playlistId)) return
    session.deletePlaylist(playlistId)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  // Search state
  var isSearchActive by session::isSearchActive
  var searchQuery by session::searchQuery

  // Drill-down selection state (Artist detail, Album detail, Genre detail, Playlist detail)
  var selectedArtistName by session::selectedArtistName
  var selectedAlbumKey by session::selectedAlbumKey
  var selectedGenreName by session::selectedGenreName
  var selectedPlaylistId by session::selectedPlaylistId

  fun clearDrillDown() {
    session.clearDrillDown()
    sectionFocusVersion++
  }

  val allTracks = session.allTracks
  val sortedLibraryTracks = session.sortedLibraryTracks
  val trackLyricsMap = session.trackLyricsMap
  val transcribingTrackIds = session.transcribingTrackIds
  val hasDrillDown = selectedArtistName != null || selectedAlbumKey != null || selectedGenreName != null || selectedPlaylistId != null

  val songsSearchQuery = if (!hasDrillDown && (selectedCustomFolder != null || selectedTab == MusicLibraryTab.SONGS)) searchQuery else ""
  val activeFavoriteSongIdsForFilter = if (showFavoriteSongsOnly) favoriteIds else emptySet()
  val sortedTracks = remember(
    sortedLibraryTracks,
    showFavoriteSongsOnly,
    activeFavoriteSongIdsForFilter,
    songsSearchQuery,
    trackLyricsMap,
  ) {
    val base = if (showFavoriteSongsOnly) {
      sortedLibraryTracks.filter { it.id in activeFavoriteSongIdsForFilter }
    } else {
      sortedLibraryTracks
    }
    MusicPlayerEngine.filterTracks(base, songsSearchQuery, trackLyricsMap)
  }

  val customFolderTracks = remember(
    sortedLibraryTracks,
    selectedCustomFolder,
    showFavoriteSongsOnly,
    activeFavoriteSongIdsForFilter,
    songsSearchQuery,
    trackLyricsMap,
  ) {
    val folder = selectedCustomFolder
    if (folder == null) {
      emptyList()
    } else {
      val inFolder = sortedLibraryTracks.filter { track ->
        MusicPlayerEngine.isTrackInFolder(track, folder)
      }
      val base = if (showFavoriteSongsOnly) {
        inFolder.filter { it.id in activeFavoriteSongIdsForFilter }
      } else {
        inFolder
      }
      MusicPlayerEngine.filterTracks(base, songsSearchQuery, trackLyricsMap)
    }
  }

  val baseArtists = session.libraryArtists
  val artistsSearchQuery = if (!hasDrillDown && selectedCustomFolder == null && selectedTab == MusicLibraryTab.ARTISTS) searchQuery else ""
  val activeFavoriteArtistsForFilter = if (showFavoriteArtistsOnly) favoriteArtists else emptySet()
  val allArtists = remember(
    baseArtists,
    showFavoriteArtistsOnly,
    activeFavoriteArtistsForFilter,
    artistsSearchQuery,
    trackLyricsMap,
    sortOrder,
    viewPlayStats,
    randomSortSeed,
  ) {
    val base = if (showFavoriteArtistsOnly) {
      baseArtists.filter { MusicPlayerEngine.isArtistFavorite(it, activeFavoriteArtistsForFilter) }
    } else {
      baseArtists
    }
    val filtered = MusicPlayerEngine.filterArtists(base, artistsSearchQuery, trackLyricsMap)
    MusicPlayerEngine.sortArtists(
      artists = filtered,
      sortOrder = sortOrder,
      playStats = viewPlayStats,
      randomSeed = randomSortSeed,
    )
  }

  val baseAlbums = session.libraryAlbums
  val albumsSearchQuery = if (!hasDrillDown && selectedCustomFolder == null && selectedTab == MusicLibraryTab.ALBUMS) searchQuery else ""
  val activeFavoriteAlbumsForFilter = if (showFavoriteAlbumsOnly) favoriteAlbums else emptySet()
  val allAlbums = remember(
    baseAlbums,
    showFavoriteAlbumsOnly,
    activeFavoriteAlbumsForFilter,
    albumsSearchQuery,
    trackLyricsMap,
    sortOrder,
    viewPlayStats,
    randomSortSeed,
  ) {
    val base = if (showFavoriteAlbumsOnly) {
      baseAlbums.filter { MusicPlayerEngine.isAlbumFavorite(it, activeFavoriteAlbumsForFilter) }
    } else {
      baseAlbums
    }
    val filtered = MusicPlayerEngine.filterAlbums(base, albumsSearchQuery, trackLyricsMap)
    MusicPlayerEngine.sortAlbums(
      albums = filtered,
      sortOrder = sortOrder,
      playStats = viewPlayStats,
      randomSeed = randomSortSeed,
    )
  }

  val baseGenres = session.libraryGenres
  val genresSearchQuery = if (!hasDrillDown && selectedCustomFolder == null && selectedTab == MusicLibraryTab.GENRES) searchQuery else ""
  val activeFavoriteGenresForFilter = if (showFavoriteGenresOnly) favoriteGenres else emptySet()
  val allGenres = remember(
    baseGenres,
    showFavoriteGenresOnly,
    activeFavoriteGenresForFilter,
    genresSearchQuery,
    trackLyricsMap,
    sortOrder,
    viewPlayStats,
    randomSortSeed,
  ) {
    val base = if (showFavoriteGenresOnly) {
      baseGenres.filter { MusicPlayerEngine.isGenreFavorite(it, activeFavoriteGenresForFilter) }
    } else {
      baseGenres
    }
    val filtered = MusicPlayerEngine.filterGenres(base, genresSearchQuery, trackLyricsMap)
    MusicPlayerEngine.sortGenres(
      genres = filtered,
      sortOrder = sortOrder,
      playStats = viewPlayStats,
      randomSeed = randomSortSeed,
    )
  }

  val basePlaylists = session.basePlaylists
  val playlistsSearchQuery = if (!hasDrillDown && selectedCustomFolder == null && selectedTab == MusicLibraryTab.PLAYLISTS) searchQuery else ""
  val pinnedPlaylistIds = session.pinnedPlaylistIds
  val allPlaylists = remember(
    basePlaylists,
    playlistsSearchQuery,
    trackLyricsMap,
    sortOrder,
    viewPlayStats,
    randomSortSeed,
    pinnedPlaylistIds,
  ) {
    val filtered = MusicPlayerEngine.filterPlaylists(basePlaylists, playlistsSearchQuery, trackLyricsMap)
    MusicPlayerEngine.partitionAndSortPlaylistsWithPins(
      playlists = filtered,
      pinnedPlaylistIds = pinnedPlaylistIds,
      sortOrder = sortOrder,
      playStats = viewPlayStats,
      randomSeed = randomSortSeed,
      preserveUnpinnedOrderOnDefaultSort = true,
    )
  }

  val homeRefreshGeneration = session.homeRefreshGeneration
  val baseHomePlaylists = session.homeFeedPlaylists
  val homeSearchQuery = if (!hasDrillDown && selectedCustomFolder == null && selectedTab == MusicLibraryTab.HOME) searchQuery else ""
  val allHomePlaylists = remember(
    baseHomePlaylists,
    homeSearchQuery,
    trackLyricsMap,
    sortOrder,
    homePlayStats,
    randomSortSeed,
    pinnedPlaylistIds,
  ) {
    val filtered = MusicPlayerEngine.filterPlaylists(baseHomePlaylists, homeSearchQuery, trackLyricsMap)
    MusicPlayerEngine.partitionAndSortPlaylistsWithPins(
      playlists = filtered,
      pinnedPlaylistIds = pinnedPlaylistIds,
      sortOrder = sortOrder,
      playStats = homePlayStats,
      randomSeed = randomSortSeed,
      preserveUnpinnedOrderOnDefaultSort = true,
    )
  }

  // Playback Queue & Active Track State (managed by MusicPlaybackSession so playback continues across tool switches)
  val playbackQueue = session.playbackQueue
  val currentQueueIndex = session.currentQueueIndex
  val currentTrack: MusicTrack? = session.currentTrack

  val isPlaying = session.isPlaying
  var isPlayerExpanded by session::isPlayerExpanded

  // Speed & Sleep Timer & Modals (volume is left to the system media volume)
  val playbackSpeed = session.playbackSpeed
  val sleepTimerPreset = session.sleepTimerPreset
  var showQueueSheet by session::showQueueSheet
  var showSavePlaylistDialog by rememberSaveable { mutableStateOf(false) }
  var showTrackInfoDialog by rememberSaveable { mutableStateOf(false) }
  var showAddMusicAppDialog by rememberSaveable { mutableStateOf(false) }
  var trackForDetailsDialog by remember { mutableStateOf<MusicTrack?>(null) }
  var tracksForAddToPlaylistDialog by remember { mutableStateOf<List<MusicTrack>?>(null) }
  var trackForRenameDialog by remember { mutableStateOf<MusicTrack?>(null) }
  var trackForDeleteDialog by remember { mutableStateOf<MusicTrack?>(null) }
  var artistForRenameDialog by remember { mutableStateOf<MusicArtist?>(null) }
  var albumForRenameDialog by remember { mutableStateOf<MusicAlbum?>(null) }
  var genreForRenameDialog by remember { mutableStateOf<MusicGenre?>(null) }
  var bulkDeleteTarget by remember { mutableStateOf<BulkDeleteMusicCollectionTarget?>(null) }
  var playlistForRenameDialog by remember { mutableStateOf<MusicPlaylist?>(null) }
  var playlistForDeleteDialog by remember { mutableStateOf<MusicPlaylist?>(null) }
  var isSelectionMode by rememberSaveable { mutableStateOf(false) }
  var selectedItemKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
  var showMultiSelectDeleteDialog by remember { mutableStateOf(false) }
  var inlineColorPickerHex by rememberSaveable { mutableStateOf<String?>(null) }
  var showSortMenu by remember { mutableStateOf(false) }
  var lyricsEditorRequest by remember { mutableStateOf<LyricsEditorSessionRequest?>(null) }
  var nextLyricsEditorSessionId by remember { mutableLongStateOf(1L) }
  val crossToolHostState = rememberCrossToolFileHostState()

  fun clearSelection() {
    isSelectionMode = false
    selectedItemKeys = emptySet()
    showMultiSelectDeleteDialog = false
  }

  fun toggleItemSelection(key: String) {
    val updated = if (key in selectedItemKeys) {
      selectedItemKeys - key
    } else {
      selectedItemKeys + key
    }
    selectedItemKeys = updated
    if (updated.isEmpty()) {
      isSelectionMode = false
    }
  }

  fun enterSelectionWithItem(key: String) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    if (!isSelectionMode) {
      isSelectionMode = true
      selectedItemKeys = setOf(key)
    } else {
      toggleItemSelection(key)
    }
  }

  fun openColorInColorsTool(hex: String) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    if (onOpenColorPicker != null) {
      onOpenColorPicker(hex)
    } else {
      inlineColorPickerHex = hex
    }
  }

  fun stepToTrack(
    newIndex: Int,
    autoPlay: Boolean = isPlaying,
  ) {
    session.stepToTrack(newIndex, autoPlay = autoPlay)
  }

  fun playTrackInContext(
    track: MusicTrack,
    contextTracks: List<MusicTrack>,
  ) {
    MusicPlayerEngine.pauseExternalSystemMediaIfPlaying(context)
    session.playTrackInContext(track, contextTracks)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun playShuffledContext(
    contextTracks: List<MusicTrack>,
  ) {
    MusicPlayerEngine.pauseExternalSystemMediaIfPlaying(context)
    session.playShuffledContext(contextTracks)
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun skipToNext(userInitiated: Boolean = true) {
    session.skipToNext(userInitiated = userInitiated)
  }

  fun skipToPrevious() {
    session.skipToPrevious()
  }

  fun moveQueueItem(fromIndex: Int, toIndex: Int) {
    if (session.moveQueueItem(fromIndex, toIndex)) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  // Hardware volume keys control the system media volume while the Music tool is open or playing in the background
  DisposableEffect(context, session) {
    val previousStream = activity?.volumeControlStream
    activity?.volumeControlStream = AudioManager.STREAM_MUSIC
    onDispose {
      session.flushPlayStats()
      if (activity != null && previousStream != null && !session.isActiveSystemMediaPlayer) {
        activity.volumeControlStream = previousStream
      }
    }
  }

  // If launched with a specific audio file from the Files tool, start playing it in its folder context
  LaunchedEffect(initialFile?.absolutePath) {
    val file = initialFile
    if (file != null && file.exists() && file.isFile) {
      val existing = session.allTracks.find { it.file?.absolutePath?.equals(file.absolutePath, ignoreCase = true) == true }
      val targetTrack = existing ?: MusicPlayerEngine.buildTrackFromFile(file, inspectMetadataRetriever = !isInspection)
      val contextList = if (existing != null) {
        session.allTracks
      } else {
        listOf(targetTrack) + session.allTracks
      }
      session.playTrackInContext(targetTrack, contextList)
    }
  }

  // Observe external Android system media player sessions when built-in player is idle
  val lifecycleOwner = LocalLifecycleOwner.current
  var isSystemMediaListenerEnabled by remember(context, isInspection) {
    mutableStateOf(
      if (isInspection) true else MusicPlayerEngine.isSystemMediaListenerEnabled(context)
    )
  }
  val storagePermissionSettingGranted = dev.knoir.toolbox.ui.main.NavigationPreferencesBridge.isPermissionGranted(
    dev.knoir.toolbox.ui.main.AppPermission.STORAGE
  )
  val notificationPermissionSettingGranted = dev.knoir.toolbox.ui.main.NavigationPreferencesBridge.isPermissionGranted(
    dev.knoir.toolbox.ui.main.AppPermission.POST_NOTIFICATIONS
  )
  val mediaNotificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted && !isInspection) {
      session.syncSystemMediaControls(forceMetadataUpdate = true)
    }
  }
  LaunchedEffect(isPlaying, notificationPermissionSettingGranted, isInspection) {
    if (!isInspection) {
      session.syncSystemMediaControls(forceMetadataUpdate = true)
      if (
        isPlaying &&
        notificationPermissionSettingGranted &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
      ) {
        try {
          mediaNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } catch (_: Throwable) {}
      }
    }
  }
  LaunchedEffect(context, isInspection, storagePermissionSettingGranted) {
    if (!isInspection) {
      session.syncFullFilesPermissionState()
      isSystemMediaListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(context)
      MusicPlayerEngine.syncExternalSystemMediaSessions(context)
    }
  }
  DisposableEffect(lifecycleOwner, context, isInspection) {
    if (isInspection) {
      onDispose {}
    } else {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          session.syncFullFilesPermissionState()
          isSystemMediaListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(context)
          MusicPlayerEngine.syncExternalSystemMediaSessions(context)
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }
  }

  val isInternalActiveMedia = session.isActiveSystemMediaPlayer
  val externalSystemMedia = MusicPlayerEngine.externalSystemMediaInfo
    ?.takeUnless { MusicPlayerEngine.isIgnoredExternalSystemMediaInfo(it, context) }
  var isControllingExternalMedia by remember {
    mutableStateOf(
      !isInternalActiveMedia &&
        externalSystemMedia != null &&
        (externalSystemMedia.isPlaying || currentTrack == null || !session.hasSystemAudioFocus)
    )
  }
  LaunchedEffect(
    isPlaying,
    isInternalActiveMedia,
    externalSystemMedia?.isPlaying,
    externalSystemMedia == null,
    currentTrack == null,
  ) {
    if (isInternalActiveMedia || externalSystemMedia == null) {
      isControllingExternalMedia = false
    } else if (externalSystemMedia.isPlaying || currentTrack == null || !session.hasSystemAudioFocus) {
      isControllingExternalMedia = true
    }
  }
  val activeExternalMedia: SystemMediaPlayingInfo? =
    if (!isInternalActiveMedia && externalSystemMedia != null && (externalSystemMedia.isPlaying || isControllingExternalMedia || currentTrack == null)) {
      externalSystemMedia
    } else {
      null
    }

  var externalLivePositionMs by remember(activeExternalMedia?.title, activeExternalMedia?.positionMs) {
    mutableLongStateOf(MusicPlayerEngine.currentExternalSystemMediaPositionMs())
  }
  var isDraggingExternalSeek by remember { mutableStateOf(false) }
  var dragExternalSeekFraction by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(
    activeExternalMedia?.isPlaying,
    activeExternalMedia?.positionMs,
    activeExternalMedia?.positionUpdateElapsedRealtimeMs,
  ) {
    val ext = activeExternalMedia ?: return@LaunchedEffect
    externalLivePositionMs = MusicPlayerEngine.currentExternalSystemMediaPositionMs()
    while (ext.isPlaying) {
      delay(250L)
      if (!isDraggingExternalSeek) {
        externalLivePositionMs = MusicPlayerEngine.currentExternalSystemMediaPositionMs()
      }
    }
  }

  // Dynamic Album Art Palette for the active track (or active external Android system media player)
  var activePalette by remember(currentTrack?.id, currentTrack?.artworkPrimaryRgb, session.activePalette) {
    mutableStateOf(
      if (session.currentTrack?.id == currentTrack?.id) session.activePalette
      else MusicPlayerEngine.resolveTrackPalette(currentTrack)
    )
  }

  LaunchedEffect(currentTrack?.id, currentTrack?.album, currentTrack?.artist, currentTrack?.artworkPrimaryRgb, isInspection) {
    val track = currentTrack ?: return@LaunchedEffect
    val resolved = if (isInspection || track.isSampleTrack) {
      MusicPlayerEngine.resolveTrackPalette(track)
    } else {
      MusicPlayerEngine.loadTrackPaletteAsync(track, sizePx = 360)
    }
    activePalette = resolved
    session.activePalette = resolved
    MusicPlayerEngine.updateActiveTrackPalette(track, resolved)
  }

  val displayPalette = activeExternalMedia?.palette ?: activePalette

  val animatedDominant by animateColorAsState(
    targetValue = displayPalette.dominantColor,
    animationSpec = tween(durationMillis = 450),
    label = "dominantAlbumColor",
  )
  val animatedSecondary by animateColorAsState(
    targetValue = displayPalette.secondaryColor,
    animationSpec = tween(durationMillis = 450),
    label = "secondaryAlbumColor",
  )
  val animatedAccent by animateColorAsState(
    targetValue = displayPalette.accentColor,
    animationSpec = tween(durationMillis = 450),
    label = "accentAlbumColor",
  )
  val animatedDarkSurface by animateColorAsState(
    targetValue = displayPalette.darkSurfaceColor,
    animationSpec = tween(durationMillis = 450),
    label = "darkSurfaceAlbumColor",
  )
  val animatedDeepBg by animateColorAsState(
    targetValue = displayPalette.deepBackgroundColor,
    animationSpec = tween(durationMillis = 450),
    label = "deepBgAlbumColor",
  )

  val activeInlineColorHex = inlineColorPickerHex
  if (activeInlineColorHex != null) {
    ColorPickerScreen(
      modifier = modifier,
      initialHexColor = activeInlineColorHex,
      onNavigateBack = {
        inlineColorPickerHex = null
      },
    )
    return
  }

  if (crossToolHostState.hasActiveSubScreen) {
    crossToolHostState.RenderSubScreen(
      modifier = modifier,
      defaultDirectory = effectiveInitialDir,
    )
    return
  }

  val musicItemActions = remember(session, context, selectedPlaylistId) {
    MusicItemActionDispatcher(
      onPlayTracks = { tracks ->
        if (tracks.isNotEmpty()) {
          playTrackInContext(tracks.first(), tracks)
        }
      },
      onShuffleTracks = { tracks ->
        if (tracks.isNotEmpty()) {
          playShuffledContext(tracks)
        }
      },
      onPlayMix = { seed ->
        val mix = session.playContextualMix(seed)
        if (mix.tracks.isNotEmpty()) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          val songLabel = if (mix.songCount == 1) "1 song" else "${mix.songCount} songs"
          Toast.makeText(
            context,
            "Playing ${mix.name} • $songLabel • ${mix.totalDurationFormatted}",
            Toast.LENGTH_SHORT,
          ).show()
        } else {
          Toast.makeText(context, "Not enough tracks to build a mix", Toast.LENGTH_SHORT).show()
        }
      },
      onPlayNext = { tracks ->
        if (tracks.isNotEmpty()) {
          session.playNext(tracks)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          val label = if (tracks.size == 1) "\"${tracks.first().title}\"" else "${tracks.size} songs"
          Toast.makeText(context, "Playing $label next", Toast.LENGTH_SHORT).show()
        }
      },
      onAddToQueue = { tracks ->
        if (tracks.isNotEmpty()) {
          session.addToQueue(tracks)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          val label = if (tracks.size == 1) "\"${tracks.first().title}\"" else "${tracks.size} songs"
          Toast.makeText(context, "Added $label to queue", Toast.LENGTH_SHORT).show()
        }
      },
      onAddToPlaylist = { tracks ->
        if (tracks.isNotEmpty()) {
          tracksForAddToPlaylistDialog = tracks
        }
      },
      onRemoveFromPlaylist = selectedPlaylistId
        ?.takeIf { it !in MusicPlayerEngine.BUILT_IN_PLAYLIST_IDS }
        ?.let { playlistId ->
          { track: MusicTrack ->
            if (session.removeTrackFromPlaylist(playlistId, track.id)) {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              Toast.makeText(context, "Removed \"${track.title}\" from playlist", Toast.LENGTH_SHORT).show()
            }
          }
        },
      onGoToArtist = { track ->
        isPlayerExpanded = false
        session.navigateToArtist(track.artist)
        sectionFocusVersion++
      },
      onGoToAlbum = { track ->
        isPlayerExpanded = false
        session.navigateToAlbum("${track.album}|${track.artist}")
        sectionFocusVersion++
      },
      onTrackDetails = { track ->
        trackForDetailsDialog = track
      },
      onEditAudio = { track ->
        val file = session.resolveTrackFile(track, context)
        if (file != null && file.exists()) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          crossToolHostState.fileForAudioEditor = file
        } else {
          Toast.makeText(context, "Audio file unavailable", Toast.LENGTH_SHORT).show()
        }
      },
      onConvertTrack = { track ->
        val file = session.resolveTrackFile(track, context)
        if (file != null && file.exists()) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          crossToolHostState.fileForConverter = file
        } else {
          Toast.makeText(context, "Audio file unavailable", Toast.LENGTH_SHORT).show()
        }
      },
      onArchiveTracks = { tracks ->
        val files = session.resolveCollectionFiles(tracks, context)
        if (files.isNotEmpty()) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          crossToolHostState.filesForArchiveCompression = files
        } else {
          Toast.makeText(context, "No audio files available to compress", Toast.LENGTH_SHORT).show()
        }
      },
      onSaveToNotes = { title, tracks ->
        if (tracks.isNotEmpty()) {
          val content = if (tracks.size == 1) {
            val t = tracks.first()
            buildString {
              appendLine("Title: ${t.title}")
              appendLine("Artist: ${t.artist}")
              appendLine("Album: ${t.album} (${t.year})")
              appendLine("Genre: ${t.genre}")
              appendLine("Duration: ${t.durationFormatted}")
              append("Format: ${t.formatLabel} • ${t.bitrateFormatted}")
            }
          } else {
            tracks.mapIndexed { idx, t ->
              "${idx + 1}. ${t.title} — ${t.artist} (${t.album}, ${t.durationFormatted})"
            }.joinToString("\n")
          }
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          CrossToolActions.saveTextToNotes(
            context = context,
            title = title,
            content = content,
            label = "Music",
          )
        }
      },
      onOpenInFiles = { track ->
        val file = session.resolveTrackFile(track, context)
        if (file != null) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          crossToolHostState.openInFiles(file)
        }
      },
      onOpenWith = { track ->
        val file = session.resolveTrackFile(track, context)
        if (file != null && file.exists()) {
          FileManagerEngine.openFile(context, file, chooseApp = true)
        } else {
          Toast.makeText(context, "Audio file unavailable", Toast.LENGTH_SHORT).show()
        }
      },
      onShareTracks = { tracks ->
        val files = session.resolveCollectionFiles(tracks, context)
        if (files.isNotEmpty()) {
          CrossToolActions.shareMultipleFiles(context, files)
        } else if (tracks.isNotEmpty()) {
          val summary = tracks.joinToString("\n") { "${it.title} — ${it.artist} (${it.album})" }
          CrossToolActions.shareText(context, tracks.first().title, summary)
        }
      },
      onDuplicateTrack = { track ->
        val dup = session.duplicateTrack(track, context)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, "Duplicated \"${dup.title}\"", Toast.LENGTH_SHORT).show()
      },
      onRenameTrack = { track ->
        trackForRenameDialog = track
      },
      onDeleteTrack = { track ->
        trackForDeleteDialog = track
      },
      onRenameArtist = { artist ->
        artistForRenameDialog = artist
      },
      onDeleteArtist = { artist ->
        bulkDeleteTarget = BulkDeleteMusicCollectionTarget(
          kind = BulkDeleteCollectionKind.ARTIST,
          name = artist.name,
          songCount = artist.songCount,
          subtitle = "${artist.name} • ${artist.summaryText}",
        )
      },
      onRenameAlbum = { album ->
        albumForRenameDialog = album
      },
      onDeleteAlbum = { album ->
        bulkDeleteTarget = BulkDeleteMusicCollectionTarget(
          kind = BulkDeleteCollectionKind.ALBUM,
          name = album.name,
          artistScope = album.artist,
          songCount = album.songCount,
          subtitle = "${album.name} • ${album.summaryText}",
        )
      },
      onRenameGenre = { genre ->
        genreForRenameDialog = genre
      },
      onDeleteGenre = { genre ->
        bulkDeleteTarget = BulkDeleteMusicCollectionTarget(
          kind = BulkDeleteCollectionKind.GENRE,
          name = genre.name,
          songCount = genre.songCount,
          subtitle = "${genre.name} • ${genre.summaryText}",
        )
      },
      onRenamePlaylist = { playlist ->
        if (!playlist.isBuiltIn && !playlist.isGeneratedHomeMix && !MusicPlayerEngine.isProtectedPlaylistId(playlist.id)) {
          playlistForRenameDialog = playlist
        }
      },
      onDeletePlaylist = { playlist ->
        if (!playlist.isBuiltIn && !playlist.isGeneratedHomeMix && !MusicPlayerEngine.isProtectedPlaylistId(playlist.id)) {
          playlistForDeleteDialog = playlist
        }
      },
    )
  }

  val detailTrack = trackForDetailsDialog ?: if (showTrackInfoDialog) currentTrack else null
  val canReturnToHome = isMusicFolderGranted &&
    onNavigateBack == null &&
    (selectedCustomFolderPath != null || selectedTab != MusicLibraryTab.HOME)

  BackHandler(
    enabled = detailTrack != null || showAddMusicAppDialog || isPlayerExpanded || showQueueSheet || showSavePlaylistDialog || isSelectionMode || isSearchActive || hasDrillDown || canReturnToHome || onNavigateBack != null
  ) {
    when {
      detailTrack != null -> {
        showTrackInfoDialog = false
        trackForDetailsDialog = null
      }
      showAddMusicAppDialog -> showAddMusicAppDialog = false
      showSavePlaylistDialog -> showSavePlaylistDialog = false
      showQueueSheet -> showQueueSheet = false
      isPlayerExpanded -> {
        isPlayerExpanded = false
        sectionFocusVersion++
      }
      isSelectionMode -> {
        clearSelection()
      }
      isSearchActive -> {
        isSearchActive = false
        searchQuery = ""
        sectionFocusVersion++
      }
      hasDrillDown -> {
        clearSelection()
        clearDrillDown()
      }
      canReturnToHome -> {
        clearSelection()
        updateTab(MusicLibraryTab.HOME)
      }
      onNavigateBack != null -> onNavigateBack()
    }
  }

  val selectionController = remember(isSelectionMode, selectedItemKeys) {
    MusicSelectionController(
      isSelectionMode = isSelectionMode,
      selectedKeys = selectedItemKeys,
      onToggleSelection = ::toggleItemSelection,
      onLongPressSelect = ::enterSelectionWithItem,
    )
  }

  val baseBg = MaterialTheme.colorScheme.background
  val ambientTopColor = lerp(baseBg, animatedDominant, 0.22f)
  val ambientMidColor = lerp(baseBg, animatedSecondary, 0.10f)

  val density = LocalDensity.current
  val playerCoroutineScope = rememberCoroutineScope()
  var musicScreenHeightPx by remember { mutableIntStateOf(0) }
  val fallbackScreenHeightPx = with(density) { 640.dp.toPx() }
  val effectivePlayerDragRangePx = if (musicScreenHeightPx > 120) {
    musicScreenHeightPx.toFloat()
  } else {
    fallbackScreenHeightPx
  }
  val currentPlayerDragRangePx by rememberUpdatedState(effectivePlayerDragRangePx)

  val playerExpandAnimatable = remember { Animatable(if (isPlayerExpanded) 1f else 0f) }
  val playerExpandFraction = playerExpandAnimatable.value.coerceIn(0f, 1f)
  var openQueueRequestToken by rememberSaveable { mutableIntStateOf(0) }

  LaunchedEffect(isPlayerExpanded) {
    playerExpandAnimatable.animateTo(
      targetValue = if (isPlayerExpanded) 1f else 0f,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
      ),
    )
  }

  fun openLibraryQueueInPlayer() {
    if (currentTrack != null || activeExternalMedia != null) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      openQueueRequestToken++
      showQueueSheet = false
      isPlayerExpanded = true
    } else {
      showQueueSheet = false
    }
  }

  // Route any external/library showQueueSheet request directly into Now Playing's pull-up queue panel
  LaunchedEffect(showQueueSheet, currentTrack, activeExternalMedia) {
    if (showQueueSheet && !isPlayerExpanded) {
      openLibraryQueueInPlayer()
    } else if (showQueueSheet && isPlayerExpanded) {
      openQueueRequestToken++
      showQueueSheet = false
    }
  }

  CompositionLocalProvider(
    LocalMusicItemActions provides musicItemActions,
    LocalMusicSelectionController provides selectionController,
  ) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .onSizeChanged { musicScreenHeightPx = it.height }
      .toolboxScreenBackground(
        Brush.verticalGradient(
          colors = listOf(ambientTopColor, ambientMidColor, baseBg),
        )
      )
      .testTag("music_player_screen")
      .semantics {
        contentDescription = "Music Player background ${activePalette.dominantHex}"
      },
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
    ) {
      // 1. Top Tool Header Bar
      val activeArtist = selectedArtistName?.let { name ->
        baseArtists.find { it.name.equals(name, ignoreCase = true) }?.let { artist ->
          if (searchQuery.isBlank()) {
            artist
          } else {
            artist.copy(
              albums = MusicPlayerEngine.filterAlbums(artist.albums, searchQuery, trackLyricsMap),
              tracks = MusicPlayerEngine.filterTracks(artist.tracks, searchQuery, trackLyricsMap),
            )
          }
        }
      }
      val activeAlbum = selectedAlbumKey?.let { key ->
        baseAlbums.find { MusicPlayerEngine.matchesAlbumKey(it, key) }?.let { album ->
          if (searchQuery.isBlank()) {
            album
          } else {
            album.copy(
              tracks = MusicPlayerEngine.filterTracks(album.tracks, searchQuery, trackLyricsMap),
            )
          }
        }
      }
      val activeGenre = selectedGenreName?.let { name ->
        baseGenres.find { it.name.trim().equals(name.trim(), ignoreCase = true) }?.let { genre ->
          if (searchQuery.isBlank()) {
            genre
          } else {
            genre.copy(
              tracks = MusicPlayerEngine.filterTracks(genre.tracks, searchQuery, trackLyricsMap),
            )
          }
        }
      }
      val activePlaylist = selectedPlaylistId?.let { id ->
        (basePlaylists + baseHomePlaylists).find { it.id == id }?.let { playlist ->
          if (searchQuery.isBlank()) {
            playlist
          } else {
            playlist.copy(
              tracks = MusicPlayerEngine.filterTracks(playlist.tracks, searchQuery, trackLyricsMap),
            )
          }
        }
      }

      val headerTitle = when {
        activeAlbum != null -> activeAlbum.name
        activeArtist != null -> activeArtist.name
        activeGenre != null -> activeGenre.name
        activePlaylist != null -> activePlaylist.name
        selectedCustomFolder != null -> selectedCustomFolder.pillLabel
        else -> "Music"
      }
      val headerSubtext = when {
        activeAlbum != null -> {
          val songWord = if (activeAlbum.songCount == 1) "song" else "songs"
          "${activeAlbum.artist} • ${activeAlbum.songCount} $songWord • ${activeAlbum.totalDurationFormatted}"
        }
        activeArtist != null -> {
          val albumWord = if (activeArtist.albumCount == 1) "album" else "albums"
          val songWord = if (activeArtist.songCount == 1) "song" else "songs"
          "${activeArtist.albumCount} $albumWord • ${activeArtist.songCount} $songWord"
        }
        activeGenre != null -> {
          val songWord = if (activeGenre.songCount == 1) "song" else "songs"
          val artistWord = if (activeGenre.artistCount == 1) "artist" else "artists"
          "${activeGenre.songCount} $songWord • ${activeGenre.artistCount} $artistWord"
        }
        activePlaylist != null -> activePlaylist.summaryText
        selectedCustomFolder != null -> {
          val songWord = if (customFolderTracks.size == 1) "song" else "songs"
          "${selectedCustomFolder.folderPath} • ${customFolderTracks.size} $songWord"
        }
        !isMusicFolderGranted -> "Storage access locked • Grant access to /Music"
        else -> {
          val artistWord = if (baseArtists.size == 1) "artist" else "artists"
          val albumWord = if (baseAlbums.size == 1) "album" else "albums"
          val songWord = if (allTracks.size == 1) "song" else "songs"
          "${baseArtists.size} $artistWord • ${baseAlbums.size} $albumWord • ${allTracks.size} $songWord"
        }
      }
      val searchPlaceholder = when {
        activeAlbum != null -> "Search in ${activeAlbum.name}..."
        activeArtist != null -> "Search in ${activeArtist.name}..."
        activeGenre != null -> "Search in ${activeGenre.name}..."
        activePlaylist != null -> "Search in ${activePlaylist.name}..."
        selectedCustomFolder != null -> "Search in ${selectedCustomFolder.pillLabel}..."
        else -> "Search ${selectedTab.displayName.lowercase()}..."
      }

      val currentSelectableKeys: List<String> = remember(
        isSelectionMode,
        activeAlbum,
        activeArtist,
        activeGenre,
        activePlaylist,
        selectedCustomFolder,
        customFolderTracks,
        selectedTab,
        allHomePlaylists,
        allArtists,
        allAlbums,
        sortedTracks,
        allGenres,
        allPlaylists,
      ) {
        if (!isSelectionMode) {
          emptyList()
        } else {
          when {
            activeAlbum != null -> activeAlbum.tracks.map { "song:${it.id}" }
            activeArtist != null -> activeArtist.tracks.map { "song:${it.id}" }
            activeGenre != null -> activeGenre.tracks.map { "song:${it.id}" }
            activePlaylist != null -> activePlaylist.tracks.map { "song:${it.id}" }
            selectedCustomFolder != null -> customFolderTracks.map { "song:${it.id}" }
            else -> when (selectedTab) {
              MusicLibraryTab.HOME -> allHomePlaylists.map { "playlist:${it.id}" }
              MusicLibraryTab.ARTISTS -> allArtists.map { "artist:${it.name}" }
              MusicLibraryTab.ALBUMS -> allAlbums.map { "album:${it.name}|${it.artist}" }
              MusicLibraryTab.SONGS -> sortedTracks.map { "song:${it.id}" }
              MusicLibraryTab.GENRES -> allGenres.map { "genre:${it.name}" }
              MusicLibraryTab.PLAYLISTS -> allPlaylists.map { "playlist:${it.id}" }
            }
          }
        }
      }

      val selectedTracks: List<MusicTrack> = remember(
        selectedItemKeys,
        allTracks,
        baseArtists,
        baseAlbums,
        baseGenres,
        basePlaylists,
        baseHomePlaylists,
      ) {
        if (selectedItemKeys.isEmpty()) {
          emptyList()
        } else {
          val trackById = allTracks.associateBy { it.id }
          val combinedPlaylists = basePlaylists + baseHomePlaylists
          val collected = LinkedHashMap<String, MusicTrack>()
          for (key in selectedItemKeys) {
            when {
              key.startsWith("song:") -> {
                val id = key.removePrefix("song:")
                trackById[id]?.let { collected[it.id] = it }
              }
              key.startsWith("artist:") -> {
                val name = key.removePrefix("artist:")
                baseArtists.find { it.name.equals(name, ignoreCase = true) }?.tracks?.forEach {
                  collected[it.id] = it
                }
              }
              key.startsWith("album:") -> {
                val albumKey = key.removePrefix("album:")
                baseAlbums.find { MusicPlayerEngine.matchesAlbumKey(it, albumKey) }?.tracks?.forEach {
                  collected[it.id] = it
                }
              }
              key.startsWith("genre:") -> {
                val name = key.removePrefix("genre:")
                baseGenres.find { it.name.equals(name, ignoreCase = true) }?.tracks?.forEach {
                  collected[it.id] = it
                }
              }
              key.startsWith("playlist:") -> {
                val id = key.removePrefix("playlist:")
                combinedPlaylists.find { it.id == id }?.tracks?.forEach {
                  collected[it.id] = it
                }
              }
            }
          }
          collected.values.toList()
        }
      }

      val selectedDeletablePlaylistIds: List<String> = remember(selectedItemKeys) {
        selectedItemKeys.mapNotNull { key ->
          if (key.startsWith("playlist:")) {
            val id = key.removePrefix("playlist:")
            id.takeUnless { MusicPlayerEngine.isProtectedPlaylistId(it) }
          } else {
            null
          }
        }
      }

      val hasDeletableTrackOrCollectionSelection = remember(selectedItemKeys) {
        selectedItemKeys.any {
          it.startsWith("song:") || it.startsWith("artist:") || it.startsWith("album:") || it.startsWith("genre:")
        }
      }
      val canDeleteSelection = (hasDeletableTrackOrCollectionSelection && selectedTracks.isNotEmpty()) ||
        selectedDeletablePlaylistIds.isNotEmpty()

      MusicPlayerTopBar(
        title = headerTitle,
        subtext = headerSubtext,
        searchPlaceholder = searchPlaceholder,
        hasDrillDown = hasDrillDown,
        isSearchActive = isSearchActive,
        searchQuery = searchQuery,
        viewMode = viewMode,
        cardsPerRow = cardsPerRow,
        accentTint = animatedDominant,
        isSelectionMode = isSelectionMode,
        selectedCount = selectedItemKeys.size,
        totalSelectableCount = currentSelectableKeys.size,
        canDeleteSelection = canDeleteSelection,
        onToggleSelectAll = {
          if (currentSelectableKeys.isNotEmpty()) {
            selectedItemKeys = if (selectedItemKeys.size >= currentSelectableKeys.size &&
              currentSelectableKeys.all { it in selectedItemKeys }
            ) {
              emptySet()
            } else {
              currentSelectableKeys.toSet()
            }
          }
        },
        onCloseSelection = { clearSelection() },
        onBulkPlay = {
          if (selectedTracks.isNotEmpty()) {
            playTrackInContext(selectedTracks.first(), selectedTracks)
            clearSelection()
          }
        },
        onBulkPlayNext = {
          if (selectedTracks.isNotEmpty()) {
            musicItemActions.onPlayNext(selectedTracks)
            clearSelection()
          }
        },
        onBulkAddToQueue = {
          if (selectedTracks.isNotEmpty()) {
            musicItemActions.onAddToQueue(selectedTracks)
            clearSelection()
          }
        },
        onBulkAddToPlaylist = {
          if (selectedTracks.isNotEmpty()) {
            tracksForAddToPlaylistDialog = selectedTracks
            clearSelection()
          }
        },
        onBulkShare = {
          if (selectedTracks.isNotEmpty()) {
            musicItemActions.onShareTracks(selectedTracks)
            clearSelection()
          }
        },
        onBulkDelete = {
          if (!canDeleteSelection) return@MusicPlayerTopBar
          val singleKey = selectedItemKeys.singleOrNull()
          when {
            singleKey != null && singleKey.startsWith("artist:") -> {
              val name = singleKey.removePrefix("artist:")
              val artist = baseArtists.find { it.name.equals(name, ignoreCase = true) }
              if (artist != null) {
                clearSelection()
                musicItemActions.onDeleteArtist(artist)
              }
            }
            singleKey != null && singleKey.startsWith("album:") -> {
              val albumKey = singleKey.removePrefix("album:")
              val album = baseAlbums.find { MusicPlayerEngine.matchesAlbumKey(it, albumKey) }
              if (album != null) {
                clearSelection()
                musicItemActions.onDeleteAlbum(album)
              }
            }
            singleKey != null && singleKey.startsWith("genre:") -> {
              val name = singleKey.removePrefix("genre:")
              val genre = baseGenres.find { it.name.equals(name, ignoreCase = true) }
              if (genre != null) {
                clearSelection()
                musicItemActions.onDeleteGenre(genre)
              }
            }
            else -> {
              showMultiSelectDeleteDialog = true
            }
          }
        },
        onBackClick = {
          clearSelection()
          clearDrillDown()
        },
        onNavigateBack = onNavigateBack,
        onSearchToggle = {
          isSearchActive = !isSearchActive
          if (!isSearchActive) searchQuery = ""
        },
        onCloseSearch = {
          isSearchActive = false
          searchQuery = ""
        },
        onSearchQueryChange = { searchQuery = it },
        onToggleViewMode = {
          if (viewMode == MusicViewMode.LIST) {
            updateViewMode(MusicViewMode.CARD)
            updateCardsPerRow(MIN_MUSIC_CARDS_PER_ROW)
          } else if (cardsPerRow < MAX_MUSIC_CARDS_PER_ROW) {
            updateCardsPerRow(cardsPerRow + 1)
          } else {
            updateViewMode(MusicViewMode.LIST)
          }
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        onSelectViewMode = { mode ->
          updateViewMode(mode)
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onCardsPerRowChange = { cols ->
          updateCardsPerRow(cols)
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
      )

      val availableGroupOptions = if (hasDrillDown) emptyList() else session.availableGroupOptions

      // 2. Category Tabs (Home, Playlists, Songs, Albums, Artists, Genres + custom folders; reorderable on press and hold) + Pinned Floating [Add Folder] & [Sort/Group] Buttons
      MusicCategoryAndViewBar(
        tabs = tabOrder,
        selectedTab = selectedTab,
        isMusicFolderGranted = isMusicFolderGranted,
        pendingPermissionFolderPath = pendingPermissionFolderPath,
        customFolders = customFolders,
        selectedCustomFolderPath = selectedCustomFolderPath,
        viewMode = viewMode,
        cardsPerRow = cardsPerRow,
        sortOrder = sortOrder,
        groupOption = groupOption,
        availableGroupOptions = availableGroupOptions,
        showSortMenu = showSortMenu,
        isSortSavedForCurrentScope = isSortSavedForCurrentScope,
        sortSaveLabel = currentSortSaveLabel,
        onSelectTab = { tab ->
          if (!isMusicFolderGranted) {
            session.requestMusicFolderPermissionPrompt()
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          } else {
            clearSelection()
            clearDrillDown()
            updateTab(tab)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
        },
        onRequestMusicFolderPermission = {
          session.requestMusicFolderPermissionPrompt()
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onSelectCustomFolder = { folder ->
          if (!isMusicFolderGranted) {
            session.requestMusicFolderPermissionPrompt()
          } else {
            clearSelection()
            clearDrillDown()
            session.selectCustomFolder(folder)
            sectionFocusVersion++
          }
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onRemoveCustomFolder = { folder ->
          clearSelection()
          session.removeCustomFolder(folder)
          sectionFocusVersion++
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        onAddCustomFolder = {
          requestAddCustomFolder()
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onMoveTab = { fromIdx, toIdx ->
          moveSectionTab(fromIdx, toIdx)
        },
        onCardsPerRowChange = { updateCardsPerRow(it) },
        onOpenSortMenu = { showSortMenu = true },
        onDismissSortMenu = { showSortMenu = false },
        onSelectSortOrder = { order ->
          updateSortOrder(order)
          showSortMenu = false
        },
        onSelectGroupOption = { option ->
          updateGroupOption(option)
          showSortMenu = false
        },
        onToggleSaveSortForCurrentScope = {
          toggleSaveSortForCurrentScope()
        },
      )

      val musicPillIndices = remember(tabOrder, customFolders) {
        (0 until (tabOrder.size + customFolders.size)).toList()
      }
      val activeMusicPillIndex = remember(tabOrder, selectedTab, customFolders, selectedCustomFolderPath) {
        val customIdx = if (selectedCustomFolderPath != null) {
          customFolders.indexOfFirst { it.folderPath.equals(selectedCustomFolderPath, ignoreCase = true) }
        } else {
          -1
        }
        if (customIdx >= 0) tabOrder.size + customIdx else tabOrder.indexOf(selectedTab)
      }

      val triggerLibraryRescan: () -> Unit = {
        session.rescanLibrary()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      }

      // 3. Main Content Area (Scoped Storage Locked/Permission View, Drill-down, or Horizontally Paginated Library Tabs & Custom Folders)
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .pinchToChangeColumns(
            enabled = isMusicFolderGranted,
            isListView = viewMode == MusicViewMode.LIST,
            columnsPerRow = cardsPerRow,
            minColumns = MIN_MUSIC_CARDS_PER_ROW,
            maxColumns = MAX_MUSIC_CARDS_PER_ROW,
            onColumnsChange = { cols ->
              if (viewMode == MusicViewMode.LIST) {
                updateViewMode(MusicViewMode.CARD)
              }
              updateCardsPerRow(cols)
            },
            onSelectListView = {
              if (viewMode != MusicViewMode.LIST) {
                updateViewMode(MusicViewMode.LIST)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            },
          ),
      ) {
        when {
          !isMusicFolderGranted -> {
            if (pendingPermissionFolderPath != null) {
              MusicFolderPermissionRequestView(
                folder = MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER,
                onAllowAccess = {
                  requestSystemFolderAccess(MusicPlayerEngine.DEFAULT_MUSIC_SCOPED_FOLDER)
                },
              )
            } else {
              MusicLockedStorageStateView()
            }
          }

          activeAlbum != null -> {
            MusicLibraryRescanPullToRefreshBox(
              isRefreshing = session.isRescanningLibrary,
              onRescan = triggerLibraryRescan,
              testTag = "album_detail_pull_to_refresh",
            ) {
              AlbumDetailContent(
                album = activeAlbum,
                viewMode = viewMode,
                cardsPerRow = cardsPerRow,
                currentTrackId = currentTrack?.id,
                isPlaying = isPlaying,
                favoriteIds = favoriteIds,
                isAlbumFavorite = MusicPlayerEngine.isAlbumFavorite(activeAlbum, favoriteAlbums),
                sectionFocusVersion = sectionFocusVersion,
                onPlayAlbum = { shuffle ->
                  if (activeAlbum.tracks.isNotEmpty()) {
                    if (shuffle) {
                      playShuffledContext(activeAlbum.tracks)
                    } else {
                      playTrackInContext(activeAlbum.tracks.first(), activeAlbum.tracks)
                    }
                  }
                },
                onSelectTrack = { track ->
                  playTrackInContext(track, activeAlbum.tracks)
                },
                onToggleFavorite = { toggleFavorite(it.id) },
                onToggleFavoriteAlbum = { toggleFavoriteAlbum(activeAlbum) },
              )
            }
          }

          activeArtist != null -> {
            MusicLibraryRescanPullToRefreshBox(
              isRefreshing = session.isRescanningLibrary,
              onRescan = triggerLibraryRescan,
              testTag = "artist_detail_pull_to_refresh",
            ) {
              ArtistDetailContent(
                artist = activeArtist,
                viewMode = viewMode,
                cardsPerRow = cardsPerRow,
                currentTrack = currentTrack,
                currentTrackId = currentTrack?.id,
                isPlaying = isPlaying,
                favoriteIds = favoriteIds,
                isArtistFavorite = MusicPlayerEngine.isArtistFavorite(activeArtist, favoriteArtists),
                sectionFocusVersion = sectionFocusVersion,
                onPlayArtist = { shuffle ->
                  if (activeArtist.tracks.isNotEmpty()) {
                    if (shuffle) {
                      playShuffledContext(activeArtist.tracks)
                    } else {
                      playTrackInContext(activeArtist.tracks.first(), activeArtist.tracks)
                    }
                  }
                },
                onOpenAlbum = { album ->
                  selectedAlbumKey = "${album.name}|${album.artist}"
                  sectionFocusVersion++
                },
                onSelectTrack = { track ->
                  playTrackInContext(track, activeArtist.tracks)
                },
                onToggleFavorite = { toggleFavorite(it.id) },
                onToggleFavoriteArtist = { toggleFavoriteArtist(activeArtist.name) },
              )
            }
          }

          activeGenre != null -> {
            MusicLibraryRescanPullToRefreshBox(
              isRefreshing = session.isRescanningLibrary,
              onRescan = triggerLibraryRescan,
              testTag = "genre_detail_pull_to_refresh",
            ) {
              GenreDetailContent(
                genre = activeGenre,
                viewMode = viewMode,
                cardsPerRow = cardsPerRow,
                currentTrackId = currentTrack?.id,
                isPlaying = isPlaying,
                favoriteIds = favoriteIds,
                isGenreFavorite = MusicPlayerEngine.isGenreFavorite(activeGenre, favoriteGenres),
                sectionFocusVersion = sectionFocusVersion,
                onPlayGenre = { shuffle ->
                  if (activeGenre.tracks.isNotEmpty()) {
                    if (shuffle) {
                      playShuffledContext(activeGenre.tracks)
                    } else {
                      playTrackInContext(activeGenre.tracks.first(), activeGenre.tracks)
                    }
                  }
                },
                onSelectTrack = { track ->
                  playTrackInContext(track, activeGenre.tracks)
                },
                onToggleFavorite = { toggleFavorite(it.id) },
                onToggleFavoriteGenre = { toggleFavoriteGenre(activeGenre.name) },
              )
            }
          }

          activePlaylist != null -> {
            MusicLibraryRescanPullToRefreshBox(
              isRefreshing = session.isRescanningLibrary,
              onRescan = triggerLibraryRescan,
              testTag = "playlist_detail_pull_to_refresh",
            ) {
              PlaylistDetailContent(
                playlist = activePlaylist,
                viewMode = viewMode,
                cardsPerRow = cardsPerRow,
                currentTrackId = currentTrack?.id,
                isPlaying = isPlaying,
                favoriteIds = favoriteIds,
                playStats = viewPlayStats,
                sectionFocusVersion = sectionFocusVersion,
                onPlayPlaylist = { shuffle ->
                  if (activePlaylist.tracks.isNotEmpty()) {
                    if (shuffle) {
                      playShuffledContext(activePlaylist.tracks)
                    } else {
                      playTrackInContext(activePlaylist.tracks.first(), activePlaylist.tracks)
                    }
                  }
                },
                onDeletePlaylist = {
                  if (!activePlaylist.isBuiltIn && !activePlaylist.isGeneratedHomeMix && !MusicPlayerEngine.isProtectedPlaylistId(activePlaylist.id)) {
                    playlistForDeleteDialog = activePlaylist
                  }
                },
                onSelectTrack = { track ->
                  playTrackInContext(track, activePlaylist.tracks)
                },
                onToggleFavorite = { toggleFavorite(it.id) },
              )
            }
          }

          else -> {
            ToolboxPillHorizontalPager(
              items = musicPillIndices,
              selectedItem = activeMusicPillIndex,
              enabled = !isSelectionMode,
              key = { _, idx ->
                if (idx in tabOrder.indices) {
                  "tab_${tabOrder[idx].name}"
                } else {
                  val folder = customFolders.getOrNull(idx - tabOrder.size)
                  "folder_${folder?.folderPath ?: idx}"
                }
              },
              onSelectItem = { targetIdx ->
                clearSelection()
                clearDrillDown()
                if (targetIdx in tabOrder.indices) {
                  updateTab(tabOrder[targetIdx])
                } else {
                  val folder = customFolders.getOrNull(targetIdx - tabOrder.size)
                  if (folder != null) {
                    session.selectCustomFolder(folder)
                    sectionFocusVersion++
                  }
                }
              },
              modifier = Modifier.fillMaxSize(),
            ) { pagePillIndex ->
              if (pagePillIndex !in tabOrder.indices) {
                val pageFolder = customFolders.getOrNull(pagePillIndex - tabOrder.size)
                val pageFolderTracks = remember(pageFolder, sortedLibraryTracks, songsSearchQuery, showFavoriteSongsOnly, activeFavoriteSongIdsForFilter, trackLyricsMap) {
                  if (pageFolder == null) {
                    emptyList()
                  } else if (pageFolder.folderPath.equals(selectedCustomFolderPath, ignoreCase = true)) {
                    customFolderTracks
                  } else {
                    val inFolder = sortedLibraryTracks.filter { track ->
                      MusicPlayerEngine.isTrackInFolder(track, pageFolder)
                    }
                    val base = if (showFavoriteSongsOnly) {
                      inFolder.filter { it.id in activeFavoriteSongIdsForFilter }
                    } else {
                      inFolder
                    }
                    MusicPlayerEngine.filterTracks(base, songsSearchQuery, trackLyricsMap)
                  }
                }
                val groupedCustomTracks = remember(pageFolderTracks, groupOption) {
                  MusicPlayerEngine.groupTracks(pageFolderTracks, groupOption).flatMap { it.tracks }
                }
                MusicLibraryRescanPullToRefreshBox(
                  isRefreshing = session.isRescanningLibrary,
                  onRescan = triggerLibraryRescan,
                  testTag = "folder_pull_to_refresh",
                ) {
                  SongsTabContent(
                    tracks = pageFolderTracks,
                    groupOption = groupOption,
                    viewMode = viewMode,
                    cardsPerRow = cardsPerRow,
                    currentTrackId = currentTrack?.id,
                    isPlaying = isPlaying,
                    favoriteIds = favoriteIds,
                    showFavoritesOnly = showFavoriteSongsOnly,
                    sectionFocusVersion = sectionFocusVersion,
                    onToggleFavoritesOnly = {
                      showFavoriteSongsOnly = !showFavoriteSongsOnly
                      sectionFocusVersion++
                    },
                    onPlayAll = {
                      if (groupedCustomTracks.isNotEmpty()) {
                        playTrackInContext(groupedCustomTracks.first(), groupedCustomTracks)
                      }
                    },
                    onShuffleAll = {
                      if (groupedCustomTracks.isNotEmpty()) {
                        playShuffledContext(groupedCustomTracks)
                      }
                    },
                    onSelectTrack = { track ->
                      playTrackInContext(track, groupedCustomTracks)
                    },
                    onToggleFavorite = { toggleFavorite(it.id) },
                  )
                }
              } else {
                when (tabOrder[pagePillIndex]) {
              MusicLibraryTab.HOME -> {
                HomeTabContent(
                  playlists = allHomePlaylists,
                  pinnedPlaylistIds = pinnedPlaylistIds,
                  viewMode = viewMode,
                  cardsPerRow = cardsPerRow,
                  currentTrackId = currentTrack?.id,
                  isPlaying = isPlaying,
                  refreshGeneration = homeRefreshGeneration,
                  onRefresh = {
                    session.refreshHomePlaylistsAsync()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  },
                  onPlayAll = {
                    val tracks = if (selectedTab == MusicLibraryTab.HOME && sortOrder == MusicSortOrder.RANDOM && allTracks.isNotEmpty()) {
                      allTracks
                    } else {
                      sortedTracks.ifEmpty {
                        allHomePlaylists.flatMap { it.tracks }.distinctBy { it.id }
                      }
                    }
                    if (tracks.isNotEmpty()) {
                      playTrackInContext(tracks.first(), tracks)
                    }
                  },
                  onShuffleAll = {
                    val nonEmpty = allHomePlaylists.filter { it.tracks.isNotEmpty() }
                    if (nonEmpty.isNotEmpty()) {
                      val randomPlaylist = nonEmpty.random()
                      playShuffledContext(randomPlaylist.tracks)
                    } else if (sortedTracks.isNotEmpty()) {
                      playShuffledContext(sortedTracks)
                    }
                  },
                  onSelectPlaylist = { playlist ->
                    selectedPlaylistId = playlist.id
                    sectionFocusVersion++
                  },
                  onPlayPlaylist = { playlist ->
                    if (playlist.tracks.isNotEmpty()) {
                      playTrackInContext(playlist.tracks.first(), playlist.tracks)
                    }
                  },
                  onTogglePinPlaylist = { playlist ->
                    session.togglePinPlaylist(playlist.id)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  },
                  onDeletePlaylist = { playlist ->
                    if (!playlist.isBuiltIn && !playlist.isGeneratedHomeMix && !MusicPlayerEngine.isProtectedPlaylistId(playlist.id)) {
                      playlistForDeleteDialog = playlist
                    }
                  },
                )
              }

              MusicLibraryTab.ARTISTS -> {
                MusicLibraryRescanPullToRefreshBox(
                  isRefreshing = session.isRescanningLibrary,
                  onRescan = triggerLibraryRescan,
                  testTag = "artists_pull_to_refresh",
                ) {
                  ArtistsTabContent(
                    artists = allArtists,
                    viewMode = viewMode,
                    cardsPerRow = cardsPerRow,
                    currentTrack = currentTrack,
                    currentArtistName = currentTrack?.artist,
                    isPlaying = isPlaying,
                    favoriteArtists = favoriteArtists,
                    showFavoritesOnly = showFavoriteArtistsOnly,
                    sectionFocusVersion = sectionFocusVersion,
                    onToggleFavoritesOnly = {
                      showFavoriteArtistsOnly = !showFavoriteArtistsOnly
                      sectionFocusVersion++
                    },
                    onPlayAll = {
                      val tracks = allArtists.flatMap { it.tracks }.ifEmpty {
                        if (showFavoriteArtistsOnly) emptyList() else sortedTracks
                      }
                      if (tracks.isNotEmpty()) {
                        playTrackInContext(tracks.first(), tracks)
                      }
                    },
                    onShuffleAll = {
                      if (allArtists.isNotEmpty()) {
                        val candidates = if (allArtists.size > 1 && currentTrack != null) {
                          allArtists.filter { !it.name.equals(currentTrack.artist, ignoreCase = true) }.ifEmpty { allArtists }
                        } else {
                          allArtists
                        }
                        val randomArtist = candidates.random()
                        if (randomArtist.tracks.isNotEmpty()) {
                          playTrackInContext(randomArtist.tracks.first(), randomArtist.tracks)
                        }
                      }
                    },
                    onSelectArtist = { artist ->
                      selectedArtistName = artist.name
                      sectionFocusVersion++
                    },
                    onPlayArtist = { artist ->
                      if (artist.tracks.isNotEmpty()) {
                        playTrackInContext(artist.tracks.first(), artist.tracks)
                      }
                    },
                    onToggleFavoriteArtist = { artist ->
                      toggleFavoriteArtist(artist.name)
                    },
                  )
                }
              }

              MusicLibraryTab.ALBUMS -> {
                val groupedAlbumsList = remember(allAlbums, groupOption) {
                  MusicPlayerEngine.groupAlbums(allAlbums, groupOption).flatMap { it.albums }
                }
                MusicLibraryRescanPullToRefreshBox(
                  isRefreshing = session.isRescanningLibrary,
                  onRescan = triggerLibraryRescan,
                  testTag = "albums_pull_to_refresh",
                ) {
                  AlbumsTabContent(
                    albums = allAlbums,
                    groupOption = groupOption,
                    viewMode = viewMode,
                    cardsPerRow = cardsPerRow,
                    currentTrack = currentTrack,
                    currentAlbumName = currentTrack?.album,
                    isPlaying = isPlaying,
                    favoriteAlbums = favoriteAlbums,
                    showFavoritesOnly = showFavoriteAlbumsOnly,
                    sectionFocusVersion = sectionFocusVersion,
                    onToggleFavoritesOnly = {
                      showFavoriteAlbumsOnly = !showFavoriteAlbumsOnly
                      sectionFocusVersion++
                    },
                    onPlayAll = {
                      val tracks = groupedAlbumsList.flatMap { it.tracks }.ifEmpty {
                        if (showFavoriteAlbumsOnly) emptyList() else sortedTracks
                      }
                      if (tracks.isNotEmpty()) {
                        playTrackInContext(tracks.first(), tracks)
                      }
                    },
                    onShuffleAll = {
                      if (groupedAlbumsList.isNotEmpty()) {
                        val candidates = if (groupedAlbumsList.size > 1 && currentTrack != null) {
                          groupedAlbumsList.filter { !it.name.equals(currentTrack.album, ignoreCase = true) }.ifEmpty { groupedAlbumsList }
                        } else {
                          groupedAlbumsList
                        }
                        val randomAlbum = candidates.random()
                        if (randomAlbum.tracks.isNotEmpty()) {
                          playTrackInContext(randomAlbum.tracks.first(), randomAlbum.tracks)
                        }
                      }
                    },
                    onSelectAlbum = { album ->
                      selectedAlbumKey = "${album.name}|${album.artist}"
                      sectionFocusVersion++
                    },
                    onPlayAlbum = { album ->
                      if (album.tracks.isNotEmpty()) {
                        playTrackInContext(album.tracks.first(), album.tracks)
                      }
                    },
                    onToggleFavoriteAlbum = { album ->
                      toggleFavoriteAlbum(album)
                    },
                  )
                }
              }

              MusicLibraryTab.SONGS -> {
                val groupedSongsTracks = remember(sortedTracks, groupOption) {
                  MusicPlayerEngine.groupTracks(sortedTracks, groupOption).flatMap { it.tracks }
                }
                MusicLibraryRescanPullToRefreshBox(
                  isRefreshing = session.isRescanningLibrary,
                  onRescan = triggerLibraryRescan,
                  testTag = "songs_pull_to_refresh",
                ) {
                  SongsTabContent(
                    tracks = sortedTracks,
                    groupOption = groupOption,
                    viewMode = viewMode,
                    cardsPerRow = cardsPerRow,
                    currentTrackId = currentTrack?.id,
                    isPlaying = isPlaying,
                    favoriteIds = favoriteIds,
                    showFavoritesOnly = showFavoriteSongsOnly,
                    sectionFocusVersion = sectionFocusVersion,
                    onToggleFavoritesOnly = {
                      showFavoriteSongsOnly = !showFavoriteSongsOnly
                      sectionFocusVersion++
                    },
                    onPlayAll = {
                      if (groupedSongsTracks.isNotEmpty()) {
                        playTrackInContext(groupedSongsTracks.first(), groupedSongsTracks)
                      }
                    },
                    onShuffleAll = {
                      if (groupedSongsTracks.isNotEmpty()) {
                        playShuffledContext(groupedSongsTracks)
                      }
                    },
                    onSelectTrack = { track ->
                      playTrackInContext(track, groupedSongsTracks)
                    },
                    onToggleFavorite = { toggleFavorite(it.id) },
                  )
                }
              }

              MusicLibraryTab.GENRES -> {
                MusicLibraryRescanPullToRefreshBox(
                  isRefreshing = session.isRescanningLibrary,
                  onRescan = triggerLibraryRescan,
                  testTag = "genres_pull_to_refresh",
                ) {
                  GenresTabContent(
                    genres = allGenres,
                    viewMode = viewMode,
                    cardsPerRow = cardsPerRow,
                    currentTrack = currentTrack,
                    currentGenreName = currentTrack?.genre,
                    isPlaying = isPlaying,
                    favoriteGenres = favoriteGenres,
                    showFavoritesOnly = showFavoriteGenresOnly,
                    sectionFocusVersion = sectionFocusVersion,
                    onToggleFavoritesOnly = {
                      showFavoriteGenresOnly = !showFavoriteGenresOnly
                      sectionFocusVersion++
                    },
                    onPlayAll = {
                      val tracks = allGenres.flatMap { it.tracks }.ifEmpty {
                        if (showFavoriteGenresOnly) emptyList() else sortedTracks
                      }
                      if (tracks.isNotEmpty()) {
                        playTrackInContext(tracks.first(), tracks)
                      }
                    },
                    onShuffleAll = {
                      if (allGenres.isNotEmpty()) {
                        val candidates = if (allGenres.size > 1 && currentTrack != null) {
                          allGenres.filter { !it.name.equals(currentTrack.genre, ignoreCase = true) }.ifEmpty { allGenres }
                        } else {
                          allGenres
                        }
                        val randomGenre = candidates.random()
                        if (randomGenre.tracks.isNotEmpty()) {
                          playTrackInContext(randomGenre.tracks.first(), randomGenre.tracks)
                        }
                      }
                    },
                    onSelectGenre = { genre ->
                      selectedGenreName = genre.name
                      sectionFocusVersion++
                    },
                    onPlayGenre = { genre ->
                      if (genre.tracks.isNotEmpty()) {
                        playTrackInContext(genre.tracks.first(), genre.tracks)
                      }
                    },
                    onToggleFavoriteGenre = { genre ->
                      toggleFavoriteGenre(genre.name)
                    },
                  )
                }
              }

              MusicLibraryTab.PLAYLISTS -> {
                MusicLibraryRescanPullToRefreshBox(
                  isRefreshing = session.isRescanningLibrary,
                  onRescan = triggerLibraryRescan,
                  testTag = "playlists_pull_to_refresh",
                ) {
                  PlaylistsTabContent(
                    playlists = allPlaylists,
                    pinnedPlaylistIds = pinnedPlaylistIds,
                    viewMode = viewMode,
                    cardsPerRow = cardsPerRow,
                    currentTrackId = currentTrack?.id,
                    isPlaying = isPlaying,
                    sectionFocusVersion = sectionFocusVersion,
                    onPlayAll = {
                      val tracks = allPlaylists.flatMap { it.tracks }.distinctBy { it.id }.ifEmpty { sortedTracks }
                      if (tracks.isNotEmpty()) {
                        playTrackInContext(tracks.first(), tracks)
                      }
                    },
                    onShuffleAll = {
                      if (allPlaylists.isNotEmpty()) {
                        val randomPlaylist = allPlaylists.random()
                        if (randomPlaylist.tracks.isNotEmpty()) {
                          playTrackInContext(randomPlaylist.tracks.first(), randomPlaylist.tracks)
                        }
                      }
                    },
                    onSaveQueueAsPlaylist = {
                      showSavePlaylistDialog = true
                    },
                    onSelectPlaylist = { playlist ->
                      selectedPlaylistId = playlist.id
                      sectionFocusVersion++
                    },
                    onPlayPlaylist = { playlist ->
                      if (playlist.tracks.isNotEmpty()) {
                        playTrackInContext(playlist.tracks.first(), playlist.tracks)
                      }
                    },
                    onTogglePinPlaylist = { playlist ->
                      session.togglePinPlaylist(playlist.id)
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDeletePlaylist = { playlist ->
                      if (!playlist.isBuiltIn && !playlist.isGeneratedHomeMix && !MusicPlayerEngine.isProtectedPlaylistId(playlist.id)) {
                        playlistForDeleteDialog = playlist
                      }
                    },
                  )
                }
              }
                }
              }
            }
          }
        }

        // Compact floating Preferred Music Apps icon dock fixed to the bottom-center across all views
        HomePreferredMusicAppsFloatingBar(
          preferredApps = session.preferredMusicApps,
          activeExternalMedia = externalSystemMedia,
          onOpenAddAppDialog = {
            showAddMusicAppDialog = true
          },
          onLaunchApp = { app ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            MusicPlayerEngine.launchPreferredMusicApp(context, app)
          },
          onMoveApp = { appId, delta ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            session.movePreferredMusicApp(appId, delta)
          },
          onRemoveApp = { appId ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            session.removePreferredMusicApp(appId)
          },
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        )
      }

      // 4. Docked Collapsible Mini-Player Bar (follows current track or external Android media player)
      val fallbackTrackForExternal = currentTrack ?: MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first()
      if (currentTrack != null || activeExternalMedia != null) {
        val ext = activeExternalMedia
        val extProgress = if (ext != null && ext.durationMs > 0L) {
          (externalLivePositionMs.toFloat() / ext.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
          0f
        }
        DockedMiniMusicPlayerSection(
          session = session,
          track = currentTrack ?: fallbackTrackForExternal,
          externalMedia = ext,
          externalProgressFraction = extProgress,
          isPlaying = ext?.isPlaying ?: isPlaying,
          isFavorite = currentTrack != null && currentTrack.id in favoriteIds,
          dominantColor = animatedDominant,
          darkSurfaceColor = animatedDarkSurface,
          accentColor = animatedAccent,
          dominantHex = displayPalette.dominantHex,
          currentDragRangePx = currentPlayerDragRangePx,
          playerExpandAnimatable = playerExpandAnimatable,
          onExpand = { isPlayerExpanded = true },
          onSetExpandedFromDrag = { expanded ->
            if (isPlayerExpanded != expanded) {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              isPlayerExpanded = expanded
            } else {
              playerCoroutineScope.launch {
                playerExpandAnimatable.animateTo(
                  targetValue = if (expanded) 1f else 0f,
                  animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                  ),
                )
              }
            }
          },
          onToggleFavorite = {
            if (ext == null && currentTrack != null) {
              toggleFavorite(currentTrack.id)
            }
          },
          onPrevious = {
            if (ext != null) {
              MusicPlayerEngine.skipExternalSystemMediaToPrevious(context)
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else {
              skipToPrevious()
            }
          },
          onPlayPause = {
            if (ext != null) {
              isControllingExternalMedia = true
              MusicPlayerEngine.toggleExternalSystemMediaPlayPause(context)
            } else {
              session.togglePlayPause()
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          },
          onNext = {
            if (ext != null) {
              MusicPlayerEngine.skipExternalSystemMediaToNext(context)
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else {
              skipToNext(userInitiated = true)
            }
          },
        )
      }
    }

    // 5. Full Expanded Collapsible Music Player Sheet (1:1 finger-draggable from Mini-Player & follows album art)
    if ((isPlayerExpanded || playerExpandFraction > 0.001f) && (currentTrack != null || activeExternalMedia != null)) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            translationY = (1f - playerExpandFraction) * effectivePlayerDragRangePx
            alpha = (playerExpandFraction * 3.5f).coerceIn(0f, 1f)
          },
      ) {
        val ext = activeExternalMedia
        val effectiveTrack = currentTrack ?: MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.first()
        if (currentTrack != null || ext != null) {
          val currentPositionMs = if (ext != null) externalLivePositionMs else session.currentPositionMs
          val trackDurationMs = if (ext != null) ext.durationMs else session.trackDurationMs
          val isDraggingSeek = if (ext != null) isDraggingExternalSeek else session.isDraggingSeek
          val dragSeekFraction = if (ext != null) dragExternalSeekFraction else session.dragSeekFraction
          val sleepRemainingMs = session.sleepRemainingMs
          val seekFraction = if (isDraggingSeek) {
            dragSeekFraction
          } else if (trackDurationMs > 0L) {
            (currentPositionMs.toFloat() / trackDurationMs.toFloat()).coerceIn(0f, 1f)
          } else {
            0f
          }

          val activeTrackLyrics = remember(effectiveTrack.id, trackLyricsMap, ext) {
            if (ext != null) null else trackLyricsMap[effectiveTrack.id] ?: session.getLyricsForTrack(effectiveTrack)
          }
          val isTranscribingActiveTrack = ext == null && effectiveTrack.id in transcribingTrackIds

          ExpandedMusicPlayerOverlay(
            track = effectiveTrack,
            externalMedia = ext,
            isPlaying = ext?.isPlaying ?: isPlaying,
            isFavorite = currentTrack != null && currentTrack.id in favoriteIds,
            shuffleMode = shuffleMode,
            repeatMode = repeatMode,
            seekFraction = seekFraction,
            currentPositionMs = if (isDraggingSeek) (dragSeekFraction * trackDurationMs).toLong() else currentPositionMs,
            durationMs = trackDurationMs,
            playbackSpeed = playbackSpeed,
            sleepTimerPreset = sleepTimerPreset,
            sleepRemainingMs = sleepRemainingMs,
            queue = playbackQueue,
            currentQueueIndex = currentQueueIndex,
            initialQueueSheetValue = if (session.initialQueueExpandedState || openQueueRequestToken > 0) {
              SheetValue.Expanded
            } else {
              SheetValue.PartiallyExpanded
            },
            openQueueRequestToken = openQueueRequestToken,
            currentTrackLyrics = activeTrackLyrics,
            isTranscribingLyrics = isTranscribingActiveTrack,
            dominantColor = animatedDominant,
            secondaryColor = animatedSecondary,
            accentColor = animatedAccent,
            deepBackgroundColor = animatedDeepBg,
            dominantHex = displayPalette.dominantHex,
            accentHex = displayPalette.accentHex,
            onCollapse = {
              isPlayerExpanded = false
              sectionFocusVersion++
            },
            onToggleFavorite = {
              if (ext == null && currentTrack != null) {
                toggleFavorite(currentTrack.id)
              }
            },
            onSeekChange = { fraction ->
              if (ext != null) {
                isDraggingExternalSeek = true
                dragExternalSeekFraction = fraction.coerceIn(0f, 1f)
              } else {
                session.updateSeekDrag(fraction)
              }
            },
            onSeekFinished = {
              if (ext != null) {
                val targetMs = (dragExternalSeekFraction * ext.durationMs).toLong()
                isDraggingExternalSeek = false
                externalLivePositionMs = targetMs
                MusicPlayerEngine.seekExternalSystemMediaTo(targetMs, context)
              } else {
                session.finishSeekDrag()
              }
            },
            onSeekToLyricMs = { targetMs ->
              if (ext == null) {
                session.seekToPositionMs(targetMs)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            },
            onGenerateLyrics = { overwrite ->
              if (ext == null && currentTrack != null) {
                session.generateLyricsForTrackAsync(currentTrack, overwriteExisting = overwrite)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              }
            },
            onEditLyrics = {
              if (ext == null && currentTrack != null) {
                val latestLyrics = trackLyricsMap[currentTrack.id] ?: session.getLyricsForTrack(currentTrack)
                lyricsEditorRequest = LyricsEditorSessionRequest(
                  sessionId = nextLyricsEditorSessionId++,
                  track = currentTrack,
                  initialLyrics = latestLyrics,
                  initialPositionMs = currentPositionMs,
                )
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              }
            },
            onToggleShuffle = { cycleShuffleMode() },
            onPrevious = {
              if (ext != null) {
                MusicPlayerEngine.skipExternalSystemMediaToPrevious(context)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              } else {
                skipToPrevious()
              }
            },
            onPlayPause = {
              if (ext != null) {
                isControllingExternalMedia = true
                MusicPlayerEngine.toggleExternalSystemMediaPlayPause(context)
              } else {
                session.togglePlayPause()
              }
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onNext = {
              if (ext != null) {
                MusicPlayerEngine.skipExternalSystemMediaToNext(context)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              } else {
                skipToNext(userInitiated = true)
              }
            },
            onCycleRepeat = { cycleRepeatMode() },
            onCycleSpeed = {
              session.cyclePlaybackSpeed()
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onCycleSleepTimer = {
              session.cycleSleepTimer()
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onSelectQueueIndex = { index ->
              stepToTrack(index, autoPlay = true)
            },
            onMoveQueueItem = { fromIndex, toIndex ->
              moveQueueItem(fromIndex, toIndex)
            },
            onSaveQueueAsPlaylist = {
              showSavePlaylistDialog = true
            },
            onOpenTrackInfo = { showTrackInfoDialog = true },
            isSystemMediaListenerEnabled = isSystemMediaListenerEnabled,
            onGrantSystemMediaAccess = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              MusicPlayerEngine.openSystemMediaListenerSettings(context)
            },
            onOpenExternalApp = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              MusicPlayerEngine.openExternalSystemMediaApp(context)
            },
            onTriggerExternalCustomAction = { customAction ->
              isControllingExternalMedia = true
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              MusicPlayerEngine.triggerExternalSystemMediaCustomAction(customAction, context)
            },
            onNavigateToArtist = {
              if (ext == null && currentTrack != null) {
                isPlayerExpanded = false
                clearDrillDown()
                updateTab(MusicLibraryTab.ARTISTS)
                selectedArtistName = currentTrack.artist
                sectionFocusVersion++
              }
            },
            onNavigateToAlbum = {
              if (ext == null && currentTrack != null) {
                isPlayerExpanded = false
                clearDrillDown()
                updateTab(MusicLibraryTab.ALBUMS)
                selectedAlbumKey = "${currentTrack.album}|${currentTrack.artist}"
                sectionFocusVersion++
              }
            },
            onNavigateToGenre = {
              if (ext == null && currentTrack != null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                isPlayerExpanded = false
                if (isSearchActive) {
                  isSearchActive = false
                  searchQuery = ""
                }
                clearDrillDown()
                updateTab(MusicLibraryTab.GENRES)
                val targetGenre = currentTrack.genre.trim().ifBlank { "Unknown Genre" }
                selectedGenreName = baseGenres.find { it.name.trim().equals(targetGenre, ignoreCase = true) }?.name ?: targetGenre
                sectionFocusVersion++
              }
            },
          )
        }
      }
    }

    // 5b. Full-Screen Live Synchronized Lyrics Editor View
    AnimatedVisibility(
      visible = lyricsEditorRequest != null,
      enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut(),
    ) {
      val activeEditorRequest = lyricsEditorRequest
      if (activeEditorRequest != null) {
        val isEditingCurrentPlayingTrack = activeExternalMedia == null && currentTrack?.id == activeEditorRequest.track.id
        val editorLivePositionMs = if (isEditingCurrentPlayingTrack) {
          if (session.isDraggingSeek) (session.dragSeekFraction * session.trackDurationMs).toLong() else session.currentPositionMs
        } else {
          0L
        }
        val editorDurationMs = if (isEditingCurrentPlayingTrack) {
          session.trackDurationMs.coerceAtLeast(1_000L)
        } else {
          activeEditorRequest.track.durationMs.coerceAtLeast(1_000L)
        }
        val editorSeekFraction = if (!isEditingCurrentPlayingTrack) {
          0f
        } else if (session.isDraggingSeek) {
          session.dragSeekFraction
        } else if (editorDurationMs > 0L) {
          (editorLivePositionMs.toFloat() / editorDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
          0f
        }

        FullScreenLyricsEditorOverlay(
          request = activeEditorRequest,
          isPlayingThisTrack = isEditingCurrentPlayingTrack,
          isPlaying = isEditingCurrentPlayingTrack && isPlaying,
          currentPositionMs = editorLivePositionMs,
          durationMs = editorDurationMs,
          seekFraction = editorSeekFraction,
          onPlayPause = {
            if (isEditingCurrentPlayingTrack) {
              session.togglePlayPause()
            } else {
              playTrackInContext(activeEditorRequest.track, playbackQueue.ifEmpty { listOf(activeEditorRequest.track) })
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          },
          onSeekChange = { fraction ->
            if (isEditingCurrentPlayingTrack) {
              session.updateSeekDrag(fraction)
            }
          },
          onSeekFinished = {
            if (isEditingCurrentPlayingTrack) {
              session.finishSeekDrag()
            }
          },
          onSeekToLyricMs = { targetMs ->
            if (isEditingCurrentPlayingTrack) {
              session.seekToPositionMs(targetMs)
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
          },
          onSaveLyrics = { updatedLines ->
            session.saveEditedLyricsForTrack(activeEditorRequest.track, updatedLines)
          },
          onClose = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            lyricsEditorRequest = null
          },
        )
      }
    }

    // 5c. Full-Screen Track Details View (above ExpandedMusicPlayerOverlay)
    AnimatedVisibility(
      visible = detailTrack != null,
      enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(),
    ) {
      if (detailTrack != null) {
        var detailPalette by remember(detailTrack.id, detailTrack.artworkPrimaryRgb, activePalette, currentTrack?.id) {
          mutableStateOf(
            if (detailTrack.id == currentTrack?.id) activePalette
            else MusicPlayerEngine.resolveTrackPalette(detailTrack)
          )
        }
        LaunchedEffect(detailTrack.id, detailTrack.album, detailTrack.artist, detailTrack.artworkPrimaryRgb, isInspection) {
          if (!isInspection && !detailTrack.isSampleTrack) {
            detailPalette = MusicPlayerEngine.loadTrackPaletteAsync(detailTrack, sizePx = 360)
          }
        }
        val detailLyrics = remember(detailTrack.id, trackLyricsMap) {
          trackLyricsMap[detailTrack.id] ?: session.getLyricsForTrack(detailTrack)
        }
        TrackDetailsFullScreenView(
          track = detailTrack,
          palette = detailPalette,
          playStat = session.playStats[detailTrack.id] ?: TrackPlayStats(),
          lyrics = detailLyrics,
          onSelectColor = { hex ->
            showTrackInfoDialog = false
            trackForDetailsDialog = null
            openColorInColorsTool(hex)
          },
          onDismiss = {
            showTrackInfoDialog = false
            trackForDetailsDialog = null
          },
        )
      }
    }

    // 5d. Full-Screen Preferred Music Apps Picker View
    AnimatedVisibility(
      visible = showAddMusicAppDialog,
      enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(),
    ) {
      if (showAddMusicAppDialog) {
        PreferredMusicAppPickerFullScreenView(
          selectedApps = session.preferredMusicApps,
          onToggleApp = { app ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            session.togglePreferredMusicApp(app)
          },
          onAddCustomApp = { customApp ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            session.addPreferredMusicApp(customApp)
          },
          onDismiss = { showAddMusicAppDialog = false },
        )
      }
    }

    // 7. Save Queue as Playlist Dialog
    if (showSavePlaylistDialog) {
      SaveQueueAsPlaylistDialog(
        defaultPlaylistName = "Queue Playlist ${savedPlaylistEntries.size + 1}",
        queueTrackCount = playbackQueue.size,
        accentColor = animatedDominant,
        onConfirm = { name ->
          saveQueueAsPlaylist(name, playbackQueue.ifEmpty { allTracks })
          showSavePlaylistDialog = false
        },
        onDismiss = { showSavePlaylistDialog = false },
      )
    }

    // 9. Add to Playlist Dialog
    tracksForAddToPlaylistDialog?.let { tracksToAdd ->
      AddToPlaylistDialog(
        tracksToAdd = tracksToAdd,
        savedPlaylists = savedPlaylistEntries,
        accentColor = animatedDominant,
        onAddToExistingPlaylist = { playlistId, playlistName ->
          session.addTracksToPlaylist(playlistId, tracksToAdd)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          Toast.makeText(context, "Added to \"$playlistName\"", Toast.LENGTH_SHORT).show()
          tracksForAddToPlaylistDialog = null
        },
        onCreateNewPlaylist = { newName ->
          saveQueueAsPlaylist(newName, tracksToAdd)
          Toast.makeText(context, "Created playlist \"$newName\"", Toast.LENGTH_SHORT).show()
          tracksForAddToPlaylistDialog = null
        },
        onDismiss = { tracksForAddToPlaylistDialog = null },
      )
    }

    // 10. Rename Track Dialog
    trackForRenameDialog?.let { targetTrack ->
      RenameMusicItemDialog(
        title = "Rename Song",
        subtitle = "${targetTrack.artist} • ${targetTrack.album}",
        initialValue = targetTrack.title,
        label = "Song Title",
        onConfirm = { newName ->
          val oldKey = "song:${targetTrack.id}"
          val renamed = session.renameTrack(targetTrack, newName, context)
          if (renamed != null && renamed.id != targetTrack.id && oldKey in selectedItemKeys) {
            selectedItemKeys = (selectedItemKeys - oldKey) + "song:${renamed.id}"
          }
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          trackForRenameDialog = null
        },
        onDismiss = { trackForRenameDialog = null },
      )
    }

    // 11. Delete Track Confirmation Dialog
    trackForDeleteDialog?.let { targetTrack ->
      DeleteTrackConfirmDialog(
        track = targetTrack,
        onConfirm = {
          session.deleteTrack(targetTrack)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          trackForDeleteDialog = null
        },
        onDismiss = { trackForDeleteDialog = null },
      )
    }

    // 12. Rename Playlist Dialog
    playlistForRenameDialog?.let { targetPlaylist ->
      RenameMusicItemDialog(
        title = "Rename Playlist",
        subtitle = targetPlaylist.summaryText,
        initialValue = targetPlaylist.name,
        label = "Playlist Name",
        onConfirm = { newName ->
          session.renamePlaylist(targetPlaylist.id, newName)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          playlistForRenameDialog = null
        },
        onDismiss = { playlistForRenameDialog = null },
      )
    }

    // 13. Rename Artist Dialog
    artistForRenameDialog?.let { targetArtist ->
      RenameMusicItemDialog(
        title = "Rename Artist",
        subtitle = targetArtist.summaryText,
        initialValue = targetArtist.name,
        label = "Artist Name",
        onConfirm = { newName ->
          session.renameArtist(targetArtist.name, newName)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          artistForRenameDialog = null
        },
        onDismiss = { artistForRenameDialog = null },
      )
    }

    // 14. Rename Album Dialog
    albumForRenameDialog?.let { targetAlbum ->
      RenameMusicItemDialog(
        title = "Rename Album",
        subtitle = targetAlbum.summaryText,
        initialValue = targetAlbum.name,
        label = "Album Name",
        onConfirm = { newName ->
          session.renameAlbum(targetAlbum.name, targetAlbum.artist, newName)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          albumForRenameDialog = null
        },
        onDismiss = { albumForRenameDialog = null },
      )
    }

    // 15. Rename Genre Dialog
    genreForRenameDialog?.let { targetGenre ->
      RenameMusicItemDialog(
        title = "Rename Genre",
        subtitle = targetGenre.summaryText,
        initialValue = targetGenre.name,
        label = "Genre Name",
        onConfirm = { newName ->
          session.renameGenre(targetGenre.name, newName)
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          genreForRenameDialog = null
        },
        onDismiss = { genreForRenameDialog = null },
      )
    }

    // 16. Bulk Delete Artist / Album / Genre Confirmation Dialog (requires typing the name)
    bulkDeleteTarget?.let { target ->
      BulkDeleteMusicCollectionConfirmDialog(
        target = target,
        onConfirm = {
          when (target.kind) {
            BulkDeleteCollectionKind.ARTIST -> session.deleteArtist(target.name)
            BulkDeleteCollectionKind.ALBUM -> session.deleteAlbum(target.name, target.artistScope)
            BulkDeleteCollectionKind.GENRE -> session.deleteGenre(target.name)
          }
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          bulkDeleteTarget = null
        },
        onDismiss = { bulkDeleteTarget = null },
      )
    }

    // 17. Delete User-Created Playlist Confirmation Dialog
    playlistForDeleteDialog?.let { targetPlaylist ->
      DeletePlaylistConfirmDialog(
        playlist = targetPlaylist,
        onConfirm = {
          deletePlaylist(targetPlaylist.id)
          if (selectedPlaylistId == targetPlaylist.id) {
            selectedPlaylistId = null
            sectionFocusVersion++
          }
          playlistForDeleteDialog = null
        },
        onDismiss = { playlistForDeleteDialog = null },
      )
    }

    // 18. Multi-Select Bulk Delete Confirmation Dialog
    if (showMultiSelectDeleteDialog) {
      val playlistIdsToDelete = selectedItemKeys.mapNotNull { key ->
        if (key.startsWith("playlist:")) {
          key.removePrefix("playlist:").takeUnless { MusicPlayerEngine.isProtectedPlaylistId(it) }
        } else {
          null
        }
      }
      val tracksToDelete = remember(selectedItemKeys, allTracks, baseArtists, baseAlbums, baseGenres) {
        val trackById = allTracks.associateBy { it.id }
        val collected = LinkedHashMap<String, MusicTrack>()
        for (key in selectedItemKeys) {
          when {
            key.startsWith("song:") -> {
              trackById[key.removePrefix("song:")]?.let { collected[it.id] = it }
            }
            key.startsWith("artist:") -> {
              val name = key.removePrefix("artist:")
              baseArtists.find { it.name.equals(name, ignoreCase = true) }?.tracks?.forEach { collected[it.id] = it }
            }
            key.startsWith("album:") -> {
              val albumKey = key.removePrefix("album:")
              baseAlbums.find { "${it.name}|${it.artist}".equals(albumKey, ignoreCase = true) }?.tracks?.forEach { collected[it.id] = it }
            }
            key.startsWith("genre:") -> {
              val name = key.removePrefix("genre:")
              baseGenres.find { it.name.equals(name, ignoreCase = true) }?.tracks?.forEach { collected[it.id] = it }
            }
          }
        }
        collected.values.toList()
      }
      val selectedItemCount = selectedItemKeys.size
      AlertDialog(
        onDismissRequest = { showMultiSelectDeleteDialog = false },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        modifier = Modifier.testTag("multi_select_delete_music_dialog"),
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
                text = if (playlistIdsToDelete.isNotEmpty() && tracksToDelete.isEmpty()) {
                  "Delete ${playlistIdsToDelete.size} Selected Playlist${if (playlistIdsToDelete.size == 1) "" else "s"}?"
                } else {
                  "Delete $selectedItemCount Selected Item${if (selectedItemCount == 1) "" else "s"}?"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        },
        text = {
          Text(
            text = if (playlistIdsToDelete.isNotEmpty() && tracksToDelete.isEmpty()) {
              "This will remove ${playlistIdsToDelete.size} user playlist${if (playlistIdsToDelete.size == 1) "" else "s"} (songs will remain in your library)."
            } else {
              "This will permanently delete ${tracksToDelete.size} song${if (tracksToDelete.size == 1) "" else "s"} from your library."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        confirmButton = {
          Button(
            onClick = {
              playlistIdsToDelete.forEach { deletePlaylist(it) }
              if (tracksToDelete.isNotEmpty()) {
                session.deleteTracks(tracksToDelete)
              }
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              clearSelection()
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.testTag("confirm_multi_select_delete_music_button"),
          ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete")
          }
        },
        dismissButton = {
          TextButton(
            onClick = { showMultiSelectDeleteDialog = false },
            shape = CircleShape,
          ) {
            Text("Cancel")
          }
        },
      )
    }
  }
  }
}

@Composable
internal fun MusicPlayerTopBar(
  title: String,
  subtext: String,
  searchPlaceholder: String,
  hasDrillDown: Boolean,
  isSearchActive: Boolean,
  searchQuery: String,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  accentTint: Color,
  isSelectionMode: Boolean = false,
  selectedCount: Int = 0,
  totalSelectableCount: Int = 0,
  canDeleteSelection: Boolean = false,
  onToggleSelectAll: () -> Unit = {},
  onCloseSelection: () -> Unit = {},
  onBulkPlay: () -> Unit = {},
  onBulkPlayNext: () -> Unit = {},
  onBulkAddToQueue: () -> Unit = {},
  onBulkAddToPlaylist: () -> Unit = {},
  onBulkShare: () -> Unit = {},
  onBulkDelete: () -> Unit = {},
  onBackClick: () -> Unit,
  onNavigateBack: (() -> Unit)? = null,
  onSearchToggle: () -> Unit,
  onCloseSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onToggleViewMode: () -> Unit,
  onSelectViewMode: (MusicViewMode) -> Unit,
  onCardsPerRowChange: (Int) -> Unit = {},
) {
  val focusManager = LocalFocusManager.current
  val topBarColor = lerp(MaterialTheme.colorScheme.surface, accentTint, 0.12f)

  ToolboxTopBar(
    title = title,
    subtext = subtext,
    icon = Icons.Default.Headphones,
    containerColor = topBarColor,
    onNavigateBack = if (hasDrillDown) onBackClick else onNavigateBack,
    backContentDescription = "Back",
    backButtonTestTag = if (hasDrillDown) "music_back_button" else "action_navigate_back",
    showSettingsAction = true,
    selectionState = if (isSelectionMode) {
      ToolboxTopBarSelectionState(
        selectedCount = selectedCount,
        totalCount = totalSelectableCount,
        onToggleSelectAll = onToggleSelectAll,
        onCloseSelection = onCloseSelection,
        checkboxTestTag = "action_toggle_select_all",
        actions = {
          var showOverflowMenu by remember { mutableStateOf(false) }
          val hasSelection = selectedCount > 0

          IconButton(
            onClick = onBulkPlay,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_play"),
          ) {
            Icon(
              imageVector = Icons.Default.PlayArrow,
              contentDescription = "Play selected",
              tint = if (hasSelection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onBulkAddToPlaylist,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_add_to_playlist"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
              contentDescription = "Add selected to playlist",
              tint = if (hasSelection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onBulkShare,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_share"),
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = "Share selected",
              tint = if (hasSelection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onBulkDelete,
            enabled = canDeleteSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_delete"),
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete selected",
              tint = if (canDeleteSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.error.copy(alpha = 0.38f),
              modifier = Modifier.size(20.dp),
            )
          }

          Box {
            IconButton(
              onClick = { showOverflowMenu = true },
              modifier = Modifier
                .size(36.dp)
                .testTag("action_selection_overflow"),
            ) {
              Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More selection actions",
                modifier = Modifier.size(20.dp),
              )
            }

            DropdownMenu(
              expanded = showOverflowMenu,
              onDismissRequest = { showOverflowMenu = false },
            ) {
              DropdownMenuItem(
                text = { Text("Play") },
                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkPlay()
                },
                modifier = Modifier.testTag("action_selection_play"),
              )
              DropdownMenuItem(
                text = { Text("Play Next") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkPlayNext()
                },
                modifier = Modifier.testTag("action_selection_play_next"),
              )
              DropdownMenuItem(
                text = { Text("Add to Queue") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkAddToQueue()
                },
                modifier = Modifier.testTag("action_selection_add_to_queue"),
              )
              DropdownMenuItem(
                text = { Text("Add to Playlist…") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkAddToPlaylist()
                },
                modifier = Modifier.testTag("action_selection_add_to_playlist"),
              )
              DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkShare()
                },
                modifier = Modifier.testTag("action_selection_share"),
              )
              if (canDeleteSelection) {
                DropdownMenuItem(
                  text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                  leadingIcon = {
                    Icon(
                      Icons.Default.Delete,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  },
                  onClick = {
                    showOverflowMenu = false
                    onBulkDelete()
                  },
                  modifier = Modifier.testTag("action_selection_delete"),
                )
              }
            }
          }
        },
      )
    } else {
      null
    },
    searchState = ToolboxTopBarSearchState(
      isActive = isSearchActive,
      query = searchQuery,
      onQueryChange = onSearchQueryChange,
      onOpenSearch = onSearchToggle,
      onCloseSearch = {
        focusManager.clearFocus()
        onCloseSearch()
      },
      placeholder = searchPlaceholder,
      searchContentDescription = "Search music",
      closeContentDescription = "Close search",
      clearContentDescription = "Clear search",
      toggleButtonTestTag = "music_search_toggle",
      closeButtonTestTag = "music_search_toggle",
      inputTestTag = "music_search_input",
      clearButtonTestTag = "music_search_clear",
      onSearchImeAction = { focusManager.clearFocus() },
    ),
    actions = {
      ToolboxViewModeCycleButton(
        isListView = viewMode == MusicViewMode.LIST,
        columnsPerRow = cardsPerRow,
        minColumns = MIN_MUSIC_CARDS_PER_ROW,
        maxColumns = MAX_MUSIC_CARDS_PER_ROW,
        onSelectListView = { onSelectViewMode(MusicViewMode.LIST) },
        onSelectGridColumns = { cols ->
          onSelectViewMode(MusicViewMode.CARD)
          onCardsPerRowChange(cols)
        },
        buttonTestTag = "music_view_mode_toggle",
        countTestTag = "music_columns_per_row_count",
        gridContentDescription = "$cardsPerRow cards per row",
      )
    },
  )
}

internal fun MusicLibraryTab.iconVector() = when (this) {
  MusicLibraryTab.HOME -> Icons.Default.Home
  MusicLibraryTab.ARTISTS -> Icons.Default.Person
  MusicLibraryTab.ALBUMS -> Icons.Default.Album
  MusicLibraryTab.SONGS -> Icons.Default.MusicNote
  MusicLibraryTab.GENRES -> Icons.Default.Category
  MusicLibraryTab.PLAYLISTS -> Icons.AutoMirrored.Filled.PlaylistPlay
}

@Composable
internal fun MusicCategoryAndViewBar(
  tabs: List<MusicLibraryTab> = MusicLibraryTab.entries.toList(),
  selectedTab: MusicLibraryTab,
  isMusicFolderGranted: Boolean = true,
  pendingPermissionFolderPath: String? = null,
  customFolders: List<MusicFolder> = emptyList(),
  selectedCustomFolderPath: String? = null,
  viewMode: MusicViewMode = MusicViewMode.LIST,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  sortOrder: MusicSortOrder = MusicSortOrder.TITLE_ASC,
  groupOption: MusicGroupOption = MusicGroupOption.NONE,
  availableGroupOptions: List<MusicGroupOption> = emptyList(),
  showSortMenu: Boolean = false,
  isSortSavedForCurrentScope: Boolean = false,
  sortSaveLabel: String = "Save for home",
  onSelectTab: (MusicLibraryTab) -> Unit,
  onRequestMusicFolderPermission: () -> Unit = {},
  onSelectCustomFolder: (MusicFolder) -> Unit = {},
  onRemoveCustomFolder: (MusicFolder) -> Unit = {},
  onAddCustomFolder: () -> Unit = {},
  onMoveTab: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
  onCardsPerRowChange: (Int) -> Unit = {},
  onOpenSortMenu: () -> Unit = {},
  onDismissSortMenu: () -> Unit = {},
  onSelectSortOrder: (MusicSortOrder) -> Unit = {},
  onSelectGroupOption: (MusicGroupOption) -> Unit = {},
  onToggleSaveSortForCurrentScope: () -> Unit = {},
) {
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val scrollState = rememberScrollState()

  var prevCustomFolderCount by remember { mutableIntStateOf(customFolders.size) }
  LaunchedEffect(customFolders.size, scrollState.maxValue) {
    if (customFolders.size > prevCustomFolderCount && scrollState.maxValue > 0) {
      scrollState.scrollTo(scrollState.maxValue)
      prevCustomFolderCount = customFolders.size
    } else if (customFolders.size < prevCustomFolderCount) {
      prevCustomFolderCount = customFolders.size
    }
  }

  val currentTabs by rememberUpdatedState(tabs)
  val currentIsGranted by rememberUpdatedState(isMusicFolderGranted)
  val currentOnMoveTab by rememberUpdatedState(onMoveTab)
  val tabBounds = remember { mutableMapOf<MusicLibraryTab, Rect>() }
  var barCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

  var draggedTab by remember { mutableStateOf<MusicLibraryTab?>(null) }
  var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }
  var grabOffsetFromCenter by remember { mutableStateOf(Offset.Zero) }
  var draggedTabSize by remember { mutableStateOf<IntSize?>(null) }

  val maxHitSlopPx = with(density) { 24.dp.toPx() }
  val leftEdgeScrollZonePx = with(density) { 36.dp.toPx() }
  val rightEdgeScrollZonePx = with(density) { 108.dp.toPx() }
  val sortButtonExcludeZonePx = with(density) { 88.dp.toPx() }
  val edgeScrollStepPx = with(density) { 10.dp.toPx() }

  ToolboxPillNavigationBar(
    barTestTag = "music_category_bar",
    scrollState = scrollState,
    scrollEnabled = draggedTab == null,
    floatingButtonsCount = 2,
    modifier = Modifier
      .onGloballyPositioned { coords ->
        barCoordinates = coords
      }
      .pointerInput(isMusicFolderGranted) {
        if (!isMusicFolderGranted) return@pointerInput
        detectDragGesturesAfterLongPress(
          onDragStart = { startOffset ->
            if (!currentIsGranted) return@detectDragGesturesAfterLongPress
            // The "Home" pill is fixed to the front of the list and cannot be dragged
            if (tabBounds[MusicLibraryTab.HOME]?.contains(startOffset) == true) {
              return@detectDragGesturesAfterLongPress
            }
            val reorderableTabs = currentTabs.filterNot { it == MusicLibraryTab.HOME }
            val directHit = reorderableTabs.firstOrNull { tab ->
              tabBounds[tab]?.contains(startOffset) == true
            }
            val barWidth = (barCoordinates?.size?.width ?: 0).toFloat()
            if (directHit == null && barWidth > 0f && startOffset.x >= barWidth - sortButtonExcludeZonePx) {
              return@detectDragGesturesAfterLongPress
            }
            val hitTab = directHit ?: reorderableTabs.minByOrNull { tab ->
              val rect = tabBounds[tab] ?: return@minByOrNull Float.MAX_VALUE
              val dx = when {
                startOffset.x < rect.left -> rect.left - startOffset.x
                startOffset.x > rect.right -> startOffset.x - rect.right
                else -> 0f
              }
              val dy = when {
                startOffset.y < rect.top -> rect.top - startOffset.y
                startOffset.y > rect.bottom -> startOffset.y - rect.bottom
                else -> 0f
              }
              dx + dy
            }?.takeIf { tab ->
              val rect = tabBounds[tab] ?: return@takeIf false
              val dx = when {
                startOffset.x < rect.left -> rect.left - startOffset.x
                startOffset.x > rect.right -> startOffset.x - rect.right
                else -> 0f
              }
              val homeRect = tabBounds[MusicLibraryTab.HOME]
              val closerToHome = homeRect != null &&
                abs(startOffset.x - homeRect.center.x) < abs(startOffset.x - rect.center.x)
              dx <= maxHitSlopPx && !closerToHome
            }

            if (hitTab != null) {
              val rect = tabBounds[hitTab]
              draggedTab = hitTab
              dragPointerOffset = startOffset
              grabOffsetFromCenter = if (rect != null) {
                startOffset - rect.center
              } else {
                Offset.Zero
              }
              draggedTabSize = rect?.let { IntSize(it.width.roundToInt(), it.height.roundToInt()) }
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
          },
          onDrag = { change, dragAmount ->
            val activeTab = draggedTab ?: return@detectDragGesturesAfterLongPress
            change.consume()
            dragPointerOffset += dragAmount
            val desiredCenter = dragPointerOffset - grabOffsetFromCenter

            val barWidth = (barCoordinates?.size?.width ?: 0).toFloat()
            if (barWidth > 0f && scrollState.maxValue > 0) {
              if (dragPointerOffset.x < leftEdgeScrollZonePx && scrollState.value > 0) {
                scrollState.dispatchRawDelta(-edgeScrollStepPx)
              } else if (dragPointerOffset.x > barWidth - rightEdgeScrollZonePx && scrollState.value < scrollState.maxValue) {
                scrollState.dispatchRawDelta(edgeScrollStepPx)
              }
            }

            val fromIndex = currentTabs.indexOf(activeTab)
            if (fromIndex > 0 && currentTabs.size > 2) {
              // Target index is constrained to indices >= 1 (after the fixed "Home" pill at the front)
              val targetIndex = (1..currentTabs.lastIndex).minByOrNull { idx ->
                val rect = tabBounds[currentTabs[idx]]
                if (rect != null) abs(desiredCenter.x - rect.center.x) else Float.MAX_VALUE
              }
              if (targetIndex != null && targetIndex != fromIndex) {
                currentOnMoveTab(fromIndex, targetIndex)
              }
            }
          },
          onDragEnd = {
            draggedTab = null
            dragPointerOffset = Offset.Zero
            grabOffsetFromCenter = Offset.Zero
            draggedTabSize = null
          },
          onDragCancel = {
            draggedTab = null
            dragPointerOffset = Offset.Zero
            grabOffsetFromCenter = Offset.Zero
            draggedTabSize = null
          },
        )
      },
    pills = {
      tabs.forEachIndexed { index, tab ->
        val isSelected = if (!isMusicFolderGranted) {
          pendingPermissionFolderPath != null && index == 0
        } else {
          selectedCustomFolderPath == null && tab == selectedTab
        }
        val isBeingDragged = tab == draggedTab
        ToolboxPillNavigationItem(
          selected = isSelected,
          onClick = {
            if (draggedTab == null) {
              if (!isMusicFolderGranted) {
                onRequestMusicFolderPermission()
              } else {
                onSelectTab(tab)
              }
            }
          },
          label = tab.displayName,
          leadingIconContent = {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .semantics(mergeDescendants = true) {
                  if (draggedTab == null) {
                    onClick {
                      if (!isMusicFolderGranted) {
                        onRequestMusicFolderPermission()
                      } else {
                        onSelectTab(tab)
                      }
                      true
                    }
                  }
                }
                .testTag(
                  if (isMusicFolderGranted) {
                    "music_tab_unlocked_icon_${tab.name}"
                  } else {
                    "music_tab_lock_icon_${tab.name}"
                  }
                ),
            ) {
              Icon(
                imageVector = if (isMusicFolderGranted) tab.iconVector() else Icons.Default.Lock,
                contentDescription = if (isMusicFolderGranted) {
                  tab.displayName
                } else {
                  "Unlock Music folder for ${tab.displayName}"
                },
                modifier = Modifier
                  .size(16.dp)
                  .then(
                    if (!isMusicFolderGranted && index == 0) {
                      Modifier.testTag("folder_lock_icon_Music")
                    } else {
                      Modifier
                    }
                  ),
              )
            }
          },
          testTag = "music_tab_${tab.name}",
          modifier = Modifier
            .onGloballyPositioned { coords ->
              val barCoords = barCoordinates
              if (barCoords != null && barCoords.isAttached && coords.isAttached) {
                tabBounds[tab] = barCoords.localBoundingBoxOf(coords, clipBounds = false)
              }
            }
            .graphicsLayer {
              alpha = when {
                isBeingDragged -> 0.3f
                !isMusicFolderGranted -> 0.72f
                else -> 1f
              }
            },
        )
      }

      // User-added Custom Folder navigation pills with 'x' removal button on the right
      customFolders.forEach { folder ->
        val isSelectedFolder = isMusicFolderGranted &&
          selectedCustomFolderPath != null &&
          selectedCustomFolderPath.equals(folder.folderPath, ignoreCase = true)
        Box(
          modifier = Modifier.testTag("folder_pill_${folder.folderName}"),
        ) {
          ToolboxPillNavigationItem(
            selected = isSelectedFolder,
            onClick = {
              if (draggedTab == null) {
                onSelectCustomFolder(folder)
              }
            },
            leadingIconContent = {
              Icon(
                imageVector = if (isMusicFolderGranted) Icons.Default.Folder else Icons.Default.Lock,
                contentDescription = if (isMusicFolderGranted) {
                  "${folder.pillLabel} folder"
                } else {
                  "Unlock ${folder.pillLabel} folder"
                },
                modifier = Modifier
                  .size(16.dp)
                  .testTag("folder_pill_icon_${folder.folderName}"),
              )
            },
            label = folder.pillLabel,
            trailingIcon = {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable(enabled = draggedTab == null) {
                    onRemoveCustomFolder(folder)
                  }
                  .testTag("folder_delete_icon_${folder.folderName}"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Remove ${folder.pillLabel} folder",
                  modifier = Modifier
                    .size(16.dp)
                    .testTag("music_custom_folder_remove_${folder.folderName}"),
                )
              }
            },
            testTag = "music_folder_pill_${folder.folderName}",
            modifier = Modifier
              .graphicsLayer {
                alpha = if (!isMusicFolderGranted) 0.72f else 1f
              },
          )
        }
      }
    },
    floatingControls = {
      Surface(
        onClick = onAddCustomFolder,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
          .size(34.dp)
          .testTag("music_add_folder_button"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.testTag("add_folder_button"),
        ) {
          Icon(
            imageVector = Icons.Default.CreateNewFolder,
            contentDescription = "Add folder",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      val hasGroupOptions = availableGroupOptions.isNotEmpty()
      Box {
        Surface(
          onClick = onOpenSortMenu,
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          tonalElevation = 3.dp,
          shadowElevation = 4.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
          modifier = Modifier
            .size(34.dp)
            .testTag("music_sort_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (hasGroupOptions) Icons.Default.Tune else Icons.AutoMirrored.Filled.Sort,
              contentDescription = if (hasGroupOptions) "Sort and group options" else "Sort tracks",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        DropdownMenu(
          expanded = showSortMenu,
          onDismissRequest = onDismissSortMenu,
          modifier = Modifier
            .then(if (hasGroupOptions) Modifier.widthIn(min = 320.dp, max = 390.dp) else Modifier)
            .testTag("music_sort_menu"),
        ) {
          if (hasGroupOptions) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = 4.dp),
            ) {
              // Left panel: GROUP BY
              Column(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
              ) {
                Text(
                  text = "GROUP BY",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
                availableGroupOptions.forEach { option ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = option.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (option == groupOption) FontWeight.Bold else FontWeight.Normal,
                        color = if (option == groupOption) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      )
                    },
                    trailingIcon = if (option == groupOption) {
                      {
                        Icon(
                          imageVector = Icons.Default.Check,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    } else null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    onClick = { onSelectGroupOption(option) },
                    modifier = Modifier.testTag("music_group_option_${option.name.lowercase(Locale.ROOT)}"),
                  )
                }

                Spacer(modifier = Modifier.weight(1f))

                HorizontalDivider(
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )

                // Bottom-left checkbox to save sort/group for this specific section or folder
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleSaveSortForCurrentScope() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("music_save_sort_for_section"),
                ) {
                  Checkbox(
                    checked = isSortSavedForCurrentScope,
                    onCheckedChange = { onToggleSaveSortForCurrentScope() },
                    colors = CheckboxDefaults.colors(
                      checkedColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                      .size(28.dp)
                      .testTag("music_save_sort_for_section_checkbox"),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = sortSaveLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSortSavedForCurrentScope) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSortSavedForCurrentScope) {
                      MaterialTheme.colorScheme.primary
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              // Vertical divider between Group By and Sort By panels
              VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(vertical = 6.dp),
              )

              // Right panel: SORT BY
              Column(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
              ) {
                Text(
                  text = "SORT BY",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
                MusicSortOrder.entries.forEach { option ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = option.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal,
                        color = if (option == sortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      )
                    },
                    trailingIcon = if (option == sortOrder) {
                      {
                        Icon(
                          imageVector = Icons.Default.Check,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    } else null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    onClick = { onSelectSortOrder(option) },
                    modifier = Modifier.testTag("music_sort_option_${option.name.lowercase(Locale.ROOT)}"),
                  )
                }
              }
            }
          } else {
            MusicSortOrder.entries.forEach { option ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = option.displayName,
                    fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal,
                  )
                },
                leadingIcon = {
                  if (option == sortOrder) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                },
                onClick = { onSelectSortOrder(option) },
                modifier = Modifier.testTag("music_sort_option_${option.name.lowercase(Locale.ROOT)}"),
              )
            }

            HorizontalDivider(
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { onToggleSaveSortForCurrentScope() }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("music_save_sort_for_section"),
            ) {
              Checkbox(
                checked = isSortSavedForCurrentScope,
                onCheckedChange = { onToggleSaveSortForCurrentScope() },
                colors = CheckboxDefaults.colors(
                  checkedColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                  .size(28.dp)
                  .testTag("music_save_sort_for_section_checkbox"),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = sortSaveLabel,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSortSavedForCurrentScope) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSortSavedForCurrentScope) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurface
                },
              )
            }
          }
        }
      }
    },
    overlayContent = {
      val activeDraggedTab = draggedTab
      if (activeDraggedTab != null && barCoordinates != null) {
        val desiredCenter = dragPointerOffset - grabOffsetFromCenter
        val fallbackWidthPx = with(density) { 96.dp.toPx() }
        val fallbackHeightPx = with(density) { 32.dp.toPx() }
        val widthPx = draggedTabSize?.width?.toFloat() ?: fallbackWidthPx
        val heightPx = draggedTabSize?.height?.toFloat() ?: fallbackHeightPx
        val isSelected = selectedCustomFolderPath == null && activeDraggedTab == selectedTab

        Box(
          modifier = Modifier
            .graphicsLayer {
              translationX = desiredCenter.x - widthPx / 2f
              translationY = desiredCenter.y - heightPx / 2f
              scaleX = 1.06f
              scaleY = 1.06f
            }
            .zIndex(100f),
        ) {
          ToolboxPillNavigationItem(
            selected = isSelected,
            onClick = {},
            leadingIcon = activeDraggedTab.iconVector(),
            label = activeDraggedTab.displayName,
          )
        }
      }
    },
  )
}

/**
 * View displayed in the Music Player when scoped storage access is locked (permission to `/Music`
 * has not been granted yet), styled to match the Gallery and Audio Recorder tools.
 */
@Composable
internal fun MusicLockedStorageStateView(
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
      .testTag("locked_storage_state"),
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
        text = "Storage access is locked",
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Tap the lock icon on a navigation pill above to grant permission to access files in /Music.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

/**
 * View displayed when the user taps a locked navigation pill or its lock icon in the Music Player,
 * asking for permission to access files in `/Music` and launching the Android system directory
 * access prompt when the user taps "Allow", styled to match the Gallery and Audio Recorder tools.
 */
@Composable
internal fun MusicFolderPermissionRequestView(
  folder: MusicFolder,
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
      .testTag("folder_permission_view"),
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
        text = "Allow access to files in ${folder.folderPath}?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("folder_permission_title"),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Music Player needs permission to access files in ${folder.folderPath} (${folder.folderName}) to browse and play songs in this location.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("folder_permission_message"),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Button(
        onClick = onAllowAccess,
        shape = CircleShape,
        modifier = Modifier.testTag("allow_folder_permission_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Allow")
      }
    }
  }
}

internal fun LazyListState.isItemFullyVisible(index: Int): Boolean {
  val info = layoutInfo
  val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
  return item.offset >= info.viewportStartOffset &&
    (item.offset + item.size) <= info.viewportEndOffset
}

internal fun LazyGridState.isItemFullyVisible(index: Int): Boolean {
  val info = layoutInfo
  val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
  return item.offset.y >= info.viewportStartOffset &&
    (item.offset.y + item.size.height) <= info.viewportEndOffset
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicLibraryRescanPullToRefreshBox(
  isRefreshing: Boolean,
  onRescan: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val density = LocalDensity.current
  val pullThresholdPx = with(density) { 44.dp.toPx() }
  var lastRefreshTimeMs by remember { mutableLongStateOf(0L) }
  var accumulatedPullPx by remember { mutableFloatStateOf(0f) }
  val currentOnRescan by rememberUpdatedState(onRescan)

  fun triggerRescan() {
    val now = System.currentTimeMillis()
    if (now - lastRefreshTimeMs >= 120L) {
      lastRefreshTimeMs = now
      currentOnRescan()
    }
  }

  val pullNestedScrollConnection = remember(pullThresholdPx) {
    object : NestedScrollConnection {
      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
          accumulatedPullPx += available.y
        } else if (consumed.y < 0f) {
          accumulatedPullPx = 0f
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
        if (accumulatedPullPx >= pullThresholdPx) {
          accumulatedPullPx = 0f
          triggerRescan()
        } else {
          accumulatedPullPx = 0f
        }
        return androidx.compose.ui.unit.Velocity.Zero
      }
    }
  }

  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = { triggerRescan() },
    modifier = modifier
      .fillMaxSize()
      .nestedScroll(pullNestedScrollConnection)
      .testTag(testTag),
    content = content,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun HomeTabContent(
  playlists: List<MusicPlaylist>,
  pinnedPlaylistIds: List<String> = emptyList(),
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrackId: String?,
  isPlaying: Boolean,
  refreshGeneration: Int = 0,
  onRefresh: () -> Unit,
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  onSelectPlaylist: (MusicPlaylist) -> Unit,
  onPlayPlaylist: (MusicPlaylist) -> Unit,
  onTogglePinPlaylist: (MusicPlaylist) -> Unit = {},
  onDeletePlaylist: (MusicPlaylist) -> Unit = {},
) {
  val pinnedIdSet = remember(pinnedPlaylistIds) { pinnedPlaylistIds.toSet() }
  val pinnedInViewCount = remember(playlists, pinnedIdSet) { playlists.count { it.id in pinnedIdSet } }
  val homeBannerText = remember(playlists.size, pinnedInViewCount) {
    if (pinnedInViewCount > 0) {
      "Made for You • $pinnedInViewCount pinned • ${playlists.size} mixes & picks • Pull to refresh"
    } else {
      "Made for You • ${playlists.size} dynamic mixes & picks • Pull to refresh"
    }
  }
  val density = LocalDensity.current
  val pullThresholdPx = with(density) { 44.dp.toPx() }
  var lastRefreshTimeMs by remember { mutableLongStateOf(0L) }
  var accumulatedPullPx by remember { mutableFloatStateOf(0f) }
  val currentOnRefresh by rememberUpdatedState(onRefresh)

  fun triggerPullRefresh() {
    val now = System.currentTimeMillis()
    if (now - lastRefreshTimeMs >= 120L) {
      lastRefreshTimeMs = now
      currentOnRefresh()
    }
  }

  val pullNestedScrollConnection = remember(pullThresholdPx) {
    object : NestedScrollConnection {
      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
          accumulatedPullPx += available.y
        } else if (consumed.y < 0f) {
          accumulatedPullPx = 0f
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
        if (accumulatedPullPx >= pullThresholdPx) {
          accumulatedPullPx = 0f
          triggerPullRefresh()
        } else {
          accumulatedPullPx = 0f
        }
        return androidx.compose.ui.unit.Velocity.Zero
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .testTag("music_home_tab_content"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
    ) {
      // Quick Action Row: Play All, Shuffle, Refresh Mixes
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = onPlayAll,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("music_play_all_button"),
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Play All", style = MaterialTheme.typography.labelMedium)
        }

        OutlinedButton(
          onClick = onShuffleAll,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("music_shuffle_all_button"),
        ) {
          Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Shuffle", style = MaterialTheme.typography.labelMedium)
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
          onClick = onRefresh,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier.testTag("music_home_refresh_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh mixes",
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Refresh", style = MaterialTheme.typography.labelMedium)
        }
      }

      PullToRefreshBox(
        isRefreshing = false,
        onRefresh = { triggerPullRefresh() },
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .nestedScroll(pullNestedScrollConnection)
          .testTag("home_pull_to_refresh"),
      ) {
        if (playlists.isEmpty()) {
          EmptyMusicState(
            message = "No mixes match your search — pull down to refresh your dynamic Home feed",
          )
        } else if (viewMode == MusicViewMode.LIST) {
          LazyColumn(
            modifier = Modifier
              .fillMaxSize()
              .testTag("home_list_view"),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
          item(key = "home_mixes_banner") {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("home_mixes_header"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = homeBannerText,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }

          itemsIndexed(playlists, key = { idx, it -> "${it.id}_${refreshGeneration}_$idx" }) { index, playlist ->
            val isActive = playlist.containsTrack(currentTrackId)
            val isPinned = playlist.id in pinnedIdSet
            val selection = LocalMusicSelectionController.current
            val selectionKey = "playlist:${playlist.id}"
            val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
            val itemActions = LocalMusicItemActions.current
            val isUserEditable = !playlist.isBuiltIn && !playlist.isGeneratedHomeMix && !MusicPlayerEngine.isProtectedPlaylistId(playlist.id)
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (isItemSelected || isActive) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
              ),
              border = BorderStroke(
                width = if (isItemSelected) 1.5.dp else 1.dp,
                color = if (isItemSelected) MaterialTheme.colorScheme.primary
                else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                else if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                  onClick = {
                    if (selection.isSelectionMode) {
                      selection.onToggleSelection(selectionKey)
                    } else {
                      onSelectPlaylist(playlist)
                    }
                  },
                  onLongClick = { selection.onLongPressSelect(selectionKey) },
                )
                .semantics { selected = isItemSelected || isActive }
                .testTag("home_playlist_item_$index"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp)
                  .testTag("playlist_item_${playlist.name}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (selection.isSelectionMode) {
                  Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Checkbox(
                      checked = isItemSelected,
                      onCheckedChange = { selection.onToggleSelection(selectionKey) },
                      modifier = Modifier.testTag("select_checkbox_$selectionKey"),
                    )
                  }
                } else {
                  TrackArtworkThumbnail(
                    track = playlist.representativeTrack,
                    size = 56.dp,
                    shape = RoundedCornerShape(12.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = playlist.summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                IconButton(
                  onClick = { onTogglePinPlaylist(playlist) },
                  modifier = Modifier
                    .size(34.dp)
                    .testTag("pin_playlist_${playlist.id}"),
                ) {
                  Icon(
                    imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (isPinned) "Unpin ${playlist.name}" else "Pin ${playlist.name} to top",
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
                FilledIconButton(
                  onClick = { onPlayPlaylist(playlist) },
                  shape = CircleShape,
                  modifier = Modifier
                    .size(36.dp)
                    .testTag("play_playlist_${playlist.name}"),
                  colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                  ),
                ) {
                  Icon(
                    imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                    contentDescription = "Play ${playlist.name}",
                    modifier = Modifier.size(18.dp),
                  )
                }
                MusicCollectionContextMenuButton(
                  collectionTitle = playlist.name,
                  tracks = playlist.tracks,
                  moreButtonTestTag = "playlist_more_${playlist.name}",
                  menuTestTag = "playlist_menu_${playlist.name}",
                  isPinned = isPinned,
                  onTogglePin = { onTogglePinPlaylist(playlist) },
                  onPlay = { onPlayPlaylist(playlist) },
                  onRenamePlaylist = if (isUserEditable) {
                    { itemActions.onRenamePlaylist(playlist) }
                  } else null,
                  onDeletePlaylist = if (isUserEditable) {
                    { onDeletePlaylist(playlist) }
                  } else null,
                )
              }
            }
          }
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(cardsPerRow),
          modifier = Modifier
            .fillMaxSize()
            .testTag("home_card_view"),
          contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "home_mixes_banner") {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("home_mixes_header"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = homeBannerText,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  fontWeight = FontWeight.Medium,
                )
              }
            }
          }

          gridItemsIndexed(playlists, key = { idx, it -> "${it.id}_${refreshGeneration}_$idx" }) { index, playlist ->
            val isActive = playlist.containsTrack(currentTrackId)
            val isPinned = playlist.id in pinnedIdSet
            val selection = LocalMusicSelectionController.current
            val selectionKey = "playlist:${playlist.id}"
            val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
            val itemActions = LocalMusicItemActions.current
            val isUserEditable = !playlist.isBuiltIn && !playlist.isGeneratedHomeMix && !MusicPlayerEngine.isProtectedPlaylistId(playlist.id)
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (isItemSelected || isActive) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
              ),
              border = BorderStroke(
                width = if (isItemSelected) 1.5.dp else 1.dp,
                color = if (isItemSelected) MaterialTheme.colorScheme.primary
                else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                else if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                  onClick = {
                    if (selection.isSelectionMode) {
                      selection.onToggleSelection(selectionKey)
                    } else {
                      onSelectPlaylist(playlist)
                    }
                  },
                  onLongClick = { selection.onLongPressSelect(selectionKey) },
                )
                .semantics { selected = isItemSelected || isActive }
                .testTag("home_playlist_item_$index"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(10.dp)
                  .testTag("playlist_item_${playlist.name}"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .clip(RoundedCornerShape(12.dp)),
                ) {
                  TrackArtworkBanner(
                    track = playlist.representativeTrack,
                    modifier = Modifier.fillMaxSize(),
                  )
                  if (selection.isSelectionMode) {
                    Checkbox(
                      checked = isItemSelected,
                      onCheckedChange = { selection.onToggleSelection(selectionKey) },
                      modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .testTag("select_checkbox_$selectionKey"),
                    )
                  } else {
                    val timeBadgeShape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(8.dp)
                    Surface(
                      shape = timeBadgeShape,
                      color = Color.Black.copy(alpha = 0.55f),
                      modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .testTag("playlist_time_badge_${playlist.name}"),
                    ) {
                      Text(
                        text = playlist.totalDurationFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                  IconButton(
                    onClick = { onTogglePinPlaylist(playlist) },
                    colors = IconButtonDefaults.iconButtonColors(
                      containerColor = ArtworkOverlayButtonBackground,
                    ),
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(6.dp)
                      .size(30.dp)
                      .testTag("pin_playlist_${playlist.id}"),
                  ) {
                    Icon(
                      imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                      contentDescription = if (isPinned) "Unpin ${playlist.name}" else "Pin ${playlist.name} to top",
                      tint = if (isPinned) MaterialTheme.colorScheme.primary else Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  MusicCollectionContextMenuButton(
                    collectionTitle = playlist.name,
                    tracks = playlist.tracks,
                    moreButtonTestTag = "playlist_more_${playlist.name}",
                    menuTestTag = "playlist_menu_${playlist.name}",
                    isPinned = isPinned,
                    onTogglePin = { onTogglePinPlaylist(playlist) },
                    onPlay = { onPlayPlaylist(playlist) },
                    onRenamePlaylist = if (isUserEditable) {
                      { itemActions.onRenamePlaylist(playlist) }
                    } else null,
                    onDeletePlaylist = if (isUserEditable) {
                      { onDeletePlaylist(playlist) }
                    } else null,
                    tint = Color.White,
                    containerColor = ArtworkOverlayButtonBackground,
                    modifier = Modifier
                      .align(Alignment.BottomStart)
                      .padding(6.dp),
                  )
                  FilledIconButton(
                    onClick = { onPlayPlaylist(playlist) },
                    shape = CircleShape,
                    modifier = Modifier
                      .align(Alignment.BottomEnd)
                      .padding(6.dp)
                      .size(30.dp)
                      .testTag("play_playlist_${playlist.name}"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                      containerColor = ArtworkOverlayButtonBackground,
                      contentColor = Color.White,
                    ),
                  ) {
                    Icon(
                      imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                      contentDescription = "Play ${playlist.name}",
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
                Text(
                  text = playlist.name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = playlist.summaryText,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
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

/**
 * Masks the left and right ends of a horizontally scrollable pill row so overflowing items
 * smoothly fade out at the ends when there are too many apps to fit inside the rounded pill bar.
 *
 * Place this modifier BEFORE `.horizontalScroll(scrollState)` so the fade masks remain anchored
 * to the viewport ends while the content scrolls.
 */
internal fun Modifier.fadingHorizontalScrollEdges(
  scrollState: ScrollState,
  fadeWidth: Dp = 24.dp,
): Modifier = this
  .graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
  }
  .drawWithContent {
    drawContent()
    val maxScroll = scrollState.maxValue
    if (maxScroll > 0 && size.width > 0f) {
      val fadeWidthPx = fadeWidth.toPx().coerceAtMost(size.width * 0.35f)
      if (fadeWidthPx > 0f) {
        val leftFadeFraction = (scrollState.value.toFloat() / fadeWidthPx).coerceIn(0f, 1f)
        val rightFadeFraction = ((maxScroll - scrollState.value).toFloat() / fadeWidthPx).coerceIn(0f, 1f)
        val leftStop = ((fadeWidthPx * leftFadeFraction) / size.width).coerceIn(0f, 0.45f)
        val rightStop = (1f - ((fadeWidthPx * rightFadeFraction) / size.width)).coerceIn(0.55f, 1f)

        drawRect(
          brush = Brush.horizontalGradient(
            0f to if (leftFadeFraction > 0.01f) Color.Transparent else Color.Black,
            leftStop to Color.Black,
            rightStop to Color.Black,
            1f to if (rightFadeFraction > 0.01f) Color.Transparent else Color.Black,
          ),
          blendMode = BlendMode.DstIn,
        )
      }
    }
  }

@Composable
internal fun PreferredMusicAppIconBadge(
  app: PreferredMusicAppLink,
  size: Dp,
  modifier: Modifier = Modifier,
  shape: Shape = CircleShape,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val density = LocalDensity.current
  val iconSizePx = remember(size, density) {
    with(density) { (size * 2f).roundToPx().coerceIn(48, 192) }
  }
  val cachedBitmap = remember(app.packageName, isInspection) {
    if (isInspection || app.packageName.isBlank()) {
      null
    } else {
      MusicPlayerEngine.getCachedPreferredMusicAppIconBitmap(app.packageName)?.asImageBitmap()
    }
  }
  val loadedIcon by produceState<ImageBitmap?>(
    initialValue = cachedBitmap,
    key1 = app.packageName,
    key2 = isInspection,
  ) {
    if (isInspection || app.packageName.isBlank()) {
      value = null
      return@produceState
    }
    if (value != null) return@produceState
    value = withContext(Dispatchers.IO) {
      MusicPlayerEngine.loadPreferredMusicAppIconBitmap(
        context = context,
        packageName = app.packageName,
        sizePx = iconSizePx,
      )?.asImageBitmap()
    }
  }

  val appAccent = Color(0xFF000000 or (app.accentRgb.toLong() and 0xFFFFFFL))
  val onSurfaceLuminance =
    MaterialTheme.colorScheme.onSurface.red * 0.299f +
      MaterialTheme.colorScheme.onSurface.green * 0.587f +
      MaterialTheme.colorScheme.onSurface.blue * 0.114f
  val darkBadgeText = if (onSurfaceLuminance < 0.5f) {
    MaterialTheme.colorScheme.onSurface
  } else {
    MaterialTheme.colorScheme.inverseOnSurface
  }
  val lightBadgeText = if (onSurfaceLuminance >= 0.5f) {
    MaterialTheme.colorScheme.onSurface
  } else {
    MaterialTheme.colorScheme.inverseOnSurface
  }
  val isBrightAccent =
    appAccent.red * 0.299f + appAccent.green * 0.587f + appAccent.blue * 0.114f > 0.6f

  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(if (loadedIcon != null) Color.Transparent else appAccent),
    contentAlignment = Alignment.Center,
  ) {
    val bitmap = loadedIcon
    if (bitmap != null) {
      Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Text(
        text = app.label.trim().take(1).uppercase(),
        style = if (size >= 36.dp) {
          MaterialTheme.typography.titleSmall
        } else {
          MaterialTheme.typography.labelLarge
        },
        fontWeight = FontWeight.Bold,
        color = if (isBrightAccent) darkBadgeText else lightBadgeText,
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomePreferredMusicAppsFloatingBar(
  preferredApps: List<PreferredMusicAppLink>,
  activeExternalMedia: SystemMediaPlayingInfo? = null,
  onOpenAddAppDialog: () -> Unit,
  onLaunchApp: (PreferredMusicAppLink) -> Unit,
  onMoveApp: (String, Int) -> Unit = { _, _ -> },
  onRemoveApp: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val hexagonEnabled = currentHexagonIconButtons()
  val haptic = LocalHapticFeedback.current
  var menuAppId by remember { mutableStateOf<String?>(null) }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Surface(
      shape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      border = BorderStroke(
        width = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
      ),
      modifier = Modifier
        .wrapContentWidth()
        .testTag("music_home_floating_app_bar"),
    ) {
      if (preferredApps.isEmpty()) {
        Row(
          modifier = Modifier
            .clickable(onClick = onOpenAddAppDialog)
            .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
            .testTag("music_home_empty_apps_prompt"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer)
              .clickable(onClick = onOpenAddAppDialog)
              .testTag("music_home_add_app_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Add preferred music app",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = "Add music apps",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      } else {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier
              .weight(1f, fill = false)
              .fadingHorizontalScrollEdges(
                scrollState = scrollState,
                fadeWidth = 20.dp,
              )
              .horizontalScroll(scrollState)
              .testTag("music_home_apps_scroll_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            preferredApps.forEachIndexed { index, app ->
              val isActiveApp = activeExternalMedia != null && (
                (app.packageName.isNotBlank() &&
                  activeExternalMedia.sourcePackage.equals(app.packageName, ignoreCase = true)) ||
                  (app.label.isNotBlank() &&
                    activeExternalMedia.sourceAppName.equals(app.label, ignoreCase = true))
                )
              val isActivelyPlaying = isActiveApp && activeExternalMedia.isPlaying
              val ringColor by animateColorAsState(
                targetValue = when {
                  isActivelyPlaying -> MaterialTheme.colorScheme.primary
                  isActiveApp -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                  else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                },
                label = "preferred_app_ring_color",
              )

              Box(contentAlignment = Alignment.Center) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                      onClick = { onLaunchApp(app) },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuAppId = app.id
                      },
                    )
                    .semantics {
                      contentDescription = when {
                        isActivelyPlaying -> "${app.label}, playing"
                        isActiveApp -> "${app.label}, paused"
                        else -> app.label
                      }
                    }
                    .testTag("music_home_app_chip_${app.id}"),
                  contentAlignment = Alignment.Center,
                ) {
                  Box(
                    modifier = Modifier
                      .size(if (isActiveApp) 42.dp else 38.dp)
                      .border(
                        width = if (isActiveApp) 2.dp else 1.dp,
                        color = ringColor,
                        shape = CircleShape,
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    PreferredMusicAppIconBadge(
                      app = app,
                      size = if (isActiveApp) 36.dp else 38.dp,
                      shape = CircleShape,
                    )
                  }

                  if (isActiveApp) {
                    Box(
                      modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(
                          if (isActivelyPlaying) {
                            MaterialTheme.colorScheme.primary
                          } else {
                            MaterialTheme.colorScheme.secondaryContainer
                          },
                        )
                        .testTag("music_home_app_playing_indicator_${app.id}"),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = if (isActivelyPlaying) Icons.Default.GraphicEq else Icons.Default.Pause,
                        contentDescription = if (isActivelyPlaying) "Playing" else "Paused",
                        tint = if (isActivelyPlaying) {
                          MaterialTheme.colorScheme.onPrimary
                        } else {
                          MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.size(10.dp),
                      )
                    }
                  }
                }

                DropdownMenu(
                  expanded = menuAppId == app.id,
                  onDismissRequest = { menuAppId = null },
                  shape = RoundedCornerShape(16.dp),
                  containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  modifier = Modifier.testTag("music_home_app_menu_${app.id}"),
                ) {
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = "Open ${app.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                    },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                    onClick = {
                      menuAppId = null
                      onLaunchApp(app)
                    },
                    modifier = Modifier.testTag("music_home_app_open_${app.id}"),
                  )
                  if (index > 0) {
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = "Move left",
                          style = MaterialTheme.typography.bodyMedium,
                        )
                      },
                      leadingIcon = {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                      },
                      onClick = {
                        menuAppId = null
                        onMoveApp(app.id, -1)
                      },
                      modifier = Modifier.testTag("music_home_app_move_left_${app.id}"),
                    )
                  }
                  if (index < preferredApps.lastIndex) {
                    DropdownMenuItem(
                      text = {
                        Text(
                          text = "Move right",
                          style = MaterialTheme.typography.bodyMedium,
                        )
                      },
                      leadingIcon = {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                          contentDescription = null,
                          modifier = Modifier.size(18.dp),
                        )
                      },
                      onClick = {
                        menuAppId = null
                        onMoveApp(app.id, 1)
                      },
                      modifier = Modifier.testTag("music_home_app_move_right_${app.id}"),
                    )
                  }
                  HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                  )
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = "Remove",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                      )
                    },
                    leadingIcon = {
                      Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                    onClick = {
                      menuAppId = null
                      onRemoveApp(app.id)
                    },
                    modifier = Modifier.testTag("music_home_app_remove_${app.id}"),
                  )
                }
              }
            }
          }

          VerticalDivider(
            modifier = Modifier.height(22.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          )

          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .clickable(onClick = onOpenAddAppDialog)
              .testTag("music_home_add_app_button"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add preferred music app",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun PreferredMusicAppPickerFullScreenView(
  selectedApps: List<PreferredMusicAppLink>,
  onToggleApp: (PreferredMusicAppLink) -> Unit,
  onAddCustomApp: (PreferredMusicAppLink) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val lifecycleOwner = LocalLifecycleOwner.current
  var isCustomPickerMode by rememberSaveable { mutableStateOf(false) }
  var isSystemMediaListenerEnabled by remember(context, isInspection) {
    mutableStateOf(
      if (isInspection) true else MusicPlayerEngine.isSystemMediaListenerEnabled(context)
    )
  }
  DisposableEffect(lifecycleOwner, context, isInspection) {
    if (isInspection) {
      onDispose {}
    } else {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          isSystemMediaListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(context)
          MusicPlayerEngine.syncExternalSystemMediaSessions(context)
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }
  }

  BackHandler {
    if (isCustomPickerMode) {
      isCustomPickerMode = false
    } else {
      onDismiss()
    }
  }

  val popularApps = remember(context, isInspection) {
    MusicPlayerEngine.discoverPopularStreamingApps(
      context = if (isInspection) null else context,
    )
  }
  val customInstalledApps = remember(context, isInspection, isCustomPickerMode) {
    if (!isCustomPickerMode) {
      emptyList()
    } else {
      MusicPlayerEngine.discoverCustomPickerInstalledApps(
        context = if (isInspection) null else context,
      )
    }
  }

  Surface(
    color = MaterialTheme.colorScheme.background,
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {},
      )
      .testTag("music_preferred_app_picker_dialog"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .toolboxScreenBackground(MaterialTheme.colorScheme.background)
        .navigationBarsPadding()
        .imePadding(),
    ) {
      ToolboxTopBar(
        title = if (isCustomPickerMode) "Custom App" else "Preferred Music Apps",
        subtext = if (isCustomPickerMode) {
          "Choose any installed app"
        } else {
          "Choose apps shown on the Home tab"
        },
        icon = Icons.Default.Headphones,
        onNavigateBack = {
          if (isCustomPickerMode) {
            isCustomPickerMode = false
          } else {
            onDismiss()
          }
        },
        additionalBackButtonTestTag = if (isCustomPickerMode) "music_custom_picker_back_button" else null,
        actions = {
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(36.dp)
              .testTag("music_app_picker_done_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Done",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        },
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      if (!isSystemMediaListenerEnabled && !isCustomPickerMode) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("music_app_picker_listener_permission_banner"),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
          border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Grant Notification Access to show playing songs in the Music Player",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            )
            OutlinedButton(
              onClick = {
                MusicPlayerEngine.openSystemMediaListenerSettings(context)
              },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
              modifier = Modifier
                .height(28.dp)
                .testTag("music_app_picker_grant_access_button"),
            ) {
              Text(
                text = "Grant Access",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      if (!isCustomPickerMode) {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .testTag("music_app_picker_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(popularApps, key = { it.id }) { app ->
            val isAdded = selectedApps.any {
              it.id == app.id || (app.packageName.isNotBlank() && it.packageName == app.packageName)
            }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (isAdded) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
              border = BorderStroke(
                width = if (isAdded) 1.5.dp else 1.dp,
                color = if (isAdded) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                },
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleApp(app) }
                .testTag("music_app_picker_option_${app.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PreferredMusicAppIconBadge(
                  app = app,
                  size = 36.dp,
                  shape = CircleShape,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = app.packageName.ifBlank { app.webUrl },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                  contentDescription = if (isAdded) "Added" else "Add ${app.label}",
                  tint = if (isAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }

          // Custom App option at the end of the installed streaming apps list
          item(key = "custom_app_picker_option") {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
              border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  isCustomPickerMode = true
                }
                .testTag("music_app_picker_custom_option"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Custom App",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text = "Choose any installed app",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = "Open custom app picker",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      } else {
        // Custom Picker View: Choose any installed app on the device
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .testTag("music_custom_installed_apps_list"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(customInstalledApps, key = { it.id }) { app ->
            val isAdded = selectedApps.any {
              it.id == app.id || (app.packageName.isNotBlank() && it.packageName == app.packageName)
            }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (isAdded) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
              border = BorderStroke(
                width = if (isAdded) 1.5.dp else 1.dp,
                color = if (isAdded) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                },
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onToggleApp(app)
                }
                .testTag("music_custom_installed_option_${app.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                PreferredMusicAppIconBadge(
                  app = app,
                  size = 36.dp,
                  shape = CircleShape,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Icon(
                  imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                  contentDescription = if (isAdded) "Added" else "Add ${app.label}",
                  tint = if (isAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ArtistsTabContent(
  artists: List<MusicArtist>,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrack: MusicTrack? = null,
  currentArtistName: String?,
  isPlaying: Boolean,
  favoriteArtists: Set<String> = emptySet(),
  showFavoritesOnly: Boolean = false,
  sectionFocusVersion: Int = 0,
  onToggleFavoritesOnly: () -> Unit = {},
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  onSelectArtist: (MusicArtist) -> Unit,
  onPlayArtist: (MusicArtist) -> Unit,
  onToggleFavoriteArtist: (MusicArtist) -> Unit = {},
) {
  val focusedIndex = remember(artists, currentTrack?.id, currentArtistName) {
    MusicPlayerEngine.resolveFocusedArtistIndex(
      artists = artists,
      currentTrack = currentTrack,
      currentArtistName = currentArtistName,
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Quick Action Row: Play All, Shuffle, Favorites Filter
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(
        onClick = onPlayAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_play_all_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Play All", style = MaterialTheme.typography.labelMedium)
      }

      OutlinedButton(
        onClick = onShuffleAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_shuffle_all_button"),
      ) {
        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Shuffle", style = MaterialTheme.typography.labelMedium)
      }

      Spacer(modifier = Modifier.weight(1f))

      OutlinedButton(
        onClick = onToggleFavoritesOnly,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = if (showFavoritesOnly) {
          ButtonDefaults.filledTonalButtonColors()
        } else {
          ButtonDefaults.outlinedButtonColors()
        },
        border = if (showFavoritesOnly) {
          null
        } else {
          ButtonDefaults.outlinedButtonBorder(enabled = true)
        },
        modifier = Modifier
          .semantics { selected = showFavoritesOnly }
          .testTag("music_favorites_filter_chip"),
      ) {
        Icon(
          imageVector = if (showFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Favorites", style = MaterialTheme.typography.labelMedium)
      }
    }

    if (artists.isEmpty()) {
      EmptyMusicState(
        message = if (showFavoritesOnly) "No favorite artists yet" else "No artists match your search",
      )
      return
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedIndex, artists.size) {
        if (focusedIndex in artists.indices && !listState.isItemFullyVisible(focusedIndex)) {
          listState.scrollToItem(focusedIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .testTag("artist_list_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        itemsIndexed(artists, key = { _, it -> it.name }) { index, artist ->
          val isActive = index == focusedIndex ||
            (currentArtistName != null && currentArtistName.equals(artist.name, ignoreCase = true))
          val isFavorite = MusicPlayerEngine.isArtistFavorite(artist, favoriteArtists)
          val selection = LocalMusicSelectionController.current
          val selectionKey = "artist:${artist.name}"
          val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isItemSelected || isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
            ),
            border = BorderStroke(
              width = if (isItemSelected) 1.5.dp else 1.dp,
              color = if (isItemSelected) MaterialTheme.colorScheme.primary
              else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (selection.isSelectionMode) {
                    selection.onToggleSelection(selectionKey)
                  } else {
                    onSelectArtist(artist)
                  }
                },
                onLongClick = { selection.onLongPressSelect(selectionKey) },
              )
              .semantics { selected = isItemSelected || isActive }
              .testTag("artist_item_${artist.name}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (selection.isSelectionMode) {
                Box(
                  modifier = Modifier.size(52.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Checkbox(
                    checked = isItemSelected,
                    onCheckedChange = { selection.onToggleSelection(selectionKey) },
                    modifier = Modifier.testTag("select_checkbox_$selectionKey"),
                  )
                }
              } else {
                TrackArtworkThumbnail(
                  track = artist.representativeTrack,
                  size = 52.dp,
                  shape = CircleShape,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = artist.name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${artist.summaryText} • ${artist.genres.joinToString(", ")}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = { onToggleFavoriteArtist(artist) },
                modifier = Modifier
                  .size(34.dp)
                  .testTag("favorite_artist_${artist.name}"),
              ) {
                Icon(
                  imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                  contentDescription = if (isFavorite) "Remove ${artist.name} from favorites" else "Add ${artist.name} to favorites",
                  tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
              FilledIconButton(
                onClick = { onPlayArtist(artist) },
                shape = CircleShape,
                modifier = Modifier
                  .size(36.dp)
                  .testTag("play_artist_${artist.name}"),
                colors = IconButtonDefaults.filledIconButtonColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                ),
              ) {
                Icon(
                  imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                  contentDescription = "Play ${artist.name}",
                  modifier = Modifier.size(18.dp),
                )
              }
              val itemActions = LocalMusicItemActions.current
              MusicCollectionContextMenuButton(
                collectionTitle = artist.name,
                tracks = artist.tracks,
                moreButtonTestTag = "artist_more_${artist.name}",
                menuTestTag = "artist_menu_${artist.name}",
                isFavorite = isFavorite,
                onToggleFavorite = { onToggleFavoriteArtist(artist) },
                onPlay = { onPlayArtist(artist) },
                onMix = { itemActions.onPlayMix(MusicMixSeed.Artist(artist)) },
                onRenamePlaylist = { itemActions.onRenameArtist(artist) },
                onDeletePlaylist = { itemActions.onDeleteArtist(artist) },
              )
            }
          }
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedIndex, artists.size) {
        if (focusedIndex in artists.indices && !gridState.isItemFullyVisible(focusedIndex)) {
          gridState.scrollToItem(focusedIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier
          .fillMaxSize()
          .testTag("artist_card_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        gridItemsIndexed(artists, key = { _, it -> it.name }) { index, artist ->
          val isActive = index == focusedIndex ||
            (currentArtistName != null && currentArtistName.equals(artist.name, ignoreCase = true))
          val isFavorite = MusicPlayerEngine.isArtistFavorite(artist, favoriteArtists)
          val selection = LocalMusicSelectionController.current
          val selectionKey = "artist:${artist.name}"
          val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isItemSelected || isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
            ),
            border = BorderStroke(
              width = if (isItemSelected) 1.5.dp else 1.dp,
              color = if (isItemSelected) MaterialTheme.colorScheme.primary
              else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (selection.isSelectionMode) {
                    selection.onToggleSelection(selectionKey)
                  } else {
                    onSelectArtist(artist)
                  }
                },
                onLongClick = { selection.onLongPressSelect(selectionKey) },
              )
              .semantics { selected = isItemSelected || isActive }
              .testTag("artist_item_${artist.name}"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(96.dp),
              ) {
                TrackArtworkThumbnail(
                  track = artist.representativeTrack,
                  size = 96.dp,
                  shape = CircleShape,
                  modifier = Modifier.align(Alignment.Center),
                )
                if (selection.isSelectionMode) {
                  Checkbox(
                    checked = isItemSelected,
                    onCheckedChange = { selection.onToggleSelection(selectionKey) },
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .testTag("select_checkbox_$selectionKey"),
                  )
                }
                IconButton(
                  onClick = { onToggleFavoriteArtist(artist) },
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = ArtworkOverlayButtonBackground,
                  ),
                  modifier = Modifier
                    .size(30.dp)
                    .align(Alignment.TopEnd)
                    .testTag("favorite_artist_${artist.name}"),
                ) {
                  Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = if (isFavorite) "Remove ${artist.name} from favorites" else "Add ${artist.name} to favorites",
                    tint = if (isFavorite) MusicFavoriteHeartColor else Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
                val itemActions = LocalMusicItemActions.current
                MusicCollectionContextMenuButton(
                  collectionTitle = artist.name,
                  tracks = artist.tracks,
                  moreButtonTestTag = "artist_more_${artist.name}",
                  menuTestTag = "artist_menu_${artist.name}",
                  isFavorite = isFavorite,
                  onToggleFavorite = { onToggleFavoriteArtist(artist) },
                  onPlay = { onPlayArtist(artist) },
                  onMix = { itemActions.onPlayMix(MusicMixSeed.Artist(artist)) },
                  onRenamePlaylist = { itemActions.onRenameArtist(artist) },
                  onDeletePlaylist = { itemActions.onDeleteArtist(artist) },
                  tint = Color.White,
                  containerColor = ArtworkOverlayButtonBackground,
                  modifier = Modifier.align(Alignment.BottomStart),
                )
                FilledIconButton(
                  onClick = { onPlayArtist(artist) },
                  shape = CircleShape,
                  modifier = Modifier
                    .size(30.dp)
                    .align(Alignment.BottomEnd)
                    .testTag("play_artist_${artist.name}"),
                  colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ArtworkOverlayButtonBackground,
                    contentColor = Color.White,
                  ),
                ) {
                  Icon(
                    imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                    contentDescription = "Play ${artist.name}",
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
              )
              Text(
                text = artist.summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Collapsible section header displaying a group title (Album, Artist, Genre, or Year) with item count badge
 * and expand/collapse chevron in the Songs and Albums views, styled like the Files tool.
 */
@Composable
internal fun MusicGroupHeader(
  title: String,
  count: Int,
  isCollapsed: Boolean = false,
  onToggleCollapse: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val rotationState by animateFloatAsState(
    targetValue = if (isCollapsed) -90f else 0f,
    label = "music_group_expand_rotation",
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("music_group_header_${title.lowercase(Locale.ROOT).replace(" ", "_")}"),
    shape = RoundedCornerShape(8.dp),
    color = Color.Transparent,
    onClick = onToggleCollapse,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        ) {
          Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }

      Icon(
        imageVector = Icons.Default.ExpandMore,
        contentDescription = if (isCollapsed) "Expand $title" else "Collapse $title",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .size(20.dp)
          .rotate(rotationState),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AlbumsTabContent(
  albums: List<MusicAlbum>,
  groupOption: MusicGroupOption = MusicGroupOption.NONE,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrack: MusicTrack? = null,
  currentAlbumName: String?,
  isPlaying: Boolean,
  favoriteAlbums: Set<String> = emptySet(),
  showFavoritesOnly: Boolean = false,
  sectionFocusVersion: Int = 0,
  onToggleFavoritesOnly: () -> Unit = {},
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  onSelectAlbum: (MusicAlbum) -> Unit,
  onPlayAlbum: (MusicAlbum) -> Unit,
  onToggleFavoriteAlbum: (MusicAlbum) -> Unit = {},
) {
  val groupedAlbums = remember(albums, groupOption) {
    MusicPlayerEngine.groupAlbums(albums, groupOption)
  }
  val displayedAlbums = remember(groupedAlbums) {
    groupedAlbums.flatMap { it.albums }
  }
  var collapsedGroupTitles by remember(groupOption) {
    mutableStateOf(setOf<String>())
  }
  val focusedAlbumIndex = remember(displayedAlbums, currentTrack?.id, currentAlbumName) {
    MusicPlayerEngine.resolveFocusedAlbumIndex(
      albums = displayedAlbums,
      currentTrack = currentTrack,
      currentAlbumName = currentAlbumName,
    )
  }
  val focusedAlbumKey = displayedAlbums.getOrNull(focusedAlbumIndex)?.key
  val focusedLazyIndex = remember(groupedAlbums, focusedAlbumKey, collapsedGroupTitles) {
    MusicPlayerEngine.resolveFocusedGroupedAlbumLazyIndex(
      groups = groupedAlbums,
      focusedAlbumKey = focusedAlbumKey,
      collapsedGroupTitles = collapsedGroupTitles,
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Quick Action Row: Play All, Shuffle, Favorites Filter
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(
        onClick = onPlayAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_play_all_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Play All", style = MaterialTheme.typography.labelMedium)
      }

      OutlinedButton(
        onClick = onShuffleAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_shuffle_all_button"),
      ) {
        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Shuffle", style = MaterialTheme.typography.labelMedium)
      }

      Spacer(modifier = Modifier.weight(1f))

      OutlinedButton(
        onClick = onToggleFavoritesOnly,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = if (showFavoritesOnly) {
          ButtonDefaults.filledTonalButtonColors()
        } else {
          ButtonDefaults.outlinedButtonColors()
        },
        border = if (showFavoritesOnly) {
          null
        } else {
          ButtonDefaults.outlinedButtonBorder(enabled = true)
        },
        modifier = Modifier
          .semantics { selected = showFavoritesOnly }
          .testTag("music_favorites_filter_chip"),
      ) {
        Icon(
          imageVector = if (showFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Favorites", style = MaterialTheme.typography.labelMedium)
      }
    }

    if (albums.isEmpty()) {
      EmptyMusicState(
        message = if (showFavoritesOnly) "No favorite albums yet" else "No albums match your search",
      )
      return
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedLazyIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedLazyIndex, displayedAlbums.size, groupOption) {
        if (focusedLazyIndex >= 0 && !listState.isItemFullyVisible(focusedLazyIndex)) {
          listState.scrollToItem(focusedLazyIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .testTag("album_list_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        groupedAlbums.forEach { group ->
          val hasHeader = group.title.isNotEmpty()
          val isCollapsed = hasHeader && group.title in collapsedGroupTitles
          if (hasHeader) {
            item(key = "header_${group.title}") {
              MusicGroupHeader(
                title = group.title,
                count = group.albums.size,
                isCollapsed = isCollapsed,
                onToggleCollapse = {
                  collapsedGroupTitles = if (isCollapsed) {
                    collapsedGroupTitles - group.title
                  } else {
                    collapsedGroupTitles + group.title
                  }
                },
              )
            }
          }
          if (!isCollapsed) {
            items(
              items = group.albums,
              key = { if (group.title.isEmpty()) "${it.name}|${it.artist}" else "${group.title}:${it.name}|${it.artist}" },
            ) { album ->
              val isActive = (focusedAlbumKey != null && album.key.equals(focusedAlbumKey, ignoreCase = true)) ||
                (currentAlbumName != null && currentAlbumName.equals(album.name, ignoreCase = true))
              val isFavorite = MusicPlayerEngine.isAlbumFavorite(album, favoriteAlbums)
              val selection = LocalMusicSelectionController.current
              val selectionKey = "album:${album.name}|${album.artist}"
              val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (isItemSelected || isActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                  },
                ),
                border = BorderStroke(
                  width = if (isItemSelected) 1.5.dp else 1.dp,
                  color = if (isItemSelected) MaterialTheme.colorScheme.primary
                  else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                  else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .combinedClickable(
                    onClick = {
                      if (selection.isSelectionMode) {
                        selection.onToggleSelection(selectionKey)
                      } else {
                        onSelectAlbum(album)
                      }
                    },
                    onLongClick = { selection.onLongPressSelect(selectionKey) },
                  )
                  .semantics { selected = isItemSelected || isActive }
                  .testTag("album_item_${album.name}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  if (selection.isSelectionMode) {
                    Box(
                      modifier = Modifier.size(56.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Checkbox(
                        checked = isItemSelected,
                        onCheckedChange = { selection.onToggleSelection(selectionKey) },
                        modifier = Modifier.testTag("select_checkbox_$selectionKey"),
                      )
                    }
                  } else {
                    TrackArtworkThumbnail(
                      track = album.representativeTrack,
                      size = 56.dp,
                      shape = RoundedCornerShape(12.dp),
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = album.name,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.SemiBold,
                      color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${album.summaryText} • ${album.year}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  IconButton(
                    onClick = { onToggleFavoriteAlbum(album) },
                    modifier = Modifier
                      .size(34.dp)
                      .testTag("favorite_album_${album.name}"),
                  ) {
                    Icon(
                      imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                      contentDescription = if (isFavorite) "Remove ${album.name} from favorites" else "Add ${album.name} to favorites",
                      tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  FilledIconButton(
                    onClick = { onPlayAlbum(album) },
                    shape = CircleShape,
                    modifier = Modifier
                      .size(36.dp)
                      .testTag("play_album_${album.name}"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                      containerColor = MaterialTheme.colorScheme.primaryContainer,
                      contentColor = MaterialTheme.colorScheme.primary,
                    ),
                  ) {
                    Icon(
                      imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                      contentDescription = "Play ${album.name}",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  val itemActions = LocalMusicItemActions.current
                  MusicCollectionContextMenuButton(
                    collectionTitle = album.name,
                    tracks = album.tracks,
                    moreButtonTestTag = "album_more_${album.name}",
                    menuTestTag = "album_menu_${album.name}",
                    isFavorite = isFavorite,
                    onToggleFavorite = { onToggleFavoriteAlbum(album) },
                    onPlay = { onPlayAlbum(album) },
                    onMix = { itemActions.onPlayMix(MusicMixSeed.Album(album)) },
                    onRenamePlaylist = { itemActions.onRenameAlbum(album) },
                    onDeletePlaylist = { itemActions.onDeleteAlbum(album) },
                  )
                }
              }
            }
          }
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedLazyIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedLazyIndex, displayedAlbums.size, groupOption) {
        if (focusedLazyIndex >= 0 && !gridState.isItemFullyVisible(focusedLazyIndex)) {
          gridState.scrollToItem(focusedLazyIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier
          .fillMaxSize()
          .testTag("album_card_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        groupedAlbums.forEach { group ->
          val hasHeader = group.title.isNotEmpty()
          val isCollapsed = hasHeader && group.title in collapsedGroupTitles
          if (hasHeader) {
            item(
              key = "header_${group.title}",
              span = { GridItemSpan(maxLineSpan) },
            ) {
              MusicGroupHeader(
                title = group.title,
                count = group.albums.size,
                isCollapsed = isCollapsed,
                onToggleCollapse = {
                  collapsedGroupTitles = if (isCollapsed) {
                    collapsedGroupTitles - group.title
                  } else {
                    collapsedGroupTitles + group.title
                  }
                },
              )
            }
          }
          if (!isCollapsed) {
            items(
              items = group.albums,
              key = { if (group.title.isEmpty()) "${it.name}|${it.artist}" else "${group.title}:${it.name}|${it.artist}" },
            ) { album ->
              val isActive = (focusedAlbumKey != null && album.key.equals(focusedAlbumKey, ignoreCase = true)) ||
                (currentAlbumName != null && currentAlbumName.equals(album.name, ignoreCase = true))
              val isFavorite = MusicPlayerEngine.isAlbumFavorite(album, favoriteAlbums)
              val selection = LocalMusicSelectionController.current
              val selectionKey = "album:${album.name}|${album.artist}"
              val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
              Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                  containerColor = if (isItemSelected || isActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                  },
                ),
                border = BorderStroke(
                  width = if (isItemSelected) 1.5.dp else 1.dp,
                  color = if (isItemSelected) MaterialTheme.colorScheme.primary
                  else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                  else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .combinedClickable(
                    onClick = {
                      if (selection.isSelectionMode) {
                        selection.onToggleSelection(selectionKey)
                      } else {
                        onSelectAlbum(album)
                      }
                    },
                    onLongClick = { selection.onLongPressSelect(selectionKey) },
                  )
                  .semantics { selected = isItemSelected || isActive }
                  .testTag("album_item_${album.name}"),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .aspectRatio(1f)
                      .clip(RoundedCornerShape(12.dp)),
                  ) {
                    TrackArtworkBanner(
                      track = album.representativeTrack,
                      modifier = Modifier.fillMaxSize(),
                    )
                    if (selection.isSelectionMode) {
                      Checkbox(
                        checked = isItemSelected,
                        onCheckedChange = { selection.onToggleSelection(selectionKey) },
                        modifier = Modifier
                          .align(Alignment.TopStart)
                          .padding(4.dp)
                          .testTag("select_checkbox_$selectionKey"),
                      )
                    }
                    IconButton(
                      onClick = { onToggleFavoriteAlbum(album) },
                      colors = IconButtonDefaults.iconButtonColors(
                        containerColor = ArtworkOverlayButtonBackground,
                      ),
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .testTag("favorite_album_${album.name}"),
                    ) {
                      Icon(
                        imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (isFavorite) "Remove ${album.name} from favorites" else "Add ${album.name} to favorites",
                        tint = if (isFavorite) MusicFavoriteHeartColor else Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                    val itemActions = LocalMusicItemActions.current
                    MusicCollectionContextMenuButton(
                      collectionTitle = album.name,
                      tracks = album.tracks,
                      moreButtonTestTag = "album_more_${album.name}",
                      menuTestTag = "album_menu_${album.name}",
                      isFavorite = isFavorite,
                      onToggleFavorite = { onToggleFavoriteAlbum(album) },
                      onPlay = { onPlayAlbum(album) },
                      onMix = { itemActions.onPlayMix(MusicMixSeed.Album(album)) },
                      onRenamePlaylist = { itemActions.onRenameAlbum(album) },
                      onDeletePlaylist = { itemActions.onDeleteAlbum(album) },
                      tint = Color.White,
                      containerColor = ArtworkOverlayButtonBackground,
                      modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                    )
                    FilledIconButton(
                      onClick = { onPlayAlbum(album) },
                      shape = CircleShape,
                      modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .testTag("play_album_${album.name}"),
                      colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ArtworkOverlayButtonBackground,
                        contentColor = Color.White,
                      ),
                    ) {
                      Icon(
                        imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                        contentDescription = "Play ${album.name}",
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Text(
                    text = album.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = album.summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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

@Composable
internal fun SongsTabContent(
  tracks: List<MusicTrack>,
  groupOption: MusicGroupOption = MusicGroupOption.NONE,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  showFavoritesOnly: Boolean,
  sectionFocusVersion: Int = 0,
  onToggleFavoritesOnly: () -> Unit,
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  onSelectTrack: (MusicTrack) -> Unit,
  onToggleFavorite: (MusicTrack) -> Unit,
) {
  val groupedTracks = remember(tracks, groupOption) {
    MusicPlayerEngine.groupTracks(tracks, groupOption)
  }
  var collapsedGroupTitles by remember(groupOption) {
    mutableStateOf(setOf<String>())
  }
  val focusedIndex = remember(groupedTracks, currentTrackId, collapsedGroupTitles) {
    MusicPlayerEngine.resolveFocusedGroupedTrackLazyIndex(
      groups = groupedTracks,
      currentTrackId = currentTrackId,
      collapsedGroupTitles = collapsedGroupTitles,
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Quick Action Row: Play All, Shuffle, Favorites Filter
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(
        onClick = onPlayAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_play_all_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Play All", style = MaterialTheme.typography.labelMedium)
      }

      OutlinedButton(
        onClick = onShuffleAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_shuffle_all_button"),
      ) {
        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Shuffle", style = MaterialTheme.typography.labelMedium)
      }

      Spacer(modifier = Modifier.weight(1f))

      OutlinedButton(
        onClick = onToggleFavoritesOnly,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = if (showFavoritesOnly) {
          ButtonDefaults.filledTonalButtonColors()
        } else {
          ButtonDefaults.outlinedButtonColors()
        },
        border = if (showFavoritesOnly) {
          null
        } else {
          ButtonDefaults.outlinedButtonBorder(enabled = true)
        },
        modifier = Modifier
          .semantics { selected = showFavoritesOnly }
          .testTag("music_favorites_filter_chip"),
      ) {
        Icon(
          imageVector = if (showFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Favorites", style = MaterialTheme.typography.labelMedium)
      }
    }

    if (tracks.isEmpty()) {
      EmptyMusicState(
        message = if (showFavoritesOnly) "No favorite songs yet" else "No songs match your search",
      )
      return
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedIndex, tracks.size, groupOption) {
        if (focusedIndex >= 0 && !listState.isItemFullyVisible(focusedIndex)) {
          listState.scrollToItem(focusedIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .testTag("song_list_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        groupedTracks.forEach { group ->
          val hasHeader = group.title.isNotEmpty()
          val isCollapsed = hasHeader && group.title in collapsedGroupTitles
          if (hasHeader) {
            item(key = "header_${group.title}") {
              MusicGroupHeader(
                title = group.title,
                count = group.tracks.size,
                isCollapsed = isCollapsed,
                onToggleCollapse = {
                  collapsedGroupTitles = if (isCollapsed) {
                    collapsedGroupTitles - group.title
                  } else {
                    collapsedGroupTitles + group.title
                  }
                },
              )
            }
          }
          if (!isCollapsed) {
            items(
              items = group.tracks,
              key = { if (group.title.isEmpty()) it.id else "${group.title}:${it.id}" },
            ) { track ->
              SongListItemCard(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                isFavorite = track.id in favoriteIds,
                onClick = { onSelectTrack(track) },
                onToggleFavorite = { onToggleFavorite(track) },
              )
            }
          }
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedIndex, tracks.size, groupOption) {
        if (focusedIndex >= 0 && !gridState.isItemFullyVisible(focusedIndex)) {
          gridState.scrollToItem(focusedIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier
          .fillMaxSize()
          .testTag("song_card_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        groupedTracks.forEach { group ->
          val hasHeader = group.title.isNotEmpty()
          val isCollapsed = hasHeader && group.title in collapsedGroupTitles
          if (hasHeader) {
            item(
              key = "header_${group.title}",
              span = { GridItemSpan(maxLineSpan) },
            ) {
              MusicGroupHeader(
                title = group.title,
                count = group.tracks.size,
                isCollapsed = isCollapsed,
                onToggleCollapse = {
                  collapsedGroupTitles = if (isCollapsed) {
                    collapsedGroupTitles - group.title
                  } else {
                    collapsedGroupTitles + group.title
                  }
                },
              )
            }
          }
          if (!isCollapsed) {
            items(
              items = group.tracks,
              key = { if (group.title.isEmpty()) it.id else "${group.title}:${it.id}" },
            ) { track ->
              SongGridItemCard(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                isFavorite = track.id in favoriteIds,
                onClick = { onSelectTrack(track) },
                onToggleFavorite = { onToggleFavorite(track) },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GenresTabContent(
  genres: List<MusicGenre>,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrack: MusicTrack? = null,
  currentGenreName: String?,
  isPlaying: Boolean,
  favoriteGenres: Set<String> = emptySet(),
  showFavoritesOnly: Boolean = false,
  sectionFocusVersion: Int = 0,
  onToggleFavoritesOnly: () -> Unit = {},
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  onSelectGenre: (MusicGenre) -> Unit,
  onPlayGenre: (MusicGenre) -> Unit,
  onToggleFavoriteGenre: (MusicGenre) -> Unit = {},
) {
  val focusedIndex = remember(genres, currentTrack?.id, currentGenreName) {
    MusicPlayerEngine.resolveFocusedGenreIndex(
      genres = genres,
      currentTrack = currentTrack,
      currentGenreName = currentGenreName,
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Quick Action Row: Play All, Shuffle, Favorites Filter
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(
        onClick = onPlayAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_play_all_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Play All", style = MaterialTheme.typography.labelMedium)
      }

      OutlinedButton(
        onClick = onShuffleAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_shuffle_all_button"),
      ) {
        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Shuffle", style = MaterialTheme.typography.labelMedium)
      }

      Spacer(modifier = Modifier.weight(1f))

      OutlinedButton(
        onClick = onToggleFavoritesOnly,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = if (showFavoritesOnly) {
          ButtonDefaults.filledTonalButtonColors()
        } else {
          ButtonDefaults.outlinedButtonColors()
        },
        border = if (showFavoritesOnly) {
          null
        } else {
          ButtonDefaults.outlinedButtonBorder(enabled = true)
        },
        modifier = Modifier
          .semantics { selected = showFavoritesOnly }
          .testTag("music_favorites_filter_chip"),
      ) {
        Icon(
          imageVector = if (showFavoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Favorites", style = MaterialTheme.typography.labelMedium)
      }
    }

    if (genres.isEmpty()) {
      EmptyMusicState(
        message = if (showFavoritesOnly) "No favorite genres yet" else "No genres match your search",
      )
      return
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedIndex, genres.size) {
        if (focusedIndex in genres.indices && !listState.isItemFullyVisible(focusedIndex)) {
          listState.scrollToItem(focusedIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .testTag("genre_list_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        itemsIndexed(genres, key = { _, it -> it.name }) { index, genre ->
          val isActive = index == focusedIndex ||
            (currentGenreName != null && currentGenreName.equals(genre.name, ignoreCase = true))
          val isFavorite = MusicPlayerEngine.isGenreFavorite(genre, favoriteGenres)
          val selection = LocalMusicSelectionController.current
          val selectionKey = "genre:${genre.name}"
          val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isItemSelected || isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
            ),
            border = BorderStroke(
              width = if (isItemSelected) 1.5.dp else 1.dp,
              color = if (isItemSelected) MaterialTheme.colorScheme.primary
              else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (selection.isSelectionMode) {
                    selection.onToggleSelection(selectionKey)
                  } else {
                    onSelectGenre(genre)
                  }
                },
                onLongClick = { selection.onLongPressSelect(selectionKey) },
              )
              .semantics { selected = isItemSelected || isActive }
              .testTag("genre_item_${genre.name}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (selection.isSelectionMode) {
                Box(
                  modifier = Modifier.size(52.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Checkbox(
                    checked = isItemSelected,
                    onCheckedChange = { selection.onToggleSelection(selectionKey) },
                    modifier = Modifier.testTag("select_checkbox_$selectionKey"),
                  )
                }
              } else {
                TrackArtworkThumbnail(
                  track = genre.representativeTrack,
                  size = 52.dp,
                  shape = RoundedCornerShape(12.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = genre.name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${genre.summaryText} • ${genre.totalDurationFormatted}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = { onToggleFavoriteGenre(genre) },
                modifier = Modifier
                  .size(34.dp)
                  .testTag("favorite_genre_${genre.name}"),
              ) {
                Icon(
                  imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                  contentDescription = if (isFavorite) "Remove ${genre.name} from favorites" else "Add ${genre.name} to favorites",
                  tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
              FilledIconButton(
                onClick = { onPlayGenre(genre) },
                shape = CircleShape,
                modifier = Modifier
                  .size(36.dp)
                  .testTag("play_genre_${genre.name}"),
                colors = IconButtonDefaults.filledIconButtonColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                ),
              ) {
                Icon(
                  imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                  contentDescription = "Play ${genre.name}",
                  modifier = Modifier.size(18.dp),
                )
              }
              val itemActions = LocalMusicItemActions.current
              MusicCollectionContextMenuButton(
                collectionTitle = genre.name,
                tracks = genre.tracks,
                moreButtonTestTag = "genre_more_${genre.name}",
                menuTestTag = "genre_menu_${genre.name}",
                isFavorite = isFavorite,
                onToggleFavorite = { onToggleFavoriteGenre(genre) },
                onPlay = { onPlayGenre(genre) },
                onMix = { itemActions.onPlayMix(MusicMixSeed.Genre(genre)) },
                onRenamePlaylist = { itemActions.onRenameGenre(genre) },
                onDeletePlaylist = { itemActions.onDeleteGenre(genre) },
              )
            }
          }
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedIndex, genres.size) {
        if (focusedIndex in genres.indices && !gridState.isItemFullyVisible(focusedIndex)) {
          gridState.scrollToItem(focusedIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier
          .fillMaxSize()
          .testTag("genre_card_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        gridItemsIndexed(genres, key = { _, it -> it.name }) { index, genre ->
          val isActive = index == focusedIndex ||
            (currentGenreName != null && currentGenreName.equals(genre.name, ignoreCase = true))
          val isFavorite = MusicPlayerEngine.isGenreFavorite(genre, favoriteGenres)
          val selection = LocalMusicSelectionController.current
          val selectionKey = "genre:${genre.name}"
          val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
          val genrePalette = remember(genre.representativeTrack?.id, genre.representativeTrack?.artworkPrimaryRgb) {
            MusicPlayerEngine.resolveTrackPalette(genre.representativeTrack)
          }
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isItemSelected || isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
            ),
            border = BorderStroke(
              width = if (isItemSelected) 1.5.dp else 1.dp,
              color = if (isItemSelected) MaterialTheme.colorScheme.primary
              else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (selection.isSelectionMode) {
                    selection.onToggleSelection(selectionKey)
                  } else {
                    onSelectGenre(genre)
                  }
                },
                onLongClick = { selection.onLongPressSelect(selectionKey) },
              )
              .semantics { selected = isItemSelected || isActive }
              .testTag("genre_item_${genre.name}"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(84.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.linearGradient(
                      colors = listOf(genrePalette.dominantColor, genrePalette.secondaryColor),
                    )
                  )
                  .padding(10.dp),
              ) {
                if (selection.isSelectionMode) {
                  Checkbox(
                    checked = isItemSelected,
                    onCheckedChange = { selection.onToggleSelection(selectionKey) },
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .testTag("select_checkbox_$selectionKey"),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Default.LibraryMusic,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                      .size(28.dp)
                      .align(Alignment.TopStart),
                  )
                }
                IconButton(
                  onClick = { onToggleFavoriteGenre(genre) },
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = ArtworkOverlayButtonBackground,
                  ),
                  modifier = Modifier
                    .size(30.dp)
                    .align(Alignment.TopEnd)
                    .testTag("favorite_genre_${genre.name}"),
                ) {
                  Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = if (isFavorite) "Remove ${genre.name} from favorites" else "Add ${genre.name} to favorites",
                    tint = if (isFavorite) MusicFavoriteHeartColor else Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
                val itemActions = LocalMusicItemActions.current
                MusicCollectionContextMenuButton(
                  collectionTitle = genre.name,
                  tracks = genre.tracks,
                  moreButtonTestTag = "genre_more_${genre.name}",
                  menuTestTag = "genre_menu_${genre.name}",
                  isFavorite = isFavorite,
                  onToggleFavorite = { onToggleFavoriteGenre(genre) },
                  onPlay = { onPlayGenre(genre) },
                  onMix = { itemActions.onPlayMix(MusicMixSeed.Genre(genre)) },
                  onRenamePlaylist = { itemActions.onRenameGenre(genre) },
                  onDeletePlaylist = { itemActions.onDeleteGenre(genre) },
                  tint = Color.White,
                  containerColor = ArtworkOverlayButtonBackground,
                  modifier = Modifier.align(Alignment.BottomStart),
                )
                FilledIconButton(
                  onClick = { onPlayGenre(genre) },
                  shape = CircleShape,
                  modifier = Modifier
                    .size(30.dp)
                    .align(Alignment.BottomEnd)
                    .testTag("play_genre_${genre.name}"),
                  colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ArtworkOverlayButtonBackground,
                    contentColor = Color.White,
                  ),
                ) {
                  Icon(
                    imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                    contentDescription = "Play ${genre.name}",
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(
                text = genre.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = genre.summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlaylistsTabContent(
  playlists: List<MusicPlaylist>,
  pinnedPlaylistIds: List<String> = emptyList(),
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrackId: String?,
  isPlaying: Boolean,
  sectionFocusVersion: Int = 0,
  onPlayAll: () -> Unit,
  onShuffleAll: () -> Unit,
  onSaveQueueAsPlaylist: () -> Unit,
  onSelectPlaylist: (MusicPlaylist) -> Unit,
  onPlayPlaylist: (MusicPlaylist) -> Unit,
  onTogglePinPlaylist: (MusicPlaylist) -> Unit = {},
  onDeletePlaylist: (MusicPlaylist) -> Unit,
) {
  val pinnedIdSet = remember(pinnedPlaylistIds) { pinnedPlaylistIds.toSet() }
  val focusedIndex = remember(playlists, currentTrackId) {
    MusicPlayerEngine.resolveFocusedPlaylistIndex(playlists, currentTrackId)
  }
  val scrollTargetIndex = if (focusedIndex <= 1) 0 else focusedIndex

  Column(modifier = Modifier.fillMaxSize()) {
    // Quick Action Row: Play All, Shuffle, Save Queue
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(
        onClick = onPlayAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_play_all_button"),
      ) {
        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Play All", style = MaterialTheme.typography.labelMedium)
      }

      OutlinedButton(
        onClick = onShuffleAll,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("music_shuffle_all_button"),
      ) {
        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Shuffle", style = MaterialTheme.typography.labelMedium)
      }

      Spacer(modifier = Modifier.weight(1f))

      OutlinedButton(
        onClick = onSaveQueueAsPlaylist,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag("playlists_save_queue_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Save Queue", style = MaterialTheme.typography.labelMedium)
      }
    }

    if (playlists.isEmpty()) {
      EmptyMusicState(message = "No playlists yet — save a queue as a playlist to get started")
      return
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = scrollTargetIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, scrollTargetIndex, playlists.size) {
        if (scrollTargetIndex in playlists.indices && !listState.isItemFullyVisible(scrollTargetIndex)) {
          listState.scrollToItem(scrollTargetIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .testTag("playlist_list_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(playlists, key = { it.id }) { playlist ->
          val isActive = playlist.containsTrack(currentTrackId)
          val isPinned = playlist.id in pinnedIdSet
          val selection = LocalMusicSelectionController.current
          val selectionKey = "playlist:${playlist.id}"
          val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isItemSelected || isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
            ),
            border = BorderStroke(
              width = if (isItemSelected) 1.5.dp else 1.dp,
              color = if (isItemSelected) MaterialTheme.colorScheme.primary
              else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
              else if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (selection.isSelectionMode) {
                    selection.onToggleSelection(selectionKey)
                  } else {
                    onSelectPlaylist(playlist)
                  }
                },
                onLongClick = { selection.onLongPressSelect(selectionKey) },
              )
              .semantics { selected = isItemSelected || isActive }
              .testTag("playlist_item_${playlist.name}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (selection.isSelectionMode) {
                Box(
                  modifier = Modifier.size(52.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Checkbox(
                    checked = isItemSelected,
                    onCheckedChange = { selection.onToggleSelection(selectionKey) },
                    modifier = Modifier.testTag("select_checkbox_$selectionKey"),
                  )
                }
              } else {
                TrackArtworkThumbnail(
                  track = playlist.representativeTrack,
                  size = 52.dp,
                  shape = RoundedCornerShape(12.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = playlist.name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = playlist.summaryText,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = { onTogglePinPlaylist(playlist) },
                modifier = Modifier
                  .size(34.dp)
                  .testTag("pin_playlist_${playlist.id}"),
              ) {
                Icon(
                  imageVector = if (isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                  contentDescription = if (isPinned) "Unpin ${playlist.name}" else "Pin ${playlist.name} to top",
                  tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
              if (!playlist.isBuiltIn) {
                IconButton(
                  onClick = { onDeletePlaylist(playlist) },
                  modifier = Modifier
                    .size(34.dp)
                    .testTag("delete_playlist_${playlist.name}"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete ${playlist.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              FilledIconButton(
                onClick = { onPlayPlaylist(playlist) },
                shape = CircleShape,
                modifier = Modifier
                  .size(36.dp)
                  .testTag("play_playlist_${playlist.name}"),
                colors = IconButtonDefaults.filledIconButtonColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer,
                  contentColor = MaterialTheme.colorScheme.primary,
                ),
              ) {
                Icon(
                  imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                  contentDescription = "Play ${playlist.name}",
                  modifier = Modifier.size(18.dp),
                )
              }
              val itemActions = LocalMusicItemActions.current
              MusicCollectionContextMenuButton(
                collectionTitle = playlist.name,
                tracks = playlist.tracks,
                moreButtonTestTag = "playlist_more_${playlist.name}",
                menuTestTag = "playlist_menu_${playlist.name}",
                isPinned = isPinned,
                onTogglePin = { onTogglePinPlaylist(playlist) },
                onPlay = { onPlayPlaylist(playlist) },
                onRenamePlaylist = if (!playlist.isBuiltIn) {
                  { itemActions.onRenamePlaylist(playlist) }
                } else null,
                onDeletePlaylist = if (!playlist.isBuiltIn) {
                  { onDeletePlaylist(playlist) }
                } else null,
              )
            }
          }
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = scrollTargetIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, scrollTargetIndex, playlists.size) {
        if (scrollTargetIndex in playlists.indices && !gridState.isItemFullyVisible(scrollTargetIndex)) {
          gridState.scrollToItem(scrollTargetIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier
          .fillMaxSize()
          .testTag("playlist_card_view"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(playlists, key = { it.id }) { playlist ->
          val isActive = playlist.containsTrack(currentTrackId)
          val selection = LocalMusicSelectionController.current
          val selectionKey = "playlist:${playlist.id}"
          val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
          val playlistPalette = remember(playlist.representativeTrack?.id, playlist.representativeTrack?.artworkPrimaryRgb) {
            MusicPlayerEngine.resolveTrackPalette(playlist.representativeTrack)
          }
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isItemSelected || isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              },
            ),
            border = BorderStroke(
              width = if (isItemSelected) 1.5.dp else 1.dp,
              color = if (isItemSelected) MaterialTheme.colorScheme.primary
              else if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(
                onClick = {
                  if (selection.isSelectionMode) {
                    selection.onToggleSelection(selectionKey)
                  } else {
                    onSelectPlaylist(playlist)
                  }
                },
                onLongClick = { selection.onLongPressSelect(selectionKey) },
              )
              .semantics { selected = isItemSelected || isActive }
              .testTag("playlist_item_${playlist.name}"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(84.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    Brush.linearGradient(
                      colors = listOf(playlistPalette.dominantColor, playlistPalette.secondaryColor),
                    )
                  )
                  .padding(10.dp),
              ) {
                if (selection.isSelectionMode) {
                  Checkbox(
                    checked = isItemSelected,
                    onCheckedChange = { selection.onToggleSelection(selectionKey) },
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .testTag("select_checkbox_$selectionKey"),
                  )
                } else {
                  Icon(
                    imageVector = when {
                      playlist.isFavorites -> Icons.Default.Star
                      playlist.isMostPlayed -> Icons.Default.GraphicEq
                      playlist.isRecentlyPlayed -> Icons.Default.Timer
                      else -> Icons.AutoMirrored.Filled.PlaylistPlay
                    },
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                      .size(28.dp)
                      .align(Alignment.TopStart),
                  )
                }
                val isPinnedCard = playlist.id in pinnedIdSet
                IconButton(
                  onClick = { onTogglePinPlaylist(playlist) },
                  colors = IconButtonDefaults.iconButtonColors(
                    containerColor = ArtworkOverlayButtonBackground,
                  ),
                  modifier = Modifier
                    .size(30.dp)
                    .align(Alignment.TopEnd)
                    .testTag("pin_playlist_${playlist.id}"),
                ) {
                  Icon(
                    imageVector = if (isPinnedCard) Icons.Default.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (isPinnedCard) "Unpin ${playlist.name}" else "Pin ${playlist.name} to top",
                    tint = if (isPinnedCard) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
                val itemActions = LocalMusicItemActions.current
                MusicCollectionContextMenuButton(
                  collectionTitle = playlist.name,
                  tracks = playlist.tracks,
                  moreButtonTestTag = "playlist_more_${playlist.name}",
                  menuTestTag = "playlist_menu_${playlist.name}",
                  isPinned = isPinnedCard,
                  onTogglePin = { onTogglePinPlaylist(playlist) },
                  onPlay = { onPlayPlaylist(playlist) },
                  onRenamePlaylist = if (!playlist.isBuiltIn) {
                    { itemActions.onRenamePlaylist(playlist) }
                  } else null,
                  onDeletePlaylist = if (!playlist.isBuiltIn) {
                    { onDeletePlaylist(playlist) }
                  } else null,
                  tint = Color.White,
                  containerColor = ArtworkOverlayButtonBackground,
                  modifier = Modifier.align(Alignment.BottomStart),
                )
                FilledIconButton(
                  onClick = { onPlayPlaylist(playlist) },
                  shape = CircleShape,
                  modifier = Modifier
                    .size(30.dp)
                    .align(Alignment.BottomEnd)
                    .testTag("play_playlist_${playlist.name}"),
                  colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = ArtworkOverlayButtonBackground,
                    contentColor = Color.White,
                  ),
                ) {
                  Icon(
                    imageVector = if (isActive && isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                    contentDescription = "Play ${playlist.name}",
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = playlist.summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun ArtistDetailContent(
  artist: MusicArtist,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrack: MusicTrack? = null,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  isArtistFavorite: Boolean = false,
  sectionFocusVersion: Int = 0,
  onPlayArtist: (shuffle: Boolean) -> Unit,
  onOpenAlbum: (MusicAlbum) -> Unit,
  onSelectTrack: (MusicTrack) -> Unit,
  onToggleFavorite: (MusicTrack) -> Unit,
  onToggleFavoriteArtist: () -> Unit = {},
) {
  val focusedTrackIndex = remember(artist.tracks, currentTrackId) {
    MusicPlayerEngine.resolveFocusedTrackIndex(artist.tracks, currentTrackId)
  }
  val focusedAlbumIndex = remember(artist.albums, currentTrack?.id, currentTrack?.album) {
    MusicPlayerEngine.resolveFocusedAlbumIndex(
      albums = artist.albums,
      currentTrack = currentTrack,
      currentAlbumName = currentTrack?.album,
      currentArtistName = currentTrack?.artist,
    )
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("artist_detail_view"),
  ) {
    // Artist Header Card + Albums Carousel
    Card(
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          TrackArtworkThumbnail(
            track = artist.representativeTrack,
            size = 64.dp,
            shape = CircleShape,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = artist.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${artist.summaryText} • ${artist.totalDurationFormatted}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilledTonalButton(
                onClick = { onPlayArtist(false) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play All", style = MaterialTheme.typography.labelMedium)
              }
              OutlinedButton(
                onClick = { onPlayArtist(true) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              ) {
                Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Shuffle", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
          IconButton(
            onClick = onToggleFavoriteArtist,
            modifier = Modifier
              .size(36.dp)
              .testTag("favorite_artist_${artist.name}"),
          ) {
            Icon(
              imageVector = if (isArtistFavorite) Icons.Default.Star else Icons.Default.StarBorder,
              contentDescription = if (isArtistFavorite) "Remove ${artist.name} from favorites" else "Add ${artist.name} to favorites",
              tint = if (isArtistFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (artist.albums.isNotEmpty()) {
          val albumRowState = rememberLazyListState(
            initialFirstVisibleItemIndex = focusedAlbumIndex.coerceAtLeast(0),
          )
          LaunchedEffect(sectionFocusVersion, focusedAlbumIndex, artist.albums.size) {
            if (focusedAlbumIndex in artist.albums.indices && !albumRowState.isItemFullyVisible(focusedAlbumIndex)) {
              albumRowState.scrollToItem(focusedAlbumIndex)
            }
          }

          LazyRow(
            state = albumRowState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            itemsIndexed(artist.albums, key = { _, it -> it.name }) { index, album ->
              val isActiveAlbum = index == focusedAlbumIndex ||
                album.containsTrack(currentTrackId)
              Surface(
                shape = CircleShape,
                color = if (isActiveAlbum) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                  1.dp,
                  if (isActiveAlbum) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                  } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                  },
                ),
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable { onOpenAlbum(album) }
                  .semantics { selected = isActiveAlbum }
                  .padding(2.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Album,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "${album.name} (${album.songCount})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isActiveAlbum) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, artist.tracks.size) {
        if (focusedTrackIndex in artist.tracks.indices && !listState.isItemFullyVisible(focusedTrackIndex)) {
          listState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(artist.tracks, key = { it.id }) { track ->
          SongListItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, artist.tracks.size) {
        if (focusedTrackIndex in artist.tracks.indices && !gridState.isItemFullyVisible(focusedTrackIndex)) {
          gridState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(artist.tracks, key = { it.id }) { track ->
          SongGridItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    }
  }
}

@Composable
internal fun AlbumDetailContent(
  album: MusicAlbum,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  isAlbumFavorite: Boolean = false,
  sectionFocusVersion: Int = 0,
  onPlayAlbum: (shuffle: Boolean) -> Unit,
  onSelectTrack: (MusicTrack) -> Unit,
  onToggleFavorite: (MusicTrack) -> Unit,
  onToggleFavoriteAlbum: () -> Unit = {},
) {
  val focusedTrackIndex = remember(album.tracks, currentTrackId) {
    MusicPlayerEngine.resolveFocusedTrackIndex(album.tracks, currentTrackId)
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("album_detail_view"),
  ) {
    Card(
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        TrackArtworkThumbnail(
          track = album.representativeTrack,
          size = 72.dp,
          shape = RoundedCornerShape(14.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = album.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${album.artist} • ${album.year} • ${album.genre}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onPlayAlbum(false) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Play All", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
              onClick = { onPlayAlbum(true) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
              Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Shuffle", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
        IconButton(
          onClick = onToggleFavoriteAlbum,
          modifier = Modifier
            .size(36.dp)
            .testTag("favorite_album_${album.name}"),
        ) {
          Icon(
            imageVector = if (isAlbumFavorite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = if (isAlbumFavorite) "Remove ${album.name} from favorites" else "Add ${album.name} to favorites",
            tint = if (isAlbumFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, album.tracks.size) {
        if (focusedTrackIndex in album.tracks.indices && !listState.isItemFullyVisible(focusedTrackIndex)) {
          listState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(album.tracks, key = { it.id }) { track ->
          SongListItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, album.tracks.size) {
        if (focusedTrackIndex in album.tracks.indices && !gridState.isItemFullyVisible(focusedTrackIndex)) {
          gridState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(album.tracks, key = { it.id }) { track ->
          SongGridItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    }
  }
}

@Composable
internal fun GenreDetailContent(
  genre: MusicGenre,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  isGenreFavorite: Boolean = false,
  sectionFocusVersion: Int = 0,
  onPlayGenre: (shuffle: Boolean) -> Unit,
  onSelectTrack: (MusicTrack) -> Unit,
  onToggleFavorite: (MusicTrack) -> Unit,
  onToggleFavoriteGenre: () -> Unit = {},
) {
  val focusedTrackIndex = remember(genre.tracks, currentTrackId) {
    MusicPlayerEngine.resolveFocusedTrackIndex(genre.tracks, currentTrackId)
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("genre_detail_view"),
  ) {
    Card(
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TrackArtworkThumbnail(
          track = genre.representativeTrack,
          size = 56.dp,
          shape = RoundedCornerShape(12.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = genre.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${genre.summaryText} • ${genre.totalDurationFormatted}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
              onClick = { onPlayGenre(false) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Play All", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
              onClick = { onPlayGenre(true) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
              Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Shuffle", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
        IconButton(
          onClick = onToggleFavoriteGenre,
          modifier = Modifier
            .size(36.dp)
            .testTag("favorite_genre_${genre.name}"),
        ) {
          Icon(
            imageVector = if (isGenreFavorite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = if (isGenreFavorite) "Remove ${genre.name} from favorites" else "Add ${genre.name} to favorites",
            tint = if (isGenreFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, genre.tracks.size) {
        if (focusedTrackIndex in genre.tracks.indices && !listState.isItemFullyVisible(focusedTrackIndex)) {
          listState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(genre.tracks, key = { it.id }) { track ->
          SongListItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, genre.tracks.size) {
        if (focusedTrackIndex in genre.tracks.indices && !gridState.isItemFullyVisible(focusedTrackIndex)) {
          gridState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(genre.tracks, key = { it.id }) { track ->
          SongGridItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    }
  }
}

@Composable
internal fun PlaylistDetailContent(
  playlist: MusicPlaylist,
  viewMode: MusicViewMode,
  cardsPerRow: Int = DEFAULT_MUSIC_CARDS_PER_ROW,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  playStats: Map<String, TrackPlayStats> = emptyMap(),
  sectionFocusVersion: Int = 0,
  onPlayPlaylist: (shuffle: Boolean) -> Unit,
  onDeletePlaylist: () -> Unit,
  onSelectTrack: (MusicTrack) -> Unit,
  onToggleFavorite: (MusicTrack) -> Unit,
) {
  val focusedTrackIndex = remember(playlist.tracks, currentTrackId) {
    MusicPlayerEngine.resolveFocusedTrackIndex(playlist.tracks, currentTrackId)
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("playlist_detail_view"),
  ) {
    Card(
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TrackArtworkThumbnail(
          track = playlist.representativeTrack,
          size = 56.dp,
          shape = RoundedCornerShape(12.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = playlist.summaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
              onClick = { onPlayPlaylist(false) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Play All", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
              onClick = { onPlayPlaylist(true) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
              Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Shuffle", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
        if (!playlist.isBuiltIn) {
          IconButton(
            onClick = onDeletePlaylist,
            modifier = Modifier.size(36.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete playlist",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    if (playlist.isFavorites && playlist.tracks.isEmpty()) {
      EmptyMusicState(message = "No favorites yet — tap the star on any song to add it here")
      return@Column
    }

    if ((playlist.isMostPlayed || playlist.isRecentlyPlayed) && playlist.tracks.isEmpty()) {
      EmptyMusicState(message = "No songs in library yet")
      return@Column
    }

    if (viewMode == MusicViewMode.LIST) {
      val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, playlist.tracks.size) {
        if (focusedTrackIndex in playlist.tracks.indices && !listState.isItemFullyVisible(focusedTrackIndex)) {
          listState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(playlist.tracks, key = { it.id }) { track ->
          val statBadge = when {
            playlist.isMostPlayed -> {
              val s = playStats[track.id]
              if (s != null && s.hasRecordedActivity) {
                val playsLabel = if (s.playCount == 1) "1 play" else "${s.playCount} plays"
                val fullLabel = "${s.formattedFullPlays(track.durationMs)} full"
                val skipsSuffix = if (s.skipCount > 0) {
                  " • ${s.skipCount} ${if (s.skipCount == 1) "skip" else "skips"}"
                } else {
                  ""
                }
                val lastPlayedSuffix = if (s.lastPlayedAtMs > 0L) {
                  " • ${s.lastPlayedFormatted}"
                } else {
                  ""
                }
                "$playsLabel • $fullLabel • ${s.totalPlayTimeFormatted}$skipsSuffix$lastPlayedSuffix"
              } else {
                null
              }
            }
            playlist.isRecentlyPlayed -> {
              val s = playStats[track.id]
              if (s != null && s.lastPlayedAtMs > 0L) {
                val playsLabel = if (s.playCount == 1) "1 play" else "${s.playCount} plays"
                "${s.lastPlayedFormatted} • $playsLabel"
              } else {
                null
              }
            }
            else -> null
          }
          SongListItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            playStatSummary = statBadge,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    } else {
      val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = focusedTrackIndex.coerceAtLeast(0),
      )
      LaunchedEffect(sectionFocusVersion, focusedTrackIndex, playlist.tracks.size) {
        if (focusedTrackIndex in playlist.tracks.indices && !gridState.isItemFullyVisible(focusedTrackIndex)) {
          gridState.scrollToItem(focusedTrackIndex)
        }
      }

      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(cardsPerRow),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 88.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(playlist.tracks, key = { it.id }) { track ->
          val statBadge = when {
            playlist.isMostPlayed -> {
              val s = playStats[track.id]
              if (s != null && s.hasRecordedActivity) {
                val playsLabel = if (s.playCount == 1) "1 play" else "${s.playCount} plays"
                val fullLabel = "${s.formattedFullPlays(track.durationMs)} full"
                val skipsSuffix = if (s.skipCount > 0) {
                  " • ${s.skipCount} ${if (s.skipCount == 1) "skip" else "skips"}"
                } else {
                  ""
                }
                val lastPlayedSuffix = if (s.lastPlayedAtMs > 0L) {
                  " • ${s.lastPlayedFormatted}"
                } else {
                  ""
                }
                "$playsLabel • $fullLabel • ${s.totalPlayTimeFormatted}$skipsSuffix$lastPlayedSuffix"
              } else {
                null
              }
            }
            playlist.isRecentlyPlayed -> {
              val s = playStats[track.id]
              if (s != null && s.lastPlayedAtMs > 0L) {
                val playsLabel = if (s.playCount == 1) "1 play" else "${s.playCount} plays"
                "${s.lastPlayedFormatted} • $playsLabel"
              } else {
                null
              }
            }
            else -> null
          }
          SongGridItemCard(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = track.id in favoriteIds,
            playStatSummary = statBadge,
            onClick = { onSelectTrack(track) },
            onToggleFavorite = { onToggleFavorite(track) },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SongListItemCard(
  track: MusicTrack,
  isCurrent: Boolean,
  isPlaying: Boolean,
  isFavorite: Boolean,
  playStatSummary: String? = null,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val selection = LocalMusicSelectionController.current
  val selectionKey = "song:${track.id}"
  val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isItemSelected || isCurrent) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      },
    ),
    border = BorderStroke(
      width = if (isItemSelected) 1.5.dp else 1.dp,
      color = if (isItemSelected) MaterialTheme.colorScheme.primary
      else if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .combinedClickable(
        onClick = {
          if (selection.isSelectionMode) {
            selection.onToggleSelection(selectionKey)
          } else {
            onClick()
          }
        },
        onLongClick = { selection.onLongPressSelect(selectionKey) },
      )
      .semantics { selected = isItemSelected || isCurrent }
      .testTag("song_item_${track.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (selection.isSelectionMode) {
        Box(
          modifier = Modifier.size(48.dp),
          contentAlignment = Alignment.Center,
        ) {
          Checkbox(
            checked = isItemSelected,
            onCheckedChange = { selection.onToggleSelection(selectionKey) },
            modifier = Modifier.testTag("select_checkbox_$selectionKey"),
          )
        }
      } else {
        Box(contentAlignment = Alignment.Center) {
          TrackArtworkThumbnail(
            track = track,
            size = 48.dp,
            shape = RoundedCornerShape(10.dp),
          )
          if (isCurrent) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.42f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Now Playing" else "Selected",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (playStatSummary != null) {
            "${track.artist} • $playStatSummary"
          } else {
            "${track.artist} • ${track.album}"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = track.durationFormatted,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier
          .size(34.dp)
          .testTag("favorite_song_${track.id}"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
          contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
          tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }

      SongContextMenuButton(
        track = track,
        isFavorite = isFavorite,
        onPlay = onClick,
        onToggleFavorite = onToggleFavorite,
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SongGridItemCard(
  track: MusicTrack,
  isCurrent: Boolean,
  isPlaying: Boolean,
  isFavorite: Boolean,
  playStatSummary: String? = null,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val selection = LocalMusicSelectionController.current
  val selectionKey = "song:${track.id}"
  val isItemSelected = selection.isSelectionMode && selection.isSelected(selectionKey)
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isItemSelected || isCurrent) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      },
    ),
    border = BorderStroke(
      width = if (isItemSelected) 1.5.dp else 1.dp,
      color = if (isItemSelected) MaterialTheme.colorScheme.primary
      else if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
      else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .combinedClickable(
        onClick = {
          if (selection.isSelectionMode) {
            selection.onToggleSelection(selectionKey)
          } else {
            onClick()
          }
        },
        onLongClick = { selection.onLongPressSelect(selectionKey) },
      )
      .semantics { selected = isItemSelected || isCurrent }
      .testTag("song_item_${track.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1.15f)
          .clip(RoundedCornerShape(12.dp)),
      ) {
        TrackArtworkBanner(
          track = track,
          modifier = Modifier.fillMaxSize(),
        )
        if (selection.isSelectionMode) {
          Checkbox(
            checked = isItemSelected,
            onCheckedChange = { selection.onToggleSelection(selectionKey) },
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(4.dp)
              .testTag("select_checkbox_$selectionKey"),
          )
        } else {
          val timeBadgeShape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(8.dp)
          Surface(
            shape = timeBadgeShape,
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(6.dp)
              .testTag("song_time_badge_${track.id}"),
          ) {
            Text(
              text = track.durationFormatted,
              style = MaterialTheme.typography.labelSmall,
              fontFamily = FontFamily.Monospace,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        IconButton(
          onClick = onToggleFavorite,
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArtworkOverlayButtonBackground,
          ),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .size(30.dp)
            .testTag("favorite_song_${track.id}"),
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = "Favorite",
            tint = if (isFavorite) MusicFavoriteHeartColor else Color.White,
            modifier = Modifier.size(16.dp),
          )
        }
        SongContextMenuButton(
          track = track,
          isFavorite = isFavorite,
          onPlay = onClick,
          onToggleFavorite = onToggleFavorite,
          tint = Color.White,
          containerColor = ArtworkOverlayButtonBackground,
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(6.dp),
        )
        if (isCurrent) {
          val indicatorShape = resolveIconButtonShape(CircleShape)
          Box(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(6.dp)
              .size(30.dp)
              .clip(indicatorShape)
              .background(ArtworkOverlayButtonBackground, indicatorShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      Text(
        text = track.title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = if (playStatSummary != null) {
          "${track.artist} • $playStatSummary"
        } else {
          "${track.artist} • ${track.album}"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun SongContextMenuButton(
  track: MusicTrack,
  isFavorite: Boolean,
  onPlay: () -> Unit,
  onToggleFavorite: () -> Unit,
  tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  containerColor: Color = Color.Transparent,
  modifier: Modifier = Modifier,
) {
  val actions = LocalMusicItemActions.current
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    IconButton(
      onClick = { expanded = true },
      shape = CircleShape,
      colors = IconButtonDefaults.iconButtonColors(
        containerColor = containerColor,
        contentColor = tint,
      ),
      modifier = Modifier
        .size(if (containerColor != Color.Transparent) 30.dp else 32.dp)
        .testTag("song_more_${track.id}"),
    ) {
      Icon(
        imageVector = Icons.Default.MoreVert,
        contentDescription = "More options for ${track.title}",
        tint = tint,
        modifier = Modifier.size(if (containerColor != Color.Transparent) 16.dp else 18.dp),
      )
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.testTag("song_menu_${track.id}"),
    ) {
      DropdownMenuItem(
        text = { Text("Mix") },
        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onPlayMix(MusicMixSeed.Song(track))
        },
        modifier = Modifier.testTag("song_menu_mix_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Play Next") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onPlayNext(listOf(track))
        },
        modifier = Modifier.testTag("song_menu_play_next_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Add to Queue") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onAddToQueue(listOf(track))
        },
        modifier = Modifier.testTag("song_menu_add_to_queue_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Add to Playlist…") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onAddToPlaylist(listOf(track))
        },
        modifier = Modifier.testTag("song_menu_add_to_playlist_${track.id}"),
      )
      if (actions.onRemoveFromPlaylist != null) {
        DropdownMenuItem(
          text = { Text("Remove from Playlist") },
          leadingIcon = { Icon(Icons.Default.RemoveCircleOutline, contentDescription = null) },
          onClick = {
            expanded = false
            actions.onRemoveFromPlaylist.invoke(track)
          },
          modifier = Modifier.testTag("song_menu_remove_from_playlist_${track.id}"),
        )
      }
      DropdownMenuItem(
        text = { Text("Go to Artist") },
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onGoToArtist(track)
        },
        modifier = Modifier.testTag("song_menu_go_to_artist_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Go to Album") },
        leadingIcon = { Icon(Icons.Default.Album, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onGoToAlbum(track)
        },
        modifier = Modifier.testTag("song_menu_go_to_album_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Track Details") },
        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onTrackDetails(track)
        },
        modifier = Modifier.testTag("song_menu_details_${track.id}"),
      )
      HorizontalDivider()
      DropdownMenuItem(
        text = { Text("Edit in Audio Editor") },
        leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onEditAudio(track)
        },
        modifier = Modifier.testTag("song_menu_edit_audio_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Convert") },
        leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onConvertTrack(track)
        },
        modifier = Modifier.testTag("song_menu_convert_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Folder") },
        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onOpenInFiles(track)
        },
        modifier = Modifier.testTag("song_menu_open_in_files_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Open with…") },
        leadingIcon = { Icon(Icons.Default.Apps, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onOpenWith(track)
        },
        modifier = Modifier.testTag("song_menu_open_with_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Share") },
        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onShareTracks(listOf(track))
        },
        modifier = Modifier.testTag("song_menu_share_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Rename") },
        leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onRenameTrack(track)
        },
        modifier = Modifier.testTag("song_menu_rename_${track.id}"),
      )
      DropdownMenuItem(
        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
        leadingIcon = {
          Icon(
            Icons.Default.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
          )
        },
        onClick = {
          expanded = false
          actions.onDeleteTrack(track)
        },
        modifier = Modifier.testTag("song_menu_delete_${track.id}"),
      )
    }
  }
}

@Composable
internal fun MusicCollectionContextMenuButton(
  collectionTitle: String,
  tracks: List<MusicTrack>,
  moreButtonTestTag: String,
  menuTestTag: String,
  isFavorite: Boolean? = null,
  onToggleFavorite: (() -> Unit)? = null,
  isPinned: Boolean? = null,
  onTogglePin: (() -> Unit)? = null,
  onPlay: () -> Unit,
  onShuffle: (() -> Unit)? = null,
  onMix: (() -> Unit)? = null,
  onRenamePlaylist: (() -> Unit)? = null,
  onDeletePlaylist: (() -> Unit)? = null,
  tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  containerColor: Color = Color.Transparent,
  modifier: Modifier = Modifier,
) {
  val actions = LocalMusicItemActions.current
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    IconButton(
      onClick = { expanded = true },
      shape = CircleShape,
      colors = IconButtonDefaults.iconButtonColors(
        containerColor = containerColor,
        contentColor = tint,
      ),
      modifier = Modifier
        .size(30.dp)
        .testTag(moreButtonTestTag),
    ) {
      Icon(
        imageVector = Icons.Default.MoreVert,
        contentDescription = "More options for $collectionTitle",
        tint = tint,
        modifier = Modifier.size(if (containerColor != Color.Transparent) 16.dp else 18.dp),
      )
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.testTag(menuTestTag),
    ) {
      if (onTogglePin != null) {
        val pinned = isPinned == true
        DropdownMenuItem(
          text = { Text(if (pinned) "Unpin" else "Pin to Top") },
          leadingIcon = {
            Icon(
              imageVector = if (pinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
              contentDescription = null,
              tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          onClick = {
            expanded = false
            onTogglePin()
          },
          modifier = Modifier.testTag(menuTestTag.replace("_menu_", "_menu_pin_")),
        )
      }
      DropdownMenuItem(
        text = { Text("Shuffle") },
        leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null) },
        onClick = {
          expanded = false
          if (onShuffle != null) onShuffle() else actions.onShuffleTracks(tracks)
        },
      )
      if (onMix != null) {
        DropdownMenuItem(
          text = { Text("Mix") },
          leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
          onClick = {
            expanded = false
            onMix()
          },
          modifier = Modifier.testTag(menuTestTag.replace("_menu_", "_menu_mix_")),
        )
      }
      DropdownMenuItem(
        text = { Text("Play Next") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onPlayNext(tracks)
        },
      )
      DropdownMenuItem(
        text = { Text("Add to Queue") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onAddToQueue(tracks)
        },
      )
      DropdownMenuItem(
        text = { Text("Add to Playlist…") },
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onAddToPlaylist(tracks)
        },
      )
      HorizontalDivider()
      DropdownMenuItem(
        text = { Text("Share") },
        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onShareTracks(tracks)
        },
      )
      if (onRenamePlaylist != null) {
        DropdownMenuItem(
          text = { Text("Rename") },
          leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
          onClick = {
            expanded = false
            onRenamePlaylist()
          },
          modifier = Modifier.testTag(menuTestTag.replace("_menu_", "_menu_rename_")),
        )
      }
      if (onDeletePlaylist != null) {
        DropdownMenuItem(
          text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
          leadingIcon = {
            Icon(
              Icons.Default.Delete,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
            )
          },
          onClick = {
            expanded = false
            onDeletePlaylist()
          },
          modifier = Modifier.testTag(menuTestTag.replace("_menu_", "_menu_delete_")),
        )
      }
    }
  }
}

/**
 * SlimDotSlider adhering to `DESIGN_LANGUAGE.md` Section 5.6:
 * `4.dp` slim track paired with a `16.dp` circular `CircleShape` dot drag handle.
 */
@Composable
internal fun TrackArtworkThumbnail(
  track: MusicTrack?,
  size: Dp,
  shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp),
  modifier: Modifier = Modifier,
  overrideBitmap: Bitmap? = null,
  overridePalette: AlbumArtPalette? = null,
) {
  val isInspection = LocalInspectionMode.current
  var bitmap by remember(track?.id, track?.album, track?.artist, track?.artworkPrimaryRgb) {
    mutableStateOf<Bitmap?>(
      if (track != null && !isInspection && overrideBitmap == null) MusicPlayerEngine.getCachedAlbumArtBitmap(track, 240)
      else null
    )
  }

  LaunchedEffect(track?.id, track?.album, track?.artist, isInspection, overrideBitmap) {
    if (track != null && !isInspection && overrideBitmap == null && bitmap == null) {
      bitmap = MusicPlayerEngine.loadAlbumArtBitmapAsync(track, sizePx = 240)
    }
  }

  val palette = overridePalette ?: remember(track?.id, track?.artworkPrimaryRgb, bitmap) {
    MusicPlayerEngine.resolveTrackPalette(track)
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(
        Brush.linearGradient(
          colors = listOf(palette.dominantColor, palette.secondaryColor),
        )
      ),
    contentAlignment = Alignment.Center,
  ) {
    val activeBitmap = overrideBitmap ?: bitmap
    val imageBitmap = remember(activeBitmap) { activeBitmap?.asImageBitmap() }
    if (imageBitmap != null) {
      Image(
        bitmap = imageBitmap,
        contentDescription = track?.album ?: "Album Art",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.Default.MusicNote,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.9f),
        modifier = Modifier.size(size * 0.45f),
      )
    }
  }
}

@Composable
internal fun TrackArtworkBanner(
  track: MusicTrack?,
  modifier: Modifier = Modifier,
  overrideBitmap: Bitmap? = null,
  overridePalette: AlbumArtPalette? = null,
) {
  val isInspection = LocalInspectionMode.current
  var bitmap by remember(track?.id, track?.album, track?.artist, track?.artworkPrimaryRgb) {
    mutableStateOf<Bitmap?>(
      if (track != null && !isInspection && overrideBitmap == null) MusicPlayerEngine.getCachedAlbumArtBitmap(track, 360)
      else null
    )
  }

  LaunchedEffect(track?.id, track?.album, track?.artist, isInspection, overrideBitmap) {
    if (track != null && !isInspection && overrideBitmap == null && bitmap == null) {
      bitmap = MusicPlayerEngine.loadAlbumArtBitmapAsync(track, sizePx = 360)
    }
  }

  val palette = overridePalette ?: remember(track?.id, track?.artworkPrimaryRgb, bitmap) {
    MusicPlayerEngine.resolveTrackPalette(track)
  }

  Box(
    modifier = modifier.background(
      Brush.linearGradient(
        colors = listOf(palette.dominantColor, palette.secondaryColor),
      )
    ),
    contentAlignment = Alignment.Center,
  ) {
    val activeBitmap = overrideBitmap ?: bitmap
    val imageBitmap = remember(activeBitmap) { activeBitmap?.asImageBitmap() }
    if (imageBitmap != null) {
      Image(
        bitmap = imageBitmap,
        contentDescription = track?.album ?: "Album Art",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.Default.Album,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.size(48.dp),
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
internal fun MusicPlayerScreenPreview() {
  ToolboxTheme {
    MusicPlayerScreen()
  }
}

@Preview(showBackground = true, name = "Music Player - Full Player Expanded")
@Composable
internal fun MusicPlayerExpandedPreview() {
  ToolboxTheme {
    MusicPlayerScreen(
      initialPlayerExpanded = true,
    )
  }
}

@Preview(showBackground = true, name = "Music Player - Full Player Queue Expanded")
@Composable
internal fun MusicPlayerQueueExpandedPreview() {
  ToolboxTheme {
    MusicPlayerScreen(
      initialPlayerExpanded = true,
      initialQueueExpanded = true,
    )
  }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
