package com.example.toolbox.ui.tools

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.SurfaceTexture
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Surface as AndroidSurface
import android.view.TextureView
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import com.example.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PanoramaHorizontal
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import com.example.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.toolbox.ui.theme.FilterChip
import com.example.toolbox.ui.theme.HorizontalHexagonShape
import com.example.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material3.FilterChipDefaults
import com.example.toolbox.ui.theme.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import com.example.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.toolbox.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.toolbox.ui.theme.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.toolbox.ui.main.NavigationPreferencesBridge
import com.example.toolbox.ui.theme.LocalIsDarkTheme
import com.example.toolbox.ui.theme.ToolboxTheme
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AddAlbumTarget {
  ROOT_ALBUM,
  NESTED_ALBUM_HERE,
}

internal data class GalleryItemActionDispatcher(
  val onOpenAlbum: (GalleryAlbum) -> Unit = {},
  val onArchiveAlbum: (GalleryAlbum) -> Unit = {},
  val onOpenAlbumInFiles: (GalleryAlbum) -> Unit = {},
  val onShareAlbum: (GalleryAlbum) -> Unit = {},
  val onCutAlbum: (GalleryAlbum) -> Unit = {},
  val onCopyAlbum: (GalleryAlbum) -> Unit = {},
  val onRenameAlbum: (GalleryAlbum) -> Unit = {},
  val onAlbumInfo: (GalleryAlbum) -> Unit = {},
  val onDeleteAlbum: (GalleryAlbum) -> Unit = {},
  val onViewPhoto: (GalleryPhoto) -> Unit = {},
  val onEditPhoto: (GalleryPhoto) -> Unit = {},
  val onInspectPhotoColor: (GalleryPhoto) -> Unit = {},
  val onConvertPhoto: (GalleryPhoto) -> Unit = {},
  val onArchivePhoto: (GalleryPhoto) -> Unit = {},
  val onSavePhotoToNotes: (GalleryPhoto, GalleryPhotoIndexEntry?) -> Unit = { _, _ -> },
  val onOpenPhotoInFiles: (GalleryPhoto) -> Unit = {},
  val onOpenPhotoWith: (GalleryPhoto) -> Unit = {},
  val onSharePhoto: (GalleryPhoto) -> Unit = {},
  val onCutPhoto: (GalleryPhoto) -> Unit = {},
  val onCopyPhoto: (GalleryPhoto) -> Unit = {},
  val onDuplicatePhoto: (GalleryPhoto) -> Unit = {},
  val onRenamePhoto: (GalleryPhoto) -> Unit = {},
  val onPhotoInfo: (GalleryPhoto) -> Unit = {},
  val onDeletePhoto: (GalleryPhoto) -> Unit = {},
)

