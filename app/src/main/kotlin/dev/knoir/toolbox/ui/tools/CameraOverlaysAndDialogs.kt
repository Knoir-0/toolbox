package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraExtensionCharacteristics
import android.hardware.camera2.CameraExtensionSession
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.ExtensionSessionConfiguration
import android.hardware.camera2.params.MeteringRectangle
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.media.MediaRecorder
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Range
import android.view.OrientationEventListener
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import dev.knoir.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BedtimeOff
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.knoir.toolbox.ui.theme.FilterChip
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import dev.knoir.toolbox.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.first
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Slim track slider (`4.dp` height) with a circular dot thumb (`16.dp` `CircleShape`)
 * following `DESIGN_LANGUAGE.md` Section 5.6 (`SlimDotSlider`).
 */
/**
 * Renders the selected composition grid overlay ([CameraGridOverlay]) over the viewfinder.
 */
@Composable
internal fun ViewfinderGridOverlayCanvas(
  gridOverlay: CameraGridOverlay,
  modifier: Modifier = Modifier,
) {
  val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
  val accentColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f)
  val fractions = remember(gridOverlay) { CameraEngine.getGridFractions(gridOverlay) }

  Canvas(modifier = modifier) {
    val strokePx = 1.dp.toPx()
    for (f in fractions) {
      val x = size.width * f
      val y = size.height * f
      drawLine(
        color = lineColor,
        start = Offset(x, 0f),
        end = Offset(x, size.height),
        strokeWidth = strokePx,
      )
      drawLine(
        color = lineColor,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = strokePx,
      )
    }

    if (gridOverlay == CameraGridOverlay.CROSSHAIR) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val reticleRadius = 24.dp.toPx()
      drawCircle(
        color = accentColor,
        radius = reticleRadius,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5.dp.toPx()),
      )
      drawLine(
        color = accentColor,
        start = Offset(cx - reticleRadius * 1.4f, cy),
        end = Offset(cx + reticleRadius * 1.4f, cy),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }
  }
}

internal interface CameraHardwareVideoController {
  fun startRecording(outputFile: File, deviceOrientationDegrees: Int): Boolean
  fun stopRecording(): Boolean
}

internal interface CameraHardwareStillController {
  suspend fun capturePhoto(
    useNightSight: Boolean,
    burstPlan: CameraNightBurstPlan,
    aspectRatio: CameraAspectRatio,
    residualZoom: Float,
    deviceOrientationDegrees: Int,
    displayRotationDegrees: Int,
    mirrorFront: Boolean,
    filter: CameraColorFilter,
    exposureEv: Float,
    onProgress: (Float) -> Unit,
  ): Bitmap?
}


/**
 * Dialog for configuring the Camera still photo format (JPG/PNG)
 * and front camera mirroring, styled per `DESIGN_LANGUAGE.md` 5.2.
 */
