package com.example.toolbox.ui.tools

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import com.example.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material3.AlertDialog
import com.example.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.example.toolbox.ui.theme.FilterChip
import com.example.toolbox.ui.theme.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.toolbox.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.toolbox.ui.theme.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.toolbox.ui.theme.ToolboxTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

internal class ArchiveEntryCrossToolDispatcher(
  val onOpenInGallery: (ArchiveEntryItem) -> Unit = {},
  val onEditMedia: (ArchiveEntryItem) -> Unit = {},
  val onInspectColor: (ArchiveEntryItem) -> Unit = {},
  val onPlayInMusic: (ArchiveEntryItem) -> Unit = {},
  val onOpenInPdfViewer: (ArchiveEntryItem) -> Unit = {},
  val onConvertEntry: (ArchiveEntryItem) -> Unit = {},
  val onSaveToNotes: (ArchiveEntryItem) -> Unit = {},
  val onImportToTodo: (ArchiveEntryItem) -> Unit = {},
  val onOpenArchiveFolderInFiles: () -> Unit = {},
)

internal val LocalArchiveEntryCrossToolActions = compositionLocalOf { ArchiveEntryCrossToolDispatcher() }

/**
 * Archive tool screen:
 * - Simple initial screen (similar to Audio / Image / Video Editor tools) with `+` to open an archive
 *   or zip files, plus sample archive & create-zip buttons.
 * - Full File Explorer-style viewing screen (similar to [FilesScreen]) with breadcrumb navigation,
 *   list/grid toggle, search bar, sort/group options, collapsible categories, multi-select toolbar,
 *   in-archive text/image preview, extraction, and zipping/modifying archives.
 */