internal val LocalGalleryItemActions = compositionLocalOf { GalleryItemActionDispatcher() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
  modifier: Modifier = Modifier,
  rootDirectory: File? = null,
  initialFolders: List<File>? = null,
  initialAlbumDirectory: File? = null,
  initialPhotoFile: File? = null,
  initialAlbumsPerRow: Int? = null,
  initialViewMode: GalleryViewMode? = null,
  initialSortOrder: GallerySortOrder? = null,
  initialGroupOption: GalleryGroupOption? = null,
  initialGrantedFolders: Set<GalleryDefaultFolder>? = null,
  initialHasFullFilesPermission: Boolean? = null,
  onRequestFolderSystemAccess: ((GalleryDefaultFolder, (Boolean) -> Unit) -> Unit)? = null,
  onRequestFolderPathSystemAccess: ((GalleryFolder, (Boolean) -> Unit) -> Unit)? = null,
  onRequestAddCustomFolder: (((GalleryFolder?) -> Unit) -> Unit)? = null,
  videoPreviewPlayDurationMs: Long = DEFAULT_VIDEO_PREVIEW_PLAY_DURATION_MS,
  videoPreviewCyclePauseDurationMs: Long = DEFAULT_VIDEO_PREVIEW_CYCLE_PAUSE_DURATION_MS,
  videoPreviewScrollCooldownMs: Long = DEFAULT_VIDEO_PREVIEW_SCROLL_OUT_COOLDOWN_MS,
  onRefresh: (() -> Unit)? = null,
  onNavigateBack: (() -> Unit)? = null,
  onOpenImage: ((File) -> Unit)? = null,
  onOpenImageEditor: ((File) -> Unit)? = null,
  onOpenVideoEditor: ((File) -> Unit)? = null,
  onOpenColorPicker: ((String) -> Unit)? = null,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val haptic = LocalHapticFeedback.current
  val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

  val prefs = remember(context, isInspection) {
    if (isInspection) null
    else context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
  }

  val effectiveRootDir = remember(rootDirectory, isInspection) {
    rootDirectory ?: if (isInspection) {
      File("/storage/emulated/0")
    } else {
      FileManagerEngine.getUserRootDirectory()
    }
  }

  var refreshTrigger by remember { mutableIntStateOf(0) }
  val density = LocalDensity.current
  val pullThresholdPx = with(density) { 44.dp.toPx() }
  var lastRefreshTimeMs by remember { mutableLongStateOf(0L) }
  var accumulatedPullPx by remember { mutableFloatStateOf(0f) }
  val currentOnRefresh by rememberUpdatedState(onRefresh)

  val storagePermissionSettingGranted = NavigationPreferencesBridge.isPermissionGranted(
    com.example.toolbox.ui.main.AppPermission.STORAGE
  )
  var systemHasFullFilesPermission by remember(context, isInspection) {
    mutableStateOf(if (isInspection) false else FileManagerEngine.hasStoragePermission(context))
  }
  DisposableEffect(lifecycleOwner, context, isInspection) {
    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
      if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && !isInspection) {
        systemHasFullFilesPermission = FileManagerEngine.hasStoragePermission(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }
  val hasFullFilesPermission: Boolean = initialHasFullFilesPermission
    ?: (!isInspection && storagePermissionSettingGranted && systemHasFullFilesPermission)

  // Ordered list of navigation folder pills (defaults + any custom folders added via scoped storage; "Albums" is always fixed to the front).
  // Download is never shown as a folder pill — when full files permission is granted, it appears as an album in the Albums view.
  var rawFolderPills by remember(isInspection) {
    mutableStateOf(
      if (isInspection) DEFAULT_GALLERY_FOLDERS
      else GalleryEngine.getFolderPills(context, hasFullFilesPermission = false)
    )
  }
  val folderPills: List<GalleryFolder> = remember(rawFolderPills, hasFullFilesPermission) {
    GalleryEngine.filterFolderPillsForPermission(
      folders = rawFolderPills,
      hasFullFilesPermission = hasFullFilesPermission,
    )
  }

  // Scoped folder access states (initially empty until at least one folder is granted access, or unlocked when full files permission is granted)
  var grantedFolderPaths by remember(initialGrantedFolders, isInspection) {
    mutableStateOf(
      when {
        initialGrantedFolders != null -> initialGrantedFolders.map { it.displayPath }.toSet()
        isInspection -> emptySet()
        else -> GalleryEngine.getGrantedFolderPaths(context)
      }
    )
  }

  val effectiveGrantedFolderPaths: Set<String> = remember(
    grantedFolderPaths,
    hasFullFilesPermission,
    initialGrantedFolders,
  ) {
    if (hasFullFilesPermission && initialGrantedFolders == null) {
      grantedFolderPaths + GalleryDefaultFolder.DOWNLOADS.displayPath
    } else {
      grantedFolderPaths
    }
  }

  fun isFolderGranted(folder: GalleryFolder): Boolean {
    return effectiveGrantedFolderPaths.any { it.equals(folder.displayPath, ignoreCase = true) }
  }

  val grantedFolders: List<GalleryFolder> = remember(folderPills, effectiveGrantedFolderPaths) {
    folderPills.filter { isFolderGranted(it) }
  }
  val isDownloadsGranted = remember(effectiveGrantedFolderPaths, hasFullFilesPermission) {
    hasFullFilesPermission ||
      effectiveGrantedFolderPaths.any {
        it.equals(GalleryDefaultFolder.DOWNLOADS.displayPath, ignoreCase = true) ||
          it.equals("Download", ignoreCase = true) ||
          it.equals("Downloads", ignoreCase = true)
      }
  }
  val hasAnyGrantedFolder = grantedFolders.isNotEmpty() || isDownloadsGranted || initialFolders != null

  // Folder display path for which the in-app permission view is currently displayed after tapping a locked folder pill or its lock icon
  var pendingPermissionFolderPath by rememberSaveable {
    mutableStateOf<String?>(null)
  }
  val pendingPermissionFolder: GalleryFolder? = remember(pendingPermissionFolderPath, folderPills) {
    pendingPermissionFolderPath?.let { path ->
      folderPills.find { it.displayPath.equals(path, ignoreCase = true) }
    }
  }

  // Folder display path currently awaiting the Android system directory access prompt result
  var pendingSystemPromptFolderPath by rememberSaveable {
    mutableStateOf<String?>(null)
  }

  // View mode: defaults to TILE view
  var viewMode by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_GALLERY_VIEW_MODE, null)
    mutableStateOf(initialViewMode ?: GalleryViewMode.fromNameOrDefault(saved))
  }

  fun updateViewMode(newMode: GalleryViewMode) {
    viewMode = newMode
    prefs?.edit()?.putString(PREF_KEY_GALLERY_VIEW_MODE, newMode.name)?.apply()
  }

  // Default sort & group configuration for folders without a saved folder-specific override
  var defaultSortGroupConfig by remember {
    val loaded = if (isInspection) {
      GallerySortGroupConfig()
    } else {
      GalleryEngine.getDefaultSortGroupConfig(context)
    }
    mutableStateOf(
      GallerySortGroupConfig(
        groupOption = initialGroupOption ?: loaded.groupOption,
        sortOrder = initialSortOrder ?: loaded.sortOrder,
      )
    )
  }

  val initialFolderKey = initialAlbumDirectory?.absolutePath ?: GALLERY_ROOT_FOLDER_KEY
  val initialResolvedSortGroup = remember(initialFolderKey) {
    if (isInspection) {
      defaultSortGroupConfig to false
    } else {
      val (resolved, saved) = GalleryEngine.resolveSortGroupConfig(context, initialFolderKey)
      GallerySortGroupConfig(
        groupOption = initialGroupOption ?: resolved.groupOption,
        sortOrder = initialSortOrder ?: resolved.sortOrder,
      ) to saved
    }
  }

  // Sort order: defaults to DATE_DESC (Newest first)
  var sortOrder by rememberSaveable {
    mutableStateOf(initialResolvedSortGroup.first.sortOrder)
  }

  var randomSortSeed by rememberSaveable {
    mutableLongStateOf(
      if (initialResolvedSortGroup.first.sortOrder == GallerySortOrder.RANDOM) {
        System.currentTimeMillis().takeIf { it != 0L } ?: 1L
      } else {
        0L
      }
    )
  }

  // Group option: defaults to NONE (un-nested root view; FOLDERS groups by DCIM and Pictures)
  var groupOption by rememberSaveable {
    mutableStateOf(initialResolvedSortGroup.first.groupOption)
  }

  var showSortMenu by remember { mutableStateOf(false) }
  var isFabExpanded by rememberSaveable { mutableStateOf(false) }

  // Albums per row in Tile View: defaults to 3, pinchable from 3 up to 6
  var albumsPerRow by rememberSaveable {
    val saved = prefs?.getInt(PREF_KEY_GALLERY_ALBUMS_PER_ROW, DEFAULT_ALBUMS_PER_ROW)
      ?: DEFAULT_ALBUMS_PER_ROW
    mutableIntStateOf(GalleryEngine.coerceAlbumsPerRow(initialAlbumsPerRow ?: saved))
  }

  fun updateAlbumsPerRow(newCount: Int) {
    val coerced = GalleryEngine.coerceAlbumsPerRow(newCount)
    if (coerced != albumsPerRow) {
      albumsPerRow = coerced
      prefs?.edit()?.putInt(PREF_KEY_GALLERY_ALBUMS_PER_ROW, coerced)?.apply()
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  // Additional user-added folders beyond default Pictures and DCIM
  var additionalFolderPaths by rememberSaveable {
    val raw = prefs?.getString(PREF_KEY_GALLERY_FOLDERS, null).orEmpty()
    val list = raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    mutableStateOf(list)
  }

  fun addCustomFolder(folderPath: String) {
    val updated = (additionalFolderPaths + folderPath.trim()).distinct()
    additionalFolderPaths = updated
    prefs?.edit()?.putString(PREF_KEY_GALLERY_FOLDERS, updated.joinToString("|"))?.apply()
    refreshTrigger++
  }

  // Load un-nested root contents across all granted folders (Pictures and DCIM merged as if they were the same folder, plus Download as an album when full files permission is granted)
  val baseRootContents = remember(
    effectiveRootDir,
    initialFolders,
    additionalFolderPaths,
    grantedFolders,
    isDownloadsGranted,
    hasAnyGrantedFolder,
    refreshTrigger,
    isInspection,
  ) {
    if (!hasAnyGrantedFolder && initialAlbumDirectory == null && initialPhotoFile == null) {
      AlbumContents(
        directory = File(effectiveRootDir, DEFAULT_NEW_ALBUM_FOLDER_NAME),
        nestedAlbums = emptyList(),
        photos = emptyList(),
        directories = emptyList(),
      )
    } else if (isInspection && rootDirectory == null && initialFolders == null) {
      AlbumContents(
        directory = File("/storage/emulated/0/Pictures"),
        directories = listOf(
          File("/storage/emulated/0/DCIM"),
          File("/storage/emulated/0/Pictures"),
          File("/storage/emulated/0/Download"),
        ),
        nestedAlbums = listOf(
          GalleryAlbum(
            directory = File("/storage/emulated/0/DCIM/Camera"),
            name = "Camera",
            path = "/storage/emulated/0/DCIM/Camera",
            mostRecentPhoto = null,
            directPhotoCount = 12,
            totalPhotoCount = 24,
            subAlbumCount = 1,
            lastModifiedMs = System.currentTimeMillis() - 60_000L,
          ),
          GalleryAlbum(
            directory = File("/storage/emulated/0/Download"),
            name = "Download",
            path = "/storage/emulated/0/Download",
            mostRecentPhoto = null,
            directPhotoCount = 4,
            totalPhotoCount = 4,
            subAlbumCount = 0,
            lastModifiedMs = System.currentTimeMillis() - 75_000L,
          ),
          GalleryAlbum(
            directory = File("/storage/emulated/0/DCIM/Screenshots"),
            name = "Screenshots",
            path = "/storage/emulated/0/DCIM/Screenshots",
            mostRecentPhoto = null,
            directPhotoCount = 6,
            totalPhotoCount = 6,
            subAlbumCount = 0,
            lastModifiedMs = System.currentTimeMillis() - 90_000L,
          ),
          GalleryAlbum(
            directory = File("/storage/emulated/0/Pictures/Vacation"),
            name = "Vacation",
            path = "/storage/emulated/0/Pictures/Vacation",
            mostRecentPhoto = null,
            directPhotoCount = 8,
            totalPhotoCount = 15,
            subAlbumCount = 1,
            lastModifiedMs = System.currentTimeMillis() - 120_000L,
          ),
        ),
        photos = emptyList(),
      )
    } else if (initialFolders != null) {
      GalleryEngine.loadRootContents(
        rootDirectory = effectiveRootDir,
        folders = initialFolders,
        additionalPaths = additionalFolderPaths,
      )
    } else {
      val grantedDirs = mutableListOf<File>()
      for (folder in grantedFolders) {
        val dir = GalleryEngine.resolveDirectoryForFolder(folder, effectiveRootDir)
        // Do not include any custom folders with .nomedia files in the root Album view
        if (folder.isCustom && GalleryEngine.containsNoMediaFile(dir)) {
          continue
        }
        if (grantedDirs.none { existing -> existing.absolutePath.equals(dir.absolutePath, ignoreCase = true) }) {
          grantedDirs.add(dir)
        }
      }
      if (isDownloadsGranted) {
        val downloadDir = File(effectiveRootDir, GalleryDefaultFolder.DOWNLOADS.folderName)
        if (grantedDirs.none { existing -> existing.absolutePath.equals(downloadDir.absolutePath, ignoreCase = true) }) {
          grantedDirs.add(downloadDir)
        }
        val pluralDownloads = File(effectiveRootDir, "Downloads")
        if (pluralDownloads.exists() && pluralDownloads.isDirectory &&
          grantedDirs.none { existing -> existing.absolutePath.equals(pluralDownloads.absolutePath, ignoreCase = true) }
        ) {
          grantedDirs.add(pluralDownloads)
        }
      }
      val nonNoMediaAdditionalPaths = additionalFolderPaths.filterNot { rawPath ->
        val candidate = File(rawPath).let { if (it.isAbsolute) it else File(effectiveRootDir, rawPath.trimStart('/')) }
        GalleryEngine.containsNoMediaFile(candidate)
      }
      GalleryEngine.loadRootContents(
        rootDirectory = effectiveRootDir,
        folders = grantedDirs,
        additionalPaths = nonNoMediaAdditionalPaths,
      )
    }
  }

  val resolvedInitialAlbum: GalleryAlbum? = remember(
    initialAlbumDirectory?.absolutePath,
    baseRootContents,
    refreshTrigger,
    isInspection,
  ) {
    initialAlbumDirectory?.let { dir ->
      if (!isInspection && !dir.exists()) {
        try {
          dir.mkdirs()
        } catch (_: Throwable) {}
      }
      val built = GalleryEngine.buildAlbum(dir)
      val displayName = if (dir.name.startsWith("camera", ignoreCase = true) || dir.name.isBlank()) {
        "Camera"
      } else {
        built.name
      }
      val matchingRoot = baseRootContents.nestedAlbums.find {
        it.name.equals(displayName, ignoreCase = true) ||
          it.directories.any { d -> d.absolutePath.equals(dir.absolutePath, ignoreCase = true) }
      }
      if (matchingRoot != null && !isInspection) {
        val mergedDirs = (listOf(dir) + matchingRoot.directories)
          .distinctBy { it.absolutePath.lowercase() }
        GalleryEngine.buildMergedAlbum(mergedDirs).copy(name = displayName)
      } else {
        built.copy(name = displayName)
      }
    }
  }

  val rootContents = remember(baseRootContents, resolvedInitialAlbum) {
    if (resolvedInitialAlbum == null) {
      baseRootContents
    } else {
      val existingIndex = baseRootContents.nestedAlbums.indexOfFirst {
        it.name.equals(resolvedInitialAlbum.name, ignoreCase = true) ||
          it.directories.any { d -> d.absolutePath.equals(resolvedInitialAlbum.directory.absolutePath, ignoreCase = true) }
      }
      val updatedNested = if (existingIndex >= 0) {
        baseRootContents.nestedAlbums.toMutableList().apply {
          set(existingIndex, resolvedInitialAlbum)
        }
      } else {
        (baseRootContents.nestedAlbums + resolvedInitialAlbum)
          .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
      }
      baseRootContents.copy(nestedAlbums = updatedNested)
    }
  }

  // Navigation stack for nested albums/folders and optional default root folder filter pill
  var navigatedToRootFromInitial by remember(initialAlbumDirectory?.absolutePath) {
    mutableStateOf(false)
  }
  var selectedDefaultFolder by rememberSaveable { mutableStateOf<String?>(null) }
  val albumStack = remember(initialAlbumDirectory?.absolutePath) {
    mutableStateListOf<GalleryAlbum>().apply {
      if (resolvedInitialAlbum != null) {
        add(resolvedInitialAlbum)
      }
    }
  }
  LaunchedEffect(resolvedInitialAlbum) {
    if (resolvedInitialAlbum != null &&
      albumStack.size == 1 &&
      albumStack[0].name.equals(resolvedInitialAlbum.name, ignoreCase = true)
    ) {
      albumStack[0] = resolvedInitialAlbum
    }
  }
  val currentAlbum: GalleryAlbum? = albumStack.lastOrNull()
  val currentFolderKey = currentAlbum?.path ?: GALLERY_ROOT_FOLDER_KEY

  var isSortGroupSavedForFolder by remember(currentFolderKey) {
    mutableStateOf(
      if (isInspection) false else GalleryEngine.hasFolderSortGroupConfig(context, currentFolderKey)
    )
  }
  var folderEntryDefaultConfig by remember(currentFolderKey) {
    mutableStateOf(defaultSortGroupConfig)
  }

  LaunchedEffect(currentFolderKey) {
    val folderConfig = if (isInspection) null else GalleryEngine.getFolderSortGroupConfig(context, currentFolderKey)
    if (folderConfig != null) {
      isSortGroupSavedForFolder = true
      groupOption = folderConfig.groupOption
      sortOrder = folderConfig.sortOrder
    } else {
      isSortGroupSavedForFolder = false
      groupOption = defaultSortGroupConfig.groupOption
      sortOrder = defaultSortGroupConfig.sortOrder
    }
  }

  fun updateSortOrder(newOrder: GallerySortOrder) {
    if (newOrder == GallerySortOrder.RANDOM) {
      val nextSeed = System.currentTimeMillis() + randomSortSeed + 1L
      randomSortSeed = if (nextSeed != 0L) nextSeed else 1L
    }
    sortOrder = newOrder
    val updated = GallerySortGroupConfig(groupOption = groupOption, sortOrder = newOrder)
    if (isSortGroupSavedForFolder) {
      if (!isInspection) {
        GalleryEngine.setFolderSortGroupConfig(context, currentFolderKey, updated)
      }
    } else {
      defaultSortGroupConfig = updated
      if (!isInspection) {
        GalleryEngine.setDefaultSortGroupConfig(context, updated)
      }
    }
  }

  fun updateGroupOption(newOption: GalleryGroupOption) {
    groupOption = newOption
    val updated = GallerySortGroupConfig(groupOption = newOption, sortOrder = sortOrder)
    if (isSortGroupSavedForFolder) {
      if (!isInspection) {
        GalleryEngine.setFolderSortGroupConfig(context, currentFolderKey, updated)
      }
    } else {
      defaultSortGroupConfig = updated
      if (!isInspection) {
        GalleryEngine.setDefaultSortGroupConfig(context, updated)
      }
    }
  }

  fun toggleSaveSortGroupForFolder() {
    val newSaved = !isSortGroupSavedForFolder
    isSortGroupSavedForFolder = newSaved
    if (newSaved) {
      val folderConfig = GallerySortGroupConfig(groupOption = groupOption, sortOrder = sortOrder)
      if (!isInspection) {
        GalleryEngine.setFolderSortGroupConfig(context, currentFolderKey, folderConfig)
      }
      if (defaultSortGroupConfig != folderEntryDefaultConfig) {
        defaultSortGroupConfig = folderEntryDefaultConfig
        if (!isInspection) {
          GalleryEngine.setDefaultSortGroupConfig(context, folderEntryDefaultConfig)
        }
      }
    } else {
      if (!isInspection) {
        GalleryEngine.removeFolderSortGroupConfig(context, currentFolderKey)
      }
      groupOption = defaultSortGroupConfig.groupOption
      sortOrder = defaultSortGroupConfig.sortOrder
    }
  }

  var collapsedGroupTitles by remember(groupOption, currentAlbum?.path) {
    mutableStateOf(setOf<String>())
  }

  // Multi-selection state for albums and photos
  var isSelectionMode by rememberSaveable { mutableStateOf(false) }
  var selectedAlbumPaths by remember { mutableStateOf(setOf<String>()) }
  var selectedPhotoPaths by remember { mutableStateOf(setOf<String>()) }
  var showBulkInfoDialog by remember { mutableStateOf(false) }
  var showBulkDeleteDialog by remember { mutableStateOf(false) }
  var clipboardState by remember { mutableStateOf<GalleryClipboardState?>(null) }

  // Search & Smart Tag Filter state
  var isSearchActive by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedTagFilter by rememberSaveable { mutableStateOf<String?>(null) }

  // Background OCR, QR/Barcode & Automatic Tagging Index state
  val indexCacheFile = remember(context, isInspection) {
    if (isInspection) null else GalleryEngine.getDefaultIndexCacheFile(context)
  }
  var photoIndexMap by remember {
    mutableStateOf(GalleryEngine.ensureIndexCacheLoaded(indexCacheFile))
  }
  var isIndexingPhotos by remember { mutableStateOf(false) }
  var indexedProgressCount by remember { mutableIntStateOf(0) }
  var indexedTotalCount by remember { mutableIntStateOf(0) }

  fun exitSelectionMode() {
    isSelectionMode = false
    selectedAlbumPaths = emptySet()
    selectedPhotoPaths = emptySet()
  }

  fun closeSearch() {
    isSearchActive = false
    searchQuery = ""
    selectedTagFilter = null
  }

  fun toggleAlbumSelection(album: GalleryAlbum) {
    selectedAlbumPaths = if (album.path in selectedAlbumPaths) {
      selectedAlbumPaths - album.path
    } else {
      selectedAlbumPaths + album.path
    }
  }

  fun togglePhotoSelection(photo: GalleryPhoto) {
    selectedPhotoPaths = if (photo.path in selectedPhotoPaths) {
      selectedPhotoPaths - photo.path
    } else {
      selectedPhotoPaths + photo.path
    }
  }

  fun grantFolderAccess(folder: GalleryFolder) {
    if (rawFolderPills.none { it.displayPath.equals(folder.displayPath, ignoreCase = true) }) {
      val updatedPills = if (folder.isCustom) {
        listOf(folder) + rawFolderPills
      } else {
        rawFolderPills + folder
      }
      rawFolderPills = updatedPills
      if (!isInspection) {
        GalleryEngine.setFolderPills(context, updatedPills, hasFullFilesPermission = true)
      }
    }
    grantedFolderPaths = if (isInspection) {
      grantedFolderPaths + folder.displayPath
    } else {
      grantedFolderPaths + GalleryEngine.setFolderPathAccessGranted(context, folder.displayPath, true)
    }
    pendingPermissionFolderPath = null
    selectedDefaultFolder = folder.folderName
    albumStack.clear()
    refreshTrigger++
  }

  fun moveFolderPill(fromIndex: Int, toIndex: Int) {
    val updatedVisible = GalleryEngine.reorderFolders(folderPills, fromIndex, toIndex)
    if (updatedVisible != folderPills) {
      val hiddenPills = rawFolderPills.filter { raw ->
        updatedVisible.none { it.displayPath.equals(raw.displayPath, ignoreCase = true) }
      }
      val updatedRaw = updatedVisible + hiddenPills
      rawFolderPills = updatedRaw
      if (!isInspection) {
        GalleryEngine.setFolderPills(context, updatedRaw, hasFullFilesPermission = true)
      }
    }
  }

  fun deleteCustomFolder(folder: GalleryFolder) {
    if (folder.isDefault) return
    isFabExpanded = false
    exitSelectionMode()
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    val updatedPills = GalleryEngine.removeCustomFolder(rawFolderPills, folder)
    rawFolderPills = updatedPills
    if (!isInspection) {
      GalleryEngine.removeCustomFolder(context, folder)
    }
    grantedFolderPaths = grantedFolderPaths.filterNot { it.equals(folder.displayPath, ignoreCase = true) }.toSet()
    if (additionalFolderPaths.isNotEmpty()) {
      val folderAbsPath = folder.customAbsolutePath
      val updatedAdditional = additionalFolderPaths.filterNot { path ->
        path.equals(folder.displayPath, ignoreCase = true) ||
          path.equals(folder.folderName, ignoreCase = true) ||
          (!folderAbsPath.isNullOrBlank() && path.equals(folderAbsPath, ignoreCase = true))
      }
      if (updatedAdditional != additionalFolderPaths) {
        additionalFolderPaths = updatedAdditional
        prefs?.edit()?.putString(PREF_KEY_GALLERY_FOLDERS, updatedAdditional.joinToString("|"))?.apply()
      }
    }
    if (pendingPermissionFolderPath?.equals(folder.displayPath, ignoreCase = true) == true) {
      pendingPermissionFolderPath = null
    }
    if (selectedDefaultFolder.equals(folder.folderName, ignoreCase = true) ||
      selectedDefaultFolder.equals(folder.displayPath, ignoreCase = true)
    ) {
      selectedDefaultFolder = null
      albumStack.clear()
    } else if (albumStack.isNotEmpty()) {
      val removedDir = GalleryEngine.resolveDirectoryForFolder(folder, effectiveRootDir)
      val isInsideRemovedFolder = albumStack.any { album ->
        album.directories.any { dir ->
          dir.absolutePath.equals(removedDir.absolutePath, ignoreCase = true) ||
            dir.absolutePath.startsWith("${removedDir.absolutePath}/", ignoreCase = true)
        }
      }
      if (isInsideRemovedFolder) {
        albumStack.clear()
      }
    }
    refreshTrigger++
  }

  val folderAccessLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    val targetPath = pendingSystemPromptFolderPath ?: pendingPermissionFolderPath
    val targetFolder = folderPills.find {
      it.displayPath.equals(targetPath, ignoreCase = true) ||
        it.folderName.equals(selectedDefaultFolder, ignoreCase = true)
    } ?: folderPills.firstOrNull() ?: GalleryDefaultFolder.DEFAULT.toGalleryFolder()
    if (result.resultCode == Activity.RESULT_OK) {
      val treeUri = result.data?.data
      if (treeUri != null) {
        try {
          val takeFlags = (result.data?.flags ?: 0) and
            (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
          val effectiveFlags = if (takeFlags != 0) {
            takeFlags
          } else {
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
          }
          context.contentResolver.takePersistableUriPermission(treeUri, effectiveFlags)
        } catch (_: Throwable) {}
      }
      val resolvedFromUri = treeUri?.let { GalleryEngine.resolveFolderFromTreeUri(it)?.toGalleryFolder() }
      grantFolderAccess(targetFolder)
      if (resolvedFromUri != null && !resolvedFromUri.displayPath.equals(targetFolder.displayPath, ignoreCase = true)) {
        grantFolderAccess(resolvedFromUri)
      }
    }
    pendingSystemPromptFolderPath = null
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
          val effectiveFlags = if (takeFlags != 0) {
            takeFlags
          } else {
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
          }
          context.contentResolver.takePersistableUriPermission(treeUri, effectiveFlags)
        } catch (_: Throwable) {}
        val resolvedFolder = GalleryEngine.resolveCustomFolderFromTreeUri(treeUri, effectiveRootDir)
        if (resolvedFolder != null) {
          grantFolderAccess(resolvedFolder)
        }
      }
    }
  }

  fun requestAddCustomFolder() {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    val customAddHandler = onRequestAddCustomFolder
    if (customAddHandler != null) {
      customAddHandler { addedFolder ->
        if (addedFolder != null) {
          grantFolderAccess(addedFolder)
        }
      }
    } else {
      try {
        val intent = GalleryEngine.createAddCustomFolderIntent(
          context = context,
          userRoot = effectiveRootDir,
        )
        addCustomFolderLauncher.launch(intent)
      } catch (_: Throwable) {}
    }
  }

  fun requestSystemFolderAccess(folder: GalleryFolder) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    pendingSystemPromptFolderPath = folder.displayPath
    val customPathHandler = onRequestFolderPathSystemAccess
    val customDefaultHandler = onRequestFolderSystemAccess
    if (customPathHandler != null) {
      customPathHandler(folder) { granted ->
        if (granted) {
          grantFolderAccess(folder)
        }
        pendingSystemPromptFolderPath = null
      }
    } else if (customDefaultHandler != null && folder.defaultFolder != null) {
      customDefaultHandler(folder.defaultFolder!!) { granted ->
        if (granted) {
          grantFolderAccess(folder)
        }
        pendingSystemPromptFolderPath = null
      }
    } else {
      try {
        val intent = GalleryEngine.createFolderAccessIntent(
          context = context,
          folder = folder,
          userRoot = effectiveRootDir,
        )
        folderAccessLauncher.launch(intent)
      } catch (_: Throwable) {
        grantFolderAccess(folder)
        pendingSystemPromptFolderPath = null
      }
    }
  }

  fun handleFolderPillTap(folder: GalleryFolder) {
    isFabExpanded = false
    exitSelectionMode()
    navigatedToRootFromInitial = true
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    if (isFolderGranted(folder)) {
      pendingPermissionFolderPath = null
      if (albumStack.isEmpty() && selectedDefaultFolder.equals(folder.folderName, ignoreCase = true)) {
        selectedDefaultFolder = null
      } else {
        selectedDefaultFolder = folder.folderName
        albumStack.clear()
      }
      refreshTrigger++
    } else {
      selectedDefaultFolder = folder.folderName
      pendingPermissionFolderPath = folder.displayPath
      albumStack.clear()
    }
  }

  fun handleGalleryBack() {
    isFabExpanded = false
    exitSelectionMode()
    when {
      albumStack.size > 1 -> {
        albumStack.removeAt(albumStack.lastIndex)
      }
      albumStack.size == 1 -> {
        if (!navigatedToRootFromInitial && initialAlbumDirectory != null && onNavigateBack != null) {
          onNavigateBack()
        } else {
          albumStack.removeAt(albumStack.lastIndex)
        }
      }
      pendingPermissionFolderPath != null || selectedDefaultFolder != null -> {
        pendingPermissionFolderPath = null
        selectedDefaultFolder = null
      }
      else -> {
        onNavigateBack?.invoke()
      }
    }
  }

  BackHandler(enabled = isFabExpanded || isSelectionMode || isSearchActive || albumStack.isNotEmpty() || pendingPermissionFolderPath != null || selectedDefaultFolder != null || onNavigateBack != null) {
    when {
      isFabExpanded -> {
        isFabExpanded = false
      }
      isSelectionMode -> {
        exitSelectionMode()
      }
      isSearchActive -> {
        closeSearch()
      }
      else -> {
        handleGalleryBack()
      }
    }
  }

  val activeRootContents: AlbumContents = remember(
    rootContents,
    selectedDefaultFolder,
    folderPills,
    effectiveGrantedFolderPaths,
    effectiveRootDir,
    refreshTrigger,
    isInspection,
  ) {
    val folderName = selectedDefaultFolder
    if (folderName.isNullOrBlank()) {
      rootContents
    } else {
      val matchingPill = folderPills.find {
        it.folderName.equals(folderName, ignoreCase = true) ||
          it.displayPath.equals(folderName, ignoreCase = true)
      }
      if (matchingPill == null) {
        rootContents
      } else if (!isFolderGranted(matchingPill)) {
        AlbumContents(
          directory = GalleryEngine.resolveDirectoryForFolder(matchingPill, effectiveRootDir),
          nestedAlbums = emptyList(),
          photos = emptyList(),
          directories = emptyList(),
        )
      } else if (isInspection && rootDirectory == null && initialFolders == null) {
        rootContents.copy(
          nestedAlbums = rootContents.nestedAlbums.filter {
            it.path.contains("/$folderName", ignoreCase = true) || it.name.equals(folderName, ignoreCase = true)
          }
        )
      } else if (matchingPill.isCustom) {
        GalleryEngine.loadFolderPillContents(
          folder = matchingPill,
          rootDirectory = effectiveRootDir,
        )
      } else {
        val matchingDirs = if (!matchingPill.customAbsolutePath.isNullOrBlank()) {
          listOf(File(matchingPill.customAbsolutePath))
        } else {
          rootContents.directories.filter { dir ->
            if (folderName.equals("Download", ignoreCase = true) || folderName.equals("Downloads", ignoreCase = true)) {
              GalleryEngine.isDownloadsDirectory(dir)
            } else {
              dir.name.equals(folderName, ignoreCase = true)
            }
          }.ifEmpty {
            listOf(GalleryEngine.resolveDirectoryForFolder(matchingPill, effectiveRootDir))
          }
        }
        GalleryEngine.loadMergedAlbumContents(matchingDirs)
      }
    }
  }

  val currentAlbumContents = remember(currentAlbum, refreshTrigger) {
    currentAlbum?.let { album ->
      GalleryEngine.loadAlbumContents(album)
    }
  }

  val rawAlbums: List<GalleryAlbum> = if (currentAlbum == null) {
    activeRootContents.nestedAlbums
  } else {
    currentAlbumContents?.nestedAlbums.orEmpty()
  }

  val rawPhotos: List<GalleryPhoto> = if (currentAlbum == null) {
    activeRootContents.photos
  } else {
    currentAlbumContents?.photos.orEmpty()
  }

  // All photos in the gallery (for background indexing) and all photos in the current scope (root or current album subtree)
  val rootAlbumViewPhotos: List<GalleryPhoto> = remember(rootContents, refreshTrigger) {
    GalleryEngine.collectAllGalleryPhotos(rootContents)
  }

  val allGalleryPhotos: List<GalleryPhoto> = remember(rootAlbumViewPhotos, activeRootContents, refreshTrigger) {
    val activePhotosList = GalleryEngine.collectAllGalleryPhotos(activeRootContents)
    (rootAlbumViewPhotos + activePhotosList).distinctBy { it.path }
  }

  val allScopePhotos: List<GalleryPhoto> = remember(currentAlbum, selectedDefaultFolder, activeRootContents, currentAlbumContents, rootAlbumViewPhotos, refreshTrigger) {
    if (currentAlbum == null && selectedDefaultFolder.isNullOrBlank()) {
      rootAlbumViewPhotos
    } else if (currentAlbum == null) {
      GalleryEngine.collectAllGalleryPhotos(activeRootContents)
    } else {
      val subtreeFiles = GalleryEngine.collectMediaFiles(listOf(currentAlbum), emptyList())
      subtreeFiles.map { file ->
        GalleryPhoto(
          file = file,
          name = file.name,
          path = file.absolutePath,
          sizeBytes = file.length(),
          lastModifiedMs = file.lastModified(),
          extension = file.extension.lowercase(Locale.ROOT),
        )
      }
    }
  }

  var selectedPhotoForViewer by remember(initialPhotoFile?.absolutePath) {
    mutableStateOf(
      initialPhotoFile?.takeIf { it.exists() && it.isFile }?.let { file ->
        GalleryPhoto(
          file = file,
          name = file.name,
          path = file.absolutePath,
          sizeBytes = file.length(),
          lastModifiedMs = file.lastModified(),
          extension = file.extension.lowercase(Locale.ROOT),
        )
      }
    )
  }
  val isViewerPlayingVideo = selectedPhotoForViewer?.isVideo == true

  // Background OCR, QR/barcode & ML Kit auto-tagging indexer (paused while a video is playing in the viewer)
  LaunchedEffect(allGalleryPhotos, isInspection, isViewerPlayingVideo) {
    if (isViewerPlayingVideo) {
      return@LaunchedEffect
    }
    if (allGalleryPhotos.isEmpty()) {
      isIndexingPhotos = false
      indexedProgressCount = 0
      indexedTotalCount = 0
      return@LaunchedEffect
    }
    try {
      GalleryEngine.indexPhotosInBackground(
        photos = allGalleryPhotos,
        cacheFile = indexCacheFile,
        context = context,
        onProgress = { indexedCount, totalToIndex, snapshot ->
          photoIndexMap = snapshot
          if (totalToIndex > 0 && indexedCount < totalToIndex) {
            isIndexingPhotos = true
            indexedProgressCount = indexedCount
            indexedTotalCount = totalToIndex
          } else {
            isIndexingPhotos = false
            indexedProgressCount = totalToIndex
            indexedTotalCount = totalToIndex
          }
        },
      )
    } finally {
      isIndexingPhotos = false
    }
  }

  val availableAutoTags: List<Pair<String, Int>> = remember(allScopePhotos, photoIndexMap) {
    GalleryEngine.extractAvailableAutoTags(allScopePhotos, photoIndexMap)
  }

  val filteredAutoTags: List<Pair<String, Int>> = remember(availableAutoTags, searchQuery, selectedTagFilter) {
    GalleryEngine.filterAutoTagsForSearch(
      availableTags = availableAutoTags,
      searchQuery = searchQuery,
      selectedTag = selectedTagFilter,
    )
  }

  val hasActiveSearchQueryOrTag = isSearchActive && (searchQuery.isNotBlank() || selectedTagFilter != null)

  val searchResult: GallerySearchResult = remember(
    rawAlbums,
    rawPhotos,
    allScopePhotos,
    photoIndexMap,
    isSearchActive,
    searchQuery,
    selectedTagFilter,
    sortOrder,
    randomSortSeed,
  ) {
    if (hasActiveSearchQueryOrTag) {
      GalleryEngine.searchGallery(
        albums = rawAlbums,
        directPhotos = rawPhotos,
        allScopePhotos = allScopePhotos,
        indexMap = photoIndexMap,
        searchQuery = searchQuery,
        selectedTag = selectedTagFilter,
        sortOrder = sortOrder,
        randomSeed = randomSortSeed,
      )
    } else {
      GallerySearchResult(
        matchingAlbums = GalleryEngine.sortAlbums(rawAlbums, sortOrder, randomSortSeed),
        matchingPhotos = GalleryEngine.sortPhotos(rawPhotos, sortOrder, randomSortSeed),
        matchSnippetsByPath = emptyMap(),
      )
    }
  }

  val searchMatchingAlbums: List<GalleryAlbum> = searchResult.matchingAlbums
  val searchMatchingPhotos: List<GalleryPhoto> = searchResult.matchingPhotos
  val matchSnippetsByPath: Map<String, String> = searchResult.matchSnippetsByPath

  val isViewingCustomFolder = remember(currentAlbum, selectedDefaultFolder, folderPills) {
    if (currentAlbum != null) {
      currentAlbum.bypassNoMedia
    } else if (!selectedDefaultFolder.isNullOrBlank()) {
      folderPills.any {
        it.isCustom && (
          it.folderName.equals(selectedDefaultFolder, ignoreCase = true) ||
            it.displayPath.equals(selectedDefaultFolder, ignoreCase = true)
        )
      }
    } else {
      false
    }
  }

  val folderGroups: List<GalleryFolderGroup> = remember(
    groupOption,
    sortOrder,
    randomSortSeed,
    activeRootContents,
    currentAlbum,
    hasActiveSearchQueryOrTag,
    searchQuery,
    selectedTagFilter,
    photoIndexMap,
    isViewingCustomFolder,
  ) {
    if (groupOption == GalleryGroupOption.FOLDERS) {
      GalleryEngine.groupByDefaultFolders(
        rootDirectories = activeRootContents.directories,
        currentAlbum = currentAlbum,
        sortOrder = sortOrder,
        searchQuery = if (hasActiveSearchQueryOrTag) searchQuery else "",
        selectedTag = if (hasActiveSearchQueryOrTag) selectedTagFilter else null,
        indexMap = photoIndexMap,
        bypassNoMedia = isViewingCustomFolder,
        randomSeed = randomSortSeed,
      )
    } else {
      emptyList()
    }
  }

  val photoGroups: List<GalleryPhotoGroup> = remember(
    groupOption,
    sortOrder,
    randomSortSeed,
    hasActiveSearchQueryOrTag,
    searchMatchingPhotos,
    allScopePhotos,
    photoIndexMap,
  ) {
    if (groupOption == GalleryGroupOption.NONE || groupOption == GalleryGroupOption.FOLDERS) {
      emptyList()
    } else {
      val sourcePhotos = if (hasActiveSearchQueryOrTag) searchMatchingPhotos else allScopePhotos
      GalleryEngine.groupPhotos(
        photos = sourcePhotos,
        groupOption = groupOption,
        sortOrder = sortOrder,
        indexMap = photoIndexMap,
        randomSeed = randomSortSeed,
      )
    }
  }

  val activeAlbums: List<GalleryAlbum> = remember(groupOption, searchMatchingAlbums, folderGroups) {
    when (groupOption) {
      GalleryGroupOption.NONE -> searchMatchingAlbums
      GalleryGroupOption.FOLDERS -> folderGroups.flatMap { it.albums }
      else -> emptyList()
    }
  }
  val activePhotos: List<GalleryPhoto> = remember(groupOption, searchMatchingPhotos, folderGroups, photoGroups) {
    when (groupOption) {
      GalleryGroupOption.NONE -> searchMatchingPhotos
      GalleryGroupOption.FOLDERS -> folderGroups.flatMap { it.photos }.distinctBy { it.path }
      else -> photoGroups.flatMap { it.photos }.distinctBy { it.path }
    }
  }

  val selectedAlbums: List<GalleryAlbum> = remember(activeAlbums, selectedAlbumPaths) {
    activeAlbums.filter { it.path in selectedAlbumPaths }
  }

  val selectedPhotos: List<GalleryPhoto> = remember(activePhotos, selectedPhotoPaths) {
    activePhotos.filter { it.path in selectedPhotoPaths }
  }

  val totalSelectableCount = activeAlbums.size + activePhotos.size
  val selectedCount = selectedAlbums.size + selectedPhotos.size

  fun toggleSelectAll() {
    if (totalSelectableCount > 0 && selectedCount == totalSelectableCount) {
      selectedAlbumPaths = emptySet()
      selectedPhotoPaths = emptySet()
    } else {
      selectedAlbumPaths = activeAlbums.map { it.path }.toSet()
      selectedPhotoPaths = activePhotos.map { it.path }.toSet()
    }
  }

  // Defer album art pre-decoding to a background coroutine on Dispatchers.IO
  LaunchedEffect(activeAlbums, isInspection) {
    if (!isInspection && activeAlbums.isNotEmpty()) {
      GalleryEngine.prefetchAlbumArt(activeAlbums)
    }
  }

  val galleryScope = rememberCoroutineScope()
  var addAlbumDialogTarget by remember { mutableStateOf<AddAlbumTarget?>(null) }
  var fileForImageEditor by remember { mutableStateOf<File?>(null) }
  var fileForVideoEditor by remember { mutableStateOf<File?>(null) }
  var inlineColorPickerHex by rememberSaveable { mutableStateOf<String?>(null) }

  fun openColorInColorsTool(hex: String) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    selectedPhotoForViewer = null
    exitSelectionMode()
    if (onOpenColorPicker != null) {
      onOpenColorPicker(hex)
    } else {
      inlineColorPickerHex = hex
    }
  }

  val activeInlineColorHex = inlineColorPickerHex
  if (activeInlineColorHex != null) {
    com.example.toolbox.ui.main.SyncToolScreenOrientation(
      tool = com.example.toolbox.ui.main.Tool.COLOR_PICKER,
      restorePreviousOnDispose = true,
    )
    BackHandler {
      inlineColorPickerHex = null
    }
    ColorPickerScreen(
      modifier = modifier,
      initialHexColor = activeInlineColorHex,
      onNavigateBack = {
        inlineColorPickerHex = null
      },
    )
    return
  }

  fun openMediaInEditor(photo: GalleryPhoto) {
    selectedPhotoForViewer = null
    exitSelectionMode()
    if (photo.isVideo) {
      fileForVideoEditor = photo.file
      onOpenVideoEditor?.invoke(photo.file)
    } else {
      fileForImageEditor = photo.file
      onOpenImageEditor?.invoke(photo.file)
    }
  }

  val activeImageEditorFile = fileForImageEditor
  if (activeImageEditorFile != null) {
    com.example.toolbox.ui.main.SyncToolScreenOrientation(
      tool = com.example.toolbox.ui.main.Tool.IMAGE_EDITOR,
      restorePreviousOnDispose = true,
    )
    ImageEditorScreen(
      modifier = modifier,
      initialFile = activeImageEditorFile,
      onNavigateBack = {
        fileForImageEditor = null
        refreshTrigger++
      },
    )
    return
  }

  val activeVideoEditorFile = fileForVideoEditor
  if (activeVideoEditorFile != null) {
    com.example.toolbox.ui.main.SyncToolScreenOrientation(
      tool = com.example.toolbox.ui.main.Tool.VIDEO_EDITOR,
      restorePreviousOnDispose = true,
    )
    VideoEditorScreen(
      initialFile = activeVideoEditorFile,
      initialDirectory = currentAlbum?.directory ?: effectiveRootDir,
      modifier = modifier,
      onNavigateBack = {
        fileForVideoEditor = null
        refreshTrigger++
      },
    )
    return
  }

  val crossToolHostState = rememberCrossToolFileHostState()
  if (crossToolHostState.hasActiveSubScreen) {
    crossToolHostState.RenderSubScreen(
      modifier = modifier,
      defaultDirectory = currentAlbum?.directory ?: effectiveRootDir,
      onReturnedFromSubScreen = { refreshTrigger++ },
    )
    return
  }

  val defaultNewAlbumDir = remember(effectiveRootDir, initialFolders) {
    initialFolders?.firstOrNull() ?: GalleryEngine.getDefaultNewAlbumFolder(effectiveRootDir)
  }

  val galleryItemActions = remember(context) {
    GalleryItemActionDispatcher(
      onOpenAlbum = { album ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isFabExpanded = false
        albumStack.add(album)
      },
      onArchiveAlbum = { album ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        crossToolHostState.filesForArchiveCompression = listOf(album.directory)
      },
      onOpenAlbumInFiles = { album ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        crossToolHostState.openInFiles(album.directory)
      },
      onShareAlbum = { album ->
        val files = GalleryEngine.collectMediaFiles(listOf(album), emptyList())
        if (files.isNotEmpty()) {
          shareMediaFiles(context, files)
        } else {
          Toast.makeText(context, "No media files found in ${album.name}", Toast.LENGTH_SHORT).show()
        }
      },
      onCutAlbum = { album ->
        clipboardState = GalleryClipboardState(
          operation = GalleryClipboardOperation.CUT,
          albums = listOf(album),
          photos = emptyList(),
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, "\"${album.name}\" cut", Toast.LENGTH_SHORT).show()
      },
      onCopyAlbum = { album ->
        clipboardState = GalleryClipboardState(
          operation = GalleryClipboardOperation.COPY,
          albums = listOf(album),
          photos = emptyList(),
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, "\"${album.name}\" copied", Toast.LENGTH_SHORT).show()
      },
      onRenameAlbum = { album ->
        crossToolHostState.fileToRename = album.directory
      },
      onAlbumInfo = { album ->
        crossToolHostState.fileForDetails = album.directory
      },
      onDeleteAlbum = { album ->
        crossToolHostState.fileToDelete = album.directory
      },
      onViewPhoto = { photo ->
        selectedPhotoForViewer = photo
        onOpenImage?.invoke(photo.file)
      },
      onEditPhoto = { photo ->
        openMediaInEditor(photo)
      },
      onInspectPhotoColor = { photo ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        crossToolHostState.inspectImageColor(photo.file)
      },
      onConvertPhoto = { photo ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        crossToolHostState.fileForConverter = photo.file
      },
      onArchivePhoto = { photo ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        crossToolHostState.filesForArchiveCompression = listOf(photo.file)
      },
      onSavePhotoToNotes = { photo, indexEntry ->
        val body = buildString {
          appendLine("File: ${photo.name}")
          appendLine("Size: ${photo.sizeFormatted} • ${photo.timestampFormatted}")
          if (indexEntry != null) {
            if (indexEntry.autoTags.isNotEmpty()) {
              appendLine("Tags: ${indexEntry.autoTags.joinToString(", ")}")
            }
            if (indexEntry.barcodeSummaries.isNotEmpty()) {
              appendLine("QR / Barcodes: ${indexEntry.barcodeSummaries.joinToString(", ")}")
            }
            if (indexEntry.ocrText.isNotBlank()) {
              appendLine()
              appendLine("Recognized Text:")
              append(indexEntry.ocrText.trim())
            }
          }
        }.trim()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        CrossToolActions.saveTextToNotes(
          context = context,
          title = photo.name,
          content = body,
          label = "Gallery",
        )
      },
      onOpenPhotoInFiles = { photo ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        crossToolHostState.openInFiles(photo.file)
      },
      onOpenPhotoWith = { photo ->
        FileManagerEngine.openFile(context, photo.file, chooseApp = true)
      },
      onSharePhoto = { photo ->
        sharePhotoFile(context, photo.file)
      },
      onCutPhoto = { photo ->
        clipboardState = GalleryClipboardState(
          operation = GalleryClipboardOperation.CUT,
          albums = emptyList(),
          photos = listOf(photo),
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, "\"${photo.name}\" cut", Toast.LENGTH_SHORT).show()
      },
      onCopyPhoto = { photo ->
        clipboardState = GalleryClipboardState(
          operation = GalleryClipboardOperation.COPY,
          albums = emptyList(),
          photos = listOf(photo),
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, "\"${photo.name}\" copied", Toast.LENGTH_SHORT).show()
      },
      onDuplicatePhoto = { photo ->
        FileManagerEngine.duplicateFile(photo.file)
        refreshTrigger++
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(context, "Duplicated \"${photo.name}\"", Toast.LENGTH_SHORT).show()
      },
      onRenamePhoto = { photo ->
        crossToolHostState.fileToRename = photo.file
      },
      onPhotoInfo = { photo ->
        crossToolHostState.fileForDetails = photo.file
      },
      onDeletePhoto = { photo ->
        crossToolHostState.fileToDelete = photo.file
      },
    )
  }

  CompositionLocalProvider(LocalGalleryItemActions provides galleryItemActions) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("gallery_screen"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
    ) {
      // Top Toolbar following DESIGN_LANGUAGE.md 5.1 & 5.5
      val indexingStatusSuffix = if (isIndexingPhotos && indexedTotalCount > 0) {
        " • Indexing $indexedProgressCount/$indexedTotalCount photos…"
      } else {
        ""
      }

      GalleryTopBar(
        title = currentAlbum?.name ?: "Gallery",
        subtext = (if (currentAlbum == null) {
          val albumWord = if (activeAlbums.size == 1) "1 album" else "${activeAlbums.size} albums"
          val modeInfo = if (viewMode == GalleryViewMode.TILE) "$albumsPerRow per row" else "List view"
          if (activePhotos.isNotEmpty()) {
            val photoWord = if (activePhotos.size == 1) "1 photo" else "${activePhotos.size} photos"
            "$albumWord • $photoWord • $modeInfo"
          } else {
            "$albumWord • $modeInfo"
          }
        } else {
          val nestedCount = activeAlbums.size
          val photoCount = activePhotos.size
          buildString {
            if (nestedCount > 0) {
              append(if (nestedCount == 1) "1 folder" else "$nestedCount folders")
              append(" • ")
            }
            append(if (photoCount == 1) "1 photo" else "$photoCount photos")
          }
        }) + indexingStatusSuffix,
        canNavigateBack = albumStack.isNotEmpty() || onNavigateBack != null,
        viewMode = viewMode,
        albumsPerRow = albumsPerRow,
        isSelectionMode = isSelectionMode,
        selectedCount = selectedCount,
        totalCount = totalSelectableCount,
        singleSelectedPhoto = if (selectedAlbums.isEmpty() && selectedPhotos.size == 1) selectedPhotos.first() else null,
        isSearchActive = isSearchActive,
        searchQuery = searchQuery,
        searchPlaceholder = if (currentAlbum != null) {
          "Search ${currentAlbum.name}, OCR text, QR, or tags..."
        } else {
          "Search photos, OCR text, QR codes, or tags..."
        },
        onSearchToggle = {
          isSearchActive = !isSearchActive
          if (!isSearchActive) {
            searchQuery = ""
            selectedTagFilter = null
          }
        },
        onCloseSearch = { closeSearch() },
        onSearchQueryChange = { searchQuery = it },
        onToggleSelectAll = { toggleSelectAll() },
        onCloseSelection = { exitSelectionMode() },
        onBulkShare = {
          val filesToShare = GalleryEngine.collectMediaFiles(selectedAlbums, selectedPhotos)
          if (filesToShare.isNotEmpty()) {
            shareMediaFiles(context, filesToShare)
          } else {
            Toast.makeText(context, "No media files found in selection", Toast.LENGTH_SHORT).show()
          }
        },
        onBulkInfo = {
          if (selectedCount > 0) {
            showBulkInfoDialog = true
          }
        },
        onBulkCut = {
          if (selectedCount > 0) {
            clipboardState = GalleryClipboardState(
              operation = GalleryClipboardOperation.CUT,
              albums = selectedAlbums,
              photos = selectedPhotos,
            )
            val count = selectedCount
            exitSelectionMode()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            Toast.makeText(context, "$count ${if (count == 1) "item" else "items"} cut", Toast.LENGTH_SHORT).show()
          }
        },
        onBulkCopy = {
          if (selectedCount > 0) {
            clipboardState = GalleryClipboardState(
              operation = GalleryClipboardOperation.COPY,
              albums = selectedAlbums,
              photos = selectedPhotos,
            )
            val count = selectedCount
            exitSelectionMode()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            Toast.makeText(context, "$count ${if (count == 1) "item" else "items"} copied", Toast.LENGTH_SHORT).show()
          }
        },
        onBulkDelete = {
          if (selectedCount > 0) {
            showBulkDeleteDialog = true
          }
        },
        onEditSinglePhoto = { photo ->
          openMediaInEditor(photo)
        },
        onBack = { handleGalleryBack() },
        onToggleViewMode = {
          if (viewMode == GalleryViewMode.LIST) {
            updateViewMode(GalleryViewMode.TILE)
            updateAlbumsPerRow(MIN_ALBUMS_PER_ROW)
          } else if (albumsPerRow < MAX_ALBUMS_PER_ROW) {
            updateAlbumsPerRow(albumsPerRow + 1)
          } else {
            updateViewMode(GalleryViewMode.LIST)
          }
        },
        onSelectViewMode = { updateViewMode(it) },
        onAlbumsPerRowChange = { updateAlbumsPerRow(it) },
      )

      // Pill & Filter Controls Bar underneath the toolbar (shows Smart Tags when in search view, otherwise navigation pills)
      GalleryNavigationAndDensityBar(
        albumStack = albumStack.toList(),
        folders = folderPills,
        grantedFolderPaths = effectiveGrantedFolderPaths,
        pendingPermissionFolder = pendingPermissionFolder,
        selectedDefaultFolder = selectedDefaultFolder,
        viewMode = viewMode,
        albumsPerRow = albumsPerRow,
        groupOption = groupOption,
        sortOrder = sortOrder,
        showSortMenu = showSortMenu,
        isSortGroupSavedForFolder = isSortGroupSavedForFolder,
        isSearchView = isSearchActive && !isSelectionMode,
        availableTags = filteredAutoTags,
        hasAnyDetectedTags = availableAutoTags.isNotEmpty(),
        selectedTag = selectedTagFilter,
        isIndexing = isIndexingPhotos,
        indexedCount = indexedProgressCount,
        totalCount = indexedTotalCount,
        onSelectTag = { tag ->
          selectedTagFilter = if (selectedTagFilter.equals(tag, ignoreCase = true)) null else tag
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        onNavigateToRoot = {
          isFabExpanded = false
          exitSelectionMode()
          navigatedToRootFromInitial = true
          pendingPermissionFolderPath = null
          selectedDefaultFolder = null
          albumStack.clear()
        },
        onSelectFolder = { folder ->
          handleFolderPillTap(folder)
        },
        onTapFolderIcon = { folder ->
          handleFolderPillTap(folder)
        },
        onMoveFolder = { fromIndex, toIndex ->
          moveFolderPill(fromIndex, toIndex)
        },
        onDeleteCustomFolder = { folder ->
          deleteCustomFolder(folder)
        },
        onAddCustomFolder = {
          requestAddCustomFolder()
        },
        onNavigateToIndex = { index ->
          isFabExpanded = false
          exitSelectionMode()
          pendingPermissionFolderPath = null
          while (albumStack.size > index + 1) {
            albumStack.removeAt(albumStack.lastIndex)
          }
        },
        onAlbumsPerRowChange = { updateAlbumsPerRow(it) },
        onOpenSortMenu = { showSortMenu = true },
        onDismissSortMenu = { showSortMenu = false },
        onSelectGroupOption = {
          updateGroupOption(it)
          showSortMenu = false
        },
        onSelectSortOrder = {
          updateSortOrder(it)
          showSortMenu = false
        },
        onToggleSaveSortGroupForFolder = {
          toggleSaveSortGroupForFolder()
        },
      )

      val folderAwaitingPermission = (
        pendingPermissionFolder ?: selectedDefaultFolder?.let { sel ->
          folderPills.find {
            it.folderName.equals(sel, ignoreCase = true) ||
              it.displayPath.equals(sel, ignoreCase = true)
          }
        }
      )?.takeIf { !isFolderGranted(it) }

      val contentBackgroundColor = GalleryEngine.resolveContentBackgroundColor(
        themeMode = NavigationPreferencesBridge.themeMode,
        systemInDarkTheme = LocalIsDarkTheme.current,
      )

      fun triggerPullRefresh() {
        val now = System.currentTimeMillis()
        if (now - lastRefreshTimeMs >= 120L) {
          lastRefreshTimeMs = now
          if (!isInspection) {
            systemHasFullFilesPermission = FileManagerEngine.hasStoragePermission(context)
          }
          if (sortOrder == GallerySortOrder.RANDOM) {
            val nextSeed = System.currentTimeMillis() + randomSortSeed + 1L
            randomSortSeed = if (nextSeed != 0L) nextSeed else 1L
          }
          refreshTrigger++
          if (albumStack.isNotEmpty()) {
            for (i in albumStack.indices) {
              val existing = albumStack[i]
              val rebuilt = if (existing.directories.size > 1) {
                GalleryEngine.buildMergedAlbum(
                  directories = existing.directories,
                  bypassNoMedia = existing.bypassNoMedia,
                ).copy(name = existing.name)
              } else {
                GalleryEngine.buildAlbum(
                  directory = existing.directory,
                  bypassNoMedia = existing.bypassNoMedia,
                ).copy(name = existing.name)
              }
              albumStack[i] = rebuilt
            }
          }
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          currentOnRefresh?.invoke()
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

      val isGallerySearchView = isSearchActive && !isSelectionMode
      val galleryRootPillIndices = remember(folderPills) {
        (0..folderPills.size).toList()
      }
      val activeGalleryRootPillIndex = remember(
        albumStack.size,
        pendingPermissionFolder,
        selectedDefaultFolder,
        folderPills,
      ) {
        if (albumStack.isNotEmpty()) {
          -1
        } else if (pendingPermissionFolder != null) {
          val idx = folderPills.indexOfFirst {
            it.displayPath.equals(pendingPermissionFolder.displayPath, ignoreCase = true)
          }
          if (idx >= 0) idx + 1 else 0
        } else if (!selectedDefaultFolder.isNullOrBlank()) {
          val idx = folderPills.indexOfFirst {
            it.folderName.equals(selectedDefaultFolder, ignoreCase = true) ||
              it.displayPath.equals(selectedDefaultFolder, ignoreCase = true)
          }
          if (idx >= 0) idx + 1 else 0
        } else {
          0
        }
      }
      val gallerySearchTagOptions = remember(filteredAutoTags) {
        listOf<String?>(null) + filteredAutoTags.map { it.first }
      }
      val activeGallerySearchTagOption = remember(gallerySearchTagOptions, selectedTagFilter) {
        gallerySearchTagOptions.firstOrNull { candidate ->
          candidate != null && selectedTagFilter != null && candidate.equals(selectedTagFilter, ignoreCase = true)
        }
      }

      // Main Content Area (Tile View with pinch-to-zoom 2..5 per row <-> List View, Horizontally Paginated across Pills)
      PullToRefreshBox(
        isRefreshing = false,
        onRefresh = { triggerPullRefresh() },
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .background(contentBackgroundColor)
          .nestedScroll(pullNestedScrollConnection)
          .testTag("gallery_pull_to_refresh")
          .testTag("gallery_content_container")
          .pinchToChangeColumns(
            enabled = true,
            isListView = viewMode == GalleryViewMode.LIST,
            columnsPerRow = albumsPerRow,
            minColumns = MIN_ALBUMS_PER_ROW,
            maxColumns = MAX_ALBUMS_PER_ROW,
            onColumnsChange = { cols ->
              val wasListView = viewMode == GalleryViewMode.LIST
              if (wasListView) {
                updateViewMode(GalleryViewMode.TILE)
              }
              val previousCols = albumsPerRow
              updateAlbumsPerRow(cols)
              if (wasListView && previousCols == cols) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            },
            onSelectListView = {
              if (viewMode != GalleryViewMode.LIST) {
                updateViewMode(GalleryViewMode.LIST)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            },
          ),
      ) {
        @Composable
        fun RenderGalleryPageBody(
          pageFolderAwaitingPermission: GalleryFolder?,
          pageAlbums: List<GalleryAlbum>,
          pagePhotos: List<GalleryPhoto>,
          pageFolderGroups: List<GalleryFolderGroup>,
          pagePhotoGroups: List<GalleryPhotoGroup>,
          pageMatchSnippets: Map<String, String>,
          pageHasSearchOrTag: Boolean,
          pageSelectedTag: String?,
          pageEmptyFolderName: String,
          isActivePage: Boolean,
        ) {
          if (pageFolderAwaitingPermission != null) {
            GalleryFolderPermissionRequestView(
              folder = pageFolderAwaitingPermission,
              onAllowAccess = {
                requestSystemFolderAccess(pageFolderAwaitingPermission)
              },
            )
          } else if (currentAlbum == null && !hasAnyGrantedFolder) {
            GalleryLockedStorageStateView()
          } else if (pageAlbums.isEmpty() && pagePhotos.isEmpty()) {
            if (pageHasSearchOrTag) {
              GallerySearchEmptyStateView(
                searchQuery = searchQuery,
                selectedTag = pageSelectedTag,
                onClearSearch = {
                  searchQuery = ""
                  selectedTagFilter = null
                },
              )
            } else {
              EmptyAlbumStateView(
                folderName = pageEmptyFolderName,
                onCreateSubfolder = {
                  addAlbumDialogTarget = if (currentAlbum == null) {
                    AddAlbumTarget.ROOT_ALBUM
                  } else {
                    AddAlbumTarget.NESTED_ALBUM_HERE
                  }
                },
              )
            }
          } else if (viewMode == GalleryViewMode.TILE) {
            GalleryTileGridView(
              albums = pageAlbums,
              photos = pagePhotos,
              folderGroups = pageFolderGroups,
              photoGroups = pagePhotoGroups,
              collapsedGroupTitles = collapsedGroupTitles,
              onToggleGroupCollapse = { title ->
                collapsedGroupTitles = if (title in collapsedGroupTitles) {
                  collapsedGroupTitles - title
                } else {
                  collapsedGroupTitles + title
                }
              },
              albumsPerRow = albumsPerRow,
              isInsideAlbum = currentAlbum != null && pageFolderGroups.isEmpty(),
              isSelectionMode = isSelectionMode,
              selectedAlbumPaths = selectedAlbumPaths,
              selectedPhotoPaths = selectedPhotoPaths,
              photoIndexMap = photoIndexMap,
              matchSnippetsByPath = pageMatchSnippets,
              isVideoPreviewEnabled = isActivePage && selectedPhotoForViewer == null,
              videoPreviewScopeKey = "${currentAlbum?.path ?: pageEmptyFolderName}:${groupOption.name}",
              videoPreviewPlayDurationMs = videoPreviewPlayDurationMs,
              videoPreviewCyclePauseDurationMs = videoPreviewCyclePauseDurationMs,
              videoPreviewScrollCooldownMs = videoPreviewScrollCooldownMs,
              onToggleAlbumSelect = { album -> toggleAlbumSelection(album) },
              onTogglePhotoSelect = { photo -> togglePhotoSelection(photo) },
              onAlbumLongClick = { album ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isFabExpanded = false
                if (!isSelectionMode) {
                  isSelectionMode = true
                  selectedAlbumPaths = setOf(album.path)
                  selectedPhotoPaths = emptySet()
                } else {
                  toggleAlbumSelection(album)
                }
              },
              onPhotoLongClick = { photo ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isFabExpanded = false
                if (!isSelectionMode) {
                  isSelectionMode = true
                  selectedPhotoPaths = setOf(photo.path)
                  selectedAlbumPaths = emptySet()
                } else {
                  togglePhotoSelection(photo)
                }
              },
              onAlbumClick = { album ->
                if (isSelectionMode) {
                  toggleAlbumSelection(album)
                } else {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  isFabExpanded = false
                  albumStack.add(album)
                }
              },
              onPhotoClick = { photo ->
                if (isSelectionMode) {
                  togglePhotoSelection(photo)
                } else {
                  selectedPhotoForViewer = photo
                  onOpenImage?.invoke(photo.file)
                }
              },
              onPhotoEdit = { photo -> openMediaInEditor(photo) },
            )
          } else {
            GalleryListView(
              albums = pageAlbums,
              photos = pagePhotos,
              folderGroups = pageFolderGroups,
              photoGroups = pagePhotoGroups,
              collapsedGroupTitles = collapsedGroupTitles,
              onToggleGroupCollapse = { title ->
                collapsedGroupTitles = if (title in collapsedGroupTitles) {
                  collapsedGroupTitles - title
                } else {
                  collapsedGroupTitles + title
                }
              },
              isSelectionMode = isSelectionMode,
              selectedAlbumPaths = selectedAlbumPaths,
              selectedPhotoPaths = selectedPhotoPaths,
              photoIndexMap = photoIndexMap,
              matchSnippetsByPath = pageMatchSnippets,
              isVideoPreviewEnabled = isActivePage && selectedPhotoForViewer == null,
              videoPreviewScopeKey = "${currentAlbum?.path ?: pageEmptyFolderName}:${groupOption.name}",
              videoPreviewPlayDurationMs = videoPreviewPlayDurationMs,
              videoPreviewCyclePauseDurationMs = videoPreviewCyclePauseDurationMs,
              videoPreviewScrollCooldownMs = videoPreviewScrollCooldownMs,
              onToggleAlbumSelect = { album -> toggleAlbumSelection(album) },
              onTogglePhotoSelect = { photo -> togglePhotoSelection(photo) },
              onAlbumLongClick = { album ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isFabExpanded = false
                if (!isSelectionMode) {
                  isSelectionMode = true
                  selectedAlbumPaths = setOf(album.path)
                  selectedPhotoPaths = emptySet()
                } else {
                  toggleAlbumSelection(album)
                }
              },
              onPhotoLongClick = { photo ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isFabExpanded = false
                if (!isSelectionMode) {
                  isSelectionMode = true
                  selectedPhotoPaths = setOf(photo.path)
                  selectedAlbumPaths = emptySet()
                } else {
                  togglePhotoSelection(photo)
                }
              },
              onAlbumClick = { album ->
                if (isSelectionMode) {
                  toggleAlbumSelection(album)
                } else {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  isFabExpanded = false
                  albumStack.add(album)
                }
              },
              onPhotoClick = { photo ->
                if (isSelectionMode) {
                  togglePhotoSelection(photo)
                } else {
                  selectedPhotoForViewer = photo
                  onOpenImage?.invoke(photo.file)
                }
              },
              onPhotoEdit = { photo -> openMediaInEditor(photo) },
            )
          }
        }

        if (isGallerySearchView) {
          ToolboxPillHorizontalPager(
            items = gallerySearchTagOptions,
            selectedItem = activeGallerySearchTagOption,
            enabled = gallerySearchTagOptions.size > 1,
            key = { _, tag -> tag ?: "__ALL_TAGS__" },
            onSelectItem = { tag ->
              selectedTagFilter = tag
            },
            modifier = Modifier.fillMaxSize(),
          ) { pageTag ->
            val isActiveTagPage = pageTag == activeGallerySearchTagOption
            if (isActiveTagPage) {
              RenderGalleryPageBody(
                pageFolderAwaitingPermission = folderAwaitingPermission,
                pageAlbums = activeAlbums,
                pagePhotos = activePhotos,
                pageFolderGroups = folderGroups,
                pagePhotoGroups = photoGroups,
                pageMatchSnippets = matchSnippetsByPath,
                pageHasSearchOrTag = hasActiveSearchQueryOrTag,
                pageSelectedTag = selectedTagFilter,
                pageEmptyFolderName = currentAlbum?.name ?: "Gallery",
                isActivePage = true,
              )
            } else {
              val pageHasSearch = searchQuery.isNotBlank() || pageTag != null
              val pageSearchRes = remember(rawAlbums, rawPhotos, allScopePhotos, photoIndexMap, searchQuery, pageTag, sortOrder, randomSortSeed) {
                if (pageHasSearch) {
                  GalleryEngine.searchGallery(
                    albums = rawAlbums,
                    directPhotos = rawPhotos,
                    allScopePhotos = allScopePhotos,
                    indexMap = photoIndexMap,
                    searchQuery = searchQuery,
                    selectedTag = pageTag,
                    sortOrder = sortOrder,
                    randomSeed = randomSortSeed,
                  )
                } else {
                  GallerySearchResult(
                    matchingAlbums = GalleryEngine.sortAlbums(rawAlbums, sortOrder, randomSortSeed),
                    matchingPhotos = GalleryEngine.sortPhotos(rawPhotos, sortOrder, randomSortSeed),
                    matchSnippetsByPath = emptyMap(),
                  )
                }
              }
              val pageFGroups = remember(groupOption, activeRootContents, currentAlbum, sortOrder, randomSortSeed, pageHasSearch, searchQuery, pageTag, photoIndexMap, isViewingCustomFolder) {
                if (groupOption == GalleryGroupOption.FOLDERS) {
                  GalleryEngine.groupByDefaultFolders(
                    rootDirectories = activeRootContents.directories,
                    currentAlbum = currentAlbum,
                    sortOrder = sortOrder,
                    searchQuery = if (pageHasSearch) searchQuery else "",
                    selectedTag = if (pageHasSearch) pageTag else null,
                    indexMap = photoIndexMap,
                    bypassNoMedia = isViewingCustomFolder,
                    randomSeed = randomSortSeed,
                  )
                } else {
                  emptyList()
                }
              }
              val pagePGroups = remember(groupOption, sortOrder, randomSortSeed, pageHasSearch, pageSearchRes, allScopePhotos, photoIndexMap) {
                if (groupOption == GalleryGroupOption.NONE || groupOption == GalleryGroupOption.FOLDERS) {
                  emptyList()
                } else {
                  GalleryEngine.groupPhotos(
                    photos = if (pageHasSearch) pageSearchRes.matchingPhotos else allScopePhotos,
                    groupOption = groupOption,
                    sortOrder = sortOrder,
                    indexMap = photoIndexMap,
                    randomSeed = randomSortSeed,
                  )
                }
              }
              val pAlbums = when (groupOption) {
                GalleryGroupOption.NONE -> pageSearchRes.matchingAlbums
                GalleryGroupOption.FOLDERS -> pageFGroups.flatMap { it.albums }
                else -> emptyList()
              }
              val pPhotos = when (groupOption) {
                GalleryGroupOption.NONE -> pageSearchRes.matchingPhotos
                GalleryGroupOption.FOLDERS -> pageFGroups.flatMap { it.photos }.distinctBy { it.path }
                else -> pagePGroups.flatMap { it.photos }.distinctBy { it.path }
              }
              RenderGalleryPageBody(
                pageFolderAwaitingPermission = folderAwaitingPermission,
                pageAlbums = pAlbums,
                pagePhotos = pPhotos,
                pageFolderGroups = pageFGroups,
                pagePhotoGroups = pagePGroups,
                pageMatchSnippets = pageSearchRes.matchSnippetsByPath,
                pageHasSearchOrTag = pageHasSearch,
                pageSelectedTag = pageTag,
                pageEmptyFolderName = currentAlbum?.name ?: "Gallery",
                isActivePage = false,
              )
            }
          }
        } else {
          ToolboxPillHorizontalPager(
            items = galleryRootPillIndices,
            selectedItem = activeGalleryRootPillIndex,
            enabled = !isSelectionMode && albumStack.isEmpty() && galleryRootPillIndices.size > 1,
            key = { _, pillIdx ->
              if (pillIdx <= 0) "__ALBUMS_ROOT__" else "folder_${folderPills.getOrNull(pillIdx - 1)?.displayPath ?: pillIdx}"
            },
            onSelectItem = { pillIdx ->
              if (pillIdx <= 0) {
                isFabExpanded = false
                exitSelectionMode()
                navigatedToRootFromInitial = true
                pendingPermissionFolderPath = null
                selectedDefaultFolder = null
                albumStack.clear()
              } else {
                val folder = folderPills.getOrNull(pillIdx - 1)
                if (folder != null) {
                  handleFolderPillTap(folder)
                }
              }
            },
            modifier = Modifier.fillMaxSize(),
          ) { pagePillIdx ->
            val isActiveRootPage = pagePillIdx == activeGalleryRootPillIndex || albumStack.isNotEmpty()
            if (isActiveRootPage) {
              RenderGalleryPageBody(
                pageFolderAwaitingPermission = folderAwaitingPermission,
                pageAlbums = activeAlbums,
                pagePhotos = activePhotos,
                pageFolderGroups = folderGroups,
                pagePhotoGroups = photoGroups,
                pageMatchSnippets = matchSnippetsByPath,
                pageHasSearchOrTag = hasActiveSearchQueryOrTag,
                pageSelectedTag = selectedTagFilter,
                pageEmptyFolderName = currentAlbum?.name ?: "Gallery",
                isActivePage = true,
              )
            } else {
              val pageFolder = if (pagePillIdx > 0) folderPills.getOrNull(pagePillIdx - 1) else null
              val pageUnpermittedFolder = pageFolder?.takeIf { !isFolderGranted(it) }
              val pageContents = remember(pageFolder, rootContents, effectiveGrantedFolderPaths, effectiveRootDir, refreshTrigger, isInspection) {
                if (pageFolder == null) {
                  rootContents
                } else if (!isFolderGranted(pageFolder)) {
                  AlbumContents(
                    directory = GalleryEngine.resolveDirectoryForFolder(pageFolder, effectiveRootDir),
                    nestedAlbums = emptyList(),
                    photos = emptyList(),
                    directories = emptyList(),
                  )
                } else if (isInspection && rootDirectory == null && initialFolders == null) {
                  rootContents.copy(
                    nestedAlbums = rootContents.nestedAlbums.filter {
                      it.path.contains("/${pageFolder.folderName}", ignoreCase = true) ||
                        it.name.equals(pageFolder.folderName, ignoreCase = true)
                    }
                  )
                } else if (pageFolder.isCustom) {
                  GalleryEngine.loadFolderPillContents(
                    folder = pageFolder,
                    rootDirectory = effectiveRootDir,
                  )
                } else {
                  val matchingDirs = if (!pageFolder.customAbsolutePath.isNullOrBlank()) {
                    listOf(File(pageFolder.customAbsolutePath))
                  } else {
                    rootContents.directories.filter { dir ->
                      if (pageFolder.folderName.equals("Download", ignoreCase = true) || pageFolder.folderName.equals("Downloads", ignoreCase = true)) {
                        GalleryEngine.isDownloadsDirectory(dir)
                      } else {
                        dir.name.equals(pageFolder.folderName, ignoreCase = true)
                      }
                    }.ifEmpty {
                      listOf(GalleryEngine.resolveDirectoryForFolder(pageFolder, effectiveRootDir))
                    }
                  }
                  GalleryEngine.loadMergedAlbumContents(matchingDirs)
                }
              }
              val pageScopePhotos = remember(pageFolder, pageContents, rootAlbumViewPhotos, refreshTrigger) {
                if (pageFolder == null) rootAlbumViewPhotos else GalleryEngine.collectAllGalleryPhotos(pageContents)
              }
              val pageSortedAlbums = remember(pageContents.nestedAlbums, sortOrder, randomSortSeed) {
                GalleryEngine.sortAlbums(pageContents.nestedAlbums, sortOrder, randomSortSeed)
              }
              val pageSortedPhotos = remember(pageContents.photos, sortOrder, randomSortSeed) {
                GalleryEngine.sortPhotos(pageContents.photos, sortOrder, randomSortSeed)
              }
              val pageFGroups = remember(groupOption, pageContents.directories, sortOrder, randomSortSeed, photoIndexMap, pageFolder) {
                if (groupOption == GalleryGroupOption.FOLDERS) {
                  GalleryEngine.groupByDefaultFolders(
                    rootDirectories = pageContents.directories,
                    currentAlbum = null,
                    sortOrder = sortOrder,
                    searchQuery = "",
                    selectedTag = null,
                    indexMap = photoIndexMap,
                    bypassNoMedia = pageFolder?.isCustom == true,
                    randomSeed = randomSortSeed,
                  )
                } else {
                  emptyList()
                }
              }
              val pagePGroups = remember(groupOption, sortOrder, randomSortSeed, pageScopePhotos, photoIndexMap) {
                if (groupOption == GalleryGroupOption.NONE || groupOption == GalleryGroupOption.FOLDERS) {
                  emptyList()
                } else {
                  GalleryEngine.groupPhotos(
                    photos = pageScopePhotos,
                    groupOption = groupOption,
                    sortOrder = sortOrder,
                    indexMap = photoIndexMap,
                    randomSeed = randomSortSeed,
                  )
                }
              }
              val pAlbums = when (groupOption) {
                GalleryGroupOption.NONE -> pageSortedAlbums
                GalleryGroupOption.FOLDERS -> pageFGroups.flatMap { it.albums }
                else -> emptyList()
              }
              val pPhotos = when (groupOption) {
                GalleryGroupOption.NONE -> pageSortedPhotos
                GalleryGroupOption.FOLDERS -> pageFGroups.flatMap { it.photos }.distinctBy { it.path }
                else -> pagePGroups.flatMap { it.photos }.distinctBy { it.path }
              }
              RenderGalleryPageBody(
                pageFolderAwaitingPermission = pageUnpermittedFolder,
                pageAlbums = pAlbums,
                pagePhotos = pPhotos,
                pageFolderGroups = pageFGroups,
                pagePhotoGroups = pagePGroups,
                pageMatchSnippets = emptyMap(),
                pageHasSearchOrTag = false,
                pageSelectedTag = null,
                pageEmptyFolderName = pageFolder?.pillLabel ?: "Gallery",
                isActivePage = false,
              )
            }
          }
        }
      }
    }

    // Scrim overlay when speed dial FAB is expanded
    AnimatedVisibility(
      visible = isFabExpanded && !isSelectionMode,
      enter = fadeIn(tween(150)),
      exit = fadeOut(tween(150)),
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.32f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
          ) {
            isFabExpanded = false
          },
      )
    }

    // Speed dial FAB menu (hidden during multi-select, matches PlantScheduleScreen and RecipeBookScreen)
    if (!isSelectionMode) {
      Column(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Mini FABs sliding up from underneath
        AnimatedVisibility(
          visible = isFabExpanded,
          enter = fadeIn(tween(160)) + slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMediumLow,
            ),
          ) + expandVertically(),
          exit = fadeOut(tween(120)) + slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(140),
          ) + shrinkVertically(),
        ) {
          Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            GalleryMiniFab(
              label = "Select",
              icon = Icons.Default.Check,
              testTag = "gallery_select_fab_button",
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isFabExpanded = false
                isSelectionMode = true
                selectedAlbumPaths = emptySet()
                selectedPhotoPaths = emptySet()
              },
            )
            GalleryMiniFab(
              label = "New album",
              icon = Icons.Default.CreateNewFolder,
              testTag = "gallery_new_album_fab_button",
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isFabExpanded = false
                addAlbumDialogTarget = AddAlbumTarget.ROOT_ALBUM
              },
            )
            if (currentAlbum != null) {
              GalleryMiniFab(
                label = "New album here",
                icon = Icons.Default.FolderOpen,
                testTag = "gallery_new_album_here_fab_button",
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  isFabExpanded = false
                  addAlbumDialogTarget = AddAlbumTarget.NESTED_ALBUM_HERE
                },
              )
            }
          }
        }

        val addIconRotation by animateFloatAsState(
          targetValue = if (isFabExpanded) 135f else 0f,
          label = "gallery_fab_rotation",
        )

        FloatingActionButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            isFabExpanded = !isFabExpanded
          },
          shape = CircleShape,
          containerColor = if (isFabExpanded) {
            MaterialTheme.colorScheme.surfaceContainerHighest
          } else {
            MaterialTheme.colorScheme.primaryContainer
          },
          contentColor = if (isFabExpanded) {
            MaterialTheme.colorScheme.onSurfaceVariant
          } else {
            MaterialTheme.colorScheme.onPrimaryContainer
          },
          modifier = Modifier.testTag("gallery_fab_menu_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = if (isFabExpanded) "Close gallery actions" else "Gallery actions",
            modifier = Modifier.rotate(addIconRotation),
          )
        }
      }
    }

    // Floating Paste Bar (shown when albums/photos are in clipboard to copy/cut)
    clipboardState?.let { clip ->
      val pasteTargetDir = currentAlbum?.directory ?: defaultNewAlbumDir
      Surface(
        shape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(20.dp),
        tonalElevation = 6.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = if (isSelectionMode) 16.dp else 76.dp, start = 16.dp, end = 16.dp)
          .testTag("gallery_paste_bar"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (clip.operation == GalleryClipboardOperation.CUT) {
              Icons.Default.ContentCut
            } else {
              Icons.Default.ContentCopy
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "${clip.totalCount} ${if (clip.operation == GalleryClipboardOperation.CUT) "cut" else "copied"}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
          Button(
            onClick = {
              val count = if (clip.operation == GalleryClipboardOperation.CUT) {
                GalleryEngine.moveSelectedItems(clip.albums, clip.photos, pasteTargetDir)
              } else {
                GalleryEngine.copySelectedItems(clip.albums, clip.photos, pasteTargetDir)
              }
              clipboardState = null
              refreshTrigger++
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              Toast.makeText(context, "Pasted $count ${if (count == 1) "item" else "items"}", Toast.LENGTH_SHORT).show()
            },
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("action_paste_here"),
          ) {
            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Paste here")
          }
          IconButton(
            onClick = { clipboardState = null },
            modifier = Modifier
              .size(32.dp)
              .testTag("action_cancel_paste"),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Cancel paste")
          }
        }
      }
    }
  }

  // Full-screen photo preview dialog
  selectedPhotoForViewer?.let { photo ->
    GalleryPhotoViewerDialog(
      photos = activePhotos,
      initialPhoto = photo,
      photoIndexMap = photoIndexMap,
      onPhotoIndexed = { entry ->
        GalleryEngine.putCachedPhotoIndex(entry)
        val updatedMap = photoIndexMap + (entry.path to entry)
        photoIndexMap = updatedMap
        galleryScope.launch(Dispatchers.IO) {
          GalleryEngine.saveIndexCacheToDisk(indexCacheFile, updatedMap)
        }
      },
      onDismiss = { selectedPhotoForViewer = null },
      onEdit = { editedPhoto ->
        openMediaInEditor(editedPhoto)
      },
      onShare = { sharedPhoto ->
        sharePhotoFile(context, sharedPhoto.file)
      },
      onDelete = { deletedPhoto ->
        val currentIndex = activePhotos.indexOfFirst { it.path == deletedPhoto.path }
        val remainingPhotos = activePhotos.filterNot { it.path == deletedPhoto.path }
        val deletedCount = GalleryEngine.deleteSelectedItems(emptyList(), listOf(deletedPhoto))
        if (deletedCount > 0) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          selectedPhotoPaths = selectedPhotoPaths - deletedPhoto.path
          refreshTrigger++
          selectedPhotoForViewer = if (remainingPhotos.isEmpty()) {
            null
          } else {
            val nextIndex = currentIndex.coerceIn(0, remainingPhotos.lastIndex)
            remainingPhotos[nextIndex]
          }
          Toast.makeText(
            context,
            "Deleted ${deletedPhoto.name}",
            Toast.LENGTH_SHORT,
          ).show()
        }
      },
      onOpenColorPicker = { hex ->
        openColorInColorsTool(hex)
      },
    )
  }

  // Add / Create Folder Dialog
  addAlbumDialogTarget?.let { target ->
    val isRootTarget = target == AddAlbumTarget.ROOT_ALBUM || currentAlbum == null
    val targetParentDir = if (isRootTarget) {
      defaultNewAlbumDir
    } else {
      currentAlbum.directory
    }
    AddGalleryFolderDialog(
      parentDirectory = targetParentDir,
      isRootLevel = isRootTarget,
      onDismiss = { addAlbumDialogTarget = null },
      onConfirm = { folderName ->
        val newDir = File(targetParentDir, folderName.trim())
        newDir.mkdirs()
        refreshTrigger++
        addAlbumDialogTarget = null
      },
    )
  }

  if (showBulkInfoDialog) {
    GalleryBulkInfoDialog(
      albums = selectedAlbums,
      photos = selectedPhotos,
      onDismiss = { showBulkInfoDialog = false },
    )
  }

  if (showBulkDeleteDialog) {
    GalleryBulkDeleteConfirmDialog(
      albums = selectedAlbums,
      photos = selectedPhotos,
      onDismiss = { showBulkDeleteDialog = false },
      onConfirm = {
        val deletedCount = GalleryEngine.deleteSelectedItems(selectedAlbums, selectedPhotos)
        showBulkDeleteDialog = false
        exitSelectionMode()
        refreshTrigger++
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        Toast.makeText(
          context,
          "Deleted $deletedCount ${if (deletedCount == 1) "item" else "items"}",
          Toast.LENGTH_SHORT,
        ).show()
      },
    )
  }

  crossToolHostState.RenderFileDialogs(
    onFileMutated = { refreshTrigger++ },
  )
  }
}

