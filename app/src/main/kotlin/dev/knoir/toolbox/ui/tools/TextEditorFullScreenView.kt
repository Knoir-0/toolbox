package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.view.Surface as AndroidSurface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import dev.knoir.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.CropOriginal
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.knoir.toolbox.ui.theme.FilterChip
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material3.FilterChipDefaults
import dev.knoir.toolbox.ui.theme.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import dev.knoir.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import dev.knoir.toolbox.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import dev.knoir.toolbox.ui.main.addFolderToHomeScreen
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TextEditorFullScreenView(
  file: File,
  onDismiss: () -> Unit,
  onSaved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val isTruncatedPreview = remember(file.absolutePath) {
    FileManagerEngine.isTextFileTruncated(file)
  }
  var textContent by remember(file.absolutePath) {
    mutableStateOf(FileManagerEngine.readTextContent(file) ?: "")
  }
  var originalContent by remember(file.absolutePath) {
    mutableStateOf(textContent)
  }
  var isSaving by remember(file.absolutePath) { mutableStateOf(false) }
  var showDiscardConfirmDialog by remember(file.absolutePath) { mutableStateOf(false) }
  val hasChanges = !isTruncatedPreview && textContent != originalContent

  fun requestClose() {
    if (hasChanges) {
      showDiscardConfirmDialog = true
    } else {
      onDismiss()
    }
  }

  val formatBadge = remember(file.name) {
    val (_, ext) = FileManagerEngine.splitFileStemAndExtension(file.name, isDirectory = false)
    ext.removePrefix(".").uppercase(Locale.ROOT).ifEmpty { "TXT" }
  }
  val sizeFormatted = remember(file.absolutePath, textContent, hasChanges) {
    val byteCount = if (file.exists() && !hasChanges) {
      file.length()
    } else {
      textContent.toByteArray(Charsets.UTF_8).size.toLong()
    }
    FileManagerEngine.formatFileSize(byteCount)
  }
  val statusText = when {
    isTruncatedPreview -> "Read-only (>2 MB preview)"
    hasChanges -> "Unsaved changes*"
    else -> "Saved"
  }

  BackHandler {
    requestClose()
  }

  if (showDiscardConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showDiscardConfirmDialog = false },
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
              imageVector = Icons.Default.Warning,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Discard Unsaved Changes?",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = file.name,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      },
      text = {
        Text("You have uncommitted modifications that will be lost.")
      },
      confirmButton = {
        Button(
          onClick = {
            showDiscardConfirmDialog = false
            onDismiss()
          },
          shape = CircleShape,
        ) {
          Text("Discard")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showDiscardConfirmDialog = false },
          shape = CircleShape,
        ) {
          Text("Keep Editing")
        }
      },
    )
  }

  val lines = textContent.lines().size
  val chars = textContent.length
  val canSave = !isTruncatedPreview && hasChanges && !isSaving

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .imePadding()
      .testTag("text_editor_modal"),
  ) {
    val lineWord = if (lines == 1) "line" else "lines"
    val charWord = if (chars == 1) "char" else "chars"
    ToolboxTopBar(
      title = file.name,
      subtext = "$statusText • $formatBadge • $sizeFormatted • $lines $lineWord • $chars $charWord",
      subtextColor = if (hasChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      icon = if (FileManagerEngine.isCodeFile(file)) Icons.Default.Code else Icons.Default.Description,
      onNavigateBack = { requestClose() },
      additionalBackButtonTestTag = "text_editor_close_button",
      titleTestTag = "text_editor_modal_title",
      subtextTestTag = "text_editor_modal_subtitle",
      actions = {
        IconButton(
          onClick = {
            if (isTruncatedPreview || FileManagerEngine.isTextFileTruncated(file)) return@IconButton
            isSaving = true
            if (FileManagerEngine.writeTextContent(file, textContent)) {
              originalContent = textContent
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onSaved()
              Toast.makeText(context, "Saved ${file.name}", Toast.LENGTH_SHORT).show()
            } else {
              Toast.makeText(context, "Error saving file", Toast.LENGTH_SHORT).show()
            }
            isSaving = false
          },
          enabled = canSave,
          modifier = Modifier
            .size(36.dp)
            .testTag("text_editor_save_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Save,
            contentDescription = "Save",
            tint = if (canSave) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    if (isTruncatedPreview) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Read-only preview: file exceeds 2 MB limit, so saving is disabled to prevent data loss.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }
    }

    OutlinedTextField(
      value = textContent,
      onValueChange = { if (!isTruncatedPreview) textContent = it },
      readOnly = isTruncatedPreview,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .testTag("text_editor_input"),
      textStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = FontFamily.Monospace,
      ),
      placeholder = { Text("Enter text here...") },
    )
  }
}

/**
 * Simple Video Player Modal (styled matching [MiniAudioPlayerModal]) that pops up when a video file
 * is tapped in the File Manager tool, immediately starts playing the video, and provides a video
 * viewport along with a play/pause toggle to the left of a tracking slider.
 */
@Composable
fun MiniVideoPlayerModal(
  file: File,
  onDismiss: () -> Unit,
) {
  val isInspection = LocalInspectionMode.current
  val density = LocalDensity.current

  val initialDurationMs = remember(file.absolutePath, isInspection) {
    if (isInspection) {
      5000L
    } else {
      AudioRecorderEngine.extractAudioDurationMs(file).coerceAtLeast(1000L)
    }
  }

  val thumbnailBitmap = remember(file.absolutePath, isInspection) {
    if (isInspection || !file.exists() || file.length() <= 0L) {
      null
    } else {
      try {
        val retriever = MediaMetadataRetriever()
        try {
          retriever.setDataSource(file.absolutePath)
          retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
          try {
            retriever.release()
          } catch (_: Throwable) {}
        }
      } catch (_: Throwable) {
        null
      }
    }
  }

  var isPlaying by remember(file.absolutePath) { mutableStateOf(true) }
  var durationMs by remember(file.absolutePath) { mutableLongStateOf(initialDurationMs) }
  var currentPositionMs by remember(file.absolutePath) { mutableLongStateOf(0L) }
  var isDraggingSlider by remember(file.absolutePath) { mutableStateOf(false) }
  var dragFraction by remember(file.absolutePath) { mutableFloatStateOf(0f) }
  var usingFallbackTimer by remember(file.absolutePath) { mutableStateOf(isInspection) }

  var mediaPlayerRef by remember(file.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
  var isPlayerPrepared by remember(file.absolutePath) { mutableStateOf(false) }
  var videoWidth by remember(file.absolutePath) { mutableIntStateOf(thumbnailBitmap?.width ?: 0) }
  var videoHeight by remember(file.absolutePath) { mutableIntStateOf(thumbnailBitmap?.height ?: 0) }

  val formatBadge = remember(file.name) {
    file.extension.uppercase(Locale.ROOT).ifEmpty { "VIDEO" }
  }
  val sizeFormatted = remember(file.absolutePath) {
    FileManagerEngine.formatFileSize(file.length())
  }

  DisposableEffect(file.absolutePath) {
    onDispose {
      isPlayerPrepared = false
      mediaPlayerRef?.let { mp ->
        try {
          if (mp.isPlaying) {
            mp.stop()
          }
        } catch (_: Throwable) {}
        try {
          mp.release()
        } catch (_: Throwable) {}
      }
      mediaPlayerRef = null
    }
  }

  // Synchronize playback progress with tracking slider
  LaunchedEffect(isPlaying, mediaPlayerRef, isPlayerPrepared, usingFallbackTimer, isDraggingSlider) {
    if (!isPlaying) return@LaunchedEffect
    while (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive != false && isPlaying) {
      if (!isDraggingSlider) {
        val mp = mediaPlayerRef
        if (mp != null && isPlayerPrepared && !usingFallbackTimer) {
          try {
            val pos = mp.currentPosition.toLong().coerceAtLeast(0L)
            currentPositionMs = pos.coerceAtMost(durationMs)
            if (!mp.isPlaying && currentPositionMs >= durationMs - 80L) {
              isPlaying = false
            }
          } catch (_: Throwable) {
            usingFallbackTimer = true
          }
        } else {
          // Simulated timer fallback when running in test / headless environment or while preparing
          val nextPos = currentPositionMs + 100L
          if (nextPos >= durationMs) {
            currentPositionMs = durationMs
            isPlaying = false
          } else {
            currentPositionMs = nextPos
          }
        }
      }
      kotlinx.coroutines.delay(100L)
    }
  }

  fun togglePlayPause() {
    val mp = mediaPlayerRef
    if (isPlaying) {
      isPlaying = false
      if (isPlayerPrepared) {
        try {
          mp?.pause()
        } catch (_: Throwable) {}
      }
    } else {
      if (currentPositionMs >= durationMs) {
        currentPositionMs = 0L
        if (isPlayerPrepared) {
          try {
            mp?.seekTo(0)
          } catch (_: Throwable) {}
        }
      }
      isPlaying = true
      if (isPlayerPrepared) {
        try {
          mp?.start()
        } catch (_: Throwable) {}
      }
    }
  }

  fun seekToFraction(fraction: Float) {
    val clampedFraction = fraction.coerceIn(0f, 1f)
    val targetMs = (clampedFraction * durationMs).toLong()
    currentPositionMs = targetMs
    if (isPlayerPrepared) {
      try {
        mediaPlayerRef?.seekTo(targetMs.toInt())
      } catch (_: Throwable) {}
    }
  }

  val sliderProgress = if (isDraggingSlider) {
    dragFraction
  } else if (durationMs > 0L) {
    (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
  } else {
    0f
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      shadowElevation = 8.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .testTag("mini_video_player_modal"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Modal Header: Icon Badge + File Name + Close Button (matching MiniAudioPlayerModal)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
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
                imageVector = Icons.Default.VideoFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = file.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("mini_video_player_title"),
              )
              Text(
                text = "$formatBadge • $sizeFormatted",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("mini_video_player_subtitle"),
              )
            }
          }

          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(32.dp)
              .testTag("mini_video_player_close_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close player",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        // Video Viewport Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.Black,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { togglePlayPause() }
            .testTag("mini_video_player_viewport"),
        ) {
          BoxWithConstraints(
            modifier = Modifier
              .fillMaxSize()
              .clipToBounds(),
            contentAlignment = Alignment.Center,
          ) {
            val availWPx = with(density) { maxWidth.toPx() }
            val availHPx = with(density) { maxHeight.toPx() }
            val videoAspect = if (videoWidth > 0 && videoHeight > 0) {
              videoWidth.toFloat() / videoHeight.toFloat()
            } else {
              16f / 9f
            }
            val (fitWPx, fitHPx) = if (availWPx > 0f && availHPx > 0f) {
              if (availWPx / availHPx > videoAspect) {
                (availHPx * videoAspect) to availHPx
              } else {
                availWPx to (availWPx / videoAspect)
              }
            } else {
              320f to 180f
            }
            val fitW = with(density) { fitWPx.toDp() }
            val fitH = with(density) { fitHPx.toDp() }

            if (thumbnailBitmap != null && !isPlayerPrepared) {
              Image(
                bitmap = thumbnailBitmap.asImageBitmap(),
                contentDescription = file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(fitW, fitH),
              )
            } else if (!isPlayerPrepared) {
              Icon(
                imageVector = Icons.Default.VideoFile,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(48.dp),
              )
            }

            if (!isInspection && file.exists()) {
              AndroidView(
                factory = { ctx ->
                  TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                      override fun onSurfaceTextureAvailable(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int,
                      ) {
                        val surface = AndroidSurface(surfaceTexture)
                        val mp = MediaPlayer()
                        try {
                          mp.setDataSource(file.absolutePath)
                          mp.setSurface(surface)
                          mp.setOnVideoSizeChangedListener { _, w, h ->
                            if (w > 0 && h > 0) {
                              videoWidth = w
                              videoHeight = h
                            }
                          }
                          mp.setOnPreparedListener { preparedMp ->
                            if (preparedMp.videoWidth > 0 && preparedMp.videoHeight > 0) {
                              videoWidth = preparedMp.videoWidth
                              videoHeight = preparedMp.videoHeight
                            }
                            val mpDuration = preparedMp.duration.toLong()
                            if (mpDuration > 0L) {
                              durationMs = mpDuration
                            }
                            mediaPlayerRef = preparedMp
                            isPlayerPrepared = true
                            usingFallbackTimer = false
                            if (currentPositionMs > 0L && currentPositionMs < durationMs) {
                              try {
                                preparedMp.seekTo(currentPositionMs.toInt())
                              } catch (_: Throwable) {}
                            }
                            if (isPlaying) {
                              try {
                                preparedMp.start()
                              } catch (_: Throwable) {}
                            }
                          }
                          mp.setOnCompletionListener {
                            isPlaying = false
                            currentPositionMs = durationMs
                          }
                          mp.setOnErrorListener { _, _, _ ->
                            isPlayerPrepared = false
                            usingFallbackTimer = true
                            true
                          }
                          mp.prepareAsync()
                        } catch (_: Throwable) {
                          isPlayerPrepared = false
                          usingFallbackTimer = true
                          try {
                            mp.release()
                          } catch (_: Throwable) {}
                          surface.release()
                        }
                      }

                      override fun onSurfaceTextureSizeChanged(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int,
                      ) = Unit

                      override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        isPlayerPrepared = false
                        mediaPlayerRef?.let { mp ->
                          try {
                            mp.setSurface(null)
                            mp.release()
                          } catch (_: Throwable) {}
                        }
                        mediaPlayerRef = null
                        return true
                      }

                      override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                    }
                  }
                },
                modifier = Modifier
                  .size(fitW, fitH)
                  .alpha(if (isPlayerPrepared) 1f else 0f),
              )
            }
          }
        }

        // Play/Pause toggle mini-FAB to the left of the tracking slider (matching MiniAudioPlayerModal)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SmallFloatingActionButton(
            onClick = { togglePlayPause() },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
              .testTag("mini_video_player_play_pause_button")
              .semantics {
                contentDescription = if (isPlaying) "Pause" else "Play"
              },
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(22.dp),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            SlimDotSlider(
              value = sliderProgress,
              onValueChange = { newFraction ->
                isDraggingSlider = true
                dragFraction = newFraction.coerceIn(0f, 1f)
                currentPositionMs = (dragFraction * durationMs).toLong()
              },
              onValueChangeFinished = {
                seekToFraction(dragFraction)
                isDraggingSlider = false
              },
              valueRange = 0f..1f,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("mini_video_player_tracking_slider"),
            )

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = AudioRecorderEngine.formatDurationMs(currentPositionMs),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("mini_video_player_elapsed_time"),
              )
              Text(
                text = AudioRecorderEngine.formatDurationMs(durationMs),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("mini_video_player_total_time"),
              )
            }
          }
        }
      }
    }
  }
}

