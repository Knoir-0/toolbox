package com.example.toolbox.ui.tools

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrixColorFilter
import android.graphics.RectF
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import com.example.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import com.example.toolbox.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material3.AlertDialog
import com.example.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.toolbox.ui.theme.FilledIconButton
import com.example.toolbox.ui.theme.FilterChip
import com.example.toolbox.ui.theme.HorizontalHexagonShape
import com.example.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material3.FilterChipDefaults
import com.example.toolbox.ui.theme.FilledTonalButton
import com.example.toolbox.ui.theme.FilledTonalIconButton
import com.example.toolbox.ui.theme.FilledTonalIconToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.toolbox.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.toolbox.ui.theme.ToolboxTheme
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

enum class ImageEditorMode(val label: String) {
  CROP("Crop"),
  ROTATE("Rotate"),
  TILT("Tilt"),
  ADJUST("Adjust"),
  DRAW("Draw"),
  DATA("Data"),
}

@Composable
fun ImageEditorScreen(
  modifier: Modifier = Modifier,
  initialBitmap: Bitmap? = null,
  initialFile: File? = null,
  onNavigateBack: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current

  val resolvedInitialBitmap = remember(initialBitmap, initialFile?.absolutePath) {
    initialBitmap ?: initialFile?.let { file ->
      decodeBitmapFromFile(file) ?: if (file.exists()) {
        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
      } else {
        null
      }
    }
  }

  val resolvedInitialMetadata = remember(initialFile?.absolutePath) {
    initialFile?.let { file ->
      if (file.exists()) ImageMetadataOperations.readImageMetadata(file) else ImageMetadata()
    } ?: ImageMetadata()
  }

  var currentBitmap by remember(resolvedInitialBitmap) { mutableStateOf<Bitmap?>(resolvedInitialBitmap) }
  var originalBitmap by remember(resolvedInitialBitmap) { mutableStateOf<Bitmap?>(resolvedInitialBitmap) }
  var originalMetadata by remember(resolvedInitialMetadata) { mutableStateOf(resolvedInitialMetadata) }
  var currentMetadata by remember(resolvedInitialMetadata) { mutableStateOf(resolvedInitialMetadata) }
  var draftMetadata by remember(resolvedInitialMetadata) { mutableStateOf(resolvedInitialMetadata) }
  var sourceFile by remember(initialFile?.absolutePath) { mutableStateOf<File?>(initialFile) }
  var sourceFileName by remember(initialFile?.absolutePath) {
    mutableStateOf(initialFile?.name ?: "image.png")
  }

  val history = remember { ImageEditorHistory<ImageEditSnapshot>() }
  val pendingEdits = remember { ImageEditorPendingEditsController() }
  var historyVersion by remember { mutableIntStateOf(0) }
  var activeMode by rememberSaveable { mutableStateOf(ImageEditorMode.CROP) }

  val canUndo = remember(historyVersion) { history.canUndo }
  val canRedo = remember(historyVersion) { history.canRedo }
  val hasMetadataChanges =
    draftMetadata.sanitized() != originalMetadata.sanitized() ||
      currentMetadata.sanitized() != originalMetadata.sanitized()

  // Unsaved changes confirmation dialog state
  var showDiscardDialog by remember { mutableStateOf(false) }
  var pendingDiscardAction by remember { mutableStateOf<(() -> Unit)?>(null) }

  fun performActionWithDiscardCheck(action: () -> Unit) {
    if (canUndo || hasMetadataChanges || pendingEdits.hasPendingEdits) {
      pendingDiscardAction = action
      showDiscardDialog = true
    } else {
      action()
    }
  }

  BackHandler(enabled = onNavigateBack != null) {
    performActionWithDiscardCheck {
      onNavigateBack?.invoke()
    }
  }

  // File picker launcher
  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent(),
  ) { uri: Uri? ->
    if (uri != null) {
      val loaded = decodeBitmapFromUri(context, uri)
      if (loaded != null) {
        val resolvedFile = resolveRealFileFromUri(context, uri)
        val loadedMeta = if (resolvedFile != null && resolvedFile.exists()) {
          ImageMetadataOperations.readImageMetadata(resolvedFile)
        } else {
          ImageMetadataOperations.readImageMetadataFromUri(context, uri)
        }
        val queriedName = resolvedFile?.name ?: run {
          var name: String? = null
          try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
              if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = c.getString(idx)
              }
            }
          } catch (_: Throwable) {}
          name ?: "image.png"
        }
        originalBitmap = loaded
        currentBitmap = loaded
        originalMetadata = loadedMeta
        currentMetadata = loadedMeta
        draftMetadata = loadedMeta
        sourceFile = resolvedFile
        sourceFileName = queriedName
        history.clear()
        historyVersion++
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      } else {
        Toast.makeText(context, "Failed to load selected image", Toast.LENGTH_SHORT).show()
      }
    }
  }

  // Unsaved Changes Confirmation Dialog
  if (showDiscardDialog) {
    AlertDialog(
      onDismissRequest = { showDiscardDialog = false },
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
          Column {
            Text(
              text = "Discard Unsaved Changes?",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      },
      text = { Text("You have uncommitted modifications that will be lost.") },
      confirmButton = {
        Button(
          onClick = {
            showDiscardDialog = false
            pendingDiscardAction?.invoke()
            pendingDiscardAction = null
          },
          shape = CircleShape,
        ) {
          Text("Discard")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showDiscardDialog = false },
          shape = CircleShape,
        ) {
          Text("Keep Editing")
        }
      },
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("image_editor_screen"),
  ) {
    // Top Toolbar Header (matching DESIGN_LANGUAGE.md Section 5.1)
    ImageEditorTopBar(
      bitmap = currentBitmap,
      activeMode = activeMode,
      canUndo = canUndo,
      canRedo = canRedo,
      onUndo = {
        currentBitmap?.let { bmp ->
          history.undo(ImageEditSnapshot(bmp, draftMetadata.sanitized()))?.let { prev ->
            currentBitmap = prev.bitmap
            currentMetadata = prev.metadata
            draftMetadata = prev.metadata
            historyVersion++
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
        }
      },
      onRedo = {
        currentBitmap?.let { bmp ->
          history.redo(ImageEditSnapshot(bmp, draftMetadata.sanitized()))?.let { next ->
            currentBitmap = next.bitmap
            currentMetadata = next.metadata
            draftMetadata = next.metadata
            historyVersion++
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
        }
      },
      onCloseImage = {
        performActionWithDiscardCheck {
          currentBitmap = null
          originalBitmap = null
          originalMetadata = ImageMetadata()
          currentMetadata = ImageMetadata()
          draftMetadata = ImageMetadata()
          sourceFile = null
          sourceFileName = "image.png"
          history.clear()
          historyVersion++
        }
      },
      onSave = {
        currentBitmap?.let { current ->
          // Auto-commit the active mode's unapplied edits (crop/rotate/tilt/adjust/draw)
          // so Save always writes what the user sees in the preview.
          val bmp = pendingEdits.commitPending() ?: current
          val effectiveMeta = draftMetadata.sanitized()
          currentMetadata = effectiveMeta
          draftMetadata = effectiveMeta
          val savedFile = saveEditedBitmapToOriginalLocation(
            context = context,
            bitmap = bmp,
            sourceFile = sourceFile,
            sourceFileName = sourceFileName,
            metadata = effectiveMeta,
          )
          if (savedFile != null) {
            sourceFile = savedFile
            sourceFileName = savedFile.name
            Toast.makeText(context, "Saved ${savedFile.name}", Toast.LENGTH_SHORT).show()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          } else {
            val uri = saveBitmapToGallery(
              context = context,
              bitmap = bmp,
              metadata = effectiveMeta,
              sourceFile = sourceFile,
              sourceFileName = sourceFileName,
            )
            if (uri != null) {
              Toast.makeText(context, "Image saved to Photos!", Toast.LENGTH_SHORT).show()
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
              Toast.makeText(context, "Saved image to storage", Toast.LENGTH_SHORT).show()
            }
          }
        }
      },
      onNavigateBack = onNavigateBack?.let { navBack ->
        {
          performActionWithDiscardCheck {
            navBack()
          }
        }
      },
    )

    if (currentBitmap == null) {
      // First View: Simple + icon with text "tap to open file"
      OpenFileInitialView(
        onOpenFile = { filePickerLauncher.launch("image/*") },
        onUseSample = {
          val sampleFile = FileManagerEngine.getOrCreateSampleImageFile(context)
          val sample = decodeBitmapFromFile(sampleFile) ?: BitmapOperations.createSampleBitmap()
          val sampleMeta = ImageMetadataOperations.readImageMetadata(sampleFile)
          originalBitmap = sample
          currentBitmap = sample
          originalMetadata = sampleMeta
          currentMetadata = sampleMeta
          draftMetadata = sampleMeta
          sourceFile = sampleFile
          sourceFileName = sampleFile.name
          history.clear()
          historyVersion++
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        modifier = Modifier.weight(1f),
      )
    } else {
      // Image Editor UI
      val bmp = currentBitmap!!
      ImageEditorContent(
        bitmap = bmp,
        activeMode = activeMode,
        onModeSelected = {
          activeMode = it
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        pendingEditsController = pendingEdits,
        onApplyBitmapChange = { newBmp ->
          history.push(ImageEditSnapshot(bmp, currentMetadata))
          currentBitmap = newBmp
          historyVersion++
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        metadata = draftMetadata,
        originalMetadata = originalMetadata,
        committedMetadata = currentMetadata,
        onMetadataChange = { updated -> draftMetadata = updated },
        onApplyMetadataChange = { newMeta ->
          val clean = newMeta.sanitized()
          history.push(ImageEditSnapshot(bmp, currentMetadata))
          currentMetadata = clean
          draftMetadata = clean
          sourceFile?.let { file ->
            if (file.exists()) {
              ImageMetadataOperations.writeImageMetadata(file, clean)
            }
          }
          historyVersion++
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun ImageEditorTopBar(
  bitmap: Bitmap?,
  activeMode: ImageEditorMode,
  canUndo: Boolean,
  canRedo: Boolean,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onCloseImage: () -> Unit,
  onSave: () -> Unit,
  onNavigateBack: (() -> Unit)? = null,
) {
  ToolboxTopBar(
    title = "Image Editor",
    subtext = if (bitmap != null) {
      "${bitmap.width}×${bitmap.height} px • ${activeMode.label}"
    } else {
      "Crop, rotate, tilt, adjust & draw"
    },
    icon = Icons.Default.Image,
    onNavigateBack = onNavigateBack,
    backButtonTestTag = "action_navigate_back",
    actions = {
      if (bitmap != null) {
        IconButton(
          onClick = onUndo,
          enabled = canUndo,
          modifier = Modifier
            .size(36.dp)
            .testTag("editor_undo_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Undo,
            contentDescription = "Undo",
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onRedo,
          enabled = canRedo,
          modifier = Modifier
            .size(36.dp)
            .testTag("editor_redo_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Redo,
            contentDescription = "Redo",
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onCloseImage,
          modifier = Modifier
            .size(36.dp)
            .testTag("editor_close_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close image",
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        FilledIconButton(
          onClick = onSave,
          shape = CircleShape,
          modifier = Modifier
            .size(36.dp)
            .testTag("editor_save_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Save,
            contentDescription = "Save image",
            modifier = Modifier.size(18.dp),
          )
        }
      }
    },
  )
}

/**
 * The initial view displayed before a media file is opened:
 * simply a + icon with the text "tap to open file" and a bottom sample button.
 */
@Composable
fun OpenFileInitialView(
  onOpenFile: () -> Unit,
  onUseSample: () -> Unit,
  modifier: Modifier = Modifier,
  sampleButtonText: String = "or try sample image",
  sampleButtonIcon: ImageVector = Icons.Default.Image,
  sampleButtonTestTag: String = "open_sample_image_button",
  openButtonTestTag: String = "open_file_button",
  isLoading: Boolean = false,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .clickable(enabled = !isLoading, onClick = onOpenFile)
      .testTag(openButtonTestTag)
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        modifier = Modifier.size(72.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 4.dp,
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
              contentDescription = "Open file",
              modifier = Modifier.size(40.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
      Text(
        text = "tap to open file",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("tap_to_open_file_text"),
      )
    }

    // Convenient sample option for testing without requiring local files
    TextButton(
      onClick = onUseSample,
      enabled = !isLoading,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 16.dp)
        .testTag(sampleButtonTestTag),
    ) {
      Icon(
        imageVector = sampleButtonIcon,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(sampleButtonText)
    }
  }
}

/**
 * Main editor content displaying the image canvas and mode controls.
 */
@Composable
fun ImageEditorContent(
  bitmap: Bitmap,
  activeMode: ImageEditorMode,
  onModeSelected: (ImageEditorMode) -> Unit,
  onApplyBitmapChange: (Bitmap) -> Unit,
  modifier: Modifier = Modifier,
  metadata: ImageMetadata = ImageMetadata(),
  originalMetadata: ImageMetadata = ImageMetadata(),
  committedMetadata: ImageMetadata = ImageMetadata(),
  onMetadataChange: (ImageMetadata) -> Unit = {},
  onApplyMetadataChange: (ImageMetadata) -> Unit = {},
  pendingEditsController: ImageEditorPendingEditsController? = null,
) {
  val haptic = LocalHapticFeedback.current

  // Crop state
  var cropRect by remember(bitmap) { mutableStateOf(NormalizedRect(0f, 0f, 1f, 1f)) }
  var selectedAspect by remember { mutableStateOf(AspectRatioPreset.FREE) }
  var squareOrientationVertical by remember(bitmap) { mutableStateOf(false) }

  // Rotate state
  var rotateDegrees by remember { mutableFloatStateOf(0f) }
  var flipHorizontal by remember { mutableStateOf(false) }
  var flipVertical by remember { mutableStateOf(false) }

  // Tilt state
  var tiltAngle by remember { mutableFloatStateOf(0f) }
  var horizontalTilt by remember { mutableFloatStateOf(0f) }
  var verticalTilt by remember { mutableFloatStateOf(0f) }
  var autoCropBorders by remember { mutableStateOf(true) }

  // Color adjustments state
  var adjustments by remember { mutableStateOf(ColorAdjustments()) }

  // Drawing state
  val strokes = remember { mutableStateListOf<ImageDrawingStroke>() }
  val textAnnotations = remember { mutableStateListOf<ImageTextAnnotation>() }
  var currentColor by remember { mutableStateOf(Color.Red) }
  var currentStrokeWidth by remember { mutableFloatStateOf(12f) }
  var isEraser by remember { mutableStateOf(false) }

  // Text annotation input dialog
  var showAddTextDialog by remember { mutableStateOf(false) }
  var newAnnotationText by remember { mutableStateOf("") }

  // Pinch-to-zoom & Pan state
  var zoomScale by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }

  // Pending (previewed but not yet applied) edits for the active mode
  fun activeModeHasPendingEdits(): Boolean = when (activeMode) {
    ImageEditorMode.CROP -> cropRect != NormalizedRect(0f, 0f, 1f, 1f)
    ImageEditorMode.ROTATE -> rotateDegrees % 360f != 0f || flipHorizontal || flipVertical
    ImageEditorMode.TILT -> tiltAngle != 0f || horizontalTilt != 0f || verticalTilt != 0f
    ImageEditorMode.ADJUST -> adjustments != ColorAdjustments()
    ImageEditorMode.DRAW -> strokes.isNotEmpty() || textAnnotations.isNotEmpty()
    ImageEditorMode.DATA -> false // Metadata drafts are tracked separately by the host screen
  }

  fun commitActiveModeEdits(): Bitmap? {
    if (!activeModeHasPendingEdits()) return null
    val result: Bitmap = when (activeMode) {
      ImageEditorMode.CROP -> BitmapOperations.crop(bitmap, cropRect).also {
        cropRect = NormalizedRect(0f, 0f, 1f, 1f)
        selectedAspect = AspectRatioPreset.FREE
        squareOrientationVertical = false
      }
      ImageEditorMode.ROTATE -> BitmapOperations.rotate(
        source = bitmap,
        degrees = rotateDegrees,
        flipHorizontal = flipHorizontal,
        flipVertical = flipVertical,
      ).also {
        rotateDegrees = 0f
        flipHorizontal = false
        flipVertical = false
      }
      ImageEditorMode.TILT -> BitmapOperations.tilt(
        source = bitmap,
        tiltAngle = tiltAngle,
        horizontalTilt = horizontalTilt,
        verticalTilt = verticalTilt,
        cropBorders = autoCropBorders,
      ).also {
        tiltAngle = 0f
        horizontalTilt = 0f
        verticalTilt = 0f
      }
      ImageEditorMode.ADJUST -> BitmapOperations.applyColorAdjustments(bitmap, adjustments).also {
        adjustments = ColorAdjustments()
      }
      ImageEditorMode.DRAW -> {
        var composited = bitmap
        if (strokes.isNotEmpty()) {
          composited = BitmapOperations.renderStrokes(composited, strokes)
          strokes.clear()
        }
        if (textAnnotations.isNotEmpty()) {
          composited = BitmapOperations.renderAnnotations(composited, textAnnotations)
          textAnnotations.clear()
        }
        composited
      }
      ImageEditorMode.DATA -> return null
    }
    onApplyBitmapChange(result)
    return result
  }

  val hasPendingEdits = activeModeHasPendingEdits()
  if (pendingEditsController != null) {
    SideEffect {
      pendingEditsController.hasPendingEdits = hasPendingEdits
      pendingEditsController.commitAction = { commitActiveModeEdits() }
    }
    DisposableEffect(pendingEditsController) {
      onDispose {
        pendingEditsController.hasPendingEdits = false
        pendingEditsController.commitAction = null
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 4.dp),
  ) {
    // Center Image Viewport / Canvas
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .padding(horizontal = 2.dp, vertical = 2.dp)
        .testTag("image_canvas_container"),
      contentAlignment = Alignment.Center,
    ) {
      val boxWidth = constraints.maxWidth.toFloat()
      val boxHeight = constraints.maxHeight.toFloat()
      val bmpWidth = bitmap.width.toFloat()
      val bmpHeight = bitmap.height.toFloat()

      val density = LocalContext.current.resources.displayMetrics.density
      val marginPx = 8.dp.value * density
      val availWidth = (boxWidth - marginPx).coerceAtLeast(10f)
      val availHeight = (boxHeight - marginPx).coerceAtLeast(10f)

      if (availWidth > 0f && availHeight > 0f && bmpWidth > 0f && bmpHeight > 0f) {
        val bmpAspect = bmpWidth / bmpHeight
        val boxAspect = availWidth / availHeight

        val displayWidth: Float
        val displayHeight: Float
        if (bmpAspect > boxAspect) {
          displayWidth = availWidth
          displayHeight = availWidth / bmpAspect
        } else {
          displayHeight = availHeight
          displayWidth = availHeight * bmpAspect
        }

        // Render Image with overlays for current mode
        Box(
          modifier = Modifier
            .size(
              width = (displayWidth / density).dp,
              height = (displayHeight / density).dp,
            )
            .graphicsLayer {
              scaleX = zoomScale
              scaleY = zoomScale
              translationX = panOffset.x
              translationY = panOffset.y
            }
            .pointerInput(Unit) {
              detectTransformGestures { _, pan, zoom, _ ->
                zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                val maxPanX = (displayWidth * (zoomScale - 1f)) / 2f
                val maxPanY = (displayHeight * (zoomScale - 1f)) / 2f
                panOffset = Offset(
                  x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                  y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY),
                )
              }
            },
        ) {
          val composeBitmap = remember(bitmap) { bitmap.asImageBitmap() }

          // Transformation preview for Rotate & Tilt modes
          // BitmapOperations.rotate flips in the rotated (visual) frame: F·R(θ). graphicsLayer
          // applies scale before rotation (R·F), and F·R(θ) == R(-θ)·F for a single-axis flip,
          // so negate the preview angle when exactly one flip is active to match the export.
          val singleAxisFlip = flipHorizontal != flipVertical
          val previewRotation = if (activeMode == ImageEditorMode.ROTATE) {
            if (singleAxisFlip) -rotateDegrees else rotateDegrees
          } else {
            0f
          }
          val previewTiltAngle = if (activeMode == ImageEditorMode.TILT) tiltAngle else 0f
          val previewHorizTilt = if (activeMode == ImageEditorMode.TILT) horizontalTilt else 0f
          val previewVertTilt = if (activeMode == ImageEditorMode.TILT) verticalTilt else 0f
          val previewScaleX = if (activeMode == ImageEditorMode.ROTATE && flipHorizontal) -1f else 1f
          val previewScaleY = if (activeMode == ImageEditorMode.ROTATE && flipVertical) -1f else 1f

          // Scale factor to eliminate empty border triangles when auto-cropping in Tilt mode
          val previewTiltScale = if (activeMode == ImageEditorMode.TILT && autoCropBorders) {
            val aspect = if (bitmap.height > 0) bitmap.width.toFloat() / bitmap.height.toFloat() else 1f
            calculateTiltScaleFactor(
              tiltAngle = tiltAngle,
              horizontalTilt = horizontalTilt,
              verticalTilt = verticalTilt,
              aspectRatio = aspect,
            )
          } else {
            1f
          }

          // Color filter preview for Adjust mode
          val colorFilter = if (activeMode == ImageEditorMode.ADJUST) {
            remember(adjustments) { ColorMatrixColorFilter(buildColorMatrix(adjustments)) }
          } else null

          Canvas(
            modifier = Modifier
              .fillMaxSize()
              .clipToBounds()
              .graphicsLayer {
                rotationX = previewVertTilt
                rotationY = previewHorizTilt
                rotationZ = previewRotation + previewTiltAngle
                scaleX = previewScaleX * previewTiltScale
                scaleY = previewScaleY * previewTiltScale
                cameraDistance = 16f * density
              },
          ) {
            val paint = android.graphics.Paint().apply {
              isAntiAlias = true
              isDither = true
              if (colorFilter != null) {
                this.colorFilter = colorFilter
              }
            }
            drawContext.canvas.nativeCanvas.drawBitmap(
              bitmap,
              android.graphics.Rect(0, 0, bitmap.width, bitmap.height),
              android.graphics.Rect(0, 0, size.width.roundToInt(), size.height.roundToInt()),
              paint,
            )
          }

          // Active Mode Specific Overlays
          when (activeMode) {
            ImageEditorMode.CROP -> {
              CropOverlay(
                cropRect = cropRect,
                onCropRectChange = { cropRect = it },
                containerSize = Size(displayWidth, displayHeight),
                lockedAspectRatio = if (selectedAspect == AspectRatioPreset.FREE) null else selectedAspect.ratio,
                imageWidth = bitmap.width.toFloat(),
                imageHeight = bitmap.height.toFloat(),
              )
            }
            ImageEditorMode.TILT -> {
              TiltAlignmentGridOverlay()
            }
            ImageEditorMode.DRAW -> {
              DrawingCanvasOverlay(
                strokes = strokes,
                textAnnotations = textAnnotations,
                currentColor = currentColor,
                currentStrokeWidth = currentStrokeWidth,
                isEraser = isEraser,
                bitmapWidth = bitmap.width,
                bitmapHeight = bitmap.height,
              )
            }
            ImageEditorMode.ADJUST -> {
              // Real-time matrix filter is drawn on Canvas
            }
            ImageEditorMode.ROTATE -> {
              // Rotation preview handled by graphicsLayer
            }
            ImageEditorMode.DATA -> {
              // Metadata inspection & editing handled in the Data control panel
            }
          }
        }

        // Floating Zoom Reset badge when zoomed in
        if (zoomScale > 1.05f) {
          Surface(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp)
              .clip(CircleShape)
              .clickable {
                zoomScale = 1f
                panOffset = Offset.Zero
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shadowElevation = 4.dp,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Default.ZoomInMap,
                contentDescription = "Reset zoom",
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "${"%.1f".format(zoomScale)}x (Reset)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Mode Specific Controls Panel
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp)),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(8.dp),
      ) {
        when (activeMode) {
          ImageEditorMode.CROP -> {
            CropControls(
              selectedAspect = selectedAspect,
              isVertical = isVerticalAspectRatio(
                preset = selectedAspect,
                cropRect = cropRect,
                imageWidth = bitmap.width.toFloat(),
                imageHeight = bitmap.height.toFloat(),
                squareIsVertical = squareOrientationVertical,
              ),
              onAspectSelected = { preset ->
                selectedAspect = preset
                squareOrientationVertical = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (preset.ratio != null) {
                  cropRect = computeCropForAspectRatio(
                    targetRatio = preset.ratio,
                    imageWidth = bitmap.width.toFloat(),
                    imageHeight = bitmap.height.toFloat(),
                  )
                } else {
                  cropRect = NormalizedRect(0f, 0f, 1f, 1f)
                }
              },
              onSwapAspectRatio = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (selectedAspect == AspectRatioPreset.SQUARE) {
                  squareOrientationVertical = !squareOrientationVertical
                } else {
                  val (newPreset, newRect) = swapCropAspectRatio(
                    preset = selectedAspect,
                    cropRect = cropRect,
                    imageWidth = bitmap.width.toFloat(),
                    imageHeight = bitmap.height.toFloat(),
                  )
                  selectedAspect = newPreset
                  cropRect = newRect
                }
              },
              onApplyCrop = {
                val cropped = BitmapOperations.crop(bitmap, cropRect)
                onApplyBitmapChange(cropped)
                cropRect = NormalizedRect(0f, 0f, 1f, 1f)
                selectedAspect = AspectRatioPreset.FREE
                squareOrientationVertical = false
              },
              onResetCrop = {
                cropRect = NormalizedRect(0f, 0f, 1f, 1f)
                selectedAspect = AspectRatioPreset.FREE
                squareOrientationVertical = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
            )
          }
          ImageEditorMode.ROTATE -> {
            RotateControls(
              degrees = rotateDegrees,
              onDegreesChange = { rotateDegrees = it },
              onRotateBy = { delta ->
                rotateDegrees = (rotateDegrees + delta) % 360f
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onToggleFlipH = {
                flipHorizontal = !flipHorizontal
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onToggleFlipV = {
                flipVertical = !flipVertical
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onApplyRotation = {
                val rotated = BitmapOperations.rotate(
                  source = bitmap,
                  degrees = rotateDegrees,
                  flipHorizontal = flipHorizontal,
                  flipVertical = flipVertical,
                )
                onApplyBitmapChange(rotated)
                rotateDegrees = 0f
                flipHorizontal = false
                flipVertical = false
              },
              onResetRotation = {
                rotateDegrees = 0f
                flipHorizontal = false
                flipVertical = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
            )
          }
          ImageEditorMode.TILT -> {
            TiltControls(
              tiltAngle = tiltAngle,
              horizontalTilt = horizontalTilt,
              verticalTilt = verticalTilt,
              autoCropBorders = autoCropBorders,
              onTiltAngleChange = { tiltAngle = it },
              onHorizontalTiltChange = { horizontalTilt = it },
              onVerticalTiltChange = { verticalTilt = it },
              onAutoCropBordersChange = { autoCropBorders = it },
              onApplyTilt = {
                val tilted = BitmapOperations.tilt(
                  source = bitmap,
                  tiltAngle = tiltAngle,
                  horizontalTilt = horizontalTilt,
                  verticalTilt = verticalTilt,
                  cropBorders = autoCropBorders,
                )
                onApplyBitmapChange(tilted)
                tiltAngle = 0f
                horizontalTilt = 0f
                verticalTilt = 0f
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              },
              onResetTilt = {
                tiltAngle = 0f
                horizontalTilt = 0f
                verticalTilt = 0f
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
            )
          }
          ImageEditorMode.ADJUST -> {
            AdjustControls(
              adjustments = adjustments,
              onAdjustmentsChange = { adjustments = it },
              onApplyAdjustments = {
                val adjusted = BitmapOperations.applyColorAdjustments(bitmap, adjustments)
                onApplyBitmapChange(adjusted)
                adjustments = ColorAdjustments()
              },
              onResetAdjustments = {
                adjustments = ColorAdjustments()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
            )
          }
          ImageEditorMode.DRAW -> {
            DrawControls(
              strokesCount = strokes.size,
              textCount = textAnnotations.size,
              currentColor = currentColor,
              currentStrokeWidth = currentStrokeWidth,
              isEraser = isEraser,
              onColorSelected = {
                currentColor = it
                isEraser = false
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onStrokeWidthSelected = {
                currentStrokeWidth = it
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onToggleEraser = {
                isEraser = !isEraser
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onAddTextClicked = {
                newAnnotationText = ""
                showAddTextDialog = true
              },
              onUndoStroke = {
                if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                else if (textAnnotations.isNotEmpty()) textAnnotations.removeAt(textAnnotations.lastIndex)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onClearStrokes = {
                strokes.clear()
                textAnnotations.clear()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onApplyDrawing = {
                var composited = bitmap
                if (strokes.isNotEmpty()) {
                  composited = BitmapOperations.renderStrokes(composited, strokes)
                  strokes.clear()
                }
                if (textAnnotations.isNotEmpty()) {
                  composited = BitmapOperations.renderAnnotations(composited, textAnnotations)
                  textAnnotations.clear()
                }
                onApplyBitmapChange(composited)
              },
            )
          }
          ImageEditorMode.DATA -> {
            ImageDataControls(
              bitmap = bitmap,
              metadata = metadata,
              originalMetadata = originalMetadata,
              committedMetadata = committedMetadata,
              onMetadataChange = onMetadataChange,
              onClearMetadata = {
                onMetadataChange(ImageMetadata())
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onResetMetadata = {
                onMetadataChange(originalMetadata)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              },
              onApplyMetadata = {
                onApplyMetadataChange(metadata.sanitized())
              },
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Bottom Mode Selector: Crop, Rotate, Tilt, Adjust, Draw, Data
    ModeSelectorRow(
      activeMode = activeMode,
      onModeSelected = onModeSelected,
      hasDataEdits = metadata.sanitized() != originalMetadata.sanitized() ||
        committedMetadata.sanitized() != originalMetadata.sanitized(),
    )
  }

  // Dialog to add text annotation
  if (showAddTextDialog) {
    AlertDialog(
      onDismissRequest = { showAddTextDialog = false },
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
              imageVector = Icons.Default.TextFields,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
          Column {
            Text(
              text = "Add Text Caption",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Place a text overlay onto the canvas",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      text = {
        Column {
          OutlinedTextField(
            value = newAnnotationText,
            onValueChange = { newAnnotationText = it },
            label = { Text("Text") },
            placeholder = { Text("Enter caption...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (newAnnotationText.isNotBlank()) {
              textAnnotations.add(
                ImageTextAnnotation(
                  text = newAnnotationText.trim(),
                  color = currentColor,
                  xRatio = 0.5f,
                  yRatio = 0.5f,
                ),
              )
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            showAddTextDialog = false
          },
          shape = CircleShape,
        ) {
          Text("Add")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showAddTextDialog = false },
          shape = CircleShape,
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

/**
 * Bottom horizontally scrollable pill row to toggle between Crop, Rotate, Tilt, Adjust, Draw, Data.
 */
@Composable
fun ModeSelectorRow(
  activeMode: ImageEditorMode,
  onModeSelected: (ImageEditorMode) -> Unit,
  modifier: Modifier = Modifier,
  hasDataEdits: Boolean = false,
) {
  val modes = ImageEditorMode.entries
  val hexagonEnabled = currentHexagonIconButtons()
  val outerSelectorShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(24.dp)
  val innerTabShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(20.dp)
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 6.dp)
      .testTag("mode_selector_row"),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = outerSelectorShape,
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
      modifier = Modifier.testTag("image_mode_selector"),
    ) {
      Row(
        modifier = Modifier
          .horizontalScroll(rememberScrollState())
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        modes.forEach { mode ->
          val selected = activeMode == mode
          val hasEdits = mode == ImageEditorMode.DATA && hasDataEdits
          val icon = when (mode) {
            ImageEditorMode.CROP -> Icons.Default.Crop
            ImageEditorMode.ROTATE -> Icons.AutoMirrored.Filled.RotateRight
            ImageEditorMode.TILT -> Icons.Default.Straighten
            ImageEditorMode.ADJUST -> Icons.Default.Tune
            ImageEditorMode.DRAW -> Icons.Default.Brush
            ImageEditorMode.DATA -> Icons.Default.Info
          }
          Surface(
            shape = innerTabShape,
            color = if (selected) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              Color.Transparent
            },
            modifier = Modifier
              .clip(innerTabShape)
              .clickable { onModeSelected(mode) }
              .testTag("image_editor_mode_${mode.name.lowercase(Locale.ROOT)}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = if (hasEdits) "${mode.label}•" else mode.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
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
fun ImageDataControls(
  bitmap: Bitmap,
  metadata: ImageMetadata,
  originalMetadata: ImageMetadata,
  committedMetadata: ImageMetadata,
  onMetadataChange: (ImageMetadata) -> Unit,
  onClearMetadata: () -> Unit,
  onResetMetadata: () -> Unit,
  onApplyMetadata: () -> Unit,
) {
  val hasUncommittedMetadata = metadata.sanitized() != committedMetadata.sanitized()
  val canResetToOriginal = metadata.sanitized() != originalMetadata.sanitized()
  val canClear = !metadata.isEmpty

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("image_metadata_panel"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 175.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = metadata.title,
          onValueChange = { onMetadataChange(metadata.copy(title = it)) },
          label = { Text("Title / Caption", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_title_input"),
        )
        OutlinedTextField(
          value = metadata.artist,
          onValueChange = { onMetadataChange(metadata.copy(artist = it)) },
          label = { Text("Author / Artist", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_artist_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = metadata.copyright,
          onValueChange = { onMetadataChange(metadata.copy(copyright = it)) },
          label = { Text("Copyright", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_copyright_input"),
        )
        OutlinedTextField(
          value = metadata.dateTaken,
          onValueChange = { onMetadataChange(metadata.copy(dateTaken = it)) },
          label = { Text("Date Taken", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_date_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = metadata.cameraMake,
          onValueChange = { onMetadataChange(metadata.copy(cameraMake = it)) },
          label = { Text("Camera Make", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_make_input"),
        )
        OutlinedTextField(
          value = metadata.cameraModel,
          onValueChange = { onMetadataChange(metadata.copy(cameraModel = it)) },
          label = { Text("Camera Model", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_model_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = metadata.software,
          onValueChange = { onMetadataChange(metadata.copy(software = it)) },
          label = { Text("Software", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_software_input"),
        )
        OutlinedTextField(
          value = metadata.location,
          onValueChange = { onMetadataChange(metadata.copy(location = it)) },
          label = { Text("Location (Lat, Lon)", style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodySmall,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("image_metadata_location_input"),
        )
      }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${bitmap.width}×${bitmap.height} px • EXIF",
          style = MaterialTheme.typography.labelSmall,
          fontFamily = FontFamily.Monospace,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = onClearMetadata,
          enabled = canClear,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .height(34.dp)
            .testTag("image_metadata_clear_button"),
        ) {
          Text(
            text = "Clear",
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onResetMetadata,
          enabled = canResetToOriginal,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier
            .height(34.dp)
            .testTag("image_metadata_reset_button"),
        ) {
          Text(
            text = "Reset",
            style = MaterialTheme.typography.labelSmall,
          )
        }

        Button(
          onClick = onApplyMetadata,
          enabled = hasUncommittedMetadata,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          modifier = Modifier
            .height(34.dp)
            .testTag("image_metadata_apply_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Apply",
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
    }
  }
}

// -------------------------------------------------------------
// Crop Overlay & Controls
// -------------------------------------------------------------

@Composable
fun CropOverlay(
  cropRect: NormalizedRect,
  onCropRectChange: (NormalizedRect) -> Unit,
  containerSize: Size,
  lockedAspectRatio: Float? = null,
  imageWidth: Float = 1f,
  imageHeight: Float = 1f,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var activeHandle by remember { mutableStateOf<CropHandle?>(null) }
  val primaryColor = MaterialTheme.colorScheme.primary

  val currentCropRect by rememberUpdatedState(cropRect)
  val currentOnCropChange by rememberUpdatedState(onCropRectChange)

  Box(
    modifier = modifier
      .fillMaxSize()
      .pointerInput(containerSize.width, containerSize.height, lockedAspectRatio) {
        var dragStartRect = NormalizedRect()
        var accumulatedDeltaX = 0f
        var accumulatedDeltaY = 0f

        detectDragGestures(
          onDragStart = { offset ->
            if (containerSize.width > 0f && containerSize.height > 0f) {
              dragStartRect = currentCropRect
              accumulatedDeltaX = 0f
              accumulatedDeltaY = 0f
              activeHandle = hitTestCropHandle(
                touchX = offset.x,
                touchY = offset.y,
                cropRect = currentCropRect,
                containerWidth = containerSize.width,
                containerHeight = containerSize.height,
                cornerThresholdPx = 64.dp.toPx(),
                edgeThresholdPx = 48.dp.toPx(),
              )
              if (activeHandle != null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            }
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val handle = activeHandle ?: return@detectDragGestures
            if (containerSize.width > 0f && containerSize.height > 0f) {
              accumulatedDeltaX += dragAmount.x / containerSize.width
              accumulatedDeltaY += dragAmount.y / containerSize.height
              val updated = updateCropWithHandle(
                rect = dragStartRect,
                handle = handle,
                deltaX = accumulatedDeltaX,
                deltaY = accumulatedDeltaY,
                lockedAspectRatio = lockedAspectRatio,
                imageWidth = imageWidth,
                imageHeight = imageHeight,
              )
              currentOnCropChange(updated)
            }
          },
          onDragEnd = { activeHandle = null },
          onDragCancel = { activeHandle = null },
        )
      },
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val left = cropRect.left * w
      val top = cropRect.top * h
      val right = cropRect.right * w
      val bottom = cropRect.bottom * h

      // Darkened scrim around crop area
      val scrim = Color.Black.copy(alpha = 0.55f)
      drawRect(scrim, Offset.Zero, Size(w, top))
      drawRect(scrim, Offset(0f, bottom), Size(w, h - bottom))
      drawRect(scrim, Offset(0f, top), Size(left, bottom - top))
      drawRect(scrim, Offset(right, top), Size(w - right, bottom - top))

      // Crop rectangle border (highlighted if active)
      val isBorderActive = activeHandle != null
      drawRect(
        color = if (isBorderActive) primaryColor else primaryColor.copy(alpha = 0.85f),
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        style = Stroke(width = if (isBorderActive) 3.5.dp.toPx() else 2.5.dp.toPx()),
      )

      // Rule of thirds grid lines
      val stepX = (right - left) / 3f
      val stepY = (bottom - top) / 3f
      val gridColor = Color.White.copy(alpha = if (isBorderActive) 0.65f else 0.4f)
      val gridStroke = Stroke(width = 1.dp.toPx())

      drawLine(gridColor, Offset(left + stepX, top), Offset(left + stepX, bottom), gridStroke.width)
      drawLine(gridColor, Offset(left + 2 * stepX, top), Offset(left + 2 * stepX, bottom), gridStroke.width)
      drawLine(gridColor, Offset(left, top + stepY), Offset(right, top + stepY), gridStroke.width)
      drawLine(gridColor, Offset(left, top + 2 * stepY), Offset(right, top + 2 * stepY), gridStroke.width)

      // Corner L-brackets
      val handleLen = 24.dp.toPx()
      val cornerStrokeWidth = 4.5.dp.toPx()

      fun drawCorner(x: Float, y: Float, dx: Float, dy: Float, isHighlighted: Boolean) {
        val color = if (isHighlighted) Color.White else primaryColor
        val stroke = if (isHighlighted) cornerStrokeWidth + 1.5.dp.toPx() else cornerStrokeWidth
        val path = Path().apply {
          moveTo(x + dx, y)
          lineTo(x, y)
          lineTo(x, y + dy)
        }
        drawPath(
          path = path,
          color = color,
          style = Stroke(
            width = stroke,
            cap = StrokeCap.Round,
            join = StrokeJoin.Miter,
          ),
        )
      }

      drawCorner(left, top, handleLen, handleLen, activeHandle == CropHandle.TOP_LEFT)
      drawCorner(right, top, -handleLen, handleLen, activeHandle == CropHandle.TOP_RIGHT)
      drawCorner(left, bottom, handleLen, -handleLen, activeHandle == CropHandle.BOTTOM_LEFT)
      drawCorner(right, bottom, -handleLen, -handleLen, activeHandle == CropHandle.BOTTOM_RIGHT)

      // Edge grab handles (pills) for Top, Bottom, Left, Right
      val pillLength = 36.dp.toPx()
      val pillThickness = 5.5.dp.toPx()

      fun drawEdgePill(
        centerX: Float,
        centerY: Float,
        isVertical: Boolean,
        isHighlighted: Boolean,
      ) {
        val pillColor = if (isHighlighted) Color.White else primaryColor
        val length = if (isHighlighted) pillLength + 8.dp.toPx() else pillLength
        val thickness = if (isHighlighted) pillThickness + 2.dp.toPx() else pillThickness
        val radius = CornerRadius(thickness / 2f, thickness / 2f)

        val pillOffset = if (isVertical) {
          Offset(centerX - thickness / 2f, centerY - length / 2f)
        } else {
          Offset(centerX - length / 2f, centerY - thickness / 2f)
        }
        val pillSize = if (isVertical) Size(thickness, length) else Size(length, thickness)

        drawRoundRect(
          color = Color.Black.copy(alpha = 0.4f),
          topLeft = pillOffset + Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
          size = pillSize,
          cornerRadius = radius,
        )
        drawRoundRect(
          color = pillColor,
          topLeft = pillOffset,
          size = pillSize,
          cornerRadius = radius,
        )
      }

      drawEdgePill((left + right) / 2f, top, isVertical = false, isHighlighted = activeHandle == CropHandle.TOP)
      drawEdgePill((left + right) / 2f, bottom, isVertical = false, isHighlighted = activeHandle == CropHandle.BOTTOM)
      drawEdgePill(left, (top + bottom) / 2f, isVertical = true, isHighlighted = activeHandle == CropHandle.LEFT)
      drawEdgePill(right, (top + bottom) / 2f, isVertical = true, isHighlighted = activeHandle == CropHandle.RIGHT)
    }
  }
}

@Composable
fun CropControls(
  selectedAspect: AspectRatioPreset,
  isVertical: Boolean = false,
  onAspectSelected: (AspectRatioPreset) -> Unit,
  onSwapAspectRatio: () -> Unit = {},
  onApplyCrop: () -> Unit,
  onResetCrop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AspectRatioPreset.entries.forEach { preset ->
        FilterChip(
          selected = selectedAspect == preset,
          onClick = { onAspectSelected(preset) },
          label = { Text(preset.label, style = MaterialTheme.typography.bodySmall) },
          shape = CircleShape,
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalIconToggleButton(
        checked = isVertical,
        onCheckedChange = { onSwapAspectRatio() },
        modifier = Modifier
          .size(40.dp)
          .testTag("crop_aspect_swap_toggle"),
      ) {
        Icon(
          imageVector = if (isVertical) Icons.Default.CropPortrait else Icons.Default.CropLandscape,
          contentDescription = if (isVertical) "Swap to horizontal aspect ratio" else "Swap to vertical aspect ratio",
          modifier = Modifier.size(20.dp),
        )
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onResetCrop,
          shape = CircleShape,
          modifier = Modifier.testTag("crop_reset_button"),
        ) {
          Text("Reset")
        }
        Button(
          onClick = onApplyCrop,
          shape = CircleShape,
          modifier = Modifier.testTag("crop_apply_button"),
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Apply Crop")
        }
      }
    }
  }
}

// -------------------------------------------------------------
// Slim Dot Slider
// -------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlimDotSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  onValueChangeFinished: (() -> Unit)? = null,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  steps: Int = 0,
  enabled: Boolean = true,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  val sliderColors = SliderDefaults.colors(
    thumbColor = accentColor,
    activeTrackColor = accentColor,
    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
  )
  Slider(
    value = value,
    onValueChange = onValueChange,
    onValueChangeFinished = onValueChangeFinished,
    modifier = modifier,
    valueRange = valueRange,
    steps = steps,
    enabled = enabled,
    colors = sliderColors,
    thumb = {
      Box(
        modifier = Modifier
          .size(16.dp)
          .shadow(2.dp, CircleShape)
          .background(accentColor, CircleShape),
      )
    },
    track = { sliderState ->
      SliderDefaults.Track(
        sliderState = sliderState,
        modifier = Modifier.height(4.dp),
        colors = sliderColors,
      )
    },
  )
}

// -------------------------------------------------------------
// Rotate Controls
// -------------------------------------------------------------

@Composable
fun RotateControls(
  degrees: Float,
  onDegreesChange: (Float) -> Unit,
  onRotateBy: (Float) -> Unit,
  onToggleFlipH: () -> Unit,
  onToggleFlipV: () -> Unit,
  onApplyRotation: () -> Unit,
  onResetRotation: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalIconButton(
        onClick = { onRotateBy(-90f) },
        modifier = Modifier.testTag("rotate_ccw_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotate 90 CCW")
      }
      FilledTonalIconButton(
        onClick = { onRotateBy(90f) },
        modifier = Modifier.testTag("rotate_cw_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate 90 CW")
      }
      FilledTonalIconButton(
        onClick = { onRotateBy(180f) },
        modifier = Modifier.testTag("rotate_180_button"),
      ) {
        Icon(Icons.Default.Refresh, contentDescription = "Rotate 180")
      }
      FilledTonalIconButton(
        onClick = onToggleFlipH,
        modifier = Modifier.testTag("flip_h_button"),
      ) {
        Icon(Icons.Default.Flip, contentDescription = "Flip Horizontally")
      }
      FilledTonalIconButton(
        onClick = onToggleFlipV,
        modifier = Modifier.testTag("flip_v_button"),
      ) {
        Icon(Icons.Default.SwapVert, contentDescription = "Flip Vertically")
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${degrees.roundToInt()}°",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.width(48.dp),
      )
      SlimDotSlider(
        value = degrees,
        onValueChange = onDegreesChange,
        valueRange = -180f..180f,
        modifier = Modifier
          .weight(1f)
          .testTag("rotate_slider"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(onClick = onResetRotation) {
        Text("Reset")
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = onApplyRotation,
        modifier = Modifier.testTag("rotate_apply_button"),
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Apply Rotation")
      }
    }
  }
}

// -------------------------------------------------------------
// Tilt Controls & Grid Overlay
// -------------------------------------------------------------

@Composable
fun TiltAlignmentGridOverlay(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.fillMaxSize()) {
    val stepX = size.width / 4f
    val stepY = size.height / 4f
    val gridColor = Color.White.copy(alpha = 0.3f)
    for (i in 1..3) {
      drawLine(gridColor, Offset(stepX * i, 0f), Offset(stepX * i, size.height), 1.dp.toPx())
      drawLine(gridColor, Offset(0f, stepY * i), Offset(size.width, stepY * i), 1.dp.toPx())
    }
  }
}

@Composable
fun TiltControls(
  tiltAngle: Float,
  horizontalTilt: Float,
  verticalTilt: Float,
  autoCropBorders: Boolean,
  onTiltAngleChange: (Float) -> Unit,
  onHorizontalTiltChange: (Float) -> Unit,
  onVerticalTiltChange: (Float) -> Unit,
  onAutoCropBordersChange: (Boolean) -> Unit,
  onApplyTilt: () -> Unit,
  onResetTilt: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current

  Column(modifier = modifier.fillMaxWidth()) {
    // 1. Straighten Angle
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Angle: ${"%.1f".format(tiltAngle)}°",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.width(96.dp),
      )
      SlimDotSlider(
        value = tiltAngle,
        onValueChange = onTiltAngleChange,
        valueRange = -45f..45f,
        modifier = Modifier
          .weight(1f)
          .testTag("tilt_angle_slider"),
      )
      if (tiltAngle != 0f) {
        IconButton(
          onClick = {
            onTiltAngleChange(0f)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          },
          modifier = Modifier.size(28.dp),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Zero angle", modifier = Modifier.size(16.dp))
        }
      }
    }

    // 2. Horizontal Perspective Tilt
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "H-Tilt: ${"%.1f".format(horizontalTilt)}°",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.width(96.dp),
      )
      SlimDotSlider(
        value = horizontalTilt,
        onValueChange = onHorizontalTiltChange,
        valueRange = -30f..30f,
        modifier = Modifier
          .weight(1f)
          .testTag("tilt_skew_x_slider"),
      )
      if (horizontalTilt != 0f) {
        IconButton(
          onClick = {
            onHorizontalTiltChange(0f)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          },
          modifier = Modifier.size(28.dp),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Zero horizontal tilt", modifier = Modifier.size(16.dp))
        }
      }
    }

    // 3. Vertical Perspective Tilt
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "V-Tilt: ${"%.1f".format(verticalTilt)}°",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.width(96.dp),
      )
      SlimDotSlider(
        value = verticalTilt,
        onValueChange = onVerticalTiltChange,
        valueRange = -30f..30f,
        modifier = Modifier
          .weight(1f)
          .testTag("tilt_skew_y_slider"),
      )
      if (verticalTilt != 0f) {
        IconButton(
          onClick = {
            onVerticalTiltChange(0f)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          },
          modifier = Modifier.size(28.dp),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Zero vertical tilt", modifier = Modifier.size(16.dp))
        }
      }
    }

    // 4. Auto-crop toggle and Action Buttons
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onAutoCropBordersChange(!autoCropBorders) },
      ) {
        Checkbox(
          checked = autoCropBorders,
          onCheckedChange = onAutoCropBordersChange,
          modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Auto-crop borders", style = MaterialTheme.typography.bodySmall)
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onResetTilt) {
          Text("Reset")
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = onApplyTilt,
          modifier = Modifier.testTag("tilt_apply_button"),
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Apply Tilt")
        }
      }
    }
  }
}

// -------------------------------------------------------------
// Color Adjustments Controls
// -------------------------------------------------------------

@Composable
fun AdjustControls(
  adjustments: ColorAdjustments,
  onAdjustmentsChange: (ColorAdjustments) -> Unit,
  onApplyAdjustments: () -> Unit,
  onResetAdjustments: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    // Quick filter presets
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterPreset.entries.forEach { preset ->
        FilterChip(
          selected = adjustments.filterPreset == preset,
          onClick = { onAdjustmentsChange(adjustments.copy(filterPreset = preset)) },
          label = { Text(preset.label, style = MaterialTheme.typography.bodySmall) },
          shape = CircleShape,
        )
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // Brightness
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "Brightness: ${adjustments.brightness.roundToInt()}",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.width(110.dp),
      )
      SlimDotSlider(
        value = adjustments.brightness,
        onValueChange = { onAdjustmentsChange(adjustments.copy(brightness = it)) },
        valueRange = -80f..80f,
        modifier = Modifier.weight(1f),
      )
    }

    // Contrast
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "Contrast: ${"%.2f".format(adjustments.contrast)}",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.width(110.dp),
      )
      SlimDotSlider(
        value = adjustments.contrast,
        onValueChange = { onAdjustmentsChange(adjustments.copy(contrast = it)) },
        valueRange = 0.5f..1.5f,
        modifier = Modifier.weight(1f),
      )
    }

    // Saturation
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "Saturation: ${"%.2f".format(adjustments.saturation)}",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.width(110.dp),
      )
      SlimDotSlider(
        value = adjustments.saturation,
        onValueChange = { onAdjustmentsChange(adjustments.copy(saturation = it)) },
        valueRange = 0f..2f,
        modifier = Modifier.weight(1f),
      )
    }

    // Actions
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = onResetAdjustments,
        shape = CircleShape,
      ) {
        Text("Reset")
      }
      Spacer(modifier = Modifier.width(8.dp))
      Button(
        onClick = onApplyAdjustments,
        shape = CircleShape,
        modifier = Modifier.testTag("adjust_apply_button"),
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Apply Filter")
      }
    }
  }
}

// -------------------------------------------------------------
// Drawing Canvas Overlay & Controls
// -------------------------------------------------------------

@Composable
fun DrawingCanvasOverlay(
  strokes: MutableList<ImageDrawingStroke>,
  textAnnotations: MutableList<ImageTextAnnotation>,
  currentColor: Color,
  currentStrokeWidth: Float,
  isEraser: Boolean,
  bitmapWidth: Int,
  bitmapHeight: Int,
  modifier: Modifier = Modifier,
) {
  var inProgressPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
  var draggingAnnotationIndex by remember { mutableStateOf<Int?>(null) }
  val effectiveStrokeWidth = if (isEraser) currentStrokeWidth * 2.5f else currentStrokeWidth

  Box(
    modifier = modifier
      .fillMaxSize()
      .pointerInput(bitmapWidth, bitmapHeight, currentColor, effectiveStrokeWidth, isEraser) {
        detectTapGestures { offset ->
          if (size.width > 0 && size.height > 0) {
            val normX = (offset.x / size.width).coerceIn(0f, 1f)
            val normY = (offset.y / size.height).coerceIn(0f, 1f)
            val touchedTextIdx = textAnnotations.indexOfLast { ann ->
              kotlin.math.abs(ann.xRatio - normX) < 0.12f && kotlin.math.abs(ann.yRatio - normY) < 0.08f
            }
            if (isEraser && touchedTextIdx != -1) {
              textAnnotations.removeAt(touchedTextIdx)
            } else if (touchedTextIdx == -1) {
              val bmX = normX * bitmapWidth
              val bmY = normY * bitmapHeight
              strokes.add(
                ImageDrawingStroke(
                  points = listOf(Offset(bmX, bmY)),
                  color = currentColor,
                  strokeWidth = effectiveStrokeWidth,
                  isEraser = isEraser,
                ),
              )
            }
          }
        }
      }
      .pointerInput(bitmapWidth, bitmapHeight, currentColor, effectiveStrokeWidth, isEraser) {
        detectDragGestures(
          onDragStart = { offset ->
            if (size.width > 0 && size.height > 0) {
              val normX = (offset.x / size.width).coerceIn(0f, 1f)
              val normY = (offset.y / size.height).coerceIn(0f, 1f)

              // Check if user is grabbing an existing text annotation (or erasing it in eraser mode)
              val touchedTextIdx = textAnnotations.indexOfLast { ann ->
                kotlin.math.abs(ann.xRatio - normX) < 0.12f && kotlin.math.abs(ann.yRatio - normY) < 0.08f
              }

              if (!isEraser && touchedTextIdx != -1) {
                draggingAnnotationIndex = touchedTextIdx
              } else {
                if (isEraser && touchedTextIdx != -1) {
                  textAnnotations.removeAt(touchedTextIdx)
                }
                val bmX = normX * bitmapWidth
                val bmY = normY * bitmapHeight
                inProgressPoints = listOf(Offset(bmX, bmY))
              }
            }
          },
          onDrag = { change, _ ->
            change.consume()
            if (size.width > 0 && size.height > 0) {
              val annIdx = draggingAnnotationIndex
              if (annIdx != null && annIdx in textAnnotations.indices) {
                val normX = (change.position.x / size.width).coerceIn(0.05f, 0.95f)
                val normY = (change.position.y / size.height).coerceIn(0.05f, 0.95f)
                val current = textAnnotations[annIdx]
                textAnnotations[annIdx] = current.copy(xRatio = normX, yRatio = normY)
              } else {
                val normX = (change.position.x / size.width).coerceIn(0f, 1f)
                val normY = (change.position.y / size.height).coerceIn(0f, 1f)
                if (isEraser && textAnnotations.isNotEmpty()) {
                  textAnnotations.removeAll { ann ->
                    kotlin.math.abs(ann.xRatio - normX) < 0.10f && kotlin.math.abs(ann.yRatio - normY) < 0.06f
                  }
                }
                val bmX = normX * bitmapWidth
                val bmY = normY * bitmapHeight
                inProgressPoints = inProgressPoints + Offset(bmX, bmY)
              }
            }
          },
          onDragEnd = {
            draggingAnnotationIndex = null
            if (inProgressPoints.isNotEmpty()) {
              strokes.add(
                ImageDrawingStroke(
                  points = inProgressPoints,
                  color = currentColor,
                  strokeWidth = effectiveStrokeWidth,
                  isEraser = isEraser,
                ),
              )
              inProgressPoints = emptyList()
            }
          },
          onDragCancel = {
            draggingAnnotationIndex = null
            inProgressPoints = emptyList()
          },
        )
      },
  ) {
    // Offscreen compositing layer so BlendMode.Clear erases drawn strokes to reveal the underlying photo
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
          compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
      if (bitmapWidth <= 0 || bitmapHeight <= 0) return@Canvas
      val scaleX = size.width / bitmapWidth.toFloat()
      val scaleY = size.height / bitmapHeight.toFloat()

      fun drawStrokeList(strokeList: List<ImageDrawingStroke>) {
        strokeList.forEach { stroke ->
          val drawColor = if (stroke.isEraser) Color.Transparent else stroke.color
          val blendMode = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver

          if (stroke.points.size < 2) {
            stroke.points.firstOrNull()?.let { p ->
              drawCircle(
                color = drawColor,
                radius = (stroke.strokeWidth * scaleX) / 2f,
                center = Offset(p.x * scaleX, p.y * scaleY),
                blendMode = blendMode,
              )
            }
            return@forEach
          }

          val path = Path()
          path.moveTo(stroke.points[0].x * scaleX, stroke.points[0].y * scaleY)
          for (i in 1 until stroke.points.size) {
            val prev = stroke.points[i - 1]
            val curr = stroke.points[i]
            val midX = ((prev.x + curr.x) / 2f) * scaleX
            val midY = ((prev.y + curr.y) / 2f) * scaleY
            path.quadraticTo(prev.x * scaleX, prev.y * scaleY, midX, midY)
          }
          val last = stroke.points.last()
          path.lineTo(last.x * scaleX, last.y * scaleY)

          drawPath(
            path = path,
            color = drawColor,
            style = Stroke(
              width = stroke.strokeWidth * scaleX,
              cap = StrokeCap.Round,
              join = StrokeJoin.Round,
            ),
            blendMode = blendMode,
          )
        }
      }

      drawStrokeList(strokes)
      if (inProgressPoints.isNotEmpty()) {
        drawStrokeList(
          listOf(
            ImageDrawingStroke(
              points = inProgressPoints,
              color = currentColor,
              strokeWidth = effectiveStrokeWidth,
              isEraser = isEraser,
            ),
          ),
        )
        if (isEraser) {
          val tip = inProgressPoints.last()
          val tipCenter = Offset(tip.x * scaleX, tip.y * scaleY)
          val radius = (effectiveStrokeWidth * scaleX) / 2f
          drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = radius,
            center = tipCenter,
            style = Stroke(width = 2.dp.toPx()),
          )
          drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius,
            center = tipCenter,
            style = Stroke(width = 1.dp.toPx()),
          )
        }
      }

      // Draw text annotations on canvas
      textAnnotations.forEach { ann ->
        val textPaint = android.graphics.Paint().apply {
          isAntiAlias = true
          color = ann.color.toArgb()
          textSize = annotationTextSizePx(ann.fontSizeSp, size.height)
          textAlign = android.graphics.Paint.Align.CENTER
          isFakeBoldText = true
        }

        val posX = ann.xRatio * size.width
        val posY = ann.yRatio * size.height

        if (ann.hasBackground) {
          val bounds = android.graphics.Rect()
          textPaint.getTextBounds(ann.text, 0, ann.text.length, bounds)
          val pad = ANNOTATION_PADDING_UNITS * annotationScaleForHeight(size.height)
          val bgPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(160, 0, 0, 0)
          }
          val bgRect = RectF(
            posX - bounds.width() / 2f - pad,
            posY - bounds.height() - pad,
            posX + bounds.width() / 2f + pad,
            posY + pad,
          )
          drawContext.canvas.nativeCanvas.drawRoundRect(bgRect, pad, pad, bgPaint)
        }

        drawContext.canvas.nativeCanvas.drawText(ann.text, posX, posY, textPaint)
      }
    }
  }
}

@Composable
fun DrawControls(
  strokesCount: Int,
  textCount: Int,
  currentColor: Color,
  currentStrokeWidth: Float,
  isEraser: Boolean,
  onColorSelected: (Color) -> Unit,
  onStrokeWidthSelected: (Float) -> Unit,
  onToggleEraser: () -> Unit,
  onAddTextClicked: () -> Unit,
  onUndoStroke: () -> Unit,
  onClearStrokes: () -> Unit,
  onApplyDrawing: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = listOf(
    Color.Red,
    Color(0xFFFF9800),
    Color(0xFFFFEB3B),
    Color(0xFF4CAF50),
    Color(0xFF00BCD4),
    Color(0xFF2196F3),
    Color(0xFF9C27B0),
    Color.Black,
    Color.White,
  )

  Column(modifier = modifier.fillMaxWidth()) {
    // Bar 1: Color selection
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      colors.forEach { color ->
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .border(
              width = if (currentColor == color && !isEraser) 3.dp else 1.dp,
              color = if (currentColor == color && !isEraser) {
                MaterialTheme.colorScheme.primary
              } else {
                Color.Gray.copy(alpha = 0.5f)
              },
              shape = CircleShape,
            )
            .clickable { onColorSelected(color) },
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Bar 2: Line width & tool selection
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val strokeOptions = listOf(4f to "Thin", 12f to "Med", 24f to "Thick")
      val currentOption = strokeOptions.firstOrNull { it.first == currentStrokeWidth } ?: strokeOptions[1]

      FilterChip(
        selected = !isEraser,
        onClick = {
          val currentIndex = strokeOptions.indexOfFirst { it.first == currentStrokeWidth }
          val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % strokeOptions.size
          onStrokeWidthSelected(strokeOptions[nextIndex].first)
        },
        label = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier.size(12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier = Modifier
                  .size(
                    when (currentOption.first) {
                      4f -> 4.dp
                      24f -> 10.dp
                      else -> 7.dp
                    },
                  )
                  .background(
                    color = if (!isEraser) {
                      MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    shape = CircleShape,
                  ),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
              modifier = Modifier.width(36.dp),
              contentAlignment = Alignment.CenterStart,
            ) {
              Text(
                currentOption.second,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
              )
            }
          }
        },
        shape = CircleShape,
        modifier = Modifier.testTag("draw_stroke_width_toggle"),
      )

      FilterChip(
        selected = isEraser,
        onClick = onToggleEraser,
        label = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              painter = painterResource(id = R.drawable.ic_eraser),
              contentDescription = null,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Eraser", style = MaterialTheme.typography.labelSmall)
          }
        },
        shape = CircleShape,
        modifier = Modifier.testTag("draw_eraser_toggle"),
      )

      FilterChip(
        selected = false,
        onClick = onAddTextClicked,
        label = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Text", style = MaterialTheme.typography.labelSmall)
          }
        },
        shape = CircleShape,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row {
        IconButton(
          onClick = onUndoStroke,
          enabled = strokesCount > 0 || textCount > 0,
        ) {
          Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke or text")
        }
        IconButton(
          onClick = onClearStrokes,
          enabled = strokesCount > 0 || textCount > 0,
        ) {
          Icon(Icons.Default.Clear, contentDescription = "Clear all strokes and text")
        }
      }

      Button(
        onClick = onApplyDrawing,
        enabled = strokesCount > 0 || textCount > 0,
        shape = CircleShape,
        modifier = Modifier.testTag("draw_apply_button"),
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Apply Drawing")
      }
    }
  }
}

// -------------------------------------------------------------
// Image Loading, Saving & Sharing Helpers
// -------------------------------------------------------------

fun decodeBitmapFromFile(file: File, maxDimension: Int = 2048): Bitmap? {
  if (!file.exists() || !file.isFile) return null
  return try {
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, boundsOptions)

    val sampleSize = calculateInSampleSize(
      boundsOptions.outWidth,
      boundsOptions.outHeight,
      maxDimension,
    )

    val decodeOptions = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }

    val original = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return null

    // Apply the full EXIF orientation set (rotations, mirrors, transpose/transverse).
    val oriented = GalleryEngine.applyExifOrientationIfNeeded(file, original)
    if (oriented !== original && !original.isRecycled) original.recycle()
    oriented
  } catch (_: Exception) {
    null
  }
}

fun decodeBitmapFromUri(context: Context, uri: Uri, maxDimension: Int = 2048): Bitmap? {
  return try {
    // 1. Safe downsampling: read dimensions first
    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, boundsOptions)
    }

    val sampleSize = calculateInSampleSize(
      boundsOptions.outWidth,
      boundsOptions.outHeight,
      maxDimension,
    )

    // 2. Decode with sample size to prevent OOM
    val decodeOptions = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }

    val original = context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: return null

    // 3. Apply the full EXIF orientation set (rotations, mirrors, transpose/transverse)
    val oriented = try {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        GalleryEngine.applyExifOrientationIfNeeded(stream, original)
      } ?: original
    } catch (_: Exception) {
      original
    }
    if (oriented !== original && !original.isRecycled) original.recycle()
    oriented
  } catch (e: Exception) {
    e.printStackTrace()
    null
  }
}

fun saveEditedBitmapToOriginalLocation(
  context: Context,
  bitmap: Bitmap,
  sourceFile: File?,
  sourceFileName: String = sourceFile?.name ?: "image.png",
  metadata: ImageMetadata = ImageMetadata(),
): File? {
  val cleanMeta = metadata.sanitized()
  val rawExt = sourceFile?.extension?.takeIf { it.isNotBlank() }
    ?: sourceFileName.substringAfterLast('.', "").takeIf { it.isNotBlank() }
    ?: "png"
  val targetFormat = ConvertibleFormat.fromExtension(rawExt)
    ?.takeIf { it.category == ConversionMediaCategory.IMAGE }
    ?: ConvertibleFormat.PNG
  val outExtension = rawExt.lowercase(Locale.ROOT).takeIf {
    it in targetFormat.allExtensions
  } ?: targetFormat.extension

  val desiredStem = FileConverterEngine.extractFileStem(sourceFile?.name ?: sourceFileName)
  val targetDir = sourceFile?.parentFile?.takeIf { (it.exists() || it.mkdirs()) && it.canWrite() }
    ?: run {
      val root = FileManagerEngine.getUserRootDirectory()
      val picturesDir = File(root, "Pictures/Toolbox")
      if ((picturesDir.exists() || picturesDir.mkdirs()) && picturesDir.canWrite()) {
        picturesDir
      } else {
        File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir, "Toolbox").apply {
          mkdirs()
        }
      }
    }

  val outputFile = FileConverterEngine.resolveOutputFileWithExtension(
    outputDir = targetDir,
    desiredStem = desiredStem,
    extension = outExtension,
    sourceFile = sourceFile,
    forceEditedPostfix = sourceFile != null,
  )

  return try {
    val encoded = FileConverterEngine.encodeBitmapToFile(bitmap, outputFile, targetFormat) ||
      FileOutputStream(outputFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
    if (!encoded || !outputFile.exists() || outputFile.length() == 0L) {
      return null
    }
    if (!cleanMeta.isEmpty) {
      ImageMetadataOperations.writeImageMetadata(outputFile, cleanMeta)
    }
    try {
      MediaScannerConnection.scanFile(
        context,
        arrayOf(outputFile.absolutePath),
        arrayOf(targetFormat.mimeType),
        null,
      )
    } catch (_: Throwable) {}
    outputFile
  } catch (e: Exception) {
    e.printStackTrace()
    null
  }
}

fun saveBitmapToGallery(
  context: Context,
  bitmap: Bitmap,
  metadata: ImageMetadata = ImageMetadata(),
  sourceFile: File? = null,
  sourceFileName: String? = null,
): Uri? {
  saveEditedBitmapToOriginalLocation(
    context = context,
    bitmap = bitmap,
    sourceFile = sourceFile,
    sourceFileName = sourceFile?.name ?: sourceFileName ?: "image.png",
    metadata = metadata,
  )?.let { savedFile ->
    return Uri.fromFile(savedFile)
  }

  val cleanMeta = metadata.sanitized()
  val stem = FileConverterEngine.extractFileStem(sourceFile?.name ?: sourceFileName ?: "Toolbox")
  val nextStem = FileConverterEngine.nextEditedStem(stem)
  val filename = "$nextStem.png"
  val values = ContentValues().apply {
    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
    if (cleanMeta.title.isNotEmpty()) {
      put(MediaStore.Images.Media.DESCRIPTION, cleanMeta.title)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      put(MediaStore.Images.Media.IS_PENDING, 1)
      put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Toolbox")
    }
  }

  val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
  if (uri != null) {
    try {
      val tempStageFile = File.createTempFile("toolbox_img_save_", ".png", context.cacheDir)
      try {
        FileOutputStream(tempStageFile).use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (!cleanMeta.isEmpty) {
          ImageMetadataOperations.writeImageMetadata(tempStageFile, cleanMeta)
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
          tempStageFile.inputStream().use { input ->
            input.copyTo(out)
          }
        }
      } finally {
        tempStageFile.delete()
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
      }
      return uri
    } catch (e: Exception) {
      e.printStackTrace()
    }
  }
  return null
}

@Preview(showBackground = true)
@Composable
fun OpenFileInitialViewPreview() {
  ToolboxTheme {
    OpenFileInitialView(
      onOpenFile = {},
      onUseSample = {},
    )
  }
}

@Preview(showBackground = true)
@Composable
fun CropControlsPreview() {
  ToolboxTheme {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
      Box(modifier = Modifier.padding(8.dp)) {
        CropControls(
          selectedAspect = AspectRatioPreset.RATIO_4_3,
          isVertical = false,
          onAspectSelected = {},
          onSwapAspectRatio = {},
          onApplyCrop = {},
          onResetCrop = {},
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun CropControlsVerticalPreview() {
  ToolboxTheme {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
      Box(modifier = Modifier.padding(8.dp)) {
        CropControls(
          selectedAspect = AspectRatioPreset.RATIO_3_4,
          isVertical = true,
          onAspectSelected = {},
          onSwapAspectRatio = {},
          onApplyCrop = {},
          onResetCrop = {},
        )
      }
    }
  }
}

/**
 * Bridges previewed-but-unapplied edits (crop rect, rotation, tilt, adjustments, strokes) from
 * [ImageEditorContent] to the host screen so Save can auto-commit them and the discard-on-back
 * check can account for them.
 */
class ImageEditorPendingEditsController {
  /** True when the active mode has edits visible in the preview that are not yet applied. */
  var hasPendingEdits by mutableStateOf(false)
    internal set

  internal var commitAction: (() -> Bitmap?)? = null

  /**
   * Applies the active mode's pending edits (pushing an undo snapshot) and returns the resulting
   * bitmap, or null when nothing was pending.
   */
  fun commitPending(): Bitmap? = commitAction?.invoke()
}