@Composable
private fun GalleryMiniFab(
  label: String,
  icon: ImageVector,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.clickable(
      interactionSource = remember { MutableInteractionSource() },
      indication = null,
      onClick = onClick,
    ),
  ) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 2.dp,
      shadowElevation = 2.dp,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      )
    }
    SmallFloatingActionButton(
      onClick = onClick,
      shape = CircleShape,
      containerColor = MaterialTheme.colorScheme.secondaryContainer,
      contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier.testTag(testTag),
    ) {
      Icon(icon, contentDescription = label)
    }
  }
}

@Composable
private fun GalleryTopBar(
  title: String,
  subtext: String,
  canNavigateBack: Boolean,
  viewMode: GalleryViewMode,
  albumsPerRow: Int = DEFAULT_ALBUMS_PER_ROW,
  isSelectionMode: Boolean = false,
  selectedCount: Int = 0,
  totalCount: Int = 0,
  singleSelectedPhoto: GalleryPhoto? = null,
  isSearchActive: Boolean = false,
  searchQuery: String = "",
  searchPlaceholder: String = "Search photos, OCR text, QR codes, or tags...",
  onSearchToggle: () -> Unit = {},
  onCloseSearch: () -> Unit = {},
  onSearchQueryChange: (String) -> Unit = {},
  onToggleSelectAll: () -> Unit = {},
  onCloseSelection: () -> Unit = {},
  onBulkShare: () -> Unit = {},
  onBulkInfo: () -> Unit = {},
  onBulkCut: () -> Unit = {},
  onBulkCopy: () -> Unit = {},
  onBulkDelete: () -> Unit = {},
  onEditSinglePhoto: (GalleryPhoto) -> Unit = {},
  onBack: () -> Unit,
  onToggleViewMode: () -> Unit,
  onSelectViewMode: (GalleryViewMode) -> Unit,
  onAlbumsPerRowChange: (Int) -> Unit = {},
) {
  val focusManager = LocalFocusManager.current

  ToolboxTopBar(
    title = title,
    subtext = subtext,
    icon = Icons.Default.PhotoLibrary,
    onNavigateBack = if (canNavigateBack) onBack else null,
    backContentDescription = "Back",
    backButtonTestTag = "gallery_back_button",
    titleTestTag = "gallery_header_title",
    subtextTestTag = "gallery_header_subtitle",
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
      searchContentDescription = "Search gallery, OCR text, QR codes, and tags",
      closeContentDescription = "Close search",
      clearContentDescription = "Clear search query",
      toggleButtonTestTag = "gallery_search_toggle",
      searchBarTestTag = "gallery_toolbar_search_bar",
      closeButtonTestTag = "gallery_search_close",
      inputTestTag = "gallery_search_input",
      clearButtonTestTag = "gallery_search_clear",
      onSearchImeAction = { focusManager.clearFocus() },
    ),
    selectionState = if (isSelectionMode) {
      ToolboxTopBarSelectionState(
        selectedCount = selectedCount,
        totalCount = totalCount,
        onToggleSelectAll = onToggleSelectAll,
        onCloseSelection = onCloseSelection,
        countTextTestTag = "gallery_selection_count_label",
        actions = {
          var showOverflowMenu by remember { mutableStateOf(false) }
          val hasSelection = selectedCount > 0

          IconButton(
            onClick = onBulkShare,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_share"),
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = "Share",
              tint = if (hasSelection) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onBulkInfo,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_info"),
          ) {
            Icon(
              imageVector = Icons.Default.Info,
              contentDescription = "Info",
              tint = if (hasSelection) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onBulkCut,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_cut"),
          ) {
            Icon(
              imageVector = Icons.Default.ContentCut,
              contentDescription = "Cut",
              tint = if (hasSelection) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onBulkCopy,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_copy"),
          ) {
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = "Copy",
              tint = if (hasSelection) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
              },
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = onBulkDelete,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_delete"),
          ) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete",
              tint = if (hasSelection) {
                MaterialTheme.colorScheme.error
              } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.38f)
              },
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
                contentDescription = "More actions",
                modifier = Modifier.size(20.dp),
              )
            }

            DropdownMenu(
              expanded = showOverflowMenu,
              onDismissRequest = { showOverflowMenu = false },
            ) {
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
              DropdownMenuItem(
                text = { Text("Info") },
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkInfo()
                },
                modifier = Modifier.testTag("action_selection_info"),
              )
              DropdownMenuItem(
                text = { Text("Cut") },
                leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkCut()
                },
                modifier = Modifier.testTag("action_selection_cut"),
              )
              DropdownMenuItem(
                text = { Text("Copy") },
                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkCopy()
                },
                modifier = Modifier.testTag("action_selection_copy"),
              )
              if (singleSelectedPhoto != null) {
                DropdownMenuItem(
                  text = { Text("Edit") },
                  leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                  onClick = {
                    showOverflowMenu = false
                    onEditSinglePhoto(singleSelectedPhoto)
                  },
                  modifier = Modifier.testTag("action_selection_edit"),
                )
              }
              DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                  )
                },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkDelete()
                },
                modifier = Modifier.testTag("action_selection_delete"),
              )
              HorizontalDivider()
              DropdownMenuItem(
                text = {
                  Text(if (selectedCount == totalCount && totalCount > 0) "Deselect all" else "Select all")
                },
                leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onToggleSelectAll()
                },
                modifier = Modifier.testTag("action_selection_select_all"),
              )
              DropdownMenuItem(
                text = { Text("Exit selection") },
                leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onCloseSelection()
                },
                modifier = Modifier.testTag("action_selection_exit"),
              )
            }
          }
        },
      )
    } else {
      null
    },
    actions = {
      ToolboxViewModeCycleButton(
        isListView = viewMode == GalleryViewMode.LIST,
        columnsPerRow = albumsPerRow,
        minColumns = MIN_ALBUMS_PER_ROW,
        maxColumns = MAX_ALBUMS_PER_ROW,
        onSelectListView = { onSelectViewMode(GalleryViewMode.LIST) },
        onSelectGridColumns = { cols ->
          onSelectViewMode(GalleryViewMode.TILE)
          onAlbumsPerRowChange(cols)
        },
        buttonTestTag = "gallery_view_mode_toggle",
        countTestTag = "gallery_albums_per_row_count",
        gridContentDescription = "$albumsPerRow albums per row",
      )
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalleryNavigationAndDensityBar(
  albumStack: List<GalleryAlbum>,
  folders: List<GalleryFolder> = DEFAULT_GALLERY_FOLDERS,
  grantedFolderPaths: Set<String> = emptySet(),
  pendingPermissionFolder: GalleryFolder? = null,
  selectedDefaultFolder: String? = null,
  viewMode: GalleryViewMode,
  albumsPerRow: Int,
  groupOption: GalleryGroupOption = GalleryGroupOption.DEFAULT,
  sortOrder: GallerySortOrder,
  showSortMenu: Boolean,
  isSortGroupSavedForFolder: Boolean = false,
  isSearchView: Boolean = false,
  availableTags: List<Pair<String, Int>> = emptyList(),
  hasAnyDetectedTags: Boolean = availableTags.isNotEmpty(),
  selectedTag: String? = null,
  isIndexing: Boolean = false,
  indexedCount: Int = 0,
  totalCount: Int = 0,
  onSelectTag: (String) -> Unit = {},
  onNavigateToRoot: () -> Unit,
  onSelectFolder: (GalleryFolder) -> Unit = {},
  onTapFolderIcon: (GalleryFolder) -> Unit = {},
  onMoveFolder: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
  onDeleteCustomFolder: (GalleryFolder) -> Unit = {},
  onAddCustomFolder: () -> Unit = {},
  onNavigateToIndex: (Int) -> Unit,
  onAlbumsPerRowChange: (Int) -> Unit,
  onOpenSortMenu: () -> Unit,
  onDismissSortMenu: () -> Unit,
  onSelectGroupOption: (GalleryGroupOption) -> Unit = {},
  onSelectSortOrder: (GallerySortOrder) -> Unit,
  onToggleSaveSortGroupForFolder: () -> Unit = {},
) {
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val scrollState = rememberScrollState()

  val currentFolders by rememberUpdatedState(folders)
  val currentOnMoveFolder by rememberUpdatedState(onMoveFolder)
  val pillBounds = remember { mutableMapOf<String, Rect>() }
  var albumsPillBounds by remember { mutableStateOf<Rect?>(null) }
  var barCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

  var draggedFolder by remember { mutableStateOf<GalleryFolder?>(null) }
  var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }
  var grabOffsetFromCenter by remember { mutableStateOf(Offset.Zero) }
  var draggedPillSize by remember { mutableStateOf<IntSize?>(null) }

  val maxHitSlopPx = with(density) { 24.dp.toPx() }
  val leftEdgeScrollZonePx = with(density) { 36.dp.toPx() }
  val rightEdgeScrollZonePx = with(density) { 112.dp.toPx() }
  val floatingButtonsExcludeZonePx = with(density) { 92.dp.toPx() }
  val edgeScrollStepPx = with(density) { 10.dp.toPx() }

  fun isGrantedFolder(folder: GalleryFolder): Boolean {
    return grantedFolderPaths.any { it.equals(folder.displayPath, ignoreCase = true) }
  }

  LaunchedEffect(folders) {
    val activePaths = folders.map { it.displayPath }
    pillBounds.keys.retainAll { path ->
      activePaths.any { it.equals(path, ignoreCase = true) }
    }
  }

  val floatingCount = if (isSearchView) 1 else 2

  ToolboxPillNavigationBar(
    barTestTag = "gallery_pill_bar",
    scrollState = scrollState,
    scrollEnabled = draggedFolder == null,
    floatingButtonsCount = floatingCount,
    modifier = Modifier
      .onGloballyPositioned { coords ->
        barCoordinates = coords
      }
      .pointerInput(isSearchView, viewMode) {
        if (isSearchView) return@pointerInput
        detectDragGesturesAfterLongPress(
          onDragStart = { startOffset ->
            val barWidth = (barCoordinates?.size?.width ?: 0).toFloat()
            if (barWidth > 0f && startOffset.x >= barWidth - floatingButtonsExcludeZonePx) {
              return@detectDragGesturesAfterLongPress
            }
            // The "Albums" pill is fixed to the front of the list and cannot be dragged
            if (albumsPillBounds?.contains(startOffset) == true) {
              return@detectDragGesturesAfterLongPress
            }
            val directHit = currentFolders.firstOrNull { folder ->
              pillBounds[folder.displayPath]?.contains(startOffset) == true
            }
            val hitFolder = directHit ?: currentFolders.minByOrNull { folder ->
              val rect = pillBounds[folder.displayPath] ?: return@minByOrNull Float.MAX_VALUE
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
            }?.takeIf { folder ->
              val rect = pillBounds[folder.displayPath] ?: return@takeIf false
              val dx = when {
                startOffset.x < rect.left -> rect.left - startOffset.x
                startOffset.x > rect.right -> startOffset.x - rect.right
                else -> 0f
              }
              val albumsRect = albumsPillBounds
              val closerToAlbums = albumsRect != null &&
                abs(startOffset.x - albumsRect.center.x) < abs(startOffset.x - rect.center.x)
              dx <= maxHitSlopPx && !closerToAlbums
            }

            if (hitFolder != null) {
              val rect = pillBounds[hitFolder.displayPath]
              draggedFolder = hitFolder
              dragPointerOffset = startOffset
              grabOffsetFromCenter = if (rect != null) {
                startOffset - rect.center
              } else {
                Offset.Zero
              }
              draggedPillSize = rect?.let { IntSize(it.width.roundToInt(), it.height.roundToInt()) }
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
          },
          onDrag = { change, dragAmount ->
            val activeFolder = draggedFolder ?: return@detectDragGesturesAfterLongPress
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

            val fromIndex = currentFolders.indexOfFirst {
              it.displayPath.equals(activeFolder.displayPath, ignoreCase = true)
            }
            if (fromIndex >= 0 && currentFolders.size > 1) {
              // Target index is constrained within currentFolders (after the fixed "Albums" pill at the front)
              val targetIndex = currentFolders.indices.minByOrNull { idx ->
                val rect = pillBounds[currentFolders[idx].displayPath]
                if (rect != null) abs(desiredCenter.x - rect.center.x) else Float.MAX_VALUE
              }
              if (targetIndex != null && targetIndex != fromIndex) {
                currentOnMoveFolder(fromIndex, targetIndex)
              }
            }
          },
          onDragEnd = {
            draggedFolder = null
            dragPointerOffset = Offset.Zero
            grabOffsetFromCenter = Offset.Zero
            draggedPillSize = null
          },
          onDragCancel = {
            draggedFolder = null
            dragPointerOffset = Offset.Zero
            grabOffsetFromCenter = Offset.Zero
            draggedPillSize = null
          },
        )
      },
    pills = {
      if (isSearchView) {
        Row(
          modifier = Modifier
            .testTag("gallery_search_tag_filter_bar")
            .testTag("gallery_search_tag_chips_row"),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = "Smart tags",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .size(16.dp)
              .testTag("gallery_search_tags_icon"),
          )

          if (availableTags.isEmpty()) {
            Text(
              text = when {
                isIndexing && totalCount > 0 -> "Scanning photos ($indexedCount/$totalCount)…"
                hasAnyDetectedTags -> "No matching tags"
                else -> "No tags detected yet"
              },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("gallery_search_tags_empty_label"),
            )
          } else {
            availableTags.forEach { (tag, count) ->
              val isSelected = selectedTag != null && selectedTag.equals(tag, ignoreCase = true)
              ToolboxPillNavigationItem(
                selected = isSelected,
                onClick = { onSelectTag(tag) },
                leadingIcon = when {
                  tag.equals("QR Code", ignoreCase = true) || tag.equals("Barcode", ignoreCase = true) ->
                    Icons.Default.QrCode2
                  tag.equals("Text", ignoreCase = true) ||
                    tag.equals("Document", ignoreCase = true) ||
                    tag.equals("Receipt", ignoreCase = true) ||
                    tag.equals("Notes", ignoreCase = true) ->
                    Icons.Default.DocumentScanner
                  else -> Icons.AutoMirrored.Filled.Label
                },
                label = "$tag ($count)",
                testTag = "gallery_tag_filter_$tag",
              )
            }
          }
        }
      } else {
        // Navigation pills sized identically to navigation pills in other tools (FilterChip with 20.dp shape);
        // "Albums" is always fixed to the front of the list, followed by reorderable folder pills.
        Row(
          modifier = Modifier.testTag("gallery_breadcrumbs"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.testTag("gallery_breadcrumb_chain"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
          ) {
            val isAtRootAll = albumStack.isEmpty() && selectedDefaultFolder.isNullOrBlank() && pendingPermissionFolder == null
            ToolboxPillNavigationItem(
              selected = isAtRootAll,
              onClick = {
                if (draggedFolder == null) {
                  onNavigateToRoot()
                }
              },
              leadingIcon = Icons.Default.PhotoLibrary,
              label = GALLERY_ALBUMS_PILL_NAME,
              testTag = "gallery_breadcrumb_root",
              modifier = Modifier.onGloballyPositioned { coords ->
                val barCoords = barCoordinates
                if (barCoords != null && barCoords.isAttached && coords.isAttached) {
                  albumsPillBounds = barCoords.localBoundingBoxOf(coords, clipBounds = false)
                }
              },
            )

            albumStack.forEachIndexed { index, album ->
              Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                  .size(16.dp)
                  .testTag("gallery_breadcrumb_chevron_${album.name}"),
              )
              val isCurrent = index == albumStack.lastIndex
              ToolboxPillNavigationItem(
                selected = isCurrent,
                onClick = {
                  if (draggedFolder == null) {
                    onNavigateToIndex(index)
                  }
                },
                leadingIcon = Icons.Default.Folder,
                label = album.name,
                testTag = "gallery_breadcrumb_${album.name}",
              )
            }
          }

          folders.forEach { folder ->
            val isGranted = isGrantedFolder(folder)
            val isSelectedFolder = if (pendingPermissionFolder != null) {
              pendingPermissionFolder.displayPath.equals(folder.displayPath, ignoreCase = true)
            } else {
              albumStack.isEmpty() && (
                selectedDefaultFolder.equals(folder.folderName, ignoreCase = true) ||
                  selectedDefaultFolder.equals(folder.displayPath, ignoreCase = true)
              )
            }
            val isBeingDragged = draggedFolder?.displayPath?.equals(folder.displayPath, ignoreCase = true) == true
            Box(
              modifier = Modifier.testTag("folder_pill_${folder.folderName}"),
            ) {
              ToolboxPillNavigationItem(
                selected = isSelectedFolder,
                onClick = {
                  if (draggedFolder == null) {
                    onSelectFolder(folder)
                  }
                },
                leadingIconContent = {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .semantics(mergeDescendants = true) {
                        if (draggedFolder == null) {
                          onClick {
                            onTapFolderIcon(folder)
                            true
                          }
                        }
                      }
                      .testTag(
                        if (isGranted) {
                          "folder_unlocked_icon_${folder.folderName}"
                        } else {
                          "folder_lock_icon_${folder.folderName}"
                        }
                      ),
                  ) {
                    Icon(
                      imageVector = if (isGranted) Icons.Default.Folder else Icons.Default.Lock,
                      contentDescription = if (isGranted) {
                        "${folder.pillLabel} folder unlocked"
                      } else {
                        "Unlock ${folder.pillLabel} folder"
                      },
                      modifier = Modifier
                        .size(16.dp)
                        .testTag("folder_pill_icon_${folder.folderName}"),
                    )
                  }
                },
                label = folder.pillLabel,
                trailingIcon = if (folder.isCustom) {
                  {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = draggedFolder == null) {
                          onDeleteCustomFolder(folder)
                        }
                        .testTag("folder_delete_icon_${folder.folderName}"),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Delete ${folder.pillLabel} folder",
                        modifier = Modifier
                          .size(16.dp)
                          .testTag("folder_pill_delete_icon_${folder.folderName}"),
                      )
                    }
                  }
                } else {
                  null
                },
                testTag = "gallery_folder_pill_${folder.folderName}",
                modifier = Modifier
                  .onGloballyPositioned { coords ->
                    val barCoords = barCoordinates
                    if (barCoords != null && barCoords.isAttached && coords.isAttached) {
                      pillBounds[folder.displayPath] = barCoords.localBoundingBoxOf(coords, clipBounds = false)
                    }
                  }
                  .graphicsLayer {
                    alpha = if (isBeingDragged) 0.3f else 1f
                  },
              )
            }
          }
        }
      }
    },
    floatingControls = {
      if (!isSearchView) {
        Surface(
          onClick = onAddCustomFolder,
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          tonalElevation = 3.dp,
          shadowElevation = 4.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
          modifier = Modifier
            .size(34.dp)
            .testTag("gallery_add_storage_location_button"),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.testTag("add_folder_button"),
          ) {
            Icon(
              imageVector = Icons.Default.CreateNewFolder,
              contentDescription = "Add storage location",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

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
              .testTag("gallery_sort_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Sort and group options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          DropdownMenu(
            expanded = showSortMenu,
            onDismissRequest = onDismissSortMenu,
            modifier = Modifier
              .widthIn(min = 320.dp, max = 390.dp)
              .testTag("gallery_sort_menu"),
          ) {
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
                GalleryGroupOption.entries.forEach { option ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = option.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (option == groupOption) FontWeight.Bold else FontWeight.Normal,
                        color = if (option == groupOption) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        },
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
                    modifier = Modifier.testTag("gallery_group_option_${option.name.lowercase()}"),
                  )
                }

                Spacer(modifier = Modifier.weight(1f))

                HorizontalDivider(
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )

                // Bottom-left checkbox to save sort/group for this specific folder/album
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleSaveSortGroupForFolder() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("gallery_save_sort_group_for_folder"),
                ) {
                  Checkbox(
                    checked = isSortGroupSavedForFolder,
                    onCheckedChange = { onToggleSaveSortGroupForFolder() },
                    colors = CheckboxDefaults.colors(
                      checkedColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                      .size(28.dp)
                      .testTag("gallery_save_sort_group_for_folder_checkbox"),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Save for album",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSortGroupSavedForFolder) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSortGroupSavedForFolder) {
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
                GallerySortOrder.entries.forEach { option ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = option.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal,
                        color = if (option == sortOrder) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        },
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
                    modifier = Modifier.testTag("gallery_sort_option_${option.name.lowercase()}"),
                  )
                }
              }
            }
          }
        }
      },
      overlayContent = {
        val activeDraggedFolder = draggedFolder
        if (activeDraggedFolder != null && barCoordinates != null) {
          val desiredCenter = dragPointerOffset - grabOffsetFromCenter
          val fallbackWidthPx = with(density) { 96.dp.toPx() }
          val fallbackHeightPx = with(density) { 32.dp.toPx() }
          val widthPx = draggedPillSize?.width?.toFloat() ?: fallbackWidthPx
          val heightPx = draggedPillSize?.height?.toFloat() ?: fallbackHeightPx
          val isGranted = isGrantedFolder(activeDraggedFolder)
          val isSelected = if (pendingPermissionFolder != null) {
            pendingPermissionFolder.displayPath.equals(activeDraggedFolder.displayPath, ignoreCase = true)
          } else {
            albumStack.isEmpty() && (
              selectedDefaultFolder.equals(activeDraggedFolder.folderName, ignoreCase = true) ||
                selectedDefaultFolder.equals(activeDraggedFolder.displayPath, ignoreCase = true)
            )
          }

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
              leadingIcon = if (isGranted) Icons.Default.Folder else Icons.Default.Lock,
              label = activeDraggedFolder.pillLabel,
              trailingIcon = if (activeDraggedFolder.isCustom) {
                {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else {
                null
              },
            )
          }
        }
      },
    )
}