// ---------------------------------------------------------
// Helpers
// ---------------------------------------------------------

internal fun getPreviewSampleFiles(): List<FileItem> {
  return listOf(
    FileItem(
      file = File("/storage/emulated/0/Download"),
      name = "Download",
      path = "/storage/emulated/0/Download",
      isDirectory = true,
      sizeBytes = 42_500_000L,
      lastModifiedMs = System.currentTimeMillis() - 3600000,
      extension = "",
      mimeType = "inode/directory",
      childCount = 5,
    ),
    FileItem(
      file = File("/storage/emulated/0/Documents"),
      name = "Documents",
      path = "/storage/emulated/0/Documents",
      isDirectory = true,
      sizeBytes = 1_850_000L,
      lastModifiedMs = System.currentTimeMillis() - 7200000,
      extension = "",
      mimeType = "inode/directory",
      childCount = 3,
    ),
    FileItem(
      file = File("/storage/emulated/0/DCIM"),
      name = "DCIM",
      path = "/storage/emulated/0/DCIM",
      isDirectory = true,
      sizeBytes = 320_000_000L,
      lastModifiedMs = System.currentTimeMillis() - 10800000,
      extension = "",
      mimeType = "inode/directory",
      childCount = 12,
    ),
    FileItem(
      file = File("/storage/emulated/0/Welcome.txt"),
      name = "Welcome.txt",
      path = "/storage/emulated/0/Welcome.txt",
      isDirectory = false,
      sizeBytes = 1420L,
      lastModifiedMs = System.currentTimeMillis(),
      extension = "txt",
      mimeType = "text/plain",
    ),
  )
}

