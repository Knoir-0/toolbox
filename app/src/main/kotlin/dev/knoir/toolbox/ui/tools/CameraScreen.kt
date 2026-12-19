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
import dev.knoir.toolbox.ui.main.Tool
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

private tailrec fun Context.findHostActivity(): Activity? {
  return when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
  modifier: Modifier = Modifier,
  initialDirectory: File? = null,
  initialCaptureMode: CameraCaptureMode? = null,
  initialFormat: CameraPhotoFormat? = null,
  systemCamerasOverride: List<CameraSystemDevice>? = null,
  deviceOrientationOverride: Int? = null,
  nightTelemetryOverride: CameraNightTelemetry? = null,
  notesRepository: NotesRepository? = null,
  onOpenGallery: ((File) -> Unit)? = null,
  onOpenNotes: (() -> Unit)? = null,
  onOpenColorPicker: ((String) -> Unit)? = null,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val haptic = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()

  val effectiveNotesRepo = remember(context, notesRepository, isInspection) {
    notesRepository ?: if (isInspection) {
      InMemoryNotesRepository()
    } else {
      SharedPreferencesNotesRepository(context)
    }
  }

  val prefs = remember(context, isInspection) {
    if (isInspection) null
    else context.getSharedPreferences(CAMERA_PREFS_NAME, Context.MODE_PRIVATE)
  }

  val userRoot = remember(isInspection) {
    if (isInspection) File("/storage/emulated/0") else FileManagerEngine.getUserRootDirectory()
  }

  val fallbackBaseDir = remember(context, isInspection) {
    if (isInspection) null else (context.getExternalFilesDir(null) ?: context.filesDir)
  }

  // Detect all available system cameras (all back, front, and physical multi-camera lenses)
  val systemCameras = remember(context, isInspection, systemCamerasOverride) {
    systemCamerasOverride?.takeIf { it.isNotEmpty() } ?: if (isInspection) {
      CameraEngine.getDefaultFallbackSystemCameras()
    } else {
      CameraEngine.detectSystemCameras(context)
    }
  }

  // Persisted camera configuration states
  var captureMode by rememberSaveable {
    mutableStateOf(initialCaptureMode ?: CameraCaptureMode.DEFAULT)
  }

  LaunchedEffect(CameraEngine.pendingCaptureModeRequest) {
    val pending = CameraEngine.consumePendingCaptureModeRequest() ?: return@LaunchedEffect
    captureMode = pending.mode
  }

  LaunchedEffect(captureMode) {
    if (!isInspection) {
      CameraWidgets.saveActiveCaptureMode(context, captureMode)
    }
  }

  var lensFacing by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_LENS, null)
    mutableStateOf(CameraLensFacing.fromNameOrDefault(saved))
  }

  var selectedCameraId by rememberSaveable {
    val savedId = prefs?.getString(PREF_KEY_CAMERA_ID, null)
    val initialDevice = CameraEngine.resolveSelectedCamera(
      cameras = systemCameras,
      requestedCameraId = savedId,
      fallbackFacing = lensFacing,
    )
    mutableStateOf(initialDevice.cameraId)
  }

  val selectedCamera = remember(systemCameras, selectedCameraId, lensFacing) {
    CameraEngine.resolveSelectedCamera(
      cameras = systemCameras,
      requestedCameraId = selectedCameraId,
      fallbackFacing = lensFacing,
    )
  }

  val backSystemCameras = remember(systemCameras) {
    CameraEngine.getCamerasForFacing(systemCameras, CameraLensFacing.BACK)
  }

  val frontSystemCameras = remember(systemCameras) {
    CameraEngine.getCamerasForFacing(systemCameras, CameraLensFacing.FRONT)
  }

  LaunchedEffect(selectedCamera.cameraId, selectedCamera.lensFacing) {
    if (selectedCameraId != selectedCamera.cameraId) {
      selectedCameraId = selectedCamera.cameraId
    }
    if (lensFacing != selectedCamera.lensFacing) {
      lensFacing = selectedCamera.lensFacing
    }
  }

  var flashMode by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_FLASH, null)
    mutableStateOf(CameraFlashMode.fromNameOrDefault(saved))
  }

  fun updateFlashMode(mode: CameraFlashMode) {
    flashMode = mode
    prefs?.edit()?.putString(PREF_KEY_CAMERA_FLASH, mode.name)?.apply()
  }

  var timerDuration by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_TIMER, null)
    mutableStateOf(CameraTimerDuration.fromNameOrDefault(saved))
  }

  fun updateTimerDuration(timer: CameraTimerDuration) {
    timerDuration = timer
    prefs?.edit()?.putString(PREF_KEY_CAMERA_TIMER, timer.name)?.apply()
  }

  var aspectRatio by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_ASPECT_RATIO, null)
    mutableStateOf(CameraAspectRatio.fromNameOrDefault(saved))
  }

  fun updateAspectRatio(ratio: CameraAspectRatio) {
    aspectRatio = ratio
    prefs?.edit()?.putString(PREF_KEY_CAMERA_ASPECT_RATIO, ratio.name)?.apply()
  }

  var gridOverlay by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_GRID, null)
    mutableStateOf(CameraGridOverlay.fromNameOrDefault(saved))
  }

  fun updateGridOverlay(grid: CameraGridOverlay) {
    gridOverlay = grid
    prefs?.edit()?.putString(PREF_KEY_CAMERA_GRID, grid.name)?.apply()
  }

  var colorFilter by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_FILTER, null)
    mutableStateOf(CameraColorFilter.fromNameOrDefault(saved))
  }

  fun updateColorFilter(filter: CameraColorFilter) {
    colorFilter = filter
    prefs?.edit()?.putString(PREF_KEY_CAMERA_FILTER, filter.name)?.apply()
  }

  var photoFormat by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_FORMAT, null)
    mutableStateOf(initialFormat ?: CameraPhotoFormat.fromNameOrDefault(saved))
  }

  fun updatePhotoFormat(format: CameraPhotoFormat) {
    photoFormat = format
    prefs?.edit()?.putString(PREF_KEY_CAMERA_FORMAT, format.name)?.apply()
  }

  var mirrorFrontCamera by rememberSaveable {
    val saved = prefs?.getBoolean(PREF_KEY_CAMERA_MIRROR_FRONT, false) ?: false
    mutableStateOf(saved)
  }

  fun updateMirrorFrontCamera(mirror: Boolean) {
    mirrorFrontCamera = mirror
    prefs?.edit()?.putBoolean(PREF_KEY_CAMERA_MIRROR_FRONT, mirror)?.apply()
  }

  // Floating Night Mode state: always defaults to Auto on fresh Camera launch, cycling Auto -> On -> Off
  var nightMode by rememberSaveable {
    mutableStateOf(CameraNightMode.DEFAULT)
  }

  fun updateNightMode(newNightMode: CameraNightMode) {
    nightMode = newNightMode
    prefs?.edit()?.putString(PREF_KEY_CAMERA_NIGHT_MODE, newNightMode.name)?.apply()
  }

  // QR Code Reader & Barcode Scanner states
  var scanFilter by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_SCAN_FILTER, null)
    mutableStateOf(CameraScanFilter.fromNameOrDefault(saved))
  }

  fun updateScanFilter(newFilter: CameraScanFilter) {
    scanFilter = newFilter
    prefs?.edit()?.putString(PREF_KEY_CAMERA_SCAN_FILTER, newFilter.name)?.apply()
  }

  var latestScannedCode by remember {
    mutableStateOf<CameraScannedCode?>(null)
  }

  fun recordScannedCode(code: CameraScannedCode, showToast: Boolean = false) {
    latestScannedCode = code
    if (showToast && !isInspection) {
      Toast.makeText(context, "Scanned ${code.format.shortBadge}: ${code.title}", Toast.LENGTH_SHORT).show()
    }
  }

  // Document OCR & Note Scanner states
  var notePreset by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_NOTE_PRESET, null)
    mutableStateOf(CameraNoteSamplePreset.fromNameOrDefault(saved))
  }

  fun updateNotePreset(preset: CameraNoteSamplePreset) {
    notePreset = preset
    prefs?.edit()?.putString(PREF_KEY_CAMERA_NOTE_PRESET, preset.name)?.apply()
  }

  var latestScannedDocument by remember {
    mutableStateOf<CameraScannedDocument?>(null)
  }

  var liveOcrDetectedDocument by remember {
    mutableStateOf<CameraScannedDocument?>(null)
  }

  var showInlineNotesScreen by remember {
    mutableStateOf(false)
  }

  // Live ML Kit Vision Tagging states (>= 50% confidence)
  var visionSamplePreset by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_VISION_PRESET, null)
    mutableStateOf(CameraVisionSamplePreset.fromNameOrDefault(saved))
  }

  var latestVisionResult by remember {
    mutableStateOf<CameraVisionAnalysisResult?>(
      if (isInspection && initialCaptureMode == CameraCaptureMode.VISION) {
        CameraEngine.buildVisionAnalysisResult(
          rawTags = CameraVisionSamplePreset.DEFAULT.sampleTags,
          confidenceThreshold = MIN_VISION_CONFIDENCE_THRESHOLD,
          inferenceLatencyMs = 15L,
          sourceDescription = CameraVisionSamplePreset.DEFAULT.sceneTitle,
        )
      } else {
        null
      }
    )
  }

  fun updateVisionSamplePreset(preset: CameraVisionSamplePreset) {
    visionSamplePreset = preset
    prefs?.edit()?.putString(PREF_KEY_CAMERA_VISION_PRESET, preset.name)?.apply()
  }

  // Automatically detected default photo directory of the device (usually /DCIM/Camera, or OEM camera directory)
  val cameraDirectory = remember(initialDirectory, context, userRoot, fallbackBaseDir, isInspection) {
    initialDirectory ?: if (isInspection) {
      File("/storage/emulated/0/DCIM/Camera")
    } else {
      CameraEngine.detectDefaultCameraDirectory(
        context = context,
        userRoot = userRoot,
        fallbackBaseDir = fallbackBaseDir,
      )
    }
  }

  val directoryDisplayPath = remember(cameraDirectory, userRoot) {
    CameraEngine.formatDirectoryDisplayPath(cameraDirectory, userRoot)
      .takeIf { it.isNotBlank() } ?: DEFAULT_CAMERA_FOLDER_DISPLAY
  }

  // Camera permission check
  var hasCameraPermission by remember {
    mutableStateOf(
      isInspection ||
        ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED,
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { permissions ->
    val camGranted = permissions[Manifest.permission.CAMERA] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    hasCameraPermission = camGranted
  }

  // Live camera adjustments & transient UI states
  val (activeMinZoom, activeMaxZoom) = remember(systemCameras, selectedCamera) {
    CameraEngine.resolveZoomRangeForFacing(
      cameras = systemCameras,
      facing = selectedCamera.lensFacing,
      activeCamera = selectedCamera,
    )
  }
  val activeFacingAutoZoomCameras = remember(systemCameras, selectedCamera.lensFacing) {
    CameraEngine.getAutoZoomCamerasForFacing(
      cameras = systemCameras,
      facing = selectedCamera.lensFacing,
    )
  }
  val activeSessionTarget = remember(selectedCamera, systemCameras) {
    CameraEngine.resolveHardwareSessionTarget(
      selectedCamera = selectedCamera,
      cameras = systemCameras,
    )
  }

  var zoomLevel by rememberSaveable {
    val initialFacingRange = CameraEngine.resolveZoomRangeForFacing(
      cameras = systemCameras,
      facing = selectedCamera.lensFacing,
      activeCamera = selectedCamera,
    )
    val initialZoom = if (CameraEngine.isAutoZoomEligible(selectedCamera)) {
      selectedCamera.opticalZoomFactor.coerceIn(initialFacingRange.first, initialFacingRange.second)
    } else {
      MIN_CAMERA_ZOOM.coerceIn(initialFacingRange.first, initialFacingRange.second)
    }
    mutableFloatStateOf(initialZoom)
  }
  var exposureEv by rememberSaveable { mutableFloatStateOf(0f) }
  var showZoomSlider by rememberSaveable { mutableStateOf(false) }
  var showAdjustmentsPanel by rememberSaveable { mutableStateOf(false) }
  var showFiltersBar by rememberSaveable { mutableStateOf(false) }

  fun selectCameraDevice(device: CameraSystemDevice, syncZoomToLens: Boolean = true) {
    selectedCameraId = device.cameraId
    lensFacing = device.lensFacing
    if (syncZoomToLens) {
      val facingRange = CameraEngine.resolveZoomRangeForFacing(
        cameras = systemCameras,
        facing = device.lensFacing,
        activeCamera = device,
      )
      zoomLevel = if (CameraEngine.isAutoZoomEligible(device)) {
        device.opticalZoomFactor.coerceIn(facingRange.first, facingRange.second)
      } else {
        MIN_CAMERA_ZOOM.coerceIn(facingRange.first, facingRange.second)
      }
    }
    prefs?.edit()
      ?.putString(PREF_KEY_CAMERA_ID, device.cameraId)
      ?.putString(PREF_KEY_CAMERA_LENS, device.lensFacing.name)
      ?.apply()
  }

  fun toggleFrontBackPrimaryCamera() {
    val nextDevice = CameraEngine.togglePrimaryFrontBackCamera(
      cameras = systemCameras,
      currentCameraId = selectedCamera.cameraId,
      currentFacing = selectedCamera.lensFacing,
    )
    selectCameraDevice(nextDevice)
  }

  // Smart ML Kit Object Detection Autofocus & 9-second Manual Focus Override state
  var smartAutoFocusTarget by remember {
    mutableStateOf(
      CameraEngine.selectSmartAutofocusTargetFromVisionTags(
        tags = visionSamplePreset.sampleTags,
      )
    )
  }
  var manualFocusTarget by remember { mutableStateOf<CameraSmartFocusTarget?>(null) }
  var focusPointNormalized by remember { mutableStateOf<Offset?>(null) }
  var focusSampledColorHex by remember { mutableStateOf<String?>(null) }
  var smartFocusSampledColorHex by remember { mutableStateOf<String?>(null) }
  var focusTriggerCounter by remember { mutableIntStateOf(0) }
  var smartFocusOneEuroState by remember { mutableStateOf<CameraAutofocusOneEuroState?>(null) }
  var smartFocusSwitchDebounceState by remember { mutableStateOf<CameraAutofocusSwitchDebounceState?>(null) }
  var hardwareAfStatus by remember { mutableStateOf(CameraHardwareAfStatus()) }
  var inlineColorPickerHex by rememberSaveable { mutableStateOf<String?>(null) }

  val activeFocusTarget = remember(manualFocusTarget, smartAutoFocusTarget) {
    manualFocusTarget ?: smartAutoFocusTarget
  }

  fun applyFilteredSmartFocusDetection(resolvedTarget: CameraSmartFocusTarget): CameraSmartFocusTarget {
    val nowMs = System.currentTimeMillis()
    val (nextDebounceState, confirmedTarget) = CameraEngine.debounceSmartAutofocusTargetSwitch(
      currentTarget = smartAutoFocusTarget,
      candidateTarget = resolvedTarget,
      debounceState = smartFocusSwitchDebounceState,
      nowMs = nowMs,
    )
    smartFocusSwitchDebounceState = nextDebounceState
    if (confirmedTarget === smartAutoFocusTarget) {
      return confirmedTarget
    }
    val (nextFilterState, filteredTarget) = CameraEngine.filterSmartAutofocusGoalWithOneEuro(
      state = smartFocusOneEuroState,
      rawTarget = confirmedTarget,
      nowMs = nowMs,
    )
    smartFocusOneEuroState = nextFilterState
    val merged = CameraEngine.mergeAsyncSmartFocusDetection(
      liveCurrentTarget = smartAutoFocusTarget,
      resolvedTarget = filteredTarget,
      nowMs = nowMs,
    ) ?: filteredTarget
    smartAutoFocusTarget = merged
    return merged
  }

  fun openColorInColorsTool(hex: String) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    manualFocusTarget = null
    focusPointNormalized = null
    if (onOpenColorPicker != null) {
      onOpenColorPicker(hex)
    } else {
      inlineColorPickerHex = hex
    }
  }

  // Manual tap-to-focus overrides smart ML Kit autofocus for 9 seconds (MANUAL_FOCUS_OVERRIDE_DURATION_MS)
  // before automatically gliding back to smart object detection autofocus.
  LaunchedEffect(focusTriggerCounter) {
    if (manualFocusTarget != null || focusPointNormalized != null) {
      delay(MANUAL_FOCUS_OVERRIDE_DURATION_MS)
      val expiringManual = manualFocusTarget
      if (expiringManual != null) {
        smartAutoFocusTarget = CameraEngine.handoffManualToSmartFocus(
          manualTarget = expiringManual,
          smartTarget = smartAutoFocusTarget,
        ) ?: smartAutoFocusTarget
        smartFocusOneEuroState = null
        smartFocusSwitchDebounceState = null
      }
      manualFocusTarget = null
      focusPointNormalized = null
    }
  }

  // Self-timer countdown state
  var countdownSecondsRemaining by remember { mutableIntStateOf(0) }
  val isCountingDown = countdownSecondsRemaining > 0

  // Shutter flash animation state
  var showShutterFlash by remember { mutableStateOf(false) }
  LaunchedEffect(showShutterFlash) {
    if (showShutterFlash) {
      delay(140L)
      showShutterFlash = false
    }
  }

  // Video recording state
  var isRecordingVideo by remember { mutableStateOf(false) }
  var elapsedVideoMs by remember { mutableLongStateOf(0L) }
  var activeVideoSession by remember { mutableStateOf<ActiveCameraVideoSession?>(null) }
  var refreshTrigger by remember { mutableIntStateOf(0) }

  // Optional live hardware TextureView reference for capturing real camera frames when available
  var activeTextureView by remember { mutableStateOf<TextureView?>(null) }
  var activeHardwareZoom by remember { mutableFloatStateOf(1.0f) }
  var activeVideoController by remember { mutableStateOf<CameraHardwareVideoController?>(null) }
  var activeStillController by remember { mutableStateOf<CameraHardwareStillController?>(null) }

  // Live Night Sight sensor telemetry, hysteresis low-light state, gyro stability & capture choreography
  var hardwareNightTelemetry by remember { mutableStateOf(CameraNightTelemetry()) }
  var liveGyroMagnitudeRadPerSec by remember { mutableFloatStateOf(0f) }
  var isLowLightDetected by remember {
    mutableStateOf(
      nightTelemetryOverride?.let {
        CameraEngine.evaluateAutoLowLightWithHysteresis(it, previouslyLowLight = false)
      } ?: false
    )
  }
  var isCapturingPhoto by remember { mutableStateOf(false) }
  var isCapturingNightPhoto by remember { mutableStateOf(false) }
  var nightCaptureProgress by remember { mutableFloatStateOf(0f) }
  var showScreenFillLightOverlay by remember { mutableStateOf(false) }

  val effectiveNightTelemetry = remember(nightTelemetryOverride, hardwareNightTelemetry, liveGyroMagnitudeRadPerSec) {
    val base = nightTelemetryOverride ?: hardwareNightTelemetry
    base.copy(
      gyroMagnitudeRadPerSec = if (nightTelemetryOverride != null) {
        nightTelemetryOverride.gyroMagnitudeRadPerSec
      } else {
        liveGyroMagnitudeRadPerSec
      },
    )
  }

  LaunchedEffect(effectiveNightTelemetry, exposureEv, nightTelemetryOverride) {
    val hasLiveSignal = nightTelemetryOverride != null ||
      effectiveNightTelemetry.exposureIndex != null ||
      effectiveNightTelemetry.averageLuma != null
    isLowLightDetected = if (hasLiveSignal) {
      CameraEngine.evaluateAutoLowLightWithHysteresis(
        telemetry = effectiveNightTelemetry,
        previouslyLowLight = isLowLightDetected,
        exposureEv = exposureEv,
      )
    } else {
      false
    }
  }

  val isNightModeSupportedInMode = CameraEngine.isNightModeSupportedInCaptureMode(captureMode)
  val willUseFrontScreenFillLight = isNightModeSupportedInMode &&
    captureMode != CameraCaptureMode.VIDEO &&
    CameraEngine.shouldUseFrontScreenFillLight(
      lensFacing = selectedCamera.lensFacing,
      hasHardwareFlash = selectedCamera.hasFlash,
      flashMode = flashMode,
      isLowLight = isLowLightDetected || nightMode == CameraNightMode.ON,
    )
  val isNightSightEngaged = isNightModeSupportedInMode && CameraEngine.shouldApplyNightSight(
    nightMode = nightMode,
    exposureEv = exposureEv,
    flashMode = flashMode,
    averageLuma = effectiveNightTelemetry.averageLuma,
    hasHardwareFlash = selectedCamera.hasFlash,
    telemetry = if (
      nightTelemetryOverride != null ||
      effectiveNightTelemetry.exposureIndex != null ||
      effectiveNightTelemetry.averageLuma != null
    ) {
      effectiveNightTelemetry
    } else {
      // Only trigger AUTO in viewfinder when real sensor/frame telemetry (or explicit override) reports low light
      CameraNightTelemetry(sensorIso = 100, exposureTimeNs = 8_000_000L)
    },
    previouslyLowLight = isLowLightDetected,
    screenFillLightActive = willUseFrontScreenFillLight,
  )
  val activeNightBurstPlan = remember(effectiveNightTelemetry) {
    CameraEngine.computeNightBurstPlan(effectiveNightTelemetry)
  }

  // Lightweight gyroscope stability tracker while Night Mode is active in still modes so steady hands
  // or braced phones automatically unlock extra temporal integration frames.
  DisposableEffect(context, isInspection, nightMode, captureMode) {
    val shouldTrackGyro = !isInspection &&
      nightMode != CameraNightMode.OFF &&
      (captureMode == CameraCaptureMode.PHOTO || captureMode == CameraCaptureMode.VISION)
    if (!shouldTrackGyro) {
      liveGyroMagnitudeRadPerSec = 0f
      return@DisposableEffect onDispose {}
    }
    val sensorMgr = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val gyroSensor = sensorMgr?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
      ?: return@DisposableEffect onDispose {}
    val gyroListener = object : SensorEventListener {
      private var smoothed = 0f
      override fun onSensorChanged(event: SensorEvent) {
        if (event.values.size >= 3) {
          val wx = event.values[0]
          val wy = event.values[1]
          val wz = event.values[2]
          val mag = sqrt(wx * wx + wy * wy + wz * wz)
          if (mag.isFinite()) {
            smoothed = smoothed * 0.75f + mag * 0.25f
            if (abs(smoothed - liveGyroMagnitudeRadPerSec) >= 0.015f) {
              liveGyroMagnitudeRadPerSec = smoothed
            }
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }
    try {
      sensorMgr.registerListener(gyroListener, gyroSensor, SensorManager.SENSOR_DELAY_UI)
    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
    onDispose {
      try {
        sensorMgr.unregisterListener(gyroListener)
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
    }
  }

  // Keep Compose frame clock active while an asynchronous hardware photo/Night Sight burst is running
  // so shutter progress animates smoothly and Compose UI tests wait cleanly via waitForIdle().
  LaunchedEffect(isCapturingPhoto) {
    while (isActive && isCapturingPhoto) {
      withFrameNanos { }
    }
  }

  fun computeActiveResidualZoom(): Float {
    val clampedEffective = CameraEngine.coerceZoom(
      zoom = zoomLevel,
      minZoom = activeMinZoom,
      maxZoom = activeMaxZoom,
    )
    val sensorTarget = CameraEngine.computeSensorTargetZoom(
      effectiveZoom = clampedEffective,
      activeCameraOpticalZoom = activeSessionTarget.activeSensorOpticalZoom,
      isSeamlessLogicalStream = activeSessionTarget.isSeamlessLogicalStream,
    )
    return CameraEngine.computeResidualDigitalZoom(
      sensorTargetZoom = sensorTarget,
      appliedHardwareZoom = activeHardwareZoom,
    )
  }

  fun applyUserZoomChange(requestedZoom: Float) {
    val clamped = CameraEngine.coerceZoom(
      zoom = requestedZoom,
      minZoom = activeMinZoom,
      maxZoom = activeMaxZoom,
    )
    val previousZoom = zoomLevel
    zoomLevel = clamped
    val nextCamera = CameraEngine.resolveCameraForZoom(
      cameras = systemCameras,
      currentCamera = selectedCamera,
      targetZoom = clamped,
      lockCaptureSession = isRecordingVideo,
    )
    if (nextCamera.cameraId != selectedCameraId) {
      selectedCameraId = nextCamera.cameraId
      lensFacing = nextCamera.lensFacing
      prefs?.edit()
        ?.putString(PREF_KEY_CAMERA_ID, nextCamera.cameraId)
        ?.putString(PREF_KEY_CAMERA_LENS, nextCamera.lensFacing.name)
        ?.apply()
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    } else if (abs(clamped - previousZoom) > 1e-4f) {
      val hitOpticalStop = CameraEngine.isAutoZoomEligible(selectedCamera) &&
        activeFacingAutoZoomCameras.any { stopCam ->
          abs(clamped - stopCam.opticalZoomFactor) < 1e-3f &&
            abs(previousZoom - stopCam.opticalZoomFactor) >= 1e-3f
        }
      if (hitOpticalStop) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
    }
  }

  val currentApplyPinchZoom by rememberUpdatedState<(Float) -> Unit> { zoomChange ->
    if (!isCountingDown && zoomChange != 1f) {
      val nextZoom = CameraEngine.calculatePinchZoom(
        currentZoom = zoomLevel,
        zoomChange = zoomChange,
        minZoom = activeMinZoom,
        maxZoom = activeMaxZoom,
      )
      applyUserZoomChange(nextZoom)
    }
  }

  // Physical device orientation tracking (independent of system rotation lock) so icons rotate
  // with the device while overlays remain fixed at the physical top/bottom, and captured media
  // is saved in the appropriate orientation.
  var sensorDeviceOrientationDegrees by remember { mutableIntStateOf(0) }
  val effectiveDeviceOrientationDegrees = remember(deviceOrientationOverride, sensorDeviceOrientationDegrees) {
    deviceOrientationOverride?.let { ((it % 360) + 360) % 360 } ?: sensorDeviceOrientationDegrees
  }

  DisposableEffect(context, isInspection, deviceOrientationOverride) {
    if (isInspection || deviceOrientationOverride != null) {
      return@DisposableEffect onDispose {}
    }
    val listener = object : OrientationEventListener(context, SensorManager.SENSOR_DELAY_UI) {
      override fun onOrientationChanged(orientation: Int) {
        if (orientation == ORIENTATION_UNKNOWN) return
        val snapped = CameraEngine.snapDeviceOrientationDegrees(
          rawOrientationDegrees = orientation,
          currentSnappedDegrees = sensorDeviceOrientationDegrees,
        )
        if (snapped != sensorDeviceOrientationDegrees) {
          sensorDeviceOrientationDegrees = snapped
        }
      }
    }
    try {
      if (listener.canDetectOrientation()) {
        listener.enable()
      }
    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
    onDispose {
      try {
        listener.disable()
      } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
    }
  }

  fun currentDisplayRotationDegrees(): Int {
    @Suppress("DEPRECATION")
    val rot = try {
      activeTextureView?.display?.rotation ?: Surface.ROTATION_0
    } catch (_: Throwable) {
      Surface.ROTATION_0
    }
    return when (rot) {
      Surface.ROTATION_90 -> 90
      Surface.ROTATION_180 -> 180
      Surface.ROTATION_270 -> 270
      else -> 0
    }
  }

  val snappedUiRotationDegrees = remember(effectiveDeviceOrientationDegrees) {
    CameraEngine.computeUiIconRotationDegrees(
      deviceOrientationDegrees = effectiveDeviceOrientationDegrees,
      displayRotationDegrees = currentDisplayRotationDegrees(),
    )
  }
  var iconRotationTargetDegrees by remember { mutableFloatStateOf(snappedUiRotationDegrees.toFloat()) }
  LaunchedEffect(snappedUiRotationDegrees) {
    iconRotationTargetDegrees = CameraEngine.computeShortestRotationTarget(
      currentAnimatedDegrees = iconRotationTargetDegrees,
      targetSnappedDegrees = snappedUiRotationDegrees,
    )
  }
  val iconRotationDegrees by animateFloatAsState(
    targetValue = iconRotationTargetDegrees,
    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
    label = "CameraIconOrientationRotation",
  )

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasCameraPermission = isInspection ||
          ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
          ) == PackageManager.PERMISSION_GRANTED
      } else if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
        countdownSecondsRemaining = 0
        if (isRecordingVideo || activeVideoSession != null) {
          val session = activeVideoSession
          activeVideoSession = null
          isRecordingVideo = false
          val savedFile = session?.stop()
          if (savedFile != null && !isInspection && savedFile.exists() && savedFile.length() > 0L) {
            try {
              MediaScannerConnection.scanFile(
                context,
                arrayOf(savedFile.absolutePath),
                arrayOf("video/mp4"),
                null,
              )
            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
          }
          refreshTrigger++
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      activeVideoSession?.stop()
      activeVideoSession = null
    }
  }

  LaunchedEffect(isRecordingVideo, activeVideoSession) {
    if (!isRecordingVideo) {
      elapsedVideoMs = 0L
      return@LaunchedEffect
    }
    val startMs = System.currentTimeMillis()
    while (isActive && isRecordingVideo) {
      elapsedVideoMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
      delay(100L)
    }
  }

  // List of captured media in current directory
  val capturedMedia = remember(cameraDirectory, refreshTrigger, isInspection) {
    if (isInspection) {
      listOf(
        CameraMediaItem(
          file = File("/storage/emulated/0/DCIM/Camera/IMG_20261110_173000.jpg"),
          name = "IMG_20261110_173000.jpg",
          path = "/storage/emulated/0/DCIM/Camera/IMG_20261110_173000.jpg",
          sizeBytes = 1_420_000L,
          lastModifiedMs = 1794353400000L,
          extension = "jpg",
          isVideo = false,
        ),
        CameraMediaItem(
          file = File("/storage/emulated/0/DCIM/Camera/VID_20261110_171500.mp4"),
          name = "VID_20261110_171500.mp4",
          path = "/storage/emulated/0/DCIM/Camera/VID_20261110_171500.mp4",
          sizeBytes = 4_850_000L,
          lastModifiedMs = 1794352500000L,
          extension = "mp4",
          isVideo = true,
          durationMs = 12_000L,
        ),
      )
    } else {
      CameraEngine.listCapturedMedia(cameraDirectory)
    }
  }

  // Dialog & cross-tool navigation states
  var showFolderSettingsDialog by remember { mutableStateOf(false) }
  var showCreateCodeDialog by rememberSaveable { mutableStateOf(false) }
  var scannedCodeToInspect by remember { mutableStateOf<CameraScannedCode?>(null) }
  var directoryForGallery by remember { mutableStateOf<File?>(null) }
  val openToolboxSettings = LocalOpenToolboxSettings.current

  RegisterToolSettings(Tool.CAMERA) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("camera_tool_settings_card"),
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = "Capture & Output",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Photo Format",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            CameraPhotoFormat.entries.forEach { fmt ->
              ToolboxPillNavigationItem(
                selected = photoFormat == fmt,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  updatePhotoFormat(fmt)
                  refreshTrigger++
                },
                label = fmt.displayName,
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Grid Overlay",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
          ) {
            CameraGridOverlay.entries.forEach { overlay ->
              ToolboxPillNavigationItem(
                selected = gridOverlay == overlay,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  updateGridOverlay(overlay)
                },
                label = overlay.displayName,
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Mirror Front Camera",
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Save selfies as previewed",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = mirrorFrontCamera,
            onCheckedChange = { enabled ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              updateMirrorFrontCamera(enabled)
              refreshTrigger++
            },
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Save Folder",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = directoryDisplayPath,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }

  // Live autofocus hex color sampling and transformed analysis frame capture.
  // Prefers the background Camera2 ImageReader (YUV_420_888) bitmap so the main UI/vsync thread
  // never stalls on TextureView.getBitmap(), falling back to TextureView only when unavailable
  // (e.g. during video recording or high-resolution QR scanning).
  val latestBackgroundAnalysisBitmapRef = remember {
    java.util.concurrent.atomic.AtomicReference<Bitmap?>(null)
  }
  var latestRawPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var lastPreviewGrabUptimeMs by remember { mutableLongStateOf(0L) }

  fun captureTransformedAnalysisBitmap(maxEdgePx: Int = 640, preferBackgroundStream: Boolean = false): Bitmap? {
    if (preferBackgroundStream) {
      val bgBmp = latestBackgroundAnalysisBitmapRef.get()
      if (bgBmp != null && bgBmp.width > 32 && bgBmp.height > 32) {
        return bgBmp
      }
    }
    return try {
      val tv = activeTextureView ?: return null
      if (!tv.isAvailable) return null
      val vw = tv.width
      val vh = tv.height
      val raw = if (vw > 32 && vh > 32) {
        val scale = minOf(1f, maxEdgePx.toFloat() / maxOf(vw, vh).toFloat())
        val targetW = (vw * scale).roundToInt().coerceAtLeast(64)
        val targetH = (vh * scale).roundToInt().coerceAtLeast(64)
        tv.getBitmap(targetW, targetH)
      } else {
        tv.getBitmap(maxEdgePx, maxEdgePx)
      } ?: return null

      if (raw.width <= 16 || raw.height <= 16) return null
      latestRawPreviewBitmap = raw
      lastPreviewGrabUptimeMs = android.os.SystemClock.uptimeMillis()
      val residualZoom = computeActiveResidualZoom()
      CameraEngine.transformCapturedPreviewBitmap(
        rawBitmap = raw,
        textureTransformMatrix = tv.getTransform(null),
        zoom = residualZoom,
        lensFacing = lensFacing,
        mirrorFront = false,
        viewWidth = if (vw > 32) vw else raw.width,
        viewHeight = if (vh > 32) vh else raw.height,
      )
    } catch (_: Throwable) {
      null
    }
  }

  // Continuous live frame QR & Barcode scanning when in SCANNER mode and hardware TextureView is rendering
  LaunchedEffect(captureMode, scanFilter, activeTextureView, zoomLevel, lensFacing, mirrorFrontCamera) {
    if (captureMode != CameraCaptureMode.SCANNER || isInspection) {
      return@LaunchedEffect
    }
    while (isActive && captureMode == CameraCaptureMode.SCANNER) {
      val alignedFrame = captureTransformedAnalysisBitmap(maxEdgePx = 640)
      if (alignedFrame != null && alignedFrame.width > 32 && alignedFrame.height > 32) {
        val decoded = withContext(Dispatchers.Default) {
          CameraEngine.decodeCodesFromBitmap(alignedFrame, filter = scanFilter)
        }
        if (decoded.isNotEmpty()) {
          val first = decoded.first()
          if (latestScannedCode?.rawValue != first.rawValue || latestScannedCode?.format != first.format) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            recordScannedCode(first, showToast = false)
          }
        }
      }
      delay(350L)
    }
  }

  fun performCodeScan() {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    showShutterFlash = true

    // 1. Try decoding from live hardware TextureView frame first (aspect- and zoom-aligned)
    val hwDecoded = try {
      val aligned = captureTransformedAnalysisBitmap(maxEdgePx = 800)
      if (aligned != null && aligned.width > 32 && aligned.height > 32) {
        CameraEngine.decodeCodesFromBitmap(aligned, filter = scanFilter)
      } else {
        emptyList()
      }
    } catch (_: Throwable) {
      emptyList()
    }

    if (hwDecoded.isNotEmpty()) {
      recordScannedCode(hwDecoded.first(), showToast = true)
      return
    }

    // 2. Fallback to decoding a synthetic target code through ZXing's pixel decoder pipeline when hardware frame is unavailable
    val fallbackPreset = CameraScanSamplePreset.presetsForFilter(scanFilter).first()
    val targetFormat = fallbackPreset.format
    val targetContent = fallbackPreset.payload

    val synthW = if (targetFormat.is2D) 360 else 440
    val synthH = if (targetFormat.is2D) 360 else 200
    val pixels = CameraEngine.renderCodeToArgbPixels(
      content = targetContent,
      format = targetFormat,
      width = synthW,
      height = synthH,
    )
    val decodedFromPixels = if (pixels != null) {
      CameraEngine.decodeCodesFromArgbPixels(
        pixels = pixels,
        width = synthW,
        height = synthH,
        filter = scanFilter,
      )
    } else {
      emptyList()
    }

    val resultCode = decodedFromPixels.firstOrNull() ?: CameraEngine.analyzeScannedPayload(
      rawValue = CameraEngine.normalizeBarcodeInputForEncoding(targetContent, targetFormat),
      format = targetFormat,
    )
    recordScannedCode(resultCode, showToast = true)
  }

  // Continuous live frame OCR document scanning when in NOTE mode and hardware TextureView is rendering
  LaunchedEffect(captureMode, activeTextureView, zoomLevel, lensFacing, mirrorFrontCamera) {
    if (captureMode != CameraCaptureMode.NOTE || isInspection) {
      return@LaunchedEffect
    }
    var recentPeakSharpness = 0f
    var consecutiveBlurSkips = 0
    while (isActive && captureMode == CameraCaptureMode.NOTE) {
      val alignedFrame = captureTransformedAnalysisBitmap(maxEdgePx = 1280)
      if (alignedFrame != null && alignedFrame.width > 32 && alignedFrame.height > 32) {
        val sharpness = withContext(Dispatchers.Default) {
          CameraEngine.estimateBitmapSharpness(alignedFrame)
        }
        // Decay peak sharpness slightly each cycle so moving to a softer scene adapts smoothly
        recentPeakSharpness = maxOf(sharpness, recentPeakSharpness * 0.92f)
        val isLikelyMotionBlur = recentPeakSharpness >= 120f &&
          sharpness < recentPeakSharpness * 0.35f &&
          consecutiveBlurSkips < 2

        if (isLikelyMotionBlur) {
          consecutiveBlurSkips++
        } else {
          consecutiveBlurSkips = 0
          val recognized = withContext(Dispatchers.Default) {
            CameraEngine.recognizeTextFromBitmapWithMlKit(
              bitmap = alignedFrame,
              mode = OcrRecognitionMode.LIVE_FAST,
            )
          }
          val stabilizedDoc = CameraEngine.selectStabilizedLiveOcrDocument(
            previousDoc = liveOcrDetectedDocument,
            candidateDoc = recognized,
          )
          if (stabilizedDoc != null) {
            liveOcrDetectedDocument = stabilizedDoc
          }
        }
      }
      delay(420L)
    }
  }

  fun performNoteDocumentScan() {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    showShutterFlash = true

    val initialDoc = (liveOcrDetectedDocument?.takeIf { it.rawText.isNotBlank() }
      ?: CameraEngine.analyzeScannedDocumentText(
        rawText = notePreset.sampleText,
        fallbackTitle = notePreset.defaultTitle,
      )).copy(savedNoteId = null)

    latestScannedDocument = initialDoc

    if (!isInspection) {
      Toast.makeText(context, "Scanned document: review and tap Add Note", Toast.LENGTH_SHORT).show()
    }

    // Grab a quick 3-frame high-res burst, select the sharpest frame, and run full adaptive
    // multi-pass ML Kit OCR (deskew + sharpen + orientation recovery) to refine the previewed document.
    coroutineScope.launch {
      val burstFrames = mutableListOf<Bitmap>()
      repeat(3) { idx ->
        val frame = captureTransformedAnalysisBitmap(maxEdgePx = 1600)
        if (frame != null && frame.width > 32 && frame.height > 32) {
          burstFrames.add(frame)
        }
        if (idx < 2) {
          delay(45L)
        }
      }
      if (burstFrames.isEmpty()) return@launch

      val bestFrame = withContext(Dispatchers.Default) {
        var best = burstFrames.first()
        var bestSharpness = CameraEngine.estimateBitmapSharpness(best)
        for (i in 1 until burstFrames.size) {
          val candidate = burstFrames[i]
          val score = CameraEngine.estimateBitmapSharpness(candidate)
          if (score > bestSharpness) {
            bestSharpness = score
            best = candidate
          }
        }
        best
      }

      try {
        val mlKitDoc = withContext(Dispatchers.Default) {
          CameraEngine.recognizeTextFromBitmapWithMlKit(
            bitmap = bestFrame,
            mode = OcrRecognitionMode.ADAPTIVE_FULL,
          )
        }
        val stabilized = CameraEngine.selectStabilizedLiveOcrDocument(
          previousDoc = liveOcrDetectedDocument,
          candidateDoc = mlKitDoc,
        )
        if (stabilized != null && stabilized.rawText.isNotBlank()) {
          liveOcrDetectedDocument = stabilized
          val currentDoc = latestScannedDocument
          // Only update in-place if the user hasn't already dismissed or saved the note
          if (currentDoc != null && currentDoc.savedNoteId == null) {
            latestScannedDocument = stabilized.copy(savedNoteId = null)
          }
        }
      } finally {
        for (frame in burstFrames) {
          if (frame !== bestFrame && frame !== latestRawPreviewBitmap && !frame.isRecycled) {
            frame.recycle()
          }
        }
      }
    }
  }

  fun addReviewedDocumentToNotes(document: CameraScannedDocument) {
    if (document.savedNoteId != null) return
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    val (savedDoc, savedNote) = CameraEngine.saveScannedDocumentToNotes(
      repository = effectiveNotesRepo,
      document = document,
      color = notePreset.noteColor,
    )
    latestScannedDocument = savedDoc
    if (!isInspection) {
      Toast.makeText(context, "Added note: ${savedNote.title}", Toast.LENGTH_SHORT).show()
    }
  }

  fun sampleHexFromRawPreview(
    normX: Float,
    normY: Float,
    rawBitmap: Bitmap? = latestRawPreviewBitmap,
  ): String? {
    val bmp = rawBitmap ?: return null
    if (bmp.width <= 8 || bmp.height <= 8) return null
    val tv = activeTextureView
    val transformMatrix = try {
      tv?.getTransform(null)
    } catch (_: Throwable) {
      null
    }
    val residualZoom = computeActiveResidualZoom()
    return CameraEngine.sampleLiveFocusColorHexFromRawTextureBitmap(
      rawBitmap = bmp,
      normX = normX,
      normY = normY,
      textureTransformMatrix = transformMatrix,
      zoom = residualZoom,
      lensFacing = lensFacing,
      mirrorFront = false,
      viewWidth = tv?.width?.takeIf { it > 32 } ?: bmp.width,
      viewHeight = tv?.height?.takeIf { it > 32 } ?: bmp.height,
      radiusPx = 5,
      filter = colorFilter,
      exposureEv = exposureEv,
      useNightSight = isNightSightEngaged,
    )
  }

  fun refreshLiveFocusColorSample(forceGrabBitmap: Boolean = false) {
    val bgAlignedBmp = if (!forceGrabBitmap) latestBackgroundAnalysisBitmapRef.get() else null
    if (bgAlignedBmp != null && bgAlignedBmp.width > 16 && bgAlignedBmp.height > 16) {
      val manualPoint = focusPointNormalized
      if (manualPoint != null) {
        focusSampledColorHex = CameraEngine.sampleCenterRadiusColorHexFromBitmap(
          bitmap = bgAlignedBmp,
          normX = manualPoint.x,
          normY = manualPoint.y,
          radiusPx = 5,
          filter = colorFilter,
          exposureEv = exposureEv,
          useNightSight = isNightSightEngaged,
        )
      }
      val smartTarget = smartAutoFocusTarget
      if (smartTarget != null) {
        smartFocusSampledColorHex = CameraEngine.sampleCenterRadiusColorHexFromBitmap(
          bitmap = bgAlignedBmp,
          normX = smartTarget.clampedX,
          normY = smartTarget.clampedY,
          radiusPx = 5,
          filter = colorFilter,
          exposureEv = exposureEv,
          useNightSight = isNightSightEngaged,
        )
      }
      return
    }

    val tv = activeTextureView
    val nowUptimeMs = android.os.SystemClock.uptimeMillis()
    var rawBmp = latestRawPreviewBitmap
    if (tv != null &&
      tv.isAvailable &&
      (forceGrabBitmap || rawBmp == null || (nowUptimeMs - lastPreviewGrabUptimeMs) >= 80L)
    ) {
      val grabbed = try {
        val vw = tv.width
        val vh = tv.height
        if (vw > 32 && vh > 32) {
          val scale = minOf(1f, 220f / maxOf(vw, vh).toFloat())
          val targetW = (vw * scale).roundToInt().coerceAtLeast(64)
          val targetH = (vh * scale).roundToInt().coerceAtLeast(64)
          tv.getBitmap(targetW, targetH)
        } else {
          tv.getBitmap(192, 192)
        }
      } catch (_: Throwable) {
        null
      }
      if (grabbed != null && grabbed.width > 8 && grabbed.height > 8) {
        rawBmp = grabbed
        latestRawPreviewBitmap = grabbed
        lastPreviewGrabUptimeMs = nowUptimeMs
      }
    }

    val manualPoint = focusPointNormalized
    if (manualPoint != null) {
      focusSampledColorHex = sampleHexFromRawPreview(
        normX = manualPoint.x,
        normY = manualPoint.y,
        rawBitmap = rawBmp,
      )
    }
    val smartTarget = smartAutoFocusTarget
    if (smartTarget != null) {
      smartFocusSampledColorHex = sampleHexFromRawPreview(
        normX = smartTarget.clampedX,
        normY = smartTarget.clampedY,
        rawBitmap = rawBmp,
      )
    }
  }

  // Re-sample the live autofocus hex color immediately whenever manual tap or camera visual
  // parameters (filter, exposure, zoom, lens, mirror) change. Live smart-AF glide color updates
  // are handled by the throttled ~12 Hz sampling loop below so vsync frames stay allocation-free.
  LaunchedEffect(
    focusPointNormalized,
    colorFilter,
    exposureEv,
    isNightSightEngaged,
    zoomLevel,
    lensFacing,
    mirrorFrontCamera,
    selectedCamera.cameraId,
  ) {
    refreshLiveFocusColorSample(forceGrabBitmap = false)
  }

  // Continuous live autofocus hex color sampling loop (~12 Hz) across all capture modes and during both
  // Smart Autofocus and 9-second Manual Tap-to-Focus overrides.
  LaunchedEffect(
    activeTextureView,
    hasCameraPermission,
    selectedCamera.cameraId,
    colorFilter,
    exposureEv,
    zoomLevel,
    lensFacing,
    mirrorFrontCamera,
  ) {
    if (isInspection || !hasCameraPermission || activeTextureView == null) {
      return@LaunchedEffect
    }
    while (isActive && activeTextureView != null) {
      refreshLiveFocusColorSample(forceGrabBitmap = false)
      delay(80L)
    }
  }

  // Continuous live frame ML Kit Object Detection for Smart Autofocus across camera modes.
  // Pauses automatic focus target updates while a 9-second manual focus override is active,
  // and defers to the Vision mode detection pipeline when in VISION mode so two detectors do not fight.
  LaunchedEffect(
    activeTextureView,
    selectedCamera.cameraId,
    zoomLevel,
    lensFacing,
    mirrorFrontCamera,
    manualFocusTarget,
    captureMode,
    colorFilter,
    exposureEv,
  ) {
    if (isInspection || manualFocusTarget != null || captureMode == CameraCaptureMode.VISION) {
      return@LaunchedEffect
    }
    while (isActive && manualFocusTarget == null && captureMode != CameraCaptureMode.VISION) {
      val alignedFrame = captureTransformedAnalysisBitmap(
        maxEdgePx = 360,
        preferBackgroundStream = true,
      )
      if (alignedFrame != null && alignedFrame.width > 32 && alignedFrame.height > 32) {
        val detectedTarget = withContext(Dispatchers.Default) {
          CameraEngine.detectSmartFocusObjectWithMlKit(
            bitmap = alignedFrame,
            previousTarget = smartAutoFocusTarget,
            fallbackToSalientRegion = true,
            streamMode = true,
            context = context,
            isHardwareAfScanning = hardwareAfStatus.isScanning,
          )
        }
        if (detectedTarget != null && manualFocusTarget == null) {
          val mergedTarget = applyFilteredSmartFocusDetection(detectedTarget)
          smartFocusSampledColorHex = CameraEngine.sampleCenterRadiusColorHexFromBitmap(
            bitmap = alignedFrame,
            normX = mergedTarget.clampedX,
            normY = mergedTarget.clampedY,
            radiusPx = 6,
            filter = colorFilter,
            exposureEv = exposureEv,
          )
        }
      }
      delay(240L)
    }
  }

  // Keep smart autofocus target synced with non-live Vision preset/snapshot results when not in a manual override
  LaunchedEffect(latestVisionResult, manualFocusTarget) {
    val result = latestVisionResult
    if (manualFocusTarget == null && result != null && result.sourceDescription != "Live Camera Frame") {
      val fromVision = CameraEngine.selectSmartAutofocusTargetFromVisionResult(
        result = result,
        previousTarget = smartAutoFocusTarget,
      )
      if (fromVision != null) {
        applyFilteredSmartFocusDetection(fromVision)
        refreshLiveFocusColorSample(forceGrabBitmap = false)
      }
    }
  }

  // Vsync-paced (`withFrameNanos`) trajectory-aware autofocus glide at native 60/90/120 Hz.
  // Stays alive across incoming ML Kit target updates (never cancelling mid-glide) and suspends
  // with zero CPU via `snapshotFlow` when settled at the destination.
  LaunchedEffect(isInspection, manualFocusTarget == null) {
    if (isInspection || manualFocusTarget != null) {
      return@LaunchedEffect
    }
    while (isActive && manualFocusTarget == null) {
      // Wait until the smart autofocus target needs to move
      snapshotFlow {
        val t = smartAutoFocusTarget
        t != null && (t.distanceToDesiredTarget > 0.0012f || t.speedNormPerSec > 0.004f)
      }.first { it }

      var lastFrameNanos = 0L
      while (isActive && manualFocusTarget == null) {
        val current = smartAutoFocusTarget ?: break
        if (current.distanceToDesiredTarget <= 0.0012f && current.speedNormPerSec <= 0.004f) {
          break
        }
        val frameNanos = withFrameNanos { it }
        if (lastFrameNanos == 0L) {
          lastFrameNanos = frameNanos
          continue
        }
        val dtSec = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(1f / 240f, 0.05f)
        lastFrameNanos = frameNanos
        val latest = smartAutoFocusTarget ?: break
        if (manualFocusTarget == null) {
          smartAutoFocusTarget = CameraEngine.stepStickyAutofocusTrajectory(
            currentTarget = latest,
            dtSeconds = dtSec,
            timestampMs = System.currentTimeMillis(),
          )
        }
      }
    }
  }

  // Continuous live frame ML Kit Object Detection & Image Labeling when in VISION mode and hardware TextureView is rendering
  LaunchedEffect(
    captureMode,
    activeTextureView,
    selectedCamera.cameraId,
    zoomLevel,
    lensFacing,
    mirrorFrontCamera,
    manualFocusTarget,
    colorFilter,
    exposureEv,
  ) {
    if (captureMode != CameraCaptureMode.VISION || isInspection) {
      return@LaunchedEffect
    }
    while (isActive && captureMode == CameraCaptureMode.VISION) {
      val alignedFrame = captureTransformedAnalysisBitmap(maxEdgePx = 640)
      if (alignedFrame != null && alignedFrame.width > 32 && alignedFrame.height > 32) {
        val currentSmart = smartAutoFocusTarget
        if (currentSmart != null && manualFocusTarget == null) {
          smartFocusSampledColorHex = CameraEngine.sampleCenterRadiusColorHexFromBitmap(
            bitmap = alignedFrame,
            normX = currentSmart.clampedX,
            normY = currentSmart.clampedY,
            radiusPx = 6,
            filter = colorFilter,
            exposureEv = exposureEv,
          )
        }
        val analyzed = withContext(Dispatchers.Default) {
          CameraEngine.recognizeVisionTagsFromBitmapWithMlKit(
            bitmap = alignedFrame,
            confidenceThreshold = MIN_VISION_CONFIDENCE_THRESHOLD,
            sourceDescription = "Live Camera Frame",
            previousResult = latestVisionResult,
            streamMode = true,
            context = context,
          )
        }
        if (analyzed != null) {
          if (analyzed.tags.isNotEmpty()) {
            latestVisionResult = analyzed
          } else if (latestVisionResult?.sourceDescription == "Live Camera Frame") {
            latestVisionResult = null
          }
          if (manualFocusTarget == null) {
            val visionFocus = CameraEngine.selectSmartAutofocusTargetFromVisionResult(
              result = analyzed,
              previousTarget = smartAutoFocusTarget,
            )
            if (visionFocus != null) {
              val mergedFocus = applyFilteredSmartFocusDetection(visionFocus)
              smartFocusSampledColorHex = CameraEngine.sampleCenterRadiusColorHexFromBitmap(
                bitmap = alignedFrame,
                normX = mergedFocus.clampedX,
                normY = mergedFocus.clampedY,
                radiusPx = 6,
                filter = colorFilter,
                exposureEv = exposureEv,
              )
            }
          }
        } else if (manualFocusTarget == null) {
          val fallbackFocus = withContext(Dispatchers.Default) {
            CameraEngine.detectSmartFocusObjectWithMlKit(
              bitmap = alignedFrame,
              previousTarget = smartAutoFocusTarget,
              fallbackToSalientRegion = true,
              streamMode = true,
              context = context,
              isHardwareAfScanning = hardwareAfStatus.isScanning,
            )
          }
          if (fallbackFocus != null && manualFocusTarget == null) {
            val mergedFocus = applyFilteredSmartFocusDetection(fallbackFocus)
            smartFocusSampledColorHex = CameraEngine.sampleCenterRadiusColorHexFromBitmap(
              bitmap = alignedFrame,
              normX = mergedFocus.clampedX,
              normY = mergedFocus.clampedY,
              radiusPx = 6,
              filter = colorFilter,
              exposureEv = exposureEv,
            )
          }
        }
      }
      delay(260L)
    }
  }

  fun performVisionAnalysis(triggerFeedback: Boolean = true) {
    if (triggerFeedback) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      showShutterFlash = true
    }

    val fallbackResult = CameraEngine.buildVisionAnalysisResult(
      rawTags = visionSamplePreset.sampleTags,
      confidenceThreshold = MIN_VISION_CONFIDENCE_THRESHOLD,
      inferenceLatencyMs = 16L,
      frameWidth = 640,
      frameHeight = 640,
      sourceDescription = visionSamplePreset.sceneTitle,
    )

    val currentLive = latestVisionResult?.takeIf {
      it.sourceDescription == "Live Camera Frame" && it.tags.isNotEmpty()
    }
    val initialResult = currentLive?.withThreshold(MIN_VISION_CONFIDENCE_THRESHOLD) ?: fallbackResult
    latestVisionResult = initialResult

    // Advance sample preset for subsequent fallback test triggers
    val nextPresetIndex = (visionSamplePreset.ordinal + 1) % CameraVisionSamplePreset.entries.size
    updateVisionSamplePreset(CameraVisionSamplePreset.entries[nextPresetIndex])

    // Also run on-device ML Kit Object Detection & Image Labeling asynchronously on the aligned hardware frame if available
    val alignedHardwareBitmap = captureTransformedAnalysisBitmap(maxEdgePx = 768)
    if (alignedHardwareBitmap != null && alignedHardwareBitmap.width > 32 && alignedHardwareBitmap.height > 32) {
      coroutineScope.launch {
        val hwResult = withContext(Dispatchers.Default) {
          CameraEngine.recognizeVisionTagsFromBitmapWithMlKit(
            bitmap = alignedHardwareBitmap,
            confidenceThreshold = MIN_VISION_CONFIDENCE_THRESHOLD,
            sourceDescription = "Live Camera Frame",
            previousResult = latestVisionResult,
            streamMode = false,
            context = context,
          )
        }
        if (hwResult != null && hwResult.tags.isNotEmpty()) {
          latestVisionResult = hwResult
        }
      }
    }
  }

  fun captureHardwarePreviewFrame(): Bitmap? {
    return try {
      val tv = activeTextureView
      val raw = if (tv != null && tv.isAvailable) tv.bitmap else null
      if (raw != null && tv != null && raw.width > 16 && raw.height > 16) {
        val residualZoom = computeActiveResidualZoom()
        val captureRotationDegrees = CameraEngine.computePreviewCaptureRotationDegrees(
          deviceOrientationDegrees = effectiveDeviceOrientationDegrees,
          displayRotationDegrees = currentDisplayRotationDegrees(),
        )
        CameraEngine.transformCapturedPreviewBitmap(
          rawBitmap = raw,
          textureTransformMatrix = tv.getTransform(null),
          zoom = residualZoom,
          lensFacing = lensFacing,
          mirrorFront = mirrorFrontCamera,
          outputRotationDegrees = captureRotationDegrees,
        )
      } else {
        null
      }
    } catch (_: Throwable) {
      null
    }
  }

  fun scanSavedMediaInGallery(file: File, mimeType: String) {
    if (isInspection || !file.exists() || file.length() <= 0L) return
    try {
      MediaScannerConnection.scanFile(
        context,
        arrayOf(file.absolutePath),
        arrayOf(mimeType),
        null,
      )
    } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
  }

  fun writePhotoBytesAndPublishToGallery(
    outputFile: File,
    bytes: ByteArray,
    mimeType: String,
  ): Boolean {
    if (bytes.size <= 64) return false
    val wroteDirectFile = try {
      outputFile.parentFile?.mkdirs()
      FileOutputStream(outputFile).use { fos ->
        fos.write(bytes)
        fos.flush()
      }
      outputFile.exists() && outputFile.length() > 64L
    } catch (_: Throwable) {
      false
    }
    if (wroteDirectFile) {
      scanSavedMediaInGallery(outputFile, mimeType)
      return true
    }
    if (!isInspection && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val savedViaMediaStore = try {
        val relativeSubpath = if (FileManagerEngine.isSameOrDescendant(cameraDirectory, userRoot)) {
          CameraEngine.formatDirectoryDisplayPath(cameraDirectory, userRoot)
            .trim('/')
            .ifEmpty { Environment.DIRECTORY_DCIM + "/Camera" }
        } else {
          Environment.DIRECTORY_DCIM + "/Camera"
        }
        val values = ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, outputFile.name)
          put(MediaStore.Images.Media.MIME_TYPE, mimeType)
          put(MediaStore.Images.Media.RELATIVE_PATH, relativeSubpath)
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
          }
          values.clear()
          values.put(MediaStore.Images.Media.IS_PENDING, 0)
          context.contentResolver.update(uri, values, null, null)
          true
        } else {
          false
        }
      } catch (_: Throwable) {
        false
      }
      if (savedViaMediaStore) {
        return true
      }
    }
    return false
  }

  fun performPhotoCapture() {
    if (isCapturingPhoto) return

    val captureOrientationDegrees = CameraEngine.computePreviewCaptureRotationDegrees(
      deviceOrientationDegrees = effectiveDeviceOrientationDegrees,
      displayRotationDegrees = currentDisplayRotationDegrees(),
    )
    val outputFile = CameraEngine.createTimestampedPhotoFile(
      directory = cameraDirectory,
      format = photoFormat,
    )

    val stillController = activeStillController
    val tv = activeTextureView
    val hasLiveHardware = !isInspection && (stillController != null || (tv != null && tv.isAvailable))
    val useFillLight = hasLiveHardware && !isRecordingVideo && willUseFrontScreenFillLight
    val useNightForShot = isNightModeSupportedInMode && !useFillLight && (
      nightMode == CameraNightMode.ON ||
        (nightMode == CameraNightMode.AUTO && (
          isLowLightDetected ||
            (!hasLiveHardware && CameraEngine.shouldApplyNightSight(nightMode, exposureEv, flashMode))
          ))
      )

    // Fast synchronous synthetic capture when no live hardware stream is active (e.g. headless/UI tests)
    if (!hasLiveHardware) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      if (!useNightForShot) {
        showShutterFlash = true
      }
      CameraEngine.captureSyntheticPhotoFile(
        outputFile = outputFile,
        lensFacing = lensFacing,
        aspectRatio = aspectRatio,
        filter = colorFilter,
        zoom = zoomLevel,
        exposureEv = exposureEv,
        mirrorFront = mirrorFrontCamera,
        flashMode = flashMode,
        nightMode = if (useNightForShot) CameraNightMode.ON else CameraNightMode.OFF,
        orientationDegrees = captureOrientationDegrees,
      )
      scanSavedMediaInGallery(outputFile, photoFormat.mimeType)
      refreshTrigger++
      if (!isInspection) {
        Toast.makeText(context, "Saved ${outputFile.name}", Toast.LENGTH_SHORT).show()
      }
      return
    }

    // Live hardware capture choreography (Multi-frame Night Sight / OEM EXTENSION_NIGHT / Screen Fill-Light / High-res Still)
    val capturedPlan = activeNightBurstPlan
    val capturedResidualZoom = computeActiveResidualZoom()
    val capturedAspectRatio = aspectRatio
    val capturedFilter = colorFilter
    val capturedEv = exposureEv
    val capturedFlash = flashMode
    val capturedNightMode = nightMode
    val capturedHasHwFlash = selectedCamera.hasFlash
    val capturedMirrorFront = mirrorFrontCamera
    val capturedFormat = photoFormat
    val capturedTelemetry = effectiveNightTelemetry
    val capturedDeviceOrient = effectiveDeviceOrientationDegrees
    val capturedDisplayRot = currentDisplayRotationDegrees()

    isCapturingPhoto = true
    if (useNightForShot && !isRecordingVideo) {
      // Dark-adapted shutter start: gentle tick + animated shutter progress ring instead of blinding white flash
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      isCapturingNightPhoto = true
      nightCaptureProgress = 0.08f
    } else if (!useFillLight) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      showShutterFlash = true
    } else {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    coroutineScope.launch {
      val hostActivity = if (useFillLight) context.findHostActivity() else null
      val previousScreenBrightness = hostActivity?.window?.attributes?.screenBrightness
      try {
        if (useFillLight) {
          showScreenFillLightOverlay = true
          if (hostActivity != null) {
            try {
              val lp = hostActivity.window.attributes
              lp.screenBrightness = 1.0f
              hostActivity.window.attributes = lp
            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
          }
          // Allow panel luminance & front camera auto-exposure to converge on illuminated face
          delay(220L)
        }

        val hwBitmap: Bitmap? = if (stillController != null && !isRecordingVideo) {
          stillController.capturePhoto(
            useNightSight = useNightForShot,
            burstPlan = capturedPlan,
            aspectRatio = capturedAspectRatio,
            residualZoom = capturedResidualZoom,
            deviceOrientationDegrees = capturedDeviceOrient,
            displayRotationDegrees = capturedDisplayRot,
            mirrorFront = capturedMirrorFront,
            filter = capturedFilter,
            exposureEv = capturedEv,
            onProgress = { p ->
              nightCaptureProgress = p.coerceIn(0.08f, 1.0f)
            },
          )
        } else {
          null
        } ?: run {
          val previewFrame = captureHardwarePreviewFrame()
          if (previewFrame != null) {
            if (useNightForShot) nightCaptureProgress = 0.72f
            withContext(Dispatchers.Default) {
              CameraEngine.applyPhotoEnhancementsToBitmap(
                bitmap = previewFrame,
                filter = capturedFilter,
                exposureEv = capturedEv,
                flashMode = capturedFlash,
                nightMode = if (useNightForShot) CameraNightMode.ON else capturedNightMode,
                hasHardwareFlash = capturedHasHwFlash,
                telemetry = capturedTelemetry,
                screenFillLightActive = useFillLight,
              )
            }
          } else {
            null
          }
        }

        if (useNightForShot || useFillLight) {
          nightCaptureProgress = 1.0f
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }

        val savedFromHardware = if (hwBitmap != null && hwBitmap.width > 16 && hwBitmap.height > 16) {
          withContext(Dispatchers.IO) {
            try {
              val bos = ByteArrayOutputStream()
              val fmt = if (capturedFormat == CameraPhotoFormat.PNG) {
                Bitmap.CompressFormat.PNG
              } else {
                Bitmap.CompressFormat.JPEG
              }
              val compressed = hwBitmap.compress(fmt, 92, bos)
              val bytes = bos.toByteArray()
              if (compressed) {
                writePhotoBytesAndPublishToGallery(
                  outputFile = outputFile,
                  bytes = bytes,
                  mimeType = capturedFormat.mimeType,
                )
              } else {
                false
              }
            } catch (_: Throwable) {
              false
            }
          }
        } else {
          false
        }

        if (!savedFromHardware) {
          withContext(Dispatchers.IO) {
            CameraEngine.captureSyntheticPhotoFile(
              outputFile = outputFile,
              lensFacing = lensFacing,
              aspectRatio = capturedAspectRatio,
              filter = capturedFilter,
              zoom = zoomLevel,
              exposureEv = capturedEv,
              mirrorFront = capturedMirrorFront,
              flashMode = capturedFlash,
              nightMode = if (useNightForShot) CameraNightMode.ON else CameraNightMode.OFF,
              orientationDegrees = captureOrientationDegrees,
            )
            scanSavedMediaInGallery(outputFile, capturedFormat.mimeType)
          }
        }

        refreshTrigger++
        if (!isInspection) {
          Toast.makeText(context, "Saved ${outputFile.name}", Toast.LENGTH_SHORT).show()
        }
      } finally {
        if (useFillLight) {
          showScreenFillLightOverlay = false
          if (hostActivity != null) {
            try {
              val lp = hostActivity.window.attributes
              lp.screenBrightness = previousScreenBrightness
                ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
              hostActivity.window.attributes = lp
            } catch (e: Throwable) { ToolboxLogger.w("CameraScreen", "Suppressed Throwable", e) }
          }
        }
        isCapturingNightPhoto = false
        nightCaptureProgress = 0f
        isCapturingPhoto = false
      }
    }
  }

  fun startVideoRecording() {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    val outputFile = CameraEngine.createTimestampedVideoFile(
      directory = cameraDirectory,
    )
    val captureOrientationDegrees = CameraEngine.computePreviewCaptureRotationDegrees(
      deviceOrientationDegrees = effectiveDeviceOrientationDegrees,
      displayRotationDegrees = currentDisplayRotationDegrees(),
    )
    val controller = activeVideoController
    val hwStarted = if (!isInspection && controller != null) {
      try {
        controller.startRecording(
          outputFile = outputFile,
          deviceOrientationDegrees = effectiveDeviceOrientationDegrees,
        )
      } catch (_: Throwable) {
        false
      }
    } else {
      false
    }
    val session = ActiveCameraVideoSession(
      outputFile = outputFile,
      orientationDegrees = captureOrientationDegrees,
      onStopHardwareRecorder = if (hwStarted && controller != null) {
        { controller.stopRecording() }
      } else {
        null
      },
    )
    session.start()
    activeVideoSession = session
    elapsedVideoMs = 0L
    isRecordingVideo = true
  }

  fun stopVideoRecording() {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    val session = activeVideoSession
    activeVideoSession = null
    isRecordingVideo = false
    val savedFile = session?.stop()
    if (savedFile != null) {
      scanSavedMediaInGallery(savedFile, "video/mp4")
    }
    refreshTrigger++
    if (savedFile != null && !isInspection) {
      Toast.makeText(context, "Saved ${savedFile.name}", Toast.LENGTH_SHORT).show()
    }
  }

  // Self-timer coroutine trigger
  fun triggerShutterAction() {
    if (isCountingDown) {
      // Cancel active countdown
      countdownSecondsRemaining = 0
      return
    }

    if (captureMode == CameraCaptureMode.SCANNER) {
      performCodeScan()
      return
    }

    if (captureMode == CameraCaptureMode.NOTE) {
      performNoteDocumentScan()
      return
    }

    if (captureMode == CameraCaptureMode.VISION) {
      if (timerDuration.seconds > 0) {
        coroutineScope.launch {
          var remaining = timerDuration.seconds
          while (remaining > 0) {
            countdownSecondsRemaining = remaining
            delay(1000L)
            if (countdownSecondsRemaining == 0) return@launch
            remaining--
          }
          countdownSecondsRemaining = 0
          performVisionAnalysis(triggerFeedback = false)
          performPhotoCapture()
        }
      } else {
        performVisionAnalysis(triggerFeedback = false)
        performPhotoCapture()
      }
      return
    }

    if (captureMode == CameraCaptureMode.VIDEO) {
      if (isRecordingVideo) {
        stopVideoRecording()
      } else {
        if (timerDuration.seconds > 0) {
          coroutineScope.launch {
            var remaining = timerDuration.seconds
            while (remaining > 0) {
              countdownSecondsRemaining = remaining
              delay(1000L)
              if (countdownSecondsRemaining == 0) return@launch
              remaining--
            }
            countdownSecondsRemaining = 0
            startVideoRecording()
          }
        } else {
          startVideoRecording()
        }
      }
    } else {
      if (timerDuration.seconds > 0) {
        coroutineScope.launch {
          var remaining = timerDuration.seconds
          while (remaining > 0) {
            countdownSecondsRemaining = remaining
            delay(1000L)
            if (countdownSecondsRemaining == 0) return@launch
            remaining--
          }
          countdownSecondsRemaining = 0
          performPhotoCapture()
        }
      } else {
        performPhotoCapture()
      }
    }
  }

  val activeGalleryDir = directoryForGallery
  if (activeGalleryDir != null) {
    val galleryRootDir = remember(activeGalleryDir.absolutePath, userRoot.absolutePath) {
      if (FileManagerEngine.isSameOrDescendant(activeGalleryDir, userRoot)) {
        userRoot
      } else {
        activeGalleryDir.parentFile ?: activeGalleryDir
      }
    }
    GalleryScreen(
      modifier = modifier,
      rootDirectory = galleryRootDir,
      initialAlbumDirectory = activeGalleryDir,
      onNavigateBack = {
        directoryForGallery = null
        refreshTrigger++
      },
    )
    return
  }

  if (showInlineNotesScreen) {
    BackHandler {
      showInlineNotesScreen = false
    }
    NotesScreen(
      modifier = modifier,
      repository = effectiveNotesRepo,
    )
    return
  }

  val activeInlineColorHex = inlineColorPickerHex
  if (activeInlineColorHex != null) {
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

  // Keep the display awake while the camera is in use.
  if (!isInspection) {
    val view = LocalView.current
    DisposableEffect(view) {
      view.keepScreenOn = true
      onDispose { view.keepScreenOn = false }
    }
  }

  // Measured height of the top controls overlay, used to pin the scanner box just beneath it.
  var topOverlayHeightPx by remember { mutableStateOf(0) }
  val density = LocalDensity.current

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(Color.Black)
      .testTag("camera_screen"),
  ) {
    val containerW = maxWidth
    val containerH = maxHeight

    val (frameW, frameH) = remember(containerW, containerH, aspectRatio) {
      val (w, h) = CameraEngine.calculateViewfinderDimensions(
        availableWidth = containerW.value,
        availableHeight = containerH.value,
        aspectRatio = aspectRatio,
      )
      Pair(w.dp, h.dp)
    }

    // 1. Full-Viewport Camera Stage (shrinks with black bars when aspect ratio does not match screen)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .toolboxScreenBackground(Color.Black)
        .testTag("camera_viewfinder_stage"),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .size(width = frameW, height = frameH)
          .clipToBounds()
          .background(Color.Black)
          .pointerInput(Unit) {
            detectTransformGestures { _, _, zoomChange, _ ->
              if (zoomChange != 1f) {
                currentApplyPinchZoom(zoomChange)
              }
            }
          }
          .pointerInput(colorFilter, exposureEv, lensFacing, zoomLevel, mirrorFrontCamera) {
            detectTapGestures { tapOffset ->
              if (size.width <= 0 || size.height <= 0) return@detectTapGestures
              val rawX = tapOffset.x / size.width.toFloat()
              val rawY = tapOffset.y / size.height.toFloat()
              if (!rawX.isFinite() || !rawY.isFinite()) return@detectTapGestures
              val normX = rawX.coerceIn(0.08f, 0.92f)
              val normY = rawY.coerceIn(0.08f, 0.92f)
              val manualTarget = CameraEngine.createManualFocusTarget(normX = normX, normY = normY)
              manualFocusTarget = manualTarget
              smartFocusSwitchDebounceState = null
              focusPointNormalized = Offset(manualTarget.clampedX, manualTarget.clampedY)
              refreshLiveFocusColorSample(forceGrabBitmap = true)
              focusTriggerCounter++
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
          }
          .testTag("camera_viewfinder_box"),
        contentAlignment = Alignment.Center,
      ) {
        // Hardware Camera2 Live Preview when camera permission is granted
        if (hasCameraPermission && !isInspection) {
          HardwareCamera2Preview(
            selectedCamera = selectedCamera,
            sessionTarget = activeSessionTarget,
            lensFacing = lensFacing,
            aspectRatio = aspectRatio,
            zoomLevel = zoomLevel,
            minZoom = activeMinZoom,
            maxZoom = activeMaxZoom,
            exposureEv = exposureEv,
            flashMode = flashMode,
            mirrorFront = mirrorFrontCamera,
            captureMode = captureMode,
            isNightSightEngaged = isNightSightEngaged,
            focusTarget = activeFocusTarget,
            onTextureViewReady = { tv -> activeTextureView = tv },
            onHardwareZoomChanged = { hwZoom -> activeHardwareZoom = hwZoom },
            onVideoControllerReady = { controller -> activeVideoController = controller },
            onStillControllerReady = { controller -> activeStillController = controller },
            onNightTelemetryUpdated = { telemetry -> hardwareNightTelemetry = telemetry },
            onHardwareAfStatusChanged = { status -> hardwareAfStatus = status },
            latestAnalysisBitmapRef = latestBackgroundAnalysisBitmapRef,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // QR Code & Barcode Scanner Viewfinder Reticle Overlay
        if (captureMode == CameraCaptureMode.SCANNER) {
          // Pin the reticle near the top of the screen, just below the top controls overlay.
          val frameTopInScreen = (containerH - frameH) / 2
          val topOverlayHeight = with(density) { topOverlayHeightPx.toDp() }
          val reticleTopInset = (topOverlayHeight + 24.dp - frameTopInScreen).coerceAtLeast(24.dp)
          ScannerReticleOverlayCanvas(
            scanFilter = scanFilter,
            hasDetectedCode = latestScannedCode != null,
            topInset = reticleTopInset,
            modifier = Modifier
              .fillMaxSize()
              .testTag("camera_scanner_reticle_overlay"),
          )
        }

        // Document OCR Note Scanner Viewfinder Reticle Overlay
        if (captureMode == CameraCaptureMode.NOTE) {
          val frameTopInScreen = (containerH - frameH) / 2
          val topOverlayHeight = with(density) { topOverlayHeightPx.toDp() }
          val reticleTopInset = (topOverlayHeight + 24.dp - frameTopInScreen).coerceAtLeast(24.dp)
          DocumentNoteReticleOverlayCanvas(
            hasScannedDocument = latestScannedDocument != null,
            topInset = reticleTopInset,
            modifier = Modifier
              .fillMaxSize()
              .testTag("camera_note_reticle_overlay"),
          )
        }

        // Live ML Kit Vision Dynamic Bounding Boxes Overlay
        if (captureMode == CameraCaptureMode.VISION) {
          val frameTopInScreen = (containerH - frameH) / 2
          val topOverlayHeight = with(density) { topOverlayHeightPx.toDp() }
          val reticleTopInset = (topOverlayHeight + 16.dp - frameTopInScreen).coerceAtLeast(16.dp)
          VisionReticleOverlayCanvas(
            visionResult = latestVisionResult,
            topInset = reticleTopInset,
            labelRotationDegrees = iconRotationDegrees,
            snappedLabelRotationDegrees = snappedUiRotationDegrees,
            modifier = Modifier
              .fillMaxSize()
              .testTag("camera_vision_reticle_overlay"),
          )
        }

        // Composition Grid Overlay (3x3, Golden Ratio, or Crosshair)
        if (gridOverlay != CameraGridOverlay.NONE) {
          ViewfinderGridOverlayCanvas(
            gridOverlay = gridOverlay,
            modifier = Modifier
              .fillMaxSize()
              .testTag("camera_grid_overlay_canvas"),
          )
        }

        // Self-Timer Countdown Overlay
        if (isCountingDown) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
            tonalElevation = 6.dp,
            modifier = Modifier
              .size(108.dp)
              .testTag("camera_timer_countdown_overlay"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = countdownSecondsRemaining.toString(),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                  .graphicsLayer { rotationZ = iconRotationDegrees }
                  .testTag("camera_timer_countdown_text"),
              )
            }
          }
        }

        // Shutter Flash Overlay (suppressed during dark-adapted Night Sight captures)
        if (showShutterFlash) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)),
          )
        }
      }
    }

    // Warm Front-Camera Screen Fill-Light Overlay (illuminates flashless front cameras before shutter read)
    if (showScreenFillLightOverlay) {
      val brightSchemeBase = if (MaterialTheme.colorScheme.surface.red > MaterialTheme.colorScheme.onSurface.red) {
        MaterialTheme.colorScheme.surface
      } else {
        MaterialTheme.colorScheme.onSurface
      }
      val warmFillLightColor = lerp(brightSchemeBase, MaterialTheme.colorScheme.tertiaryContainer, 0.22f)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .zIndex(2f)
          .background(warmFillLightColor.copy(alpha = 0.94f))
          .testTag("camera_screen_fill_light_overlay"),
      )
    }

    // Transparent Autofocus Reticle & Color Pill Overlay (rendered without elevating the opaque viewfinder stage above camera controls)
    Box(
      modifier = Modifier
        .size(width = frameW, height = frameH)
        .align(Alignment.Center)
        .zIndex(1f),
    ) {
      CameraFocusReticleOverlay(
        hasSmartAutoFocusTarget = smartAutoFocusTarget != null,
        smartAutoFocusPointProvider = {
          smartAutoFocusTarget?.let { Offset(it.clampedX, it.clampedY) }
        },
        manualFocusTarget = manualFocusTarget,
        focusPointNormalized = focusPointNormalized,
        focusSampledColorHex = focusSampledColorHex,
        smartFocusSampledColorHex = smartFocusSampledColorHex,
        lensFacing = lensFacing,
        colorFilter = colorFilter,
        exposureEv = exposureEv,
        useNightSight = isNightSightEngaged,
        iconRotationDegreesProvider = { iconRotationDegrees },
        onOpenColorInColorsTool = { hex -> openColorInColorsTool(hex) },
      )
    }

    // 2. Top Controls Overlay (Translucent Header + Permission Banner + Status/Telemetry Pills)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.TopCenter)
        .onSizeChanged { topOverlayHeightPx = it.height }
        .testTag("camera_top_overlay"),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("camera_top_bar"),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
          contentAlignment = Alignment.Center,
        ) {
          // Top Bar Quick Camera Controls: Flash, Timer, Aspect Ratio, Grid, Settings
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Flash Mode Cycle Button
            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                updateFlashMode(flashMode.next())
              },
              modifier = Modifier.testTag("camera_flash_button"),
            ) {
              Icon(
                imageVector = when (flashMode) {
                  CameraFlashMode.OFF -> Icons.Default.FlashOff
                  CameraFlashMode.AUTO -> Icons.Default.FlashAuto
                  CameraFlashMode.ON -> Icons.Default.FlashOn
                  CameraFlashMode.TORCH -> Icons.Default.Highlight
                },
                contentDescription = flashMode.displayName,
                tint = if (flashMode != CameraFlashMode.OFF) {
                  MaterialTheme.colorScheme.tertiary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
              )
            }

            // Self-Timer Cycle Button
            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                updateTimerDuration(timerDuration.next())
              },
              enabled = !isRecordingVideo && !isCountingDown,
              modifier = Modifier.testTag("camera_timer_button"),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
              ) {
                Icon(
                  imageVector = if (timerDuration == CameraTimerDuration.OFF) {
                    Icons.Default.TimerOff
                  } else {
                    Icons.Default.Timer
                  },
                  contentDescription = timerDuration.displayName,
                  tint = if (timerDuration != CameraTimerDuration.OFF) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                )
                if (timerDuration != CameraTimerDuration.OFF) {
                  Text(
                    text = timerDuration.shortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                      .align(Alignment.BottomEnd)
                      .offset(x = 4.dp, y = 4.dp)
                      .testTag("camera_timer_badge"),
                  )
                }
              }
            }

            // Aspect Ratio Pill Button
            val hexagonEnabled = currentHexagonIconButtons()
            val aspectPillShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(16.dp)
            Surface(
              shape = aspectPillShape,
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
              modifier = Modifier
                .clip(aspectPillShape)
                .clickable(enabled = !isRecordingVideo) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  updateAspectRatio(aspectRatio.next())
                }
                .testTag("camera_aspect_ratio_button"),
            ) {
              Text(
                text = aspectRatio.displayName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }

            // Grid Overlay Cycle Button
            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                updateGridOverlay(gridOverlay.next())
              },
              modifier = Modifier.testTag("camera_grid_button"),
            ) {
              Icon(
                imageVector = if (gridOverlay == CameraGridOverlay.NONE) {
                  Icons.Default.GridOff
                } else {
                  Icons.Default.GridOn
                },
                contentDescription = gridOverlay.displayName,
                tint = if (gridOverlay != CameraGridOverlay.NONE) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
              )
            }

            // Camera Settings Button
            IconButton(
              onClick = {
                if (openToolboxSettings != null) {
                  openToolboxSettings()
                } else {
                  showFolderSettingsDialog = true
                }
              },
              enabled = !isRecordingVideo,
              modifier = Modifier.testTag("camera_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Camera settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
              )
            }
          }
        }
      }

      // Optional Camera Permission Banner
      if (!hasCameraPermission) {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("camera_permission_banner"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = "Grant camera access for live optical viewfinder capture.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
            Button(
              onClick = {
                permissionLauncher.launch(
                  arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                )
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .padding(start = 8.dp)
                .testTag("allow_camera_permission_button"),
            ) {
              Text("Allow")
            }
          }
        }
      }

      // Top-Left & Top-Right Status Badges Overlay Row
      val hexagonEnabled = currentHexagonIconButtons()
      val statusPillShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(20.dp)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left: Recording indicator OR Lens + Filter pill
        if (isRecordingVideo) {
          Surface(
            shape = statusPillShape,
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.88f),
            modifier = Modifier.testTag("video_recording_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.error),
              )
              Text(
                text = "REC ${CameraEngine.formatTimerDurationMs(elapsedVideoMs)}",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.testTag("video_recording_timer_text"),
              )
            }
          }
        } else {
          Surface(
            shape = statusPillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
            modifier = Modifier
              .clip(statusPillShape)
              .clickable(enabled = !isCountingDown && systemCameras.size > 1) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                toggleFrontBackPrimaryCamera()
              }
              .testTag("viewfinder_status_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = buildString {
                  append(selectedCamera.shortLabel)
                  if (isNightSightEngaged) {
                    append(" • Night")
                  }
                  if (colorFilter != CameraColorFilter.NONE) {
                    append(" • ")
                    append(colorFilter.displayName)
                  }
                  if (gridOverlay != CameraGridOverlay.NONE) {
                    append(" • ")
                    append(gridOverlay.shortLabel)
                  }
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        // Right: Zoom & EV readout pill
        Surface(
          shape = statusPillShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
          modifier = Modifier
            .clip(statusPillShape)
            .clickable { showAdjustmentsPanel = !showAdjustmentsPanel }
            .testTag("viewfinder_telemetry_pill"),
        ) {
          Text(
            text = "${CameraEngine.formatZoomLabel(zoomLevel, minZoom = activeMinZoom, maxZoom = activeMaxZoom)} • ${CameraEngine.formatExposureEvLabel(exposureEv)}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }

    // 3. Bottom Controls Overlay (Night Mode + Device Camera Selector + Zoom Toggle + Expandable Sliders/Filters + Translucent Control Deck)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .testTag("camera_bottom_overlay"),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Dark-adapted Night Sight "Hold steady..." guidance pill during multi-frame burst integration
      AnimatedVisibility(
        visible = isCapturingNightPhoto,
        enter = fadeIn(tween(140)) + expandVertically(),
        exit = fadeOut(tween(140)) + shrinkVertically(),
      ) {
        val holdPillShape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(20.dp)
        Surface(
          shape = holdPillShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
          modifier = Modifier
            .padding(bottom = 8.dp)
            .testTag("camera_night_hold_steady_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Default.NightsStay,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = iconRotationDegrees },
            )
            Text(
              text = "Hold steady • ${activeNightBurstPlan.formattedDurationLabel}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      // Floating Night Mode Icon Button (left) + Detected System Cameras Pill Selector Bar (center) + Zoom Toggle Button (right)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp)
          .padding(bottom = 6.dp)
          .testTag("camera_lens_selector_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isNightModeSupportedInMode) {
          val nightContainerColor by animateColorAsState(
            targetValue = when {
              nightMode == CameraNightMode.ON -> MaterialTheme.colorScheme.primaryContainer
              nightMode == CameraNightMode.AUTO && isNightSightEngaged -> MaterialTheme.colorScheme.tertiaryContainer
              nightMode == CameraNightMode.AUTO -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
              else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
            },
            label = "NightModeButtonContainerColor",
          )
          val nightContentColor by animateColorAsState(
            targetValue = when {
              nightMode == CameraNightMode.ON -> MaterialTheme.colorScheme.onPrimaryContainer
              nightMode == CameraNightMode.AUTO && isNightSightEngaged -> MaterialTheme.colorScheme.onTertiaryContainer
              nightMode == CameraNightMode.AUTO -> MaterialTheme.colorScheme.onSurface
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            label = "NightModeButtonContentColor",
          )

          Surface(
            shape = CircleShape,
            color = nightContainerColor,
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .clickable(enabled = !isCountingDown && !isCapturingNightPhoto) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                updateNightMode(nightMode.next())
              }
              .testTag("camera_night_mode_button")
              .semantics {
                contentDescription = nightMode.displayName
              },
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
            ) {
              Icon(
                imageVector = if (nightMode == CameraNightMode.OFF) {
                  Icons.Default.BedtimeOff
                } else {
                  Icons.Default.NightsStay
                },
                contentDescription = null,
                tint = nightContentColor,
                modifier = Modifier.size(20.dp),
              )
              if (nightMode == CameraNightMode.AUTO) {
                Text(
                  text = "A",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = nightContentColor,
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 5.dp, bottom = 3.dp)
                    .clearAndSetSemantics {}
                    .testTag("camera_night_mode_auto_badge"),
                )
              }
            }
          }
        }

        val activeFacingCameras = if (selectedCamera.lensFacing == CameraLensFacing.FRONT) {
          frontSystemCameras.ifEmpty { systemCameras }
        } else {
          backSystemCameras.ifEmpty { systemCameras }
        }
        val facingSelectorTestTag = if (selectedCamera.lensFacing == CameraLensFacing.FRONT) {
          "camera_front_lens_selector_row"
        } else {
          "camera_back_lens_selector_row"
        }
        val hexagonEnabled = currentHexagonIconButtons()
        val lensBarOuterShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(24.dp)
        val lensPillShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(16.dp)
        Row(
          modifier = Modifier
            .weight(1f, fill = false)
            .clip(lensBarOuterShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(facingSelectorTestTag),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          activeFacingCameras.forEach { camera ->
            val isSelected = camera.cameraId == selectedCamera.cameraId
            val canSelectLens = !isCountingDown && (
              !isRecordingVideo ||
                CameraEngine.usesSameCaptureSession(selectedCamera, camera, systemCameras)
              )
            Surface(
              shape = lensPillShape,
              color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                Color.Transparent
              },
              modifier = Modifier
                .height(28.dp)
                .clip(lensPillShape)
                .clickable(enabled = canSelectLens) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectCameraDevice(camera)
                }
                .testTag("camera_device_pill_${camera.cameraId}")
                .semantics {
                  contentDescription = camera.displayName
                },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = if (camera.lensFacing == CameraLensFacing.FRONT) {
                    Icons.Default.CameraAlt
                  } else {
                    Icons.Default.PhotoCamera
                  },
                  contentDescription = null,
                  tint = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier
                    .size(12.dp)
                    .graphicsLayer { rotationZ = iconRotationDegrees },
                )
                Text(
                  text = camera.chipLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                  color = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  maxLines = 1,
                )
              }
            }
          }
        }

        val zoomContainerColor by animateColorAsState(
          targetValue = if (showZoomSlider) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
          },
          label = "ZoomButtonContainerColor",
        )
        val zoomContentColor by animateColorAsState(
          targetValue = if (showZoomSlider) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          label = "ZoomButtonContentColor",
        )

        Surface(
          shape = CircleShape,
          color = zoomContainerColor,
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(enabled = !isCountingDown) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              showZoomSlider = !showZoomSlider
            }
            .testTag("camera_zoom_button")
            .semantics {
              contentDescription = if (showZoomSlider) "Hide zoom slider" else "Show zoom slider"
            },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.ZoomIn,
              contentDescription = null,
              tint = zoomContentColor,
              modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = iconRotationDegrees },
            )
          }
        }
      }

      // Translucent Bottom Control Deck (Expandable Panels + Mode Tabs + Shutter Row)
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("camera_bottom_controls"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Expandable Pro Sliders Panel (Exposure Compensation with SlimDotSlider)
          AnimatedVisibility(
            visible = showAdjustmentsPanel,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("camera_adjustments_panel"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                // Exposure Compensation Slider
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Exposure,
                    contentDescription = "Exposure",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                      .size(18.dp)
                      .graphicsLayer { rotationZ = iconRotationDegrees },
                  )
                  Text(
                    text = "Exposure",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(64.dp),
                  )
                  SlimDotSlider(
                    value = exposureEv,
                    onValueChange = { exposureEv = CameraEngine.coerceExposureEv(it) },
                    valueRange = MIN_CAMERA_EXPOSURE_EV..MAX_CAMERA_EXPOSURE_EV,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("camera_exposure_slider"),
                  )
                  Text(
                    text = CameraEngine.formatExposureEvLabel(exposureEv),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                      .width(52.dp)
                      .testTag("camera_exposure_value_text"),
                  )
                }
              }
            }
          }

          // Expandable Color Filters Row
          AnimatedVisibility(
            visible = showFiltersBar,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 2.dp)
                .testTag("camera_filters_row"),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CameraColorFilter.entries.forEach { filter ->
                val isSelected = filter == colorFilter
                FilterChip(
                  selected = isSelected,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    updateColorFilter(filter)
                  },
                  label = {
                    Text(
                      text = filter.displayName,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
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
                  modifier = Modifier.testTag("filter_chip_${filter.name}"),
                )
              }
            }
          }

          // Live Scanned QR Code / Barcode Result Card
          val activeDetectedCode = latestScannedCode
          AnimatedVisibility(
            visible = activeDetectedCode != null && captureMode == CameraCaptureMode.SCANNER,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            if (activeDetectedCode != null) {
              DetectedScanResultCard(
                code = activeDetectedCode,
                onCopy = {
                  copyTextToClipboard(
                    context = context,
                    label = activeDetectedCode.format.displayName,
                    text = activeDetectedCode.primaryCopyValue,
                    isInspection = isInspection,
                  )
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onPrimaryAction = {
                  executeScannedCodePrimaryAction(
                    context = context,
                    code = activeDetectedCode,
                    isInspection = isInspection,
                  )
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onAction = { action ->
                  executeScannedCodeAction(
                    context = context,
                    code = activeDetectedCode,
                    action = action,
                    isInspection = isInspection,
                  )
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onInspectDetails = {
                  scannedCodeToInspect = activeDetectedCode
                },
                onSaveImage = {
                  val outFile = CameraEngine.createTimestampedBarcodeFile(
                    directory = cameraDirectory,
                    format = activeDetectedCode.format,
                  )
                  CameraEngine.saveBarcodeImageFile(
                    outputFile = outFile,
                    content = activeDetectedCode.rawValue,
                    format = activeDetectedCode.format,
                  )
                  if (outFile.exists() && outFile.length() > 0L) {
                    refreshTrigger++
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (!isInspection) {
                      Toast.makeText(context, "Saved ${outFile.name}", Toast.LENGTH_SHORT).show()
                    }
                  } else if (!isInspection) {
                    Toast.makeText(context, "Unable to encode ${activeDetectedCode.format.displayName}", Toast.LENGTH_SHORT).show()
                  }
                },
                onDismiss = { latestScannedCode = null },
              )
            }
          }

          // QR Code Reader & Barcode Scanner Selector Row (All / QR / Barcode + Create Code)
          AnimatedVisibility(
            visible = !showZoomSlider && captureMode == CameraCaptureMode.SCANNER,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("scanner_controls_bar"),
              horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CameraScanFilter.entries.forEach { filterOption ->
                val selected = filterOption == scanFilter
                FilterChip(
                  selected = selected,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    updateScanFilter(filterOption)
                  },
                  label = {
                    Text(
                      text = filterOption.shortLabel,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = when (filterOption) {
                        CameraScanFilter.ALL -> Icons.Default.QrCodeScanner
                        CameraScanFilter.QR_CODE -> Icons.Default.QrCode2
                        CameraScanFilter.BARCODE -> Icons.Default.ViewWeek
                      },
                      contentDescription = null,
                      modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = iconRotationDegrees },
                    )
                  },
                  shape = RoundedCornerShape(20.dp),
                  modifier = Modifier.testTag("scan_filter_${filterOption.name}"),
                )
              }

              FilterChip(
                selected = showCreateCodeDialog,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  showCreateCodeDialog = true
                },
                label = {
                  Text(
                    text = "Create Code",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("open_code_generator_chip"),
              )
            }
          }

          // Live Scanned Document OCR Note Result Card
          val activeScannedDocument = latestScannedDocument
          AnimatedVisibility(
            visible = activeScannedDocument != null && captureMode == CameraCaptureMode.NOTE,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            if (activeScannedDocument != null) {
              ScannedNoteResultCard(
                document = activeScannedDocument,
                onAddNote = {
                  addReviewedDocumentToNotes(activeScannedDocument)
                },
                onCopy = {
                  copyTextToClipboard(
                    context = context,
                    label = activeScannedDocument.title,
                    text = activeScannedDocument.rawText,
                    isInspection = isInspection,
                  )
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                onOpenNotes = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  showInlineNotesScreen = true
                  onOpenNotes?.invoke()
                },
                onDismiss = { latestScannedDocument = null },
              )
            }
          }

          // Document OCR Note Scanner Preset & Quick Actions Row
          AnimatedVisibility(
            visible = !showZoomSlider && captureMode == CameraCaptureMode.NOTE,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("note_scanner_controls_bar"),
              horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CameraNoteSamplePreset.entries.forEach { preset ->
                val selected = preset == notePreset
                FilterChip(
                  selected = selected,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    updateNotePreset(preset)
                  },
                  label = {
                    Text(
                      text = preset.label,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Default.DocumentScanner,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  shape = RoundedCornerShape(20.dp),
                  modifier = Modifier.testTag("note_preset_${preset.name}"),
                )
              }

              FilterChip(
                selected = false,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  showInlineNotesScreen = true
                  onOpenNotes?.invoke()
                },
                label = {
                  Text(
                    text = "Open Notes",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("open_notes_tool_chip"),
              )
            }
          }

          // Smooth Zoom Scroll Bar (replaces the active camera mode tool selector bar when selected)
          val hexagonEnabled = currentHexagonIconButtons()
          val opticalStopZooms = remember(activeFacingAutoZoomCameras, selectedCamera) {
            if (CameraEngine.isAutoZoomEligible(selectedCamera)) {
              activeFacingAutoZoomCameras.map { it.opticalZoomFactor }
            } else {
              emptyList()
            }
          }
          val zoomStopFractions = remember(opticalStopZooms, activeMinZoom, activeMaxZoom) {
            CameraEngine.computeZoomSliderStopFractions(
              opticalStops = opticalStopZooms,
              minZoom = activeMinZoom,
              maxZoom = activeMaxZoom,
            )
          }
          val zoomSliderFraction = CameraEngine.zoomToSliderFraction(
            zoom = zoomLevel,
            minZoom = activeMinZoom,
            maxZoom = activeMaxZoom,
          )
          AnimatedVisibility(
            visible = showZoomSlider,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + expandVertically() + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + shrinkVertically() + fadeOut(),
          ) {
            Surface(
              shape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(24.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
              modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .testTag("camera_zoom_slider_container"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ZoomIn,
                  contentDescription = "Zoom",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = iconRotationDegrees },
                )
                SlimDotSlider(
                  value = zoomSliderFraction,
                  onValueChange = { frac ->
                    applyUserZoomChange(
                      CameraEngine.sliderFractionToZoom(
                        fraction = frac,
                        minZoom = activeMinZoom,
                        maxZoom = activeMaxZoom,
                        snapOpticalStops = opticalStopZooms,
                      )
                    )
                  },
                  valueRange = 0f..1f,
                  stopFractions = zoomStopFractions,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("camera_zoom_slider"),
                )
                Text(
                  text = CameraEngine.formatZoomLabel(
                    zoom = zoomLevel,
                    minZoom = activeMinZoom,
                    maxZoom = activeMaxZoom,
                  ),
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.End,
                  modifier = Modifier
                    .width(38.dp)
                    .testTag("camera_zoom_value_text"),
                )
              }
            }
          }

          // Mode Selector Row: Photo / Video / Scan / Note / Vision Mode Switcher Pill
          val modeSelectorOuterShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(24.dp)
          val modeTabShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(20.dp)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("capture_mode_selector_row"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = modeSelectorOuterShape,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.testTag("capture_mode_selector"),
            ) {
              Row(
                modifier = Modifier
                  .horizontalScroll(rememberScrollState())
                  .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CameraCaptureMode.entries.forEach { mode ->
                  val selected = mode == captureMode
                  Surface(
                    shape = modeTabShape,
                    color = if (selected) {
                      MaterialTheme.colorScheme.primaryContainer
                    } else {
                      Color.Transparent
                    },
                    modifier = Modifier
                      .clip(modeTabShape)
                      .clickable(enabled = !isRecordingVideo && !isCountingDown) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showFiltersBar = false
                        showAdjustmentsPanel = false
                        showZoomSlider = false
                        captureMode = mode
                      }
                      .testTag("mode_tab_${mode.name}"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = when (mode) {
                          CameraCaptureMode.VIDEO -> Icons.Default.Videocam
                          CameraCaptureMode.SCANNER -> Icons.Default.QrCodeScanner
                          CameraCaptureMode.NOTE -> Icons.AutoMirrored.Filled.StickyNote2
                          CameraCaptureMode.VISION -> Icons.Default.Visibility
                          CameraCaptureMode.PHOTO -> Icons.Default.PhotoCamera
                        },
                        contentDescription = null,
                        tint = if (selected) {
                          MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                          .size(15.dp)
                          .graphicsLayer { rotationZ = iconRotationDegrees },
                      )
                      Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                          MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                      )
                    }
                  }
                }
              }
            }
          }

          // Primary Shutter Row: [Pro Adjustments] — [Recent Captures Well] — [Shutter FAB] — [Flip Camera / Video Snapshot] — [Color Filters]
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp)
              .testTag("camera_shutter_row"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Far Left: Pro Adjustments Toggle Button (moved down from selector row)
            IconButton(
              onClick = { showAdjustmentsPanel = !showAdjustmentsPanel },
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (showAdjustmentsPanel) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
              ),
              modifier = Modifier
                .size(42.dp)
                .testTag("toggle_adjustments_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Toggle zoom and exposure sliders",
                tint = if (showAdjustmentsPanel) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                  .size(20.dp)
                  .graphicsLayer { rotationZ = iconRotationDegrees },
              )
            }

            // Inner Left: Open Camera Folder in Gallery Tool Button
            Box(
              contentAlignment = Alignment.TopEnd,
              modifier = Modifier.testTag("camera_gallery_button"),
            ) {
              val latestItem = capturedMedia.firstOrNull()
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                  .size(52.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable(enabled = !isRecordingVideo) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    directoryForGallery = cameraDirectory
                    onOpenGallery?.invoke(cameraDirectory)
                  }
                  .testTag("recent_captures_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  val thumbBitmap = remember(latestItem?.path, latestItem?.lastModifiedMs, isInspection) {
                    if (isInspection || latestItem == null || latestItem.isVideo) {
                      null
                    } else {
                      GalleryEngine.decodeThumbnailBitmap(latestItem.file, reqSizePx = 160)
                    }
                  }
                  if (thumbBitmap != null) {
                    Image(
                      bitmap = thumbBitmap.asImageBitmap(),
                      contentDescription = "Open Camera folder in Gallery (${latestItem?.name})",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = iconRotationDegrees },
                    )
                  } else {
                    Icon(
                      imageVector = if (latestItem?.isVideo == true) {
                        Icons.Default.Videocam
                      } else {
                        Icons.Default.PhotoLibrary
                      },
                      contentDescription = "Open Camera folder in Gallery",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { rotationZ = iconRotationDegrees },
                    )
                  }
                }
              }

              if (capturedMedia.isNotEmpty()) {
                Badge(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier
                    .offset(x = 4.dp, y = (-4).dp)
                    .graphicsLayer { rotationZ = iconRotationDegrees }
                    .testTag("recent_captures_count_badge"),
                ) {
                  Text(
                    text = capturedMedia.size.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            // Center: Main Shutter / Record / Scan / Note OCR Button
            val infinitePulse = rememberInfiniteTransition(label = "CameraRecordPulse")
            val recordPulseScale by infinitePulse.animateFloat(
              initialValue = 1.0f,
              targetValue = 1.12f,
              animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
              ),
              label = "RecordPulseScale",
            )

            val outerRingColor by animateColorAsState(
              targetValue = when {
                isRecordingVideo -> MaterialTheme.colorScheme.error
                captureMode == CameraCaptureMode.VIDEO -> MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                captureMode == CameraCaptureMode.SCANNER ||
                  captureMode == CameraCaptureMode.NOTE ||
                  captureMode == CameraCaptureMode.VISION ->
                  MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
              },
              label = "OuterShutterRingColor",
            )

            val innerCircleColor by animateColorAsState(
              targetValue = when {
                isRecordingVideo -> MaterialTheme.colorScheme.error
                captureMode == CameraCaptureMode.VIDEO -> MaterialTheme.colorScheme.error
                captureMode == CameraCaptureMode.SCANNER ||
                  captureMode == CameraCaptureMode.NOTE ||
                  captureMode == CameraCaptureMode.VISION ->
                  MaterialTheme.colorScheme.tertiaryContainer
                isCountingDown -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
              },
              label = "InnerShutterColor",
            )

            val animatedNightProgress by animateFloatAsState(
              targetValue = if (isCapturingNightPhoto) nightCaptureProgress.coerceIn(0f, 1f) else 0f,
              animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
              label = "NightShutterProgressArc",
            )
            val nightProgressArcColor = MaterialTheme.colorScheme.tertiary

            Box(
              modifier = Modifier
                .size(76.dp)
                .scale(if (isRecordingVideo) recordPulseScale else 1f)
                .clip(CircleShape)
                .border(
                  width = 3.dp,
                  color = if (isCapturingNightPhoto) outerRingColor.copy(alpha = 0.32f) else outerRingColor,
                  shape = CircleShape,
                )
                .clickable(enabled = !isCapturingPhoto) { triggerShutterAction() }
                .testTag("camera_shutter_button")
                .semantics {
                  contentDescription = when {
                    isCountingDown -> "Cancel timer"
                    captureMode == CameraCaptureMode.VIDEO && isRecordingVideo -> "Stop video recording"
                    captureMode == CameraCaptureMode.VIDEO -> "Start video recording"
                    captureMode == CameraCaptureMode.SCANNER -> "Scan QR code or barcode"
                    captureMode == CameraCaptureMode.NOTE -> "Scan document to note"
                    captureMode == CameraCaptureMode.VISION -> "Capture photo and analyze with ML Kit Vision"
                    else -> "Take photo"
                  }
                },
              contentAlignment = Alignment.Center,
            ) {
              if (isCapturingNightPhoto) {
                Canvas(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp)
                    .testTag("camera_night_shutter_progress"),
                ) {
                  drawArc(
                    color = nightProgressArcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedNightProgress.coerceIn(0.05f, 1f),
                    useCenter = false,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                  )
                }
              }

              Surface(
                shape = if (isRecordingVideo) RoundedCornerShape(10.dp) else CircleShape,
                color = innerCircleColor,
                modifier = Modifier.size(if (isRecordingVideo) 32.dp else 60.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
                ) {
                  AnimatedContent(
                    targetState = Triple(captureMode, isRecordingVideo, isCountingDown),
                    transitionSpec = { (fadeIn() + scaleIn()).togetherWith(fadeOut() + scaleOut()) },
                    label = "ShutterIconAnim",
                  ) { (mode, recording, counting) ->
                    when {
                      counting -> Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(26.dp),
                      )
                      recording -> Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier
                          .size(20.dp)
                          .testTag("camera_shutter_stop_icon"),
                      )
                      mode == CameraCaptureMode.VIDEO -> Icon(
                        imageVector = Icons.Default.FiberManualRecord,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier
                          .size(26.dp)
                          .testTag("camera_shutter_video_dot_icon"),
                      )
                      mode == CameraCaptureMode.SCANNER -> Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(26.dp),
                      )
                      mode == CameraCaptureMode.NOTE -> Icon(
                        imageVector = Icons.Default.DocumentScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(26.dp),
                      )
                      mode == CameraCaptureMode.VISION -> Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                          .size(26.dp)
                          .testTag("camera_shutter_vision_icon"),
                      )
                      else -> Icon(
                        imageVector = Icons.Default.Camera,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                          .size(26.dp)
                          .testTag("camera_shutter_photo_icon"),
                      )
                    }
                  }
                }
              }
            }

            // Inner Right: Flip Camera (or Video Snapshot while recording video)
            if (isRecordingVideo) {
              SmallFloatingActionButton(
                onClick = { performPhotoCapture() },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                  .size(52.dp)
                  .testTag("video_snapshot_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Camera,
                  contentDescription = "Take snapshot while recording",
                  modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = iconRotationDegrees },
                )
              }
            } else {
              val lensRotation by animateFloatAsState(
                targetValue = if (lensFacing == CameraLensFacing.FRONT) 180f else 0f,
                animationSpec = tween(durationMillis = 300),
                label = "LensFlipRotation",
              )
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                modifier = Modifier
                  .size(52.dp)
                  .clip(CircleShape)
                  .clickable(enabled = !isCountingDown) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    toggleFrontBackPrimaryCamera()
                  }
                  .testTag("camera_flip_lens_button")
                  .semantics {
                    contentDescription = "Switch front and back camera (${selectedCamera.displayName})"
                  },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Cameraswitch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                      .size(24.dp)
                      .graphicsLayer { rotationZ = lensRotation + iconRotationDegrees },
                  )
                }
              }
            }

            // Far Right: Color Filters Toggle Button (moved down from selector row)
            IconButton(
              onClick = { showFiltersBar = !showFiltersBar },
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (showFiltersBar || colorFilter != CameraColorFilter.NONE) {
                  MaterialTheme.colorScheme.tertiaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
              ),
              modifier = Modifier
                .size(42.dp)
                .testTag("toggle_filters_button"),
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "Toggle color filters",
                tint = if (showFiltersBar || colorFilter != CameraColorFilter.NONE) {
                  MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                  .size(20.dp)
                  .graphicsLayer { rotationZ = iconRotationDegrees },
              )
            }
          }
        }
      }
    }
  }

  // Dialog 1: Camera Settings Dialog (DESIGN_LANGUAGE.md 5.2)
  if (showFolderSettingsDialog) {
    CameraFolderAndFormatDialog(
      currentDisplayPath = directoryDisplayPath,
      currentDirectory = cameraDirectory,
      currentFormat = photoFormat,
      mirrorFront = mirrorFrontCamera,
      onDismiss = { showFolderSettingsDialog = false },
      onConfirm = { newFormat, newMirror ->
        updatePhotoFormat(newFormat)
        updateMirrorFrontCamera(newMirror)
        showFolderSettingsDialog = false
        refreshTrigger++
      },
    )
  }

  // Dialog 2: Create QR / Barcode Modal
  if (showCreateCodeDialog) {
    CreateCodeDialog(
      onSaveGeneratedCodeToFolder = { content, format ->
        if (CameraEngine.validateBarcodeInput(content, format) != null) {
          return@CreateCodeDialog
        }
        val normalized = CameraEngine.normalizeBarcodeInputForEncoding(content, format)
        val outFile = CameraEngine.createTimestampedBarcodeFile(
          directory = cameraDirectory,
          format = format,
        )
        CameraEngine.saveBarcodeImageFile(
          outputFile = outFile,
          content = normalized,
          format = format,
        )
        if (outFile.exists() && outFile.length() > 0L) {
          refreshTrigger++
          showCreateCodeDialog = false
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          if (!isInspection) {
            Toast.makeText(context, "Saved ${outFile.name}", Toast.LENGTH_SHORT).show()
          }
        } else if (!isInspection) {
          Toast.makeText(context, "Unable to encode ${format.displayName}", Toast.LENGTH_SHORT).show()
        }
      },
      onDismiss = { showCreateCodeDialog = false },
    )
  }

  // Dialog 3: Scanned Code Structured Details & Inspector Dialog
  val activeInspectedCode = scannedCodeToInspect
  if (activeInspectedCode != null) {
    ScannedCodeDetailsDialog(
      code = activeInspectedCode,
      onCopyField = { label, value ->
        copyTextToClipboard(
          context = context,
          label = label,
          text = value,
          isInspection = isInspection,
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      },
      onPrimaryAction = {
        executeScannedCodePrimaryAction(
          context = context,
          code = activeInspectedCode,
          isInspection = isInspection,
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      },
      onAction = { action ->
        executeScannedCodeAction(
          context = context,
          code = activeInspectedCode,
          action = action,
          isInspection = isInspection,
        )
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      },
      onShare = {
        shareScannedCodeText(context, activeInspectedCode)
      },
      onSaveBarcodeImage = {
        val outFile = CameraEngine.createTimestampedBarcodeFile(
          directory = cameraDirectory,
          format = activeInspectedCode.format,
        )
        CameraEngine.saveBarcodeImageFile(
          outputFile = outFile,
          content = activeInspectedCode.rawValue,
          format = activeInspectedCode.format,
        )
        if (outFile.exists() && outFile.length() > 0L) {
          refreshTrigger++
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          if (!isInspection) {
            Toast.makeText(context, "Saved ${outFile.name}", Toast.LENGTH_SHORT).show()
          }
        } else if (!isInspection) {
          Toast.makeText(context, "Unable to encode ${activeInspectedCode.format.displayName}", Toast.LENGTH_SHORT).show()
        }
      },
      onDismiss = { scannedCodeToInspect = null },
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun CameraScreenPreview() {
  ToolboxTheme {
    CameraScreen()
  }
}

@Preview(showBackground = true)
@Composable
private fun CameraVisionScreenPreview() {
  ToolboxTheme {
    CameraScreen(initialCaptureMode = CameraCaptureMode.VISION)
  }
}