/**
 * View displayed in the Album view when storage access is locked (no folders have been granted
 * scoped storage access yet), matching the Audio Recorder tool.
 */
@Composable
private fun GalleryLockedStorageStateView(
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
        text = "Tap the lock icon on a folder pill above to grant permission to access files in that location.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

/**
 * View displayed when the user taps a locked folder navigation pill or its lock icon in the Gallery,
 * asking for permission to access files in that storage location and launching the Android system
 * directory access prompt when the user taps "Allow", matching the Audio Recorder tool.
 */
@Composable
private fun GalleryFolderPermissionRequestView(
  folder: GalleryFolder,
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
        text = "Allow access to files in ${folder.displayPath}?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("folder_permission_title"),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Gallery needs permission to access files in ${folder.displayPath} (${folder.pillLabel}) to view and manage photos and videos in this location.",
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

@Composable
private fun GallerySearchEmptyStateView(
  searchQuery: String,
  selectedTag: String?,
  onClearSearch: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(24.dp)
      .testTag("gallery_search_empty_state"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .size(72.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Default.Search,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
    }
    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = "No matching photos or albums",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = buildString {
        append("Nothing matched ")
        if (searchQuery.isNotBlank()) {
          append("\"${searchQuery.trim()}\"")
        }
        if (selectedTag != null) {
          if (searchQuery.isNotBlank()) append(" with ")
          append("tag \"$selectedTag\"")
        }
        append(" across filenames, OCR text, QR codes, or smart tags.")
      },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(16.dp))
    OutlinedButton(
      onClick = onClearSearch,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.testTag("gallery_clear_search_filter_button"),
    ) {
      Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("Clear filter")
    }
  }
}

@Composable
internal fun rememberGalleryVideoPreviewPath(
  visibleVideoPaths: List<String>,
  isScrollInProgress: Boolean,
  enabled: Boolean = true,
  scopeKey: String = "root",
  playDurationMs: Long = DEFAULT_VIDEO_PREVIEW_PLAY_DURATION_MS,
  cyclePauseDurationMs: Long = DEFAULT_VIDEO_PREVIEW_CYCLE_PAUSE_DURATION_MS,
  scrollCooldownMs: Long = DEFAULT_VIDEO_PREVIEW_SCROLL_OUT_COOLDOWN_MS,
): String? {
  var previewState by remember(scopeKey) { mutableStateOf(GalleryVideoPreviewState()) }
  val currentVisiblePaths by rememberUpdatedState(visibleVideoPaths)

  // Immediately update state when enabled flag or visible videos in viewport change
  LaunchedEffect(enabled, visibleVideoPaths, scopeKey) {
    previewState = GalleryEngine.onVisibleVideosChanged(
      state = previewState,
      visibleVideoPaths = visibleVideoPaths,
      enabled = enabled,
    )
  }

  // Play the active video for playDurationMs (3-6s), then advance to the next video in view
  LaunchedEffect(
    enabled,
    previewState.phase,
    previewState.activeVideoPath,
    previewState.playSessionToken,
    playDurationMs,
    scopeKey,
  ) {
    if (!enabled || previewState.phase != GalleryVideoPreviewPhase.PLAYING) return@LaunchedEffect
    if (previewState.activeVideoPath == null) return@LaunchedEffect

    delay(playDurationMs.coerceAtLeast(50L))

    previewState = GalleryEngine.onActiveVideoPreviewCompleted(
      state = previewState,
      visibleVideoPaths = currentVisiblePaths,
    )
  }

  // Pause for cyclePauseDurationMs (3s) once all videos in view have played, then restart with the first
  LaunchedEffect(enabled, previewState.phase, cyclePauseDurationMs, scopeKey) {
    if (!enabled || previewState.phase != GalleryVideoPreviewPhase.CYCLE_PAUSE) return@LaunchedEffect

    delay(cyclePauseDurationMs.coerceAtLeast(50L))

    previewState = GalleryEngine.onPreviewPauseOrCooldownCompleted(
      state = previewState,
      visibleVideoPaths = currentVisiblePaths,
    )
  }

  // Pause for scrollCooldownMs (2-3s after user stops scrolling) when the playing video was scrolled out of view
  LaunchedEffect(
    enabled,
    previewState.phase,
    isScrollInProgress,
    visibleVideoPaths,
    scrollCooldownMs,
    scopeKey,
  ) {
    if (!enabled || previewState.phase != GalleryVideoPreviewPhase.SCROLL_COOLDOWN) return@LaunchedEffect
    if (isScrollInProgress) return@LaunchedEffect

    delay(scrollCooldownMs.coerceAtLeast(50L))

    previewState = GalleryEngine.onPreviewPauseOrCooldownCompleted(
      state = previewState,
      visibleVideoPaths = currentVisiblePaths,
    )
  }

  return if (enabled && previewState.phase == GalleryVideoPreviewPhase.PLAYING) {
    previewState.activeVideoPath
  } else {
    null
  }
}

@Composable
private fun GalleryGroupHeader(
  title: String,
  count: Int,
  isCollapsed: Boolean = false,
  onToggleCollapse: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val rotationState by animateFloatAsState(
    targetValue = if (isCollapsed) -90f else 0f,
    label = "gallery_group_expand_rotation",
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("gallery_group_header_${title.lowercase().replace(" ", "_")}"),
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

@Composable
private fun GalleryTileGridView(
  albums: List<GalleryAlbum>,
  photos: List<GalleryPhoto>,
  folderGroups: List<GalleryFolderGroup> = emptyList(),
  photoGroups: List<GalleryPhotoGroup> = emptyList(),
  collapsedGroupTitles: Set<String> = emptySet(),
  onToggleGroupCollapse: (String) -> Unit = {},
  albumsPerRow: Int,
  isInsideAlbum: Boolean = false,
  isSelectionMode: Boolean = false,
  selectedAlbumPaths: Set<String> = emptySet(),
  selectedPhotoPaths: Set<String> = emptySet(),
  photoIndexMap: Map<String, GalleryPhotoIndexEntry> = emptyMap(),
  matchSnippetsByPath: Map<String, String> = emptyMap(),
  isVideoPreviewEnabled: Boolean = true,
  videoPreviewScopeKey: String = "root",
  videoPreviewPlayDurationMs: Long = DEFAULT_VIDEO_PREVIEW_PLAY_DURATION_MS,
  videoPreviewCyclePauseDurationMs: Long = DEFAULT_VIDEO_PREVIEW_CYCLE_PAUSE_DURATION_MS,
  videoPreviewScrollCooldownMs: Long = DEFAULT_VIDEO_PREVIEW_SCROLL_OUT_COOLDOWN_MS,
  onToggleAlbumSelect: (GalleryAlbum) -> Unit = {},
  onTogglePhotoSelect: (GalleryPhoto) -> Unit = {},
  onAlbumLongClick: (GalleryAlbum) -> Unit = {},
  onPhotoLongClick: (GalleryPhoto) -> Unit = {},
  onAlbumClick: (GalleryAlbum) -> Unit,
  onPhotoClick: (GalleryPhoto) -> Unit,
  onPhotoEdit: (GalleryPhoto) -> Unit = {},
) {
  val coercedColumns = GalleryEngine.coerceAlbumsPerRow(albumsPerRow)
  val isCompactTile = coercedColumns >= 5
  val gridState = rememberLazyGridState()

  val videoPathsSet = remember(photos) {
    photos.filter { it.supportsInlinePreview }.map { it.path }.toSet()
  }
  val visibleVideoPaths by remember(gridState, videoPathsSet) {
    derivedStateOf {
      val layoutInfo = gridState.layoutInfo
      val viewportStart = layoutInfo.viewportStartOffset
      val viewportEnd = layoutInfo.viewportEndOffset
      val hasViewportBounds = viewportEnd > viewportStart
      layoutInfo.visibleItemsInfo
        .sortedBy { it.index }
        .mapNotNull { itemInfo ->
          val keyStr = itemInfo.key as? String ?: return@mapNotNull null
          val path = when {
            keyStr.startsWith("photo_group_") -> keyStr.substringAfter("|", "")
            keyStr.startsWith("photo_") -> keyStr.removePrefix("photo_")
            else -> return@mapNotNull null
          }
          if (path !in videoPathsSet) return@mapNotNull null
          if (hasViewportBounds && itemInfo.size.height > 0) {
            val itemTop = itemInfo.offset.y
            val itemBottom = itemTop + itemInfo.size.height
            val visiblePx = (minOf(itemBottom, viewportEnd) - maxOf(itemTop, viewportStart)).coerceAtLeast(0)
            if (visiblePx < itemInfo.size.height * 0.35f) return@mapNotNull null
          }
          path
        }
        .distinct()
    }
  }

  val activePreviewVideoPath = rememberGalleryVideoPreviewPath(
    visibleVideoPaths = visibleVideoPaths,
    isScrollInProgress = gridState.isScrollInProgress,
    enabled = isVideoPreviewEnabled,
    scopeKey = videoPreviewScopeKey,
    playDurationMs = videoPreviewPlayDurationMs,
    cyclePauseDurationMs = videoPreviewCyclePauseDurationMs,
    scrollCooldownMs = videoPreviewScrollCooldownMs,
  )

  val hasTitledPhotoGroups = photoGroups.any { it.title.isNotEmpty() }

  LazyVerticalGrid(
    state = gridState,
    columns = GridCells.Fixed(coercedColumns),
    modifier = Modifier
      .fillMaxSize()
      .testTag("gallery_tile_grid")
      .semantics {
        contentDescription = "Tile view with $coercedColumns albums per row"
      },
    contentPadding = if (isInsideAlbum) {
      PaddingValues(2.dp)
    } else if (hasTitledPhotoGroups) {
      PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    } else {
      PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    },
    horizontalArrangement = Arrangement.spacedBy(
      if (isInsideAlbum || hasTitledPhotoGroups) 2.dp else if (isCompactTile) 6.dp else 8.dp
    ),
    verticalArrangement = Arrangement.spacedBy(
      if (isInsideAlbum || hasTitledPhotoGroups) 2.dp else if (isCompactTile) 4.dp else 6.dp
    ),
  ) {
    if (folderGroups.isNotEmpty()) {
      folderGroups.forEach { folderGroup ->
        val isCollapsed = folderGroup.title in collapsedGroupTitles
        item(
          key = "grid_folder_group_header_${folderGroup.title}",
          span = { GridItemSpan(maxLineSpan) },
        ) {
          GalleryGroupHeader(
            title = folderGroup.title,
            count = folderGroup.totalCount,
            isCollapsed = isCollapsed,
            onToggleCollapse = { onToggleGroupCollapse(folderGroup.title) },
          )
        }
        if (!isCollapsed) {
          items(
            items = folderGroup.albums,
            key = { album -> "folder_album_${folderGroup.title}|${album.path}" },
          ) { album ->
            AlbumTileCard(
              album = album,
              isCompact = isCompactTile,
              isSelectionMode = isSelectionMode,
              isSelected = album.path in selectedAlbumPaths,
              onToggleSelect = { onToggleAlbumSelect(album) },
              onLongClick = { onAlbumLongClick(album) },
              onClick = { onAlbumClick(album) },
            )
          }
          items(
            items = folderGroup.photos,
            key = { photo -> "photo_group_${folderGroup.title}|${photo.path}" },
          ) { photo ->
            PhotoTileCard(
              photo = photo,
              isCompact = isCompactTile,
              isSelectionMode = isSelectionMode,
              isSelected = photo.path in selectedPhotoPaths,
              isPlayingVideoPreview = photo.supportsInlinePreview && photo.path == activePreviewVideoPath,
              indexEntry = photoIndexMap[photo.path],
              matchSnippet = matchSnippetsByPath[photo.path],
              onToggleSelect = { onTogglePhotoSelect(photo) },
              onLongClick = { onPhotoLongClick(photo) },
              onClick = { onPhotoClick(photo) },
              onEdit = { onPhotoEdit(photo) },
            )
          }
        }
      }
    } else if (photoGroups.isNotEmpty()) {
      photoGroups.forEach { group ->
        val isCollapsed = group.title.isNotEmpty() && group.title in collapsedGroupTitles
        if (group.title.isNotEmpty()) {
          item(
            key = "grid_group_header_${group.title}",
            span = { GridItemSpan(maxLineSpan) },
          ) {
            GalleryGroupHeader(
              title = group.title,
              count = group.photos.size,
              isCollapsed = isCollapsed,
              onToggleCollapse = { onToggleGroupCollapse(group.title) },
            )
          }
        }
        if (!isCollapsed) {
          items(
            items = group.photos,
            key = { photo ->
              if (group.title.isEmpty()) "photo_${photo.path}" else "photo_group_${group.title}|${photo.path}"
            },
          ) { photo ->
            PhotoTileCard(
              photo = photo,
              isCompact = isCompactTile,
              isSelectionMode = isSelectionMode,
              isSelected = photo.path in selectedPhotoPaths,
              isPlayingVideoPreview = photo.supportsInlinePreview && photo.path == activePreviewVideoPath,
              indexEntry = photoIndexMap[photo.path],
              matchSnippet = matchSnippetsByPath[photo.path],
              onToggleSelect = { onTogglePhotoSelect(photo) },
              onLongClick = { onPhotoLongClick(photo) },
              onClick = { onPhotoClick(photo) },
              onEdit = { onPhotoEdit(photo) },
            )
          }
        }
      }
    } else {
      items(
        items = albums,
        key = { "album_${it.path}" },
      ) { album ->
        AlbumTileCard(
          album = album,
          isCompact = isCompactTile,
          isSelectionMode = isSelectionMode,
          isSelected = album.path in selectedAlbumPaths,
          onToggleSelect = { onToggleAlbumSelect(album) },
          onLongClick = { onAlbumLongClick(album) },
          onClick = { onAlbumClick(album) },
        )
      }

      if (albums.isNotEmpty() && photos.isNotEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Text(
            text = "Photos",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp, bottom = 2.dp)
              .testTag("gallery_photos_section_header"),
          )
        }
      }

      items(
        items = photos,
        key = { "photo_${it.path}" },
      ) { photo ->
        PhotoTileCard(
          photo = photo,
          isCompact = isCompactTile,
          isSelectionMode = isSelectionMode,
          isSelected = photo.path in selectedPhotoPaths,
          isPlayingVideoPreview = photo.supportsInlinePreview && photo.path == activePreviewVideoPath,
          indexEntry = photoIndexMap[photo.path],
          matchSnippet = matchSnippetsByPath[photo.path],
          onToggleSelect = { onTogglePhotoSelect(photo) },
          onLongClick = { onPhotoLongClick(photo) },
          onClick = { onPhotoClick(photo) },
          onEdit = { onPhotoEdit(photo) },
        )
      }
    }
  }
}

/**
 * Renders a single album in Tile View:
 * - Square tile showing the most recent photo from the album
 * - Folder name label positioned directly underneath the tile
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumTileCard(
  album: GalleryAlbum,
  isCompact: Boolean,
  isSelectionMode: Boolean = false,
  isSelected: Boolean = false,
  onToggleSelect: () -> Unit = {},
  onLongClick: () -> Unit = {},
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .padding(horizontal = 2.dp, vertical = 1.dp)
      .testTag("album_tile_item_${album.name}"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Tile with most recent photo from the album
    Card(
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = if (isSelected) {
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
      ),
      border = if (isSelected) {
        BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
      } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      },
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .testTag("album_tile_${album.name}"),
    ) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        AlbumCoverPhotoContent(
          albumName = album.name,
          photoFile = album.mostRecentPhoto,
          iconSize = if (isCompact) 24.dp else 36.dp,
          modifier = Modifier.fillMaxSize(),
        )

        if (isSelected) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
          )
        }

        if (isSelectionMode) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(6.dp)
              .size(28.dp),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(
                  checkedColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                  .size(24.dp)
                  .testTag("album_tile_checkbox_${album.name}"),
              )
            }
          }
        } else {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(4.dp)
              .size(26.dp),
          ) {
            GalleryAlbumContextMenuButton(
              album = album,
              onOpen = onClick,
            )
          }
        }

        // Nested folders indicator badge
        if (album.hasNestedAlbums && !isCompact) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(6.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = album.subAlbumCount.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(3.dp))

    // Label with the folder name underneath the tile
    Text(
      text = album.name,
      style = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("album_label_${album.name}"),
    )

    if (!isCompact) {
      Text(
        text = album.summaryText,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoTileCard(
  photo: GalleryPhoto,
  isCompact: Boolean,
  isSelectionMode: Boolean = false,
  isSelected: Boolean = false,
  isPlayingVideoPreview: Boolean = false,
  indexEntry: GalleryPhotoIndexEntry? = null,
  matchSnippet: String? = null,
  onToggleSelect: () -> Unit = {},
  onLongClick: () -> Unit = {},
  onClick: () -> Unit,
  onEdit: () -> Unit = {},
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(1f)
      .clip(RoundedCornerShape(4.dp))
      .then(
        if (isSelected) {
          Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
        } else {
          Modifier
        }
      )
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .testTag("photo_tile_item_${photo.name}"),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .testTag("photo_tile_${photo.name}"),
    ) {
      PhotoThumbnailBox(
        photoFile = photo.file,
        contentDescription = photo.name,
        iconSize = if (isCompact) 22.dp else 32.dp,
        isPlayingVideoPreview = isPlayingVideoPreview,
        lastModifiedMs = photo.lastModifiedMs,
        modifier = Modifier.fillMaxSize(),
      )

      val isPanoramaPhoto = !photo.isVideo && !photo.isAnimatedImage &&
        photo.name.startsWith("PANO_", ignoreCase = true)
      if ((photo.isVideo || photo.isAnimatedImage || isPanoramaPhoto) && !isCompact) {
        Surface(
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.62f),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(4.dp)
            .size(22.dp)
            .testTag(
              when {
                isPlayingVideoPreview -> "video_preview_playing_badge_${photo.name}"
                photo.isVideo -> "video_tile_badge_${photo.name}"
                photo.isAnimatedImage -> "gif_tile_badge_${photo.name}"
                else -> "panorama_tile_badge_${photo.name}"
              }
            ),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
              imageVector = when {
                isPlayingVideoPreview && photo.isVideo -> Icons.AutoMirrored.Filled.VolumeOff
                isPlayingVideoPreview -> Icons.Default.PlayArrow
                photo.isVideo -> Icons.Default.PlayArrow
                photo.isAnimatedImage -> Icons.Default.Gif
                else -> Icons.Default.PanoramaHorizontal
              },
              contentDescription = when {
                isPlayingVideoPreview && photo.isVideo -> "Playing muted video preview"
                isPlayingVideoPreview -> "Playing animated image preview"
                photo.isVideo -> "Video"
                photo.isAnimatedImage -> "Animated image"
                else -> "Panorama"
              },
              tint = Color.White,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }

      if (isSelected) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        )
      }

      if (isSelectionMode) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp)
            .size(26.dp),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Checkbox(
              checked = isSelected,
              onCheckedChange = { onToggleSelect() },
              colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier
                .size(22.dp)
                .testTag("photo_tile_checkbox_${photo.name}"),
            )
          }
        }
      } else {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(4.dp)
            .size(26.dp),
        ) {
          GalleryPhotoContextMenuButton(
            photo = photo,
            indexEntry = indexEntry,
            onView = onClick,
            onEdit = onEdit,
          )
        }
      }

      // Match snippet or OCR / QR badge on bottom of tile
      if (!matchSnippet.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(4.dp)
            .testTag("photo_tile_match_snippet_${photo.name}"),
        ) {
          Text(
            text = matchSnippet,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      } else if (!isCompact && indexEntry != null && (indexEntry.hasOcrText || indexEntry.hasBarcodes)) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(4.dp)
            .testTag("photo_tile_recognition_badge_${photo.name}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (indexEntry.hasBarcodes) {
              Icon(
                imageVector = Icons.Default.QrCode2,
                contentDescription = "Contains QR or barcode",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(11.dp),
              )
            }
            if (indexEntry.hasOcrText) {
              Icon(
                imageVector = Icons.Default.DocumentScanner,
                contentDescription = "Contains recognized text",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(11.dp),
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Secondary view: List View with the album photo as an icon on the left and the folder name label to the right.
 */
@Composable
private fun GalleryListView(
  albums: List<GalleryAlbum>,
  photos: List<GalleryPhoto>,
  folderGroups: List<GalleryFolderGroup> = emptyList(),
  photoGroups: List<GalleryPhotoGroup> = emptyList(),
  collapsedGroupTitles: Set<String> = emptySet(),
  onToggleGroupCollapse: (String) -> Unit = {},
  isSelectionMode: Boolean = false,
  selectedAlbumPaths: Set<String> = emptySet(),
  selectedPhotoPaths: Set<String> = emptySet(),
  photoIndexMap: Map<String, GalleryPhotoIndexEntry> = emptyMap(),
  matchSnippetsByPath: Map<String, String> = emptyMap(),
  isVideoPreviewEnabled: Boolean = true,
  videoPreviewScopeKey: String = "root",
  videoPreviewPlayDurationMs: Long = DEFAULT_VIDEO_PREVIEW_PLAY_DURATION_MS,
  videoPreviewCyclePauseDurationMs: Long = DEFAULT_VIDEO_PREVIEW_CYCLE_PAUSE_DURATION_MS,
  videoPreviewScrollCooldownMs: Long = DEFAULT_VIDEO_PREVIEW_SCROLL_OUT_COOLDOWN_MS,
  onToggleAlbumSelect: (GalleryAlbum) -> Unit = {},
  onTogglePhotoSelect: (GalleryPhoto) -> Unit = {},
  onAlbumLongClick: (GalleryAlbum) -> Unit = {},
  onPhotoLongClick: (GalleryPhoto) -> Unit = {},
  onAlbumClick: (GalleryAlbum) -> Unit,
  onPhotoClick: (GalleryPhoto) -> Unit,
  onPhotoEdit: (GalleryPhoto) -> Unit = {},
) {
  val listState = rememberLazyListState()
  val videoPathsSet = remember(photos) {
    photos.filter { it.supportsInlinePreview }.map { it.path }.toSet()
  }
  val visibleVideoPaths by remember(listState, videoPathsSet) {
    derivedStateOf {
      val layoutInfo = listState.layoutInfo
      val viewportStart = layoutInfo.viewportStartOffset
      val viewportEnd = layoutInfo.viewportEndOffset
      val hasViewportBounds = viewportEnd > viewportStart
      layoutInfo.visibleItemsInfo
        .sortedBy { it.index }
        .mapNotNull { itemInfo ->
          val keyStr = itemInfo.key as? String ?: return@mapNotNull null
          val path = when {
            keyStr.startsWith("list_photo_group_") -> keyStr.substringAfter("|", "")
            keyStr.startsWith("list_photo_") -> keyStr.removePrefix("list_photo_")
            else -> return@mapNotNull null
          }
          if (path !in videoPathsSet) return@mapNotNull null
          if (hasViewportBounds && itemInfo.size > 0) {
            val itemTop = itemInfo.offset
            val itemBottom = itemTop + itemInfo.size
            val visiblePx = (minOf(itemBottom, viewportEnd) - maxOf(itemTop, viewportStart)).coerceAtLeast(0)
            if (visiblePx < itemInfo.size * 0.35f) return@mapNotNull null
          }
          path
        }
        .distinct()
    }
  }

  val activePreviewVideoPath = rememberGalleryVideoPreviewPath(
    visibleVideoPaths = visibleVideoPaths,
    isScrollInProgress = listState.isScrollInProgress,
    enabled = isVideoPreviewEnabled,
    scopeKey = videoPreviewScopeKey,
    playDurationMs = videoPreviewPlayDurationMs,
    cyclePauseDurationMs = videoPreviewCyclePauseDurationMs,
    scrollCooldownMs = videoPreviewScrollCooldownMs,
  )

  LazyColumn(
    state = listState,
    modifier = Modifier
      .fillMaxSize()
      .testTag("gallery_list_view"),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (folderGroups.isNotEmpty()) {
      folderGroups.forEach { folderGroup ->
        val isCollapsed = folderGroup.title in collapsedGroupTitles
        item(key = "list_folder_group_header_${folderGroup.title}") {
          GalleryGroupHeader(
            title = folderGroup.title,
            count = folderGroup.totalCount,
            isCollapsed = isCollapsed,
            onToggleCollapse = { onToggleGroupCollapse(folderGroup.title) },
          )
        }
        if (!isCollapsed) {
          items(
            items = folderGroup.albums,
            key = { album -> "list_folder_album_${folderGroup.title}|${album.path}" },
          ) { album ->
            AlbumListRow(
              album = album,
              isSelectionMode = isSelectionMode,
              isSelected = album.path in selectedAlbumPaths,
              onToggleSelect = { onToggleAlbumSelect(album) },
              onLongClick = { onAlbumLongClick(album) },
              onClick = { onAlbumClick(album) },
            )
          }
          items(
            items = folderGroup.photos,
            key = { photo -> "list_photo_group_${folderGroup.title}|${photo.path}" },
          ) { photo ->
            PhotoListRow(
              photo = photo,
              isSelectionMode = isSelectionMode,
              isSelected = photo.path in selectedPhotoPaths,
              isPlayingVideoPreview = photo.supportsInlinePreview && photo.path == activePreviewVideoPath,
              indexEntry = photoIndexMap[photo.path],
              matchSnippet = matchSnippetsByPath[photo.path],
              onToggleSelect = { onTogglePhotoSelect(photo) },
              onLongClick = { onPhotoLongClick(photo) },
              onClick = { onPhotoClick(photo) },
              onEdit = { onPhotoEdit(photo) },
            )
          }
        }
      }
    } else if (photoGroups.isNotEmpty()) {
      photoGroups.forEach { group ->
        val isCollapsed = group.title.isNotEmpty() && group.title in collapsedGroupTitles
        if (group.title.isNotEmpty()) {
          item(key = "list_group_header_${group.title}") {
            GalleryGroupHeader(
              title = group.title,
              count = group.photos.size,
              isCollapsed = isCollapsed,
              onToggleCollapse = { onToggleGroupCollapse(group.title) },
            )
          }
        }
        if (!isCollapsed) {
          items(
            items = group.photos,
            key = { photo ->
              if (group.title.isEmpty()) "list_photo_${photo.path}" else "list_photo_group_${group.title}|${photo.path}"
            },
          ) { photo ->
            PhotoListRow(
              photo = photo,
              isSelectionMode = isSelectionMode,
              isSelected = photo.path in selectedPhotoPaths,
              isPlayingVideoPreview = photo.supportsInlinePreview && photo.path == activePreviewVideoPath,
              indexEntry = photoIndexMap[photo.path],
              matchSnippet = matchSnippetsByPath[photo.path],
              onToggleSelect = { onTogglePhotoSelect(photo) },
              onLongClick = { onPhotoLongClick(photo) },
              onClick = { onPhotoClick(photo) },
              onEdit = { onPhotoEdit(photo) },
            )
          }
        }
      }
    } else {
      items(
        items = albums,
        key = { "list_album_${it.path}" },
      ) { album ->
        AlbumListRow(
          album = album,
          isSelectionMode = isSelectionMode,
          isSelected = album.path in selectedAlbumPaths,
          onToggleSelect = { onToggleAlbumSelect(album) },
          onLongClick = { onAlbumLongClick(album) },
          onClick = { onAlbumClick(album) },
        )
      }

      if (albums.isNotEmpty() && photos.isNotEmpty()) {
        item {
          Text(
            text = "Photos",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp, bottom = 2.dp)
              .testTag("gallery_photos_section_header"),
          )
        }
      }

      items(
        items = photos,
        key = { "list_photo_${it.path}" },
      ) { photo ->
        PhotoListRow(
          photo = photo,
          isSelectionMode = isSelectionMode,
          isSelected = photo.path in selectedPhotoPaths,
          isPlayingVideoPreview = photo.supportsInlinePreview && photo.path == activePreviewVideoPath,
          indexEntry = photoIndexMap[photo.path],
          matchSnippet = matchSnippetsByPath[photo.path],
          onToggleSelect = { onTogglePhotoSelect(photo) },
          onLongClick = { onPhotoLongClick(photo) },
          onClick = { onPhotoClick(photo) },
          onEdit = { onPhotoEdit(photo) },
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumListRow(
  album: GalleryAlbum,
  isSelectionMode: Boolean = false,
  isSelected: Boolean = false,
  onToggleSelect: () -> Unit = {},
  onLongClick: () -> Unit = {},
  onClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      },
    ),
    border = if (isSelected) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    },
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .testTag("album_list_item_${album.name}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isSelectionMode) {
        Box(
          modifier = Modifier.size(36.dp),
          contentAlignment = Alignment.Center,
        ) {
          Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggleSelect() },
            colors = CheckboxDefaults.colors(
              checkedColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag("album_list_checkbox_${album.name}"),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
      }

      // Album photo as an icon on the left
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .testTag("album_list_icon_${album.name}"),
        contentAlignment = Alignment.Center,
      ) {
        AlbumCoverPhotoContent(
          albumName = album.name,
          photoFile = album.mostRecentPhoto,
          iconSize = 26.dp,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      // Label with the folder name to the right
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = album.name,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("album_label_${album.name}"),
        )
        Text(
          text = album.summaryText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (!isSelectionMode) {
        GalleryAlbumContextMenuButton(
          album = album,
          onOpen = onClick,
        )
        Icon(
          imageVector = Icons.Default.ChevronRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoListRow(
  photo: GalleryPhoto,
  isSelectionMode: Boolean = false,
  isSelected: Boolean = false,
  isPlayingVideoPreview: Boolean = false,
  indexEntry: GalleryPhotoIndexEntry? = null,
  matchSnippet: String? = null,
  onToggleSelect: () -> Unit = {},
  onLongClick: () -> Unit = {},
  onClick: () -> Unit,
  onEdit: () -> Unit = {},
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      },
    ),
    border = if (isSelected) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    },
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .testTag("photo_list_item_${photo.name}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isSelectionMode) {
        Box(
          modifier = Modifier.size(36.dp),
          contentAlignment = Alignment.Center,
        ) {
          Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggleSelect() },
            colors = CheckboxDefaults.colors(
              checkedColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag("photo_list_checkbox_${photo.name}"),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
      }

      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .testTag("photo_list_icon_${photo.name}"),
        contentAlignment = Alignment.Center,
      ) {
        PhotoThumbnailBox(
          photoFile = photo.file,
          contentDescription = photo.name,
          iconSize = 26.dp,
          isPlayingVideoPreview = isPlayingVideoPreview,
          lastModifiedMs = photo.lastModifiedMs,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = photo.name,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("photo_label_${photo.name}"),
        )
        Text(
          text = "${photo.sizeFormatted} • ${photo.timestampFormatted}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!matchSnippet.isNullOrBlank()) {
          Text(
            text = matchSnippet,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("photo_list_match_snippet_${photo.name}"),
          )
        } else if (indexEntry != null && indexEntry.autoTags.isNotEmpty()) {
          Text(
            text = indexEntry.autoTags.joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("photo_list_tags_${photo.name}"),
          )
        }
      }

      if (!isSelectionMode) {
        GalleryPhotoContextMenuButton(
          photo = photo,
          indexEntry = indexEntry,
          onView = onClick,
          onEdit = onEdit,
        )
      }
    }
  }
}

@Composable
private fun GalleryAlbumContextMenuButton(
  album: GalleryAlbum,
  onOpen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val actions = LocalGalleryItemActions.current
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    IconButton(
      onClick = { expanded = !expanded },
      modifier = Modifier
        .size(32.dp)
        .testTag("album_more_${album.name}"),
    ) {
      Icon(
        imageVector = Icons.Default.MoreVert,
        contentDescription = "More options for ${album.name}",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.testTag("album_menu_${album.name}"),
    ) {
      DropdownMenuItem(
        text = { Text("Archive") },
        leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onArchiveAlbum(album)
        },
        modifier = Modifier.testTag("album_menu_archive_${album.name}"),
      )
      DropdownMenuItem(
        text = { Text("Folder") },
        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onOpenAlbumInFiles(album)
        },
        modifier = Modifier.testTag("album_menu_open_in_files_${album.name}"),
      )
      HorizontalDivider()
      DropdownMenuItem(
        text = { Text("Share") },
        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onShareAlbum(album)
        },
        modifier = Modifier.testTag("album_menu_share_${album.name}"),
      )
      DropdownMenuItem(
        text = { Text("Rename") },
        leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onRenameAlbum(album)
        },
        modifier = Modifier.testTag("album_menu_rename_${album.name}"),
      )
      DropdownMenuItem(
        text = { Text("Info") },
        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onAlbumInfo(album)
        },
        modifier = Modifier.testTag("album_menu_info_${album.name}"),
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
          actions.onDeleteAlbum(album)
        },
        modifier = Modifier.testTag("album_menu_delete_${album.name}"),
      )
    }
  }
}

