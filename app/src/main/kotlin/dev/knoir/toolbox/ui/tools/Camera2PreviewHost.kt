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
import android.provider.MediaStore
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
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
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
import dev.knoir.toolbox.ui.theme.Card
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
 * Hardware Camera2 live preview backed by a [TextureView].
 * Safely initializes the requested [selectedCamera] (including top-level camera IDs and
 * physical sub-cameras of logical multi-camera groups) when available on the device/emulator,
 * and cleans up the session automatically when disposed or switched.
 */
@SuppressLint("MissingPermission")
@Composable
internal fun HardwareCamera2Preview(
  selectedCamera: CameraSystemDevice,
  sessionTarget: CameraHardwareSessionTarget,
  lensFacing: CameraLensFacing,
  aspectRatio: CameraAspectRatio,
  zoomLevel: Float,
  minZoom: Float,
  maxZoom: Float,
  exposureEv: Float,
  flashMode: CameraFlashMode,
  mirrorFront: Boolean,
  captureMode: CameraCaptureMode,
  isNightSightEngaged: Boolean = false,
  focusTarget: CameraSmartFocusTarget?,
  onTextureViewReady: (TextureView?) -> Unit,
  onHardwareZoomChanged: (Float) -> Unit = {},
  onVideoControllerReady: (CameraHardwareVideoController?) -> Unit = {},
  onStillControllerReady: (CameraHardwareStillController?) -> Unit = {},
  onNightTelemetryUpdated: (CameraNightTelemetry) -> Unit = {},
  onHardwareAfStatusChanged: (CameraHardwareAfStatus) -> Unit = {},
  onPreviewFrameUpdated: (() -> Unit)? = null,
  latestAnalysisBitmapRef: java.util.concurrent.atomic.AtomicReference<Bitmap?>? = null,
  latestAnalysisLumaFrameRef: java.util.concurrent.atomic.AtomicReference<CameraYuvLumaFrame?>? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val currentOnTextureViewReady by rememberUpdatedState(onTextureViewReady)
  val currentOnHardwareZoomChanged by rememberUpdatedState(onHardwareZoomChanged)
  val currentOnVideoControllerReady by rememberUpdatedState(onVideoControllerReady)
  val currentOnStillControllerReady by rememberUpdatedState(onStillControllerReady)
  val currentOnNightTelemetryUpdated by rememberUpdatedState(onNightTelemetryUpdated)
  val currentOnHardwareAfStatusChanged by rememberUpdatedState(onHardwareAfStatusChanged)
  val currentOnPreviewFrameUpdated by rememberUpdatedState(onPreviewFrameUpdated)
  val currentZoomLevel by rememberUpdatedState(zoomLevel)
  val currentMinZoom by rememberUpdatedState(minZoom)
  val currentMaxZoom by rememberUpdatedState(maxZoom)
  val currentExposureEv by rememberUpdatedState(exposureEv)
  val currentCaptureMode by rememberUpdatedState(captureMode)
  val currentIsNightSightEngaged by rememberUpdatedState(isNightSightEngaged)
  val currentFocusTarget by rememberUpdatedState(focusTarget)
  val currentSessionTarget by rememberUpdatedState(sessionTarget)
  val currentLensFacing by rememberUpdatedState(lensFacing)
  var cameraDevice by remember { mutableStateOf<CameraDevice?>(null) }
  var captureSession by remember { mutableStateOf<CameraCaptureSession?>(null) }
  var previewBuilder by remember { mutableStateOf<CaptureRequest.Builder?>(null) }
  var activePreviewCaptureCallback by remember { mutableStateOf<CameraCaptureSession.CaptureCallback?>(null) }
  var activeCharacteristics by remember { mutableStateOf<CameraCharacteristics?>(null) }
  var activePreviewSize by remember { mutableStateOf(Pair(1440, 1080)) }
  var activeSensorOrientation by remember { mutableIntStateOf(90) }
  var appliedHardwareZoom by remember { mutableFloatStateOf(1.0f) }
  var lastAppliedManualOverride by remember { mutableStateOf(false) }
  var lastAppliedAfTarget by remember { mutableStateOf<CameraSmartFocusTarget?>(null) }
  var lastAppliedAfUptimeMs by remember { mutableLongStateOf(0L) }
  var lastAppliedAfMode by remember { mutableStateOf<Int?>(null) }
  var lastAppliedAfMeteringRect by remember { mutableStateOf<MeteringRectangle?>(null) }
  var lastAppliedControlSignature by remember { mutableStateOf<List<Any?>?>(null) }
  val hardwareAfStatusRef = remember { java.util.concurrent.atomic.AtomicReference(CameraHardwareAfStatus()) }
  val lastFastMotionUptimeMsRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }
  var surfaceReadyTrigger by remember { mutableIntStateOf(0) }
  var isLifecycleResumed by remember {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }
  var lifecycleResumeTrigger by remember { mutableIntStateOf(0) }
  var cameraRetryTrigger by remember { mutableIntStateOf(0) }
  var textureViewInstance by remember { mutableStateOf<TextureView?>(null) }

  fun applyZoomToBuilder(
    reqBuilder: CaptureRequest.Builder,
    chars: CameraCharacteristics?,
    effectiveZoom: Float,
    targetSession: CameraHardwareSessionTarget,
    minZ: Float,
    maxZ: Float,
  ): Triple<Float, Float, Boolean> {
    val clampedEffective = CameraEngine.coerceZoom(
      zoom = effectiveZoom,
      minZoom = minZ,
      maxZoom = maxZ,
    )
    val sensorTargetZoom = CameraEngine.computeSensorTargetZoom(
      effectiveZoom = clampedEffective,
      activeCameraOpticalZoom = targetSession.activeSensorOpticalZoom,
      isSeamlessLogicalStream = targetSession.isSeamlessLogicalStream,
    )
    if (chars == null) {
      return Triple(sensorTargetZoom, 1.0f, false)
    }

    var hwZoomApplied = 1.0f
    var usedControlZoomRatio = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val zoomRange: Range<Float>? = try {
        chars.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
      } catch (_: Throwable) {
        null
      }
      if (zoomRange != null && zoomRange.upper > zoomRange.lower) {
        val safeLower = zoomRange.lower.coerceAtLeast(MIN_CAMERA_OPTICAL_ZOOM)
        val hwZoom = sensorTargetZoom.coerceIn(safeLower, zoomRange.upper)
        reqBuilder.set(CaptureRequest.CONTROL_ZOOM_RATIO, hwZoom)
        hwZoomApplied = hwZoom
        usedControlZoomRatio = true
      }
    }

    if (!usedControlZoomRatio) {
      val activeArray = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
      val maxDigitalZoom = (chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1.0f)
        .takeIf { it.isFinite() && it > 1.0f } ?: 1.0f
      if (activeArray != null && maxDigitalZoom > 1.0f && activeArray.width() > 32 && activeArray.height() > 32) {
        val hwZoom = sensorTargetZoom.coerceIn(1.0f, maxDigitalZoom)
        val cropW = (activeArray.width() / hwZoom).roundToInt().coerceIn(32, activeArray.width())
        val cropH = (activeArray.height() / hwZoom).roundToInt().coerceIn(32, activeArray.height())
        val cropLeft = activeArray.left + (activeArray.width() - cropW) / 2
        val cropTop = activeArray.top + (activeArray.height() - cropH) / 2
        reqBuilder.set(
          CaptureRequest.SCALER_CROP_REGION,
          android.graphics.Rect(cropLeft, cropTop, cropLeft + cropW, cropTop + cropH),
        )
        hwZoomApplied = hwZoom
      }
    }
    return Triple(sensorTargetZoom, hwZoomApplied, usedControlZoomRatio)
  }

  fun applyAeFpsRangeToBuilder(
    reqBuilder: CaptureRequest.Builder,
    chars: CameraCharacteristics?,
    mode: CameraCaptureMode,
    nightEngaged: Boolean,
  ) {
    if (chars == null) return
    val fpsRanges: Array<Range<Int>>? = try {
      chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
    } catch (_: Throwable) {
      null
    }
    if (fpsRanges.isNullOrEmpty()) return
    val pairs = fpsRanges.map { Pair(it.lower, it.upper) }
    val selected = if (mode == CameraCaptureMode.VIDEO) {
      CameraEngine.selectLowLightVideoAeFpsRange(pairs, nightEngaged = nightEngaged)
    } else if (nightEngaged && (mode == CameraCaptureMode.PHOTO || mode == CameraCaptureMode.VISION)) {
      // Allow preview AE to integrate down to 12-15 fps in dark rooms so viewfinder & burst converge cleanly
      CameraEngine.selectLowLightVideoAeFpsRange(pairs, nightEngaged = true)
    } else {
      CameraEngine.selectLowLightVideoAeFpsRange(pairs, nightEngaged = false)
    }
    if (selected != null) {
      try {
        reqBuilder.set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, Range(selected.first, selected.second))
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          isLifecycleResumed = true
          lifecycleResumeTrigger++
        }
        Lifecycle.Event.ON_PAUSE,
        Lifecycle.Event.ON_STOP -> {
          isLifecycleResumed = false
        }
        else -> {}
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  // Lightweight IMU motion gate: tracks fast camera panning via gyroscope (or linear acceleration fallback)
  // so continuous Smart AF defers hardware region pushes while the phone is moving quickly.
  DisposableEffect(context, isLifecycleResumed) {
    if (!isLifecycleResumed) {
      return@DisposableEffect onDispose {}
    }
    val sensorManager = try {
      context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    } catch (_: Throwable) {
      null
    }
    val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    val accelSensor = if (gyroSensor == null) {
      sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    } else {
      null
    }
    val motionSensor = gyroSensor ?: accelSensor
    if (sensorManager == null || motionSensor == null) {
      return@DisposableEffect onDispose {}
    }
    val isGyro = gyroSensor != null
    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent?) {
        val values = event?.values ?: return
        if (values.size < 3) return
        val mag = sqrt(values[0] * values[0] + values[1] * values[1] + values[2] * values[2])
        val threshold = if (isGyro) {
          STICKY_AF_GYRO_MOTION_THRESHOLD_RAD_PER_SEC
        } else {
          STICKY_AF_ACCEL_MOTION_THRESHOLD_MPS2
        }
        if (mag.isFinite() && mag >= threshold) {
          lastFastMotionUptimeMsRef.set(android.os.SystemClock.uptimeMillis())
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    try {
      sensorManager.registerListener(listener, motionSensor, SensorManager.SENSOR_DELAY_UI)
    } catch (_: Throwable) {
      // Ignore sensor registration errors on headless/emulator devices
    }
    onDispose {
      try {
        sensorManager.unregisterListener(listener)
      } catch (_: Throwable) {
      }
    }
  }

  fun getDisplayRotationDegrees(tv: TextureView): Int {
    @Suppress("DEPRECATION")
    val rotation = try {
      tv.display?.rotation ?: Surface.ROTATION_0
    } catch (_: Throwable) {
      Surface.ROTATION_0
    }
    return when (rotation) {
      Surface.ROTATION_90 -> 90
      Surface.ROTATION_180 -> 180
      Surface.ROTATION_270 -> 270
      else -> 0
    }
  }

  fun applyCenterCropTransform(
    tv: TextureView,
    viewWidth: Int = tv.width,
    viewHeight: Int = tv.height,
    previewSize: Pair<Int, Int> = activePreviewSize,
    sensorOrientation: Int = activeSensorOrientation,
  ) {
    if (viewWidth <= 0 || viewHeight <= 0) return
    val matrix = CameraEngine.buildTextureViewTransformMatrix(
      viewWidth = viewWidth,
      viewHeight = viewHeight,
      sensorPreviewWidth = previewSize.first,
      sensorPreviewHeight = previewSize.second,
      sensorOrientationDegrees = sensorOrientation,
      displayRotationDegrees = getDisplayRotationDegrees(tv),
    )
    tv.setTransform(matrix)
  }

  // Re-apply center-crop transform whenever aspect ratio or active preview stream size changes
  LaunchedEffect(aspectRatio, activePreviewSize, activeSensorOrientation) {
    val tv = textureViewInstance ?: return@LaunchedEffect
    applyCenterCropTransform(tv)
  }

  // Update repeating request when zoom, exposure, flash, capture mode, Night Sight engagement, or throttled/manual focus target changes.
  // Decouples hardware Camera2 3A updates from 60/120 Hz UI reticle animation frames so the HAL's AF/AE
  // convergence loop is never thrashed mid-glide.
  LaunchedEffect(
    zoomLevel,
    sessionTarget,
    minZoom,
    maxZoom,
    exposureEv,
    flashMode,
    captureMode,
    isNightSightEngaged,
    focusTarget,
    captureSession,
    previewBuilder,
  ) {
    val session = captureSession ?: return@LaunchedEffect
    val builder = previewBuilder ?: return@LaunchedEffect
    val chars = activeCharacteristics
    val controlSignature = listOf<Any?>(
      zoomLevel,
      sessionTarget,
      exposureEv,
      flashMode,
      captureMode,
      isNightSightEngaged,
      session,
      builder,
    )
    val controlsChanged = controlSignature != lastAppliedControlSignature
    val nowUptimeMs = android.os.SystemClock.uptimeMillis()
    val afStatus = hardwareAfStatusRef.get()
    val isDeviceMovingFast = (nowUptimeMs - lastFastMotionUptimeMsRef.get()) < STICKY_AF_MOTION_SETTLE_HOLD_MS
    val afUpdateNeeded = CameraEngine.shouldUpdateHardwareAfRegion(
      lastAppliedTarget = lastAppliedAfTarget,
      candidateTarget = focusTarget,
      lastAppliedUptimeMs = lastAppliedAfUptimeMs,
      nowUptimeMs = nowUptimeMs,
      isHardwareAfScanning = afStatus.isScanning,
      isDeviceMovingFast = isDeviceMovingFast,
    )
    if (!controlsChanged && !afUpdateNeeded) {
      return@LaunchedEffect
    }
    try {
      // Apply flash / torch mode
      when (flashMode) {
        CameraFlashMode.TORCH -> {
          builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
          builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
        }
        CameraFlashMode.ON -> {
          builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH)
          builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
        }
        CameraFlashMode.AUTO -> {
          builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH)
          builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
        }
        CameraFlashMode.OFF -> {
          builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
          builder.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
        }
      }

      // Apply zoom, exposure compensation, and smart ML Kit / manual autofocus metering regions if supported
      if (chars != null) {
        val activeArray = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
        val (sensorTargetZoom, hwZoomApplied, usedControlZoomRatio) = applyZoomToBuilder(
          reqBuilder = builder,
          chars = chars,
          effectiveZoom = zoomLevel,
          targetSession = sessionTarget,
          minZ = minZoom,
          maxZ = maxZoom,
        )
        appliedHardwareZoom = hwZoomApplied
        currentOnHardwareZoomChanged(hwZoomApplied)

        val evRange: Range<Int>? = chars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
        if (evRange != null && evRange.upper > evRange.lower) {
          val normalized = ((exposureEv - MIN_CAMERA_EXPOSURE_EV) / (MAX_CAMERA_EXPOSURE_EV - MIN_CAMERA_EXPOSURE_EV))
            .coerceIn(0f, 1f)
          val targetSteps = (evRange.lower + normalized * (evRange.upper - evRange.lower)).roundToInt()
            .coerceIn(evRange.lower, evRange.upper)
          builder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, targetSteps)
        }

        val maxAfRegions = chars.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0
        val maxAeRegions = chars.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0
        val availableAfModes = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: intArrayOf()
        val isManual = focusTarget?.isManualOverride == true
        val fullFrameResetRegion = arrayOf(MeteringRectangle(0, 0, 0, 0, 0))

        if (afUpdateNeeded) {
          if (activeArray != null && focusTarget != null) {
            val meteringZoom = if (usedControlZoomRatio) {
              CameraEngine.computeResidualDigitalZoom(
                sensorTargetZoom = sensorTargetZoom,
                appliedHardwareZoom = hwZoomApplied,
              )
            } else {
              sensorTargetZoom.coerceAtLeast(1.0f)
            }
            // Send destination coordinates for continuous Smart AF so the optical lens begins pulling
            // smoothly immediately instead of chasing intermediate glide frames.
            val hardwareTarget = CameraEngine.buildHardwareAfMeteringTarget(focusTarget)
            val tv = textureViewInstance
            val sensorRegion = CameraEngine.computeSensorMeteringRegion(
              sensorWidth = activeArray.width(),
              sensorHeight = activeArray.height(),
              target = hardwareTarget,
              sensorOrientationDegrees = activeSensorOrientation,
              lensFacing = lensFacing,
              mirrorFront = mirrorFront,
              zoom = meteringZoom,
              weight = MeteringRectangle.METERING_WEIGHT_MAX,
              viewWidth = tv?.width ?: 0,
              viewHeight = tv?.height ?: 0,
              previewWidth = activePreviewSize.first,
              previewHeight = activePreviewSize.second,
            )
            if (sensorRegion != null) {
              val meteringRect = MeteringRectangle(
                activeArray.left + sensorRegion.left,
                activeArray.top + sensorRegion.top,
                sensorRegion.width,
                sensorRegion.height,
                sensorRegion.weight,
              )
              if (maxAfRegions > 0) {
                builder.set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(meteringRect))
                lastAppliedAfMeteringRect = meteringRect
              }
              // Only couple tight AE metering on explicit manual tap-to-focus; keep full-frame AE
              // during continuous Smart AF so minor target shifts never cause exposure pumping.
              if (maxAeRegions > 0) {
                builder.set(
                  CaptureRequest.CONTROL_AE_REGIONS,
                  if (isManual) arrayOf(meteringRect) else fullFrameResetRegion,
                )
              }
            }
          } else if (focusTarget == null) {
            if (maxAfRegions > 0) {
              builder.set(CaptureRequest.CONTROL_AF_REGIONS, fullFrameResetRegion)
              lastAppliedAfMeteringRect = null
            }
            if (maxAeRegions > 0) {
              builder.set(CaptureRequest.CONTROL_AE_REGIONS, fullFrameResetRegion)
            }
          }
        }

        val smoothAfMode = CameraEngine.selectSmoothHardwareAfMode(
          availableAfModes = availableAfModes,
          captureMode = captureMode,
          isManualOverride = isManual,
        )

        if (isManual && smoothAfMode == CaptureRequest.CONTROL_AF_MODE_AUTO) {
          builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
          lastAppliedAfMode = CaptureRequest.CONTROL_AF_MODE_AUTO
          // Only trigger a new AF lock scan when a manual tap actually occurred or moved,
          // never when unrelated controls (zoom, EV, flash, Night Sight) change.
          if (afUpdateNeeded) {
            if (lastAppliedManualOverride) {
              builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_CANCEL)
              session.capture(builder.build(), null, null)
            }
            builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)
            session.capture(builder.build(), null, null)
            builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
          }
          lastAppliedManualOverride = true
        } else {
          if (lastAppliedManualOverride) {
            builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_CANCEL)
            session.capture(builder.build(), null, null)
            builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
            lastAppliedManualOverride = false
          }
          if (smoothAfMode != null) {
            builder.set(CaptureRequest.CONTROL_AF_MODE, smoothAfMode)
            lastAppliedAfMode = smoothAfMode
          }
        }

        applyAeFpsRangeToBuilder(
          reqBuilder = builder,
          chars = chars,
          mode = captureMode,
          nightEngaged = isNightSightEngaged,
        )
      }

      session.setRepeatingRequest(builder.build(), activePreviewCaptureCallback, null)
      lastAppliedControlSignature = controlSignature
      if (afUpdateNeeded) {
        lastAppliedAfTarget = focusTarget
        lastAppliedAfUptimeMs = nowUptimeMs
      }
    } catch (_: Throwable) {
      // Ignore if camera session was closed
    }
  }

  DisposableEffect(
    sessionTarget.openCameraId,
    sessionTarget.pinnedPhysicalCameraId,
    sessionTarget.isSeamlessLogicalStream,
    lensFacing,
    surfaceReadyTrigger,
    isLifecycleResumed,
    lifecycleResumeTrigger,
    cameraRetryTrigger,
  ) {
    val tv = textureViewInstance
    if (!isLifecycleResumed || tv == null || !tv.isAvailable) {
      return@DisposableEffect onDispose {}
    }

    val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
      ?: return@DisposableEffect onDispose {}

    val availableIds = try {
      manager.cameraIdList.toList()
    } catch (_: Throwable) {
      emptyList()
    }

    val desiredLensConst = if (lensFacing == CameraLensFacing.FRONT) {
      CameraCharacteristics.LENS_FACING_FRONT
    } else {
      CameraCharacteristics.LENS_FACING_BACK
    }

    val cameraId = when {
      sessionTarget.openCameraId in availableIds -> sessionTarget.openCameraId
      selectedCamera.openCameraId in availableIds -> selectedCamera.openCameraId
      selectedCamera.cameraId in availableIds -> selectedCamera.cameraId
      else -> {
        try {
          availableIds.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == desiredLensConst
          } ?: availableIds.firstOrNull()
        } catch (_: Throwable) {
          null
        }
      }
    }

    if (cameraId == null) {
      return@DisposableEffect onDispose {}
    }

    val requestedPhysicalCameraId = sessionTarget.pinnedPhysicalCameraId?.takeIf {
      it != cameraId && it !in availableIds
    }

    val mainHandler = Handler(Looper.getMainLooper())
    var isDisposed = false
    var isOpeningOrOpened = false
    var openedDevice: CameraDevice? = null
    var openedSession: CameraCaptureSession? = null
    var previewSurface: Surface? = null
    var activeAnalysisReader: ImageReader? = null
    var activeAnalysisThread: HandlerThread? = null
    var activeStillReader: ImageReader? = null
    var activeStillThread: HandlerThread? = null
    var isStillSurfaceAttached = false
    var activeMediaRecorder: MediaRecorder? = null
    var activeRecordingFile: File? = null
    var isRecorderStarted = false

    val telemetryStateRef = java.util.concurrent.atomic.AtomicReference(CameraNightTelemetry())
    val lastTelemetryEmitMs = java.util.concurrent.atomic.AtomicLong(0L)

    fun maybeEmitNightTelemetry(
      nowMs: Long,
      iso: Int? = null,
      expNs: Long? = null,
      avgLuma: Int? = null,
      p75Luma: Int? = null,
      p99Luma: Int? = null,
    ) {
      val updated = telemetryStateRef.updateAndGet { prev ->
        prev.copy(
          sensorIso = iso ?: prev.sensorIso,
          exposureTimeNs = expNs ?: prev.exposureTimeNs,
          averageLuma = avgLuma ?: prev.averageLuma,
          p75Luma = p75Luma ?: prev.p75Luma,
          p99Luma = p99Luma ?: prev.p99Luma,
        )
      }
      if (isDisposed || !isLifecycleResumed) return
      val lastMs = lastTelemetryEmitMs.get()
      if ((nowMs - lastMs) < 180L || !lastTelemetryEmitMs.compareAndSet(lastMs, nowMs)) return
      mainHandler.post {
        if (!isDisposed && isLifecycleResumed) {
          currentOnNightTelemetryUpdated(updated)
        }
      }
    }

    val previewCaptureCallback = object : CameraCaptureSession.CaptureCallback() {
      override fun onCaptureCompleted(
        session: CameraCaptureSession,
        request: CaptureRequest,
        result: TotalCaptureResult,
      ) {
        val nowMs = android.os.SystemClock.uptimeMillis()
        val afState = try {
          result.get(CaptureResult.CONTROL_AF_STATE)
        } catch (_: Throwable) {
          null
        } ?: CaptureResult.CONTROL_AF_STATE_INACTIVE
        val lensState = try {
          result.get(CaptureResult.LENS_STATE)
        } catch (_: Throwable) {
          null
        } ?: CaptureResult.LENS_STATE_STATIONARY
        val prevAf = hardwareAfStatusRef.get()
        val nextAf = CameraHardwareAfStatus(
          afState = afState,
          lensState = lensState,
          updatedUptimeMs = nowMs,
        )
        hardwareAfStatusRef.set(nextAf)
        if (!isDisposed && isLifecycleResumed &&
          (prevAf.afState != afState || prevAf.lensState != lensState)
        ) {
          mainHandler.post {
            if (!isDisposed && isLifecycleResumed) {
              currentOnHardwareAfStatusChanged(nextAf)
            }
          }
        }

        if ((nowMs - lastTelemetryEmitMs.get()) < 180L) return
        val iso = try {
          result.get(CaptureResult.SENSOR_SENSITIVITY)
        } catch (_: Throwable) {
          null
        }?.takeIf { it > 0 }
        val expNs = try {
          result.get(CaptureResult.SENSOR_EXPOSURE_TIME)
        } catch (_: Throwable) {
          null
        }?.takeIf { it > 0L }
        maybeEmitNightTelemetry(nowMs = nowMs, iso = iso, expNs = expNs)
      }
    }
    activePreviewCaptureCallback = previewCaptureCallback

    fun releaseActiveRecorder(stopFirst: Boolean): Boolean {
      val recorder = activeMediaRecorder
      val outFile = activeRecordingFile
      val wasStarted = isRecorderStarted
      activeMediaRecorder = null
      activeRecordingFile = null
      isRecorderStarted = false
      if (recorder == null) return false
      var stoppedCleanly = false
      if (stopFirst && wasStarted) {
        stoppedCleanly = try {
          recorder.stop()
          true
        } catch (_: Throwable) {
          false
        }
      }
      try {
        recorder.reset()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        recorder.release()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      return stoppedCleanly && outFile != null && outFile.exists() && outFile.length() > 32L
    }

    val retryRunnable = Runnable {
      if (!isDisposed && isLifecycleResumed && openedDevice == null) {
        cameraRetryTrigger++
      }
    }

    val availabilityCallback = object : CameraManager.AvailabilityCallback() {
      override fun onCameraAvailable(id: String) {
        if (!isDisposed && id == cameraId && isLifecycleResumed && openedDevice == null && !isOpeningOrOpened) {
          mainHandler.removeCallbacks(retryRunnable)
          mainHandler.post(retryRunnable)
        }
      }
    }

    try {
      manager.registerAvailabilityCallback(availabilityCallback, mainHandler)
    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }

    try {
      val chars = try {
        manager.getCameraCharacteristics(requestedPhysicalCameraId ?: cameraId)
      } catch (_: Throwable) {
        manager.getCameraCharacteristics(cameraId)
      }
      activeCharacteristics = chars
      val sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
      activeSensorOrientation = sensorOrientation
      val supportedSizes = chars
        .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        ?.getOutputSizes(SurfaceTexture::class.java)
        ?.map { Pair(it.width, it.height) }
        ?.takeIf { it.isNotEmpty() }
        ?: try {
          manager.getCameraCharacteristics(cameraId)
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?.getOutputSizes(SurfaceTexture::class.java)
            ?.map { Pair(it.width, it.height) }
            .orEmpty()
        } catch (_: Throwable) {
          emptyList()
        }

      val initialPreviewSize = CameraEngine.selectOptimalSensorPreviewSize(
        supportedSensorSizes = supportedSizes,
        viewWidth = tv.width,
        viewHeight = tv.height,
        sensorOrientationDegrees = sensorOrientation,
        displayRotationDegrees = getDisplayRotationDegrees(tv),
      )
      activePreviewSize = initialPreviewSize
      applyCenterCropTransform(
        tv = tv,
        previewSize = initialPreviewSize,
        sensorOrientation = sensorOrientation,
      )

      isOpeningOrOpened = true
      manager.openCamera(
        cameraId,
        object : CameraDevice.StateCallback() {
          override fun onOpened(device: CameraDevice) {
            if (isDisposed || !isLifecycleResumed) {
              try {
                device.close()
              } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
              return
            }
            openedDevice = device
            cameraDevice = device
            onTextureViewReady(tv)
            try {
              val st = tv.surfaceTexture ?: return
              val chosenSize = CameraEngine.selectOptimalSensorPreviewSize(
                supportedSensorSizes = supportedSizes,
                viewWidth = tv.width,
                viewHeight = tv.height,
                sensorOrientationDegrees = sensorOrientation,
                displayRotationDegrees = getDisplayRotationDegrees(tv),
              )
              activePreviewSize = chosenSize
              st.setDefaultBufferSize(chosenSize.first, chosenSize.second)
              applyCenterCropTransform(
                tv = tv,
                previewSize = chosenSize,
                sensorOrientation = sensorOrientation,
              )

              val surface = Surface(st)
              previewSurface = surface

              // Lightweight background ImageReader (YUV_420_888) for ML Kit Smart AF and live color sampling
              // so the main UI/vsync thread never stalls on TextureView.getBitmap().
              var analysisThread: HandlerThread? = null
              var analysisReader: ImageReader? = null
              if (latestAnalysisBitmapRef != null) {
                try {
                  val yuvSizes = chars
                    .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(ImageFormat.YUV_420_888)
                    ?.map { Pair(it.width, it.height) }
                    .orEmpty()
                  val chosenYuvSize = CameraEngine.selectOptimalAnalysisYuvSize(
                    supportedYuvSizes = yuvSizes,
                    previewSize = chosenSize,
                    maxEdgePx = 640,
                  )
                  if (chosenYuvSize != null) {
                    val thread = HandlerThread("CameraAnalysisThread").apply { start() }
                    val handler = Handler(thread.looper)
                    val reader = ImageReader.newInstance(
                      chosenYuvSize.first,
                      chosenYuvSize.second,
                      ImageFormat.YUV_420_888,
                      2,
                    )
                    var lastConvertUptimeMs = 0L
                    var lastLumaPublishUptimeMs = 0L
                    var reusableY = ByteArray(0)
                    var reusableU = ByteArray(0)
                    var reusableV = ByteArray(0)
                    reader.setOnImageAvailableListener(
                      { imgReader ->
                        val image = try {
                          imgReader.acquireLatestImage()
                        } catch (_: Throwable) {
                          null
                        } ?: return@setOnImageAvailableListener
                        try {
                          val nowMs = android.os.SystemClock.uptimeMillis()
                          if (isDisposed || !isLifecycleResumed || (nowMs - lastConvertUptimeMs) < 90L) {
                            return@setOnImageAvailableListener
                          }
                          lastConvertUptimeMs = nowMs
                          val planes = image.planes
                          if (planes.size >= 3) {
                            val yBuf = planes[0].buffer
                            val uBuf = planes[1].buffer
                            val vBuf = planes[2].buffer
                            val yLen = yBuf.remaining()
                            val uLen = uBuf.remaining()
                            val vLen = vBuf.remaining()
                            if (reusableY.size < yLen) reusableY = ByteArray(yLen)
                            if (reusableU.size < uLen) reusableU = ByteArray(uLen)
                            if (reusableV.size < vLen) reusableV = ByteArray(vLen)
                            yBuf.get(reusableY, 0, yLen)
                            uBuf.get(reusableU, 0, uLen)
                            vBuf.get(reusableV, 0, vLen)
                            val (avgLuma, p75Luma, p99Luma) = CameraEngine.computeYPlaneLumaStats(
                              yBytes = reusableY,
                              width = image.width,
                              height = image.height,
                              yRowStride = planes[0].rowStride,
                            )
                            maybeEmitNightTelemetry(
                              nowMs = nowMs,
                              avgLuma = avgLuma,
                              p75Luma = p75Luma,
                              p99Luma = p99Luma,
                            )

                            val sensorTarget = CameraEngine.computeSensorTargetZoom(
                              effectiveZoom = CameraEngine.coerceZoom(
                                zoom = currentZoomLevel,
                                minZoom = currentMinZoom,
                                maxZoom = currentMaxZoom,
                              ),
                              activeCameraOpticalZoom = currentSessionTarget.activeSensorOpticalZoom,
                              isSeamlessLogicalStream = currentSessionTarget.isSeamlessLogicalStream,
                            )
                            val residualZoom = CameraEngine.computeResidualDigitalZoom(
                              sensorTargetZoom = sensorTarget,
                              appliedHardwareZoom = appliedHardwareZoom,
                            )
                            val alignedBmp = CameraEngine.yuv420ToAlignedPreviewBitmap(
                              yBytes = reusableY,
                              uBytes = reusableU,
                              vBytes = reusableV,
                              width = image.width,
                              height = image.height,
                              yRowStride = planes[0].rowStride,
                              uvRowStride = planes[1].rowStride,
                              uvPixelStride = planes[1].pixelStride,
                              sensorOrientationDegrees = sensorOrientation,
                              lensFacing = currentLensFacing,
                              viewWidth = tv.width,
                              viewHeight = tv.height,
                              residualZoom = residualZoom,
                              maxEdgePx = 360,
                            )
                            if (alignedBmp != null) {
                              latestAnalysisBitmapRef.set(alignedBmp)
                            }
                            if (latestAnalysisLumaFrameRef != null &&
                              currentCaptureMode == CameraCaptureMode.PHOTO &&
                              (nowMs - lastLumaPublishUptimeMs) >= 420L
                            ) {
                              lastLumaPublishUptimeMs = nowMs
                              val lumaFrame = CameraEngine.extractUprightLumaFrame(
                                yBytes = reusableY,
                                width = image.width,
                                height = image.height,
                                yRowStride = planes[0].rowStride,
                                sensorOrientationDegrees = sensorOrientation,
                                lensFacing = currentLensFacing,
                              )
                              if (lumaFrame != null) {
                                latestAnalysisLumaFrameRef.set(lumaFrame)
                              }
                            }
                          }
                        } catch (_: Throwable) {
                          // Ignore transient frame conversion errors
                        } finally {
                          try {
                            image.close()
                          } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                        }
                      },
                      handler,
                    )
                    analysisThread = thread
                    analysisReader = reader
                    activeAnalysisReader = reader
                    activeAnalysisThread = thread
                  }
                } catch (_: Throwable) {
                  try {
                    analysisReader?.close()
                  } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                  try {
                    analysisThread?.quitSafely()
                  } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                  analysisReader = null
                  analysisThread = null
                }
              }

              // Dedicated high-detail still ImageReader (YUV_420_888) for multi-frame Night Sight bursts
              // and crisp single-frame still photos without scraping the display TextureView.
              var stillThread: HandlerThread? = null
              var stillReader: ImageReader? = null
              try {
                val yuvStillSizes = chars
                  .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                  ?.getOutputSizes(ImageFormat.YUV_420_888)
                  ?.map { Pair(it.width, it.height) }
                  .orEmpty()
                val chosenStillSize = CameraEngine.selectOptimalStillYuvSize(
                  supportedYuvSizes = yuvStillSizes,
                  previewSize = chosenSize,
                  maxLongEdgePx = 2560,
                )
                if (chosenStillSize != null) {
                  val sThread = HandlerThread("CameraStillThread").apply { start() }
                  val sReader = ImageReader.newInstance(
                    chosenStillSize.first,
                    chosenStillSize.second,
                    ImageFormat.YUV_420_888,
                    10,
                  )
                  stillThread = sThread
                  stillReader = sReader
                  activeStillThread = sThread
                  activeStillReader = sReader
                }
              } catch (_: Throwable) {
                try {
                  stillReader?.close()
                } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                try {
                  stillThread?.quitSafely()
                } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                stillReader = null
                stillThread = null
              }

              val availableAfModes = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: intArrayOf()
              val initialSmoothAfMode = CameraEngine.selectSmoothHardwareAfMode(
                availableAfModes = availableAfModes,
                captureMode = captureMode,
                isManualOverride = false,
              ) ?: CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE

              val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
              builder.addTarget(surface)
              analysisReader?.surface?.let { builder.addTarget(it) }
              builder.set(CaptureRequest.CONTROL_AF_MODE, initialSmoothAfMode)
              val (_, initialHwZoom, _) = applyZoomToBuilder(
                reqBuilder = builder,
                chars = chars,
                effectiveZoom = currentZoomLevel,
                targetSession = currentSessionTarget,
                minZ = currentMinZoom,
                maxZ = currentMaxZoom,
              )
              applyAeFpsRangeToBuilder(
                reqBuilder = builder,
                chars = chars,
                mode = currentCaptureMode,
                nightEngaged = currentIsNightSightEngaged,
              )
              appliedHardwareZoom = initialHwZoom
              currentOnHardwareZoomChanged(initialHwZoom)
              previewBuilder = builder

              @Suppress("DEPRECATION")
              fun createStandardSession(
                includeAnalysisSurface: Boolean = true,
                includeStillSurface: Boolean = true,
              ) {
                try {
                  val previewTargetSurfaces = buildList {
                    add(surface)
                    if (includeAnalysisSurface) {
                      analysisReader?.surface?.let { add(it) }
                    }
                  }
                  val sessionOutputs = buildList {
                    addAll(previewTargetSurfaces)
                    if (includeStillSurface) {
                      stillReader?.surface?.let { add(it) }
                    }
                  }
                  val previewReqBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                    previewTargetSurfaces.forEach { addTarget(it) }
                    set(CaptureRequest.CONTROL_AF_MODE, initialSmoothAfMode)
                  }
                  val (_, stdHwZoom, _) = applyZoomToBuilder(
                    reqBuilder = previewReqBuilder,
                    chars = chars,
                    effectiveZoom = currentZoomLevel,
                    targetSession = currentSessionTarget,
                    minZ = currentMinZoom,
                    maxZ = currentMaxZoom,
                  )
                  applyAeFpsRangeToBuilder(
                    reqBuilder = previewReqBuilder,
                    chars = chars,
                    mode = currentCaptureMode,
                    nightEngaged = currentIsNightSightEngaged,
                  )
                  appliedHardwareZoom = stdHwZoom
                  currentOnHardwareZoomChanged(stdHwZoom)
                  previewBuilder = previewReqBuilder
                  device.createCaptureSession(
                    sessionOutputs,
                    object : CameraCaptureSession.StateCallback() {
                      override fun onConfigured(session: CameraCaptureSession) {
                        if (isDisposed || !isLifecycleResumed) {
                          try {
                            session.close()
                          } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                          return
                        }
                        isStillSurfaceAttached = includeStillSurface && stillReader != null
                        openedSession = session
                        captureSession = session
                        try {
                          session.setRepeatingRequest(
                            previewReqBuilder.build(),
                            previewCaptureCallback,
                            mainHandler,
                          )
                        } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                      }

                      override fun onConfigureFailed(session: CameraCaptureSession) {
                        if (isDisposed || !isLifecycleResumed) return
                        when {
                          includeAnalysisSurface && includeStillSurface && analysisReader != null -> {
                            latestAnalysisBitmapRef?.set(null)
                            createStandardSession(includeAnalysisSurface = false, includeStillSurface = true)
                          }
                          includeStillSurface && stillReader != null -> {
                            isStillSurfaceAttached = false
                            createStandardSession(includeAnalysisSurface = false, includeStillSurface = false)
                          }
                          includeAnalysisSurface && analysisReader != null -> {
                            latestAnalysisBitmapRef?.set(null)
                            createStandardSession(includeAnalysisSurface = false, includeStillSurface = false)
                          }
                        }
                      }
                    },
                    mainHandler,
                  )
                } catch (_: Throwable) {
                  if (!isDisposed && isLifecycleResumed) {
                    if (includeAnalysisSurface && includeStillSurface) {
                      latestAnalysisBitmapRef?.set(null)
                      createStandardSession(includeAnalysisSurface = false, includeStillSurface = true)
                    } else if (includeStillSurface) {
                      isStillSurfaceAttached = false
                      createStandardSession(includeAnalysisSurface = false, includeStillSurface = false)
                    }
                  }
                }
              }

              val stillController = object : CameraHardwareStillController {
                override suspend fun capturePhoto(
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
                ): Bitmap? {
                  if (isDisposed || !isLifecycleResumed) return null
                  val dev = openedDevice ?: return null
                  val captureRotDegrees = CameraEngine.computePreviewCaptureRotationDegrees(
                    deviceOrientationDegrees = deviceOrientationDegrees,
                    displayRotationDegrees = displayRotationDegrees,
                  )

                  // Path A: Android 12+ (API 31+) Vendor CameraExtensionCharacteristics.EXTENSION_NIGHT
                  if (useNightSight &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    selectedCamera.supportsNightExtension &&
                    requestedPhysicalCameraId == null &&
                    activeMediaRecorder == null
                  ) {
                    val vendorNightBmp = tryCaptureWithHardwareNightExtension(
                      dev = dev,
                      aspectRatio = aspectRatio,
                      residualZoom = residualZoom,
                      deviceOrientationDegrees = deviceOrientationDegrees,
                      mirrorFront = mirrorFront,
                      filter = filter,
                      exposureEv = exposureEv,
                      onProgress = onProgress,
                    )
                    if (vendorNightBmp != null) {
                      return vendorNightBmp
                    }
                  }

                  // Path B / C: Universal Camera2 YUV_420_888 Multi-Frame Burst (Night Sight) or Crisp Single Still
                  val sReader = stillReader
                  val sThread = stillThread
                  val session = openedSession
                  if (sReader == null || sThread == null || session == null || !isStillSurfaceAttached) {
                    return null
                  }
                  val stillHandler = Handler(sThread.looper)

                  // Drain any stale buffered frames before starting burst
                  while (true) {
                    val stale = try {
                      sReader.acquireNextImage()
                    } catch (_: Throwable) {
                      null
                    } ?: break
                    try {
                      stale.close()
                    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                  }

                  // If hardware AF is mid-sweep, allow a brief bounded settle wait (up to 350ms) so still
                  // captures don't fire while the lens is actively moving.
                  val settleDeadlineMs = android.os.SystemClock.uptimeMillis() + 350L
                  while (!isDisposed &&
                    isLifecycleResumed &&
                    hardwareAfStatusRef.get().isScanning &&
                    android.os.SystemClock.uptimeMillis() < settleDeadlineMs
                  ) {
                    delay(25L)
                  }

                  val targetCount = if (useNightSight) burstPlan.totalFrames.coerceIn(3, 8) else 1
                  val includeHighlightFrame = useNightSight && burstPlan.includeHighlightProtectionFrame
                  val evRange: Range<Int>? = try {
                    chars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
                  } catch (_: Throwable) {
                    null
                  }

                  fun evToSteps(targetEv: Float): Int? {
                    if (evRange == null || evRange.upper <= evRange.lower) return null
                    val norm = ((targetEv - MIN_CAMERA_EXPOSURE_EV) / (MAX_CAMERA_EXPOSURE_EV - MIN_CAMERA_EXPOSURE_EV))
                      .coerceIn(0f, 1f)
                    return (evRange.lower + norm * (evRange.upper - evRange.lower)).roundToInt()
                      .coerceIn(evRange.lower, evRange.upper)
                  }

                  val activeStillAfMode = lastAppliedAfMode ?: initialSmoothAfMode
                  val activeStillAfRect = lastAppliedAfMeteringRect
                  val stillMaxAfRegions = chars.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0

                  val requests = ArrayList<CaptureRequest>(targetCount)
                  for (idx in 0 until targetCount) {
                    val isHighlightReq = includeHighlightFrame && idx == 0
                    val reqBuilder = dev.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                      addTarget(sReader.surface)
                      addTarget(surface)
                      set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                      set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
                      set(CaptureRequest.CONTROL_AF_MODE, activeStillAfMode)
                      if (stillMaxAfRegions > 0 && activeStillAfRect != null) {
                        set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(activeStillAfRect))
                      }
                      try {
                        set(
                          CaptureRequest.NOISE_REDUCTION_MODE,
                          if (useNightSight) {
                            CaptureRequest.NOISE_REDUCTION_MODE_FAST
                          } else {
                            CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
                          },
                        )
                      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                      if (!useNightSight) {
                        try {
                          set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
                        } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                      }
                    }
                    applyZoomToBuilder(
                      reqBuilder = reqBuilder,
                      chars = chars,
                      effectiveZoom = currentZoomLevel,
                      targetSession = currentSessionTarget,
                      minZ = currentMinZoom,
                      maxZ = currentMaxZoom,
                    )
                    val reqEv = when {
                      isHighlightReq -> (currentExposureEv + burstPlan.highlightFrameEvOffset)
                        .coerceIn(MIN_CAMERA_EXPOSURE_EV, MAX_CAMERA_EXPOSURE_EV)
                      useNightSight -> (currentExposureEv + burstPlan.baseExposureBoostEv)
                        .coerceIn(MIN_CAMERA_EXPOSURE_EV, MAX_CAMERA_EXPOSURE_EV)
                      else -> currentExposureEv
                    }
                    evToSteps(reqEv)?.let { steps ->
                      try {
                        reqBuilder.set(CaptureRequest.CONTROL_AE_EXPOSURE_COMPENSATION, steps)
                      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                    }
                    requests.add(reqBuilder.build())
                  }

                  val timeoutMs = if (useNightSight) 3200L else 1200L
                  val capturedFrames: List<CameraYuvFrame> = withTimeoutOrNull(timeoutMs) {
                    suspendCancellableCoroutine { cont ->
                      val collected = ArrayList<CameraYuvFrame>(targetCount)
                      var finished = false
                      sReader.setOnImageAvailableListener(
                        { reader ->
                          val img = try {
                            reader.acquireNextImage()
                          } catch (_: Throwable) {
                            null
                          } ?: return@setOnImageAvailableListener
                          try {
                            if (!finished && img.planes.size >= 3) {
                              val p0 = img.planes[0]
                              val p1 = img.planes[1]
                              val p2 = img.planes[2]
                              val yBytes = ByteArray(p0.buffer.remaining()).also { p0.buffer.get(it) }
                              val uBytes = ByteArray(p1.buffer.remaining()).also { p1.buffer.get(it) }
                              val vBytes = ByteArray(p2.buffer.remaining()).also { p2.buffer.get(it) }
                              val frameIdx = collected.size
                              val isHi = includeHighlightFrame && frameIdx == 0
                              collected.add(
                                CameraYuvFrame(
                                  yBytes = yBytes,
                                  uBytes = uBytes,
                                  vBytes = vBytes,
                                  width = img.width,
                                  height = img.height,
                                  yRowStride = p0.rowStride,
                                  uvRowStride = p1.rowStride,
                                  uvPixelStride = p1.pixelStride,
                                  isHighlightProtectionFrame = isHi,
                                  evOffset = if (isHi) burstPlan.highlightFrameEvOffset else 0f,
                                )
                              )
                              val frac = 0.12f + (collected.size.toFloat() / targetCount.toFloat()) * 0.72f
                              mainHandler.post { onProgress(frac.coerceIn(0.12f, 0.85f)) }
                              if (collected.size >= targetCount) {
                                finished = true
                                reader.setOnImageAvailableListener(null, null)
                                if (cont.isActive) cont.resume(collected.toList())
                              }
                            }
                          } catch (_: Throwable) {
                            // Ignore malformed single frame
                          } finally {
                            try {
                              img.close()
                            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                          }
                        },
                        stillHandler,
                      )
                      cont.invokeOnCancellation {
                        try {
                          sReader.setOnImageAvailableListener(null, null)
                        } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                      }
                      try {
                        if (requests.size == 1) {
                          session.capture(requests[0], null, stillHandler)
                        } else {
                          session.captureBurst(requests, null, stillHandler)
                        }
                      } catch (_: Throwable) {
                        finished = true
                        sReader.setOnImageAvailableListener(null, null)
                        if (cont.isActive) cont.resume(collected.toList())
                      }
                    }
                  }.orEmpty()

                  try {
                    sReader.setOnImageAvailableListener(null, null)
                  } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }

                  if (capturedFrames.isEmpty()) return null
                  onProgress(0.90f)
                  return withContext(Dispatchers.Default) {
                    CameraEngine.mergeNightSightYuvFrames(
                      frames = capturedFrames,
                      sensorOrientationDegrees = sensorOrientation,
                      lensFacing = currentLensFacing,
                      mirrorFront = mirrorFront,
                      aspectRatio = aspectRatio,
                      residualZoom = residualZoom,
                      outputRotationDegrees = captureRotDegrees,
                      useNightSight = useNightSight,
                      filter = filter,
                      exposureEv = exposureEv,
                      maxLongEdgePx = 2560,
                    )
                  }
                }

                @SuppressLint("NewApi")
                private suspend fun tryCaptureWithHardwareNightExtension(
                  dev: CameraDevice,
                  aspectRatio: CameraAspectRatio,
                  residualZoom: Float,
                  deviceOrientationDegrees: Int,
                  mirrorFront: Boolean,
                  filter: CameraColorFilter,
                  exposureEv: Float,
                  onProgress: (Float) -> Unit,
                ): Bitmap? {
                  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
                  val extChars = try {
                    manager.getCameraExtensionCharacteristics(cameraId)
                  } catch (_: Throwable) {
                    null
                  } ?: return null
                  val supportedExts = try {
                    extChars.supportedExtensions
                  } catch (_: Throwable) {
                    emptyList()
                  }
                  if (!supportedExts.contains(CameraExtensionCharacteristics.EXTENSION_NIGHT)) {
                    return null
                  }
                  val jpegSizes = try {
                    extChars.getExtensionSupportedSizes(
                      CameraExtensionCharacteristics.EXTENSION_NIGHT,
                      ImageFormat.JPEG,
                    )
                  } catch (_: Throwable) {
                    emptyList()
                  }
                  if (jpegSizes.isEmpty()) return null
                  val targetRatio = chosenSize.first.toFloat() / chosenSize.second.coerceAtLeast(1).toFloat()
                  val chosenJpegSize = jpegSizes
                    .filter { maxOf(it.width, it.height) <= 4096 }
                    .ifEmpty { jpegSizes }
                    .minByOrNull { sz ->
                      val r = sz.width.toFloat() / sz.height.coerceAtLeast(1).toFloat()
                      abs(r - targetRatio) * 10f - (sz.width.toLong() * sz.height.toLong()).toFloat() / 12_000_000f
                    } ?: return null

                  val extThread = HandlerThread("CameraNightExtThread").apply { start() }
                  val extHandler = Handler(extThread.looper)
                  val extExecutor = java.util.concurrent.Executor { cmd -> extHandler.post(cmd) }
                  val jpegReader = ImageReader.newInstance(
                    chosenJpegSize.width,
                    chosenJpegSize.height,
                    ImageFormat.JPEG,
                    2,
                  )
                  var extSessionRef: CameraExtensionSession? = null
                  return try {
                    try {
                      openedSession?.close()
                    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                    openedSession = null
                    captureSession = null

                    val jpegBytes: ByteArray? = withTimeoutOrNull(5500L) {
                      suspendCancellableCoroutine { cont ->
                        var completed = false
                        jpegReader.setOnImageAvailableListener(
                          { reader ->
                            val img = try {
                              reader.acquireLatestImage()
                            } catch (_: Throwable) {
                              null
                            } ?: return@setOnImageAvailableListener
                            try {
                              if (!completed && img.planes.isNotEmpty()) {
                                val buf = img.planes[0].buffer
                                val bytes = ByteArray(buf.remaining()).also { buf.get(it) }
                                completed = true
                                if (cont.isActive) cont.resume(bytes)
                              }
                            } finally {
                              try {
                                img.close()
                              } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                            }
                          },
                          extHandler,
                        )

                        val outputs = listOf(
                          OutputConfiguration(surface),
                          OutputConfiguration(jpegReader.surface),
                        )
                        val extConfig = ExtensionSessionConfiguration(
                          CameraExtensionCharacteristics.EXTENSION_NIGHT,
                          outputs,
                          extExecutor,
                          object : CameraExtensionSession.StateCallback() {
                            override fun onConfigured(extSession: CameraExtensionSession) {
                              if (isDisposed || !isLifecycleResumed || completed) {
                                try {
                                  extSession.close()
                                } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                                if (!completed && cont.isActive) {
                                  completed = true
                                  cont.resume(null)
                                }
                                return
                              }
                              extSessionRef = extSession
                              try {
                                val prevReq = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                  addTarget(surface)
                                }
                                applyZoomToBuilder(
                                  reqBuilder = prevReq,
                                  chars = chars,
                                  effectiveZoom = currentZoomLevel,
                                  targetSession = currentSessionTarget,
                                  minZ = currentMinZoom,
                                  maxZ = currentMaxZoom,
                                )
                                extSession.setRepeatingRequest(
                                  prevReq.build(),
                                  extExecutor,
                                  object : CameraExtensionSession.ExtensionCaptureCallback() {},
                                )

                                extHandler.postDelayed(
                                  {
                                    if (completed || isDisposed || !isLifecycleResumed) return@postDelayed
                                    try {
                                      val orientHint = CameraEngine.computeSensorOutputOrientationDegrees(
                                        sensorOrientationDegrees = sensorOrientation,
                                        deviceOrientationDegrees = deviceOrientationDegrees,
                                        lensFacing = currentLensFacing,
                                      )
                                      val stillReq = dev.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                        addTarget(jpegReader.surface)
                                        try {
                                          set(CaptureRequest.JPEG_ORIENTATION, orientHint)
                                        } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                                      }
                                      applyZoomToBuilder(
                                        reqBuilder = stillReq,
                                        chars = chars,
                                        effectiveZoom = currentZoomLevel,
                                        targetSession = currentSessionTarget,
                                        minZ = currentMinZoom,
                                        maxZ = currentMaxZoom,
                                      )
                                      extSession.capture(
                                        stillReq.build(),
                                        extExecutor,
                                        object : CameraExtensionSession.ExtensionCaptureCallback() {
                                          override fun onCaptureProcessProgressed(
                                            session: CameraExtensionSession,
                                            request: CaptureRequest,
                                            progress: Int,
                                          ) {
                                            val p = (progress / 100f).coerceIn(0.10f, 0.96f)
                                            mainHandler.post { onProgress(p) }
                                          }

                                          override fun onCaptureFailed(
                                            session: CameraExtensionSession,
                                            request: CaptureRequest,
                                          ) {
                                            if (!completed && cont.isActive) {
                                              completed = true
                                              cont.resume(null)
                                            }
                                          }
                                        },
                                      )
                                    } catch (_: Throwable) {
                                      if (!completed && cont.isActive) {
                                        completed = true
                                        cont.resume(null)
                                      }
                                    }
                                  },
                                  110L,
                                )
                              } catch (_: Throwable) {
                                if (!completed && cont.isActive) {
                                  completed = true
                                  cont.resume(null)
                                }
                              }
                            }

                            override fun onConfigureFailed(extSession: CameraExtensionSession) {
                              if (!completed && cont.isActive) {
                                completed = true
                                cont.resume(null)
                              }
                            }
                          },
                        )
                        dev.createExtensionSession(extConfig)
                      }
                    }

                    if (jpegBytes != null && jpegBytes.size > 128) {
                      withContext(Dispatchers.Default) {
                        val decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                        if (decoded != null && decoded.width > 16 && decoded.height > 16) {
                          val cropped = cropAndMirrorVendorStillBitmap(
                            src = decoded,
                            aspectRatio = aspectRatio,
                            residualZoom = residualZoom,
                            mirrorFront = currentLensFacing == CameraLensFacing.FRONT && mirrorFront,
                          )
                          if (filter != CameraColorFilter.NONE || abs(exposureEv) >= 0.05f) {
                            CameraEngine.applyPhotoEnhancementsToBitmap(
                              bitmap = cropped,
                              filter = filter,
                              exposureEv = exposureEv,
                              nightMode = CameraNightMode.OFF,
                            )
                          } else {
                            cropped
                          }
                        } else {
                          null
                        }
                      }
                    } else {
                      null
                    }
                  } catch (_: Throwable) {
                    null
                  } finally {
                    try {
                      extSessionRef?.close()
                    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                    try {
                      jpegReader.close()
                    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                    try {
                      extThread.quitSafely()
                    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                    if (!isDisposed && isLifecycleResumed && openedDevice != null && activeMediaRecorder == null) {
                      mainHandler.post { createStandardSession() }
                    }
                  }
                }
              }
              currentOnStillControllerReady(stillController)

              val videoController = object : CameraHardwareVideoController {
                @Suppress("DEPRECATION")
                override fun startRecording(outputFile: File, deviceOrientationDegrees: Int): Boolean {
                  if (isDisposed || !isLifecycleResumed) return false
                  val dev = openedDevice ?: return false
                  val prevSurface = surface
                  releaseActiveRecorder(stopFirst = false)
                  return try {
                    outputFile.parentFile?.mkdirs()
                    val recorderSizes = chars
                      .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                      ?.getOutputSizes(MediaRecorder::class.java)
                      ?.filter { maxOf(it.width, it.height) <= 1920 && minOf(it.width, it.height) <= 1080 }
                      .orEmpty()
                    val targetRatio = chosenSize.first.toFloat() / chosenSize.second.coerceAtLeast(1).toFloat()
                    val chosenVideoSize = recorderSizes
                      .minByOrNull { sz ->
                        val ratio = sz.width.toFloat() / sz.height.coerceAtLeast(1).toFloat()
                        abs(ratio - targetRatio) * 10f - (sz.width * sz.height).toFloat() / 2_073_600f
                      }
                    val videoW = chosenVideoSize?.width ?: 1280
                    val videoH = chosenVideoSize?.height ?: 720
                    val hasAudio = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    val orientationHint = CameraEngine.computeSensorOutputOrientationDegrees(
                      sensorOrientationDegrees = sensorOrientation,
                      deviceOrientationDegrees = deviceOrientationDegrees,
                      lensFacing = lensFacing,
                    )
                    val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                      MediaRecorder(context)
                    } else {
                      MediaRecorder()
                    }
                    if (hasAudio) {
                      recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                    }
                    recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
                    recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    recorder.setOutputFile(outputFile.absolutePath)
                    recorder.setVideoEncodingBitRate(8_000_000)
                    recorder.setVideoFrameRate(30)
                    recorder.setVideoSize(videoW, videoH)
                    recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                    if (hasAudio) {
                      recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                      recorder.setAudioEncodingBitRate(128_000)
                      recorder.setAudioSamplingRate(44_100)
                    }
                    recorder.setOrientationHint(orientationHint)
                    recorder.prepare()

                    val recorderSurface = recorder.surface
                    activeMediaRecorder = recorder
                    activeRecordingFile = outputFile
                    isRecorderStarted = false

                    val recordBuilder = dev.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                      addTarget(prevSurface)
                      addTarget(recorderSurface)
                      set(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
                      )
                    }
                    val (_, recHwZoom, _) = applyZoomToBuilder(
                      reqBuilder = recordBuilder,
                      chars = chars,
                      effectiveZoom = currentZoomLevel,
                      targetSession = currentSessionTarget,
                      minZ = currentMinZoom,
                      maxZ = currentMaxZoom,
                    )
                    applyAeFpsRangeToBuilder(
                      reqBuilder = recordBuilder,
                      chars = chars,
                      mode = CameraCaptureMode.VIDEO,
                      nightEngaged = currentIsNightSightEngaged,
                    )
                    appliedHardwareZoom = recHwZoom
                    currentOnHardwareZoomChanged(recHwZoom)
                    latestAnalysisBitmapRef?.set(null)

                    try {
                      openedSession?.close()
                    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                    openedSession = null
                    captureSession = null
                    isStillSurfaceAttached = false

                    dev.createCaptureSession(
                      listOf(prevSurface, recorderSurface),
                      object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                          if (isDisposed || !isLifecycleResumed || activeMediaRecorder !== recorder) {
                            try {
                              session.close()
                            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                            releaseActiveRecorder(stopFirst = false)
                            return
                          }
                          openedSession = session
                          captureSession = session
                          previewBuilder = recordBuilder
                          try {
                            session.setRepeatingRequest(
                              recordBuilder.build(),
                              previewCaptureCallback,
                              mainHandler,
                            )
                            recorder.start()
                            isRecorderStarted = true
                          } catch (_: Throwable) {
                            releaseActiveRecorder(stopFirst = false)
                            createStandardSession()
                          }
                        }

                        override fun onConfigureFailed(session: CameraCaptureSession) {
                          releaseActiveRecorder(stopFirst = false)
                          if (!isDisposed && isLifecycleResumed) {
                            createStandardSession()
                          }
                        }
                      },
                      mainHandler,
                    )
                    true
                  } catch (_: Throwable) {
                    releaseActiveRecorder(stopFirst = false)
                    false
                  }
                }

                override fun stopRecording(): Boolean {
                  val ok = releaseActiveRecorder(stopFirst = true)
                  if (!isDisposed && isLifecycleResumed && openedDevice != null) {
                    try {
                      openedSession?.close()
                    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                    openedSession = null
                    captureSession = null
                    createStandardSession()
                  }
                  return ok
                }
              }
              currentOnVideoControllerReady(videoController)

              if (requestedPhysicalCameraId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                  val outputConfigs = buildList {
                    add(
                      OutputConfiguration(surface).apply {
                        setPhysicalCameraId(requestedPhysicalCameraId)
                      }
                    )
                    analysisReader?.surface?.let { analysisSurface ->
                      add(
                        OutputConfiguration(analysisSurface).apply {
                          setPhysicalCameraId(requestedPhysicalCameraId)
                        }
                      )
                    }
                    stillReader?.surface?.let { stillSurface ->
                      add(
                        OutputConfiguration(stillSurface).apply {
                          setPhysicalCameraId(requestedPhysicalCameraId)
                        }
                      )
                    }
                  }
                  val sessionConfig = SessionConfiguration(
                    SessionConfiguration.SESSION_REGULAR,
                    outputConfigs,
                    ContextCompat.getMainExecutor(context),
                    object : CameraCaptureSession.StateCallback() {
                      override fun onConfigured(session: CameraCaptureSession) {
                        if (isDisposed || !isLifecycleResumed) {
                          try {
                            session.close()
                          } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                          return
                        }
                        isStillSurfaceAttached = stillReader != null
                        openedSession = session
                        captureSession = session
                        try {
                          session.setRepeatingRequest(
                            builder.build(),
                            previewCaptureCallback,
                            mainHandler,
                          )
                        } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
                      }

                      override fun onConfigureFailed(session: CameraCaptureSession) {
                        if (!isDisposed && isLifecycleResumed) {
                          createStandardSession()
                        }
                      }
                    },
                  )
                  device.createCaptureSession(sessionConfig)
                } catch (_: Throwable) {
                  createStandardSession()
                }
              } else {
                createStandardSession()
              }
            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
          }

          override fun onDisconnected(device: CameraDevice) {
            isOpeningOrOpened = false
            currentOnVideoControllerReady(null)
            currentOnStillControllerReady(null)
            releaseActiveRecorder(stopFirst = false)
            try {
              device.close()
            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
            openedDevice = null
            cameraDevice = null
            captureSession = null
            if (!isDisposed && isLifecycleResumed) {
              mainHandler.removeCallbacks(retryRunnable)
              mainHandler.postDelayed(retryRunnable, 350L)
            }
          }

          override fun onError(device: CameraDevice, error: Int) {
            isOpeningOrOpened = false
            currentOnVideoControllerReady(null)
            currentOnStillControllerReady(null)
            releaseActiveRecorder(stopFirst = false)
            try {
              device.close()
            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
            openedDevice = null
            cameraDevice = null
            captureSession = null
            if (!isDisposed && isLifecycleResumed) {
              mainHandler.removeCallbacks(retryRunnable)
              mainHandler.postDelayed(retryRunnable, 350L)
            }
          }
        },
        mainHandler,
      )
    } catch (_: Throwable) {
      isOpeningOrOpened = false
      if (!isDisposed && isLifecycleResumed) {
        mainHandler.removeCallbacks(retryRunnable)
        mainHandler.postDelayed(retryRunnable, 350L)
      }
    }

    onDispose {
      isDisposed = true
      isOpeningOrOpened = false
      mainHandler.removeCallbacks(retryRunnable)
      currentOnVideoControllerReady(null)
      currentOnStillControllerReady(null)
      activePreviewCaptureCallback = null
      releaseActiveRecorder(stopFirst = true)
      try {
        manager.unregisterAvailabilityCallback(availabilityCallback)
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        openedSession?.close()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        openedDevice?.close()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        previewSurface?.release()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        activeAnalysisReader?.close()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        activeAnalysisThread?.quitSafely()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        activeStillReader?.close()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      try {
        activeStillThread?.quitSafely()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
      isStillSurfaceAttached = false
      latestAnalysisBitmapRef?.set(null)
      captureSession = null
      cameraDevice = null
      previewBuilder = null
      appliedHardwareZoom = 1.0f
      lastAppliedAfTarget = null
      lastAppliedAfUptimeMs = 0L
      lastAppliedAfMode = null
      lastAppliedAfMeteringRect = null
      lastAppliedManualOverride = false
      lastAppliedControlSignature = null
      hardwareAfStatusRef.set(CameraHardwareAfStatus())
      currentOnHardwareZoomChanged(1.0f)
    }
  }

  AndroidView(
    factory = { ctx ->
      TextureView(ctx).apply {
        isOpaque = false
        addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
          val w = right - left
          val h = bottom - top
          if (w > 0 && h > 0 && (w != oldRight - oldLeft || h != oldBottom - oldTop)) {
            applyCenterCropTransform(this@apply, viewWidth = w, viewHeight = h)
          }
        }
        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
          override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
            textureViewInstance = this@apply
            currentOnTextureViewReady(this@apply)
            applyCenterCropTransform(this@apply, viewWidth = width, viewHeight = height)
            surfaceReadyTrigger++
          }

          override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
            applyCenterCropTransform(this@apply, viewWidth = width, viewHeight = height)
          }

          override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
            currentOnTextureViewReady(null)
            textureViewInstance = null
            return true
          }

          override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
            currentOnPreviewFrameUpdated?.invoke()
          }
        }
      }
    },
    update = { tv ->
      applyCenterCropTransform(tv)
    },
    modifier = modifier.graphicsLayer {
      val sensorTarget = CameraEngine.computeSensorTargetZoom(
        effectiveZoom = CameraEngine.coerceZoom(
          zoom = zoomLevel,
          minZoom = minZoom,
          maxZoom = maxZoom,
        ),
        activeCameraOpticalZoom = sessionTarget.activeSensorOpticalZoom,
        isSeamlessLogicalStream = sessionTarget.isSeamlessLogicalStream,
      )
      val clampedZoom = CameraEngine.computeResidualDigitalZoom(
        sensorTargetZoom = sensorTarget,
        appliedHardwareZoom = appliedHardwareZoom,
      )
      scaleX = clampedZoom
      scaleY = clampedZoom
    },
  )
}