@Composable
internal fun CameraFolderAndFormatDialog(
  currentDisplayPath: String,
  currentDirectory: File,
  currentFormat: CameraPhotoFormat,
  mirrorFront: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (CameraPhotoFormat, Boolean) -> Unit,
) {
  var selectedFormat by remember { mutableStateOf(currentFormat) }
  var mirrorFrontEnabled by remember { mutableStateOf(mirrorFront) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("camera_folder_dialog"),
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
            imageVector = Icons.Default.Settings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Camera Settings",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Configure photo format and front camera options",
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
        // Context Preview Card (read-only detected default device photo directory)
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
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentDisplayPath,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${currentDirectory.absolutePath} • ${selectedFormat.shortLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Photo Format Selector Chips (JPG / PNG)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Photo Format",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            CameraPhotoFormat.entries.forEach { format ->
              val isSelected = format == selectedFormat
              FilterChip(
                selected = isSelected,
                onClick = { selectedFormat = format },
                label = { Text(format.displayName) },
                leadingIcon = if (isSelected) {
                  {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                } else null,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("camera_format_chip_${format.name}"),
              )
            }
          }
        }

        // Front Camera Mirror Toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.Flip,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Mirror Front Camera",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Flip selfies horizontally to match preview",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = mirrorFrontEnabled,
            onCheckedChange = { mirrorFrontEnabled = it },
            modifier = Modifier.testTag("mirror_front_camera_switch"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedFormat, mirrorFrontEnabled) },
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_camera_settings_button"),
      ) {
        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Save")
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

// =========================================================================
// QR Code Reader & Barcode Scanner UI Components & Dialogs
// =========================================================================

/**
 * Renders a ZXing boolean bit matrix for [content] in [format] onto a Compose [Canvas].
 */
@Composable
internal fun BarcodeBitMatrixPreviewCanvas(
  content: String,
  format: CameraBarcodeFormat,
  modifier: Modifier = Modifier,
  darkColor: Color = Color(0xFF111114),
  lightColor: Color = Color.White,
) {
  val matrix = remember(content, format) {
    CameraEngine.encodeCodeBitMatrix(
      content = content,
      format = format,
      width = if (format.is2D) 140 else 220,
      height = if (format.is2D) 140 else 80,
    )
  }

  Canvas(modifier = modifier) {
    drawRoundRect(
      color = lightColor,
      cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
      size = size,
    )
    val mat = matrix ?: return@Canvas
    val rows = mat.size
    val cols = if (rows > 0) mat[0].size else return@Canvas
    if (cols <= 0) return@Canvas

    val cellW = size.width / cols.toFloat()
    val cellH = size.height / rows.toFloat()

    for (r in 0 until rows) {
      val row = mat[r]
      val top = r * cellH
      var c = 0
      while (c < cols) {
        if (row[c]) {
          var runEnd = c + 1
          while (runEnd < cols && row[runEnd]) {
            runEnd++
          }
          drawRect(
            color = darkColor,
            topLeft = Offset(c * cellW, top),
            size = Size((runEnd - c) * cellW + 0.4f, cellH + 0.4f),
          )
          c = runEnd
        } else {
          c++
        }
      }
    }
  }
}

/**
 * Animated viewfinder reticle overlay for the QR Code Reader and Barcode Scanner.
 * Adapts its framing aspect ratio to [scanFilter] (square for QR/All, wide horizontal rectangle for 1D Barcode)
 * and renders a smooth sweeping laser scan line.
 */
@Composable
internal fun ScannerReticleOverlayCanvas(
  scanFilter: CameraScanFilter,
  hasDetectedCode: Boolean,
  modifier: Modifier = Modifier,
  topInset: Dp = 24.dp,
) {
  val bracketColor = if (hasDetectedCode) {
    MaterialTheme.colorScheme.tertiary
  } else {
    MaterialTheme.colorScheme.primary
  }

  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val minDim = size.minDimension
      val reticleW = when (scanFilter) {
        CameraScanFilter.BARCODE -> (minDim * 0.78f).coerceAtMost(size.width * 0.86f)
        else -> (minDim * 0.64f).coerceAtMost(260.dp.toPx())
      }
      val reticleH = when (scanFilter) {
        CameraScanFilter.BARCODE -> (reticleW * 0.48f).coerceAtLeast(110.dp.toPx())
        else -> reticleW
      }

      val left = (size.width - reticleW) / 2f
      val top = topInset.toPx().coerceAtMost((size.height - reticleH).coerceAtLeast(0f))
      val right = left + reticleW
      val bottom = top + reticleH

      // Subtle guide outline
      drawRoundRect(
        color = Color.White.copy(alpha = 0.24f),
        topLeft = Offset(left, top),
        size = Size(reticleW, reticleH),
        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx()),
      )

      // Corner bracket arms
      val armLen = minOf(reticleW, reticleH) * 0.22f
      val strokePx = 4.dp.toPx()

      // Top-Left bracket
      drawLine(
        color = bracketColor,
        start = Offset(left, top + armLen),
        end = Offset(left, top),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(left, top),
        end = Offset(left + armLen, top),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )

      // Top-Right bracket
      drawLine(
        color = bracketColor,
        start = Offset(right - armLen, top),
        end = Offset(right, top),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(right, top),
        end = Offset(right, top + armLen),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )

      // Bottom-Left bracket
      drawLine(
        color = bracketColor,
        start = Offset(left, bottom - armLen),
        end = Offset(left, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(left, bottom),
        end = Offset(left + armLen, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )

      // Bottom-Right bracket
      drawLine(
        color = bracketColor,
        start = Offset(right - armLen, bottom),
        end = Offset(right, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(right, bottom - armLen),
        end = Offset(right, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
    }
  }
}

/**
 * Viewfinder document reticle overlay rendered when [CameraCaptureMode.NOTE] is active.
 */
@Composable
internal fun DocumentNoteReticleOverlayCanvas(
  hasScannedDocument: Boolean,
  modifier: Modifier = Modifier,
  topInset: Dp = 24.dp,
) {
  val bracketColor = if (hasScannedDocument) {
    MaterialTheme.colorScheme.tertiary
  } else {
    MaterialTheme.colorScheme.primary
  }
  val guideLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
  val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val minDim = size.minDimension
      val docW = (minDim * 0.64f).coerceAtMost(260.dp.toPx())
      val docH = (docW * 1.25f).coerceAtMost(size.height * 0.78f)
      val left = (size.width - docW) / 2f
      val top = topInset.toPx().coerceAtMost((size.height - docH).coerceAtLeast(0f))
      val right = left + docW
      val bottom = top + docH
      val armLen = minOf(docW, docH) * 0.14f
      val strokePx = 3.5.dp.toPx()

      // Subtle document frame border
      drawRoundRect(
        color = borderColor,
        topLeft = Offset(left, top),
        size = Size(docW, docH),
        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
        style = Stroke(width = 1.dp.toPx()),
      )

      // Subtle horizontal text line guides inside the document frame
      val lineStartX = left + docW * 0.12f
      val lineEndX = right - docW * 0.12f
      for (i in 1..4) {
        val lineY = top + (docH * (0.22f + i * 0.14f))
        val endX = if (i == 4) left + docW * 0.62f else lineEndX
        drawLine(
          color = guideLineColor,
          start = Offset(lineStartX, lineY),
          end = Offset(endX, lineY),
          strokeWidth = 1.5.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      // Corner brackets
      drawLine(
        color = bracketColor,
        start = Offset(left, top + armLen),
        end = Offset(left, top),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(left, top),
        end = Offset(left + armLen, top),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )

      drawLine(
        color = bracketColor,
        start = Offset(right - armLen, top),
        end = Offset(right, top),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(right, top),
        end = Offset(right, top + armLen),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )

      drawLine(
        color = bracketColor,
        start = Offset(left, bottom - armLen),
        end = Offset(left, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(left, bottom),
        end = Offset(left + armLen, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )

      drawLine(
        color = bracketColor,
        start = Offset(right - armLen, bottom),
        end = Offset(right, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = bracketColor,
        start = Offset(right, bottom - armLen),
        end = Offset(right, bottom),
        strokeWidth = strokePx,
        cap = StrokeCap.Round,
      )
    }
  }
}

/**
 * Dynamically drawn colored bounding boxes over detected visual elements in [CameraCaptureMode.VISION] mode,
 * displaying each element's label and confidence percentage (only for tags >= 80% confidence).
 *
 * When a new detection result arrives, bounding boxes whose labels match boxes from the previous
 * detection smoothly move and resize from their previous bounds into the new ones.
 */
@Composable
internal fun VisionReticleOverlayCanvas(
  visionResult: CameraVisionAnalysisResult?,
  modifier: Modifier = Modifier,
  topInset: Dp = 16.dp,
  labelRotationDegrees: Float = 0f,
  snappedLabelRotationDegrees: Int = 0,
) {
  val targetTags = remember(visionResult) {
    CameraEngine.suppressOverlappingVisionTags(
      visionResult?.tags
        ?.filter { it.confidenceClamped >= MIN_VISION_CONFIDENCE_THRESHOLD }
        .orEmpty()
    ).take(5)
  }

  var transitionFromTags by remember { mutableStateOf(targetTags) }
  var transitionTargetTags by remember { mutableStateOf(targetTags) }
  val morphProgress = remember { Animatable(1f) }
  var colorIndexByLabel by remember {
    mutableStateOf(
      CameraEngine.resolveStableVisionTagColorIndices(
        previousTags = emptyList(),
        currentTags = targetTags,
      )
    )
  }

  val isNewTargetPending = transitionTargetTags != targetTags
  val snapshotFromTags = remember(isNewTargetPending, transitionFromTags, transitionTargetTags, morphProgress.value) {
    if (isNewTargetPending) {
      CameraEngine.interpolateVisionTags(
        previousTags = transitionFromTags,
        targetTags = transitionTargetTags,
        fraction = morphProgress.value,
      )
    } else {
      transitionFromTags
    }
  }
  val hasSharedLabelsWithPending = remember(snapshotFromTags, targetTags) {
    CameraEngine.hasMatchingVisionTagLabels(snapshotFromTags, targetTags)
  }
  val effectiveMorphFraction = if (isNewTargetPending && hasSharedLabelsWithPending) {
    0f
  } else if (isNewTargetPending) {
    1f
  } else {
    morphProgress.value
  }

  val visibleTags = remember(snapshotFromTags, targetTags, effectiveMorphFraction) {
    CameraEngine.interpolateVisionTags(
      previousTags = snapshotFromTags,
      targetTags = targetTags,
      fraction = effectiveMorphFraction,
    )
  }

  val activeColorIndexByLabel = remember(isNewTargetPending, snapshotFromTags, targetTags, colorIndexByLabel) {
    if (isNewTargetPending) {
      CameraEngine.resolveStableVisionTagColorIndices(
        previousTags = snapshotFromTags,
        currentTags = targetTags,
        previousColorIndices = colorIndexByLabel,
      )
    } else {
      colorIndexByLabel
    }
  }

  LaunchedEffect(targetTags) {
    if (transitionTargetTags != targetTags) {
      val fromSnapshot = CameraEngine.interpolateVisionTags(
        previousTags = transitionFromTags,
        targetTags = transitionTargetTags,
        fraction = morphProgress.value,
      )
      val shared = CameraEngine.hasMatchingVisionTagLabels(fromSnapshot, targetTags)
      transitionFromTags = fromSnapshot
      transitionTargetTags = targetTags
      colorIndexByLabel = CameraEngine.resolveStableVisionTagColorIndices(
        previousTags = fromSnapshot,
        currentTags = targetTags,
        previousColorIndices = colorIndexByLabel,
      )
      if (shared) {
        morphProgress.snapTo(0f)
        morphProgress.animateTo(
          targetValue = 1f,
          animationSpec = tween(
            durationMillis = VISION_BOX_MORPH_DURATION_MS,
            easing = FastOutSlowInEasing,
          ),
        )
      } else {
        morphProgress.snapTo(1f)
      }
    }
  }

  val boxStrokeColors = listOf(
    MaterialTheme.colorScheme.tertiary,
    MaterialTheme.colorScheme.primary,
    MaterialTheme.colorScheme.secondary,
    MaterialTheme.colorScheme.inversePrimary,
    MaterialTheme.colorScheme.error,
  )
  val badgeContainerColors = listOf(
    MaterialTheme.colorScheme.tertiaryContainer,
    MaterialTheme.colorScheme.primaryContainer,
    MaterialTheme.colorScheme.secondaryContainer,
    MaterialTheme.colorScheme.surfaceContainerHigh,
    MaterialTheme.colorScheme.errorContainer,
  )
  val badgeContentColors = listOf(
    MaterialTheme.colorScheme.onTertiaryContainer,
    MaterialTheme.colorScheme.onPrimaryContainer,
    MaterialTheme.colorScheme.onSecondaryContainer,
    MaterialTheme.colorScheme.onSurface,
    MaterialTheme.colorScheme.onErrorContainer,
  )

  val density = LocalDensity.current

  BoxWithConstraints(modifier = modifier) {
    val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
    val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
    val topInsetPx = with(density) { topInset.toPx() }
    val bottomMarginPx = with(density) { 170.dp.toPx() }.coerceAtMost(stageH * 0.35f)
    val usableTop = topInsetPx.coerceAtMost(stageH * 0.3f)
    val usableBottom = (stageH - bottomMarginPx).coerceAtLeast(usableTop + 80f)

    Canvas(modifier = Modifier.fillMaxSize()) {
      val cornerRadiusPx = 10.dp.toPx()
      val strokePx = 2.dp.toPx()
      val bracketStrokePx = 3.5.dp.toPx()

      visibleTags.forEachIndexed { idx, tag ->
        val normBox = (tag.boundingBox ?: CameraEngine.defaultVisionBoundingBoxForRank(idx)).coerceNormalized()
        val colorSlot = activeColorIndexByLabel[tag.label.trim().lowercase(java.util.Locale.US)] ?: idx
        val boxColor = boxStrokeColors[colorSlot % boxStrokeColors.size]

        val leftPx = (normBox.left * size.width).coerceIn(12.dp.toPx(), size.width - 64.dp.toPx())
        val rightPx = (normBox.right * size.width).coerceIn(leftPx + 52.dp.toPx(), size.width - 12.dp.toPx())
        val topPx = (normBox.top * size.height).coerceIn(usableTop, usableBottom - 44.dp.toPx())
        val bottomPx = (normBox.bottom * size.height).coerceIn(topPx + 40.dp.toPx(), usableBottom)
        val boxW = rightPx - leftPx
        val boxH = bottomPx - topPx
        val armLen = (minOf(boxW, boxH) * 0.20f).coerceIn(10.dp.toPx(), 26.dp.toPx())

        // Translucent colored region fill
        drawRoundRect(
          color = boxColor.copy(alpha = 0.12f),
          topLeft = Offset(leftPx, topPx),
          size = Size(boxW, boxH),
          cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        )

        // Colored bounding box outline
        drawRoundRect(
          color = boxColor.copy(alpha = 0.85f),
          topLeft = Offset(leftPx, topPx),
          size = Size(boxW, boxH),
          cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
          style = Stroke(width = strokePx),
        )

        // Corner accent brackets
        drawLine(
          color = boxColor,
          start = Offset(leftPx, topPx + armLen),
          end = Offset(leftPx, topPx),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = boxColor,
          start = Offset(leftPx, topPx),
          end = Offset(leftPx + armLen, topPx),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )

        drawLine(
          color = boxColor,
          start = Offset(rightPx - armLen, topPx),
          end = Offset(rightPx, topPx),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = boxColor,
          start = Offset(rightPx, topPx),
          end = Offset(rightPx, topPx + armLen),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )

        drawLine(
          color = boxColor,
          start = Offset(leftPx, bottomPx - armLen),
          end = Offset(leftPx, bottomPx),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = boxColor,
          start = Offset(leftPx, bottomPx),
          end = Offset(leftPx + armLen, bottomPx),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )

        drawLine(
          color = boxColor,
          start = Offset(rightPx - armLen, bottomPx),
          end = Offset(rightPx, bottomPx),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = boxColor,
          start = Offset(rightPx, bottomPx - armLen),
          end = Offset(rightPx, bottomPx),
          strokeWidth = bracketStrokePx,
          cap = StrokeCap.Round,
        )
      }
    }

    // Attached Label + Confidence Percentage Pills on each colored bounding box
    if (visibleTags.isNotEmpty()) {
      val edgeMarginPx = with(density) { 12.dp.toPx() }
      val isQuarterTurn = snappedLabelRotationDegrees == 90 || snappedLabelRotationDegrees == 270
      val labelPlacements = remember(
        visibleTags,
        stageW,
        stageH,
        usableTop,
        usableBottom,
        density,
        snappedLabelRotationDegrees,
      ) {
        CameraEngine.computeNonOverlappingVisionLabelPlacements(
          tags = visibleTags,
          stageWidthPx = stageW,
          usableTopPx = usableTop,
          usableBottomPx = usableBottom,
          charWidthPx = with(density) { 7.5.dp.toPx() },
          baseBadgePaddingPx = with(density) { 38.dp.toPx() },
          badgeHeightPx = with(density) { 26.dp.toPx() },
          insetPx = with(density) { 6.dp.toPx() },
          collisionPaddingPx = with(density) { 4.dp.toPx() },
          edgeMarginPx = edgeMarginPx,
          stageHeightPx = stageH,
          labelRotationDegrees = snappedLabelRotationDegrees,
        )
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .testTag("vision_detected_card"),
      ) {
        labelPlacements.forEachIndexed { idx, placement ->
          val tag = placement.tag
          val colorSlot = activeColorIndexByLabel[tag.label.trim().lowercase(java.util.Locale.US)] ?: idx
          val borderColor = boxStrokeColors[colorSlot % boxStrokeColors.size]
          val containerColor = badgeContainerColors[colorSlot % badgeContainerColors.size]
          val contentColor = badgeContentColors[colorSlot % badgeContentColors.size]
          var measuredBadgeSize by remember(tag.label, tag.confidencePercent) {
            mutableStateOf(IntSize.Zero)
          }

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = containerColor.copy(alpha = 0.92f),
            border = BorderStroke(1.5.dp, borderColor),
            tonalElevation = 3.dp,
            modifier = Modifier
              .onSizeChanged { measuredBadgeSize = it }
              .offset {
                val badgeW = if (measuredBadgeSize.width > 0) {
                  measuredBadgeSize.width.toFloat()
                } else {
                  if (isQuarterTurn) placement.heightPx else placement.widthPx
                }
                val badgeH = if (measuredBadgeSize.height > 0) {
                  measuredBadgeSize.height.toFloat()
                } else {
                  if (isQuarterTurn) placement.widthPx else placement.heightPx
                }
                val centerX = (placement.leftPx + placement.rightPx) * 0.5f
                val centerY = (placement.topPx + placement.bottomPx) * 0.5f
                val rad = Math.toRadians(labelRotationDegrees.toDouble())
                val cosA = abs(cos(rad)).toFloat()
                val sinA = abs(sin(rad)).toFloat()
                val halfVisW = (badgeW * cosA + badgeH * sinA) * 0.5f
                val halfVisH = (badgeW * sinA + badgeH * cosA) * 0.5f
                val clampedCenterX = centerX.coerceIn(
                  edgeMarginPx + halfVisW,
                  (stageW - edgeMarginPx - halfVisW).coerceAtLeast(edgeMarginPx + halfVisW),
                )
                val clampedCenterY = centerY.coerceIn(
                  usableTop + halfVisH,
                  (usableBottom - halfVisH).coerceAtLeast(usableTop + halfVisH),
                )
                IntOffset(
                  x = (clampedCenterX - badgeW * 0.5f).roundToInt(),
                  y = (clampedCenterY - badgeH * 0.5f).roundToInt(),
                )
              }
              .graphicsLayer { rotationZ = labelRotationDegrees }
              .testTag("vision_box_badge_${tag.label}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(borderColor),
              )
              Text(
                text = tag.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${tag.confidencePercent}%",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Floating card displayed above the bottom controls when a document is scanned via OCR in Note mode,
 * allowing the user to review the extracted title and contents before pressing Add Note.
 */
@Composable
internal fun ScannedNoteResultCard(
  document: CameraScannedDocument,
  onAddNote: () -> Unit,
  onCopy: () -> Unit,
  onOpenNotes: () -> Unit,
  onDismiss: () -> Unit,
) {
  val isSaved = document.savedNoteId != null

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("note_scanner_detected_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.DocumentScanner,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(20.dp),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSaved) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.secondaryContainer
                },
              ) {
                Text(
                  text = if (isSaved) "SAVED TO NOTES" else "REVIEW NOTE",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = if (isSaved) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                  },
                  modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag(if (isSaved) "note_scanner_saved_badge" else "note_scanner_review_badge"),
                )
              }
              Text(
                text = "${document.wordCount} words · ${document.lineCount} lines",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = document.title,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("note_scanner_detected_title"),
            )
            Text(
              text = document.bodyContent.ifBlank { document.rawText },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("note_scanner_detected_content"),
            )
          }
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(32.dp)
            .testTag("note_scanner_dismiss_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss scanned note result",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onAddNote,
          enabled = !isSaved,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .height(34.dp)
            .testTag("note_scanner_add_note_button"),
        ) {
          Icon(
            imageVector = if (isSaved) Icons.Default.Check else Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = if (isSaved) "Added" else "Add Note",
            style = MaterialTheme.typography.labelMedium,
          )
        }

        if (isSaved) {
          Button(
            onClick = onOpenNotes,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .height(34.dp)
              .testTag("note_scanner_open_notes_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.StickyNote2, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "Open Notes",
              style = MaterialTheme.typography.labelMedium,
            )
          }
        } else {
          TextButton(
            onClick = onOpenNotes,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
              .height(34.dp)
              .testTag("note_scanner_open_notes_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.StickyNote2, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Open Notes",
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }

        TextButton(
          onClick = onCopy,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .height(34.dp)
            .testTag("note_scanner_copy_button"),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Copy Text", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

internal fun scanPayloadTypeIcon(code: CameraScannedCode): androidx.compose.ui.graphics.vector.ImageVector {
  return when (code.payloadType) {
    CameraScanPayloadType.URL -> Icons.Default.Link
    CameraScanPayloadType.APP_LINK -> Icons.Default.Apps
    CameraScanPayloadType.WIFI -> Icons.Default.Wifi
    CameraScanPayloadType.EMAIL -> Icons.Default.Email
    CameraScanPayloadType.PHONE -> Icons.Default.Phone
    CameraScanPayloadType.SMS -> Icons.Default.Sms
    CameraScanPayloadType.GEO -> Icons.Default.LocationOn
    CameraScanPayloadType.CONTACT -> Icons.Default.Person
    CameraScanPayloadType.CALENDAR -> Icons.Default.Event
    CameraScanPayloadType.ISBN -> Icons.AutoMirrored.Filled.MenuBook
    CameraScanPayloadType.PRODUCT, CameraScanPayloadType.BARCODE_ID -> Icons.Default.ViewWeek
    CameraScanPayloadType.TEXT -> if (code.is2D) Icons.Default.QrCode2 else Icons.Default.ViewWeek
  }
}

internal fun scanActionKindIcon(kind: CameraScanActionKind): androidx.compose.ui.graphics.vector.ImageVector {
  return when (kind) {
    CameraScanActionKind.OPEN_URL -> Icons.AutoMirrored.Filled.OpenInNew
    CameraScanActionKind.OPEN_APP -> Icons.Default.Apps
    CameraScanActionKind.DIAL_PHONE -> Icons.Default.Phone
    CameraScanActionKind.SEND_EMAIL -> Icons.Default.Email
    CameraScanActionKind.SEND_SMS -> Icons.Default.Sms
    CameraScanActionKind.OPEN_MAP -> Icons.Default.LocationOn
    CameraScanActionKind.ADD_CONTACT -> Icons.Default.Person
    CameraScanActionKind.ADD_EVENT -> Icons.Default.Event
    CameraScanActionKind.WIFI_SETTINGS -> Icons.Default.Wifi
  }
}

/**
 * Floating card displayed above the bottom controls when a QR code or barcode is decoded.
 */
@Composable
internal fun DetectedScanResultCard(
  code: CameraScannedCode,
  onCopy: () -> Unit,
  onPrimaryAction: () -> Unit,
  onAction: (CameraScanDetectedAction) -> Unit = { onPrimaryAction() },
  onInspectDetails: () -> Unit,
  onSaveImage: () -> Unit,
  onDismiss: () -> Unit,
) {
  val promotePrimaryAction = code.detectedActions.isNotEmpty() && code.payloadType != CameraScanPayloadType.WIFI
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("scanner_detected_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = scanPayloadTypeIcon(code),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(20.dp),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Text(
                  text = code.format.shortBadge,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .testTag("scanner_detected_format_badge"),
                )
              }
              Text(
                text = code.payloadType.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = code.title,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("scanner_detected_title"),
            )
            Text(
              text = code.rawValue,
              style = MaterialTheme.typography.labelSmall,
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("scanner_detected_raw_value"),
            )
          }
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(32.dp)
            .testTag("scanner_result_dismiss_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss scan result",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Action Pills Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (promotePrimaryAction) {
          val firstAction = code.detectedActions.first()
          Button(
            onClick = { onAction(firstAction) },
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .height(34.dp)
              .testTag("scanner_result_action_button"),
          ) {
            Icon(
              imageVector = scanActionKindIcon(firstAction.kind),
              contentDescription = null,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(firstAction.label, style = MaterialTheme.typography.labelMedium)
          }

          code.detectedActions.drop(1).forEachIndexed { idx, extraAction ->
            TextButton(
              onClick = { onAction(extraAction) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .height(34.dp)
                .testTag("scanner_result_action_${idx + 1}"),
            ) {
              Icon(
                imageVector = scanActionKindIcon(extraAction.kind),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(extraAction.label, style = MaterialTheme.typography.labelMedium)
            }
          }

          TextButton(
            onClick = onCopy,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
              .height(34.dp)
              .testTag("scanner_result_copy_button"),
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Copy", style = MaterialTheme.typography.labelMedium)
          }
        } else {
          Button(
            onClick = onCopy,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .height(34.dp)
              .testTag("scanner_result_copy_button"),
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = if (code.payloadType == CameraScanPayloadType.WIFI) "Copy Password" else "Copy",
              style = MaterialTheme.typography.labelMedium,
            )
          }

          code.detectedActions.forEachIndexed { idx, action ->
            TextButton(
              onClick = { onAction(action) },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              modifier = Modifier
                .height(34.dp)
                .testTag(if (idx == 0) "scanner_result_action_button" else "scanner_result_action_$idx"),
            ) {
              Icon(
                imageVector = scanActionKindIcon(action.kind),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(action.label, style = MaterialTheme.typography.labelMedium)
            }
          }
        }

        TextButton(
          onClick = onInspectDetails,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .height(34.dp)
            .testTag("scanner_result_details_button"),
        ) {
          Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Details", style = MaterialTheme.typography.labelMedium)
        }

        TextButton(
          onClick = onSaveImage,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          modifier = Modifier
            .height(34.dp)
            .testTag("scanner_result_save_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Save PNG", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

/**
 * Dedicated modal dialog for generating and saving a 2D QR/Matrix code or 1D barcode image,
 * styled per `DESIGN_LANGUAGE.md` Section 5.2.
 */
@Composable
internal fun CreateCodeDialog(
  onSaveGeneratedCodeToFolder: (String, CameraBarcodeFormat) -> Unit,
  onDismiss: () -> Unit,
) {
  var generatorFormat by rememberSaveable { mutableStateOf(CameraBarcodeFormat.QR_CODE) }
  var generatorInput by rememberSaveable { mutableStateOf("https://toolbox.example.com") }
  val validationError = remember(generatorInput, generatorFormat) {
    CameraEngine.validateBarcodeInput(generatorInput, generatorFormat)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("create_code_dialog"),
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
            imageVector = Icons.Default.QrCode2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Create Code",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Generate a 2D QR code or 1D barcode",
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
        // Live Preview Card of Generated Code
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
              .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            BarcodeBitMatrixPreviewCanvas(
              content = if (validationError == null) generatorInput else "",
              format = generatorFormat,
              modifier = Modifier
                .fillMaxWidth()
                .height(if (generatorFormat.is2D) 136.dp else 88.dp)
                .testTag("generator_preview_canvas"),
            )
            Text(
              text = "${generatorFormat.displayName} (${if (generatorFormat.is2D) "2D Matrix" else "1D Barcode"})",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Format Selector Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          CameraBarcodeFormat.entries.forEach { fmt ->
            val selected = fmt == generatorFormat
            FilterChip(
              selected = selected,
              onClick = {
                generatorFormat = fmt
                if (generatorInput.isBlank() ||
                  generatorInput == "https://toolbox.example.com" ||
                  CameraBarcodeFormat.entries.any { it.defaultSamplePayload == generatorInput }
                ) {
                  generatorInput = fmt.defaultSamplePayload
                }
              },
              label = { Text(fmt.shortBadge) },
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.testTag("generator_format_chip_${fmt.name}"),
            )
          }
        }

        OutlinedTextField(
          value = generatorInput,
          onValueChange = { generatorInput = it },
          label = { Text("QR / Barcode content or digits") },
          singleLine = true,
          isError = validationError != null,
          supportingText = if (validationError != null) {
            {
              Text(
                text = validationError,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("generator_input_error_text"),
              )
            }
          } else {
            null
          },
          shape = RoundedCornerShape(14.dp),
          trailingIcon = {
            if (generatorInput.isNotEmpty()) {
              IconButton(onClick = { generatorInput = "" }) {
                Icon(Icons.Default.Clear, contentDescription = "Clear input")
              }
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("generator_content_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (validationError == null) {
            onSaveGeneratedCodeToFolder(
              generatorInput,
              generatorFormat,
            )
          }
        },
        enabled = validationError == null,
        shape = CircleShape,
        modifier = Modifier.testTag("generator_save_png_button"),
      ) {
        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Save PNG")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier.testTag("close_create_code_button"),
      ) {
        Text("Cancel")
      }
    },
  )
}

/**
 * Detailed inspector dialog for a decoded [CameraScannedCode], displaying its rendered code preview,
 * extracted structured fields, and one-tap Copy / Open / Share / Save actions.
 */
@Composable
internal fun ScannedCodeDetailsDialog(
  code: CameraScannedCode,
  onCopyField: (String, String) -> Unit,
  onPrimaryAction: () -> Unit,
  onAction: (CameraScanDetectedAction) -> Unit = { onPrimaryAction() },
  onShare: () -> Unit,
  onSaveBarcodeImage: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("scanned_code_details_dialog"),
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
            .background(MaterialTheme.colorScheme.tertiaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = scanPayloadTypeIcon(code),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = code.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${code.format.displayName} • ${code.payloadType.displayName}",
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
        // Rendered Code Context Preview Card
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
              .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BarcodeBitMatrixPreviewCanvas(
              content = code.rawValue,
              format = code.format,
              modifier = Modifier
                .fillMaxWidth()
                .height(if (code.is2D) 132.dp else 84.dp),
            )
            Text(
              text = code.rawValue,
              style = MaterialTheme.typography.bodySmall,
              fontFamily = FontFamily.Monospace,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("details_dialog_raw_value"),
            )
          }
        }

        // Structured Metadata Fields
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          code.fields.entries.forEach { (k, v) ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = k,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = v,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp),
              )
            }
          }
        }

        // Detected Quick Actions Row (when multiple actions are extracted)
        if (code.detectedActions.size > 1) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            code.detectedActions.forEach { detectedAction ->
              FilterChip(
                selected = false,
                onClick = { onAction(detectedAction) },
                label = { Text(detectedAction.label, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = {
                  Icon(
                    imageVector = scanActionKindIcon(detectedAction.kind),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                shape = RoundedCornerShape(20.dp),
              )
            }
          }
        }

        // Action Row: Save PNG & Share
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TextButton(
            onClick = onSaveBarcodeImage,
            shape = CircleShape,
            modifier = Modifier
              .weight(1f)
              .testTag("details_save_barcode_button"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Save Image")
          }
          TextButton(
            onClick = onShare,
            shape = CircleShape,
            modifier = Modifier
              .weight(1f)
              .testTag("details_share_code_button"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Share")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onCopyField(code.format.displayName, code.primaryCopyValue) },
        shape = CircleShape,
        modifier = Modifier.testTag("details_copy_code_button"),
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (code.payloadType == CameraScanPayloadType.WIFI) "Copy Password" else "Copy")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val firstAction = code.primaryAction
        if (firstAction != null) {
          TextButton(
            onClick = { onAction(firstAction) },
            shape = CircleShape,
          ) {
            Text(firstAction.label)
          }
        }
        TextButton(
          onClick = onDismiss,
          shape = CircleShape,
          modifier = Modifier.testTag("close_scanned_details_button"),
        ) {
          Text("Close")
        }
      }
    },
  )
}

internal fun copyTextToClipboard(
  context: Context,
  label: String,
  text: String,
  isInspection: Boolean,
) {
  try {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    if (!isInspection) {
      Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }
  } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
}

internal fun shareScannedCodeText(
  context: Context,
  code: CameraScannedCode,
) {
  try {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "${code.format.displayName}: ${code.title}")
      putExtra(Intent.EXTRA_TEXT, code.rawValue)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share ${code.format.displayName}"))
  } catch (_: Throwable) {
    Toast.makeText(context, "Unable to share code", Toast.LENGTH_SHORT).show()
  }
}

internal fun executeScannedCodePrimaryAction(
  context: Context,
  code: CameraScannedCode,
  isInspection: Boolean,
) {
  val primary = code.primaryAction
  if (primary != null) {
    executeScannedCodeAction(
      context = context,
      code = code,
      action = primary,
      isInspection = isInspection,
    )
    return
  }
  copyTextToClipboard(
    context = context,
    label = code.format.displayName,
    text = code.primaryCopyValue,
    isInspection = isInspection,
  )
}

internal fun executeScannedCodeAction(
  context: Context,
  code: CameraScannedCode,
  action: CameraScanDetectedAction,
  isInspection: Boolean,
) {
  try {
    when (action.kind) {
      CameraScanActionKind.OPEN_URL -> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(action.targetUri.trim())).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      CameraScanActionKind.OPEN_APP -> {
        val rawUri = action.targetUri.trim()
        val launched = try {
          val intent = if (rawUri.startsWith("intent://", ignoreCase = true)) {
            Intent.parseUri(rawUri, Intent.URI_INTENT_SCHEME).apply {
              addCategory(Intent.CATEGORY_BROWSABLE)
              component = null
              selector = null
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          } else {
            Intent(Intent.ACTION_VIEW, Uri.parse(rawUri)).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          }
          context.startActivity(intent)
          true
        } catch (_: Throwable) {
          false
        }
        if (!launched) {
          val fallback = action.secondaryText?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
          }
          val storeFallback = action.packageName?.takeIf { it.isNotBlank() }?.let {
            "https://play.google.com/store/apps/details?id=$it"
          }
          val fallbackUrl = fallback ?: storeFallback
          if (fallbackUrl != null) {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
          } else {
            copyTextToClipboard(
              context = context,
              label = action.label,
              text = rawUri,
              isInspection = isInspection,
            )
            if (!isInspection) {
              Toast.makeText(context, "No app installed for ${action.value}; link copied", Toast.LENGTH_SHORT).show()
            }
          }
        }
      }
      CameraScanActionKind.DIAL_PHONE -> {
        val uriStr = if (action.targetUri.startsWith("tel:", ignoreCase = true)) {
          action.targetUri
        } else {
          "tel:${action.targetUri.trim()}"
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse(uriStr)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      CameraScanActionKind.SEND_EMAIL -> {
        val uriStr = if (action.targetUri.startsWith("mailto:", ignoreCase = true)) {
          action.targetUri
        } else {
          "mailto:${action.targetUri.trim()}"
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uriStr)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      CameraScanActionKind.SEND_SMS -> {
        val uriStr = if (action.targetUri.startsWith("smsto:", ignoreCase = true) ||
          action.targetUri.startsWith("sms:", ignoreCase = true)
        ) {
          action.targetUri
        } else {
          "smsto:${action.targetUri.trim()}"
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uriStr)).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          action.secondaryText?.takeIf { it.isNotEmpty() }?.let { putExtra("sms_body", it) }
        }
        context.startActivity(intent)
      }
      CameraScanActionKind.OPEN_MAP -> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(action.targetUri.trim())).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      CameraScanActionKind.ADD_CONTACT -> {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
          type = ContactsContract.RawContacts.CONTENT_TYPE
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          code.fields["Name"]?.takeIf { it.isNotEmpty() }?.let { putExtra(ContactsContract.Intents.Insert.NAME, it) }
          code.fields["Organization"]?.takeIf { it.isNotEmpty() }?.let { putExtra(ContactsContract.Intents.Insert.COMPANY, it) }
          code.fields["Phone"]?.takeIf { it.isNotEmpty() }?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
          code.fields["Email"]?.takeIf { it.isNotEmpty() }?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
        }
        context.startActivity(intent)
      }
      CameraScanActionKind.ADD_EVENT -> {
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          code.fields["Event"]?.takeIf { it.isNotEmpty() }?.let { putExtra(CalendarContract.Events.TITLE, it) }
          code.fields["Location"]?.takeIf { it.isNotEmpty() }?.let { putExtra(CalendarContract.Events.EVENT_LOCATION, it) }
          code.fields["Description"]?.takeIf { it.isNotEmpty() }?.let { putExtra(CalendarContract.Events.DESCRIPTION, it) }
        }
        context.startActivity(intent)
      }
      CameraScanActionKind.WIFI_SETTINGS -> {
        val password = code.fields["Password"]?.takeIf { it.isNotEmpty() }
        if (password != null) {
          copyTextToClipboard(
            context = context,
            label = "Wi-Fi Password",
            text = password,
            isInspection = isInspection,
          )
        }
        val wifiIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          Intent(Settings.Panel.ACTION_WIFI)
        } else {
          Intent(Settings.ACTION_WIFI_SETTINGS)
        }.apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(wifiIntent)
      }
    }
  } catch (_: Throwable) {
    copyTextToClipboard(
      context = context,
      label = code.format.displayName,
      text = action.targetUri.ifEmpty { code.primaryCopyValue },
      isInspection = isInspection,
    )
  }
}


/**
 * Renders the autofocus indicator (`camera_smart_af_indicator` for Smart ML Kit Object Detection
 * Autofocus, or `camera_focus_indicator` during a 7-second Manual Tap-to-Focus Override) with the
 * normal autofocus appearance: focus ring, center color dot, and center-radius sampled hex color
 * pill (`camera_focus_color_pill`), without a box or label badge.
 */
@Composable
internal fun CameraFocusReticleOverlay(
  hasSmartAutoFocusTarget: Boolean,
  smartAutoFocusPointProvider: () -> Offset?,
  manualFocusTarget: CameraSmartFocusTarget?,
  focusPointNormalized: Offset?,
  focusSampledColorHex: String?,
  smartFocusSampledColorHex: String?,
  lensFacing: CameraLensFacing,
  colorFilter: CameraColorFilter,
  exposureEv: Float,
  useNightSight: Boolean = false,
  iconRotationDegreesProvider: () -> Float = { 0f },
  onOpenColorInColorsTool: (String) -> Unit,
) {
  val density = LocalDensity.current
  val isManualFocus = focusPointNormalized != null
  val hasActiveIndicator = isManualFocus || (manualFocusTarget == null && hasSmartAutoFocusTarget)

  if (hasActiveIndicator) {
    val indicatorTag = if (isManualFocus) "camera_focus_indicator" else "camera_smart_af_indicator"
    val focusRingColor = MaterialTheme.colorScheme.tertiary
    val sampledHex = if (isManualFocus) focusSampledColorHex else smartFocusSampledColorHex
    val activeHex = sampledHex ?: run {
      val fallbackPoint = focusPointNormalized ?: Offset(0.5f, 0.5f)
      CameraEngine.sampleSyntheticFocusColorHex(
        normX = fallbackPoint.x,
        normY = fallbackPoint.y,
        lensFacing = lensFacing,
        filter = colorFilter,
        exposureEv = exposureEv,
        useNightSight = useNightSight,
      )
    }
    val swatchColor = remember(activeHex) {
      val rgb = ColorMath.parseHex(activeHex)
      if (rgb != null) {
        Color(red = rgb.first, green = rgb.second, blue = rgb.third)
      } else {
        focusRingColor
      }
    }
    var measuredPillSizePx by remember { mutableStateOf(IntSize.Zero) }
    val radiusPx = with(density) { 32.dp.toPx() }
    val gapPx = with(density) { 6.dp.toPx() }
    val edgeMarginPx = with(density) { 8.dp.toPx() }
    val fallbackPillWidthPx = with(density) { 86.dp.toPx() }
    val fallbackPillHeightPx = with(density) { 28.dp.toPx() }
    val strokeWidthPx = with(density) { 2.dp.toPx() }
    val centerDotRadiusPx = with(density) { 4.dp.toPx() }

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .testTag(indicatorTag),
    ) {
      val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
      val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

      // Read gliding reticle coordinates strictly inside the draw/layout lambdas below so
      // 60/90/120 Hz vsync updates skip recomposition of the overlay tree.
      Canvas(modifier = Modifier.fillMaxSize()) {
        val point = focusPointNormalized ?: smartAutoFocusPointProvider() ?: return@Canvas
        val cx = boxW * point.x
        val cy = boxH * point.y
        drawCircle(
          color = focusRingColor,
          radius = radiusPx,
          center = Offset(cx, cy),
          style = Stroke(width = strokeWidthPx),
        )
        drawCircle(
          color = swatchColor,
          radius = centerDotRadiusPx,
          center = Offset(cx, cy),
        )
      }

      // Hex Color Pill orbiting to the physical bottom of the auto-focus circle
      val focusPillShape = if (currentHexagonIconButtons()) HorizontalHexagonShape else CircleShape
      Surface(
        shape = focusPillShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, swatchColor.copy(alpha = 0.65f)),
        modifier = Modifier
          .onSizeChanged { measuredPillSizePx = it }
          .offset {
            val point = focusPointNormalized ?: smartAutoFocusPointProvider() ?: Offset(0.5f, 0.5f)
            val cx = boxW * point.x
            val cy = boxH * point.y
            val effectivePillW = if (measuredPillSizePx.width > 0) measuredPillSizePx.width.toFloat() else fallbackPillWidthPx
            val effectivePillH = if (measuredPillSizePx.height > 0) measuredPillSizePx.height.toFloat() else fallbackPillHeightPx
            val pillPlacement = CameraEngine.computeFocusReticleColorPillPlacement(
              centerXPx = cx,
              centerYPx = cy,
              reticleRadiusPx = radiusPx,
              gapPx = gapPx,
              pillWidthPx = effectivePillW,
              pillHeightPx = effectivePillH,
              stageWidthPx = boxW,
              stageHeightPx = boxH,
              edgeMarginPx = edgeMarginPx,
              rotationDegrees = iconRotationDegreesProvider(),
            )
            IntOffset(
              x = pillPlacement.leftPx.roundToInt(),
              y = pillPlacement.topPx.roundToInt(),
            )
          }
          .graphicsLayer { rotationZ = iconRotationDegreesProvider() }
          .clip(focusPillShape)
          .clickable { onOpenColorInColorsTool(activeHex) }
          .testTag("camera_focus_color_pill"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier = Modifier
              .size(12.dp)
              .clip(CircleShape)
              .background(swatchColor)
              .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), CircleShape)
              .testTag("camera_focus_color_swatch"),
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = activeHex,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.testTag("camera_focus_color_hex_text"),
          )
        }
      }
    }
  }
}