@Composable
private fun GalleryPhotoContextMenuButton(
  photo: GalleryPhoto,
  indexEntry: GalleryPhotoIndexEntry? = null,
  onView: () -> Unit,
  onEdit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val actions = LocalGalleryItemActions.current
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    IconButton(
      onClick = { expanded = !expanded },
      modifier = Modifier
        .size(32.dp)
        .testTag("photo_more_${photo.name}"),
    ) {
      Icon(
        imageVector = Icons.Default.MoreVert,
        contentDescription = "More options for ${photo.name}",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.testTag("photo_menu_${photo.name}"),
    ) {
      DropdownMenuItem(
        text = { Text("Edit") },
        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
        onClick = {
          expanded = false
          onEdit()
        },
        modifier = Modifier.testTag("photo_menu_edit_${photo.name}"),
      )
      DropdownMenuItem(
        text = { Text("Convert") },
        leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onConvertPhoto(photo)
        },
        modifier = Modifier.testTag("photo_menu_convert_${photo.name}"),
      )
      DropdownMenuItem(
        text = { Text("Archive") },
        leadingIcon = { Icon(Icons.Default.FolderZip, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onArchivePhoto(photo)
        },
        modifier = Modifier.testTag("photo_menu_archive_${photo.name}"),
      )
      DropdownMenuItem(
        text = { Text("Add Note") },
        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onSavePhotoToNotes(photo, indexEntry)
        },
        modifier = Modifier.testTag("photo_menu_save_to_notes_${photo.name}"),
      )
      DropdownMenuItem(
        text = { Text("Folder") },
        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onOpenPhotoInFiles(photo)
        },
        modifier = Modifier.testTag("photo_menu_open_in_files_${photo.name}"),
      )
      DropdownMenuItem(
        text = { Text("Open with…") },
        leadingIcon = { Icon(Icons.Default.Apps, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onOpenPhotoWith(photo)
        },
        modifier = Modifier.testTag("photo_menu_open_with_${photo.name}"),
      )
      HorizontalDivider()
      DropdownMenuItem(
        text = { Text("Share") },
        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onSharePhoto(photo)
        },
        modifier = Modifier.testTag("photo_menu_share_${photo.name}"),
      )
      DropdownMenuItem(
        text = { Text("Rename") },
        leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onRenamePhoto(photo)
        },
        modifier = Modifier.testTag("photo_menu_rename_${photo.name}"),
      )
      DropdownMenuItem(
        text = { Text("Info") },
        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
        onClick = {
          expanded = false
          actions.onPhotoInfo(photo)
        },
        modifier = Modifier.testTag("photo_menu_info_${photo.name}"),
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
          actions.onDeletePhoto(photo)
        },
        modifier = Modifier.testTag("photo_menu_delete_${photo.name}"),
      )
    }
  }
}