private fun cropAndMirrorVendorStillBitmap(
  src: Bitmap,
  aspectRatio: CameraAspectRatio,
  residualZoom: Float,
  mirrorFront: Boolean,
): Bitmap {
  val w = src.width
  val h = src.height
  if (w <= 16 || h <= 16) return src
  val isLandscape = w > h
  val basePortraitRatio = aspectRatio.portraitWidthToHeightRatio
  val targetRatio = if (basePortraitRatio == null) {
    w.toFloat() / h.toFloat()
  } else if (isLandscape) {
    1f / basePortraitRatio
  } else {
    basePortraitRatio
  }
  val srcRatio = w.toFloat() / h.toFloat()
  val ratioCropW: Float
  val ratioCropH: Float
  if (srcRatio > targetRatio) {
    ratioCropW = h * targetRatio
    ratioCropH = h.toFloat()
  } else {
    ratioCropW = w.toFloat()
    ratioCropH = w / targetRatio
  }
  val zoom = residualZoom.coerceIn(1.0f, MAX_CAMERA_ZOOM * 2f)
  val finalCropW = (ratioCropW / zoom).roundToInt().coerceIn(16, w)
  val finalCropH = (ratioCropH / zoom).roundToInt().coerceIn(16, h)
  val left = ((w - finalCropW) / 2).coerceIn(0, w - finalCropW)
  val top = ((h - finalCropH) / 2).coerceIn(0, h - finalCropH)
  if (left == 0 && top == 0 && finalCropW == w && finalCropH == h && !mirrorFront) {
    return src
  }
  val matrix = android.graphics.Matrix().apply {
    if (mirrorFront) {
      postScale(-1f, 1f)
    }
  }
  return try {
    Bitmap.createBitmap(src, left, top, finalCropW, finalCropH, matrix, true)
  } catch (_: Throwable) {
    src
  }
}


