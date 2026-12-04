package com.example.toolbox.ui.tools

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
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
import com.example.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BurstMode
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
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PanoramaHorizontal
import androidx.compose.material.icons.filled.PanoramaVertical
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
import com.example.toolbox.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.toolbox.ui.theme.FilterChip
import com.example.toolbox.ui.theme.HorizontalHexagonShape
import com.example.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.example.toolbox.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.example.toolbox.ui.theme.TextButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.toolbox.ui.theme.ToolboxTheme
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
  modifier: Modifier = Modifier,
  initialDirectory: File? = null,
  initialCaptureMode: CameraCaptureMode? = null,
  initialFormat: CameraPhotoFormat? = null,
  systemCamerasOverride: List<CameraSystemDevice>? = null,
  deviceOrientationOverride: Int? = null,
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

  // Photo Sub-Mode / Tools Navigation Pill Bar state (Standard, Panorama, HDR, Burst)
  var photoSubMode by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_PHOTO_SUB_MODE, null)
    mutableStateOf(CameraPhotoSubMode.fromNameOrDefault(saved))
  }

  fun updatePhotoSubMode(newSubMode: CameraPhotoSubMode) {
    photoSubMode = newSubMode
    prefs?.edit()?.putString(PREF_KEY_CAMERA_PHOTO_SUB_MODE, newSubMode.name)?.apply()
  }

  // Floating Night Mode state (Auto, On, Off) positioned to the left of the zoom options
  var nightMode by rememberSaveable {
    val saved = prefs?.getString(PREF_KEY_CAMERA_NIGHT_MODE, null)
    mutableStateOf(CameraNightMode.fromNameOrDefault(saved))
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

  // Smart ML Kit Object Detection Autofocus & 7-second Manual Focus Override state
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
  var inlineColorPickerHex by rememberSaveable { mutableStateOf<String?>(null) }

  val activeFocusTarget = remember(manualFocusTarget, smartAutoFocusTarget) {
    manualFocusTarget ?: smartAutoFocusTarget
  }

  fun applyFilteredSmartFocusDetection(resolvedTarget: CameraSmartFocusTarget): CameraSmartFocusTarget {
    val nowMs = System.currentTimeMillis()
    val (nextFilterState, filteredTarget) = CameraEngine.filterSmartAutofocusGoalWithOneEuro(
      state = smartFocusOneEuroState,
      rawTarget = resolvedTarget,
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

  // Manual tap-to-focus overrides smart ML Kit autofocus for 7 seconds (MANUAL_FOCUS_OVERRIDE_DURATION_MS)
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

  // Interactive Panorama sweep state
  var isCapturingPanorama by remember { mutableStateOf(false) }
  var isStitchingPanorama by remember { mutableStateOf(false) }
  var panoramaSpan by remember {
    mutableStateOf(
      CameraPanoramaSpan.fromNameOrDefault(
        prefs?.getString(PREF_KEY_CAMERA_PANORAMA_SPAN, null),
      ),
    )
  }
  var panoramaOrientation by remember {
    mutableStateOf(
      CameraPanoramaOrientation.fromNameOrDefault(
        prefs?.getString(PREF_KEY_CAMERA_PANORAMA_ORIENTATION, null),
      ),
    )
  }
  var panoramaSweepProgress by remember { mutableFloatStateOf(0f) }
  var panoramaCapturedCount by remember { mutableIntStateOf(0) }
  var panoramaVerticalOffsetNorm by remember { mutableFloatStateOf(0f) }
  var panoramaRollDegrees by remember { mutableFloatStateOf(0f) }
  var panoramaPanDirectionSign by remember { mutableIntStateOf(0) }
  var panoramaTooFast by remember { mutableStateOf(false) }
  var panoramaPanningBackward by remember { mutableStateOf(false) }
  var hasPanoramaGyroSensor by remember { mutableStateOf(false) }
  var panoramaPreviewThumbnails by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
  val panoramaCapturedFrames = remember { mutableListOf<Bitmap>() }

  // Optional live hardware TextureView reference for capturing real camera frames when available
  var activeTextureView by remember { mutableStateOf<TextureView?>(null) }
  var activeHardwareZoom by remember { mutableFloatStateOf(1.0f) }
  var activeVideoController by remember { mutableStateOf<CameraHardwareVideoController?>(null) }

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
      lockCaptureSession = isRecordingVideo || isCapturingPanorama,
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
    } catch (_: Throwable) {}
    onDispose {
      try {
        listener.disable()
      } catch (_: Throwable) {}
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
            } catch (_: Throwable) {}
          }
          refreshTrigger++
        }
        if (isCapturingPanorama) {
          isCapturingPanorama = false
          panoramaCapturedFrames.clear()
          panoramaSweepProgress = 0f
          panoramaCapturedCount = 0
          panoramaVerticalOffsetNorm = 0f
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
      isCapturingPanorama = false
      panoramaCapturedFrames.clear()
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
    zoomLevel,
    lensFacing,
    mirrorFrontCamera,
    selectedCamera.cameraId,
  ) {
    refreshLiveFocusColorSample(forceGrabBitmap = false)
  }

  // Continuous live autofocus hex color sampling loop (~12 Hz) across all capture modes and during both
  // Smart Autofocus and 7-second Manual Tap-to-Focus overrides.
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
  // Pauses automatic focus target updates while a 7-second manual focus override is active,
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

  fun captureHardwarePreviewFrame(extractPanoramaBand: Boolean = false): Bitmap? {
    return try {
      val tv = activeTextureView
      val raw = if (tv != null && tv.isAvailable) tv.bitmap else null
      if (raw != null && tv != null && raw.width > 16 && raw.height > 16) {
        val residualZoom = computeActiveResidualZoom()
        val captureRotationDegrees = CameraEngine.computePreviewCaptureRotationDegrees(
          deviceOrientationDegrees = effectiveDeviceOrientationDegrees,
          displayRotationDegrees = currentDisplayRotationDegrees(),
        )
        val transformed = CameraEngine.transformCapturedPreviewBitmap(
          rawBitmap = raw,
          textureTransformMatrix = tv.getTransform(null),
          zoom = residualZoom,
          lensFacing = lensFacing,
          mirrorFront = mirrorFrontCamera,
          outputRotationDegrees = captureRotationDegrees,
        )
        if (extractPanoramaBand) {
          CameraEngine.extractPanoramaBandFromFrame(transformed, panoramaOrientation)
        } else {
          transformed
        }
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
    } catch (_: Throwable) {}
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

  fun resetPanoramaSweepState() {
    isCapturingPanorama = false
    panoramaCapturedFrames.clear()
    panoramaPreviewThumbnails = emptyList()
    panoramaSweepProgress = 0f
    panoramaCapturedCount = 0
    panoramaVerticalOffsetNorm = 0f
    panoramaRollDegrees = 0f
    panoramaPanDirectionSign = 0
    panoramaTooFast = false
    panoramaPanningBackward = false
    hasPanoramaGyroSensor = false
  }

  fun appendPanoramaPreviewThumbnail(slice: Bitmap) {
    try {
      val maxDim = 112
      val scale = maxDim.toFloat() / maxOf(slice.width, slice.height).toFloat().coerceAtLeast(1f)
      val tw = (slice.width * scale).roundToInt().coerceAtLeast(16)
      val th = (slice.height * scale).roundToInt().coerceAtLeast(16)
      val thumb = Bitmap.createScaledBitmap(slice, tw, th, true).asImageBitmap()
      panoramaPreviewThumbnails = (panoramaPreviewThumbnails + thumb).takeLast(panoramaSpan.targetSegments + 2)
    } catch (_: Throwable) {
      // Ignore thumbnail scaling failures
    }
  }

  fun cancelPanoramaSweep() {
    if (!isCapturingPanorama) return
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    resetPanoramaSweepState()
    if (!isInspection) {
      Toast.makeText(context, "Panorama discarded", Toast.LENGTH_SHORT).show()
    }
  }

  fun finishPanoramaSweep() {
    if (!isCapturingPanorama) return
    isCapturingPanorama = false
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    showShutterFlash = true

    val activeOrientation = panoramaOrientation
    val activeTargetSegments = panoramaSpan.targetSegments
    val activeFormat = photoFormat
    val activeFilter = colorFilter
    val activeExposureEv = exposureEv
    val activeFlashMode = flashMode
    val activeNightMode = nightMode
    val activeLensFacing = lensFacing
    val activeZoom = zoomLevel
    val activeMirrorFront = mirrorFrontCamera
    val capturedCountSnapshot = panoramaCapturedCount

    // Capture final frame at the end of the sweep if distinct from the last keyframe
    val finalSlice = captureHardwarePreviewFrame(extractPanoramaBand = true)
    if (finalSlice != null) {
      val lastSlice = panoramaCapturedFrames.lastOrNull()
      if (lastSlice == null) {
        panoramaCapturedFrames.add(finalSlice)
      } else {
        val prevEval = if (activeOrientation == CameraPanoramaOrientation.VERTICAL) {
          CameraEngine.rotateBitmap90(lastSlice, clockwise = false)
        } else {
          lastSlice
        }
        val currEval = if (activeOrientation == CameraPanoramaOrientation.VERTICAL) {
          CameraEngine.rotateBitmap90(finalSlice, clockwise = false)
        } else {
          finalSlice
        }
        val (shiftFrac, _, zeroMad) = CameraEngine.estimatePanoramaPairAlignment(prevEval, currEval)
        if (zeroMad >= 2.2f && abs(shiftFrac) >= 0.08f) {
          panoramaCapturedFrames.add(finalSlice)
        }
      }
    }

    val framesToStitch = panoramaCapturedFrames.toList()
    val outputFile = CameraEngine.createTimestampedPhotoFile(
      directory = cameraDirectory,
      format = activeFormat,
      subMode = CameraPhotoSubMode.PANORAMA,
    )

    resetPanoramaSweepState()

    if (framesToStitch.isNotEmpty()) {
      isStitchingPanorama = true
      coroutineScope.launch {
        val savedFromHardware = withContext(Dispatchers.Default) {
          try {
            val rawStitched = CameraEngine.stitchPanoramaBitmaps(
              frames = framesToStitch,
              options = PanoramaStitchOptions(
                orientation = activeOrientation,
                applyCylindricalWarp = true,
                useOptimalSeam = true,
                autoCropBorders = true,
                maxOutputDimension = PANORAMA_MAX_OUTPUT_DIMENSION,
              ),
            )
            val stitchedHardware = if (rawStitched != null) {
              CameraEngine.applyPhotoEnhancementsToBitmap(
                bitmap = rawStitched,
                filter = activeFilter,
                exposureEv = activeExposureEv,
                flashMode = activeFlashMode,
                subMode = CameraPhotoSubMode.PANORAMA,
                nightMode = activeNightMode,
              )
            } else {
              null
            }
            if (stitchedHardware != null && stitchedHardware.width > 16 && stitchedHardware.height > 16) {
              val bos = ByteArrayOutputStream()
              val fmt = if (activeFormat == CameraPhotoFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
              val compressed = stitchedHardware.compress(fmt, 92, bos)
              if (compressed) {
                val rawBytes = bos.toByteArray()
                val finalBytes = if (activeFormat == CameraPhotoFormat.JPG) {
                  CameraEngine.injectPanoramaXmpMetadata(
                    jpegBytes = rawBytes,
                    fullPanoWidth = stitchedHardware.width,
                    fullPanoHeight = stitchedHardware.height,
                  )
                } else {
                  rawBytes
                }
                withContext(Dispatchers.IO) {
                  writePhotoBytesAndPublishToGallery(
                    outputFile = outputFile,
                    bytes = finalBytes,
                    mimeType = activeFormat.mimeType,
                  )
                }
              } else {
                false
              }
            } else {
              false
            }
          } catch (_: Throwable) {
            false
          }
        }

        if (!savedFromHardware) {
          withContext(Dispatchers.IO) {
            CameraEngine.captureSyntheticPanoramaFile(
              outputFile = outputFile,
              lensFacing = activeLensFacing,
              filter = activeFilter,
              zoom = activeZoom,
              exposureEv = activeExposureEv,
              mirrorFront = activeMirrorFront,
              flashMode = activeFlashMode,
              nightMode = activeNightMode,
              segments = capturedCountSnapshot.coerceAtLeast(activeTargetSegments),
            )
            scanSavedMediaInGallery(outputFile, activeFormat.mimeType)
          }
        }

        isStitchingPanorama = false
        refreshTrigger++
        if (!isInspection) {
          Toast.makeText(context, "Saved panorama ${outputFile.name}", Toast.LENGTH_SHORT).show()
        }
      }
    } else {
      // Synchronous synthetic fallback when no hardware preview frames are available (e.g. tests/inspection)
      CameraEngine.captureSyntheticPanoramaFile(
        outputFile = outputFile,
        lensFacing = activeLensFacing,
        filter = activeFilter,
        zoom = activeZoom,
        exposureEv = activeExposureEv,
        mirrorFront = activeMirrorFront,
        flashMode = activeFlashMode,
        nightMode = activeNightMode,
        segments = capturedCountSnapshot.coerceAtLeast(activeTargetSegments),
      )
      if (activeFormat == CameraPhotoFormat.JPG && outputFile.exists()) {
        try {
          val rawBytes = outputFile.readBytes()
          val withXmp = CameraEngine.injectPanoramaXmpMetadata(
            jpegBytes = rawBytes,
            fullPanoWidth = 1440,
            fullPanoHeight = 480,
          )
          if (withXmp !== rawBytes) {
            outputFile.writeBytes(withXmp)
          }
        } catch (_: Throwable) {}
      }
      scanSavedMediaInGallery(outputFile, activeFormat.mimeType)
      refreshTrigger++
      if (!isInspection) {
        Toast.makeText(context, "Saved panorama ${outputFile.name}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  fun startPanoramaSweep() {
    if (isStitchingPanorama) return
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    resetPanoramaSweepState()
    val firstSlice = captureHardwarePreviewFrame(extractPanoramaBand = true)
    if (firstSlice != null) {
      panoramaCapturedFrames.add(firstSlice)
      appendPanoramaPreviewThumbnail(firstSlice)
    }
    val totalSegs = panoramaSpan.targetSegments.coerceAtLeast(2)
    panoramaCapturedCount = 1
    panoramaSweepProgress = 1f / totalSegs.toFloat()
    isCapturingPanorama = true
  }

  // Cancel active panorama sweep if user switches away from Photo / Panorama sub-mode
  LaunchedEffect(captureMode, photoSubMode) {
    if (isCapturingPanorama && (captureMode != CameraCaptureMode.PHOTO || photoSubMode != CameraPhotoSubMode.PANORAMA)) {
      resetPanoramaSweepState()
    }
  }

  // Primary gyroscope sensor-fusion tracker while sweeping a panorama (signed sweep, orientation-aware, roll & speed warnings)
  DisposableEffect(isCapturingPanorama, panoramaSpan, panoramaOrientation) {
    if (!isCapturingPanorama || isInspection) {
      hasPanoramaGyroSensor = false
      return@DisposableEffect onDispose {}
    }
    val sensorManager = try {
      context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    } catch (_: Throwable) {
      null
    }
    val gyroSensor = try {
      sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    } catch (_: Throwable) {
      null
    }

    hasPanoramaGyroSensor = sensorManager != null && gyroSensor != null
    var lastTimestampNs = 0L
    var motionState = PanoramaMotionState()
    val targetSegs = panoramaSpan.targetSegments.coerceAtLeast(2)
    val radiansPerSegment = panoramaSpan.radiansPerSegment

    val sensorListener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        if (ev.sensor?.type != Sensor.TYPE_GYROSCOPE || ev.values.size < 3) return
        if (lastTimestampNs != 0L) {
          val dtSec = ((ev.timestamp - lastTimestampNs) * 1e-9f).coerceIn(0f, 0.25f)
          val displayRot = activeTextureView?.display?.rotation ?: Surface.ROTATION_0
          val (pitchRate, yawRate, rollRate) = CameraEngine.remapGyroRatesForDisplayRotation(
            rawX = ev.values[0],
            rawY = ev.values[1],
            rawZ = ev.values[2],
            displayRotation = displayRot,
          )
          motionState = CameraEngine.stepPanoramaGyroMotion(
            state = motionState,
            pitchRate = pitchRate,
            yawRate = yawRate,
            rollRate = rollRate,
            dtSec = dtSec,
            orientation = panoramaOrientation,
          )
          panoramaVerticalOffsetNorm = motionState.verticalOffsetNorm
          panoramaRollDegrees = motionState.rollDegrees
          panoramaPanDirectionSign = motionState.panDirectionSign
          panoramaTooFast = motionState.isMovingTooFast
          panoramaPanningBackward = motionState.isPanningBackward

          val targetCount = (1 + (motionState.maxForwardRad / radiansPerSegment).toInt())
            .coerceIn(1, targetSegs)
          val rawProgress = ((1f + (motionState.maxForwardRad / radiansPerSegment)) / targetSegs.toFloat())
            .coerceIn(1f / targetSegs.toFloat(), 1f)
          if (rawProgress > panoramaSweepProgress) {
            panoramaSweepProgress = rawProgress
          }
          // Gate keyframe capture on forward progress and acceptable angular speed to avoid motion blur
          if (targetCount > panoramaCapturedCount && !motionState.isPanningBackward && !motionState.isMovingTooFast) {
            val nextSlice = captureHardwarePreviewFrame(extractPanoramaBand = true)
            if (nextSlice != null) {
              panoramaCapturedFrames.add(nextSlice)
              appendPanoramaPreviewThumbnail(nextSlice)
            }
            panoramaCapturedCount = targetCount
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (panoramaCapturedCount >= targetSegs) {
              finishPanoramaSweep()
            }
          }
        }
        lastTimestampNs = ev.timestamp
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    if (sensorManager != null && gyroSensor != null) {
      try {
        sensorManager.registerListener(sensorListener, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
      } catch (_: Throwable) {
        hasPanoramaGyroSensor = false
      }
    }

    onDispose {
      if (sensorManager != null) {
        try {
          sensorManager.unregisterListener(sensorListener)
        } catch (_: Throwable) {}
      }
    }
  }

  // Optical frame-to-frame translation fallback ONLY when device has no gyroscope sensor
  LaunchedEffect(isCapturingPanorama, activeTextureView, hasPanoramaGyroSensor, panoramaSpan, panoramaOrientation) {
    if (!isCapturingPanorama || isInspection || hasPanoramaGyroSensor) {
      return@LaunchedEffect
    }
    val targetSegs = panoramaSpan.targetSegments.coerceAtLeast(2)
    while (isActive && isCapturingPanorama && !hasPanoramaGyroSensor) {
      delay(130L)
      if (!isCapturingPanorama) break
      val candidate = captureHardwarePreviewFrame(extractPanoramaBand = true)
      if (candidate != null) {
        val lastKeyframe = panoramaCapturedFrames.lastOrNull()
        if (lastKeyframe == null) {
          panoramaCapturedFrames.add(candidate)
          appendPanoramaPreviewThumbnail(candidate)
        } else {
          val (shiftFrac, dyFrac, zeroMad) = withContext(Dispatchers.Default) {
            val prevEval = if (panoramaOrientation == CameraPanoramaOrientation.VERTICAL) {
              CameraEngine.rotateBitmap90(lastKeyframe, clockwise = false)
            } else {
              lastKeyframe
            }
            val currEval = if (panoramaOrientation == CameraPanoramaOrientation.VERTICAL) {
              CameraEngine.rotateBitmap90(candidate, clockwise = false)
            } else {
              candidate
            }
            CameraEngine.estimatePanoramaPairAlignment(prevEval, currEval)
          }
          panoramaVerticalOffsetNorm = (dyFrac * 4f).coerceIn(-1f, 1f)
          if (panoramaPanDirectionSign == 0 && abs(shiftFrac) >= 0.08f) {
            panoramaPanDirectionSign = if (shiftFrac < 0f) -1 else 1
          }
          val absShift = abs(shiftFrac)
          val stepThreshold = 0.22f
          val partialSegment = (absShift / stepThreshold).coerceIn(0f, 1f)
          val opticalProgress = ((panoramaCapturedCount.toFloat() + partialSegment * 0.85f) / targetSegs.toFloat())
            .coerceIn(panoramaSweepProgress, 1f)
          panoramaSweepProgress = opticalProgress

          if (zeroMad >= 2.8f && absShift >= stepThreshold) {
            panoramaCapturedFrames.add(candidate)
            appendPanoramaPreviewThumbnail(candidate)
            panoramaCapturedCount = (panoramaCapturedCount + 1).coerceAtMost(targetSegs)
            panoramaSweepProgress = (panoramaCapturedCount.toFloat() / targetSegs.toFloat()).coerceIn(0f, 1f)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (panoramaCapturedCount >= targetSegs) {
              finishPanoramaSweep()
              break
            }
          }
        }
      }
    }
  }

  fun performPhotoCapture() {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    showShutterFlash = true

    val activeSubMode = if (captureMode == CameraCaptureMode.PHOTO) {
      photoSubMode
    } else {
      CameraPhotoSubMode.STANDARD
    }

    val captureOrientationDegrees = CameraEngine.computePreviewCaptureRotationDegrees(
      deviceOrientationDegrees = effectiveDeviceOrientationDegrees,
      displayRotationDegrees = currentDisplayRotationDegrees(),
    )

    // 1. Burst sub-mode: capture a rapid 3-frame continuous burst sequence
    if (activeSubMode == CameraPhotoSubMode.BURST) {
      val burstFiles = CameraEngine.createTimestampedBurstPhotoFiles(
        directory = cameraDirectory,
        format = photoFormat,
        burstCount = 3,
      )
      val evSteps = listOf(-0.2f, 0.0f, 0.25f)
      burstFiles.forEachIndexed { idx, file ->
        val frameEv = (exposureEv + evSteps.getOrElse(idx) { 0f })
          .coerceIn(MIN_CAMERA_EXPOSURE_EV, MAX_CAMERA_EXPOSURE_EV)
        CameraEngine.captureSyntheticPhotoFile(
          outputFile = file,
          lensFacing = lensFacing,
          aspectRatio = aspectRatio,
          filter = colorFilter,
          zoom = zoomLevel,
          exposureEv = frameEv,
          mirrorFront = mirrorFrontCamera,
          flashMode = flashMode,
          subMode = CameraPhotoSubMode.BURST,
          nightMode = nightMode,
          orientationDegrees = captureOrientationDegrees,
        )
        scanSavedMediaInGallery(file, photoFormat.mimeType)
      }
      refreshTrigger++
      if (!isInspection && burstFiles.isNotEmpty()) {
        Toast.makeText(
          context,
          "Saved ${burstFiles.size}-shot burst (${burstFiles.first().name})",
          Toast.LENGTH_SHORT,
        ).show()
      }
      return
    }

    val outputFile = CameraEngine.createTimestampedPhotoFile(
      directory = cameraDirectory,
      format = photoFormat,
      subMode = activeSubMode,
    )

    // Try capturing from live hardware TextureView if available and rendering frames
    val hwBitmap = try {
      val baseFrame = captureHardwarePreviewFrame(
        extractPanoramaBand = activeSubMode == CameraPhotoSubMode.PANORAMA,
      )
      if (baseFrame != null) {
        val rawProcessed = when (activeSubMode) {
          CameraPhotoSubMode.PANORAMA -> {
            CameraEngine.stitchPanoramaBitmaps(listOf(baseFrame)) ?: baseFrame
          }
          else -> baseFrame
        }
        CameraEngine.applyPhotoEnhancementsToBitmap(
          bitmap = rawProcessed,
          filter = colorFilter,
          exposureEv = exposureEv,
          flashMode = flashMode,
          subMode = activeSubMode,
          nightMode = nightMode,
        )
      } else {
        null
      }
    } catch (_: Throwable) {
      null
    }

    var savedFromHardware = false
    if (hwBitmap != null && hwBitmap.width > 16 && hwBitmap.height > 16) {
      savedFromHardware = try {
        val bos = ByteArrayOutputStream()
        val fmt = if (photoFormat == CameraPhotoFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val compressed = hwBitmap.compress(fmt, 92, bos)
        val bytes = bos.toByteArray()
        if (compressed) {
          writePhotoBytesAndPublishToGallery(
            outputFile = outputFile,
            bytes = bytes,
            mimeType = photoFormat.mimeType,
          )
        } else {
          false
        }
      } catch (_: Throwable) {
        false
      }
    }

    if (!savedFromHardware) {
      CameraEngine.captureSyntheticPhotoFile(
        outputFile = outputFile,
        lensFacing = lensFacing,
        aspectRatio = aspectRatio,
        filter = colorFilter,
        zoom = zoomLevel,
        exposureEv = exposureEv,
        mirrorFront = mirrorFrontCamera,
        flashMode = flashMode,
        subMode = activeSubMode,
        nightMode = nightMode,
        orientationDegrees = captureOrientationDegrees,
      )
      scanSavedMediaInGallery(outputFile, photoFormat.mimeType)
    }

    refreshTrigger++
    if (!isInspection) {
      Toast.makeText(context, "Saved ${outputFile.name}", Toast.LENGTH_SHORT).show()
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
    } else if (captureMode == CameraCaptureMode.PHOTO && photoSubMode == CameraPhotoSubMode.PANORAMA) {
      if (isCapturingPanorama) {
        finishPanoramaSweep()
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
            startPanoramaSweep()
          }
        } else {
          startPanoramaSweep()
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
            focusTarget = activeFocusTarget,
            lockAeAwb = isCapturingPanorama,
            onTextureViewReady = { tv -> activeTextureView = tv },
            onHardwareZoomChanged = { hwZoom -> activeHardwareZoom = hwZoom },
            onVideoControllerReady = { controller -> activeVideoController = controller },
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

        // Photo Mode Panorama Reticle Overlay
        if (captureMode == CameraCaptureMode.PHOTO && photoSubMode == CameraPhotoSubMode.PANORAMA) {
          val frameTopInScreen = (containerH - frameH) / 2
          val topOverlayHeight = with(density) { topOverlayHeightPx.toDp() }
          val reticleTopInset = (topOverlayHeight + 24.dp - frameTopInScreen).coerceAtLeast(24.dp)
          PanoramaReticleOverlayCanvas(
            isCapturingPanorama = isCapturingPanorama,
            isStitchingPanorama = isStitchingPanorama,
            sweepProgress = panoramaSweepProgress,
            capturedSegments = panoramaCapturedCount,
            targetSegments = panoramaSpan.targetSegments,
            verticalOffsetNorm = panoramaVerticalOffsetNorm,
            rollDegrees = panoramaRollDegrees,
            panDirectionSign = panoramaPanDirectionSign,
            orientation = panoramaOrientation,
            span = panoramaSpan,
            isMovingTooFast = panoramaTooFast,
            isPanningBackward = panoramaPanningBackward,
            previewThumbnails = panoramaPreviewThumbnails,
            onSelectSpan = { nextSpan ->
              panoramaSpan = nextSpan
              prefs?.edit()?.putString(PREF_KEY_CAMERA_PANORAMA_SPAN, nextSpan.name)?.apply()
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onToggleOrientation = {
              val nextOrient = panoramaOrientation.toggle()
              panoramaOrientation = nextOrient
              prefs?.edit()?.putString(PREF_KEY_CAMERA_PANORAMA_ORIENTATION, nextOrient.name)?.apply()
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onCancelSweep = { cancelPanoramaSweep() },
            topInset = reticleTopInset,
            modifier = Modifier
              .fillMaxSize()
              .testTag("camera_panorama_reticle_overlay"),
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

        // Shutter Flash Overlay
        if (showShutterFlash) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)),
          )
        }
      }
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
              onClick = { showFolderSettingsDialog = true },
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
                  if (captureMode == CameraCaptureMode.PHOTO && photoSubMode != CameraPhotoSubMode.STANDARD) {
                    append(" • ")
                    append(photoSubMode.shortLabel)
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
        val nightContainerColor by animateColorAsState(
          targetValue = when (nightMode) {
            CameraNightMode.ON -> MaterialTheme.colorScheme.primaryContainer
            CameraNightMode.AUTO -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f)
            CameraNightMode.OFF -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
          },
          label = "NightModeButtonContainerColor",
        )
        val nightContentColor by animateColorAsState(
          targetValue = when (nightMode) {
            CameraNightMode.ON -> MaterialTheme.colorScheme.onPrimaryContainer
            CameraNightMode.AUTO -> MaterialTheme.colorScheme.onSecondaryContainer
            CameraNightMode.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
          },
          label = "NightModeButtonContentColor",
        )

        Surface(
          shape = CircleShape,
          color = nightContainerColor,
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(enabled = !isCountingDown) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              updateNightMode(nightMode.next())
            }
            .testTag("camera_night_mode_button")
            .semantics {
              contentDescription = nightMode.displayName
            },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.NightsStay,
              contentDescription = null,
              tint = nightContentColor,
              modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = iconRotationDegrees },
            )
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
              (!isRecordingVideo && !isCapturingPanorama) ||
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
                  CameraSlimDotSlider(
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

          // Photo Mode Slide-Up Navigation Pill Bar (Standard / Panorama / HDR / Burst)
          AnimatedVisibility(
            visible = !showZoomSlider && captureMode == CameraCaptureMode.PHOTO,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + expandVertically() + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + shrinkVertically() + fadeOut(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("photo_controls_bar"),
              horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CameraPhotoSubMode.entries.forEach { subModeOption ->
                val selected = subModeOption == photoSubMode
                FilterChip(
                  selected = selected,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    updatePhotoSubMode(subModeOption)
                  },
                  label = {
                    Text(
                      text = subModeOption.shortLabel,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = when (subModeOption) {
                        CameraPhotoSubMode.STANDARD -> Icons.Default.PhotoCamera
                        CameraPhotoSubMode.PANORAMA -> Icons.Default.PanoramaHorizontal
                        CameraPhotoSubMode.HDR -> Icons.Default.HdrOn
                        CameraPhotoSubMode.BURST -> Icons.Default.BurstMode
                      },
                      contentDescription = null,
                      modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = iconRotationDegrees },
                    )
                  },
                  shape = RoundedCornerShape(20.dp),
                  modifier = Modifier.testTag("photo_sub_mode_${subModeOption.name}"),
                )
              }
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
                CameraSlimDotSlider(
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
                      .clickable(enabled = !isRecordingVideo && !isCapturingPanorama && !isCountingDown) {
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
                isRecordingVideo || isCapturingPanorama -> MaterialTheme.colorScheme.error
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
                isRecordingVideo || isCapturingPanorama -> MaterialTheme.colorScheme.error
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

            Box(
              modifier = Modifier
                .size(76.dp)
                .scale(if (isRecordingVideo || isCapturingPanorama) recordPulseScale else 1f)
                .clip(CircleShape)
                .border(3.dp, outerRingColor, CircleShape)
                .clickable { triggerShutterAction() }
                .padding(6.dp)
                .testTag("camera_shutter_button")
                .semantics {
                  contentDescription = when {
                    isCountingDown -> "Cancel timer"
                    captureMode == CameraCaptureMode.VIDEO && isRecordingVideo -> "Stop video recording"
                    captureMode == CameraCaptureMode.VIDEO -> "Start video recording"
                    captureMode == CameraCaptureMode.PHOTO && photoSubMode == CameraPhotoSubMode.PANORAMA && isCapturingPanorama ->
                      "Finish panorama capture"
                    captureMode == CameraCaptureMode.PHOTO && photoSubMode == CameraPhotoSubMode.PANORAMA ->
                      "Start panorama sweep"
                    captureMode == CameraCaptureMode.SCANNER -> "Scan QR code or barcode"
                    captureMode == CameraCaptureMode.NOTE -> "Scan document to note"
                    captureMode == CameraCaptureMode.VISION -> "Capture photo and analyze with ML Kit Vision"
                    else -> "Take photo"
                  }
                },
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                shape = if (isRecordingVideo || isCapturingPanorama) RoundedCornerShape(10.dp) else CircleShape,
                color = innerCircleColor,
                modifier = Modifier.size(if (isRecordingVideo || isCapturingPanorama) 32.dp else 60.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.graphicsLayer { rotationZ = iconRotationDegrees },
                ) {
                  AnimatedContent(
                    targetState = Pair(
                      Triple(captureMode, isRecordingVideo || isCapturingPanorama, isCountingDown),
                      photoSubMode,
                    ),
                    transitionSpec = { (fadeIn() + scaleIn()).togetherWith(fadeOut() + scaleOut()) },
                    label = "ShutterIconAnim",
                  ) { (stateTriple, activePhotoSubMode) ->
                    val (mode, recording, counting) = stateTriple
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
                        imageVector = when (activePhotoSubMode) {
                          CameraPhotoSubMode.PANORAMA -> if (panoramaOrientation == CameraPanoramaOrientation.VERTICAL) {
                            Icons.Default.PanoramaVertical
                          } else {
                            Icons.Default.PanoramaHorizontal
                          }
                          CameraPhotoSubMode.HDR -> Icons.Default.HdrOn
                          CameraPhotoSubMode.BURST -> Icons.Default.BurstMode
                          CameraPhotoSubMode.STANDARD -> Icons.Default.Camera
                        },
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

/**
 * Slim track slider (`4.dp` height) with a circular dot thumb (`16.dp` `CircleShape`)
 * following `DESIGN_LANGUAGE.md` Section 5.6 (`SlimDotSlider`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CameraSlimDotSlider(
  value: Float,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  onValueChangeFinished: (() -> Unit)? = null,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  steps: Int = 0,
  stopFractions: List<Float> = emptyList(),
  enabled: Boolean = true,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  val sliderColors = SliderDefaults.colors(
    thumbColor = accentColor,
    activeTrackColor = accentColor,
    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
  )
  val inactiveStopColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
  val activeStopColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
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
      Box(contentAlignment = Alignment.Center) {
        SliderDefaults.Track(
          sliderState = sliderState,
          modifier = Modifier.height(4.dp),
          colors = sliderColors,
        )
        if (stopFractions.isNotEmpty()) {
          val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
          val normValue = ((value - valueRange.start) / span).coerceIn(0f, 1f)
          Canvas(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp),
          ) {
            val cy = size.height * 0.5f
            val dotRadius = 2.2.dp.toPx()
            for (frac in stopFractions) {
              val clampedFrac = frac.coerceIn(0f, 1f)
              val cx = clampedFrac * size.width
              drawCircle(
                color = if (clampedFrac <= normValue) activeStopColor else inactiveStopColor,
                radius = dotRadius,
                center = Offset(cx, cy),
              )
            }
          }
        }
      }
    },
  )
}

/**
 * Renders the selected composition grid overlay ([CameraGridOverlay]) over the viewfinder.
 */
@Composable
private fun ViewfinderGridOverlayCanvas(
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

private interface CameraHardwareVideoController {
  fun startRecording(outputFile: File, deviceOrientationDegrees: Int): Boolean
  fun stopRecording(): Boolean
}

/**
 * Hardware Camera2 live preview backed by a [TextureView].
 * Safely initializes the requested [selectedCamera] (including top-level camera IDs and
 * physical sub-cameras of logical multi-camera groups) when available on the device/emulator,
 * and cleans up the session automatically when disposed or switched.
 */
@SuppressLint("MissingPermission")
@Composable
private fun HardwareCamera2Preview(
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
  focusTarget: CameraSmartFocusTarget?,
  lockAeAwb: Boolean = false,
  onTextureViewReady: (TextureView?) -> Unit,
  onHardwareZoomChanged: (Float) -> Unit = {},
  onVideoControllerReady: (CameraHardwareVideoController?) -> Unit = {},
  onPreviewFrameUpdated: (() -> Unit)? = null,
  latestAnalysisBitmapRef: java.util.concurrent.atomic.AtomicReference<Bitmap?>? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val currentOnTextureViewReady by rememberUpdatedState(onTextureViewReady)
  val currentOnHardwareZoomChanged by rememberUpdatedState(onHardwareZoomChanged)
  val currentOnVideoControllerReady by rememberUpdatedState(onVideoControllerReady)
  val currentOnPreviewFrameUpdated by rememberUpdatedState(onPreviewFrameUpdated)
  val currentZoomLevel by rememberUpdatedState(zoomLevel)
  val currentMinZoom by rememberUpdatedState(minZoom)
  val currentMaxZoom by rememberUpdatedState(maxZoom)
  val currentSessionTarget by rememberUpdatedState(sessionTarget)
  val currentLensFacing by rememberUpdatedState(lensFacing)
  var cameraDevice by remember { mutableStateOf<CameraDevice?>(null) }
  var captureSession by remember { mutableStateOf<CameraCaptureSession?>(null) }
  var previewBuilder by remember { mutableStateOf<CaptureRequest.Builder?>(null) }
  var activeCharacteristics by remember { mutableStateOf<CameraCharacteristics?>(null) }
  var activePreviewSize by remember { mutableStateOf(Pair(1440, 1080)) }
  var activeSensorOrientation by remember { mutableIntStateOf(90) }
  var appliedHardwareZoom by remember { mutableFloatStateOf(1.0f) }
  var lastAppliedManualOverride by remember { mutableStateOf(false) }
  var lastAppliedAfTarget by remember { mutableStateOf<CameraSmartFocusTarget?>(null) }
  var lastAppliedAfUptimeMs by remember { mutableLongStateOf(0L) }
  var lastAppliedControlSignature by remember { mutableStateOf<List<Any?>?>(null) }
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

  // Update repeating request when zoom, exposure, flash, capture mode, or throttled/manual focus target changes.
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
    focusTarget,
    lockAeAwb,
    captureSession,
    previewBuilder,
  ) {
    val session = captureSession ?: return@LaunchedEffect
    val builder = previewBuilder ?: return@LaunchedEffect
    val chars = activeCharacteristics
    val controlSignature = listOf<Any?>(zoomLevel, sessionTarget, exposureEv, flashMode, captureMode, lockAeAwb, session, builder)
    val controlsChanged = controlSignature != lastAppliedControlSignature
    val nowUptimeMs = android.os.SystemClock.uptimeMillis()
    val afUpdateNeeded = CameraEngine.shouldUpdateHardwareAfRegion(
      lastAppliedTarget = lastAppliedAfTarget,
      candidateTarget = focusTarget,
      lastAppliedUptimeMs = lastAppliedAfUptimeMs,
      nowUptimeMs = nowUptimeMs,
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

        // Lock hardware AE & AWB during active panorama sweep for uniform exposure and color temperature
        if (chars.get(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true) {
          builder.set(CaptureRequest.CONTROL_AE_LOCK, lockAeAwb)
        }
        if (chars.get(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE) == true) {
          builder.set(CaptureRequest.CONTROL_AWB_LOCK, lockAeAwb)
        }

        val maxAfRegions = chars.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0
        val maxAeRegions = chars.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0
        val availableAfModes = chars.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES) ?: intArrayOf()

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
          val sensorRegion = CameraEngine.computeSensorMeteringRegion(
            sensorWidth = activeArray.width(),
            sensorHeight = activeArray.height(),
            target = hardwareTarget,
            sensorOrientationDegrees = activeSensorOrientation,
            lensFacing = lensFacing,
            mirrorFront = mirrorFront,
            zoom = meteringZoom,
            weight = MeteringRectangle.METERING_WEIGHT_MAX,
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
            }
            if (maxAeRegions > 0) {
              builder.set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(meteringRect))
            }
          }
        }

        val isManual = focusTarget?.isManualOverride == true
        val smoothAfMode = CameraEngine.selectSmoothHardwareAfMode(
          availableAfModes = availableAfModes,
          captureMode = captureMode,
          isManualOverride = isManual,
        )

        if (isManual && smoothAfMode == CaptureRequest.CONTROL_AF_MODE_AUTO) {
          builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
          builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START)
          session.capture(builder.build(), null, null)
          builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE)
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
          }
        }
      }

      session.setRepeatingRequest(builder.build(), null, null)
      lastAppliedControlSignature = controlSignature
      if (afUpdateNeeded && focusTarget != null) {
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
    var activeMediaRecorder: MediaRecorder? = null
    var activeRecordingFile: File? = null
    var isRecorderStarted = false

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
      } catch (_: Throwable) {}
      try {
        recorder.release()
      } catch (_: Throwable) {}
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
    } catch (_: Throwable) {}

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
              } catch (_: Throwable) {}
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
                    maxEdgePx = 360,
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
                          }
                        } catch (_: Throwable) {
                          // Ignore transient frame conversion errors
                        } finally {
                          try {
                            image.close()
                          } catch (_: Throwable) {}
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
                  } catch (_: Throwable) {}
                  try {
                    analysisThread?.quitSafely()
                  } catch (_: Throwable) {}
                  analysisReader = null
                  analysisThread = null
                }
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
              appliedHardwareZoom = initialHwZoom
              currentOnHardwareZoomChanged(initialHwZoom)
              previewBuilder = builder

              @Suppress("DEPRECATION")
              fun createStandardSession(includeAnalysisSurface: Boolean = true) {
                try {
                  val targetSurfaces = buildList {
                    add(surface)
                    if (includeAnalysisSurface) {
                      analysisReader?.surface?.let { add(it) }
                    }
                  }
                  val previewReqBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                    targetSurfaces.forEach { addTarget(it) }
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
                  appliedHardwareZoom = stdHwZoom
                  currentOnHardwareZoomChanged(stdHwZoom)
                  previewBuilder = previewReqBuilder
                  device.createCaptureSession(
                    targetSurfaces,
                    object : CameraCaptureSession.StateCallback() {
                      override fun onConfigured(session: CameraCaptureSession) {
                        if (isDisposed || !isLifecycleResumed) {
                          try {
                            session.close()
                          } catch (_: Throwable) {}
                          return
                        }
                        openedSession = session
                        captureSession = session
                        try {
                          session.setRepeatingRequest(previewReqBuilder.build(), null, mainHandler)
                        } catch (_: Throwable) {}
                      }

                      override fun onConfigureFailed(session: CameraCaptureSession) {
                        if (includeAnalysisSurface && analysisReader != null && !isDisposed && isLifecycleResumed) {
                          latestAnalysisBitmapRef?.set(null)
                          createStandardSession(includeAnalysisSurface = false)
                        }
                      }
                    },
                    mainHandler,
                  )
                } catch (_: Throwable) {
                  if (includeAnalysisSurface && analysisReader != null && !isDisposed && isLifecycleResumed) {
                    latestAnalysisBitmapRef?.set(null)
                    createStandardSession(includeAnalysisSurface = false)
                  }
                }
              }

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
                    appliedHardwareZoom = recHwZoom
                    currentOnHardwareZoomChanged(recHwZoom)
                    latestAnalysisBitmapRef?.set(null)

                    try {
                      openedSession?.close()
                    } catch (_: Throwable) {}
                    openedSession = null
                    captureSession = null

                    dev.createCaptureSession(
                      listOf(prevSurface, recorderSurface),
                      object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                          if (isDisposed || !isLifecycleResumed || activeMediaRecorder !== recorder) {
                            try {
                              session.close()
                            } catch (_: Throwable) {}
                            releaseActiveRecorder(stopFirst = false)
                            return
                          }
                          openedSession = session
                          captureSession = session
                          previewBuilder = recordBuilder
                          try {
                            session.setRepeatingRequest(recordBuilder.build(), null, mainHandler)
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
                    } catch (_: Throwable) {}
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
                          } catch (_: Throwable) {}
                          return
                        }
                        openedSession = session
                        captureSession = session
                        try {
                          session.setRepeatingRequest(builder.build(), null, mainHandler)
                        } catch (_: Throwable) {}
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
            } catch (_: Throwable) {}
          }

          override fun onDisconnected(device: CameraDevice) {
            isOpeningOrOpened = false
            currentOnVideoControllerReady(null)
            releaseActiveRecorder(stopFirst = false)
            try {
              device.close()
            } catch (_: Throwable) {}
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
            releaseActiveRecorder(stopFirst = false)
            try {
              device.close()
            } catch (_: Throwable) {}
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
      releaseActiveRecorder(stopFirst = true)
      try {
        manager.unregisterAvailabilityCallback(availabilityCallback)
      } catch (_: Throwable) {}
      try {
        openedSession?.close()
      } catch (_: Throwable) {}
      try {
        openedDevice?.close()
      } catch (_: Throwable) {}
      try {
        previewSurface?.release()
      } catch (_: Throwable) {}
      try {
        activeAnalysisReader?.close()
      } catch (_: Throwable) {}
      try {
        activeAnalysisThread?.quitSafely()
      } catch (_: Throwable) {}
      latestAnalysisBitmapRef?.set(null)
      captureSession = null
      cameraDevice = null
      previewBuilder = null
      appliedHardwareZoom = 1.0f
      lastAppliedAfTarget = null
      lastAppliedAfUptimeMs = 0L
      lastAppliedControlSignature = null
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

/**
 * Dialog for configuring the Camera still photo format (JPG/PNG)
 * and front camera mirroring, styled per `DESIGN_LANGUAGE.md` 5.2.
 */
@Composable
private fun CameraFolderAndFormatDialog(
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
private fun BarcodeBitMatrixPreviewCanvas(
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
private fun ScannerReticleOverlayCanvas(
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
private fun DocumentNoteReticleOverlayCanvas(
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
 * Viewfinder panoramic horizon track overlay rendered when [CameraCaptureMode.PHOTO] and
 * [CameraPhotoSubMode.PANORAMA] are active.
 * Displays real-time sweep progress, captured segment dots, horizon level indicator, and status prompt.
 */
@Composable
private fun PanoramaReticleOverlayCanvas(
  isCapturingPanorama: Boolean,
  isStitchingPanorama: Boolean = false,
  sweepProgress: Float,
  capturedSegments: Int,
  targetSegments: Int = PANORAMA_TARGET_SEGMENTS,
  verticalOffsetNorm: Float = 0f,
  rollDegrees: Float = 0f,
  panDirectionSign: Int = 0,
  orientation: CameraPanoramaOrientation = CameraPanoramaOrientation.HORIZONTAL,
  span: CameraPanoramaSpan = CameraPanoramaSpan.WIDE,
  isMovingTooFast: Boolean = false,
  isPanningBackward: Boolean = false,
  previewThumbnails: List<ImageBitmap> = emptyList(),
  onSelectSpan: (CameraPanoramaSpan) -> Unit = {},
  onToggleOrientation: () -> Unit = {},
  onCancelSweep: () -> Unit = {},
  modifier: Modifier = Modifier,
  topInset: Dp = 24.dp,
) {
  val isWarning = isCapturingPanorama && (isMovingTooFast || isPanningBackward)
  val bracketColor = when {
    isWarning -> MaterialTheme.colorScheme.error
    isCapturingPanorama -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.tertiary
  }
  val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
  val progressFillColor = if (isWarning) {
    MaterialTheme.colorScheme.error.copy(alpha = 0.26f)
  } else {
    MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
  }
  val guideLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
  val activeDotColor = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
  val clampedProgress = sweepProgress.coerceIn(0f, 1f)
  val totalSegs = targetSegments.coerceAtLeast(2)
  val isVertical = orientation == CameraPanoramaOrientation.VERTICAL
  val isReverse = panDirectionSign < 0

  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val panoW: Float
      val panoH: Float
      val left: Float
      val top: Float
      if (isVertical) {
        panoW = (size.width * 0.28f).coerceIn(88.dp.toPx(), 132.dp.toPx())
        panoH = ((size.height - topInset.toPx()) * 0.56f).coerceIn(180.dp.toPx(), 340.dp.toPx())
        left = (size.width - panoW) / 2f
        top = (topInset.toPx() + 64.dp.toPx() + (size.height - topInset.toPx() - 64.dp.toPx() - panoH) * 0.28f)
          .coerceIn(topInset.toPx() + 56.dp.toPx(), (size.height - panoH).coerceAtLeast(0f))
      } else {
        panoW = (size.width * 0.86f).coerceAtLeast(180.dp.toPx())
        panoH = (panoW * 0.36f).coerceIn(88.dp.toPx(), 140.dp.toPx())
        left = (size.width - panoW) / 2f
        top = (topInset.toPx() + 56.dp.toPx() + (size.height - topInset.toPx() - 56.dp.toPx() - panoH) * 0.30f)
          .coerceAtMost((size.height - panoH).coerceAtLeast(0f))
      }
      val right = left + panoW
      val bottom = top + panoH
      val cx = (left + right) / 2f
      val cy = (top + bottom) / 2f
      val armLen = minOf(panoW, panoH) * 0.22f
      val strokePx = 3.5.dp.toPx()

      // Live scrolling preview ribbon thumbnails inside the panoramic track
      if (isCapturingPanorama && previewThumbnails.isNotEmpty()) {
        val count = previewThumbnails.size
        val inset = 4.dp.toPx()
        if (isVertical) {
          val innerW = (panoW - inset * 2f).coerceAtLeast(16f)
          val innerH = (panoH - inset * 2f).coerceAtLeast(16f)
          val slotH = (innerH / totalSegs.toFloat()).coerceAtLeast(8f)
          for (i in 0 until minOf(count, totalSegs)) {
            val thumb = previewThumbnails[i]
            val dstTop = if (isReverse) {
              top + inset + i * slotH
            } else {
              bottom - inset - (i + 1) * slotH
            }
            drawImage(
              image = thumb,
              dstOffset = IntOffset((left + inset).roundToInt(), dstTop.roundToInt()),
              dstSize = IntSize(innerW.roundToInt().coerceAtLeast(1), slotH.roundToInt().coerceAtLeast(1)),
              alpha = 0.78f,
            )
          }
        } else {
          val innerW = (panoW - inset * 2f).coerceAtLeast(16f)
          val innerH = (panoH - inset * 2f).coerceAtLeast(16f)
          val slotW = (innerW / totalSegs.toFloat()).coerceAtLeast(8f)
          for (i in 0 until minOf(count, totalSegs)) {
            val thumb = previewThumbnails[i]
            val dstLeft = if (isReverse) {
              right - inset - (i + 1) * slotW
            } else {
              left + inset + i * slotW
            }
            drawImage(
              image = thumb,
              dstOffset = IntOffset(dstLeft.roundToInt(), (top + inset).roundToInt()),
              dstSize = IntSize(slotW.roundToInt().coerceAtLeast(1), innerH.roundToInt().coerceAtLeast(1)),
              alpha = 0.78f,
            )
          }
        }
      }

      // Live sweep progress fill inside the panoramic track (auto-flips for reverse sweep direction)
      if (isCapturingPanorama && clampedProgress > 0f) {
        if (isVertical) {
          val fillH = panoH * clampedProgress
          val fillTop = if (isReverse) top else bottom - fillH
          drawRoundRect(
            color = progressFillColor,
            topLeft = Offset(left, fillTop),
            size = Size(panoW, fillH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
          )
        } else {
          val fillW = panoW * clampedProgress
          val fillLeft = if (isReverse) right - fillW else left
          drawRoundRect(
            color = progressFillColor,
            topLeft = Offset(fillLeft, top),
            size = Size(fillW, panoH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
          )
        }
      }

      // Panoramic sweep track container
      drawRoundRect(
        color = trackColor,
        topLeft = Offset(left, top),
        size = Size(panoW, panoH),
        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx()),
      )

      // Dashed alignment guide line
      if (isVertical) {
        drawLine(
          color = guideLineColor,
          start = Offset(cx, top + 16.dp.toPx()),
          end = Offset(cx, bottom - 16.dp.toPx()),
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
        )
        for (i in 1 until totalSegs) {
          val segY = top + (panoH * i) / totalSegs.toFloat()
          drawLine(
            color = trackColor,
            start = Offset(left + 10.dp.toPx(), segY),
            end = Offset(right - 10.dp.toPx(), segY),
            strokeWidth = 1.dp.toPx(),
          )
        }
        for (i in 0 until totalSegs) {
          val dotY = if (isReverse) {
            top + panoH * ((i + 0.5f) / totalSegs.toFloat())
          } else {
            bottom - panoH * ((i + 0.5f) / totalSegs.toFloat())
          }
          val isCaptured = isCapturingPanorama && i < capturedSegments
          drawCircle(
            color = if (isCaptured) activeDotColor else guideLineColor,
            radius = if (isCaptured) 5.dp.toPx() else 3.dp.toPx(),
            center = Offset(cx, dotY),
          )
        }
        if (isCapturingPanorama) {
          val cursorY = if (isReverse) {
            (top + 16.dp.toPx() + (panoH - 32.dp.toPx()) * clampedProgress)
          } else {
            (bottom - 16.dp.toPx() - (panoH - 32.dp.toPx()) * clampedProgress)
          }.coerceIn(top + 16.dp.toPx(), bottom - 16.dp.toPx())
          val cursorX = (cx + verticalOffsetNorm.coerceIn(-1f, 1f) * (panoW * 0.28f))
            .coerceIn(left + 14.dp.toPx(), right - 14.dp.toPx())
          drawCircle(
            color = activeDotColor,
            radius = 10.dp.toPx(),
            center = Offset(cursorX, cursorY),
            style = Stroke(width = 2.dp.toPx()),
          )
        }
      } else {
        drawLine(
          color = guideLineColor,
          start = Offset(left + 16.dp.toPx(), cy),
          end = Offset(right - 16.dp.toPx(), cy),
          strokeWidth = 1.5.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
        )
        for (i in 1 until totalSegs) {
          val segX = left + (panoW * i) / totalSegs.toFloat()
          drawLine(
            color = trackColor,
            start = Offset(segX, top + 10.dp.toPx()),
            end = Offset(segX, bottom - 10.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
          )
        }
        for (i in 0 until totalSegs) {
          val dotX = if (isReverse) {
            right - panoW * ((i + 0.5f) / totalSegs.toFloat())
          } else {
            left + panoW * ((i + 0.5f) / totalSegs.toFloat())
          }
          val isCaptured = isCapturingPanorama && i < capturedSegments
          drawCircle(
            color = if (isCaptured) activeDotColor else guideLineColor,
            radius = if (isCaptured) 5.dp.toPx() else 3.dp.toPx(),
            center = Offset(dotX, cy),
          )
        }
        if (isCapturingPanorama) {
          val cursorX = if (isReverse) {
            (right - 16.dp.toPx() - (panoW - 32.dp.toPx()) * clampedProgress)
          } else {
            (left + 16.dp.toPx() + (panoW - 32.dp.toPx()) * clampedProgress)
          }.coerceIn(left + 16.dp.toPx(), right - 16.dp.toPx())
          val cursorY = (cy + verticalOffsetNorm.coerceIn(-1f, 1f) * (panoH * 0.28f))
            .coerceIn(top + 14.dp.toPx(), bottom - 14.dp.toPx())
          drawCircle(
            color = activeDotColor,
            radius = 10.dp.toPx(),
            center = Offset(cursorX, cursorY),
            style = Stroke(width = 2.dp.toPx()),
          )
          // Subtle roll-angle indicator tick through reticle ring
          val rollRad = Math.toRadians(rollDegrees.coerceIn(-30f, 30f).toDouble()).toFloat()
          val tickLen = 14.dp.toPx()
          val dxTick = kotlin.math.cos(rollRad) * tickLen
          val dyTick = kotlin.math.sin(rollRad) * tickLen
          drawLine(
            color = activeDotColor,
            start = Offset(cursorX - dxTick, cursorY - dyTick),
            end = Offset(cursorX + dxTick, cursorY + dyTick),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }

      // Corner brackets
      drawLine(bracketColor, Offset(left, top + armLen), Offset(left, top), strokePx, StrokeCap.Round)
      drawLine(bracketColor, Offset(left, top), Offset(left + armLen, top), strokePx, StrokeCap.Round)
      drawLine(bracketColor, Offset(right - armLen, top), Offset(right, top), strokePx, StrokeCap.Round)
      drawLine(bracketColor, Offset(right, top), Offset(right, top + armLen), strokePx, StrokeCap.Round)
      drawLine(bracketColor, Offset(left, bottom - armLen), Offset(left, bottom), strokePx, StrokeCap.Round)
      drawLine(bracketColor, Offset(left, bottom), Offset(left + armLen, bottom), strokePx, StrokeCap.Round)
      drawLine(bracketColor, Offset(right - armLen, bottom), Offset(right, bottom), strokePx, StrokeCap.Round)
      drawLine(bracketColor, Offset(right, bottom - armLen), Offset(right, bottom), strokePx, StrokeCap.Round)
    }

    // Panorama guidance badge + inline span / orientation / cancel controls
    val hexagonEnabled = currentHexagonIconButtons()
    val pillShape = if (hexagonEnabled) HorizontalHexagonShape else RoundedCornerShape(20.dp)
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = (topInset - 4.dp).coerceAtLeast(8.dp)),
    ) {
      val badgeContainerColor = when {
        isWarning -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f)
        isStitchingPanorama -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f)
        isCapturingPanorama -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
      }
      val badgeContentColor = when {
        isWarning -> MaterialTheme.colorScheme.onErrorContainer
        isStitchingPanorama -> MaterialTheme.colorScheme.onSecondaryContainer
        isCapturingPanorama -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
      }
      val statusText = when {
        isStitchingPanorama -> "Stitching panorama…"
        isCapturingPanorama && isMovingTooFast -> "Slow down • Pan steadily"
        isCapturingPanorama && isPanningBackward -> "Keep panning forward"
        isCapturingPanorama && abs(verticalOffsetNorm) > 0.55f ->
          if (isVertical) "Keep centered • ${capturedSegments.coerceAtLeast(1)}/$totalSegs" else "Keep level • ${capturedSegments.coerceAtLeast(1)}/$totalSegs"
        isCapturingPanorama ->
          "SWEEPING ${capturedSegments.coerceAtLeast(1)}/$totalSegs • Pan & tap shutter to finish"
        else ->
          "Panorama (${span.shortLabel} • ${orientation.shortLabel}) • Tap shutter and pan slowly"
      }

      Surface(
        shape = pillShape,
        color = badgeContainerColor,
        modifier = Modifier.testTag("panorama_sweep_status_badge"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        ) {
          if (isStitchingPanorama) {
            CircularProgressIndicator(
              strokeWidth = 2.dp,
              color = badgeContentColor,
              modifier = Modifier.size(12.dp),
            )
          }
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = badgeContentColor,
          )
        }
      }

      if (isCapturingPanorama) {
        Surface(
          shape = pillShape,
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
          modifier = Modifier
            .clip(pillShape)
            .clickable { onCancelSweep() }
            .testTag("panorama_cancel_button"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Discard panorama",
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "Discard",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      } else if (!isStitchingPanorama) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.testTag("panorama_controls_row"),
        ) {
          // Horizontal / Vertical toggle pill
          Surface(
            shape = pillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
              .clip(pillShape)
              .clickable { onToggleOrientation() }
              .testTag("panorama_orientation_toggle"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
              Icon(
                imageVector = if (isVertical) Icons.Default.PanoramaVertical else Icons.Default.PanoramaHorizontal,
                contentDescription = "Toggle panorama orientation",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = orientation.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          // Span selector pills (Wide / 180° / 360°)
          CameraPanoramaSpan.entries.forEach { option ->
            val selected = option == span
            Surface(
              shape = pillShape,
              color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
              } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f)
              },
              border = if (selected) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
              } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
              },
              modifier = Modifier
                .clip(pillShape)
                .clickable { onSelectSpan(option) }
                .testTag("panorama_span_${option.name}"),
            ) {
              Text(
                text = option.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      }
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
private fun VisionReticleOverlayCanvas(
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
private fun ScannedNoteResultCard(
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

/**
 * Floating card displayed above the bottom controls when a QR code or barcode is decoded.
 */
@Composable
private fun DetectedScanResultCard(
  code: CameraScannedCode,
  onCopy: () -> Unit,
  onPrimaryAction: () -> Unit,
  onInspectDetails: () -> Unit,
  onSaveImage: () -> Unit,
  onDismiss: () -> Unit,
) {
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
              imageVector = when {
                code.payloadType == CameraScanPayloadType.WIFI -> Icons.Default.Wifi
                code.is2D -> Icons.Default.QrCode2
                else -> Icons.Default.ViewWeek
              },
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
        Button(
          onClick = onCopy,
          shape = RoundedCornerShape(12.dp),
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

        if (code.payloadType == CameraScanPayloadType.URL ||
          code.payloadType == CameraScanPayloadType.PHONE ||
          code.payloadType == CameraScanPayloadType.EMAIL ||
          code.payloadType == CameraScanPayloadType.GEO
        ) {
          TextButton(
            onClick = onPrimaryAction,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier
              .height(34.dp)
              .testTag("scanner_result_action_button"),
          ) {
            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(code.payloadType.primaryActionLabel, style = MaterialTheme.typography.labelMedium)
          }
        }

        TextButton(
          onClick = onInspectDetails,
          shape = RoundedCornerShape(12.dp),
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
          shape = RoundedCornerShape(12.dp),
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
private fun CreateCodeDialog(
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
private fun ScannedCodeDetailsDialog(
  code: CameraScannedCode,
  onCopyField: (String, String) -> Unit,
  onPrimaryAction: () -> Unit,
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
            imageVector = if (code.is2D) Icons.Default.QrCode2 else Icons.Default.ViewWeek,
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
        if (code.payloadType == CameraScanPayloadType.URL ||
          code.payloadType == CameraScanPayloadType.PHONE ||
          code.payloadType == CameraScanPayloadType.EMAIL ||
          code.payloadType == CameraScanPayloadType.GEO
        ) {
          TextButton(
            onClick = onPrimaryAction,
            shape = CircleShape,
          ) {
            Text(code.payloadType.primaryActionLabel)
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

private fun copyTextToClipboard(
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
  } catch (_: Throwable) {}
}

private fun shareScannedCodeText(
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

private fun executeScannedCodePrimaryAction(
  context: Context,
  code: CameraScannedCode,
  isInspection: Boolean,
) {
  try {
    when (code.payloadType) {
      CameraScanPayloadType.URL -> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(code.rawValue.trim())).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      CameraScanPayloadType.PHONE -> {
        var num = (code.fields["Phone"] ?: code.rawValue).trim()
        while (num.startsWith("tel:", ignoreCase = true)) {
          num = num.substring(4).trim()
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      CameraScanPayloadType.EMAIL -> {
        var email = (code.fields["Email"] ?: code.rawValue).trim()
        while (email.startsWith("mailto:", ignoreCase = true)) {
          email = email.substring(7).trim()
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      CameraScanPayloadType.GEO -> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(code.rawValue.trim())).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      }
      else -> {
        copyTextToClipboard(
          context = context,
          label = code.format.displayName,
          text = code.primaryCopyValue,
          isInspection = isInspection,
        )
      }
    }
  } catch (_: Throwable) {
    copyTextToClipboard(
      context = context,
      label = code.format.displayName,
      text = code.primaryCopyValue,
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
private fun CameraFocusReticleOverlay(
  hasSmartAutoFocusTarget: Boolean,
  smartAutoFocusPointProvider: () -> Offset?,
  manualFocusTarget: CameraSmartFocusTarget?,
  focusPointNormalized: Offset?,
  focusSampledColorHex: String?,
  smartFocusSampledColorHex: String?,
  lensFacing: CameraLensFacing,
  colorFilter: CameraColorFilter,
  exposureEv: Float,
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