@Composable
private fun AlbumCoverPhotoContent(
  albumName: String,
  photoFile: File?,
  iconSize: Dp,
  modifier: Modifier = Modifier,
) {
  val filePath = photoFile?.absolutePath
  val fileLastMod = photoFile?.lastModified()
  var bitmap by remember(filePath, fileLastMod) {
    mutableStateOf(photoFile?.let { GalleryEngine.getCachedThumbnailBitmap(it) })
  }

  // Defer decoding album art to a background coroutine on Dispatchers.IO when not yet cached
  LaunchedEffect(filePath, fileLastMod) {
    if (bitmap == null && photoFile != null) {
      bitmap = GalleryEngine.loadThumbnailBitmapAsync(photoFile)
    }
  }

  val coverDescription = if (photoFile != null) {
    "Most recent photo: ${photoFile.name}"
  } else {
    "Empty album: $albumName"
  }

  Box(
    modifier = modifier
      .testTag("album_cover_${albumName}")
      .semantics {
        contentDescription = coverDescription
      },
    contentAlignment = Alignment.Center,
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap!!.asImageBitmap(),
        contentDescription = coverDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .testTag("album_cover_photo_${albumName}"),
      )
    } else if (photoFile != null) {
      // Placeholder tile displayed while background process loads album art (or if file has no bitmap headers)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.tertiaryContainer)
          .testTag("album_cover_photo_${albumName}"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Image,
          contentDescription = coverDescription,
          tint = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.size(iconSize),
        )
      }
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.PhotoLibrary,
          contentDescription = coverDescription,
          tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
          modifier = Modifier.size(iconSize),
        )
      }
    }
  }
}