@Composable
fun ArchiveScreen(
  modifier: Modifier = Modifier,
  initialFile: File? = null,
  initialFilesToCompress: List<File>? = null,
  initialDirectory: File? = null,
  onNavigateBack: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val isInspection = LocalInspectionMode.current
  val coroutineScope = rememberCoroutineScope()

  val defaultBrowseDir = remember(initialDirectory, initialFile, isInspection) {
    initialDirectory
      ?: initialFile?.parentFile
      ?: if (isInspection) {
        File("/storage/emulated/0/Download")
      } else {
        val root = FileManagerEngine.getUserRootDirectory()
        val download = File(root, "Download")
        if (download.exists() && download.isDirectory) download else root
      }
  }

  var activeArchiveFile by remember(initialFile?.absolutePath) {
    mutableStateOf(initialFile?.takeIf { ArchiveEngine.isSupportedArchive(it) })
  }
  var archiveRevision by remember { mutableIntStateOf(0) }
  var isBusy by remember { mutableStateOf(false) }

  var loadedArchiveInfo by remember(activeArchiveFile?.absolutePath) {
    val file = activeArchiveFile
    mutableStateOf(
      if (file != null && isInspection && !file.exists()) {
        getPreviewSampleArchiveInfo(file)
      } else {
        null
      }
    )
  }
  var isLoadingArchive by remember(activeArchiveFile?.absolutePath) {
    val file = activeArchiveFile
    mutableStateOf(file != null && !(isInspection && !file.exists()))
  }

  LaunchedEffect(activeArchiveFile?.absolutePath, archiveRevision, isInspection) {
    val file = activeArchiveFile
    if (file == null) {
      loadedArchiveInfo = null
      isLoadingArchive = false
      return@LaunchedEffect
    }
    if (isInspection && !file.exists()) {
      loadedArchiveInfo = getPreviewSampleArchiveInfo(file)
      isLoadingArchive = false
      return@LaunchedEffect
    }
    if (loadedArchiveInfo == null) {
      isLoadingArchive = true
    }
    val parsed = withContext(Dispatchers.IO) {
      ArchiveEngine.readArchive(file).getOrNull()
    }
    loadedArchiveInfo = parsed
    isLoadingArchive = false
    if (parsed == null) {
      Toast.makeText(context, "Could not open archive ${file.name}", Toast.LENGTH_SHORT).show()
      activeArchiveFile = null
    }
  }

  val archiveInfo = loadedArchiveInfo

  // Explorer navigation & view state inside the opened archive
  var currentVirtualDir by rememberSaveable(activeArchiveFile?.absolutePath) { mutableStateOf("") }
  var viewMode by rememberSaveable { mutableStateOf(FileViewMode.LIST) }
  var gridColumnsPerRow by rememberSaveable {
    mutableIntStateOf(
      if (isInspection) DEFAULT_FILES_GRID_COLUMNS else FileManagerEngine.getGridColumnsPerRow(context)
    )
  }
  fun updateGridColumnsPerRow(newColumns: Int) {
    val coerced = FileManagerEngine.coerceGridColumnsPerRow(newColumns)
    gridColumnsPerRow = coerced
    if (!isInspection) {
      FileManagerEngine.setGridColumnsPerRow(context, coerced)
    }
  }
  var groupOption by rememberSaveable { mutableStateOf(FileGroupOption.TYPE) }
  var sortOrder by rememberSaveable { mutableStateOf(FileSortOrder.NAME_ASC) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var isSearchActive by rememberSaveable { mutableStateOf(false) }
  var showSortMenu by remember { mutableStateOf(false) }
  var isFabExpanded by rememberSaveable { mutableStateOf(false) }

  var collapsedGroupTitles by remember(currentVirtualDir, groupOption) {
    mutableStateOf(setOf<String>())
  }

  // Multi-selection state
  var isSelectionMode by rememberSaveable { mutableStateOf(false) }
  var selectedArchivePaths by remember { mutableStateOf(setOf<String>()) }

  // Dialog states
  var showCreateZipDialog by remember(initialFile?.absolutePath, initialFilesToCompress) {
    mutableStateOf(
      (!initialFilesToCompress.isNullOrEmpty() && initialFilesToCompress.any { it.exists() }) ||
        (initialFile != null && initialFile.exists() && !ArchiveEngine.isSupportedArchive(initialFile))
    )
  }
  var preselectedFilesForZip by remember(initialFile?.absolutePath, initialFilesToCompress) {
    mutableStateOf(
      when {
        !initialFilesToCompress.isNullOrEmpty() -> initialFilesToCompress.filter { it.exists() }
        initialFile != null && initialFile.exists() && !ArchiveEngine.isSupportedArchive(initialFile) ->
          listOf(initialFile)
        else -> emptyList()
      }
    )
  }
  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var showArchiveInfoDialog by remember { mutableStateOf(false) }
  var showBulkInfoDialog by remember { mutableStateOf(false) }
  var showBulkDeleteDialog by remember { mutableStateOf(false) }

  // Password encryption & session unlock state (keyed by canonical/absolute path)
  var unlockedPasswords by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
  var showUnlockPasswordDialog by remember { mutableStateOf(false) }
  var pendingActionAfterUnlock by remember { mutableStateOf<((String?) -> Unit)?>(null) }
  var showManagePasswordDialog by remember { mutableStateOf(false) }

  val activeArchivePassword = activeArchiveFile?.absolutePath?.let { unlockedPasswords[it] }
  val isArchiveLocked = archiveInfo?.isEncrypted == true && activeArchivePassword.isNullOrEmpty()

  LaunchedEffect(archiveInfo?.file?.absolutePath, archiveInfo?.isEncrypted) {
    val info = archiveInfo
    if (!isInspection && info != null && info.isEncrypted && unlockedPasswords[info.file.absolutePath].isNullOrEmpty()) {
      showUnlockPasswordDialog = true
    }
  }

  fun runWithUnlockedArchive(info: ArchiveInfo, action: (password: String?) -> Unit) {
    if (!info.isEncrypted) {
      action(null)
    } else {
      val cachedPw = unlockedPasswords[info.file.absolutePath]
      if (!cachedPw.isNullOrEmpty()) {
        action(cachedPw)
      } else {
        pendingActionAfterUnlock = action
        showUnlockPasswordDialog = true
      }
    }
  }

  var extractPathsTarget by remember { mutableStateOf<Set<String>?>(null) } // emptySet() means extract all
  var entryForDetails by remember { mutableStateOf<ArchiveEntryItem?>(null) }
  var entryForTextPreview by remember { mutableStateOf<ArchiveEntryItem?>(null) }
  var entryForImagePreview by remember { mutableStateOf<ArchiveEntryItem?>(null) }
  var entryToRename by remember { mutableStateOf<ArchiveEntryItem?>(null) }
  var entryToDelete by remember { mutableStateOf<ArchiveEntryItem?>(null) }

  var lastOperationBanner by remember { mutableStateOf<ArchiveOperationResult?>(null) }
  val crossToolHostState = rememberCrossToolFileHostState()

  // If initialFile or initialFilesToCompress was passed and is NOT an archive,
  // pre-open the Create Zip dialog with those files selected.
  LaunchedEffect(initialFile?.absolutePath, initialFilesToCompress) {
    if (!initialFilesToCompress.isNullOrEmpty()) {
      val valid = initialFilesToCompress.filter { it.exists() }
      if (valid.isNotEmpty()) {
        preselectedFilesForZip = valid
        showCreateZipDialog = true
      }
    } else if (initialFile != null && initialFile.exists() && !ArchiveEngine.isSupportedArchive(initialFile)) {
      preselectedFilesForZip = listOf(initialFile)
      showCreateZipDialog = true
    }
  }

  // System document picker
  val systemFilePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent(),
  ) { uri: Uri? ->
    if (uri != null) {
      coroutineScope.launch {
        isBusy = true
        val copied = withContext(Dispatchers.IO) {
          copyUriToTempSourceFile(context, uri)
        }
        isBusy = false
        if (copied != null) {
          if (ArchiveEngine.isSupportedArchive(copied)) {
            activeArchiveFile = copied
            currentVirtualDir = ""
            selectedArchivePaths = emptySet()
            isSelectionMode = false
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else {
            preselectedFilesForZip = listOf(copied)
            showCreateZipDialog = true
          }
        } else {
          Toast.makeText(context, "Could not load selected file", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  // System multi-file picker for adding files to the active archive
  val addFilesToArchiveLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments(),
  ) { uris: List<Uri> ->
    val info = archiveInfo ?: return@rememberLauncherForActivityResult
    if (uris.isNotEmpty()) {
      runWithUnlockedArchive(info) { pw ->
        coroutineScope.launch {
          isBusy = true
          val filesToAdd = withContext(Dispatchers.IO) {
            uris.mapNotNull { uri -> copyUriToTempSourceFile(context, uri) }
          }
          if (filesToAdd.isNotEmpty()) {
            val result = withContext(Dispatchers.IO) {
              ArchiveEngine.addFilesToArchive(
                archiveFile = info.file,
                filesToAdd = filesToAdd,
                targetVirtualDir = currentVirtualDir,
                compressionLevel = ArchiveCompressionLevel.BALANCED,
                password = pw,
              )
            }
            isBusy = false
            lastOperationBanner = result
            if (result.success) {
              archiveRevision++
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else if (result.passwordRequired || result.invalidPassword) {
              showUnlockPasswordDialog = true
            }
            Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
          } else {
            isBusy = false
            Toast.makeText(context, "Could not load selected files", Toast.LENGTH_SHORT).show()
          }
        }
      }
    }
  }

  fun navigateToVirtualDir(dirPath: String) {
    currentVirtualDir = ArchiveEngine.normalizeArchivePath(dirPath)
    searchQuery = ""
    isSearchActive = false
    isSelectionMode = false
    selectedArchivePaths = emptySet()
    isFabExpanded = false
  }

  val canGoUpInArchive = ArchiveEngine.canNavigateUp(currentVirtualDir)

  fun navigateUpInArchive(): Boolean {
    val parent = ArchiveEngine.navigateUpVirtualDirectory(currentVirtualDir) ?: return false
    navigateToVirtualDir(parent)
    return true
  }

  fun closeCurrentArchive() {
    activeArchiveFile = null
    currentVirtualDir = ""
    searchQuery = ""
    isSearchActive = false
    isSelectionMode = false
    selectedArchivePaths = emptySet()
    isFabExpanded = false
  }

  fun openEntryExternally(info: ArchiveInfo, entry: ArchiveEntryItem, chooseApp: Boolean) {
    runWithUnlockedArchive(info) { pw ->
      coroutineScope.launch {
        val extractedTemp = withContext(Dispatchers.IO) {
          ArchiveEngine.extractEntryToTempFile(context, info.file, entry, password = pw)
        }
        if (extractedTemp != null) {
          FileManagerEngine.openFile(context, extractedTemp, chooseApp)
        } else {
          Toast.makeText(context, "Could not extract ${entry.name}", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  fun shareArchiveEntry(info: ArchiveInfo, entry: ArchiveEntryItem) {
    runWithUnlockedArchive(info) { pw ->
      coroutineScope.launch {
        val extractedTemp = withContext(Dispatchers.IO) {
          ArchiveEngine.extractEntryToTempFile(context, info.file, entry, password = pw)
        }
        if (extractedTemp != null) {
          CrossToolActions.shareFile(
            context = context,
            file = extractedTemp,
            mimeTypeOverride = entry.mimeType,
            chooserTitle = "Share ${entry.name}",
          )
        } else {
          Toast.makeText(context, "Could not extract ${entry.name}", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  fun withExtractedEntryTempFile(
    info: ArchiveInfo,
    entry: ArchiveEntryItem,
    onExtracted: (File) -> Unit,
  ) {
    runWithUnlockedArchive(info) { pw ->
      coroutineScope.launch {
        val extractedTemp = withContext(Dispatchers.IO) {
          ArchiveEngine.extractEntryToTempFile(context, info.file, entry, password = pw)
        }
        if (extractedTemp != null) {
          onExtracted(extractedTemp)
        } else {
          Toast.makeText(context, "Could not extract ${entry.name}", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  if (crossToolHostState.RenderSubScreen(
      modifier = modifier,
      onRefreshNeeded = { archiveRevision++ },
    )
  ) {
    return
  }

  val crossToolDispatcher = remember(archiveInfo, crossToolHostState) {
    ArchiveEntryCrossToolDispatcher(
      onOpenInGallery = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          crossToolHostState.fileForGallery = file
        }
      },
      onEditMedia = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          when {
            ArchiveEngine.isImageEntry(entry) -> crossToolHostState.fileForImageEditor = file
            ArchiveEngine.isVideoEntry(entry) -> crossToolHostState.fileForVideoEditor = file
            ArchiveEngine.isAudioEntry(entry) -> crossToolHostState.fileForAudioEditor = file
          }
        }
      },
      onInspectColor = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          crossToolHostState.fileForColorPicker = file
        }
      },
      onPlayInMusic = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          crossToolHostState.fileForMusicPlayer = file
        }
      },
      onOpenInPdfViewer = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          crossToolHostState.fileForPdfViewer = file
        }
      },
      onConvertEntry = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          crossToolHostState.fileForConverter = file
        }
      },
      onSaveToNotes = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          CrossToolActions.saveFileToNotes(context, file)
        }
      },
      onImportToTodo = { entry ->
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        withExtractedEntryTempFile(info, entry) { file ->
          CrossToolActions.importFileToTodo(context, file)
        }
      },
      onOpenArchiveFolderInFiles = {
        val info = archiveInfo ?: return@ArchiveEntryCrossToolDispatcher
        crossToolHostState.directoryForFiles = info.file.parentFile ?: defaultBrowseDir
      },
    )
  }

  BackHandler(
    enabled = entryForTextPreview == null &&
      entryForImagePreview == null &&
      !showCreateZipDialog &&
      (isFabExpanded ||
        isSelectionMode ||
        isSearchActive ||
        canGoUpInArchive ||
        onNavigateBack != null),
  ) {
    when {
      isFabExpanded -> {
        isFabExpanded = false
      }
      isSelectionMode -> {
        isSelectionMode = false
        selectedArchivePaths = emptySet()
      }
      isSearchActive -> {
        isSearchActive = false
        searchQuery = ""
      }
      canGoUpInArchive -> {
        navigateUpInArchive()
      }
      onNavigateBack != null -> {
        onNavigateBack()
      }
    }
  }

  CompositionLocalProvider(LocalArchiveEntryCrossToolActions provides crossToolDispatcher) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .toolboxScreenBackground(MaterialTheme.colorScheme.background)
        .testTag("archive_screen"),
    ) {
    val currentInfo = archiveInfo
    val loadingFile = activeArchiveFile
    val activeTextEntry = entryForTextPreview
    val activeImageEntry = entryForImagePreview
    if (activeTextEntry != null && currentInfo != null) {
      ArchiveTextPreviewFullScreenView(
        archiveFile = currentInfo.file,
        entry = activeTextEntry,
        password = activeArchivePassword,
        onDismiss = { entryForTextPreview = null },
        onExtract = {
          entryForTextPreview = null
          runWithUnlockedArchive(currentInfo) {
            extractPathsTarget = setOf(activeTextEntry.archivePath)
          }
        },
      )
    } else if (activeImageEntry != null && currentInfo != null) {
      ArchiveImagePreviewFullScreenView(
        archiveFile = currentInfo.file,
        entry = activeImageEntry,
        password = activeArchivePassword,
        onDismiss = { entryForImagePreview = null },
        onExtract = {
          entryForImagePreview = null
          runWithUnlockedArchive(currentInfo) {
            extractPathsTarget = setOf(activeImageEntry.archivePath)
          }
        },
        onShare = {
          shareArchiveEntry(currentInfo, activeImageEntry)
        },
      )
    } else if (showCreateZipDialog) {
      CreateZipArchiveFullScreenView(
        initialDirectory = activeArchiveFile?.parentFile ?: defaultBrowseDir,
        initialSelectedFiles = preselectedFilesForZip,
        onDismiss = {
          showCreateZipDialog = false
          preselectedFilesForZip = emptyList()
        },
        onCreateArchive = { sourceFiles, outputFile, format, compressionLevel, password, encryptionMethod ->
          showCreateZipDialog = false
          preselectedFilesForZip = emptyList()
          coroutineScope.launch {
            isBusy = true
            val result = withContext(Dispatchers.IO) {
              ArchiveEngine.createArchive(
                sourceFiles = sourceFiles,
                outputFile = outputFile,
                format = format,
                compressionLevel = compressionLevel,
                password = password,
                encryptionMethod = encryptionMethod,
              )
            }
            isBusy = false
            lastOperationBanner = result
            if (result.success && result.outputFile != null) {
              if (!password.isNullOrEmpty()) {
                unlockedPasswords = unlockedPasswords + (result.outputFile.absolutePath to password)
              } else {
                unlockedPasswords = unlockedPasswords - result.outputFile.absolutePath
              }
              activeArchiveFile = result.outputFile
              currentVirtualDir = ""
              selectedArchivePaths = emptySet()
              isSelectionMode = false
              archiveRevision++
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
              Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
            }
          }
        },
      )
    } else if (currentInfo == null && loadingFile != null && isLoadingArchive) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .testTag("archive_explorer_view"),
      ) {
        ArchiveExplorerHeader(
          title = loadingFile.name,
          subtext = "Loading archive…",
          canNavigateUp = false,
          onNavigateUp = {},
          onNavigateBack = onNavigateBack,
          isSearchActive = false,
          searchQuery = "",
          onToggleSearch = {},
          onSearchQueryChange = {},
          viewMode = viewMode,
          gridColumnsPerRow = gridColumnsPerRow,
          onToggleViewMode = {},
          onExtractAll = {},
          onCloseArchive = { closeCurrentArchive() },
          isSelectionMode = false,
          selectedCount = 0,
          totalCount = 0,
          onToggleSelectAll = {},
          onCloseSelection = {},
          onBulkExtract = {},
          onBulkInfo = {},
          onBulkDelete = {},
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      }
    } else if (currentInfo == null) {
      // ====================================================================
      // 1. SIMPLE INITIAL SCREEN (Similar to Audio / Image / Video Editors)
      // ====================================================================
      Column(
        modifier = Modifier.fillMaxSize(),
      ) {
        ArchiveInitialTopBar(
          onCreateZipClick = {
            preselectedFilesForZip = emptyList()
            showCreateZipDialog = true
          },
          onNavigateBack = onNavigateBack,
        )

        ArchiveInitialView(
          onOpenFile = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            systemFilePickerLauncher.launch("*/*")
          },
          onCreateZip = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            preselectedFilesForZip = emptyList()
            showCreateZipDialog = true
          },
          onUseSample = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            coroutineScope.launch {
              isBusy = true
              val sampleFile = withContext(Dispatchers.IO) {
                FileManagerEngine.getOrCreateSampleArchiveFile(context)
              }
              isBusy = false
              activeArchiveFile = sampleFile
              currentVirtualDir = ""
              selectedArchivePaths = emptySet()
              isSelectionMode = false
              archiveRevision++
            }
          },
          isLoading = isBusy,
          modifier = Modifier.weight(1f),
        )
      }
    } else {
      // ====================================================================
      // 2. FILE EXPLORER-STYLE VIEWING SCREEN (Similar to FilesScreen)
      // ====================================================================
      val visibleEntries = remember(currentInfo, currentVirtualDir, searchQuery) {
        ArchiveEngine.resolveVisibleEntries(currentInfo, currentVirtualDir, searchQuery)
      }
      val groupedEntries = remember(visibleEntries, groupOption, sortOrder) {
        ArchiveEngine.groupAndSortEntries(visibleEntries, groupOption, sortOrder)
      }
      val processedEntries = remember(groupedEntries) {
        groupedEntries.flatMap { it.items }
      }
      val selectedEntries = remember(processedEntries, selectedArchivePaths) {
        processedEntries.filter { it.archivePath in selectedArchivePaths }
      }
      val dirSummary = remember(currentInfo, currentVirtualDir) {
        ArchiveEngine.getVirtualDirectorySummary(currentInfo, currentVirtualDir)
      }

      val headerTitle = if (canGoUpInArchive) {
        ArchiveEngine.leafNameOf(currentVirtualDir)
      } else {
        currentInfo.file.name
      }

      val headerSubtext = if (canGoUpInArchive) {
        val folderSize = FileManagerEngine.formatFileSize(dirSummary.first)
        "$folderSize • ${currentInfo.file.name}"
      } else {
        val compSize = FileManagerEngine.formatFileSize(currentInfo.archiveFileSizeBytes)
        val uncompSize = FileManagerEngine.formatFileSize(currentInfo.totalUncompressedBytes)
        val encTag = if (currentInfo.isEncrypted) {
          " • ${currentInfo.encryptionMethod.shortLabel} ${if (isArchiveLocked) "(Locked)" else "(Encrypted)"}"
        } else {
          ""
        }
        "${currentInfo.format.displayName}$encTag • $compSize ($uncompSize uncompressed)"
      }

      Column(
        modifier = Modifier
          .fillMaxSize()
          .testTag("archive_explorer_view"),
      ) {
        // 1. Top Header Bar (Matching FilesHeader)
        ArchiveExplorerHeader(
          title = headerTitle,
          subtext = headerSubtext,
          canNavigateUp = canGoUpInArchive,
          onNavigateUp = { navigateUpInArchive() },
          onNavigateBack = onNavigateBack,
          isSearchActive = isSearchActive,
          searchQuery = searchQuery,
          onToggleSearch = {
            isSearchActive = !isSearchActive
            if (!isSearchActive) searchQuery = ""
          },
          onSearchQueryChange = { searchQuery = it },
          viewMode = viewMode,
          gridColumnsPerRow = gridColumnsPerRow,
          onToggleViewMode = {
            if (viewMode == FileViewMode.LIST) {
              viewMode = FileViewMode.GRID
              updateGridColumnsPerRow(MIN_FILES_GRID_COLUMNS)
            } else if (gridColumnsPerRow < MAX_FILES_GRID_COLUMNS) {
              updateGridColumnsPerRow(gridColumnsPerRow + 1)
            } else {
              viewMode = FileViewMode.LIST
            }
          },
          onSelectListView = {
            viewMode = FileViewMode.LIST
          },
          onSelectGridColumns = { cols ->
            viewMode = FileViewMode.GRID
            updateGridColumnsPerRow(cols)
          },
          onExtractAll = {
            runWithUnlockedArchive(currentInfo) {
              extractPathsTarget = emptySet()
            }
          },
          onCloseArchive = {
            closeCurrentArchive()
          },
          isSelectionMode = isSelectionMode,
          selectedCount = selectedArchivePaths.size,
          totalCount = processedEntries.size,
          onToggleSelectAll = {
            selectedArchivePaths = if (selectedArchivePaths.size == processedEntries.size && processedEntries.isNotEmpty()) {
              emptySet()
            } else {
              processedEntries.map { it.archivePath }.toSet()
            }
          },
          onCloseSelection = {
            isSelectionMode = false
            selectedArchivePaths = emptySet()
          },
          onBulkExtract = {
            if (selectedArchivePaths.isNotEmpty()) {
              runWithUnlockedArchive(currentInfo) {
                extractPathsTarget = selectedArchivePaths
              }
            }
          },
          onBulkInfo = {
            if (selectedEntries.isNotEmpty()) {
              showBulkInfoDialog = true
            }
          },
          onBulkDelete = {
            if (selectedArchivePaths.isNotEmpty()) {
              runWithUnlockedArchive(currentInfo) {
                showBulkDeleteDialog = true
              }
            }
          },
        )

        // 2. Quick Action Pill Row (Matching StorageDevicePillRow in FilesScreen)
        ArchiveActionPillRow(
          archiveName = currentInfo.file.name,
          isAtRoot = !canGoUpInArchive,
          supportsModify = currentInfo.format.supportsMultiEntryWrite,
          supportsPasswordEncryption = currentInfo.format.supportsPasswordEncryption,
          isEncrypted = currentInfo.isEncrypted,
          isLocked = isArchiveLocked,
          viewMode = viewMode,
          gridColumnsPerRow = gridColumnsPerRow,
          onGridColumnsChange = { updateGridColumnsPerRow(it) },
          sortOrder = sortOrder,
          groupOption = groupOption,
          showSortMenu = showSortMenu,
          onOpenSortMenu = { showSortMenu = true },
          onDismissSortMenu = { showSortMenu = false },
          onSelectSortOrder = {
            sortOrder = it
            showSortMenu = false
          },
          onSelectGroupOption = {
            groupOption = it
            showSortMenu = false
          },
          onNavigateRoot = { navigateToVirtualDir("") },
          onExtractAll = {
            runWithUnlockedArchive(currentInfo) {
              extractPathsTarget = emptySet()
            }
          },
          onAddFiles = {
            runWithUnlockedArchive(currentInfo) {
              addFilesToArchiveLauncher.launch(arrayOf("*/*"))
            }
          },
          onPasswordActionClick = {
            if (currentInfo.isEncrypted && isArchiveLocked) {
              showUnlockPasswordDialog = true
            } else {
              showManagePasswordDialog = true
            }
          },
          onNewZip = {
            preselectedFilesForZip = emptyList()
            showCreateZipDialog = true
          },
          onShowArchiveInfo = { showArchiveInfoDialog = true },
        )

        // Optional status banner after extract / zip / add
        val banner = lastOperationBanner
        AnimatedVisibility(visible = banner != null) {
          if (banner != null) {
            ArchiveOperationBanner(
              result = banner,
              onDismiss = { lastOperationBanner = null },
            )
          }
        }

        // 3. Breadcrumb Path Bar & Summary (Matching BreadcrumbBar in FilesScreen)
        ArchiveBreadcrumbBar(
          archiveFileName = currentInfo.file.name,
          currentVirtualDir = currentVirtualDir,
          directorySummary = dirSummary,
          onNavigateToVirtualDir = { navigateToVirtualDir(it) },
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // 4. File List / Grid or Empty State
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .pinchToChangeColumns(
              enabled = true,
              isListView = viewMode == FileViewMode.LIST,
              columnsPerRow = gridColumnsPerRow,
              minColumns = MIN_FILES_GRID_COLUMNS,
              maxColumns = MAX_FILES_GRID_COLUMNS,
              onColumnsChange = { cols ->
                val wasListView = viewMode == FileViewMode.LIST
                val previousCols = gridColumnsPerRow
                if (wasListView) {
                  viewMode = FileViewMode.GRID
                }
                updateGridColumnsPerRow(cols)
                if (wasListView || previousCols != gridColumnsPerRow) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
              },
              onSelectListView = {
                if (viewMode != FileViewMode.LIST) {
                  viewMode = FileViewMode.LIST
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
              },
            ),
        ) {
          if (processedEntries.isEmpty()) {
            EmptyArchiveEntriesView(
              isSearching = searchQuery.isNotEmpty(),
              searchQuery = searchQuery,
              supportsModify = currentInfo.format.supportsMultiEntryWrite,
              onAddFiles = {
                runWithUnlockedArchive(currentInfo) {
                  addFilesToArchiveLauncher.launch(arrayOf("*/*"))
                }
              },
              onCreateFolder = {
                runWithUnlockedArchive(currentInfo) {
                  showCreateFolderDialog = true
                }
              },
            )
          } else {
            when (viewMode) {
              FileViewMode.LIST -> {
                LazyColumn(
                  modifier = Modifier
                    .fillMaxSize()
                    .testTag("archive_list_view"),
                  contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 88.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  groupedEntries.forEach { group ->
                    val isCollapsed = group.title.isNotEmpty() && group.title in collapsedGroupTitles
                    if (group.title.isNotEmpty()) {
                      item(key = "header_${group.title}") {
                        ArchiveGroupHeader(
                          title = group.title,
                          count = group.items.size,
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
                        items = group.items,
                        key = { it.archivePath },
                      ) { item ->
                        ArchiveEntryListItem(
                          item = item,
                          isArchiveLocked = isArchiveLocked,
                          isSelectionMode = isSelectionMode,
                          isSelected = item.archivePath in selectedArchivePaths,
                          supportsModify = currentInfo.format.supportsMultiEntryWrite,
                          onToggleSelect = {
                            selectedArchivePaths = if (item.archivePath in selectedArchivePaths) {
                              selectedArchivePaths - item.archivePath
                            } else {
                              selectedArchivePaths + item.archivePath
                            }
                          },
                          onClick = {
                            when {
                              item.isDirectory -> navigateToVirtualDir(item.archivePath)
                              ArchiveEngine.isTextEntry(item) -> runWithUnlockedArchive(currentInfo) {
                                entryForTextPreview = item
                              }
                              ArchiveEngine.isImageEntry(item) -> runWithUnlockedArchive(currentInfo) {
                                entryForImagePreview = item
                              }
                              else -> entryForDetails = item
                            }
                          },
                          onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!isSelectionMode) {
                              isSelectionMode = true
                              selectedArchivePaths = setOf(item.archivePath)
                            } else {
                              selectedArchivePaths = if (item.archivePath in selectedArchivePaths) {
                                selectedArchivePaths - item.archivePath
                              } else {
                                selectedArchivePaths + item.archivePath
                              }
                            }
                          },
                          onPreviewText = {
                            runWithUnlockedArchive(currentInfo) { entryForTextPreview = item }
                          },
                          onPreviewImage = {
                            runWithUnlockedArchive(currentInfo) { entryForImagePreview = item }
                          },
                          onExtractEntry = {
                            runWithUnlockedArchive(currentInfo) {
                              extractPathsTarget = setOf(item.archivePath)
                            }
                          },
                          onOpenWith = { openEntryExternally(currentInfo, item, chooseApp = true) },
                          onShare = { shareArchiveEntry(currentInfo, item) },
                          onRename = {
                            runWithUnlockedArchive(currentInfo) { entryToRename = item }
                          },
                          onDetails = { entryForDetails = item },
                          onDelete = {
                            runWithUnlockedArchive(currentInfo) { entryToDelete = item }
                          },
                        )
                      }
                    }
                  }
                }
              }
              FileViewMode.GRID -> {
                val coercedColumns = FileManagerEngine.coerceGridColumnsPerRow(gridColumnsPerRow)
                val isCompactGrid = coercedColumns >= 5
                LazyVerticalGrid(
                  columns = GridCells.Fixed(coercedColumns),
                  modifier = Modifier
                    .fillMaxSize()
                    .testTag("archive_grid_view"),
                  contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 88.dp),
                  verticalArrangement = Arrangement.spacedBy(if (isCompactGrid) 6.dp else 8.dp),
                  horizontalArrangement = Arrangement.spacedBy(if (isCompactGrid) 6.dp else 8.dp),
                ) {
                  groupedEntries.forEach { group ->
                    val isCollapsed = group.title.isNotEmpty() && group.title in collapsedGroupTitles
                    if (group.title.isNotEmpty()) {
                      item(
                        key = "header_${group.title}",
                        span = { GridItemSpan(maxLineSpan) },
                      ) {
                        ArchiveGroupHeader(
                          title = group.title,
                          count = group.items.size,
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
                        items = group.items,
                        key = { it.archivePath },
                      ) { item ->
                        ArchiveEntryGridItem(
                          item = item,
                          isArchiveLocked = isArchiveLocked,
                          isCompact = isCompactGrid,
                          isSelectionMode = isSelectionMode,
                          isSelected = item.archivePath in selectedArchivePaths,
                          supportsModify = currentInfo.format.supportsMultiEntryWrite,
                          onToggleSelect = {
                            selectedArchivePaths = if (item.archivePath in selectedArchivePaths) {
                              selectedArchivePaths - item.archivePath
                            } else {
                              selectedArchivePaths + item.archivePath
                            }
                          },
                          onClick = {
                            when {
                              item.isDirectory -> navigateToVirtualDir(item.archivePath)
                              ArchiveEngine.isTextEntry(item) -> runWithUnlockedArchive(currentInfo) {
                                entryForTextPreview = item
                              }
                              ArchiveEngine.isImageEntry(item) -> runWithUnlockedArchive(currentInfo) {
                                entryForImagePreview = item
                              }
                              else -> entryForDetails = item
                            }
                          },
                          onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!isSelectionMode) {
                              isSelectionMode = true
                              selectedArchivePaths = setOf(item.archivePath)
                            } else {
                              selectedArchivePaths = if (item.archivePath in selectedArchivePaths) {
                                selectedArchivePaths - item.archivePath
                              } else {
                                selectedArchivePaths + item.archivePath
                              }
                            }
                          },
                          onPreviewText = {
                            runWithUnlockedArchive(currentInfo) { entryForTextPreview = item }
                          },
                          onPreviewImage = {
                            runWithUnlockedArchive(currentInfo) { entryForImagePreview = item }
                          },
                          onExtractEntry = {
                            runWithUnlockedArchive(currentInfo) {
                              extractPathsTarget = setOf(item.archivePath)
                            }
                          },
                          onOpenWith = { openEntryExternally(currentInfo, item, chooseApp = true) },
                          onShare = { shareArchiveEntry(currentInfo, item) },
                          onRename = {
                            runWithUnlockedArchive(currentInfo) { entryToRename = item }
                          },
                          onDetails = { entryForDetails = item },
                          onDelete = {
                            runWithUnlockedArchive(currentInfo) { entryToDelete = item }
                          },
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

      // Scrim overlay when speed-dial FAB is expanded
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

      // Speed-dial FAB menu (matching FilesScreen bottom-end FAB)
      if (!isSelectionMode) {
        Column(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 16.dp),
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
              // Mini FAB: Extract All
              SpeedDialMiniFabRow(
                label = "Extract archive",
                icon = Icons.Default.Unarchive,
                testTag = "fab_extract_all",
                onClick = {
                  isFabExpanded = false
                  runWithUnlockedArchive(currentInfo) {
                    extractPathsTarget = emptySet()
                  }
                },
              )

              if (currentInfo.format.supportsPasswordEncryption) {
                SpeedDialMiniFabRow(
                  label = when {
                    currentInfo.isEncrypted && isArchiveLocked -> "Unlock archive"
                    currentInfo.isEncrypted -> "Password protection"
                    else -> "Encrypt with password"
                  },
                  icon = if (currentInfo.isEncrypted && isArchiveLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                  testTag = "fab_archive_password",
                  onClick = {
                    isFabExpanded = false
                    if (currentInfo.isEncrypted && isArchiveLocked) {
                      showUnlockPasswordDialog = true
                    } else {
                      showManagePasswordDialog = true
                    }
                  },
                )
              }

              if (currentInfo.format.supportsMultiEntryWrite) {
                // Mini FAB: Add Files to Archive
                SpeedDialMiniFabRow(
                  label = "Add files to archive",
                  icon = Icons.AutoMirrored.Filled.NoteAdd,
                  testTag = "fab_add_files",
                  onClick = {
                    isFabExpanded = false
                    runWithUnlockedArchive(currentInfo) {
                      addFilesToArchiveLauncher.launch(arrayOf("*/*"))
                    }
                  },
                )

                // Mini FAB: New Folder in Archive
                SpeedDialMiniFabRow(
                  label = "New folder",
                  icon = Icons.Default.CreateNewFolder,
                  testTag = "fab_new_folder",
                  onClick = {
                    isFabExpanded = false
                    runWithUnlockedArchive(currentInfo) {
                      showCreateFolderDialog = true
                    }
                  },
                )
              }

              // Mini FAB: Create New Zip Archive
              SpeedDialMiniFabRow(
                label = "Create new zip",
                icon = Icons.Default.FolderZip,
                testTag = "fab_create_new_zip",
                onClick = {
                  isFabExpanded = false
                  preselectedFilesForZip = emptyList()
                  showCreateZipDialog = true
                },
              )
            }
          }

          val addIconRotation by animateFloatAsState(
            targetValue = if (isFabExpanded) 135f else 0f,
            label = "archive_fab_rotation",
          )

          FloatingActionButton(
            onClick = { isFabExpanded = !isFabExpanded },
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
            modifier = Modifier.testTag("action_archive_fab"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = if (isFabExpanded) "Close actions" else "Archive actions",
              modifier = Modifier.rotate(addIconRotation),
            )
          }
        }
      }
    }
  }
  }

  // ============================================================================
  // DIALOGS
  // ============================================================================

  // 2. Unlock Encrypted Archive Password Dialog
  if (showUnlockPasswordDialog && archiveInfo != null && archiveInfo.isEncrypted && !showCreateZipDialog) {
    UnlockArchivePasswordDialog(
      archiveInfo = archiveInfo,
      onDismiss = {
        showUnlockPasswordDialog = false
        pendingActionAfterUnlock = null
      },
      onUnlocked = { verifiedPassword ->
        unlockedPasswords = unlockedPasswords + (archiveInfo.file.absolutePath to verifiedPassword)
        showUnlockPasswordDialog = false
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val pending = pendingActionAfterUnlock
        pendingActionAfterUnlock = null
        pending?.invoke(verifiedPassword)
      },
    )
  }

  // 2b. Encrypt / Change / Remove Archive Password Dialog
  if (showManagePasswordDialog && archiveInfo != null && archiveInfo.format.supportsPasswordEncryption) {
    ManageArchivePasswordDialog(
      archiveInfo = archiveInfo,
      currentUnlockedPassword = activeArchivePassword,
      onDismiss = { showManagePasswordDialog = false },
      onApplyPasswordChange = { currentPw, newPw, method ->
        showManagePasswordDialog = false
        coroutineScope.launch {
          isBusy = true
          val result = withContext(Dispatchers.IO) {
            ArchiveEngine.updateArchivePassword(
              archiveFile = archiveInfo.file,
              currentPassword = currentPw,
              newPassword = newPw,
              encryptionMethod = method,
            )
          }
          isBusy = false
          lastOperationBanner = result
          if (result.success) {
            unlockedPasswords = if (!newPw.isNullOrEmpty()) {
              unlockedPasswords + (archiveInfo.file.absolutePath to newPw)
            } else {
              unlockedPasswords - archiveInfo.file.absolutePath
            }
            archiveRevision++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else if (result.passwordRequired || result.invalidPassword) {
            showUnlockPasswordDialog = true
          }
          Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
        }
      },
    )
  }

  // 3. Extract Archive / Selected Entries Dialog
  val currentExtractTarget = extractPathsTarget
  if (currentExtractTarget != null && archiveInfo != null) {
    val defaultDestDir = archiveInfo.file.parentFile?.takeIf { it.exists() && it.canWrite() }
      ?: defaultBrowseDir
    val archiveStem = FileConverterEngine.extractFileStem(archiveInfo.file.name)
    ExtractArchiveDialog(
      archiveInfo = archiveInfo,
      selectedPaths = currentExtractTarget,
      initialDestinationDir = defaultDestDir,
      defaultSubfolderName = archiveStem,
      onDismiss = { extractPathsTarget = null },
      onConfirmExtract = { destinationDir, preserveStructure, overwriteExisting ->
        val pw = activeArchivePassword
        extractPathsTarget = null
        coroutineScope.launch {
          isBusy = true
          val result = withContext(Dispatchers.IO) {
            if (currentExtractTarget.isEmpty()) {
              ArchiveEngine.extractEntries(
                archiveFile = archiveInfo.file,
                selectedArchivePaths = emptySet(),
                destinationDir = destinationDir,
                preservePaths = preserveStructure,
                overwrite = overwriteExisting,
                extractEntireArchive = true,
                password = pw,
              )
            } else {
              ArchiveEngine.extractEntries(
                archiveFile = archiveInfo.file,
                selectedArchivePaths = currentExtractTarget,
                destinationDir = destinationDir,
                preservePaths = preserveStructure,
                overwrite = overwriteExisting,
                extractEntireArchive = false,
                password = pw,
              )
            }
          }
          isBusy = false
          lastOperationBanner = result
          if (result.passwordRequired || result.invalidPassword) {
            unlockedPasswords = unlockedPasswords - archiveInfo.file.absolutePath
            showUnlockPasswordDialog = true
          } else {
            isSelectionMode = false
            selectedArchivePaths = emptySet()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          }
          Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
        }
      },
    )
  }

  // 5. Create Folder in Archive Dialog
  if (showCreateFolderDialog && archiveInfo != null) {
    CreateArchiveFolderDialog(
      onDismiss = { showCreateFolderDialog = false },
      onCreate = { folderName ->
        val pw = activeArchivePassword
        showCreateFolderDialog = false
        coroutineScope.launch {
          val result = withContext(Dispatchers.IO) {
            ArchiveEngine.createFolderInArchive(
              archiveFile = archiveInfo.file,
              parentVirtualDir = currentVirtualDir,
              folderName = folderName,
              password = pw,
            )
          }
          if (result.success) {
            archiveRevision++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else if (result.passwordRequired || result.invalidPassword) {
            showUnlockPasswordDialog = true
          }
          Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
        }
      },
    )
  }

  // 6. Rename Entry in Archive Dialog
  val activeRenameEntry = entryToRename
  if (activeRenameEntry != null && archiveInfo != null) {
    RenameArchiveEntryDialog(
      item = activeRenameEntry,
      onDismiss = { entryToRename = null },
      onRename = { newName ->
        val pw = activeArchivePassword
        entryToRename = null
        coroutineScope.launch {
          val result = withContext(Dispatchers.IO) {
            ArchiveEngine.renameEntryInArchive(
              archiveFile = archiveInfo.file,
              oldArchivePath = activeRenameEntry.archivePath,
              newLeafName = newName,
              password = pw,
            )
          }
          if (result.success) {
            archiveRevision++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else if (result.passwordRequired || result.invalidPassword) {
            showUnlockPasswordDialog = true
          }
          Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
        }
      },
    )
  }

  // 7. Single Entry Delete Confirmation Dialog
  val activeDeleteEntry = entryToDelete
  if (activeDeleteEntry != null && archiveInfo != null) {
    DeleteArchiveEntriesDialog(
      itemNames = listOf(activeDeleteEntry.name),
      onDismiss = { entryToDelete = null },
      onConfirmDelete = {
        val pw = activeArchivePassword
        entryToDelete = null
        coroutineScope.launch {
          val result = withContext(Dispatchers.IO) {
            ArchiveEngine.deleteEntriesFromArchive(
              archiveFile = archiveInfo.file,
              pathsToRemove = setOf(activeDeleteEntry.archivePath),
              password = pw,
            )
          }
          if (result.success) {
            archiveRevision++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else if (result.passwordRequired || result.invalidPassword) {
            showUnlockPasswordDialog = true
          }
          Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
        }
      },
    )
  }

  // 8. Bulk Delete Confirmation Dialog
  if (showBulkDeleteDialog && archiveInfo != null) {
    val names = archiveInfo.allEntries
      .filter { it.archivePath in selectedArchivePaths }
      .map { it.name }
    DeleteArchiveEntriesDialog(
      itemNames = names,
      onDismiss = { showBulkDeleteDialog = false },
      onConfirmDelete = {
        val targets = selectedArchivePaths
        val pw = activeArchivePassword
        showBulkDeleteDialog = false
        coroutineScope.launch {
          val result = withContext(Dispatchers.IO) {
            ArchiveEngine.deleteEntriesFromArchive(
              archiveFile = archiveInfo.file,
              pathsToRemove = targets,
              password = pw,
            )
          }
          if (result.success) {
            isSelectionMode = false
            selectedArchivePaths = emptySet()
            archiveRevision++
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else if (result.passwordRequired || result.invalidPassword) {
            showUnlockPasswordDialog = true
          }
          Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
        }
      },
    )
  }

  // 9. Entry Details Dialog
  val activeDetailsEntry = entryForDetails
  if (activeDetailsEntry != null && archiveInfo != null) {
    ArchiveEntryDetailsDialog(
      item = activeDetailsEntry,
      archiveFile = archiveInfo.file,
      onDismiss = { entryForDetails = null },
      onExtract = {
        entryForDetails = null
        runWithUnlockedArchive(archiveInfo) {
          extractPathsTarget = setOf(activeDetailsEntry.archivePath)
        }
      },
      onPreviewText = if (ArchiveEngine.isTextEntry(activeDetailsEntry)) {
        {
          entryForDetails = null
          runWithUnlockedArchive(archiveInfo) {
            entryForTextPreview = activeDetailsEntry
          }
        }
      } else null,
      onPreviewImage = if (ArchiveEngine.isImageEntry(activeDetailsEntry)) {
        {
          entryForDetails = null
          runWithUnlockedArchive(archiveInfo) {
            entryForImagePreview = activeDetailsEntry
          }
        }
      } else null,
    )
  }

  // 10. Bulk Info Dialog
  if (showBulkInfoDialog && archiveInfo != null) {
    val selectedList = archiveInfo.allEntries.filter { it.archivePath in selectedArchivePaths }
    ArchiveBulkInfoDialog(
      items = selectedList,
      onDismiss = { showBulkInfoDialog = false },
    )
  }

  // 11. Archive Container Summary Info Dialog
  if (showArchiveInfoDialog && archiveInfo != null) {
    ArchiveContainerInfoDialog(
      archiveInfo = archiveInfo,
      isLocked = isArchiveLocked,
      onDismiss = { showArchiveInfoDialog = false },
      onManagePassword = if (archiveInfo.format.supportsPasswordEncryption) {
        {
          showArchiveInfoDialog = false
          if (archiveInfo.isEncrypted && isArchiveLocked) {
            showUnlockPasswordDialog = true
          } else {
            showManagePasswordDialog = true
          }
        }
      } else null,
      onShareArchive = {
        showArchiveInfoDialog = false
        shareConvertedFile(context, archiveInfo.file, archiveInfo.format.mimeType)
      },
    )
  }
}

// ============================================================================
// INITIAL SCREEN COMPONENTS (Simple editor-style initial screen)
// ============================================================================

@Composable
private fun ArchiveInitialTopBar(
  onCreateZipClick: () -> Unit,
  onNavigateBack: (() -> Unit)? = null,
) {
  ToolboxTopBar(
    title = "Archive",
    subtext = "Tap + to open or zip files",
    icon = Icons.Default.FolderZip,
    onNavigateBack = onNavigateBack,
    backContentDescription = "Back",
    backButtonTestTag = "action_navigate_back",
    actions = {
      TextButton(
        onClick = onCreateZipClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("action_create_archive"),
      ) {
        Icon(
          imageVector = Icons.Default.CreateNewFolder,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("New Zip")
      }
    },
  )
}

@Composable
private fun ArchiveInitialView(
  onOpenFile: () -> Unit,
  onCreateZip: () -> Unit,
  onUseSample: () -> Unit,
  isLoading: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(24.dp)
      .testTag("empty_state_card"),
  ) {
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .clip(RoundedCornerShape(24.dp))
        .clickable(enabled = !isLoading, onClick = onOpenFile)
        .padding(32.dp)
        .testTag("open_archive_button"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(72.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(32.dp),
              strokeWidth = 3.dp,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          } else {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Open archive",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(36.dp),
            )
          }
        }
      }

      Text(
        text = "tap to open file",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("tap_to_open_file_text"),
      )
    }

    Column(
      modifier = Modifier.align(Alignment.BottomCenter),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      OutlinedButton(
        onClick = onCreateZip,
        enabled = !isLoading,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.testTag("create_zip_initial_button"),
      ) {
        Icon(
          imageVector = Icons.Default.FolderZip,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "create zip from files",
          style = MaterialTheme.typography.labelLarge,
        )
      }

      TextButton(
        onClick = onUseSample,
        enabled = !isLoading,
        modifier = Modifier.testTag("open_sample_archive_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Inventory2,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "or try sample archive",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

// ============================================================================
// FILE EXPLORER-STYLE VIEWING SCREEN COMPONENTS
// ============================================================================

@Composable
private fun ArchiveExplorerHeader(
  title: String,
  subtext: String,
  canNavigateUp: Boolean,
  onNavigateUp: () -> Unit,
  onNavigateBack: (() -> Unit)?,
  isSearchActive: Boolean,
  searchQuery: String,
  onToggleSearch: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  viewMode: FileViewMode,
  gridColumnsPerRow: Int = DEFAULT_FILES_GRID_COLUMNS,
  onToggleViewMode: () -> Unit,
  onSelectListView: () -> Unit = onToggleViewMode,
  onSelectGridColumns: (Int) -> Unit = { onToggleViewMode() },
  onExtractAll: () -> Unit,
  onCloseArchive: () -> Unit,
  isSelectionMode: Boolean,
  selectedCount: Int,
  totalCount: Int,
  onToggleSelectAll: () -> Unit,
  onCloseSelection: () -> Unit,
  onBulkExtract: () -> Unit,
  onBulkInfo: () -> Unit,
  onBulkDelete: () -> Unit,
) {
  ToolboxTopBar(
    title = title,
    subtext = subtext,
    icon = Icons.Default.FolderZip,
    onNavigateBack = when {
      canNavigateUp -> onNavigateUp
      onNavigateBack != null -> onNavigateBack
      else -> null
    },
    backContentDescription = if (canNavigateUp) "Up" else "Back",
    backButtonTestTag = if (canNavigateUp) "action_navigate_up" else "action_navigate_back",
    searchState = ToolboxTopBarSearchState(
      isActive = isSearchActive,
      query = searchQuery,
      onQueryChange = onSearchQueryChange,
      onOpenSearch = onToggleSearch,
      onCloseSearch = onToggleSearch,
      placeholder = "Search inside archive...",
      closeContentDescription = "Close Search",
      toggleButtonTestTag = "action_toggle_search",
      closeButtonTestTag = "action_close_search",
      inputTestTag = "archive_search_input",
    ),
    selectionState = if (isSelectionMode) {
      ToolboxTopBarSelectionState(
        selectedCount = selectedCount,
        totalCount = totalCount,
        onToggleSelectAll = onToggleSelectAll,
        onCloseSelection = onCloseSelection,
        actions = {
          var showOverflowMenu by remember { mutableStateOf(false) }
          val hasSelection = selectedCount > 0

          IconButton(
            onClick = onBulkExtract,
            enabled = hasSelection,
            modifier = Modifier
              .size(36.dp)
              .testTag("action_bulk_extract"),
          ) {
            Icon(
              Icons.Default.Unarchive,
              contentDescription = "Extract selected",
              tint = if (hasSelection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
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
              Icons.Default.Info,
              contentDescription = "Info",
              tint = if (hasSelection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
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
              Icons.Default.Delete,
              contentDescription = "Delete",
              tint = if (hasSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.error.copy(alpha = 0.38f),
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
                Icons.Default.MoreVert,
                contentDescription = "More actions",
                modifier = Modifier.size(20.dp),
              )
            }

            DropdownMenu(
              expanded = showOverflowMenu,
              onDismissRequest = { showOverflowMenu = false },
            ) {
              DropdownMenuItem(
                text = { Text("Extract selected…") },
                leadingIcon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkExtract()
                },
              )
              DropdownMenuItem(
                text = { Text("Info") },
                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkInfo()
                },
              )
              DropdownMenuItem(
                text = { Text("Delete from archive", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                enabled = hasSelection,
                onClick = {
                  showOverflowMenu = false
                  onBulkDelete()
                },
              )
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text(if (selectedCount == totalCount && totalCount > 0) "Deselect all" else "Select all") },
                leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onToggleSelectAll()
                },
              )
              DropdownMenuItem(
                text = { Text("Exit selection") },
                leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
                onClick = {
                  showOverflowMenu = false
                  onCloseSelection()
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
      ToolboxViewModeCycleButton(
        isListView = viewMode == FileViewMode.LIST,
        columnsPerRow = gridColumnsPerRow,
        minColumns = MIN_FILES_GRID_COLUMNS,
        maxColumns = MAX_FILES_GRID_COLUMNS,
        onSelectListView = onSelectListView,
        onSelectGridColumns = onSelectGridColumns,
        buttonTestTag = "action_toggle_view_mode",
        countTestTag = "archive_columns_per_row_count",
        gridContentDescription = "$gridColumnsPerRow items per row",
      )

      IconButton(
        onClick = onExtractAll,
        modifier = Modifier.testTag("action_extract_all"),
      ) {
        Icon(Icons.Default.Unarchive, contentDescription = "Extract All")
      }

      IconButton(
        onClick = onCloseArchive,
        modifier = Modifier.testTag("action_close_archive"),
      ) {
        Icon(Icons.Default.Close, contentDescription = "Close Archive")
      }
    },
  )
}

@Composable
private fun ArchiveActionPillRow(
  archiveName: String,
  isAtRoot: Boolean,
  supportsModify: Boolean,
  supportsPasswordEncryption: Boolean = false,
  isEncrypted: Boolean = false,
  isLocked: Boolean = false,
  viewMode: FileViewMode = FileViewMode.LIST,
  gridColumnsPerRow: Int = DEFAULT_FILES_GRID_COLUMNS,
  onGridColumnsChange: (Int) -> Unit = {},
  sortOrder: FileSortOrder = FileSortOrder.NAME_ASC,
  groupOption: FileGroupOption = FileGroupOption.TYPE,
  showSortMenu: Boolean = false,
  onOpenSortMenu: () -> Unit = {},
  onDismissSortMenu: () -> Unit = {},
  onSelectSortOrder: (FileSortOrder) -> Unit = {},
  onSelectGroupOption: (FileGroupOption) -> Unit = {},
  onNavigateRoot: () -> Unit,
  onExtractAll: () -> Unit,
  onAddFiles: () -> Unit,
  onPasswordActionClick: () -> Unit = {},
  onNewZip: () -> Unit,
  onShowArchiveInfo: () -> Unit,
) {
  ToolboxPillNavigationBar(
    barTestTag = "archive_pill_bar",
    floatingButtonsCount = 1,
    pills = {
      ToolboxPillNavigationItem(
        selected = isAtRoot,
        onClick = onNavigateRoot,
        leadingIcon = Icons.Default.FolderZip,
        label = archiveName,
        testTag = "chip_archive_root",
      )

      if (supportsPasswordEncryption) {
        ToolboxPillNavigationItem(
          selected = isEncrypted && !isLocked,
          onClick = onPasswordActionClick,
          leadingIcon = if (isEncrypted && !isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
          label = when {
            isEncrypted && isLocked -> "Unlock"
            isEncrypted -> "Password"
            else -> "Encrypt"
          },
          testTag = when {
            isEncrypted && isLocked -> "chip_unlock_archive"
            isEncrypted -> "chip_manage_password"
            else -> "chip_encrypt_archive"
          },
        )
      }

      ToolboxPillNavigationItem(
        selected = false,
        onClick = onExtractAll,
        leadingIcon = Icons.Default.Unarchive,
        label = "Extract All",
        testTag = "chip_extract_all",
      )

      if (supportsModify) {
        ToolboxPillNavigationItem(
          selected = false,
          onClick = onAddFiles,
          leadingIcon = Icons.Default.Add,
          label = "Add Files",
          testTag = "chip_add_to_archive",
        )
      }

      ToolboxPillNavigationItem(
        selected = false,
        onClick = onNewZip,
        leadingIcon = Icons.Default.CreateNewFolder,
        label = "New Zip",
        testTag = "chip_new_zip",
      )

      ToolboxPillNavigationItem(
        selected = false,
        onClick = onShowArchiveInfo,
        leadingIcon = Icons.Default.Info,
        label = "Info",
        testTag = "chip_archive_info",
      )
    },
    floatingControls = {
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
            .testTag("action_sort_menu"),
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
            .testTag("sort_and_group_menu"),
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
              FileGroupOption.entries.forEach { option ->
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
                  modifier = Modifier.testTag("group_option_${option.name.lowercase()}"),
                )
              }
            }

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
              FileSortOrder.entries.forEach { order ->
                DropdownMenuItem(
                  text = {
                    Text(
                      text = order.displayName,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                      color = if (order == sortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                  },
                  trailingIcon = if (order == sortOrder) {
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
                  onClick = { onSelectSortOrder(order) },
                  modifier = Modifier.testTag("sort_order_${order.name.lowercase()}"),
                )
              }
            }
          }
        }
      }
    },
  )
}

@Composable
private fun ArchiveOperationBanner(
  result: ArchiveOperationResult,
  onDismiss: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 4.dp)
      .testTag("archive_operation_banner"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (result.success) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
      } else {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.Info,
        contentDescription = null,
        tint = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = result.message,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.size(28.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Dismiss",
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun ArchiveBreadcrumbBar(
  archiveFileName: String,
  currentVirtualDir: String,
  directorySummary: Pair<Long, Int>,
  onNavigateToVirtualDir: (String) -> Unit,
) {
  val breadcrumbs = remember(archiveFileName, currentVirtualDir) {
    ArchiveEngine.getBreadcrumbAncestors(archiveFileName, currentVirtualDir)
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      breadcrumbs.takeLast(4).forEachIndexed { idx, (label, path) ->
        if (idx > 0) {
          Text(
            text = " / ",
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            fontSize = 12.sp,
          )
        }
        val isCurrent = path == ArchiveEngine.normalizeArchivePath(currentVirtualDir)
        Text(
          text = label,
          color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
          fontSize = 12.sp,
          modifier = Modifier
            .clickable { onNavigateToVirtualDir(path) }
            .testTag("archive_breadcrumb_${if (path.isEmpty()) "root" else label}"),
        )
      }
    }

    val (totalBytes, itemCount) = directorySummary
    Text(
      text = "$itemCount items • ${FileManagerEngine.formatFileSize(totalBytes)}",
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
private fun ArchiveGroupHeader(
  title: String,
  count: Int,
  isCollapsed: Boolean = false,
  onToggleCollapse: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val rotationState by animateFloatAsState(
    targetValue = if (isCollapsed) -90f else 0f,
    label = "archive_group_expand_rotation",
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .testTag("archive_group_header_${title.lowercase(Locale.ROOT).replace(" ", "_")}"),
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
private fun ArchiveEntryListItem(
  item: ArchiveEntryItem,
  isArchiveLocked: Boolean = false,
  isSelectionMode: Boolean,
  isSelected: Boolean,
  supportsModify: Boolean,
  onToggleSelect: () -> Unit,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onPreviewText: () -> Unit,
  onPreviewImage: () -> Unit,
  onExtractEntry: () -> Unit,
  onOpenWith: () -> Unit,
  onShare: () -> Unit,
  onRename: () -> Unit,
  onDetails: () -> Unit,
  onDelete: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .combinedClickable(
        onClick = {
          if (isSelectionMode) {
            onToggleSelect()
          } else {
            onClick()
          }
        },
        onLongClick = onLongClick,
      )
      .testTag("archive_item_${item.name}"),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      },
    ),
    border = if (isSelected) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else null,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isSelectionMode) {
        Box(
          modifier = Modifier.size(40.dp),
          contentAlignment = Alignment.Center,
        ) {
          Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggleSelect() },
            colors = CheckboxDefaults.colors(
              checkedColor = MaterialTheme.colorScheme.primary,
            ),
          )
        }
      } else {
        ArchiveEntryIconBox(item = item, size = 40.dp)
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (item.isEncrypted) {
            Icon(
              imageVector = if (isArchiveLocked) Icons.Default.Lock else Icons.Default.LockOpen,
              contentDescription = if (isArchiveLocked) "Encrypted (locked)" else "Encrypted (unlocked)",
              tint = if (isArchiveLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val sizeDescription = if (item.isDirectory) {
            val count = "${item.childCount ?: 0} items"
            val size = FileManagerEngine.formatFileSize(item.sizeBytes)
            "$count • $size"
          } else {
            val uncomp = FileManagerEngine.formatFileSize(item.sizeBytes)
            if (item.compressionRatioPercent > 0) {
              "$uncomp (${item.compressionRatioPercent}% saved)"
            } else {
              uncomp
            }
          }
          Text(
            text = sizeDescription,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text("•", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
          Text(
            text = FileManagerEngine.formatTimestamp(item.lastModifiedMs),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (!isSelectionMode) {
        Box {
          IconButton(
            onClick = { showMenu = true },
            modifier = Modifier
              .size(36.dp)
              .testTag("archive_entry_options_${item.name}"),
          ) {
            Icon(Icons.Default.MoreVert, contentDescription = "Options")
          }

          ArchiveEntryActionMenu(
            item = item,
            expanded = showMenu,
            supportsModify = supportsModify,
            onDismiss = { showMenu = false },
            onPreviewText = {
              showMenu = false
              onPreviewText()
            },
            onPreviewImage = {
              showMenu = false
              onPreviewImage()
            },
            onExtractEntry = {
              showMenu = false
              onExtractEntry()
            },
            onOpenWith = {
              showMenu = false
              onOpenWith()
            },
            onShare = {
              showMenu = false
              onShare()
            },
            onRename = {
              showMenu = false
              onRename()
            },
            onDetails = {
              showMenu = false
              onDetails()
            },
            onDelete = {
              showMenu = false
              onDelete()
            },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArchiveEntryGridItem(
  item: ArchiveEntryItem,
  isArchiveLocked: Boolean = false,
  isCompact: Boolean = false,
  isSelectionMode: Boolean,
  isSelected: Boolean,
  supportsModify: Boolean,
  onToggleSelect: () -> Unit,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onPreviewText: () -> Unit,
  onPreviewImage: () -> Unit,
  onExtractEntry: () -> Unit,
  onOpenWith: () -> Unit,
  onShare: () -> Unit,
  onRename: () -> Unit,
  onDetails: () -> Unit,
  onDelete: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }
  val iconBoxSize = if (isCompact) 32.dp else 44.dp

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(0.92f)
      .combinedClickable(
        onClick = {
          if (isSelectionMode) {
            onToggleSelect()
          } else {
            onClick()
          }
        },
        onLongClick = onLongClick,
      )
      .testTag("archive_grid_item_${item.name}"),
    shape = RoundedCornerShape(if (isCompact) 10.dp else 14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
      },
    ),
    border = if (isSelected) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else null,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(if (isCompact) 4.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        if (isSelectionMode) {
          Box(
            modifier = Modifier.size(iconBoxSize),
            contentAlignment = Alignment.Center,
          ) {
            Checkbox(
              checked = isSelected,
              onCheckedChange = { onToggleSelect() },
              colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
              ),
            )
          }
        } else {
          ArchiveEntryIconBox(item = item, size = iconBoxSize)
        }

        Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 8.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = item.name,
            style = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (item.isEncrypted) {
            Icon(
              imageVector = if (isArchiveLocked) Icons.Default.Lock else Icons.Default.LockOpen,
              contentDescription = null,
              tint = if (isArchiveLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(12.dp),
            )
          }
        }

        if (!isCompact) {
          Text(
            text = if (item.isDirectory) {
              "${item.childCount ?: 0} items • ${FileManagerEngine.formatFileSize(item.sizeBytes)}"
            } else {
              FileManagerEngine.formatFileSize(item.sizeBytes)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }

      if (!isSelectionMode) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(2.dp),
        ) {
          IconButton(
            onClick = { showMenu = true },
            modifier = Modifier
              .size(28.dp)
              .testTag("archive_grid_options_${item.name}"),
          ) {
            Icon(Icons.Default.MoreVert, contentDescription = "Options", modifier = Modifier.size(16.dp))
          }

          ArchiveEntryActionMenu(
            item = item,
            expanded = showMenu,
            supportsModify = supportsModify,
            onDismiss = { showMenu = false },
            onPreviewText = {
              showMenu = false
              onPreviewText()
            },
            onPreviewImage = {
              showMenu = false
              onPreviewImage()
            },
            onExtractEntry = {
              showMenu = false
              onExtractEntry()
            },
            onOpenWith = {
              showMenu = false
              onOpenWith()
            },
            onShare = {
              showMenu = false
              onShare()
            },
            onRename = {
              showMenu = false
              onRename()
            },
            onDetails = {
              showMenu = false
              onDetails()
            },
            onDelete = {
              showMenu = false
              onDelete()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun ArchiveEntryIconBox(item: ArchiveEntryItem, size: Dp) {
  val (icon, bg, fg) = when {
    item.isDirectory -> Triple(
      Icons.Default.Folder,
      MaterialTheme.colorScheme.primaryContainer,
      MaterialTheme.colorScheme.primary,
    )
    ArchiveEngine.isImageEntry(item) -> Triple(
      Icons.Default.Image,
      MaterialTheme.colorScheme.tertiaryContainer,
      MaterialTheme.colorScheme.tertiary,
    )
    ArchiveEngine.isCodeEntry(item) -> Triple(
      Icons.Default.Code,
      MaterialTheme.colorScheme.secondaryContainer,
      MaterialTheme.colorScheme.secondary,
    )
    ArchiveEngine.isAudioEntry(item) -> Triple(
      Icons.Default.AudioFile,
      MaterialTheme.colorScheme.errorContainer,
      MaterialTheme.colorScheme.error,
    )
    ArchiveEngine.isVideoEntry(item) -> Triple(
      Icons.Default.VideoFile,
      MaterialTheme.colorScheme.errorContainer,
      MaterialTheme.colorScheme.error,
    )
    ArchiveEngine.isArchiveEntry(item) -> Triple(
      Icons.Default.FolderZip,
      MaterialTheme.colorScheme.surfaceContainerHighest,
      MaterialTheme.colorScheme.onSurface,
    )
    ArchiveEngine.isTextEntry(item) -> Triple(
      Icons.Default.Description,
      MaterialTheme.colorScheme.primaryContainer,
      MaterialTheme.colorScheme.primary,
    )
    else -> Triple(
      Icons.AutoMirrored.Filled.InsertDriveFile,
      MaterialTheme.colorScheme.surfaceVariant,
      MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }

  Box(
    modifier = Modifier
      .size(size)
      .background(bg, RoundedCornerShape(10.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = fg,
      modifier = Modifier.size(size * 0.58f),
    )
  }
}

@Composable
private fun ArchiveEntryActionMenu(
  item: ArchiveEntryItem,
  expanded: Boolean,
  supportsModify: Boolean,
  onDismiss: () -> Unit,
  onPreviewText: () -> Unit,
  onPreviewImage: () -> Unit,
  onExtractEntry: () -> Unit,
  onOpenWith: () -> Unit,
  onShare: () -> Unit,
  onRename: () -> Unit,
  onDetails: () -> Unit,
  onDelete: () -> Unit,
) {
  val crossToolActions = LocalArchiveEntryCrossToolActions.current
  val isDocumentViewerEntry = DocumentViewerEngine.isSupportedDocumentExtension(item.extension)

  DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismiss,
  ) {
    if (!item.isDirectory) {
      if (ArchiveEngine.isTextEntry(item)) {
        DropdownMenuItem(
          text = { Text("View text") },
          leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
          onClick = onPreviewText,
          modifier = Modifier.testTag("action_preview_text_entry"),
        )
        DropdownMenuItem(
          text = { Text("Add Note") },
          leadingIcon = { Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onSaveToNotes(item)
          },
          modifier = Modifier.testTag("action_save_entry_to_notes"),
        )
      } else if (ArchiveEngine.isImageEntry(item)) {
        DropdownMenuItem(
          text = { Text("Preview image") },
          leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
          onClick = onPreviewImage,
          modifier = Modifier.testTag("action_preview_image_entry"),
        )
        DropdownMenuItem(
          text = { Text("Gallery") },
          leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onOpenInGallery(item)
          },
          modifier = Modifier.testTag("action_open_entry_in_gallery"),
        )
        DropdownMenuItem(
          text = { Text("Edit in Image Editor") },
          leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onEditMedia(item)
          },
          modifier = Modifier.testTag("action_edit_image_entry"),
        )
        DropdownMenuItem(
          text = { Text("Inspect Color") },
          leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onInspectColor(item)
          },
          modifier = Modifier.testTag("action_inspect_color_entry"),
        )
      } else if (ArchiveEngine.isAudioEntry(item)) {
        DropdownMenuItem(
          text = { Text("Play in Music") },
          leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onPlayInMusic(item)
          },
          modifier = Modifier.testTag("action_play_entry_in_music"),
        )
        DropdownMenuItem(
          text = { Text("Edit in Audio Editor") },
          leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onEditMedia(item)
          },
          modifier = Modifier.testTag("action_edit_audio_entry"),
        )
      } else if (ArchiveEngine.isVideoEntry(item)) {
        DropdownMenuItem(
          text = { Text("Gallery") },
          leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onOpenInGallery(item)
          },
          modifier = Modifier.testTag("action_open_entry_in_gallery"),
        )
        DropdownMenuItem(
          text = { Text("Edit in Video Editor") },
          leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onEditMedia(item)
          },
          modifier = Modifier.testTag("action_edit_video_entry"),
        )
      }

      if (isDocumentViewerEntry) {
        DropdownMenuItem(
          text = { Text("Open in Document Viewer") },
          leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
          onClick = {
            onDismiss()
            crossToolActions.onOpenInPdfViewer(item)
          },
          modifier = Modifier.testTag("action_open_entry_pdf"),
        )
      }

      DropdownMenuItem(
        text = { Text("Convert") },
        leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
        onClick = {
          onDismiss()
          crossToolActions.onConvertEntry(item)
        },
        modifier = Modifier.testTag("action_convert_entry"),
      )

      DropdownMenuItem(
        text = { Text("Open Archive Folder in Files") },
        leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
        onClick = {
          onDismiss()
          crossToolActions.onOpenArchiveFolderInFiles()
        },
        modifier = Modifier.testTag("action_open_archive_in_files"),
      )

      DropdownMenuItem(
        text = { Text("Open with…") },
        leadingIcon = { Icon(Icons.Default.Apps, contentDescription = null) },
        onClick = onOpenWith,
        modifier = Modifier.testTag("action_open_entry_with"),
      )

      DropdownMenuItem(
        text = { Text("Share") },
        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
        onClick = onShare,
        modifier = Modifier.testTag("action_share_entry"),
      )
    }

    DropdownMenuItem(
      text = { Text("Extract…") },
      leadingIcon = { Icon(Icons.Default.Unarchive, contentDescription = null) },
      onClick = onExtractEntry,
      modifier = Modifier.testTag("action_extract_entry"),
    )

    if (supportsModify) {
      DropdownMenuItem(
        text = { Text("Rename") },
        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
        onClick = onRename,
        modifier = Modifier.testTag("action_rename_entry"),
      )
    }

    DropdownMenuItem(
      text = { Text("Info") },
      leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
      onClick = onDetails,
      modifier = Modifier.testTag("action_entry_info"),
    )

    if (supportsModify) {
      HorizontalDivider()
      DropdownMenuItem(
        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
        leadingIcon = {
          Icon(
            Icons.Default.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
          )
        },
        onClick = onDelete,
        modifier = Modifier.testTag("action_delete_entry"),
      )
    }
  }
}

@Composable
private fun EmptyArchiveEntriesView(
  isSearching: Boolean,
  searchQuery: String,
  supportsModify: Boolean,
  onAddFiles: () -> Unit,
  onCreateFolder: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .size(64.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (isSearching) Icons.Default.Search else Icons.Default.FolderZip,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(32.dp),
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
      text = if (isSearching) "No matching entries" else "Folder is empty",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )

    Spacer(modifier = Modifier.height(4.dp))

    Text(
      text = if (isSearching) {
        "No files or folders inside the archive matched \"$searchQuery\""
      } else {
        "Add files or create a folder inside this archive"
      },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (!isSearching && supportsModify) {
      Spacer(modifier = Modifier.height(16.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = onCreateFolder,
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("New Folder")
        }
        Button(
          onClick = onAddFiles,
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Files")
        }
      }
    }
  }
}

@Composable
private fun SpeedDialMiniFabRow(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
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

// ============================================================================
// DIALOGS (Extract, Create Zip, Add Files, Text/Image Preview, Info)
// ============================================================================

@Composable
private fun ExtractArchiveDialog(
  archiveInfo: ArchiveInfo,
  selectedPaths: Set<String>,
  initialDestinationDir: File,
  defaultSubfolderName: String,
  onDismiss: () -> Unit,
  onConfirmExtract: (destinationDir: File, preserveStructure: Boolean, overwriteExisting: Boolean) -> Unit,
) {
  val rootDir = remember { FileManagerEngine.getUserRootDirectory() }
  var selectedBaseDir by remember {
    mutableStateOf(
      if (initialDestinationDir.exists() && initialDestinationDir.isDirectory) {
        initialDestinationDir
      } else {
        rootDir
      }
    )
  }
  var extractIntoSubfolder by rememberSaveable { mutableStateOf(selectedPaths.isEmpty()) }
  var subfolderName by rememberSaveable { mutableStateOf(defaultSubfolderName) }
  var preserveStructure by rememberSaveable { mutableStateOf(true) }
  var overwriteExisting by rememberSaveable { mutableStateOf(true) }

  val quickFolders = remember(rootDir, initialDestinationDir) {
    buildList {
      add("Archive Folder" to initialDestinationDir)
      add("Download" to File(rootDir, "Download"))
      add("Documents" to File(rootDir, "Documents"))
      add("Storage" to rootDir)
    }.distinctBy { it.second.absolutePath }
  }

  val subfolderError = remember(extractIntoSubfolder, subfolderName, selectedBaseDir) {
    if (!extractIntoSubfolder) {
      null
    } else {
      ArchiveEngine.validateExtractSubfolderName(subfolderName, selectedBaseDir)
    }
  }

  val targetDirectory = remember(selectedBaseDir, extractIntoSubfolder, subfolderName, subfolderError) {
    if (extractIntoSubfolder && subfolderError == null && subfolderName.isNotBlank()) {
      File(selectedBaseDir, subfolderName.trim())
    } else {
      selectedBaseDir
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("extract_archive_dialog"),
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
            imageVector = Icons.Default.Unarchive,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (selectedPaths.isEmpty()) "Extract Archive" else "Extract ${selectedPaths.size} Selected",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = archiveInfo.file.name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
        Text(
          text = "Destination folder",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          for ((label, folder) in quickFolders) {
            FilterChip(
              selected = selectedBaseDir.absolutePath == folder.absolutePath,
              onClick = { selectedBaseDir = folder },
              label = { Text(label) },
              shape = RoundedCornerShape(20.dp),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { extractIntoSubfolder = !extractIntoSubfolder }
            .padding(vertical = 2.dp),
        ) {
          Checkbox(
            checked = extractIntoSubfolder,
            onCheckedChange = { extractIntoSubfolder = it },
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Create subfolder for extracted files",
            style = MaterialTheme.typography.bodyMedium,
          )
        }

        if (extractIntoSubfolder) {
          OutlinedTextField(
            value = subfolderName,
            onValueChange = { subfolderName = it },
            label = { Text("Subfolder name") },
            isError = subfolderError != null,
            supportingText = subfolderError?.let { err ->
              { Text(err, color = MaterialTheme.colorScheme.error) }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("extract_subfolder_input"),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { preserveStructure = !preserveStructure }
            .padding(vertical = 2.dp),
        ) {
          Checkbox(
            checked = preserveStructure,
            onCheckedChange = { preserveStructure = it },
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Preserve folder hierarchy",
            style = MaterialTheme.typography.bodyMedium,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { overwriteExisting = !overwriteExisting }
            .padding(vertical = 2.dp),
        ) {
          Checkbox(
            checked = overwriteExisting,
            onCheckedChange = { overwriteExisting = it },
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Overwrite existing files",
            style = MaterialTheme.typography.bodyMedium,
          )
        }

        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "Extracts to:",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = targetDirectory.absolutePath,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (subfolderError == null) {
            onConfirmExtract(targetDirectory, preserveStructure, overwriteExisting)
          }
        },
        enabled = subfolderError == null,
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_extract_button"),
      ) {
        Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Extract")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreateZipArchiveFullScreenView(
  initialDirectory: File,
  initialSelectedFiles: List<File> = emptyList(),
  onDismiss: () -> Unit,
  onCreateArchive: (
    sourceFiles: List<File>,
    outputFile: File,
    format: ArchiveFormat,
    compressionLevel: ArchiveCompressionLevel,
    password: String?,
    encryptionMethod: ArchiveEncryptionMethod,
  ) -> Unit,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  val rootDir = remember { FileManagerEngine.getUserRootDirectory() }
  val outputDir = remember(initialDirectory) {
    if (initialDirectory.exists() && initialDirectory.isDirectory) {
      initialDirectory
    } else {
      rootDir
    }
  }
  var selectedFiles by remember {
    mutableStateOf(initialSelectedFiles.filter { it.exists() }.distinctBy { it.absolutePath })
  }
  var selectedFormat by rememberSaveable { mutableStateOf(ArchiveFormat.ZIP) }
  var compressionLevel by rememberSaveable { mutableStateOf(ArchiveCompressionLevel.BALANCED) }

  // Password protection state
  var encryptWithPassword by rememberSaveable { mutableStateOf(false) }
  var encryptionMethod by rememberSaveable { mutableStateOf(ArchiveEncryptionMethod.AES_256) }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var confirmPasswordInput by rememberSaveable { mutableStateOf("") }
  var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
  val passwordFocusRequester = remember { FocusRequester() }
  val confirmFocusRequester = remember { FocusRequester() }

  LaunchedEffect(encryptWithPassword) {
    if (encryptWithPassword) {
      runCatching { passwordFocusRequester.requestFocus() }
    }
  }

  val passwordMismatchError = remember(encryptWithPassword, passwordInput, confirmPasswordInput) {
    if (encryptWithPassword && confirmPasswordInput.isNotEmpty() && passwordInput != confirmPasswordInput) {
      "Passwords do not match"
    } else {
      null
    }
  }
  val isPasswordConfigValid = !encryptWithPassword ||
    (passwordInput.isNotEmpty() && passwordInput == confirmPasswordInput)

  val defaultStem = remember(initialSelectedFiles) {
    if (initialSelectedFiles.size == 1) {
      val single = initialSelectedFiles.first()
      if (single.isDirectory) {
        single.name.ifEmpty { "archive" }
      } else {
        FileConverterEngine.extractFileStem(single.name)
      }
    } else {
      "archive_${System.currentTimeMillis() / 1000L % 10000}"
    }
  }
  var archiveNameInput by rememberSaveable { mutableStateOf(defaultStem) }

  val pickFilesForZipLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments(),
  ) { uris: List<Uri> ->
    if (uris.isNotEmpty()) {
      coroutineScope.launch {
        val imported = withContext(Dispatchers.IO) {
          uris.mapNotNull { uri -> copyUriToTempSourceFile(context, uri) }
        }
        if (imported.isNotEmpty()) {
          selectedFiles = (selectedFiles + imported).distinctBy { it.absolutePath }
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
          Toast.makeText(context, "Could not load selected files", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  val writableFormats = remember {
    listOf(ArchiveFormat.ZIP, ArchiveFormat.TAR, ArchiveFormat.TAR_GZ)
  }

  val sanitizedStem = archiveNameInput.trim()
    .removeSuffix(".${selectedFormat.extension}")
    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
    .ifEmpty { "archive" }
  val outputFile = File(outputDir, "$sanitizedStem.${selectedFormat.extension}")

  BackHandler(onBack = onDismiss)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .imePadding()
      .testTag("create_zip_dialog"),
  ) {
    ToolboxTopBar(
      title = "Create Archive",
      subtext = buildString {
        append("${selectedFiles.size} ${if (selectedFiles.size == 1) "item" else "items"} selected")
        if (encryptWithPassword && selectedFormat.supportsPasswordEncryption) {
          append(" • ${encryptionMethod.shortLabel} encrypted")
        }
      },
      icon = if (encryptWithPassword) Icons.Default.Lock else Icons.Default.FolderZip,
      onNavigateBack = onDismiss,
      backContentDescription = "Close create archive",
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 1. Archive filename input
      item(key = "zip_name_field") {
        OutlinedTextField(
          value = archiveNameInput,
          onValueChange = { archiveNameInput = it },
          label = { Text("Archive name (.${selectedFormat.extension})") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.FolderZip,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          trailingIcon = if (archiveNameInput.isNotEmpty()) {
            {
              IconButton(
                onClick = { archiveNameInput = "" },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Clear,
                  contentDescription = "Clear archive name",
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          } else {
            null
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("zip_name_input"),
        )
      }

      // 2. Format & Compression Chips
      item(key = "zip_format_and_compression") {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (fmt in writableFormats) {
              FilterChip(
                selected = selectedFormat == fmt,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedFormat = fmt
                  if (!fmt.supportsPasswordEncryption && encryptWithPassword) {
                    encryptWithPassword = false
                  }
                },
                label = { Text(fmt.displayName) },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("zip_format_chip_${fmt.name}"),
              )
            }
          }

          if (selectedFormat == ArchiveFormat.ZIP) {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              for (level in ArchiveCompressionLevel.entries) {
                FilterChip(
                  selected = compressionLevel == level,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    compressionLevel = level
                  },
                  label = { Text(level.shortLabel, fontSize = 12.sp) },
                  shape = RoundedCornerShape(20.dp),
                )
              }
            }
          }
        }
      }

      // 2b. Password Encryption Toggle & Fields
      item(key = "zip_password_card") {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (encryptWithPassword) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val next = !encryptWithPassword
                  encryptWithPassword = next
                  if (next && !selectedFormat.supportsPasswordEncryption) {
                    selectedFormat = ArchiveFormat.ZIP
                  }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("zip_encrypt_toggle"),
            ) {
              Icon(
                imageVector = if (encryptWithPassword) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                tint = if (encryptWithPassword) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Encrypt with password",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (selectedFormat.supportsPasswordEncryption) {
                    "AES-256 or ZipCrypto password protection"
                  } else {
                    "Switches format to .zip for password protection"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Checkbox(
                checked = encryptWithPassword,
                onCheckedChange = { checked ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  encryptWithPassword = checked
                  if (checked && !selectedFormat.supportsPasswordEncryption) {
                    selectedFormat = ArchiveFormat.ZIP
                  }
                },
              )
            }

            AnimatedVisibility(
              visible = encryptWithPassword && selectedFormat.supportsPasswordEncryption,
              enter = expandVertically() + fadeIn(),
              exit = shrinkVertically() + fadeOut(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  for (method in ArchiveEncryptionMethod.creatableMethods) {
                    FilterChip(
                      selected = encryptionMethod == method,
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        encryptionMethod = method
                      },
                      label = { Text(method.displayName, fontSize = 12.sp) },
                      shape = RoundedCornerShape(20.dp),
                      modifier = Modifier.testTag("zip_encryption_chip_${method.name}"),
                    )
                  }
                }

                OutlinedTextField(
                  value = passwordInput,
                  onValueChange = { passwordInput = it },
                  label = { Text("Password") },
                  leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                  },
                  trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      if (passwordInput.isNotEmpty()) {
                        IconButton(
                          onClick = {
                            passwordInput = ""
                            confirmPasswordInput = ""
                          },
                          modifier = Modifier.size(32.dp),
                        ) {
                          Icon(Icons.Default.Clear, contentDescription = "Clear password", modifier = Modifier.size(16.dp))
                        }
                      }
                      IconButton(
                        onClick = { isPasswordVisible = !isPasswordVisible },
                        modifier = Modifier.size(32.dp),
                      ) {
                        Icon(
                          imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                          contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  },
                  visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                  ),
                  keyboardActions = KeyboardActions(
                    onNext = { runCatching { confirmFocusRequester.requestFocus() } },
                  ),
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester)
                    .testTag("zip_password_input"),
                )

                OutlinedTextField(
                  value = confirmPasswordInput,
                  onValueChange = { confirmPasswordInput = it },
                  label = { Text("Confirm password") },
                  leadingIcon = {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                  },
                  visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                  ),
                  isError = passwordMismatchError != null,
                  supportingText = passwordMismatchError?.let { err ->
                    { Text(err, color = MaterialTheme.colorScheme.error) }
                  },
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(confirmFocusRequester)
                    .testTag("zip_confirm_password_input"),
                )
              }
            }
          }
        }
      }

      item(key = "zip_files_divider") {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      }

      // 3. System File Picker header & selected files list
      item(key = "zip_files_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Files to include",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          TextButton(
            onClick = { pickFilesForZipLauncher.launch(arrayOf("*/*")) },
            shape = CircleShape,
            modifier = Modifier.testTag("zip_pick_files_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Pick Files", fontSize = 12.sp)
          }
        }
      }

      if (selectedFiles.isEmpty()) {
        item(key = "zip_files_empty") {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(96.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { pickFilesForZipLauncher.launch(arrayOf("*/*")) },
          ) {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Tap to pick files",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(
          items = selectedFiles,
          key = { it.absolutePath },
        ) { item ->
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .testTag("zip_pick_item_${item.name}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                contentDescription = null,
                tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (item.isDirectory) "Folder" else FileManagerEngine.formatFileSize(item.length()),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedFiles = selectedFiles.filterNot { it.absolutePath == item.absolutePath }
                },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Remove ${item.name}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = Icons.Default.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "${outputDir.name.ifEmpty { outputDir.absolutePath }}/${outputFile.name}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = onDismiss,
            shape = CircleShape,
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              onCreateArchive(
                selectedFiles,
                outputFile,
                selectedFormat,
                compressionLevel,
                if (encryptWithPassword && selectedFormat.supportsPasswordEncryption) passwordInput else null,
                if (encryptWithPassword && selectedFormat.supportsPasswordEncryption) encryptionMethod else ArchiveEncryptionMethod.NONE,
              )
            },
            enabled = selectedFiles.isNotEmpty() && sanitizedStem.isNotEmpty() && isPasswordConfigValid,
            shape = CircleShape,
            modifier = Modifier.testTag("confirm_create_zip_button"),
          ) {
            Icon(
              imageVector = if (encryptWithPassword) Icons.Default.Lock else Icons.Default.FolderZip,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (encryptWithPassword) {
                "Encrypt & Zip (${selectedFiles.size})"
              } else {
                "Zip (${selectedFiles.size})"
              }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UnlockArchivePasswordDialog(
  archiveInfo: ArchiveInfo,
  onDismiss: () -> Unit,
  onUnlocked: (String) -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  val focusRequester = remember { FocusRequester() }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
  var isVerifying by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  fun submitPassword() {
    if (passwordInput.isEmpty() || isVerifying) return
    isVerifying = true
    errorMessage = null
    val candidate = passwordInput
    coroutineScope.launch {
      val checkResult = withContext(Dispatchers.IO) {
        ArchiveEngine.verifyArchivePassword(archiveInfo.file, candidate)
      }
      isVerifying = false
      checkResult.fold(
        onSuccess = { valid ->
          if (valid) {
            onUnlocked(candidate)
          } else {
            errorMessage = "Incorrect password — please try again"
          }
        },
        onFailure = { err ->
          errorMessage = err.message ?: "Could not verify archive password"
        },
      )
    }
  }

  AlertDialog(
    onDismissRequest = { if (!isVerifying) onDismiss() },
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("unlock_archive_password_dialog"),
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
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Password Required",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Enter password to unlock & extract entries",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
              imageVector = Icons.Default.FolderZip,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = archiveInfo.file.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${archiveInfo.encryptionMethod.displayName} • ${archiveInfo.totalFileCount} ${if (archiveInfo.totalFileCount == 1) "file" else "files"} • ${FileManagerEngine.formatFileSize(archiveInfo.archiveFileSizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        OutlinedTextField(
          value = passwordInput,
          onValueChange = {
            passwordInput = it
            if (errorMessage != null) errorMessage = null
          },
          label = { Text("Archive password") },
          leadingIcon = {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (passwordInput.isNotEmpty()) {
                IconButton(
                  onClick = {
                    passwordInput = ""
                    errorMessage = null
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
              }
              IconButton(
                onClick = { isPasswordVisible = !isPasswordVisible },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = { submitPassword() },
          ),
          isError = errorMessage != null,
          supportingText = errorMessage?.let { err ->
            { Text(err, color = MaterialTheme.colorScheme.error) }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("unlock_archive_password_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { submitPassword() },
        enabled = passwordInput.isNotEmpty() && !isVerifying,
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_unlock_archive_button"),
      ) {
        if (isVerifying) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text("Unlock")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isVerifying,
        shape = CircleShape,
      ) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun ManageArchivePasswordDialog(
  archiveInfo: ArchiveInfo,
  currentUnlockedPassword: String?,
  onDismiss: () -> Unit,
  onApplyPasswordChange: (
    currentPassword: String?,
    newPassword: String?,
    encryptionMethod: ArchiveEncryptionMethod,
  ) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val focusRequester = remember { FocusRequester() }
  var selectedMethod by rememberSaveable {
    mutableStateOf(
      if (archiveInfo.encryptionMethod in ArchiveEncryptionMethod.creatableMethods) {
        archiveInfo.encryptionMethod
      } else {
        ArchiveEncryptionMethod.AES_256
      }
    )
  }
  var newPassword by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var isPasswordVisible by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  val mismatchError = remember(newPassword, confirmPassword) {
    if (confirmPassword.isNotEmpty() && newPassword != confirmPassword) {
      "Passwords do not match"
    } else {
      null
    }
  }
  val canSaveNewPassword = newPassword.isNotEmpty() && newPassword == confirmPassword

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("manage_archive_password_dialog"),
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
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (archiveInfo.isEncrypted) "Password Protection" else "Encrypt Archive",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (archiveInfo.isEncrypted) {
              "Update password or remove encryption"
            } else {
              "Protect this .zip archive with a password"
            },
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
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (archiveInfo.isEncrypted) Icons.Default.Lock else Icons.Default.FolderZip,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = archiveInfo.file.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (archiveInfo.isEncrypted) {
                  "Protected • ${archiveInfo.encryptionMethod.displayName}"
                } else {
                  "Unencrypted • ${archiveInfo.totalFileCount} ${if (archiveInfo.totalFileCount == 1) "file" else "files"}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          for (method in ArchiveEncryptionMethod.creatableMethods) {
            FilterChip(
              selected = selectedMethod == method,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedMethod = method
              },
              label = { Text(method.displayName, fontSize = 12.sp) },
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier.testTag("manage_encryption_chip_${method.name}"),
            )
          }
        }

        OutlinedTextField(
          value = newPassword,
          onValueChange = { newPassword = it },
          label = { Text(if (archiveInfo.isEncrypted) "New password" else "Password") },
          leadingIcon = {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (newPassword.isNotEmpty()) {
                IconButton(
                  onClick = {
                    newPassword = ""
                    confirmPassword = ""
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
              }
              IconButton(
                onClick = { isPasswordVisible = !isPasswordVisible },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Next,
          ),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("manage_archive_password_input"),
        )

        OutlinedTextField(
          value = confirmPassword,
          onValueChange = { confirmPassword = it },
          label = { Text("Confirm password") },
          leadingIcon = {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
          ),
          isError = mismatchError != null,
          supportingText = mismatchError?.let { err ->
            { Text(err, color = MaterialTheme.colorScheme.error) }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("manage_archive_confirm_password_input"),
        )

        if (archiveInfo.isEncrypted) {
          OutlinedButton(
            onClick = {
              onApplyPasswordChange(currentUnlockedPassword, null, ArchiveEncryptionMethod.NONE)
            },
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("remove_archive_password_button"),
          ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Remove Password Protection")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onApplyPasswordChange(currentUnlockedPassword, newPassword, selectedMethod)
        },
        enabled = canSaveNewPassword,
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_manage_password_button"),
      ) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (archiveInfo.isEncrypted) "Update Password" else "Encrypt")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun CreateArchiveFolderDialog(
  onDismiss: () -> Unit,
  onCreate: (String) -> Unit,
) {
  var folderName by remember { mutableStateOf("") }
  val error = remember(folderName) {
    if (folderName.isEmpty()) null else FileManagerEngine.validateFileName(folderName)
  }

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
            imageVector = Icons.Default.CreateNewFolder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "New Folder in Archive",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    },
    text = {
      OutlinedTextField(
        value = folderName,
        onValueChange = { folderName = it },
        label = { Text("Folder name") },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("archive_new_folder_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onCreate(folderName.trim()) },
        enabled = folderName.isNotBlank() && error == null,
        shape = CircleShape,
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun RenameArchiveEntryDialog(
  item: ArchiveEntryItem,
  onDismiss: () -> Unit,
  onRename: (String) -> Unit,
) {
  var nameInput by remember(item.name) { mutableStateOf(item.name) }
  val error = remember(nameInput) {
    if (nameInput.isEmpty()) null else FileManagerEngine.validateFileName(nameInput)
  }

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
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Rename Entry",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = item.name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
    text = {
      OutlinedTextField(
        value = nameInput,
        onValueChange = { nameInput = it },
        label = { Text("New name") },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("archive_rename_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onRename(nameInput.trim()) },
        enabled = nameInput.isNotBlank() && error == null,
        shape = CircleShape,
      ) {
        Text("Rename")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun DeleteArchiveEntriesDialog(
  itemNames: List<String>,
  onDismiss: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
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
            text = if (itemNames.size == 1) "Delete Entry?" else "Delete ${itemNames.size} Entries?",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    },
    text = {
      Text(
        text = if (itemNames.size == 1) {
          "Remove \"${itemNames.first()}\" from this archive?"
        } else {
          "Remove ${itemNames.size} selected items from this archive?"
        },
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmDelete,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
        ),
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_delete_archive_entry"),
      ) {
        Text("Delete")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
private fun ArchiveEntryDetailsDialog(
  item: ArchiveEntryItem,
  archiveFile: File,
  onDismiss: () -> Unit,
  onExtract: () -> Unit,
  onPreviewText: (() -> Unit)? = null,
  onPreviewImage: (() -> Unit)? = null,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("archive_entry_details_dialog"),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        ArchiveEntryIconBox(item = item, size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (item.isDirectory) "Archive Folder" else item.mimeType,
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ArchiveDetailRow("Path in archive", item.archivePath)
        ArchiveDetailRow("Archive file", archiveFile.name)
        if (item.isDirectory) {
          ArchiveDetailRow("Direct items", "${item.childCount ?: 0}")
        }
        ArchiveDetailRow(
          "Uncompressed size",
          "${FileManagerEngine.formatFileSize(item.sizeBytes)} (${item.sizeBytes} B)",
        )
        ArchiveDetailRow(
          "Compressed size",
          "${FileManagerEngine.formatFileSize(item.compressedSizeBytes)} (${item.compressedSizeBytes} B)",
        )
        if (!item.isDirectory) {
          ArchiveDetailRow(
            "Encryption",
            if (item.isEncrypted) "Password Protected (${item.encryptionMethod.displayName})" else "None",
          )
          ArchiveDetailRow("Space saved", "${item.compressionRatioPercent}%")
          if (item.crc32 != 0L) {
            ArchiveDetailRow("CRC-32", item.crc32.toString(16).uppercase(Locale.ROOT).padStart(8, '0'))
          }
        }
        ArchiveDetailRow("Modified", FileManagerEngine.formatTimestamp(item.lastModifiedMs))

        if (onPreviewText != null || onPreviewImage != null) {
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedButton(
            onClick = { onPreviewText?.invoke() ?: onPreviewImage?.invoke() },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = if (onPreviewText != null) Icons.Default.Description else Icons.Default.Image,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (onPreviewText != null) "View Text Content" else "Preview Image")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onExtract,
        shape = CircleShape,
      ) {
        Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Extract…")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun ArchiveBulkInfoDialog(
  items: List<ArchiveEntryItem>,
  onDismiss: () -> Unit,
) {
  val info = remember(items) { ArchiveEngine.getBulkEntryInfo(items) }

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
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Selection Info (${info.totalItems} items)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${info.fileCount} files • ${info.folderCount} folders",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ArchiveDetailRow("Files", "${info.fileCount}")
        ArchiveDetailRow("Folders", "${info.folderCount}")
        ArchiveDetailRow("Uncompressed size", info.formattedUncompressedSize)
        ArchiveDetailRow("Compressed size", info.formattedCompressedSize)
      }
    },
    confirmButton = {
      Button(onClick = onDismiss, shape = CircleShape) {
        Text("Done")
      }
    },
  )
}

@Composable
private fun ArchiveContainerInfoDialog(
  archiveInfo: ArchiveInfo,
  isLocked: Boolean = false,
  onDismiss: () -> Unit,
  onManagePassword: (() -> Unit)? = null,
  onShareArchive: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (archiveInfo.isEncrypted) Icons.Default.Lock else Icons.Default.FolderZip,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = archiveInfo.file.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = buildString {
              append("${archiveInfo.format.displayName} Archive")
              if (archiveInfo.isEncrypted) {
                append(" • ${archiveInfo.encryptionMethod.shortLabel}")
              }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ArchiveDetailRow("Location", archiveInfo.file.absolutePath)
        ArchiveDetailRow("Format", "${archiveInfo.format.displayName} (.${archiveInfo.format.extension})")
        ArchiveDetailRow(
          "Encryption",
          if (archiveInfo.isEncrypted) {
            "Password Protected (${archiveInfo.encryptionMethod.displayName}) • ${if (isLocked) "Locked" else "Unlocked"}"
          } else {
            "None (Unencrypted)"
          },
        )
        ArchiveDetailRow("Total files", "${archiveInfo.totalFileCount}")
        ArchiveDetailRow("Total folders", "${archiveInfo.totalFolderCount}")
        ArchiveDetailRow(
          "Archive file size",
          FileManagerEngine.formatFileSize(archiveInfo.archiveFileSizeBytes),
        )
        ArchiveDetailRow(
          "Uncompressed size",
          FileManagerEngine.formatFileSize(archiveInfo.totalUncompressedBytes),
        )
        ArchiveDetailRow("Overall compression", "${archiveInfo.overallCompressionPercent}% saved")

        if (onManagePassword != null) {
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedButton(
            onClick = onManagePassword,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = if (archiveInfo.isEncrypted && isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              when {
                archiveInfo.isEncrypted && isLocked -> "Unlock Archive"
                archiveInfo.isEncrypted -> "Change or Remove Password"
                else -> "Encrypt with Password"
              }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onShareArchive, shape = CircleShape) {
        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Share")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun ArchiveDetailRow(label: String, value: String) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        RoundedCornerShape(10.dp),
      )
      .padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun ArchiveTextPreviewFullScreenView(
  archiveFile: File,
  entry: ArchiveEntryItem,
  password: String? = null,
  onDismiss: () -> Unit,
  onExtract: () -> Unit,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  var loadedTextContent by remember(archiveFile.absolutePath, entry.archivePath, password) {
    mutableStateOf<String?>(null)
  }
  var isSearchActive by rememberSaveable(archiveFile.absolutePath, entry.archivePath) {
    mutableStateOf(false)
  }
  var searchQuery by rememberSaveable(archiveFile.absolutePath, entry.archivePath) {
    mutableStateOf("")
  }

  LaunchedEffect(archiveFile.absolutePath, entry.archivePath, password) {
    loadedTextContent = withContext(Dispatchers.IO) {
      ArchiveEngine.readEntryText(archiveFile, entry.archivePath, password = password) ?: ""
    }
  }
  val textContent = loadedTextContent.orEmpty()

  val lineCount = remember(textContent) {
    if (textContent.isEmpty()) 0 else textContent.count { it == '\n' } + 1
  }
  val charCount = textContent.length

  val highlightBackground = MaterialTheme.colorScheme.tertiaryContainer
  val highlightForeground = MaterialTheme.colorScheme.onTertiaryContainer
  val (highlightedText, matchCount) = remember(
    textContent,
    searchQuery,
    highlightBackground,
    highlightForeground,
  ) {
    val needle = searchQuery.trim()
    if (needle.isEmpty() || textContent.isEmpty()) {
      buildAnnotatedString { append(textContent) } to 0
    } else {
      var count = 0
      val annotated = buildAnnotatedString {
        var cursor = 0
        while (cursor < textContent.length) {
          val foundIdx = textContent.indexOf(needle, startIndex = cursor, ignoreCase = true)
          if (foundIdx < 0) {
            append(textContent.substring(cursor))
            break
          }
          if (foundIdx > cursor) {
            append(textContent.substring(cursor, foundIdx))
          }
          val endIdx = foundIdx + needle.length
          if (count < 2000) {
            withStyle(
              SpanStyle(
                background = highlightBackground,
                color = highlightForeground,
                fontWeight = FontWeight.Bold,
              )
            ) {
              append(textContent.substring(foundIdx, endIdx))
            }
          } else {
            append(textContent.substring(foundIdx, endIdx))
          }
          count++
          cursor = endIdx
        }
      }
      annotated to count
    }
  }

  BackHandler {
    if (isSearchActive) {
      isSearchActive = false
      searchQuery = ""
    } else {
      onDismiss()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .imePadding()
      .testTag("archive_text_preview_screen"),
  ) {
    ToolboxTopBar(
      title = entry.name,
      subtext = "${entry.archivePath} • ${FileManagerEngine.formatFileSize(entry.sizeBytes)}",
      icon = Icons.Default.Description,
      onNavigateBack = onDismiss,
      backContentDescription = "Close text preview",
      actions = {
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(entry.name, textContent))
            Toast.makeText(context, "Copied text to clipboard", Toast.LENGTH_SHORT).show()
          },
          enabled = loadedTextContent != null,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy text",
            tint = if (loadedTextContent != null) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onExtract,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Unarchive,
            contentDescription = "Extract file",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      },
      searchState = ToolboxTopBarSearchState(
        isActive = isSearchActive,
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onOpenSearch = { isSearchActive = true },
        onCloseSearch = {
          isSearchActive = false
          searchQuery = ""
        },
        placeholder = "Find in file...",
      ),
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    if (loadedTextContent == null) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
    } else if (textContent.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Empty file",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      ) {
        SelectionContainer(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = highlightedText,
            style = MaterialTheme.typography.bodyMedium.copy(
              fontFamily = FontFamily.Monospace,
            ),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = buildString {
              append("$lineCount ${if (lineCount == 1) "line" else "lines"}")
              append(" • ")
              append("$charCount ${if (charCount == 1) "char" else "chars"}")
              if (searchQuery.trim().isNotEmpty()) {
                append(" • ")
                append("$matchCount ${if (matchCount == 1) "match" else "matches"}")
              }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Button(
          onClick = onExtract,
          shape = CircleShape,
        ) {
          Icon(
            imageVector = Icons.Default.Unarchive,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Extract")
        }
      }
    }
  }
}

@Composable
private fun ArchiveImagePreviewFullScreenView(
  archiveFile: File,
  entry: ArchiveEntryItem,
  password: String? = null,
  onDismiss: () -> Unit,
  onExtract: () -> Unit,
  onShare: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  var loadedBitmap by remember(archiveFile.absolutePath, entry.archivePath, password) {
    mutableStateOf<android.graphics.Bitmap?>(null)
  }
  var isLoadingPreview by remember(archiveFile.absolutePath, entry.archivePath, password) {
    mutableStateOf(true)
  }
  var zoomScale by remember(archiveFile.absolutePath, entry.archivePath) {
    mutableFloatStateOf(1f)
  }
  var panOffset by remember(archiveFile.absolutePath, entry.archivePath) {
    mutableStateOf(Offset.Zero)
  }
  var viewportSize by remember { mutableStateOf(IntSize.Zero) }

  LaunchedEffect(archiveFile.absolutePath, entry.archivePath, password) {
    isLoadingPreview = true
    loadedBitmap = withContext(Dispatchers.IO) {
      try {
        val bytes = ArchiveEngine.readEntryBytes(archiveFile, entry.archivePath, password = password)
        if (bytes != null && bytes.isNotEmpty()) {
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } else {
          null
        }
      } catch (_: Exception) {
        null
      }
    }
    isLoadingPreview = false
  }
  val bitmap = loadedBitmap

  val dimensionsAndSizeSubtext = buildString {
    if (bitmap != null) {
      append("${bitmap.width} × ${bitmap.height} px • ")
    }
    append(FileManagerEngine.formatFileSize(entry.sizeBytes))
  }

  BackHandler(onBack = onDismiss)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("archive_image_preview_screen"),
  ) {
    ToolboxTopBar(
      title = entry.name,
      subtext = dimensionsAndSizeSubtext,
      icon = Icons.Default.Image,
      onNavigateBack = onDismiss,
      backContentDescription = "Close image preview",
      actions = {
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onShare()
          },
          enabled = bitmap != null,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Share,
            contentDescription = "Share image",
            tint = if (bitmap != null) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onExtract,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Unarchive,
            contentDescription = "Extract image",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .clipToBounds()
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
        .onSizeChanged { viewportSize = it }
        .pointerInput(archiveFile.absolutePath, entry.archivePath, bitmap != null) {
          if (bitmap == null) return@pointerInput
          detectTapGestures(
            onDoubleTap = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              if (zoomScale > 1.05f) {
                zoomScale = 1f
                panOffset = Offset.Zero
              } else {
                zoomScale = 2.5f
                panOffset = Offset.Zero
              }
            },
          )
        }
        .pointerInput(archiveFile.absolutePath, entry.archivePath, bitmap != null) {
          if (bitmap == null) return@pointerInput
          detectTransformGestures { _, pan, zoom, _ ->
            val nextScale = (zoomScale * zoom).coerceIn(1f, 5f)
            zoomScale = nextScale
            if (nextScale <= 1.01f) {
              zoomScale = 1f
              panOffset = Offset.Zero
            } else {
              val maxPanX = (viewportSize.width * (nextScale - 1f)) / 2f
              val maxPanY = (viewportSize.height * (nextScale - 1f)) / 2f
              panOffset = Offset(
                x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY),
              )
            }
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      if (isLoadingPreview) {
        CircularProgressIndicator()
      } else if (bitmap != null) {
        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
        Image(
          bitmap = imageBitmap,
          contentDescription = entry.name,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .graphicsLayer {
              scaleX = zoomScale
              scaleY = zoomScale
              translationX = panOffset.x
              translationY = panOffset.y
            },
        )
      } else {
        Text(
          text = "Unable to decode image from archive",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      if (zoomScale > 1.02f) {
        OutlinedButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            zoomScale = 1f
            panOffset = Offset.Zero
          },
          shape = CircleShape,
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.ZoomInMap,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "${(zoomScale * 100).toInt()}% • Reset",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (bitmap != null) {
              "${bitmap.width} × ${bitmap.height} px"
            } else {
              entry.extension.uppercase(Locale.getDefault()).ifEmpty { "Image" }
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${entry.archivePath} • ${FileManagerEngine.formatFileSize(entry.sizeBytes)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Button(
          onClick = onExtract,
          shape = CircleShape,
        ) {
          Icon(
            imageVector = Icons.Default.Unarchive,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Extract")
        }
      }
    }
  }
}

// ============================================================================
// PREVIEW SAMPLE HELPERS
// ============================================================================

private fun getPreviewSampleArchiveInfo(file: File): ArchiveInfo {
  val now = System.currentTimeMillis()
  val entries = listOf(
    ArchiveEntryItem(
      name = "Documents",
      archivePath = "Documents",
      parentArchivePath = "",
      isDirectory = true,
      sizeBytes = 28_400L,
      compressedSizeBytes = 11_200L,
      lastModifiedMs = now - 3600_000L,
      extension = "",
      mimeType = "inode/directory",
      childCount = 2,
    ),
    ArchiveEntryItem(
      name = "Images",
      archivePath = "Images",
      parentArchivePath = "",
      isDirectory = true,
      sizeBytes = 64_200L,
      compressedSizeBytes = 48_100L,
      lastModifiedMs = now - 7200_000L,
      extension = "",
      mimeType = "inode/directory",
      childCount = 1,
    ),
    ArchiveEntryItem(
      name = "README.md",
      archivePath = "README.md",
      parentArchivePath = "",
      isDirectory = false,
      sizeBytes = 2_450L,
      compressedSizeBytes = 1_120L,
      lastModifiedMs = now - 1800_000L,
      extension = "md",
      mimeType = "text/markdown",
    ),
    ArchiveEntryItem(
      name = "config.json",
      archivePath = "config.json",
      parentArchivePath = "",
      isDirectory = false,
      sizeBytes = 980L,
      compressedSizeBytes = 420L,
      lastModifiedMs = now - 900_000L,
      extension = "json",
      mimeType = "application/json",
    ),
  )
  return ArchiveInfo(
    file = file,
    format = ArchiveFormat.ZIP,
    allEntries = entries,
    totalFileCount = 2,
    totalFolderCount = 2,
    totalUncompressedBytes = 96_030L,
    totalCompressedBytes = 60_840L,
    archiveFileSizeBytes = 60_840L,
  )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ArchiveScreenInitialPreview() {
  ToolboxTheme {
    ArchiveScreen()
  }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ArchiveScreenExplorerPreview() {
  ToolboxTheme {
    ArchiveScreen(
      initialFile = File("/storage/emulated/0/Download/sample_project_bundle.zip"),
    )
  }
}