@Composable
internal fun PhotoThumbnailBox(
  photoFile: File,
  contentDescription: String,
  iconSize: Dp,
  isPlayingVideoPreview: Boolean = false,
  lastModifiedMs: Long = 0L,
  modifier: Modifier = Modifier,
) {
  val isInspectionMode = LocalInspectionMode.current
  val density = LocalDensity.current
  val filePath = photoFile.absolutePath
  val fileLastMod = remember(filePath, lastModifiedMs) {
    if (lastModifiedMs > 0L) lastModifiedMs else photoFile.lastModified()
  }
  val isVideoFile = remember(filePath) { VideoEditorEngine.isVideoFile(photoFile) }
  val isAnimatedImageFile = remember(filePath, fileLastMod) {
    !isVideoFile && GalleryEngine.isAnimatedImageFile(photoFile)
  }
  var bitmap by remember(filePath, fileLastMod) {
    mutableStateOf(GalleryEngine.getCachedThumbnailBitmap(photoFile))
  }
  val imageBitmap = remember(bitmap) {
    bitmap?.asImageBitmap()
  }

  LaunchedEffect(filePath, fileLastMod) {
    if (bitmap == null) {
      bitmap = GalleryEngine.loadThumbnailBitmapAsync(photoFile)
    }
  }

  Box(
    modifier = modifier.clipToBounds(),
    contentAlignment = Alignment.Center,
  ) {
    if (imageBitmap != null) {
      Image(
        bitmap = imageBitmap,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.tertiaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isVideoFile) {
            Icons.Default.VideoFile
          } else {
            Icons.Default.Image
          },
          contentDescription = contentDescription,
          tint = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.size(iconSize),
        )
      }
    }

    if (isPlayingVideoPreview && isVideoFile) {
      var mediaPlayerRef by remember(filePath, fileLastMod) { mutableStateOf<MediaPlayer?>(null) }
      var surfaceRef by remember(filePath, fileLastMod) { mutableStateOf<AndroidSurface?>(null) }
      var textureViewRef by remember(filePath, fileLastMod) { mutableStateOf<TextureView?>(null) }
      var isPlayerPrepared by remember(filePath, fileLastMod) { mutableStateOf(false) }
      var videoWidth by remember(filePath, fileLastMod) { mutableIntStateOf(0) }
      var videoHeight by remember(filePath, fileLastMod) { mutableIntStateOf(0) }
      var videoRotationDegrees by remember(filePath, fileLastMod) { mutableIntStateOf(0) }

      fun releasePreviewPlayer() {
        isPlayerPrepared = false
        mediaPlayerRef?.let { mp ->
          try {
            mp.setOnPreparedListener(null)
            mp.setOnVideoSizeChangedListener(null)
            mp.setOnErrorListener(null)
          } catch (_: Throwable) {}
          try {
            mp.setSurface(null)
          } catch (_: Throwable) {}
          try {
            mp.stop()
          } catch (_: Throwable) {}
          try {
            mp.release()
          } catch (_: Throwable) {}
        }
        mediaPlayerRef = null
        surfaceRef?.let { s ->
          try {
            s.release()
          } catch (_: Throwable) {}
        }
        surfaceRef = null
      }

      LaunchedEffect(filePath, fileLastMod, isInspectionMode) {
        if (!isInspectionMode && photoFile.exists()) {
          videoRotationDegrees = withContext(Dispatchers.IO) {
            GalleryEngine.extractVideoRotationDegrees(photoFile)
          }
        }
      }

      DisposableEffect(filePath, fileLastMod) {
        onDispose {
          textureViewRef = null
          releasePreviewPlayer()
        }
      }

      val currentThumb = bitmap
      val (displayVideoWidth, displayVideoHeight) = GalleryEngine.resolveVideoDisplayDimensions(
        rawVideoWidth = videoWidth,
        rawVideoHeight = videoHeight,
        rotationDegrees = videoRotationDegrees,
        thumbnailWidth = currentThumb?.width ?: 0,
        thumbnailHeight = currentThumb?.height ?: 0,
      )

      fun applyCenterCropTransform(
        tv: TextureView,
        dispW: Int = displayVideoWidth,
        dispH: Int = displayVideoHeight,
        viewW: Int = tv.width,
        viewH: Int = tv.height,
      ) {
        if (viewW > 0 && viewH > 0 && dispW > 0 && dispH > 0) {
          tv.setTransform(
            GalleryEngine.buildVideoTextureCenterCropMatrix(
              viewWidth = viewW,
              viewHeight = viewH,
              displayVideoWidth = dispW,
              displayVideoHeight = dispH,
            )
          )
        }
      }

      LaunchedEffect(textureViewRef, displayVideoWidth, displayVideoHeight) {
        textureViewRef?.let { tv ->
          applyCenterCropTransform(tv, displayVideoWidth, displayVideoHeight)
        }
      }

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .clipToBounds()
          .testTag("video_preview_playing_${photoFile.name}")
          .semantics {
            this.contentDescription = "Playing muted preview: ${photoFile.name}"
          },
        contentAlignment = Alignment.Center,
      ) {
        val availWPx = with(density) { maxWidth.toPx() }
        val availHPx = with(density) { maxHeight.toPx() }
        val (coverWPx, coverHPx) = GalleryEngine.calculateVideoCenterCropSizePx(
          containerWidthPx = availWPx,
          containerHeightPx = availHPx,
          displayVideoWidth = displayVideoWidth,
          displayVideoHeight = displayVideoHeight,
        )
        val coverW = with(density) { coverWPx.toDp() }
        val coverH = with(density) { coverHPx.toDp() }

        if (!isInspectionMode && photoFile.exists()) {
          key(filePath, fileLastMod) {
            AndroidView(
              factory = { ctx ->
                TextureView(ctx).apply {
                  isOpaque = false
                  textureViewRef = this
                  surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                      surfaceTexture: SurfaceTexture,
                      width: Int,
                      height: Int,
                    ) {
                      releasePreviewPlayer()
                      applyCenterCropTransform(this@apply, viewW = width, viewH = height)
                      val surface = AndroidSurface(surfaceTexture)
                      val mp = MediaPlayer()
                      surfaceRef = surface
                      mediaPlayerRef = mp
                      try {
                        mp.setDataSource(photoFile.absolutePath)
                        mp.setSurface(surface)
                        mp.isLooping = true
                        mp.setVolume(0f, 0f)
                        mp.setOnVideoSizeChangedListener { _, w, h ->
                          if (w > 0 && h > 0) {
                            videoWidth = w
                            videoHeight = h
                            val (dw, dh) = GalleryEngine.resolveVideoDisplayDimensions(
                              rawVideoWidth = w,
                              rawVideoHeight = h,
                              rotationDegrees = videoRotationDegrees,
                              thumbnailWidth = bitmap?.width ?: 0,
                              thumbnailHeight = bitmap?.height ?: 0,
                            )
                            applyCenterCropTransform(this@apply, dw, dh)
                          }
                        }
                        mp.setOnPreparedListener { preparedMp ->
                          if (mediaPlayerRef !== preparedMp) {
                            try {
                              preparedMp.release()
                            } catch (_: Throwable) {}
                            return@setOnPreparedListener
                          }
                          if (preparedMp.videoWidth > 0 && preparedMp.videoHeight > 0) {
                            videoWidth = preparedMp.videoWidth
                            videoHeight = preparedMp.videoHeight
                            val (dw, dh) = GalleryEngine.resolveVideoDisplayDimensions(
                              rawVideoWidth = preparedMp.videoWidth,
                              rawVideoHeight = preparedMp.videoHeight,
                              rotationDegrees = videoRotationDegrees,
                              thumbnailWidth = bitmap?.width ?: 0,
                              thumbnailHeight = bitmap?.height ?: 0,
                            )
                            applyCenterCropTransform(this@apply, dw, dh)
                          }
                          preparedMp.isLooping = true
                          try {
                            preparedMp.setVolume(0f, 0f)
                          } catch (_: Throwable) {}
                          isPlayerPrepared = true
                          try {
                            preparedMp.start()
                          } catch (_: Throwable) {}
                        }
                        mp.setOnErrorListener { _, _, _ ->
                          isPlayerPrepared = false
                          true
                        }
                        mp.prepareAsync()
                      } catch (_: Throwable) {
                        releasePreviewPlayer()
                      }
                    }

                    override fun onSurfaceTextureSizeChanged(
                      surface: SurfaceTexture,
                      width: Int,
                      height: Int,
                    ) {
                      applyCenterCropTransform(this@apply, viewW = width, viewH = height)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                      releasePreviewPlayer()
                      return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                  }
                }
              },
              update = { tv ->
                textureViewRef = tv
                applyCenterCropTransform(tv, displayVideoWidth, displayVideoHeight)
              },
              modifier = Modifier
                .size(coverW, coverH)
                .alpha(if (isPlayerPrepared) 1f else 0f),
            )
          }
        }
      }
    } else if (isPlayingVideoPreview && isAnimatedImageFile) {
      AnimatedImagePlayerSurface(
        file = photoFile,
        fallbackBitmap = bitmap,
        contentDescription = "Playing animated preview: ${photoFile.name}",
        isPlaying = true,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .testTag("video_preview_playing_${photoFile.name}")
          .testTag("animated_preview_playing_${photoFile.name}"),
      )
    }
  }
}

/**
 * Renders and auto-plays an animated image file (such as an animated `.gif` or animated `.webp`)
 * using [AnimatedImageDrawable] via [ImageDecoder] on API 28+, with a fallback to [fallbackBitmap]
 * while loading or when paused.
 */
@Composable
internal fun AnimatedImagePlayerSurface(
  file: File,
  fallbackBitmap: Bitmap? = null,
  contentDescription: String,
  isPlaying: Boolean = true,
  contentScale: ContentScale = ContentScale.Fit,
  modifier: Modifier = Modifier,
) {
  val isInspectionMode = LocalInspectionMode.current
  val filePath = file.absolutePath
  val fileLastMod = file.lastModified()
  var animatedDrawable by remember(filePath, fileLastMod) { mutableStateOf<Drawable?>(null) }

  LaunchedEffect(filePath, fileLastMod, isInspectionMode) {
    if (isInspectionMode || !file.exists()) return@LaunchedEffect
    val decoded = withContext(Dispatchers.IO) {
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val source = ImageDecoder.createSource(file)
          ImageDecoder.decodeDrawable(source)
        } else {
          null
        }
      } catch (_: Throwable) {
        null
      }
    }
    if (decoded != null) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && decoded is AnimatedImageDrawable) {
        decoded.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
      }
      animatedDrawable = decoded
    }
  }

  LaunchedEffect(animatedDrawable, isPlaying) {
    val anim = animatedDrawable as? Animatable ?: return@LaunchedEffect
    try {
      if (isPlaying) {
        if (!anim.isRunning) {
          anim.start()
        }
      } else {
        if (anim.isRunning) {
          anim.stop()
        }
      }
    } catch (_: Throwable) {}
  }

  DisposableEffect(animatedDrawable) {
    onDispose {
      val anim = animatedDrawable as? Animatable
      try {
        if (anim?.isRunning == true) {
          anim.stop()
        }
      } catch (_: Throwable) {}
    }
  }

  Box(
    modifier = modifier
      .semantics {
        this.contentDescription = contentDescription
      },
    contentAlignment = Alignment.Center,
  ) {
    if (fallbackBitmap != null && animatedDrawable == null) {
      Image(
        bitmap = fallbackBitmap.asImageBitmap(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = Modifier.fillMaxSize(),
      )
    } else if (animatedDrawable == null) {
      Icon(
        imageVector = Icons.Default.Gif,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier.size(48.dp),
      )
    }

    val drawable = animatedDrawable
    if (!isInspectionMode && drawable != null) {
      key(filePath, fileLastMod) {
        AndroidView(
          factory = { ctx ->
            ImageView(ctx).apply {
              scaleType = if (contentScale == ContentScale.Crop) {
                ImageView.ScaleType.CENTER_CROP
              } else {
                ImageView.ScaleType.FIT_CENTER
              }
              setImageDrawable(drawable)
              val anim = drawable as? Animatable
              try {
                if (isPlaying && anim?.isRunning == false) {
                  anim.start()
                }
              } catch (_: Throwable) {}
            }
          },
          update = { imageView ->
            imageView.scaleType = if (contentScale == ContentScale.Crop) {
              ImageView.ScaleType.CENTER_CROP
            } else {
              ImageView.ScaleType.FIT_CENTER
            }
            if (imageView.drawable !== drawable) {
              imageView.setImageDrawable(drawable)
            }
            val anim = drawable as? Animatable
            try {
              if (isPlaying) {
                if (anim?.isRunning == false) anim.start()
              } else {
                if (anim?.isRunning == true) anim.stop()
              }
            } catch (_: Throwable) {}
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun EmptyAlbumStateView(
  folderName: String,
  onCreateSubfolder: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(24.dp)
      .testTag("gallery_empty_album_state"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .size(76.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Default.FolderOpen,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(40.dp),
      )
    }
    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = "$folderName is empty",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "No photos or albums found",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(16.dp))
    OutlinedButton(
      onClick = onCreateSubfolder,
      shape = RoundedCornerShape(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.CreateNewFolder,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text("Create Album")
    }
  }
}

@Composable
private fun AddGalleryFolderDialog(
  parentDirectory: File,
  isRootLevel: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var folderName by rememberSaveable { mutableStateOf("") }
  val focusRequester = remember { FocusRequester() }
  val validationError = remember(folderName, parentDirectory) {
    if (folderName.isBlank()) null
    else FileManagerEngine.validateFileName(folderName.trim(), if (isRootLevel) null else parentDirectory)
  }
  val canConfirm = folderName.trim().isNotEmpty() && validationError == null

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("gallery_add_folder_dialog"),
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
            imageVector = Icons.Default.CreateNewFolder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = if (isRootLevel) "Add Album Folder" else "New Nested Album",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (isRootLevel) {
              "Load another folder into your gallery"
            } else {
              "Create a nested folder inside ${parentDirectory.name}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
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
            Icon(
              imageVector = Icons.Default.Folder,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Column {
              Text(
                text = "Location",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = parentDirectory.name.ifBlank { parentDirectory.absolutePath },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        OutlinedTextField(
          value = folderName,
          onValueChange = { folderName = it },
          label = { Text("Folder name") },
          singleLine = true,
          isError = validationError != null,
          supportingText = validationError?.let { err -> { Text(err) } },
          shape = RoundedCornerShape(14.dp),
          leadingIcon = {
            Icon(Icons.Default.FolderOpen, contentDescription = null)
          },
          trailingIcon = {
            if (folderName.isNotEmpty()) {
              IconButton(onClick = { folderName = "" }) {
                Icon(Icons.Default.Clear, contentDescription = "Clear")
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(
            onDone = {
              if (canConfirm) onConfirm(folderName.trim())
            }
          ),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("gallery_folder_name_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(folderName.trim()) },
        enabled = canConfirm,
        shape = CircleShape,
        modifier = Modifier.testTag("gallery_confirm_add_folder"),
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Create")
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

@Composable
private fun GalleryBulkInfoDialog(
  albums: List<GalleryAlbum>,
  photos: List<GalleryPhoto>,
  onDismiss: () -> Unit,
) {
  val info = remember(albums, photos) {
    GalleryEngine.getBulkSelectionInfo(albums, photos)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("gallery_bulk_info_dialog"),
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
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Selection Info",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${info.totalItems} ${if (info.totalItems == 1) "item" else "items"} selected",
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
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            GalleryDetailRow("Total Size", info.formattedSize)
            GalleryDetailRow("Exact Bytes", "${info.totalSizeBytes} bytes")
            GalleryDetailRow(
              "Breakdown",
              "${info.albumCount} ${if (info.albumCount == 1) "album" else "albums"}, " +
                "${info.photoCount} ${if (info.photoCount == 1) "photo" else "photos"}",
            )
            GalleryDetailRow(
              "Total Media Files",
              "${info.totalMediaFileCount} ${if (info.totalMediaFileCount == 1) "file" else "files"}",
            )
          }
        }

        if (albums.isNotEmpty()) {
          Text(
            text = "Selected Albums",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
          )
          albums.forEach { album ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = album.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = album.summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (photos.isNotEmpty()) {
          Text(
            text = "Selected Photos",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
          )
          photos.forEach { photo ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (photo.isVideo) Icons.Default.VideoFile else Icons.Default.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = photo.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = photo.sizeFormatted,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.testTag("gallery_close_bulk_info"),
      ) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun GalleryBulkDeleteConfirmDialog(
  albums: List<GalleryAlbum>,
  photos: List<GalleryPhoto>,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val info = remember(albums, photos) {
    GalleryEngine.getBulkSelectionInfo(albums, photos)
  }
  val itemNames = remember(albums, photos) {
    albums.map { it.name } + photos.map { it.name }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("gallery_bulk_delete_dialog"),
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
            text = "Delete ${info.totalItems} ${if (info.totalItems == 1) "item" else "items"}?",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Total: ${info.formattedSize}",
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
          text = "Are you sure you want to permanently delete the selected albums and photos? This action cannot be undone.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Card(
          shape = RoundedCornerShape(12.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            itemNames.take(4).forEach { name ->
              Text(
                text = "• $name",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (itemNames.size > 4) {
              Text(
                text = "...and ${itemNames.size - 4} more",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
          contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier.testTag("gallery_confirm_bulk_delete"),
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

@Composable
private fun GalleryDetailRow(label: String, value: String) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
    )
  }
}

internal fun sharePhotoFile(context: Context, file: File) {
  shareMediaFiles(context, listOf(file))
}

private fun shareMediaFiles(context: Context, files: List<File>) {
  if (files.isEmpty()) return
  if (files.size == 1) {
    CrossToolActions.shareFile(context, files.first())
  } else {
    CrossToolActions.shareMultipleFiles(
      context = context,
      filesToShare = files,
      chooserTitle = "Share ${files.size} items",
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun GalleryScreenTilePreview() {
  ToolboxTheme {
    GalleryScreen()
  }
}

@Preview(showBackground = true)
@Composable
private fun GalleryScreenListPreview() {
  ToolboxTheme {
    GalleryScreen(initialViewMode = GalleryViewMode.LIST)
  }
}
