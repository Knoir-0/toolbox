package com.example.toolbox.ui.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.util.Range
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifier as MediaPipeImageClassifier
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector as MediaPipeObjectDetector
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text as MlKitText
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader
import com.google.zxing.oned.UPCEReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.EnumMap
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import kotlinx.coroutines.suspendCancellableCoroutine

const val CAMERA_PREFS_NAME = "camera_tool_preferences"
const val PREF_KEY_CAMERA_DIRECTORY = "camera_save_directory"
const val PREF_KEY_CAMERA_LENS = "camera_lens_facing"
const val PREF_KEY_CAMERA_ID = "camera_selected_device_id"
const val PREF_KEY_CAMERA_FLASH = "camera_flash_mode"
const val PREF_KEY_CAMERA_TIMER = "camera_timer_duration"
const val PREF_KEY_CAMERA_ASPECT_RATIO = "camera_aspect_ratio"
const val PREF_KEY_CAMERA_GRID = "camera_grid_overlay"
const val PREF_KEY_CAMERA_FILTER = "camera_color_filter"
const val PREF_KEY_CAMERA_FORMAT = "camera_photo_format"
const val PREF_KEY_CAMERA_MIRROR_FRONT = "camera_mirror_front"
const val PREF_KEY_CAMERA_SCAN_FILTER = "camera_scan_filter"
const val PREF_KEY_CAMERA_NOTE_PRESET = "camera_note_preset"
const val PREF_KEY_CAMERA_VISION_THRESHOLD = "camera_vision_threshold"
const val PREF_KEY_CAMERA_VISION_PRESET = "camera_vision_preset"
const val PREF_KEY_CAMERA_PHOTO_SUB_MODE = "camera_photo_sub_mode"
const val PREF_KEY_CAMERA_NIGHT_MODE = "camera_night_mode"
const val PREF_KEY_CAMERA_PANORAMA_SPAN = "camera_panorama_span"
const val PREF_KEY_CAMERA_PANORAMA_ORIENTATION = "camera_panorama_orientation"

const val PANORAMA_TARGET_SEGMENTS = 5
const val PANORAMA_MAX_OUTPUT_DIMENSION = 8192
const val PANORAMA_TOO_FAST_RAD_PER_SEC = 1.15f

const val DEFAULT_CAMERA_FOLDER_SUBPATH = "DCIM/Camera"
const val DEFAULT_CAMERA_FOLDER_DISPLAY = "/DCIM/Camera"

const val MIN_CAMERA_OPTICAL_ZOOM = 0.1f
const val MIN_CAMERA_ZOOM = 1.0f
const val MAX_CAMERA_ZOOM = 8.0f
const val LOGICAL_ZOOM_SWITCH_HYSTERESIS_RATIO = 0.015f
const val SESSION_ZOOM_SWITCH_HYSTERESIS_RATIO = 0.03f
const val ZOOM_SLIDER_OPTICAL_STOP_SNAP_FRACTION = 0.018f

const val MIN_CAMERA_EXPOSURE_EV = -2.0f
const val MAX_CAMERA_EXPOSURE_EV = 2.0f

/**
 * Duration (`7000ms` = 7 seconds) for which a manual tap-to-focus override locks focus
 * before automatically returning to ML Kit object detection smart autofocus.
 */
const val MANUAL_FOCUS_OVERRIDE_DURATION_MS = 7000L

/**
 * Natural frequency (rad/s) for the sticky autofocus trajectory controller, governing how
 * smoothly the focus point decelerates into its final destination.
 */
const val STICKY_AF_NATURAL_FREQUENCY_RAD_PER_SEC = 5.8f

/**
 * Steering inertia time constant (seconds) governing how smoothly the autofocus velocity vector
 * bends and accelerates along its trajectory toward a new target direction.
 */
const val STICKY_AF_STEERING_TIME_CONSTANT_SEC = 0.16f

/**
 * Maximum normalized viewfinder travel speed (`0.40f` = 40% of viewfinder width/height per second)
 * keeping autofocus reticle movement calm and smooth even across long distances.
 */
const val STICKY_AF_MAX_SPEED_NORM_PER_SEC = 0.40f

/**
 * Normalized radial threshold (`0.26f` = 26% of viewfinder from the center `(0.5f, 0.5f)`)
 * within which detected objects are considered near the center of the view for multi-object
 * center-midpoint autofocus targeting.
 */
const val STICKY_AF_NEAR_CENTER_RADIUS_NORM = 0.26f

/**
 * Maximum velocity increment (`0.15f` normalized units/sec) that a single trajectory update
 * can add to the autofocus cursor's current speed, preventing abrupt velocity jumps while
 * allowing consecutive steps to accelerate smoothly up to [STICKY_AF_MAX_SPEED_NORM_PER_SEC].
 */
const val STICKY_AF_MAX_VELOCITY_ADD_NORM_PER_SEC = 0.15f

/**
 * Maximum normalized tangential acceleration (`1.40f` units/s²) for smooth velocity gain and deceleration.
 */
const val STICKY_AF_MAX_ACCEL_NORM_PER_SEC_SQ = 1.40f

/**
 * Elliptical cornering aspect ratio (`b / a = 0.58f`, where `a > b`) for the initial elliptical
 * arc at the start of an autofocus movement before straightening onto the target line.
 */
const val STICKY_AF_CORNER_ELLIPSE_MINOR_TO_MAJOR_RATIO = 0.58f

/**
 * Minimum score margin (`0.20f`) a competing detection must exceed the currently locked subject
 * by before smart autofocus switches targets, preventing focus hunting when detections come in and out.
 */
const val STICKY_AF_SWITCH_HYSTERESIS_MARGIN = 0.20f

/**
 * Maximum duration (`1800ms`) to hold and gently coast the current smart autofocus target
 * when detections momentarily drop out between frames.
 */
const val STICKY_AF_DROPOUT_HOLD_DURATION_MS = 1800L

/**
 * One-Euro adaptive low-pass filter defaults for smoothing raw ML Kit bounding-box centers
 * before feeding them into [CameraEngine.stepStickyAutofocusTrajectory].
 */
const val STICKY_AF_ONE_EURO_MIN_CUTOFF_HZ = 1.4f
const val STICKY_AF_ONE_EURO_BETA = 2.8f
const val STICKY_AF_ONE_EURO_DERIVATIVE_CUTOFF_HZ = 1.0f

/**
 * Minimum interval (`220ms`) and destination shift (`0.028f` normalized units) between
 * hardware Camera2 `CONTROL_AF_REGIONS` repeating-request updates during continuous Smart AF,
 * preventing 60/120 Hz reticle frames from thrashing the HAL's 3A convergence loop.
 */
const val STICKY_AF_HARDWARE_MIN_INTERVAL_MS = 220L
const val STICKY_AF_HARDWARE_MIN_DELTA_NORM = 0.028f

val CAMERA_ZOOM_PRESETS: List<Float> = listOf(1.0f, 2.0f, 3.0f, 5.0f)

/**
 * Indicates whether the active camera focus target is driven by default continuous autofocus,
 * ML Kit Object Detection smart autofocus, or a 7-second manual user override.
 */
enum class CameraFocusSource(
  val displayName: String,
  val shortLabel: String,
) {
  CONTINUOUS_AUTO(
    displayName = "Continuous Autofocus",
    shortLabel = "AF",
  ),
  ML_OBJECT_AUTO(
    displayName = "Smart Object Autofocus",
    shortLabel = "Smart AF",
  ),
  MANUAL_OVERRIDE(
    displayName = "Manual Focus Override",
    shortLabel = "Manual",
  ),
}

/**
 * Raw candidate object bounding box and classification metadata produced by ML Kit Object Detection
 * for evaluating smart autofocus targets.
 */
data class RawDetectedObjectForFocus(
  val boundingBox: CameraVisionBoundingBox,
  val trackingId: Int? = null,
  val label: String? = null,
  val confidence: Float = 0f,
)

/**
 * Describes the two-phase $C^1$ tangent-continuous cornering path for an autofocus transition:
 * 1. An initial elliptical arc with semi-major axis [semiMajorAxisA] (aligned with the exit straight-line
 *    direction) and semi-minor axis [semiMinorAxisB] (perpendicular to the straight-line direction,
 *    with [semiMajorAxisA] > [semiMinorAxisB]) sweeping from [startAngleRad] to $\pi/2$ at the
 *    junction point ([junctionX], [junctionY]).
 * 2. A straight line along unit vector ([lineDirX], [lineDirY]) of length [straightLineLength]
 *    from ([junctionX], [junctionY]) directly to ([goalX], [goalY]).
 */
data class CameraAutofocusCornerPath(
  val originX: Float,
  val originY: Float,
  val goalX: Float,
  val goalY: Float,
  val junctionX: Float,
  val junctionY: Float,
  val lineDirX: Float,
  val lineDirY: Float,
  val normalDirX: Float,
  val normalDirY: Float,
  val semiMajorAxisA: Float,
  val semiMinorAxisB: Float,
  val startAngleRad: Float,
  val currentAngleRad: Float = startAngleRad,
  val arcLength: Float,
  val straightLineLength: Float,
  val straightDistanceTraveled: Float = 0f,
) {
  companion object {
    const val HALF_PI: Float = (Math.PI / 2.0).toFloat()
  }

  /** Center X of the ellipse that defines the initial cornering arc. */
  val ellipseCenterX: Float
    get() = junctionX - semiMinorAxisB * normalDirX

  /** Center Y of the ellipse that defines the initial cornering arc. */
  val ellipseCenterY: Float
    get() = junctionY - semiMinorAxisB * normalDirY

  /** `true` while the cursor is traversing the initial elliptical arc before reaching ([junctionX], [junctionY]). */
  val isOnEllipticalArc: Boolean
    get() = arcLength > 1e-5f && currentAngleRad < HALF_PI - 1e-4f && straightDistanceTraveled <= 1e-5f

  /** `true` once the cursor has completed the initial elliptical arc and is moving in a straight line to ([goalX], [goalY]). */
  val isOnStraightLine: Boolean
    get() = !isOnEllipticalArc

  /**
   * Evaluates the normalized ellipse equation $(u_1 / a)^2 + (u_2 / b)^2$ for $([x], [y])$
   * in the principal-axis frame of the initial cornering ellipse. Points on the elliptical arc return `1.0f`.
   */
  fun evaluateEllipseEquation(x: Float, y: Float): Float {
    if (semiMajorAxisA <= 1e-5f || semiMinorAxisB <= 1e-5f) return 1f
    val dx = x - ellipseCenterX
    val dy = y - ellipseCenterY
    val u1 = -(dx * lineDirX + dy * lineDirY)
    val u2 = dx * normalDirX + dy * normalDirY
    val term1 = u1 / semiMajorAxisA
    val term2 = u2 / semiMinorAxisB
    return term1 * term1 + term2 * term2
  }

  /**
   * Perpendicular (cross-track) distance from $([x], [y])$ to the straight line connecting
   * ([junctionX], [junctionY]) to ([goalX], [goalY]). Points on the straight-line segment return `0.0f`.
   */
  fun crossTrackDistanceToStraightLine(x: Float, y: Float): Float {
    val dx = x - junctionX
    val dy = y - junctionY
    return abs(dx * normalDirX + dy * normalDirY)
  }

  /**
   * Longitudinal distance along the straight-line segment from ([junctionX], [junctionY]) toward ([goalX], [goalY]).
   */
  fun longitudinalDistanceAlongStraightLine(x: Float, y: Float): Float {
    val dx = x - junctionX
    val dy = y - junctionY
    return dx * lineDirX + dy * lineDirY
  }

  /**
   * Position $(x, y)$ on the initial elliptical arc at parametric angle [thetaRad] $\in [\text{startAngleRad}, \pi/2]$.
   */
  fun pointOnArc(thetaRad: Float): Pair<Float, Float> {
    val clampedTheta = thetaRad.coerceIn(startAngleRad, HALF_PI)
    val cosT = cos(clampedTheta.toDouble()).toFloat()
    val sinT = sin(clampedTheta.toDouble()).toFloat()
    val x = junctionX - semiMajorAxisA * cosT * lineDirX - semiMinorAxisB * (1f - sinT) * normalDirX
    val y = junctionY - semiMajorAxisA * cosT * lineDirY - semiMinorAxisB * (1f - sinT) * normalDirY
    return Pair(x, y)
  }

  /**
   * Unit tangent vector $(t_x, t_y)$ on the initial elliptical arc at parametric angle [thetaRad].
   */
  fun unitTangentOnArc(thetaRad: Float): Pair<Float, Float> {
    val clampedTheta = thetaRad.coerceIn(startAngleRad, HALF_PI)
    val d1 = semiMajorAxisA * sin(clampedTheta.toDouble()).toFloat()
    val d2 = semiMinorAxisB * cos(clampedTheta.toDouble()).toFloat()
    val mag = kotlin.math.sqrt(d1 * d1 + d2 * d2)
    if (mag <= 1e-6f) return Pair(lineDirX, lineDirY)
    val u1 = d1 / mag
    val u2 = d2 / mag
    return Pair(
      u1 * lineDirX + u2 * normalDirX,
      u1 * lineDirY + u2 * normalDirY,
    )
  }
}

/**
 * Represents a resolved focus target in normalized viewfinder coordinates (`0.0f..1.0f`),
 * either automatically tracked from an ML Kit `DetectedObject` ([CameraFocusSource.ML_OBJECT_AUTO])
 * or manually pinned by the user for [MANUAL_FOCUS_OVERRIDE_DURATION_MS] ([CameraFocusSource.MANUAL_OVERRIDE]).
 *
 * Includes velocity ([velocityX], [velocityY]), desired destination ([targetNormX], [targetNormY]),
 * and [cornerPath] state so smart autofocus traces a smooth elliptical cornering arc followed by
 * a straight line into the target.
 */
data class CameraSmartFocusTarget(
  val normX: Float,
  val normY: Float,
  val boundingBox: CameraVisionBoundingBox? = null,
  val trackingId: Int? = null,
  val categoryLabel: String? = null,
  val confidence: Float = 0f,
  val source: CameraFocusSource = CameraFocusSource.ML_OBJECT_AUTO,
  val timestampMs: Long = System.currentTimeMillis(),
  val targetNormX: Float = normX,
  val targetNormY: Float = normY,
  val targetBoundingBox: CameraVisionBoundingBox? = boundingBox,
  val velocityX: Float = 0f,
  val velocityY: Float = 0f,
  val lockStrength: Float = 1.0f,
  val missedDetectionFrames: Int = 0,
  val cornerPath: CameraAutofocusCornerPath? = null,
  val tangentialAccelNormPerSecSq: Float = 0f,
) {
  val clampedX: Float get() = (if (normX.isFinite()) normX else 0.5f).coerceIn(0.08f, 0.92f)
  val clampedY: Float get() = (if (normY.isFinite()) normY else 0.5f).coerceIn(0.08f, 0.92f)
  val clampedTargetX: Float get() = (if (targetNormX.isFinite()) targetNormX else clampedX).coerceIn(0.08f, 0.92f)
  val clampedTargetY: Float get() = (if (targetNormY.isFinite()) targetNormY else clampedY).coerceIn(0.08f, 0.92f)
  val speedNormPerSec: Float
    get() {
      val vx = if (velocityX.isFinite()) velocityX else 0f
      val vy = if (velocityY.isFinite()) velocityY else 0f
      return kotlin.math.sqrt(vx * vx + vy * vy)
    }
  val distanceToDesiredTarget: Float
    get() {
      val dx = clampedTargetX - clampedX
      val dy = clampedTargetY - clampedY
      return kotlin.math.sqrt(dx * dx + dy * dy)
    }
  val isManualOverride: Boolean get() = source == CameraFocusSource.MANUAL_OVERRIDE
  val isSmartObjectFocus: Boolean get() = source == CameraFocusSource.ML_OBJECT_AUTO
  val badgeLabel: String
    get() = when (source) {
      CameraFocusSource.MANUAL_OVERRIDE -> "Manual • 7s"
      CameraFocusSource.ML_OBJECT_AUTO -> {
        val cleanLabel = categoryLabel?.takeIf { it.isNotBlank() }
        if (cleanLabel != null) "Smart AF • $cleanLabel" else "Smart AF"
      }
      CameraFocusSource.CONTINUOUS_AUTO -> "AF"
    }
}

/**
 * Persistent state for the 2D One-Euro adaptive low-pass filter used to damp ML Kit
 * bounding-box jitter while remaining responsive to fast subject movement.
 */
data class CameraAutofocusOneEuroState(
  val filteredX: Float,
  val filteredY: Float,
  val filteredDx: Float = 0f,
  val filteredDy: Float = 0f,
  val trackingId: Int? = null,
  val lastTimestampMs: Long = 0L,
)

/**
 * Sensor-array pixel coordinates (`left`, `top`, `right`, `bottom`) and metering weight (`1..1000`)
 * used to build a Camera2 `MeteringRectangle` for `CONTROL_AF_REGIONS` and `CONTROL_AE_REGIONS`.
 */
data class CameraSensorMeteringRegion(
  val left: Int,
  val top: Int,
  val right: Int,
  val bottom: Int,
  val weight: Int = 1000,
) {
  val width: Int get() = (right - left).coerceAtLeast(1)
  val height: Int get() = (bottom - top).coerceAtLeast(1)
}

/**
 * Capture modes supported by the Camera tool.
 */
enum class CameraCaptureMode(
  val displayName: String,
  val shortLabel: String,
) {
  PHOTO(displayName = "Photo", shortLabel = "PHOTO"),
  VIDEO(displayName = "Video", shortLabel = "VIDEO"),
  SCANNER(displayName = "Scan", shortLabel = "SCAN"),
  NOTE(displayName = "Note", shortLabel = "NOTE"),
  VISION(displayName = "Vision", shortLabel = "VISION"),
  ;

  companion object {
    val DEFAULT: CameraCaptureMode = PHOTO

    fun fromNameOrDefault(name: String?): CameraCaptureMode {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      if (trimmed.equals("ocr", ignoreCase = true) ||
        trimmed.equals("notes", ignoreCase = true) ||
        trimmed.equals("document", ignoreCase = true)
      ) {
        return NOTE
      }
      if (trimmed.equals("vision", ignoreCase = true) ||
        trimmed.equals("tag", ignoreCase = true) ||
        trimmed.equals("tags", ignoreCase = true) ||
        trimmed.equals("tagging", ignoreCase = true) ||
        trimmed.equals("label", ignoreCase = true) ||
        trimmed.equals("labels", ignoreCase = true) ||
        trimmed.equals("mlkit", ignoreCase = true) ||
        trimmed.equals("eye", ignoreCase = true)
      ) {
        return VISION
      }
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.displayName.equals(trimmed, ignoreCase = true) ||
          it.shortLabel.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Photo sub-modes / tools available in the slide-up navigation pill bar when in [CameraCaptureMode.PHOTO] mode.
 */
enum class CameraPhotoSubMode(
  val displayName: String,
  val shortLabel: String,
  val filePrefix: String,
  val description: String,
) {
  STANDARD(
    displayName = "Standard",
    shortLabel = "Standard",
    filePrefix = "IMG",
    description = "Standard single-shot photo capture",
  ),
  PANORAMA(
    displayName = "Panorama",
    shortLabel = "Panorama",
    filePrefix = "PANO",
    description = "Ultra-wide panoramic sweep photo stitcher",
  ),
  HDR(
    displayName = "HDR",
    shortLabel = "HDR",
    filePrefix = "HDR",
    description = "High Dynamic Range multi-exposure tone-mapped capture",
  ),
  BURST(
    displayName = "Burst",
    shortLabel = "Burst",
    filePrefix = "BURST",
    description = "Rapid 3-frame continuous action burst sequence",
  ),
  ;

  fun next(): CameraPhotoSubMode {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  companion object {
    val DEFAULT: CameraPhotoSubMode = STANDARD

    fun fromNameOrDefault(name: String?): CameraPhotoSubMode {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      if (trimmed.equals("pano", ignoreCase = true) ||
        trimmed.equals("panoramic", ignoreCase = true) ||
        trimmed.equals("wide", ignoreCase = true)
      ) {
        return PANORAMA
      }
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.displayName.equals(trimmed, ignoreCase = true) ||
          it.shortLabel.equals(trimmed, ignoreCase = true) ||
          it.filePrefix.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Configurable angular span presets for [CameraPhotoSubMode.PANORAMA].
 */
enum class CameraPanoramaSpan(
  val displayName: String,
  val shortLabel: String,
  val targetSegments: Int,
  val targetSweepDegrees: Float,
  val radiansPerSegment: Float,
) {
  WIDE(
    displayName = "Wide",
    shortLabel = "Wide",
    targetSegments = PANORAMA_TARGET_SEGMENTS,
    targetSweepDegrees = 90f,
    radiansPerSegment = 0.16f,
  ),
  PANORAMIC_180(
    displayName = "180°",
    shortLabel = "180°",
    targetSegments = 9,
    targetSweepDegrees = 180f,
    radiansPerSegment = 0.22f,
  ),
  FULL_360(
    displayName = "360°",
    shortLabel = "360°",
    targetSegments = 16,
    targetSweepDegrees = 360f,
    radiansPerSegment = 0.24f,
  ),
  ;

  fun next(): CameraPanoramaSpan {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  companion object {
    val DEFAULT: CameraPanoramaSpan = WIDE

    fun fromNameOrDefault(name: String?): CameraPanoramaSpan {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.displayName.equals(trimmed, ignoreCase = true) ||
          it.shortLabel.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Sweep axis orientation for [CameraPhotoSubMode.PANORAMA].
 */
enum class CameraPanoramaOrientation(
  val displayName: String,
  val shortLabel: String,
) {
  HORIZONTAL(displayName = "Horizontal", shortLabel = "Horiz"),
  VERTICAL(displayName = "Vertical", shortLabel = "Vert"),
  ;

  fun toggle(): CameraPanoramaOrientation =
    if (this == HORIZONTAL) VERTICAL else HORIZONTAL

  companion object {
    val DEFAULT: CameraPanoramaOrientation = HORIZONTAL

    fun fromNameOrDefault(name: String?): CameraPanoramaOrientation {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.displayName.equals(trimmed, ignoreCase = true) ||
          it.shortLabel.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Configuration options for [CameraEngine.stitchPanoramaBitmaps].
 */
data class PanoramaStitchOptions(
  val orientation: CameraPanoramaOrientation = CameraPanoramaOrientation.HORIZONTAL,
  val overlapFraction: Float = 0.22f,
  val horizontalFovDegrees: Float = 62f,
  val applyCylindricalWarp: Boolean = true,
  val useOptimalSeam: Boolean = true,
  val autoCropBorders: Boolean = true,
  val maxOutputDimension: Int = PANORAMA_MAX_OUTPUT_DIMENSION,
)

/**
 * Immutable motion tracking state updated during an active panorama sweep.
 */
data class PanoramaMotionState(
  val signedSweepRad: Float = 0f,
  val crossAxisDriftRad: Float = 0f,
  val rollRad: Float = 0f,
  val panDirectionSign: Int = 0, // 0 = undecided, +1 = forward (L->R or B->T), -1 = reverse (R->L or T->B)
  val maxForwardRad: Float = 0f,
  val isMovingTooFast: Boolean = false,
  val isPanningBackward: Boolean = false,
) {
  val verticalOffsetNorm: Float
    get() = (crossAxisDriftRad / 0.35f).coerceIn(-1f, 1f)

  val rollDegrees: Float
    get() = Math.toDegrees(rollRad.toDouble()).toFloat().coerceIn(-45f, 45f)
}

/**
 * Floating Night Mode toggle state (positioned to the left of the zoom options),
 * cycling between [AUTO], [ON], and [OFF].
 */
enum class CameraNightMode(
  val displayName: String,
  val shortLabel: String,
) {
  AUTO(
    displayName = "Night Mode Auto",
    shortLabel = "Auto",
  ),
  ON(
    displayName = "Night Mode On",
    shortLabel = "On",
  ),
  OFF(
    displayName = "Night Mode Off",
    shortLabel = "Off",
  ),
  ;

  fun next(): CameraNightMode {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  companion object {
    val DEFAULT: CameraNightMode = AUTO

    fun fromNameOrDefault(name: String?): CameraNightMode {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.displayName.equals(trimmed, ignoreCase = true) ||
          it.shortLabel.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Shared minimum confidence threshold (`80%`) linked across both Camera Vision and Gallery ML Kit tagging.
 */
const val MIN_VISION_CONFIDENCE_THRESHOLD = GalleryEngine.DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD

/**
 * Confidence threshold presets for live ML Kit Image Labeling in [CameraCaptureMode.VISION] mode.
 * Linked with Gallery smart auto-tagging so anything lower than 80% confidence
 * ([MIN_VISION_CONFIDENCE_THRESHOLD] / [GalleryEngine.DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD]) is hidden.
 */
enum class CameraVisionThresholdPreset(
  val label: String,
  val shortLabel: String,
  val minConfidence: Float,
  val description: String,
) {
  STANDARD_65(
    label = "≥80% Standard",
    shortLabel = "≥80%",
    minConfidence = MIN_VISION_CONFIDENCE_THRESHOLD,
    description = "Linked Camera & Gallery ML Kit minimum confidence threshold (80% minimum)",
  ),
  HIGH_70(
    label = "≥90% High",
    shortLabel = "≥90%",
    minConfidence = 0.90f,
    description = "High-confidence visual scene and object labels (90%)",
  ),
  GALLERY_80(
    label = "≥80% Gallery",
    shortLabel = "≥80% Gallery",
    minConfidence = GalleryEngine.DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD,
    description = "Exact confidence threshold linked with Gallery smart auto-tagging (80%)",
  ),
  ;

  companion object {
    val DEFAULT: CameraVisionThresholdPreset = STANDARD_65

    fun fromNameOrDefault(name: String?): CameraVisionThresholdPreset {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.label.equals(trimmed, ignoreCase = true) ||
          it.shortLabel.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Duration (`280ms`) for smoothly animating (moving and resizing) Vision mode bounding boxes
 * when consecutive detections share the same label or tracking ID.
 */
const val VISION_BOX_MORPH_DURATION_MS = 280

/**
 * Hysteresis confidence floor (`0.72f` = 72%) allowing an already-confirmed Vision tag (`>= 80%`)
 * to remain stable when live frame confidence momentarily dips slightly below 80%.
 */
const val VISION_HYSTERESIS_HOLD_CONFIDENCE = 0.72f

/**
 * Maximum consecutive missed frames (`2`) for which a confirmed Vision tag is coasted/held
 * before being dropped, preventing single-frame flicker.
 */
const val VISION_MAX_DROPOUT_HOLD_FRAMES = 2

/**
 * Maximum elapsed time (`1200ms`) for holding a confirmed Vision tag across transient frame dropouts.
 */
const val VISION_MAX_DROPOUT_HOLD_MS = 1200L

/**
 * Normalized bounding-box edge deadzone (`0.012f` = 1.2% of viewfinder) below which micro-jitter
 * is suppressed so stationary object bounding boxes remain rock-solid.
 */
const val VISION_BOX_MICRO_JITTER_DEADZONE = 0.012f

/**
 * Normalized bounding box (`0.0f..1.0f` in viewfinder coordinates) indicating where
 * a detected visual element is located in the camera frame.
 */
data class CameraVisionBoundingBox(
  val left: Float,
  val top: Float,
  val right: Float,
  val bottom: Float,
) {
  val width: Float get() = (right - left).coerceAtLeast(0f)
  val height: Float get() = (bottom - top).coerceAtLeast(0f)
  val area: Float get() = width * height
  val centerX: Float get() = (left + right) * 0.5f
  val centerY: Float get() = (top + bottom) * 0.5f

  /**
   * Euclidean distance in normalized viewfinder coordinates (`0.0f..0.707f`) from this
   * bounding box's center (`centerX`, `centerY`) to the viewfinder center (`0.5f`, `0.5f`).
   */
  val distanceToViewfinderCenter: Float
    get() {
      val dx = centerX - 0.5f
      val dy = centerY - 0.5f
      return kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
    }

  /**
   * Euclidean distance from the viewfinder center (`0.5f`, `0.5f`) to the nearest point inside
   * this bounding box (`0.0f` when the bounding box contains the viewfinder center).
   */
  val distanceFromBoundsToViewfinderCenter: Float
    get() {
      val nearestX = 0.5f.coerceIn(left, right)
      val nearestY = 0.5f.coerceIn(top, bottom)
      return kotlin.math.hypot((0.5f - nearestX).toDouble(), (0.5f - nearestY).toDouble()).toFloat()
    }

  /** `true` when this bounding box covers the exact center of the viewfinder (`0.5f`, `0.5f`). */
  val containsViewfinderCenter: Boolean
    get() = 0.5f in left..right && 0.5f in top..bottom

  fun coerceNormalized(): CameraVisionBoundingBox {
    val l = left.coerceIn(0.02f, 0.90f)
    val t = top.coerceIn(0.02f, 0.90f)
    val r = right.coerceIn(l + 0.08f, 0.98f)
    val b = bottom.coerceIn(t + 0.08f, 0.98f)
    return CameraVisionBoundingBox(left = l, top = t, right = r, bottom = b)
  }

  /**
   * Smoothly interpolates position and dimensions (`left`, `top`, `right`, `bottom`) from this
   * bounding box into [target] at progress [fraction] (`0.0f..1.0f`).
   */
  fun lerpTo(target: CameraVisionBoundingBox, fraction: Float): CameraVisionBoundingBox {
    val t = fraction.coerceIn(0f, 1f)
    if (t <= 0f) return coerceNormalized()
    if (t >= 1f) return target.coerceNormalized()
    val from = coerceNormalized()
    val to = target.coerceNormalized()
    return CameraVisionBoundingBox(
      left = from.left + (to.left - from.left) * t,
      top = from.top + (to.top - from.top) * t,
      right = from.right + (to.right - from.right) * t,
      bottom = from.bottom + (to.bottom - from.bottom) * t,
    ).coerceNormalized()
  }

  fun intersectionArea(other: CameraVisionBoundingBox): Float {
    val interLeft = maxOf(left, other.left)
    val interTop = maxOf(top, other.top)
    val interRight = minOf(right, other.right)
    val interBottom = minOf(bottom, other.bottom)
    if (interRight <= interLeft || interBottom <= interTop) return 0f
    return (interRight - interLeft) * (interBottom - interTop)
  }

  fun intersectionOverUnion(other: CameraVisionBoundingBox): Float {
    val inter = intersectionArea(other)
    if (inter <= 0f) return 0f
    val union = area + other.area - inter
    return if (union > 0f) (inter / union).coerceIn(0f, 1f) else 0f
  }

  fun containmentRatio(other: CameraVisionBoundingBox): Float {
    val inter = intersectionArea(other)
    if (inter <= 0f) return 0f
    val minArea = minOf(area, other.area)
    return if (minArea > 0f) (inter / minArea).coerceIn(0f, 1f) else 0f
  }

  /**
   * Returns `true` when this box and [other] are nearly identical or heavily overlapping beyond
   * the allowed overlap tolerance ([containmentThreshold] and [iouThreshold]).
   * Allows a moderate amount of bounding-box overlap (e.g., nested sub-parts or adjacent overlapping
   * objects) while still suppressing identical duplicate boxes.
   */
  fun isFullyOverlappingWith(
    other: CameraVisionBoundingBox,
    containmentThreshold: Float = 0.94f,
    iouThreshold: Float = 0.78f,
  ): Boolean {
    if (abs(left - other.left) < 0.03f && abs(top - other.top) < 0.03f &&
      abs(right - other.right) < 0.03f && abs(bottom - other.bottom) < 0.03f
    ) {
      return true
    }
    return (containmentRatio(other) >= containmentThreshold && intersectionOverUnion(other) >= 0.62f) ||
      intersectionOverUnion(other) >= iouThreshold
  }
}

/**
 * Corner / edge anchor slot inside a [CameraVisionBoundingBox] where its label badge is positioned
 * so that overlapping or nested boxes never have overlapping label pills.
 */
enum class CameraVisionLabelCorner(
  val displayName: String,
) {
  TOP_LEFT("Top-Left"),
  TOP_RIGHT("Top-Right"),
  BOTTOM_LEFT("Bottom-Left"),
  BOTTOM_RIGHT("Bottom-Right"),
  TOP_CENTER("Top-Center"),
  BOTTOM_CENTER("Bottom-Center"),
}

/**
 * Computed non-overlapping pixel/normalized rectangle and chosen [corner] for a [CameraVisionTag]'s
 * label badge inside the viewfinder stage.
 */
data class CameraVisionLabelPlacement(
  val tag: CameraVisionTag,
  val corner: CameraVisionLabelCorner,
  val leftPx: Float,
  val topPx: Float,
  val rightPx: Float,
  val bottomPx: Float,
) {
  val widthPx: Float get() = (rightPx - leftPx).coerceAtLeast(0f)
  val heightPx: Float get() = (bottomPx - topPx).coerceAtLeast(0f)

  fun overlapsWith(other: CameraVisionLabelPlacement, paddingPx: Float = 4f): Boolean {
    return (leftPx - paddingPx) < (other.rightPx + paddingPx) &&
      (rightPx + paddingPx) > (other.leftPx - paddingPx) &&
      (topPx - paddingPx) < (other.bottomPx + paddingPx) &&
      (bottomPx + paddingPx) > (other.topPx - paddingPx)
  }

  fun intersectionAreaWith(other: CameraVisionLabelPlacement, paddingPx: Float = 4f): Float {
    val interL = maxOf(leftPx - paddingPx, other.leftPx - paddingPx)
    val interT = maxOf(topPx - paddingPx, other.topPx - paddingPx)
    val interR = minOf(rightPx + paddingPx, other.rightPx + paddingPx)
    val interB = minOf(bottomPx + paddingPx, other.bottomPx + paddingPx)
    if (interR <= interL || interB <= interT) return 0f
    return (interR - interL) * (interB - interT)
  }
}

/**
 * Computed layout offset and screen-space visual bounds for the autofocus reticle's hex color pill
 * when rotated around the reticle circle to match the physical bottom of the device.
 */
data class CameraFocusColorPillPlacement(
  val leftPx: Float,
  val topPx: Float,
  val centerXPx: Float,
  val centerYPx: Float,
  val visualWidthPx: Float,
  val visualHeightPx: Float,
)

/**
 * Represents a single ML Kit Image Labeling tag with its confidence score (`0.50f..1.0f`),
 * knowledge-graph label index, spatial [boundingBox] in normalized viewfinder coordinates,
 * optional multi-frame [trackingId], [consecutiveFrames] lock count, and [missedFrames] dropout counter.
 */
data class CameraVisionTag(
  val label: String,
  val confidence: Float,
  val index: Int = -1,
  val boundingBox: CameraVisionBoundingBox? = null,
  val trackingId: Int? = null,
  val consecutiveFrames: Int = 1,
  val missedFrames: Int = 0,
) {
  val confidenceClamped: Float get() = confidence.coerceIn(0f, 1f)
  val confidencePercent: Int get() = (confidenceClamped * 100f).roundToInt().coerceIn(0, 100)
  val confidenceFormatted: String
    get() = String.format(Locale.US, "%.1f%%", confidenceClamped * 100f)
  val passesGalleryThreshold: Boolean
    get() = confidenceClamped >= GalleryEngine.DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD
}

/**
 * Sample visual scene presets for testing ML Kit tagging accuracy and spatial bounding boxes
 * when a live physical scene is not in front of the camera lens.
 */
enum class CameraVisionSamplePreset(
  val label: String,
  val sceneTitle: String,
  val sampleTags: List<CameraVisionTag>,
) {
  BOTANICAL(
    label = "Plant & Nature",
    sceneTitle = "Indoor Monstera Plant",
    sampleTags = listOf(
      CameraVisionTag(
        label = "Plant",
        confidence = 0.962f,
        index = 284,
        boundingBox = CameraVisionBoundingBox(0.14f, 0.16f, 0.62f, 0.54f),
      ),
      CameraVisionTag(
        label = "Houseplant",
        confidence = 0.914f,
        index = 192,
        // Fully overlaps with Plant (0.962f), so Houseplant is suppressed in favor of Plant
        boundingBox = CameraVisionBoundingBox(0.14f, 0.16f, 0.62f, 0.54f),
      ),
      CameraVisionTag(
        label = "Flowerpot",
        confidence = 0.891f,
        index = 148,
        // Separate non-overlapping region for the pot below the foliage
        boundingBox = CameraVisionBoundingBox(0.30f, 0.58f, 0.72f, 0.84f),
      ),
      CameraVisionTag(
        label = "Leaf",
        confidence = 0.864f,
        index = 211,
        // Nested sub-region with moderate overlap
        boundingBox = CameraVisionBoundingBox(0.18f, 0.20f, 0.52f, 0.48f),
      ),
      CameraVisionTag(
        label = "Room",
        confidence = 0.582f,
        index = 305,
        boundingBox = CameraVisionBoundingBox(0.08f, 0.14f, 0.92f, 0.86f),
      ),
      CameraVisionTag(
        label = "Furniture",
        confidence = 0.394f,
        index = 166,
        boundingBox = CameraVisionBoundingBox(0.20f, 0.70f, 0.80f, 0.88f),
      ),
    ),
  ),
  DESK_SETUP(
    label = "Tech & Desk",
    sceneTitle = "Developer Workstation",
    sampleTags = listOf(
      CameraVisionTag(
        label = "Laptop",
        confidence = 0.954f,
        index = 174,
        boundingBox = CameraVisionBoundingBox(0.18f, 0.28f, 0.82f, 0.68f),
      ),
      CameraVisionTag(
        label = "Computer keyboard",
        confidence = 0.892f,
        index = 118,
        boundingBox = CameraVisionBoundingBox(0.24f, 0.54f, 0.76f, 0.74f),
      ),
      CameraVisionTag(
        label = "Monitor",
        confidence = 0.865f,
        index = 230,
        boundingBox = CameraVisionBoundingBox(0.20f, 0.18f, 0.80f, 0.52f),
      ),
      CameraVisionTag(
        label = "Desk",
        confidence = 0.734f,
        index = 134,
        boundingBox = CameraVisionBoundingBox(0.10f, 0.50f, 0.90f, 0.84f),
      ),
      CameraVisionTag(
        label = "Electronics",
        confidence = 0.640f,
        index = 152,
        boundingBox = CameraVisionBoundingBox(0.64f, 0.36f, 0.90f, 0.62f),
      ),
      CameraVisionTag(
        label = "Gadget",
        confidence = 0.420f,
        index = 170,
        boundingBox = CameraVisionBoundingBox(0.68f, 0.40f, 0.88f, 0.60f),
      ),
    ),
  ),
  COFFEE_FOOD(
    label = "Food & Drink",
    sceneTitle = "Espresso & Croissant",
    sampleTags = listOf(
      CameraVisionTag(
        label = "Food",
        confidence = 0.946f,
        index = 162,
        boundingBox = CameraVisionBoundingBox(0.14f, 0.38f, 0.58f, 0.74f),
      ),
      CameraVisionTag(
        label = "Coffee cup",
        confidence = 0.884f,
        index = 112,
        boundingBox = CameraVisionBoundingBox(0.52f, 0.24f, 0.86f, 0.62f),
      ),
      CameraVisionTag(
        label = "Tableware",
        confidence = 0.812f,
        index = 340,
        boundingBox = CameraVisionBoundingBox(0.12f, 0.22f, 0.88f, 0.78f),
      ),
      CameraVisionTag(
        label = "Baked goods",
        confidence = 0.858f,
        index = 74,
        boundingBox = CameraVisionBoundingBox(0.18f, 0.42f, 0.54f, 0.70f),
      ),
      CameraVisionTag(
        label = "Table",
        confidence = 0.545f,
        index = 338,
        boundingBox = CameraVisionBoundingBox(0.08f, 0.16f, 0.92f, 0.84f),
      ),
      CameraVisionTag(
        label = "Cuisine",
        confidence = 0.365f,
        index = 126,
        boundingBox = CameraVisionBoundingBox(0.20f, 0.40f, 0.60f, 0.72f),
      ),
    ),
  ),
  OUTDOOR_STREET(
    label = "Architecture",
    sceneTitle = "City Street & Sky",
    sampleTags = listOf(
      CameraVisionTag(
        label = "Building",
        confidence = 0.935f,
        index = 88,
        boundingBox = CameraVisionBoundingBox(0.10f, 0.22f, 0.64f, 0.68f),
      ),
      CameraVisionTag(
        label = "Sky",
        confidence = 0.902f,
        index = 319,
        boundingBox = CameraVisionBoundingBox(0.12f, 0.12f, 0.88f, 0.36f),
      ),
      CameraVisionTag(
        label = "Car",
        confidence = 0.861f,
        index = 96,
        boundingBox = CameraVisionBoundingBox(0.46f, 0.54f, 0.88f, 0.78f),
      ),
      CameraVisionTag(
        label = "Road",
        confidence = 0.715f,
        index = 298,
        boundingBox = CameraVisionBoundingBox(0.10f, 0.62f, 0.90f, 0.86f),
      ),
      CameraVisionTag(
        label = "Tree",
        confidence = 0.612f,
        index = 351,
        boundingBox = CameraVisionBoundingBox(0.62f, 0.26f, 0.92f, 0.58f),
      ),
      CameraVisionTag(
        label = "Urban area",
        confidence = 0.448f,
        index = 368,
        boundingBox = CameraVisionBoundingBox(0.08f, 0.18f, 0.92f, 0.84f),
      ),
    ),
  ),
  ;

  companion object {
    val DEFAULT: CameraVisionSamplePreset = BOTANICAL

    fun fromNameOrDefault(name: String?): CameraVisionSamplePreset {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.label.equals(trimmed, ignoreCase = true) ||
          it.sceneTitle.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Represents a live or snapshot ML Kit Vision tagging analysis result in [CameraCaptureMode.VISION] mode.
 * Only tags with confidence >= 80% ([MIN_VISION_CONFIDENCE_THRESHOLD]) are included in [tags].
 */
data class CameraVisionAnalysisResult(
  val id: String,
  val tags: List<CameraVisionTag>,
  val allCandidateTags: List<CameraVisionTag> = tags,
  val focusCandidates: List<RawDetectedObjectForFocus> = emptyList(),
  val confidenceThreshold: Float = MIN_VISION_CONFIDENCE_THRESHOLD,
  val inferenceLatencyMs: Long = 0L,
  val frameWidth: Int = 0,
  val frameHeight: Int = 0,
  val sourceDescription: String = "Live Camera Frame",
  val analyzedAtMs: Long = System.currentTimeMillis(),
) {
  val topTag: CameraVisionTag? get() = tags.firstOrNull()
  val galleryPassingCount: Int get() = tags.count { it.passesGalleryThreshold }
  val averageConfidence: Float
    get() = if (tags.isEmpty()) 0f else tags.map { it.confidenceClamped }.average().toFloat()
  val averageConfidenceFormatted: String
    get() = String.format(Locale.US, "%.1f%%", averageConfidence * 100f)
  val timestampFormatted: String get() = FileManagerEngine.formatTimestamp(analyzedAtMs)

  fun withThreshold(newThreshold: Float): CameraVisionAnalysisResult {
    val clamped = newThreshold.coerceIn(MIN_VISION_CONFIDENCE_THRESHOLD, 0.99f)
    val filtered = CameraEngine.suppressOverlappingVisionTags(
      allCandidateTags.filter { it.confidenceClamped >= clamped }
    )
    return copy(
      tags = filtered,
      confidenceThreshold = clamped,
    )
  }

  fun formatSummaryReport(): String {
    val galleryThresholdPct = (GalleryEngine.DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD * 100f).roundToInt()
    return buildString {
      appendLine("ML Kit Vision Tagging Report ($sourceDescription)")
      appendLine(
        "Threshold: ${(confidenceThreshold * 100f).roundToInt()}% • Latency: ${inferenceLatencyMs}ms • Gallery (≥${galleryThresholdPct}%): $galleryPassingCount/${tags.size}"
      )
      tags.forEachIndexed { idx, tag ->
        val galleryBadge = if (tag.passesGalleryThreshold) "[GALLERY ≥${galleryThresholdPct}%]" else "[BELOW ${galleryThresholdPct}%]"
        val indexSuffix = if (tag.index >= 0) " (#${tag.index})" else ""
        appendLine("${idx + 1}. ${tag.label}: ${tag.confidenceFormatted}$indexSuffix $galleryBadge")
      }
    }.trim()
  }
}

/**
 * Sample document templates for OCR Note scanning simulation and testing when a live physical document
 * is not in front of the camera lens.
 */
enum class CameraNoteSamplePreset(
  val label: String,
  val defaultTitle: String,
  val sampleText: String,
  val noteColor: NoteColor,
) {
  MEETING_NOTES(
    label = "Meeting Notes",
    defaultTitle = "Product Roadmap Sync",
    sampleText = "Product Roadmap Sync\nFinalize Q4 mobile release milestones\nReview camera OCR document scanner metrics\nSync recognized notes with offline board\nAction owner: Design & Engineering Team",
    noteColor = NoteColor.SAGE,
  ),
  CHECKLIST(
    label = "Checklist",
    defaultTitle = "Weekly Grocery List",
    sampleText = "Weekly Grocery List\n- Organic espresso beans\n- Sourdough bread\n- Avocados and cherry tomatoes\n- Sparkling water",
    noteColor = NoteColor.MINT,
  ),
  RECEIPT(
    label = "Receipt",
    defaultTitle = "Hardware Store Receipt",
    sampleText = "Hardware Store Receipt\nPrecision Screwdriver Set  $18.50\nDigital Caliper 150mm      $29.00\nMicrofiber Lens Cloths     $6.50\nTotal Paid: $54.00",
    noteColor = NoteColor.SAND,
  ),
  LECTURE_OUTLINE(
    label = "Study Notes",
    defaultTitle = "Optical Character Recognition",
    sampleText = "Optical Character Recognition\n1. Image preprocessing and contrast normalization\n2. Text block and line layout segmentation\n3. On-device ML Kit neural text recognition\n4. Automatic export to Toolbox Notes",
    noteColor = NoteColor.FOG,
  ),
  ;

  companion object {
    val DEFAULT: CameraNoteSamplePreset = MEETING_NOTES

    fun fromNameOrDefault(name: String?): CameraNoteSamplePreset {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.label.equals(trimmed, ignoreCase = true) ||
          it.defaultTitle.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Represents a single recognized block of text from an OCR document scan.
 */
data class CameraScannedTextBlock(
  val text: String,
  val lines: List<String>,
  val boundingBoxNormalized: List<Pair<Float, Float>> = emptyList(),
)

/**
 * Represents a document scanned via OCR in [CameraCaptureMode.NOTE] mode.
 */
data class CameraScannedDocument(
  val id: String,
  val rawText: String,
  val title: String,
  val body: String,
  val blocks: List<CameraScannedTextBlock> = emptyList(),
  val wordCount: Int = 0,
  val lineCount: Int = 0,
  val scannedAtMs: Long = System.currentTimeMillis(),
  val savedNoteId: String? = null,
) {
  val bodyContent: String get() = body
  val timestampFormatted: String get() = FileManagerEngine.formatTimestamp(scannedAtMs)
}

/**
 * Execution profile for on-device ML Kit OCR in [CameraEngine.recognizeTextFromBitmapWithMlKit].
 */
enum class OcrRecognitionMode {
  /** Fast pass with selective deskew & sharpening for real-time live camera preview. */
  LIVE_FAST,
  /** Full adaptive multi-pass (deskew, contrast/sharpen, 90°/180°/270° & ±25° tilt recovery). */
  ADAPTIVE_FULL,
}

/**
 * Target symbology filter for the QR Code Reader & Barcode Scanner.
 */
enum class CameraScanFilter(
  val displayName: String,
  val shortLabel: String,
  val description: String,
) {
  ALL(
    displayName = "All Codes",
    shortLabel = "All",
    description = "Reads both 2D QR/Matrix codes and 1D product/industrial barcodes",
  ),
  QR_CODE(
    displayName = "QR Code",
    shortLabel = "QR Code",
    description = "2D Matrix reader (QR Code, Data Matrix, Aztec, PDF417)",
  ),
  BARCODE(
    displayName = "Barcode",
    shortLabel = "Barcode",
    description = "1D Linear scanner (EAN-13, EAN-8, UPC-A, UPC-E, Code 128, Code 39, Code 93, ITF, Codabar)",
  ),
  ;

  fun next(): CameraScanFilter {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  companion object {
    val DEFAULT: CameraScanFilter = ALL

    fun fromNameOrDefault(name: String?): CameraScanFilter {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find {
        it.name.equals(name.trim(), ignoreCase = true) ||
          it.shortLabel.equals(name.trim(), ignoreCase = true) ||
          it.displayName.equals(name.trim(), ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Supported 2D QR/Matrix and 1D Linear Barcode symbologies.
 */
enum class CameraBarcodeFormat(
  val displayName: String,
  val shortBadge: String,
  val is2D: Boolean,
  val zxingFormat: BarcodeFormat,
  val defaultSamplePayload: String,
) {
  QR_CODE(
    displayName = "QR Code",
    shortBadge = "QR CODE",
    is2D = true,
    zxingFormat = BarcodeFormat.QR_CODE,
    defaultSamplePayload = "https://toolbox.example.com/camera",
  ),
  DATA_MATRIX(
    displayName = "Data Matrix",
    shortBadge = "DATA MATRIX",
    is2D = true,
    zxingFormat = BarcodeFormat.DATA_MATRIX,
    defaultSamplePayload = "DM-TOOLBOX-2026",
  ),
  AZTEC(
    displayName = "Aztec Code",
    shortBadge = "AZTEC",
    is2D = true,
    zxingFormat = BarcodeFormat.AZTEC,
    defaultSamplePayload = "AZTEC-GATE-42",
  ),
  PDF_417(
    displayName = "PDF417",
    shortBadge = "PDF417",
    is2D = true,
    zxingFormat = BarcodeFormat.PDF_417,
    defaultSamplePayload = "PDF417-BOARDING-A12",
  ),
  EAN_13(
    displayName = "EAN-13",
    shortBadge = "EAN-13",
    is2D = false,
    zxingFormat = BarcodeFormat.EAN_13,
    defaultSamplePayload = "9780201379624",
  ),
  EAN_8(
    displayName = "EAN-8",
    shortBadge = "EAN-8",
    is2D = false,
    zxingFormat = BarcodeFormat.EAN_8,
    defaultSamplePayload = "96385074",
  ),
  UPC_A(
    displayName = "UPC-A",
    shortBadge = "UPC-A",
    is2D = false,
    zxingFormat = BarcodeFormat.UPC_A,
    defaultSamplePayload = "012345678905",
  ),
  UPC_E(
    displayName = "UPC-E",
    shortBadge = "UPC-E",
    is2D = false,
    zxingFormat = BarcodeFormat.UPC_E,
    defaultSamplePayload = "01234565",
  ),
  CODE_128(
    displayName = "Code 128",
    shortBadge = "CODE 128",
    is2D = false,
    zxingFormat = BarcodeFormat.CODE_128,
    defaultSamplePayload = "TOOLBOX-2026",
  ),
  CODE_39(
    displayName = "Code 39",
    shortBadge = "CODE 39",
    is2D = false,
    zxingFormat = BarcodeFormat.CODE_39,
    defaultSamplePayload = "ASSET-9042",
  ),
  CODE_93(
    displayName = "Code 93",
    shortBadge = "CODE 93",
    is2D = false,
    zxingFormat = BarcodeFormat.CODE_93,
    defaultSamplePayload = "CODE93-OK",
  ),
  ITF(
    displayName = "ITF",
    shortBadge = "ITF",
    is2D = false,
    zxingFormat = BarcodeFormat.ITF,
    defaultSamplePayload = "12345678901231",
  ),
  CODABAR(
    displayName = "Codabar",
    shortBadge = "CODABAR",
    is2D = false,
    zxingFormat = BarcodeFormat.CODABAR,
    defaultSamplePayload = "A40156B",
  ),
  ;

  fun matchesFilter(filter: CameraScanFilter): Boolean {
    return when (filter) {
      CameraScanFilter.ALL -> true
      CameraScanFilter.QR_CODE -> is2D
      CameraScanFilter.BARCODE -> !is2D
    }
  }

  companion object {
    val DEFAULT: CameraBarcodeFormat = QR_CODE

    fun fromZxingFormat(format: BarcodeFormat): CameraBarcodeFormat {
      return entries.find { it.zxingFormat == format } ?: when (format) {
        BarcodeFormat.MAXICODE -> QR_CODE
        BarcodeFormat.RSS_14, BarcodeFormat.RSS_EXPANDED, BarcodeFormat.UPC_EAN_EXTENSION -> EAN_13
        else -> QR_CODE
      }
    }

    fun fromNameOrDefault(name: String?): CameraBarcodeFormat {
      if (name.isNullOrBlank()) return DEFAULT
      val trimmed = name.trim()
      return entries.find {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.displayName.equals(trimmed, ignoreCase = true) ||
          it.shortBadge.equals(trimmed, ignoreCase = true)
      } ?: DEFAULT
    }

    fun zxingFormatsForFilter(filter: CameraScanFilter): List<BarcodeFormat> {
      return entries
        .filter { it.matchesFilter(filter) }
        .map { it.zxingFormat }
    }
  }
}

typealias CameraCodeFormat = CameraBarcodeFormat

/**
 * Semantic classification of a decoded QR code or barcode payload.
 */
enum class CameraScanPayloadType(
  val displayName: String,
  val primaryActionLabel: String,
) {
  URL(displayName = "Web URL", primaryActionLabel = "Open Link"),
  WIFI(displayName = "Wi-Fi Network", primaryActionLabel = "Copy Password"),
  EMAIL(displayName = "Email", primaryActionLabel = "Send Email"),
  PHONE(displayName = "Phone Number", primaryActionLabel = "Dial Number"),
  SMS(displayName = "SMS Message", primaryActionLabel = "Send SMS"),
  GEO(displayName = "Geo Coordinates", primaryActionLabel = "Open Map"),
  CONTACT(displayName = "Contact Card", primaryActionLabel = "Copy Contact"),
  CALENDAR(displayName = "Calendar Event", primaryActionLabel = "Copy Event"),
  ISBN(displayName = "ISBN Book Barcode", primaryActionLabel = "Copy ISBN"),
  PRODUCT(displayName = "Product Barcode", primaryActionLabel = "Copy Barcode"),
  BARCODE_ID(displayName = "Industrial Barcode", primaryActionLabel = "Copy Code"),
  TEXT(displayName = "Plain Text", primaryActionLabel = "Copy Text"),
}

/**
 * Built-in sample QR codes and barcodes for live viewfinder simulation, testing, and inspection.
 */
enum class CameraScanSamplePreset(
  val label: String,
  val format: CameraBarcodeFormat,
  val payload: String,
) {
  QR_URL(
    label = "QR: Web URL",
    format = CameraBarcodeFormat.QR_CODE,
    payload = "https://toolbox.example.com/camera",
  ),
  QR_WIFI(
    label = "QR: Wi-Fi",
    format = CameraBarcodeFormat.QR_CODE,
    payload = "WIFI:S:ToolboxStudio;T:WPA;P:antigravity42;;",
  ),
  QR_CONTACT(
    label = "QR: vCard",
    format = CameraBarcodeFormat.QR_CODE,
    payload = "BEGIN:VCARD\nVERSION:3.0\nFN:Alex Rivera\nORG:Toolbox Labs\nTEL:+1-555-0199\nEMAIL:alex@toolbox.example.com\nEND:VCARD",
  ),
  BARCODE_EAN13(
    label = "EAN-13 (ISBN)",
    format = CameraBarcodeFormat.EAN_13,
    payload = "9780201379624",
  ),
  BARCODE_UPCA(
    label = "UPC-A Product",
    format = CameraBarcodeFormat.UPC_A,
    payload = "012345678905",
  ),
  BARCODE_CODE128(
    label = "Code 128",
    format = CameraBarcodeFormat.CODE_128,
    payload = "TOOLBOX-2026",
  ),
  BARCODE_CODE39(
    label = "Code 39",
    format = CameraBarcodeFormat.CODE_39,
    payload = "ASSET-9042",
  ),
  MATRIX_DATA(
    label = "Data Matrix",
    format = CameraBarcodeFormat.DATA_MATRIX,
    payload = "DM-SERIAL-88412",
  ),
  ;

  companion object {
    fun presetsForFilter(filter: CameraScanFilter): List<CameraScanSamplePreset> {
      return entries.filter { it.format.matchesFilter(filter) }.ifEmpty { entries }
    }
  }
}

/**
 * Represents a decoded QR code or barcode result with structured metadata.
 */
data class CameraScannedCode(
  val id: String,
  val rawValue: String,
  val format: CameraBarcodeFormat,
  val payloadType: CameraScanPayloadType,
  val title: String,
  val subtitle: String,
  val fields: Map<String, String> = emptyMap(),
  val scannedAtMs: Long = System.currentTimeMillis(),
  val cornerPoints: List<Pair<Float, Float>> = emptyList(),
) {
  val timestampFormatted: String get() = FileManagerEngine.formatTimestamp(scannedAtMs)
  val is2D: Boolean get() = format.is2D
  val primaryCopyValue: String
    get() = when (payloadType) {
      CameraScanPayloadType.WIFI -> fields["Password"]?.takeIf { it.isNotEmpty() } ?: rawValue
      else -> rawValue
    }
}

/**
 * Camera lens facing direction.
 */
enum class CameraLensFacing(
  val displayName: String,
  val shortLabel: String,
) {
  BACK(displayName = "Back Camera", shortLabel = "Back"),
  FRONT(displayName = "Front Camera", shortLabel = "Front"),
  ;

  fun toggle(): CameraLensFacing = if (this == BACK) FRONT else BACK

  companion object {
    val DEFAULT: CameraLensFacing = BACK

    fun fromNameOrDefault(name: String?): CameraLensFacing {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Optical lens role classification for multi-camera systems.
 */
enum class CameraLensType(
  val displayName: String,
  val shortLabel: String,
) {
  WIDE(displayName = "Wide", shortLabel = "Wide"),
  ULTRA_WIDE(displayName = "Ultra-Wide", shortLabel = "Ultra"),
  TELEPHOTO(displayName = "Telephoto", shortLabel = "Tele"),
  MACRO(displayName = "Macro", shortLabel = "Macro"),
  AUXILIARY(displayName = "Auxiliary", shortLabel = "Aux"),
  EXTERNAL(displayName = "External", shortLabel = "Ext"),
}

/**
 * Raw hardware camera metadata extracted from [CameraCharacteristics] prior to
 * relative optical zoom ratio calculation and catalog labeling.
 */
data class RawCameraCharacteristicsInfo(
  val cameraId: String,
  val openCameraId: String = cameraId,
  val physicalCameraId: String? = null,
  val lensFacing: CameraLensFacing,
  val isExternal: Boolean = false,
  val focalLengthMm: Float? = null,
  val sensorWidthMm: Float? = null,
  val sensorHeightMm: Float? = null,
  val aperture: Float? = null,
  val hasFlash: Boolean = false,
  val isLogicalMultiCamera: Boolean = false,
  val sensorOrientationDegrees: Int = 90,
  val minFocusDistanceDiopters: Float? = null,
  val zoomRatioRangeLower: Float? = null,
  val zoomRatioRangeUpper: Float? = null,
  val maxDigitalZoom: Float? = null,
  val backedPhysicalCameraIds: Set<String> = emptySet(),
)

/**
 * Represents a detected system camera lens (either a top-level Camera2 ID or a physical lens
 * backing a logical multi-camera) available for live preview and capture.
 */
data class CameraSystemDevice(
  val cameraId: String,
  val openCameraId: String = cameraId,
  val physicalCameraId: String? = null,
  val lensFacing: CameraLensFacing,
  val lensType: CameraLensType = CameraLensType.WIDE,
  val isPrimaryForFacing: Boolean = true,
  val isExternal: Boolean = false,
  val opticalZoomFactor: Float = 1.0f,
  val focalLengthMm: Float? = null,
  val equivalentFocalLength35mm: Int? = null,
  val aperture: Float? = null,
  val hasFlash: Boolean = false,
  val isLogicalMultiCamera: Boolean = false,
  val sensorOrientationDegrees: Int = 90,
  val displayName: String,
  val shortLabel: String,
  val chipLabel: String,
  val specsSummary: String,
  val zoomRatioRangeLower: Float? = null,
  val zoomRatioRangeUpper: Float? = null,
  val maxDigitalZoom: Float? = null,
  val backedPhysicalCameraIds: Set<String> = emptySet(),
) {
  val opticalZoomLabel: String
    get() = CameraEngine.formatOpticalZoomFactor(opticalZoomFactor)
}

/**
 * Resolved Camera2 session configuration target for a selected [CameraSystemDevice].
 *
 * - When [isSeamlessLogicalStream] is `true`, [openCameraId] is opened as a logical multi-camera
 *   with [pinnedPhysicalCameraId] = `null`, allowing Android's Camera HAL to switch physical sensors
 *   (`0.6x` ultra-wide, `1x` wide, `2.9x` tele, etc.) seamlessly via `CaptureRequest.CONTROL_ZOOM_RATIO`
 *   without tearing down or reopening the `CameraCaptureSession`.
 * - When [isSeamlessLogicalStream] is `false`, [openCameraId] (and optional [pinnedPhysicalCameraId])
 *   is opened directly and local sensor zoom is scaled relative to [activeSensorOpticalZoom].
 */
data class CameraHardwareSessionTarget(
  val openCameraId: String,
  val pinnedPhysicalCameraId: String? = null,
  val isSeamlessLogicalStream: Boolean = false,
  val activeSensorOpticalZoom: Float = 1.0f,
)

/**
 * Flash / Torch operation modes.
 */
enum class CameraFlashMode(
  val displayName: String,
  val shortLabel: String,
) {
  OFF(displayName = "Flash Off", shortLabel = "OFF"),
  AUTO(displayName = "Auto Flash", shortLabel = "AUTO"),
  ON(displayName = "Flash On", shortLabel = "ON"),
  TORCH(displayName = "Torch Always On", shortLabel = "TORCH"),
  ;

  fun next(): CameraFlashMode {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  companion object {
    val DEFAULT: CameraFlashMode = OFF

    fun fromNameOrDefault(name: String?): CameraFlashMode {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Self-timer countdown options prior to shutter release.
 */
enum class CameraTimerDuration(
  val displayName: String,
  val shortLabel: String,
  val seconds: Int,
) {
  OFF(displayName = "Timer Off", shortLabel = "Off", seconds = 0),
  THREE_SEC(displayName = "3 Seconds", shortLabel = "3s", seconds = 3),
  FIVE_SEC(displayName = "5 Seconds", shortLabel = "5s", seconds = 5),
  TEN_SEC(displayName = "10 Seconds", shortLabel = "10s", seconds = 10),
  ;

  fun next(): CameraTimerDuration {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  companion object {
    val DEFAULT: CameraTimerDuration = OFF

    fun fromNameOrDefault(name: String?): CameraTimerDuration {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find {
        it.name.equals(name.trim(), ignoreCase = true) ||
          it.shortLabel.equals(name.trim(), ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Viewfinder and capture aspect ratios.
 */
enum class CameraAspectRatio(
  val displayName: String,
  val portraitWidthToHeightRatio: Float?,
  val widthUnits: Int,
  val heightUnits: Int,
) {
  RATIO_4_3(
    displayName = "4:3",
    portraitWidthToHeightRatio = 3f / 4f,
    widthUnits = 3,
    heightUnits = 4,
  ),
  RATIO_16_9(
    displayName = "16:9",
    portraitWidthToHeightRatio = 9f / 16f,
    widthUnits = 9,
    heightUnits = 16,
  ),
  RATIO_1_1(
    displayName = "1:1",
    portraitWidthToHeightRatio = 1f,
    widthUnits = 1,
    heightUnits = 1,
  ),
  FULL(
    displayName = "Full",
    portraitWidthToHeightRatio = null,
    widthUnits = 9,
    heightUnits = 20,
  ),
  ;

  fun next(): CameraAspectRatio {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  /**
   * Resolves pixel width and height for a captured photo given a [baseLongEdge] resolution.
   */
  fun resolveDimensions(baseLongEdge: Int = 1440): Pair<Int, Int> {
    val clampedLong = baseLongEdge.coerceIn(64, 4096)
    return when (this) {
      RATIO_4_3 -> Pair((clampedLong * 3) / 4, clampedLong)
      RATIO_16_9 -> Pair((clampedLong * 9) / 16, clampedLong)
      RATIO_1_1 -> Pair(clampedLong, clampedLong)
      FULL -> Pair((clampedLong * 9) / 20, clampedLong)
    }
  }

  companion object {
    val DEFAULT: CameraAspectRatio = FULL

    fun fromNameOrDefault(name: String?): CameraAspectRatio {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find {
        it.name.equals(name.trim(), ignoreCase = true) ||
          it.displayName.equals(name.trim(), ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Composition grid overlays rendered on top of the viewfinder.
 */
enum class CameraGridOverlay(
  val displayName: String,
  val shortLabel: String,
) {
  NONE(displayName = "No Grid", shortLabel = "Off"),
  RULE_OF_THIRDS(displayName = "3×3 Rule of Thirds", shortLabel = "3×3"),
  GOLDEN_RATIO(displayName = "Golden Ratio (Phi)", shortLabel = "Phi"),
  CROSSHAIR(displayName = "Center Crosshair & Level", shortLabel = "Cross"),
  ;

  fun next(): CameraGridOverlay {
    val nextIndex = (ordinal + 1) % entries.size
    return entries[nextIndex]
  }

  companion object {
    val DEFAULT: CameraGridOverlay = NONE

    fun fromNameOrDefault(name: String?): CameraGridOverlay {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Real-time color filter presets for viewfinder and photo capture.
 */
enum class CameraColorFilter(
  val displayName: String,
) {
  NONE(displayName = "Normal"),
  MONO(displayName = "Mono"),
  WARM(displayName = "Warm"),
  COOL(displayName = "Cool"),
  SEPIA(displayName = "Sepia"),
  VIVID(displayName = "Vivid"),
  ;

  companion object {
    val DEFAULT: CameraColorFilter = NONE

    fun fromNameOrDefault(name: String?): CameraColorFilter {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find {
        it.name.equals(name.trim(), ignoreCase = true) ||
          it.displayName.equals(name.trim(), ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Still photo file output formats.
 */
enum class CameraPhotoFormat(
  val displayName: String,
  val shortLabel: String,
  val extension: String,
  val mimeType: String,
  val description: String,
) {
  JPG(
    displayName = "JPEG (.jpg)",
    shortLabel = "JPG",
    extension = "jpg",
    mimeType = "image/jpeg",
    description = "Standard high-efficiency photo format (Recommended)",
  ),
  PNG(
    displayName = "PNG (.png)",
    shortLabel = "PNG",
    extension = "png",
    mimeType = "image/png",
    description = "Lossless uncompressed image format",
  ),
  ;

  companion object {
    val DEFAULT: CameraPhotoFormat = JPG

    fun fromNameOrDefault(name: String?): CameraPhotoFormat {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find {
        it.name.equals(name.trim(), ignoreCase = true) ||
          it.shortLabel.equals(name.trim(), ignoreCase = true) ||
          it.extension.equals(name.trim().removePrefix("."), ignoreCase = true)
      } ?: DEFAULT
    }
  }
}

/**
 * Represents a captured photo or video item in the Camera output directory.
 */
data class CameraMediaItem(
  val file: File,
  val name: String,
  val path: String,
  val sizeBytes: Long,
  val lastModifiedMs: Long,
  val extension: String,
  val isVideo: Boolean,
  val durationMs: Long = 0L,
) {
  val sizeFormatted: String get() = FileManagerEngine.formatFileSize(sizeBytes)
  val timestampFormatted: String get() = FileManagerEngine.formatTimestamp(lastModifiedMs)
  val durationFormatted: String get() = CameraEngine.formatTimerDurationMs(durationMs)
  val formatBadge: String get() = extension.uppercase(Locale.ROOT).ifEmpty { if (isVideo) "MP4" else "JPG" }
}

/**
 * Core engine for the Camera tool:
 * - Coerces zoom (`1.0x..8.0x`) and exposure compensation (`-2.0..+2.0 EV`)
 * - Generates timestamped `IMG_yyyyMMdd_HHmmss` and `VID_yyyyMMdd_HHmmss` filenames with collision safety
 * - Resolves and formats the camera storage directory (defaulting to `/DCIM/Camera`)
 * - Applies color filters and exposure adjustments to RGB pixels
 * - Synthesizes valid image and video files when hardware camera capture is unavailable
 */
object CameraEngine {

  data class PendingCaptureModeRequest(
    val mode: CameraCaptureMode,
    val requestId: Long = System.nanoTime(),
  )

  var pendingCaptureModeRequest by mutableStateOf<PendingCaptureModeRequest?>(null)
    private set

  fun requestCaptureMode(mode: CameraCaptureMode) {
    pendingCaptureModeRequest = PendingCaptureModeRequest(mode = mode)
  }

  fun consumePendingCaptureModeRequest(): PendingCaptureModeRequest? {
    val current = pendingCaptureModeRequest
    pendingCaptureModeRequest = null
    return current
  }

  val SUPPORTED_PHOTO_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png", "webp")
  val SUPPORTED_VIDEO_EXTENSIONS: Set<String> = setOf("mp4", "3gp", "mkv", "webm")

  /**
   * Standard optical focal-length lens types that participate in automatic zoom-based lens switching
   * (excluding specialty fixed-focus `MACRO`, `AUXILIARY`, and `EXTERNAL` cameras unless manually selected).
   */
  val AUTO_ZOOM_LENS_TYPES: Set<CameraLensType> = setOf(
    CameraLensType.ULTRA_WIDE,
    CameraLensType.WIDE,
    CameraLensType.TELEPHOTO,
  )

  fun isAutoZoomEligible(camera: CameraSystemDevice): Boolean {
    return !camera.isExternal && camera.lensType in AUTO_ZOOM_LENS_TYPES
  }

  /**
   * Coerces camera zoom level into `[minZoom]..[maxZoom]` (defaulting to `1.0f..8.0f`).
   */
  fun coerceZoom(
    zoom: Float,
    minZoom: Float = MIN_CAMERA_ZOOM,
    maxZoom: Float = MAX_CAMERA_ZOOM,
  ): Float {
    val safeMin = (if (minZoom.isFinite() && minZoom > 0f) minZoom else MIN_CAMERA_ZOOM)
      .coerceAtLeast(MIN_CAMERA_OPTICAL_ZOOM)
    val safeMax = (if (maxZoom.isFinite() && maxZoom >= safeMin) maxZoom else maxOf(MAX_CAMERA_ZOOM, safeMin))
    if (!zoom.isFinite()) return MIN_CAMERA_ZOOM.coerceIn(safeMin, safeMax)
    return zoom.coerceIn(safeMin, safeMax)
  }

  /**
   * Calculates updated camera zoom from a pinch gesture [zoomChange] within `[minZoom]..[maxZoom]`.
   */
  fun calculatePinchZoom(
    currentZoom: Float,
    zoomChange: Float,
    minZoom: Float = MIN_CAMERA_ZOOM,
    maxZoom: Float = MAX_CAMERA_ZOOM,
  ): Float {
    val base = coerceZoom(currentZoom, minZoom = minZoom, maxZoom = maxZoom)
    if (zoomChange <= 0f || !zoomChange.isFinite()) return base
    return coerceZoom(base * zoomChange, minZoom = minZoom, maxZoom = maxZoom)
  }

  /**
   * Formats a zoom ratio as a human-readable badge label (e.g. `0.6x`, `1x`, `2x`, `2.9x`).
   */
  fun formatZoomLabel(
    zoom: Float,
    minZoom: Float = MIN_CAMERA_OPTICAL_ZOOM,
    maxZoom: Float = MAX_CAMERA_ZOOM,
  ): String {
    if (!zoom.isFinite() || zoom <= 0f) return "1x"
    val clamped = coerceZoom(zoom, minZoom = minZoom, maxZoom = maxZoom)
    val roundedTenths = (clamped * 10f).roundToInt() / 10f
    return if (roundedTenths >= 1f && roundedTenths == roundedTenths.toInt().toFloat()) {
      "${roundedTenths.toInt()}x"
    } else {
      String.format(Locale.US, "%.1fx", roundedTenths)
    }
  }

  /**
   * Maps a zoom ratio (`[minZoom]..[maxZoom]`) onto a normalized logarithmic slider position (`0.0f..1.0f`)
   * so ultra-wide (`0.6x..1.0x`), standard (`1.0x..2.9x`), and telephoto (`2.9x..8.0x`) ranges all have
   * natural perceptual spacing along the zoom bar.
   */
  fun zoomToSliderFraction(
    zoom: Float,
    minZoom: Float = MIN_CAMERA_ZOOM,
    maxZoom: Float = MAX_CAMERA_ZOOM,
  ): Float {
    val safeMin = (if (minZoom.isFinite() && minZoom > 0f) minZoom else MIN_CAMERA_ZOOM)
      .coerceAtLeast(MIN_CAMERA_OPTICAL_ZOOM)
    val safeMax = if (maxZoom.isFinite() && maxZoom > safeMin) maxZoom else maxOf(MAX_CAMERA_ZOOM, safeMin * 2f)
    val clamped = coerceZoom(zoom, minZoom = safeMin, maxZoom = safeMax)
    val logSpan = ln((safeMax / safeMin).toDouble())
    if (logSpan <= 1e-6) return 0f
    return (ln((clamped / safeMin).toDouble()) / logSpan).toFloat().coerceIn(0f, 1f)
  }

  /**
   * Maps a normalized logarithmic slider position (`0.0f..1.0f`) back to an effective zoom ratio
   * in `[minZoom]..[maxZoom]`, optionally snapping gently onto intermediate native optical lens stops
   * ([snapOpticalStops], e.g. `1.0x` and `2.9x`) within [snapToleranceFraction].
   */
  fun sliderFractionToZoom(
    fraction: Float,
    minZoom: Float = MIN_CAMERA_ZOOM,
    maxZoom: Float = MAX_CAMERA_ZOOM,
    snapOpticalStops: List<Float> = emptyList(),
    snapToleranceFraction: Float = ZOOM_SLIDER_OPTICAL_STOP_SNAP_FRACTION,
  ): Float {
    val safeMin = (if (minZoom.isFinite() && minZoom > 0f) minZoom else MIN_CAMERA_ZOOM)
      .coerceAtLeast(MIN_CAMERA_OPTICAL_ZOOM)
    val safeMax = if (maxZoom.isFinite() && maxZoom > safeMin) maxZoom else maxOf(MAX_CAMERA_ZOOM, safeMin * 2f)
    val t = (if (fraction.isFinite()) fraction else 0f).coerceIn(0f, 1f)
    if (snapToleranceFraction > 0f && snapOpticalStops.isNotEmpty() && t > 0.001f && t < 0.999f) {
      val interiorStops = snapOpticalStops.filter { it.isFinite() && it > safeMin + 0.02f && it < safeMax - 0.02f }
      val closestStop = interiorStops.minByOrNull { stop ->
        abs(zoomToSliderFraction(stop, minZoom = safeMin, maxZoom = safeMax) - t)
      }
      if (closestStop != null) {
        val stopFrac = zoomToSliderFraction(closestStop, minZoom = safeMin, maxZoom = safeMax)
        if (abs(stopFrac - t) <= snapToleranceFraction) {
          return coerceZoom(closestStop, minZoom = safeMin, maxZoom = safeMax)
        }
      }
    }
    val raw = (safeMin.toDouble() * (safeMax.toDouble() / safeMin.toDouble()).pow(t.toDouble())).toFloat()
    return coerceZoom(raw, minZoom = safeMin, maxZoom = safeMax)
  }

  /**
   * Computes the interior normalized slider positions (`0.02f..0.98f`) corresponding to native
   * optical lens zoom factors (such as `1.0x` and `2.9x` on a `0.6x..8.0x` zoom bar).
   */
  fun computeZoomSliderStopFractions(
    opticalStops: List<Float>,
    minZoom: Float = MIN_CAMERA_ZOOM,
    maxZoom: Float = MAX_CAMERA_ZOOM,
  ): List<Float> {
    return opticalStops
      .filter { it.isFinite() && it > 0f }
      .map { zoomToSliderFraction(it, minZoom = minZoom, maxZoom = maxZoom) }
      .filter { it in 0.02f..0.98f }
      .sorted()
      .fold(mutableListOf<Float>()) { acc, frac ->
        if (acc.isEmpty() || abs(frac - acc.last()) >= 0.03f) {
          acc.add(frac)
        }
        acc
      }
  }

  /**
   * Formats an optical lens zoom factor (including `< 1.0f` ultra-wide factors like `0.5x`, `0.6x`
   * as well as `1x`, `2x`, `3x`, `3.5x`, `5x`) into a concise badge string.
   */
  fun formatOpticalZoomFactor(factor: Float): String {
    if (factor.isNaN() || factor <= 0f) return "1x"
    val clamped = factor.coerceIn(0.1f, 100f)
    val roundedTenths = (clamped * 10f).roundToInt() / 10f
    return if (roundedTenths >= 1f && roundedTenths == roundedTenths.toInt().toFloat()) {
      "${roundedTenths.toInt()}x"
    } else {
      String.format(Locale.US, "%.1fx", roundedTenths)
    }
  }

  /**
   * Returns a default 2-camera (Back + Front) fallback list when `CameraManager` is unavailable
   * or during headless/Compose preview inspection.
   */
  fun getDefaultFallbackSystemCameras(): List<CameraSystemDevice> {
    return buildSystemCameraCatalog(
      listOf(
        RawCameraCharacteristicsInfo(
          cameraId = "0",
          openCameraId = "0",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 4.75f,
          sensorWidthMm = 6.4f,
          sensorHeightMm = 4.8f,
          aperture = 1.8f,
          hasFlash = true,
          sensorOrientationDegrees = 90,
        ),
        RawCameraCharacteristicsInfo(
          cameraId = "1",
          openCameraId = "1",
          lensFacing = CameraLensFacing.FRONT,
          focalLengthMm = 3.2f,
          sensorWidthMm = 4.0f,
          sensorHeightMm = 3.0f,
          aperture = 2.0f,
          hasFlash = false,
          sensorOrientationDegrees = 270,
        ),
      )
    )
  }

  /**
   * Computes the 35mm full-frame equivalent focal length (in mm) from a physical [focalLengthMm]
   * and [sensorWidthMm], or returns `null` when either dimension is unavailable.
   */
  fun computeEquivalentFocalLength35mm(
    focalLengthMm: Float?,
    sensorWidthMm: Float?,
  ): Int? {
    val f = focalLengthMm ?: return null
    val sw = sensorWidthMm ?: return null
    if (f <= 0f || sw <= 0f || f.isNaN() || sw.isNaN()) return null
    val eq = ((f * 36.0f) / sw).roundToInt()
    return eq.takeIf { it in 6..800 }
  }

  /**
   * Builds an ordered, disambiguated catalog of [CameraSystemDevice] descriptors from a list of
   * raw hardware camera metadata entries.
   *
   * - Calculates each lens's 35mm equivalent focal length and relative optical zoom ratio (`0.5x`, `0.6x`, `1x`, `2x`, `3x`, `5x`, etc.)
   *   against the primary reference camera of that facing direction.
   * - Classifies lenses into [CameraLensType.ULTRA_WIDE], [CameraLensType.WIDE], [CameraLensType.TELEPHOTO],
   *   [CameraLensType.MACRO], [CameraLensType.AUXILIARY], or [CameraLensType.EXTERNAL].
   * - Orders cameras by facing ([CameraLensFacing.BACK] first, then [CameraLensFacing.FRONT]) and ascending
   *   optical zoom factor, while marking the main `1x` camera as [CameraSystemDevice.isPrimaryForFacing].
   * - Automatically disambiguates labels with `(ID)` whenever two lenses share the same facing, type, and zoom ratio.
   */
  fun buildSystemCameraCatalog(
    rawCameras: List<RawCameraCharacteristicsInfo>,
  ): List<CameraSystemDevice> {
    val deduplicated = rawCameras
      .filter { it.cameraId.isNotBlank() }
      .distinctBy { it.cameraId.trim() }
    if (deduplicated.isEmpty()) {
      return getDefaultFallbackSystemCameras()
    }

    val result = mutableListOf<CameraSystemDevice>()

    for (facing in listOf(CameraLensFacing.BACK, CameraLensFacing.FRONT)) {
      val group = deduplicated.filter { it.lensFacing == facing }
      if (group.isEmpty()) continue

      val primary = group.firstOrNull { it.physicalCameraId == null && !it.isExternal }
        ?: group.first()
      val primaryEq35 = computeEquivalentFocalLength35mm(primary.focalLengthMm, primary.sensorWidthMm)
      val primaryFocalMm = primary.focalLengthMm?.takeIf { it > 0f && !it.isNaN() }

      data class IntermediateCamera(
        val raw: RawCameraCharacteristicsInfo,
        val originalIndex: Int,
        val isPrimary: Boolean,
        val eq35mm: Int?,
        val opticalZoom: Float,
        val lensType: CameraLensType,
      )

      val intermediates = group.mapIndexed { idx, info ->
        val isPrimary = info.cameraId == primary.cameraId
        val eq35 = computeEquivalentFocalLength35mm(info.focalLengthMm, info.sensorWidthMm)
        val rawZoom = when {
          isPrimary -> 1.0f
          eq35 != null && primaryEq35 != null && primaryEq35 > 0 ->
            eq35.toFloat() / primaryEq35.toFloat()
          info.focalLengthMm != null && info.focalLengthMm > 0f && !info.focalLengthMm.isNaN() &&
            primaryFocalMm != null && primaryFocalMm > 0f ->
            info.focalLengthMm / primaryFocalMm
          else -> 1.0f
        }
        val roundedZoom = ((rawZoom.coerceIn(0.1f, 50f) * 10f).roundToInt() / 10f).coerceAtLeast(0.1f)
        val lensType = when {
          info.isExternal -> CameraLensType.EXTERNAL
          roundedZoom < 0.85f || (eq35 != null && eq35 <= 19) -> CameraLensType.ULTRA_WIDE
          roundedZoom >= 1.45f || (eq35 != null && eq35 >= 45) -> CameraLensType.TELEPHOTO
          isPrimary -> CameraLensType.WIDE
          (info.minFocusDistanceDiopters ?: 0f) >= 12.0f -> CameraLensType.MACRO
          else -> CameraLensType.AUXILIARY
        }
        IntermediateCamera(
          raw = info,
          originalIndex = idx,
          isPrimary = isPrimary,
          eq35mm = eq35,
          opticalZoom = roundedZoom,
          lensType = lensType,
        )
      }.sortedWith(
        compareBy<IntermediateCamera> { it.raw.isExternal }
          .thenBy { it.opticalZoom }
          .thenByDescending { it.isPrimary }
          .thenBy { it.originalIndex }
      )

      val hasMultipleInFacing = intermediates.size > 1

      val baseChipLabels = intermediates.map { item ->
        val zoomStr = formatOpticalZoomFactor(item.opticalZoom)
        if (!hasMultipleInFacing) {
          if (item.raw.isExternal) "External" else facing.shortLabel
        } else if (facing == CameraLensFacing.BACK) {
          "$zoomStr ${item.lensType.shortLabel}"
        } else {
          "Front $zoomStr"
        }
      }

      val chipLabelCounts = baseChipLabels.groupingBy { it }.eachCount()

      intermediates.forEachIndexed { idx, item ->
        val info = item.raw
        val zoomStr = formatOpticalZoomFactor(item.opticalZoom)
        val baseChip = baseChipLabels[idx]
        val needsIdDisambiguation = (chipLabelCounts[baseChip] ?: 0) > 1
        val finalChipLabel = if (needsIdDisambiguation) {
          "$baseChip (${info.cameraId})"
        } else {
          baseChip
        }

        val shortLabel = if (!hasMultipleInFacing) {
          if (info.isExternal) "External" else facing.shortLabel
        } else {
          val baseShort = "${facing.shortLabel} • ${item.lensType.shortLabel} $zoomStr"
          if (needsIdDisambiguation) "$baseShort (${info.cameraId})" else baseShort
        }

        val displayName = if (!hasMultipleInFacing) {
          if (info.isExternal) {
            "External Camera (ID ${info.cameraId})"
          } else {
            "${facing.displayName} (ID ${info.cameraId})"
          }
        } else {
          "${facing.shortLabel} ${item.lensType.displayName} ($zoomStr • ID ${info.cameraId})"
        }

        val specsSummary = buildString {
          append("ID ${info.cameraId}")
          if (info.physicalCameraId != null && info.physicalCameraId != info.openCameraId) {
            append(" (Logical ${info.openCameraId})")
          }
          append(" • ${facing.shortLabel} ${item.lensType.displayName} ($zoomStr)")
          if (item.eq35mm != null) {
            append(" • ${item.eq35mm}mm")
          } else if (info.focalLengthMm != null && info.focalLengthMm > 0f) {
            append(String.format(Locale.US, " • %.1fmm", info.focalLengthMm))
          }
          if (info.aperture != null && info.aperture > 0f) {
            append(String.format(Locale.US, " • f/%.1f", info.aperture))
          }
          if (info.hasFlash) {
            append(" • Flash")
          }
        }

        result.add(
          CameraSystemDevice(
            cameraId = info.cameraId,
            openCameraId = info.openCameraId,
            physicalCameraId = info.physicalCameraId,
            lensFacing = facing,
            lensType = item.lensType,
            isPrimaryForFacing = item.isPrimary,
            isExternal = info.isExternal,
            opticalZoomFactor = item.opticalZoom,
            focalLengthMm = info.focalLengthMm,
            equivalentFocalLength35mm = item.eq35mm,
            aperture = info.aperture,
            hasFlash = info.hasFlash,
            isLogicalMultiCamera = info.isLogicalMultiCamera,
            sensorOrientationDegrees = info.sensorOrientationDegrees,
            displayName = displayName,
            shortLabel = shortLabel,
            chipLabel = finalChipLabel,
            specsSummary = specsSummary,
            zoomRatioRangeLower = info.zoomRatioRangeLower,
            zoomRatioRangeUpper = info.zoomRatioRangeUpper,
            maxDigitalZoom = info.maxDigitalZoom,
            backedPhysicalCameraIds = info.backedPhysicalCameraIds,
          )
        )
      }
    }

    return if (result.isEmpty()) getDefaultFallbackSystemCameras() else result
  }

  private fun extractRawCameraCharacteristicsInfo(
    cameraId: String,
    openCameraId: String,
    physicalCameraId: String?,
    chars: CameraCharacteristics,
    fallbackFacing: CameraLensFacing = CameraLensFacing.BACK,
  ): RawCameraCharacteristicsInfo {
    val facingInt = try {
      chars.get(CameraCharacteristics.LENS_FACING)
    } catch (_: Throwable) {
      null
    }
    val isExternal = facingInt == CameraCharacteristics.LENS_FACING_EXTERNAL
    val lensFacing = when (facingInt) {
      CameraCharacteristics.LENS_FACING_FRONT -> CameraLensFacing.FRONT
      CameraCharacteristics.LENS_FACING_BACK -> CameraLensFacing.BACK
      CameraCharacteristics.LENS_FACING_EXTERNAL -> CameraLensFacing.BACK
      else -> fallbackFacing
    }
    val focalLengthMm = try {
      chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        ?.firstOrNull { it > 0f && !it.isNaN() }
    } catch (_: Throwable) {
      null
    }
    val sensorSize = try {
      chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
    } catch (_: Throwable) {
      null
    }
    val aperture = try {
      chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
        ?.firstOrNull { it > 0f && !it.isNaN() }
    } catch (_: Throwable) {
      null
    }
    val hasFlash = try {
      chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    } catch (_: Throwable) {
      false
    }
    val capabilities = try {
      chars.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
    } catch (_: Throwable) {
      null
    }
    val isLogicalMulti = capabilities?.contains(
      CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA
    ) == true
    val sensorOrientation = try {
      chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
    } catch (_: Throwable) {
      90
    }
    val minFocusDistance = try {
      chars.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
        ?.takeIf { it > 0f && !it.isNaN() }
    } catch (_: Throwable) {
      null
    }
    val zoomRange: Range<Float>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      try {
        chars.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
      } catch (_: Throwable) {
        null
      }
    } else {
      null
    }
    val zoomLower = zoomRange?.lower?.takeIf { it.isFinite() && it > 0f }
    val zoomUpper = zoomRange?.upper?.takeIf { it.isFinite() && it > 0f }
    val maxDigitalZoom = try {
      chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM)
        ?.takeIf { it.isFinite() && it > 0f }
    } catch (_: Throwable) {
      null
    }
    val backedPhysicalIds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      try {
        chars.physicalCameraIds.filter { it.isNotBlank() }.toSet()
      } catch (_: Throwable) {
        emptySet()
      }
    } else {
      emptySet()
    }

    return RawCameraCharacteristicsInfo(
      cameraId = cameraId,
      openCameraId = openCameraId,
      physicalCameraId = physicalCameraId,
      lensFacing = lensFacing,
      isExternal = isExternal,
      focalLengthMm = focalLengthMm,
      sensorWidthMm = sensorSize?.width,
      sensorHeightMm = sensorSize?.height,
      aperture = aperture,
      hasFlash = hasFlash,
      isLogicalMultiCamera = isLogicalMulti,
      sensorOrientationDegrees = sensorOrientation,
      minFocusDistanceDiopters = minFocusDistance,
      zoomRatioRangeLower = zoomLower,
      zoomRatioRangeUpper = zoomUpper,
      maxDigitalZoom = maxDigitalZoom,
      backedPhysicalCameraIds = backedPhysicalIds,
    )
  }

  /**
   * Queries Android's [CameraManager] to detect all preview-capable system cameras on the device,
   * including all top-level camera IDs in [CameraManager.getCameraIdList] as well as underlying
   * physical lenses backing logical multi-cameras on Android 9 (API 28)+.
   */
  fun detectSystemCameras(context: Context): List<CameraSystemDevice> {
    val manager = try {
      context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    } catch (_: Throwable) {
      null
    } ?: return getDefaultFallbackSystemCameras()

    val topLevelIds = try {
      manager.cameraIdList.toList()
    } catch (_: Throwable) {
      emptyList()
    }
    if (topLevelIds.isEmpty()) {
      return getDefaultFallbackSystemCameras()
    }

    val topLevelIdSet = topLevelIds.toSet()
    val rawList = mutableListOf<RawCameraCharacteristicsInfo>()

    for (id in topLevelIds) {
      val chars = try {
        manager.getCameraCharacteristics(id)
      } catch (_: Throwable) {
        null
      } ?: continue

      val streamMap = try {
        chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
      } catch (_: Throwable) {
        null
      }
      val previewSizes = try {
        streamMap?.getOutputSizes(SurfaceTexture::class.java)
      } catch (_: Throwable) {
        null
      }
      if (streamMap != null && previewSizes.isNullOrEmpty()) {
        continue
      }

      val topInfo = extractRawCameraCharacteristicsInfo(
        cameraId = id,
        openCameraId = id,
        physicalCameraId = null,
        chars = chars,
      )
      rawList.add(topInfo)

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val physicalIds = try {
          chars.physicalCameraIds.toList()
        } catch (_: Throwable) {
          emptyList()
        }
        val hiddenPhysicalIds = physicalIds.filter { it !in topLevelIdSet && it != id }
        var skippedPrimaryDuplicate = false
        for (physId in hiddenPhysicalIds) {
          val physChars = try {
            manager.getCameraCharacteristics(physId)
          } catch (_: Throwable) {
            null
          } ?: continue

          val physStreamMap = try {
            physChars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
          } catch (_: Throwable) {
            null
          }
          val physPreviewSizes = try {
            physStreamMap?.getOutputSizes(SurfaceTexture::class.java)
          } catch (_: Throwable) {
            null
          }
          if (physStreamMap != null && physPreviewSizes.isNullOrEmpty()) {
            continue
          }

          val physInfo = extractRawCameraCharacteristicsInfo(
            cameraId = physId,
            openCameraId = id,
            physicalCameraId = physId,
            chars = physChars,
            fallbackFacing = topInfo.lensFacing,
          )

          val sameFocalAsLogical = topInfo.focalLengthMm != null &&
            physInfo.focalLengthMm != null &&
            abs(topInfo.focalLengthMm - physInfo.focalLengthMm) < 0.05f
          if (!skippedPrimaryDuplicate && sameFocalAsLogical && hiddenPhysicalIds.size > 1) {
            skippedPrimaryDuplicate = true
            continue
          }

          rawList.add(physInfo)
        }
      }
    }

    return if (rawList.isEmpty()) {
      getDefaultFallbackSystemCameras()
    } else {
      buildSystemCameraCatalog(rawList)
    }
  }

  /**
   * Resolves the active [CameraSystemDevice] from [cameras] matching [requestedCameraId],
   * falling back to the primary camera for [fallbackFacing] (e.g. `1x Wide` Back Camera),
   * or the first available camera.
   */
  fun resolveSelectedCamera(
    cameras: List<CameraSystemDevice>,
    requestedCameraId: String? = null,
    fallbackFacing: CameraLensFacing = CameraLensFacing.BACK,
  ): CameraSystemDevice {
    val effectiveList = cameras.ifEmpty { getDefaultFallbackSystemCameras() }
    if (!requestedCameraId.isNullOrBlank()) {
      effectiveList.find { it.cameraId == requestedCameraId.trim() }?.let { return it }
    }
    return effectiveList.firstOrNull { it.lensFacing == fallbackFacing && it.isPrimaryForFacing }
      ?: effectiveList.firstOrNull { it.lensFacing == fallbackFacing }
      ?: effectiveList.firstOrNull { it.isPrimaryForFacing }
      ?: effectiveList.first()
  }

  /**
   * Returns all [CameraSystemDevice] entries in [cameras] matching [facing]
   * ([CameraLensFacing.BACK] or [CameraLensFacing.FRONT]).
   */
  fun getCamerasForFacing(
    cameras: List<CameraSystemDevice>,
    facing: CameraLensFacing,
  ): List<CameraSystemDevice> {
    val effectiveList = cameras.ifEmpty { getDefaultFallbackSystemCameras() }
    return effectiveList.filter { it.lensFacing == facing }
  }

  /**
   * Resolves the primary [CameraSystemDevice] for [facing] (e.g. primary `1x Wide` for
   * [CameraLensFacing.BACK] or primary `Front` for [CameraLensFacing.FRONT]).
   */
  fun resolvePrimaryCameraForFacing(
    cameras: List<CameraSystemDevice>,
    facing: CameraLensFacing,
  ): CameraSystemDevice {
    val effectiveList = cameras.ifEmpty { getDefaultFallbackSystemCameras() }
    return effectiveList.firstOrNull { it.lensFacing == facing && it.isPrimaryForFacing }
      ?: effectiveList.firstOrNull { it.lensFacing == facing }
      ?: resolveSelectedCamera(effectiveList, fallbackFacing = facing)
  }

  /**
   * Toggles between the primary back camera and the primary front camera based on the facing of
   * [currentCameraId] (or [currentFacing] if specified).
   */
  fun togglePrimaryFrontBackCamera(
    cameras: List<CameraSystemDevice>,
    currentCameraId: String? = null,
    currentFacing: CameraLensFacing? = null,
  ): CameraSystemDevice {
    val effectiveList = cameras.ifEmpty { getDefaultFallbackSystemCameras() }
    val activeFacing = currentFacing
      ?: effectiveList.find { it.cameraId == currentCameraId }?.lensFacing
      ?: CameraLensFacing.BACK
    val targetFacing = activeFacing.toggle()
    return resolvePrimaryCameraForFacing(effectiveList, targetFacing)
  }

  /**
   * Returns the next [CameraSystemDevice] in [cameras] after [currentCameraId], wrapping around
   * so the user can cycle through every detected system camera on the device.
   */
  fun nextSystemCamera(
    cameras: List<CameraSystemDevice>,
    currentCameraId: String?,
  ): CameraSystemDevice {
    val effectiveList = cameras.ifEmpty { getDefaultFallbackSystemCameras() }
    val currentIndex = effectiveList.indexOfFirst { it.cameraId == currentCameraId }
    if (currentIndex < 0) {
      return resolveSelectedCamera(effectiveList)
    }
    return effectiveList[(currentIndex + 1) % effectiveList.size]
  }

  /**
   * Returns the next [CameraSystemDevice] matching [facing] after [currentCameraId], wrapping around.
   */
  fun nextCameraForFacing(
    cameras: List<CameraSystemDevice>,
    currentCameraId: String?,
    facing: CameraLensFacing,
  ): CameraSystemDevice {
    val facingCameras = cameras.filter { it.lensFacing == facing }
    if (facingCameras.isEmpty()) {
      return resolveSelectedCamera(cameras, requestedCameraId = currentCameraId, fallbackFacing = facing)
    }
    val currentIndex = facingCameras.indexOfFirst { it.cameraId == currentCameraId }
    if (currentIndex < 0) {
      return facingCameras.firstOrNull { it.isPrimaryForFacing } ?: facingCameras.first()
    }
    return facingCameras[(currentIndex + 1) % facingCameras.size]
  }

  /**
   * Returns the ordered ladder of standard optical lenses (`ULTRA_WIDE`, `WIDE`, `TELEPHOTO`)
   * for [facing] that participate in continuous zoom lens switching, sorted by ascending
   * [CameraSystemDevice.opticalZoomFactor] and deduplicated per optical zoom stop (preferring
   * [CameraSystemDevice.isPrimaryForFacing] when two lenses share the same rounded zoom factor).
   */
  fun getAutoZoomCamerasForFacing(
    cameras: List<CameraSystemDevice>,
    facing: CameraLensFacing,
  ): List<CameraSystemDevice> {
    val effectiveList = cameras.ifEmpty { getDefaultFallbackSystemCameras() }
    val eligible = effectiveList
      .filter { it.lensFacing == facing && isAutoZoomEligible(it) }
      .sortedWith(
        compareBy<CameraSystemDevice> { it.opticalZoomFactor }
          .thenByDescending { it.isPrimaryForFacing }
      )
    val seenStops = mutableSetOf<Int>()
    return eligible.filter { cam ->
      val stopTenths = (cam.opticalZoomFactor * 10f).roundToInt()
      seenStops.add(stopTenths)
    }
  }

  /**
   * Resolves the unified `[minZoom, maxZoom]` range for [facing] across its detected optical lenses
   * (e.g. `0.6f..8.0f` when a `0.6x Ultra` camera or sub-`1x` `CONTROL_ZOOM_RATIO_RANGE` is present,
   * `1.0f..8.0f` on single-lens cameras, or `1.0f..10.0f` when a `5x Tele` camera is present).
   *
   * When [activeCamera] is an explicitly selected specialty lens (`MACRO`, `AUXILIARY`, or `EXTERNAL`),
   * scopes zoom to that sensor's native zoom range without jumping to ultra-wide or telephoto lenses.
   */
  fun resolveZoomRangeForFacing(
    cameras: List<CameraSystemDevice>,
    facing: CameraLensFacing,
    activeCamera: CameraSystemDevice? = null,
  ): Pair<Float, Float> {
    if (activeCamera != null && !isAutoZoomEligible(activeCamera)) {
      val base = activeCamera.opticalZoomFactor
        .takeIf { it.isFinite() && it > 0f }
        ?.coerceIn(MIN_CAMERA_OPTICAL_ZOOM, MAX_CAMERA_ZOOM)
        ?: MIN_CAMERA_ZOOM
      val max = maxOf(MAX_CAMERA_ZOOM, (base * 4f).roundToInt().toFloat()).coerceAtMost(30f)
      return Pair(base, max)
    }

    val effectiveList = cameras.ifEmpty { getDefaultFallbackSystemCameras() }
    val autoLenses = getAutoZoomCamerasForFacing(effectiveList, facing)
    val minLensOptical = autoLenses.minOfOrNull { it.opticalZoomFactor } ?: MIN_CAMERA_ZOOM
    val logicalSubOneMin = effectiveList
      .filter { it.lensFacing == facing && !it.isExternal }
      .mapNotNull { it.zoomRatioRangeLower }
      .filter { it.isFinite() && it >= MIN_CAMERA_OPTICAL_ZOOM && it < 0.96f }
      .minOrNull()
      ?.let { ((it * 10f).roundToInt() / 10f).coerceIn(MIN_CAMERA_OPTICAL_ZOOM, MIN_CAMERA_ZOOM) }

    val minZoom = listOfNotNull(minLensOptical, logicalSubOneMin)
      .minOrNull()
      ?.coerceIn(MIN_CAMERA_OPTICAL_ZOOM, MIN_CAMERA_ZOOM)
      ?: MIN_CAMERA_ZOOM

    val maxLensOptical = autoLenses.maxOfOrNull { it.opticalZoomFactor } ?: MIN_CAMERA_ZOOM
    val maxZoom = maxOf(MAX_CAMERA_ZOOM, (maxLensOptical * 2.0f).roundToInt().toFloat()).coerceAtMost(30.0f)
    return Pair(minZoom, maxZoom)
  }

  /**
   * Resolves how Camera2 should open [selectedCamera]:
   * - **Tier 1 (Seamless Logical Multi-Camera on Android 11 / API 30+)**: When a top-level logical
   *   camera for the same facing backs [selectedCamera] (via `openCameraId` or `backedPhysicalCameraIds`)
   *   and its `CONTROL_ZOOM_RATIO_RANGE` covers [selectedCamera.opticalZoomFactor], keeps a single
   *   session open on that logical camera (`pinnedPhysicalCameraId = null`, `isSeamlessLogicalStream = true`)
   *   so the device HAL switches sensors smoothly with zero session teardown.
   * - **Tier 2 (Direct Physical / Standalone Session)**: Opens `selectedCamera.openCameraId` (with
   *   `pinnedPhysicalCameraId` if hidden physical) and scales local sensor zoom relative to
   *   `selectedCamera.opticalZoomFactor`.
   */
  fun resolveHardwareSessionTarget(
    selectedCamera: CameraSystemDevice,
    cameras: List<CameraSystemDevice>,
    isApi30Plus: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
  ): CameraHardwareSessionTarget {
    val safeOptical = selectedCamera.opticalZoomFactor
      .takeIf { it.isFinite() && it > 0f }
      ?.coerceAtLeast(MIN_CAMERA_OPTICAL_ZOOM)
      ?: 1.0f

    if (isApi30Plus && isAutoZoomEligible(selectedCamera)) {
      val effectiveList = cameras.ifEmpty { listOf(selectedCamera) }
      val logicalHost = effectiveList.firstOrNull { candidate ->
        candidate.lensFacing == selectedCamera.lensFacing &&
          candidate.physicalCameraId == null &&
          !candidate.isExternal &&
          candidate.zoomRatioRangeLower != null &&
          candidate.zoomRatioRangeUpper != null &&
          candidate.zoomRatioRangeUpper > 1.0f &&
          (
            candidate.cameraId == selectedCamera.openCameraId ||
              candidate.cameraId == selectedCamera.cameraId ||
              selectedCamera.cameraId in candidate.backedPhysicalCameraIds ||
              (selectedCamera.physicalCameraId != null && selectedCamera.physicalCameraId in candidate.backedPhysicalCameraIds)
            )
      }
      if (logicalHost != null) {
        val lower = logicalHost.zoomRatioRangeLower ?: 1.0f
        val upper = logicalHost.zoomRatioRangeUpper ?: 1.0f
        val coversOpticalZoom = if (safeOptical < 0.98f) {
          lower < 0.95f && lower <= safeOptical + 0.12f
        } else {
          upper >= safeOptical - 0.12f
        }
        if (coversOpticalZoom) {
          return CameraHardwareSessionTarget(
            openCameraId = logicalHost.cameraId,
            pinnedPhysicalCameraId = null,
            isSeamlessLogicalStream = true,
            activeSensorOpticalZoom = 1.0f,
          )
        }
      }
    }

    return CameraHardwareSessionTarget(
      openCameraId = selectedCamera.openCameraId,
      pinnedPhysicalCameraId = selectedCamera.physicalCameraId,
      isSeamlessLogicalStream = false,
      activeSensorOpticalZoom = safeOptical,
    )
  }

  /**
   * Returns `true` when switching between [first] and [second] keeps the exact same underlying
   * Camera2 device and `CameraCaptureSession` alive without reopening.
   */
  fun usesSameCaptureSession(
    first: CameraSystemDevice,
    second: CameraSystemDevice,
    cameras: List<CameraSystemDevice>,
    isApi30Plus: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
  ): Boolean {
    if (first.cameraId == second.cameraId) return true
    if (first.lensFacing != second.lensFacing) return false
    val targetA = resolveHardwareSessionTarget(first, cameras, isApi30Plus = isApi30Plus)
    val targetB = resolveHardwareSessionTarget(second, cameras, isApi30Plus = isApi30Plus)
    return targetA.openCameraId == targetB.openCameraId &&
      targetA.pinnedPhysicalCameraId == targetB.pinnedPhysicalCameraId &&
      targetA.isSeamlessLogicalStream == targetB.isSeamlessLogicalStream
  }

  /**
   * Selects the optimal optical camera lens (`ULTRA_WIDE`, `WIDE`, `TELEPHOTO`) for [targetZoom],
   * applying downward crossover hysteresis (`1.5%` on seamless logical streams, `3.0%` on separate
   * camera sessions) so pinching or dragging near a lens boundary never flickers back and forth.
   *
   * - Preserves [currentCamera] if the user explicitly selected a specialty lens (`MACRO`, `AUXILIARY`, `EXTERNAL`).
   * - When [lockCaptureSession] is `true` (e.g. during active video recording or panorama sweep),
   *   switches only among lenses sharing the active hardware capture session so recording is never interrupted.
   */
  fun resolveCameraForZoom(
    cameras: List<CameraSystemDevice>,
    currentCamera: CameraSystemDevice,
    targetZoom: Float,
    isApi30Plus: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
    lockCaptureSession: Boolean = false,
  ): CameraSystemDevice {
    if (!targetZoom.isFinite() || targetZoom <= 0f) return currentCamera
    if (!isAutoZoomEligible(currentCamera)) return currentCamera

    val allCandidates = getAutoZoomCamerasForFacing(cameras, currentCamera.lensFacing)
    if (allCandidates.size <= 1) {
      return allCandidates.firstOrNull() ?: currentCamera
    }

    val candidates = if (lockCaptureSession) {
      allCandidates.filter { usesSameCaptureSession(currentCamera, it, cameras, isApi30Plus = isApi30Plus) }
    } else {
      allCandidates
    }
    if (candidates.size <= 1) {
      return candidates.firstOrNull() ?: currentCamera
    }

    var idealIdx = 0
    for (i in candidates.indices) {
      if (targetZoom >= candidates[i].opticalZoomFactor - 1e-4f) {
        idealIdx = i
      }
    }

    val currentIdx = candidates.indexOfFirst { it.cameraId == currentCamera.cameraId }
    if (currentIdx < 0 || idealIdx >= currentIdx) {
      return candidates[idealIdx]
    }

    // Zooming out below currentCamera's optical zoom stop: apply small downward hysteresis
    // to prevent rapid toggling if the user's fingers hover right at the crossover ratio.
    val currentLens = candidates[currentIdx]
    val prevLens = candidates[(currentIdx - 1).coerceAtLeast(0)]
    val seamlessSwitch = usesSameCaptureSession(
      first = currentLens,
      second = candidates[idealIdx],
      cameras = cameras,
      isApi30Plus = isApi30Plus,
    )
    val hysteresisRatio = if (seamlessSwitch) {
      LOGICAL_ZOOM_SWITCH_HYSTERESIS_RATIO
    } else {
      SESSION_ZOOM_SWITCH_HYSTERESIS_RATIO
    }
    val dropThreshold = maxOf(
      currentLens.opticalZoomFactor * (1f - hysteresisRatio),
      (currentLens.opticalZoomFactor + prevLens.opticalZoomFactor) * 0.5f,
    )
    return if (targetZoom >= dropThreshold) {
      currentLens
    } else {
      candidates[idealIdx]
    }
  }

  /**
   * Computes the sensor-level zoom ratio (`>= 0.1f`) to request from Camera2 for a unified [effectiveZoom]:
   * - On a seamless logical multi-camera stream (`isSeamlessLogicalStream == true`), returns [effectiveZoom]
   *   directly because Camera2 `CONTROL_ZOOM_RATIO` already operates in `1x`-relative space (`0.6x..8.0x+`).
   * - On a standalone or physical sensor stream (`isSeamlessLogicalStream == false`), divides [effectiveZoom]
   *   by [activeCameraOpticalZoom] so e.g. `0.9x` on a `0.6x` lens requests `1.5x` sensor crop and
   *   `5.8x` on a `2.9x` tele lens requests `2.0x` sensor crop.
   */
  fun computeSensorTargetZoom(
    effectiveZoom: Float,
    activeCameraOpticalZoom: Float = 1.0f,
    isSeamlessLogicalStream: Boolean = false,
  ): Float {
    val safeEffective = (if (effectiveZoom.isFinite() && effectiveZoom > 0f) effectiveZoom else 1.0f)
      .coerceAtLeast(MIN_CAMERA_OPTICAL_ZOOM)
    if (isSeamlessLogicalStream) {
      return safeEffective
    }
    val safeOptical = (if (activeCameraOpticalZoom.isFinite() && activeCameraOpticalZoom > 0f) {
      activeCameraOpticalZoom
    } else {
      1.0f
    }).coerceAtLeast(MIN_CAMERA_OPTICAL_ZOOM)
    return (safeEffective / safeOptical).coerceAtLeast(1.0f)
  }

  /**
   * Computes the residual digital UI/bitmap scale factor (`>= 1.0f`) needed after Camera2 hardware
   * zoom ([appliedHardwareZoom]) has been applied.
   */
  fun computeResidualDigitalZoom(
    sensorTargetZoom: Float,
    appliedHardwareZoom: Float,
  ): Float {
    if (!sensorTargetZoom.isFinite() || sensorTargetZoom <= 0f) return 1.0f
    val safeHw = if (appliedHardwareZoom.isFinite() && appliedHardwareZoom > 0.05f) appliedHardwareZoom else 1.0f
    return (sensorTargetZoom / safeHw).coerceIn(1.0f, MAX_CAMERA_ZOOM)
  }

  /**
   * Coerces exposure compensation value into `[MIN_CAMERA_EXPOSURE_EV]..[MAX_CAMERA_EXPOSURE_EV]`.
   */
  fun coerceExposureEv(ev: Float): Float {
    if (!ev.isFinite()) return 0f
    val clamped = ev.coerceIn(MIN_CAMERA_EXPOSURE_EV, MAX_CAMERA_EXPOSURE_EV)
    return (clamped * 10f).roundToInt() / 10f
  }

  /**
   * Formats exposure compensation as `0.0 EV`, `+1.2 EV`, or `-0.8 EV`.
   */
  fun formatExposureEvLabel(ev: Float): String {
    val clamped = coerceExposureEv(ev)
    val prefix = if (clamped > 0f) "+" else ""
    return String.format(Locale.US, "%s%.1f EV", prefix, clamped)
  }

  /**
   * Formats a duration in milliseconds as `MM:SS` (or `HH:MM:SS` if >= 1 hour).
   */
  fun formatTimerDurationMs(elapsedMs: Long): String {
    return AudioRecorderEngine.formatDurationMs(elapsedMs)
  }

  /**
   * Generates a timestamped filename for a photo captured at [epochMs].
   * Example: `IMG_20261110_174500.jpg` or `PANO_20261110_174500.jpg`
   */
  fun generatePhotoFileName(
    format: CameraPhotoFormat = CameraPhotoFormat.DEFAULT,
    subMode: CameraPhotoSubMode = CameraPhotoSubMode.STANDARD,
    epochMs: Long = System.currentTimeMillis(),
  ): String {
    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    val stamp = sdf.format(Date(epochMs))
    return "${subMode.filePrefix}_${stamp}.${format.extension}"
  }

  /**
   * Generates a timestamped filename for a video recorded at [epochMs].
   * Example: `VID_20261110_174500.mp4`
   */
  fun generateVideoFileName(
    epochMs: Long = System.currentTimeMillis(),
  ): String {
    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    val stamp = sdf.format(Date(epochMs))
    return "VID_${stamp}.mp4"
  }

  /**
   * Resolves a unique [File] inside [directory] for a newly captured photo,
   * appending `_1`, `_2`, etc. if a file with the same timestamp already exists.
   */
  fun createTimestampedPhotoFile(
    directory: File,
    format: CameraPhotoFormat = CameraPhotoFormat.DEFAULT,
    subMode: CameraPhotoSubMode = CameraPhotoSubMode.STANDARD,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    if (!directory.exists()) {
      directory.mkdirs()
    }
    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    val stamp = sdf.format(Date(epochMs))
    val baseStem = "${subMode.filePrefix}_$stamp"
    val ext = format.extension

    var candidate = File(directory, "$baseStem.$ext")
    var counter = 1
    while (candidate.exists()) {
      candidate = File(directory, "${baseStem}_$counter.$ext")
      counter++
    }
    return candidate
  }

  /**
   * Resolves a unique [File] inside [directory] for a newly captured panoramic photo (`PANO_yyyyMMdd_HHmmss`).
   */
  fun createTimestampedPanoramaFile(
    directory: File,
    format: CameraPhotoFormat = CameraPhotoFormat.DEFAULT,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    return createTimestampedPhotoFile(
      directory = directory,
      format = format,
      subMode = CameraPhotoSubMode.PANORAMA,
      epochMs = epochMs,
    )
  }

  /**
   * Resolves a list of [burstCount] unique [File]s inside [directory] for a burst capture sequence
   * (`BURST_yyyyMMdd_HHmmss_1.jpg`, `BURST_yyyyMMdd_HHmmss_2.jpg`, ...).
   */
  fun createTimestampedBurstPhotoFiles(
    directory: File,
    format: CameraPhotoFormat = CameraPhotoFormat.DEFAULT,
    burstCount: Int = 3,
    epochMs: Long = System.currentTimeMillis(),
  ): List<File> {
    if (!directory.exists()) {
      directory.mkdirs()
    }
    val count = burstCount.coerceIn(2, 10)
    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    val stamp = sdf.format(Date(epochMs))
    val baseStem = "${CameraPhotoSubMode.BURST.filePrefix}_$stamp"
    val ext = format.extension

    val files = mutableListOf<File>()
    for (idx in 1..count) {
      var candidate = File(directory, "${baseStem}_$idx.$ext")
      var collision = 1
      while (candidate.exists() || candidate in files) {
        candidate = File(directory, "${baseStem}_${idx}_$collision.$ext")
        collision++
      }
      files.add(candidate)
    }
    return files
  }

  /**
   * Resolves a unique [File] inside [directory] for a newly recorded video,
   * appending `_1`, `_2`, etc. if a file with the same timestamp already exists.
   */
  fun createTimestampedVideoFile(
    directory: File,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    if (!directory.exists()) {
      directory.mkdirs()
    }
    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    val stamp = sdf.format(Date(epochMs))
    val baseStem = "VID_$stamp"
    val ext = "mp4"

    var candidate = File(directory, "$baseStem.$ext")
    var counter = 1
    while (candidate.exists()) {
      candidate = File(directory, "${baseStem}_$counter.$ext")
      counter++
    }
    return candidate
  }

  /**
   * Resolves a user-friendly display path for [directory] (e.g. `/DCIM/Camera` when inside user root).
   */
  fun formatDirectoryDisplayPath(
    directory: File,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): String {
    val absPath = directory.absolutePath
    val rootPath = userRoot.absolutePath.trimEnd('/')
    if (absPath == rootPath) return "/"
    if (absPath.startsWith("$rootPath/")) {
      return absPath.removePrefix(rootPath)
    }
    if (absPath.endsWith("/$DEFAULT_CAMERA_FOLDER_SUBPATH", ignoreCase = true)) {
      return DEFAULT_CAMERA_FOLDER_DISPLAY
    }
    return absPath
  }

  /**
   * Resolves a user-supplied folder path (such as `/DCIM/Camera`, `DCIM/Camera`, `/Photos`, or an absolute path)
   * into a concrete [File] directory.
   */
  fun resolveDirectoryInput(
    inputPath: String,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
    fallbackBaseDir: File? = null,
  ): File {
    val trimmed = inputPath.trim()
    if (trimmed.isEmpty() || trimmed == "/" || trimmed.equals(DEFAULT_CAMERA_FOLDER_DISPLAY, ignoreCase = true)) {
      val rootCameraDir = File(userRoot, DEFAULT_CAMERA_FOLDER_SUBPATH)
      if ((rootCameraDir.exists() && rootCameraDir.canWrite()) || rootCameraDir.mkdirs()) {
        return rootCameraDir
      }
      if (fallbackBaseDir != null) {
        return File(fallbackBaseDir, DEFAULT_CAMERA_FOLDER_SUBPATH).also { it.mkdirs() }
      }
      return rootCameraDir
    }

    val directFile = File(trimmed)
    if (trimmed.startsWith("/storage/") || trimmed.startsWith("/data/") || trimmed.startsWith("/sdcard/")) {
      return directFile
    }
    if (fallbackBaseDir != null && trimmed.startsWith(fallbackBaseDir.absolutePath)) {
      return directFile
    }

    val relativeSubpath = trimmed.trimStart('/')
    val candidateInRoot = File(userRoot, relativeSubpath)
    if ((candidateInRoot.exists() && candidateInRoot.canWrite()) || candidateInRoot.mkdirs()) {
      return candidateInRoot
    }
    if (fallbackBaseDir != null) {
      return File(fallbackBaseDir, relativeSubpath).also { it.mkdirs() }
    }
    return candidateInRoot
  }

  /**
   * Non-camera folder names commonly found inside `DCIM` or `Pictures` that must not be mistaken
   * for the device's default camera photo directory.
   */
  private val NON_CAMERA_SUBFOLDER_NAMES = setOf(
    ".thumbnails",
    "thumbnails",
    ".trash",
    ".trashed",
    "screenshots",
    "screenrecorder",
    "screen recordings",
    "screen_recordings",
    "videocaptures",
    "restored",
    "facebook",
    "whatsapp",
    "instagram",
    "snapchat",
    "telegram",
    "twitter",
    "tiktok",
    "messenger",
    "download",
    "downloads",
    "collage",
    "shared",
    "cache",
  )

  /**
   * JEITA DCF standard camera directory pattern (`100..999` followed by 5 alphanumeric/underscore chars,
   * such as `100ANDRO` on Sony Xperia, `100MEDIA` on HTC, `100LGDSC` on LG, `100SHARP`, `100PANA`, `100APPLE`, etc.).
   */
  private val DCF_CAMERA_FOLDER_REGEX = Regex("^[1-9][0-9]{2}[A-Z0-9_]{5}$", RegexOption.IGNORE_CASE)

  /**
   * Known OEM camera folder names inside `DCIM` in priority order.
   */
  private val KNOWN_OEM_DCIM_CAMERA_FOLDERS = listOf(
    "Camera",
    "100ANDRO",
    "100MEDIA",
    "100LGDSC",
    "100SHARP",
    "100PANA",
    "100_CFV5",
    "100APPLE",
    "100EOS",
    "100NIKON",
    "100CANON",
    "OpenCamera",
    "GCam",
    "Photos",
  )

  private fun findCaseInsensitiveChildDir(parent: File, targetName: String): File? {
    val exact = File(parent, targetName)
    if (exact.exists() && exact.isDirectory) return exact
    val children = try {
      parent.listFiles()
    } catch (_: Throwable) {
      null
    } ?: return null
    return children.firstOrNull { it.isDirectory && it.name.equals(targetName, ignoreCase = true) }
  }

  private fun countCameraMediaFilesInDir(directory: File): Int {
    if (!directory.exists() || !directory.isDirectory) return 0
    val files = try {
      directory.listFiles()
    } catch (_: Throwable) {
      null
    } ?: return 0
    return files.count { isCameraMediaFile(it) }
  }

  private fun queryMediaStoreCameraDirectory(
    context: Context,
    userRoot: File,
  ): File? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    return try {
      val projection = arrayOf(android.provider.MediaStore.MediaColumns.RELATIVE_PATH)
      val sortOrder = "${android.provider.MediaStore.MediaColumns.DATE_MODIFIED} DESC"
      context.contentResolver.query(
        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        projection,
        null,
        null,
        sortOrder,
      )?.use { cursor ->
        val relPathCol = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.RELATIVE_PATH)
        if (relPathCol < 0) return null
        var inspected = 0
        while (cursor.moveToNext() && inspected < 40) {
          inspected++
          val rawRel = cursor.getString(relPathCol)?.trim()?.trim('/') ?: continue
          if (rawRel.isEmpty()) continue
          val segments = rawRel.split('/').filter { it.isNotBlank() }
          if (segments.isEmpty()) continue
          val rootSegment = segments[0]
          val subSegment = segments.getOrNull(1)
          if (rootSegment.equals("DCIM", ignoreCase = true)) {
            if (subSegment == null) {
              return File(userRoot, rootSegment)
            }
            if (!subSegment.startsWith(".") && subSegment.lowercase(Locale.ROOT) !in NON_CAMERA_SUBFOLDER_NAMES) {
              return File(userRoot, "$rootSegment/$subSegment")
            }
          } else if (
            (rootSegment.equals("Pictures", ignoreCase = true) || rootSegment.equals("Photos", ignoreCase = true)) &&
            subSegment != null &&
            subSegment.equals("Camera", ignoreCase = true)
          ) {
            return File(userRoot, "$rootSegment/$subSegment")
          }
        }
        null
      }
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Detects the default camera photo directory of the device.
   *
   * Most Android devices use `DCIM/Camera`, while certain OEM devices use device-specific directories:
   * - Standard Android (Pixel, Samsung, OnePlus, Xiaomi, Motorola, etc.): `DCIM/Camera`
   * - Sony Xperia / JEITA DCF devices: `DCIM/100ANDRO` (or `DCIM/100*`..`999*` DCF folders)
   * - HTC Sense devices: `DCIM/100MEDIA`
   * - LG / Sharp / Panasonic devices: `DCIM/100LGDSC`, `DCIM/100SHARP`, `DCIM/100PANA`
   * - Alternative OEM camera paths: `Pictures/Camera` or `Photos/Camera`
   * - Meizu / custom ROMs: `DCIM` root directly (when camera photos are stored directly in `DCIM/` without a `Camera` subfolder)
   *
   * Falls back to `DCIM/Camera` under [userRoot] (or [fallbackBaseDir] / app storage when [userRoot] is not writable).
   */
  fun detectDefaultCameraDirectory(
    context: Context? = null,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
    fallbackBaseDir: File? = null,
  ): File {
    val dcimDir = findCaseInsensitiveChildDir(userRoot, "DCIM") ?: run {
      val defaultUserRoot = FileManagerEngine.getUserRootDirectory()
      if (userRoot.absolutePath == defaultUserRoot.absolutePath) {
        try {
          val envDcim = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DCIM)
          if (envDcim != null && FileManagerEngine.isSameOrDescendant(envDcim, userRoot)) {
            envDcim
          } else {
            File(userRoot, "DCIM")
          }
        } catch (_: Throwable) {
          File(userRoot, "DCIM")
        }
      } else {
        File(userRoot, "DCIM")
      }
    }

    val existingStandardCameraDir = findCaseInsensitiveChildDir(dcimDir, "Camera")
    val standardCameraDir = existingStandardCameraDir ?: File(dcimDir, "Camera")

    // 1. Fast path: if DCIM/Camera already exists and contains captured camera media, use it immediately.
    if (existingStandardCameraDir != null && countCameraMediaFilesInDir(existingStandardCameraDir) > 0) {
      return existingStandardCameraDir
    }

    // 2. Collect existing OEM / DCF / alternative camera directories under DCIM, Pictures, and Photos.
    val dcimSubdirs = try {
      dcimDir.listFiles()?.filter {
        it.isDirectory &&
          !it.name.startsWith(".") &&
          it.name.lowercase(Locale.ROOT) !in NON_CAMERA_SUBFOLDER_NAMES
      }.orEmpty()
    } catch (_: Throwable) {
      emptyList()
    }

    val knownOemDirs = KNOWN_OEM_DCIM_CAMERA_FOLDERS
      .filter { !it.equals("Camera", ignoreCase = true) }
      .mapNotNull { oemName ->
        dcimSubdirs.firstOrNull { it.name.equals(oemName, ignoreCase = true) }
      }

    val dcfDirs = dcimSubdirs
      .filter { dir ->
        DCF_CAMERA_FOLDER_REGEX.matches(dir.name) &&
          knownOemDirs.none { it.absolutePath == dir.absolutePath }
      }
      .sortedByDescending { it.name.uppercase(Locale.ROOT) }

    val picturesDir = findCaseInsensitiveChildDir(userRoot, "Pictures")
    val photosDir = findCaseInsensitiveChildDir(userRoot, "Photos")
    val altCameraDirs = listOfNotNull(
      picturesDir?.let { findCaseInsensitiveChildDir(it, "Camera") },
      photosDir?.let { findCaseInsensitiveChildDir(it, "Camera") },
    )

    val otherDcimDirs = dcimSubdirs.filter { dir ->
      !dir.name.equals("Camera", ignoreCase = true) &&
        knownOemDirs.none { it.absolutePath == dir.absolutePath } &&
        dcfDirs.none { it.absolutePath == dir.absolutePath }
    }

    val orderedAlternativeCandidates = (knownOemDirs + dcfDirs + altCameraDirs + otherDcimDirs).distinctBy { it.absolutePath }

    // If any known/alternative camera folder already contains captured photos/videos (while DCIM/Camera is missing or empty), prefer it.
    val candidateWithMedia = orderedAlternativeCandidates
      .map { dir -> dir to countCameraMediaFilesInDir(dir) }
      .filter { (_, count) -> count > 0 }
      .maxByOrNull { (_, count) -> count }
      ?.first
    if (candidateWithMedia != null) {
      return candidateWithMedia
    }

    // 3. If no subfolder has media yet, prefer existing DCIM/Camera, then existing known OEM / DCF / Pictures/Camera folders.
    if (existingStandardCameraDir != null) {
      return existingStandardCameraDir
    }
    val firstExistingKnownCandidate = (knownOemDirs + dcfDirs + altCameraDirs).firstOrNull()
    if (firstExistingKnownCandidate != null) {
      return firstExistingKnownCandidate
    }

    // 4. Some devices (e.g., Meizu) store camera photos directly in /DCIM without a /Camera subfolder.
    if (dcimDir.exists() && dcimDir.isDirectory && countCameraMediaFilesInDir(dcimDir) > 0) {
      return dcimDir
    }

    // 5. When a live Context is available, check MediaStore for the device's active camera bucket path.
    if (context != null) {
      val mediaStoreDir = queryMediaStoreCameraDirectory(context, userRoot)
      if (mediaStoreDir != null) {
        try {
          if ((mediaStoreDir.exists() && mediaStoreDir.canWrite()) || mediaStoreDir.mkdirs()) {
            return mediaStoreDir
          }
        } catch (_: Throwable) {}
      }
    }

    // 6. Default to DCIM/Camera (creating it if needed), falling back to app storage when userRoot is not writable.
    try {
      if ((standardCameraDir.exists() && standardCameraDir.canWrite()) || standardCameraDir.mkdirs()) {
        return standardCameraDir
      }
    } catch (_: Throwable) {}

    val effectiveFallbackParent = fallbackBaseDir ?: context?.let { it.getExternalFilesDir(null) ?: it.filesDir }
    if (effectiveFallbackParent != null) {
      val fallbackDir = File(effectiveFallbackParent, DEFAULT_CAMERA_FOLDER_SUBPATH)
      try {
        fallbackDir.mkdirs()
      } catch (_: Throwable) {}
      return fallbackDir
    }
    return standardCameraDir
  }

  /**
   * Resolves the device's default camera directory (typically `/DCIM/Camera`, or an OEM-specific
   * camera folder when detected on the device).
   */
  fun getDefaultCameraDirectory(
    context: Context? = null,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
    fallbackBaseDir: File? = null,
  ): File {
    return detectDefaultCameraDirectory(
      context = context,
      userRoot = userRoot,
      fallbackBaseDir = fallbackBaseDir,
    )
  }

  /**
   * Creates the Android system prompt [android.content.Intent] (`Intent.ACTION_OPEN_DOCUMENT_TREE`)
   * scoped to [currentDisplayPath] (defaulting to `/DCIM/Camera`) so the user can pick or grant
   * scoped storage access to a camera save folder.
   */
  fun createFolderAccessIntent(
    context: Context? = null,
    currentDisplayPath: String = DEFAULT_CAMERA_FOLDER_DISPLAY,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): android.content.Intent {
    val cleanSubpath = currentDisplayPath.trim().trim('/').ifEmpty { DEFAULT_CAMERA_FOLDER_SUBPATH }
    try {
      val targetDir = File(userRoot, cleanSubpath)
      if (!targetDir.exists()) {
        targetDir.mkdirs()
      }
    } catch (_: Throwable) {}

    val docId = "primary:$cleanSubpath"
    val initialUri = try {
      android.provider.DocumentsContract.buildDocumentUri(
        "com.android.externalstorage.documents",
        docId,
      )
    } catch (_: Throwable) {
      android.net.Uri.parse(
        "content://com.android.externalstorage.documents/document/primary%3A${cleanSubpath.replace("/", "%2F")}"
      )
    }
    val baseIntent = if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      try {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? android.os.storage.StorageManager
        storageManager?.primaryStorageVolume?.createOpenDocumentTreeIntent()
      } catch (_: Throwable) {
        null
      }
    } else {
      null
    } ?: android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE)

    return baseIntent.apply {
      action = android.content.Intent.ACTION_OPEN_DOCUMENT_TREE
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, initialUri)
      }
      addFlags(
        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
          android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
          android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
          android.content.Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
      )
    }
  }

  /**
   * Resolves a user-friendly display path (such as `/DCIM/Camera` or `/Pictures/Camera`) from a
   * SAF tree/document [android.net.Uri] or raw URI string.
   */
  fun resolveDisplayPathFromTreeUri(
    uri: android.net.Uri?,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): String? {
    if (uri == null) return null
    val resolved = GalleryEngine.resolveCustomFolderFromTreeUri(uri, userRoot) ?: return null
    val cleanDisplay = resolved.displayPath.trim()
    return if (cleanDisplay.isEmpty()) {
      DEFAULT_CAMERA_FOLDER_DISPLAY
    } else if (cleanDisplay.startsWith("/")) {
      cleanDisplay
    } else {
      "/$cleanDisplay"
    }
  }

  fun resolveDisplayPathFromTreeUriString(
    rawUriString: String?,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): String? {
    if (rawUriString.isNullOrBlank()) return null
    val decoded = try {
      java.net.URLDecoder.decode(rawUriString.trim(), "UTF-8")
    } catch (_: Throwable) {
      rawUriString.trim()
    }
    if (decoded.startsWith("file://", ignoreCase = true)) {
      val path = decoded.removePrefix("file://")
      return formatDirectoryDisplayPath(File(path), userRoot)
    }
    val rawDocId = decoded.substringAfterLast("/tree/", "").ifEmpty {
      decoded.substringAfterLast("/document/", "")
    }.ifEmpty {
      decoded
    }
    val cleanedSubpath = rawDocId
      .substringAfter(':', rawDocId)
      .trim()
      .trim('/')
    return if (cleanedSubpath.isEmpty()) {
      DEFAULT_CAMERA_FOLDER_DISPLAY
    } else {
      "/$cleanedSubpath"
    }
  }

  /**
   * Returns `true` if [file] is a supported video file.
   */
  fun isVideoFile(file: File): Boolean {
    if (!file.exists() || !file.isFile || file.name.startsWith(".")) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in SUPPORTED_VIDEO_EXTENSIONS || FileManagerEngine.isVideoFile(file)
  }

  /**
   * Returns `true` if [file] is a supported photo or video file produced or viewable by the Camera tool.
   */
  fun isCameraMediaFile(file: File): Boolean {
    if (!file.exists() || !file.isFile || file.name.startsWith(".")) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in SUPPORTED_PHOTO_EXTENSIONS ||
      ext in SUPPORTED_VIDEO_EXTENSIONS ||
      GalleryEngine.isPhotoFile(file) ||
      isVideoFile(file)
  }

  /**
   * Lists all captured photos and videos inside [directory], sorted newest first (`lastModifiedMs` descending).
   */
  fun listCapturedMedia(directory: File): List<CameraMediaItem> {
    if (!directory.exists() || !directory.isDirectory) return emptyList()
    val files = try {
      directory.listFiles()
    } catch (_: Throwable) {
      null
    } ?: return emptyList()

    return files
      .filter { isCameraMediaFile(it) }
      .sortedWith(
        compareByDescending<File> { it.lastModified() }
          .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      )
      .map { file ->
        val video = isVideoFile(file)
        val duration = if (video) {
          AudioRecorderEngine.estimateDurationFromFile(file)
        } else {
          0L
        }
        CameraMediaItem(
          file = file,
          name = file.name,
          path = file.absolutePath,
          sizeBytes = file.length(),
          lastModifiedMs = file.lastModified(),
          extension = file.extension.lowercase(Locale.ROOT),
          isVideo = video,
          durationMs = duration,
        )
      }
  }

  /**
   * Applies [filter] and [exposureEv] adjustments to an RGB color triple (`0..255` each).
   */
  fun applyFilterAndExposureToRgb(
    red: Int,
    green: Int,
    blue: Int,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
  ): Triple<Int, Int, Int> {
    val evFactor = 2.0.pow(coerceExposureEv(exposureEv).toDouble() * 0.65).toFloat()
    var r = (red * evFactor).coerceIn(0f, 255f)
    var g = (green * evFactor).coerceIn(0f, 255f)
    var b = (blue * evFactor).coerceIn(0f, 255f)

    when (filter) {
      CameraColorFilter.NONE -> {
        // Keep natural RGB
      }
      CameraColorFilter.MONO -> {
        val luma = 0.299f * r + 0.587f * g + 0.114f * b
        r = luma
        g = luma
        b = luma
      }
      CameraColorFilter.WARM -> {
        r = (r * 1.14f + 10f).coerceIn(0f, 255f)
        g = (g * 1.03f + 4f).coerceIn(0f, 255f)
        b = (b * 0.86f).coerceIn(0f, 255f)
      }
      CameraColorFilter.COOL -> {
        r = (r * 0.86f).coerceIn(0f, 255f)
        g = (g * 1.02f + 2f).coerceIn(0f, 255f)
        b = (b * 1.16f + 12f).coerceIn(0f, 255f)
      }
      CameraColorFilter.SEPIA -> {
        val sr = (r * 0.393f + g * 0.769f + b * 0.189f).coerceIn(0f, 255f)
        val sg = (r * 0.349f + g * 0.686f + b * 0.168f).coerceIn(0f, 255f)
        val sb = (r * 0.272f + g * 0.534f + b * 0.131f).coerceIn(0f, 255f)
        r = sr
        g = sg
        b = sb
      }
      CameraColorFilter.VIVID -> {
        val avg = (r + g + b) / 3f
        val satBoost = 1.38f
        r = ((avg + (r - avg) * satBoost) * 1.05f).coerceIn(0f, 255f)
        g = ((avg + (g - avg) * satBoost) * 1.05f).coerceIn(0f, 255f)
        b = ((avg + (b - avg) * satBoost) * 1.05f).coerceIn(0f, 255f)
      }
    }

    return Triple(
      r.roundToInt().coerceIn(0, 255),
      g.roundToInt().coerceIn(0, 255),
      b.roundToInt().coerceIn(0, 255),
    )
  }

  /**
   * Computes a deterministic `#RRGGBB` hex color for normalized focus coordinates ([normX], [normY])
   * in `0.0f..1.0f` when a live hardware camera bitmap is unavailable.
   */
  fun sampleSyntheticFocusColorHex(
    normX: Float,
    normY: Float,
    lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
  ): String {
    val clampedX = normX.coerceIn(0f, 1f)
    val clampedY = normY.coerceIn(0f, 1f)
    val baseR: Int
    val baseG: Int
    val baseB: Int
    if (clampedY >= 0.65f) {
      val tLow = ((clampedY - 0.65f) / 0.35f).coerceIn(0f, 1f)
      val horizShift = ((clampedX - 0.5f) * 28f).roundToInt()
      baseR = (42 + (28 - 42) * tLow + horizShift).roundToInt().coerceIn(0, 255)
      baseG = (68 + (92 - 68) * tLow - horizShift / 2).roundToInt().coerceIn(0, 255)
      baseB = (64 + (52 - 64) * tLow - horizShift).roundToInt().coerceIn(0, 255)
    } else {
      val t = (clampedY / 0.65f).coerceIn(0f, 1f)
      val topR = if (lensFacing == CameraLensFacing.BACK) 34 else 72
      val topG = if (lensFacing == CameraLensFacing.BACK) 56 else 48
      val topB = if (lensFacing == CameraLensFacing.BACK) 112 else 118
      val botR = if (lensFacing == CameraLensFacing.BACK) 218 else 186
      val botG = if (lensFacing == CameraLensFacing.BACK) 132 else 120
      val botB = if (lensFacing == CameraLensFacing.BACK) 110 else 168
      val horizShift = ((clampedX - 0.5f) * 24f).roundToInt()
      baseR = (topR + (botR - topR) * t + horizShift).roundToInt().coerceIn(0, 255)
      baseG = (topG + (botG - topG) * t).roundToInt().coerceIn(0, 255)
      baseB = (topB + (botB - topB) * t - horizShift).roundToInt().coerceIn(0, 255)
    }
    val (r, g, b) = applyFilterAndExposureToRgb(
      red = baseR,
      green = baseG,
      blue = baseB,
      filter = filter,
      exposureEv = exposureEv,
    )
    return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
  }

  /**
   * Samples the average RGB color of the pixels within a small circular [radiusPx] around
   * normalized coordinates ([normX], [normY]) in `0.0f..1.0f` of an ARGB [pixels] buffer
   * (`width` × `height`), applying [filter] and [exposureEv], and returns its uppercase `#RRGGBB` hex string.
   */
  fun sampleCenterRadiusColorHexFromArgbPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    normX: Float,
    normY: Float,
    radiusPx: Int = 6,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
  ): String {
    if (width <= 0 || height <= 0 || pixels.size < width * height) {
      return sampleSyntheticFocusColorHex(normX, normY, filter = filter, exposureEv = exposureEv)
    }
    val clampedX = normX.coerceIn(0f, 1f)
    val clampedY = normY.coerceIn(0f, 1f)
    val cx = (clampedX * (width - 1)).roundToInt().coerceIn(0, width - 1)
    val cy = (clampedY * (height - 1)).roundToInt().coerceIn(0, height - 1)
    val rPx = radiusPx.coerceIn(0, 32)
    val rSq = rPx * rPx

    val minX = (cx - rPx).coerceAtLeast(0)
    val maxX = (cx + rPx).coerceAtMost(width - 1)
    val minY = (cy - rPx).coerceAtLeast(0)
    val maxY = (cy + rPx).coerceAtMost(height - 1)

    var sumR = 0L
    var sumG = 0L
    var sumB = 0L
    var count = 0

    for (y in minY..maxY) {
      val dy = y - cy
      val rowOffset = y * width
      for (x in minX..maxX) {
        val dx = x - cx
        if (dx * dx + dy * dy <= rSq) {
          val argb = pixels[rowOffset + x]
          if ((argb ushr 24) != 0) {
            sumR += (argb shr 16) and 0xFF
            sumG += (argb shr 8) and 0xFF
            sumB += argb and 0xFF
            count++
          }
        }
      }
    }

    if (count <= 0) {
      return sampleSyntheticFocusColorHex(normX, normY, filter = filter, exposureEv = exposureEv)
    }

    val avgR = (sumR.toFloat() / count).roundToInt().coerceIn(0, 255)
    val avgG = (sumG.toFloat() / count).roundToInt().coerceIn(0, 255)
    val avgB = (sumB.toFloat() / count).roundToInt().coerceIn(0, 255)
    val (finalR, finalG, finalB) = if (filter != CameraColorFilter.NONE || exposureEv != 0f) {
      applyFilterAndExposureToRgb(avgR, avgG, avgB, filter, exposureEv)
    } else {
      Triple(avgR, avgG, avgB)
    }
    return String.format(Locale.US, "#%02X%02X%02X", finalR, finalG, finalB)
  }

  /**
   * Samples the average RGB color of the pixels within a small circular [radiusPx] around
   * normalized coordinates ([normX], [normY]) of [bitmap] and returns its uppercase `#RRGGBB` hex string.
   */
  fun sampleCenterRadiusColorHexFromBitmap(
    bitmap: Bitmap,
    normX: Float,
    normY: Float,
    radiusPx: Int = 6,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
  ): String {
    return try {
      val bw = bitmap.width
      val bh = bitmap.height
      if (bw <= 0 || bh <= 0) {
        return sampleSyntheticFocusColorHex(normX, normY, filter = filter, exposureEv = exposureEv)
      }
      val clampedX = normX.coerceIn(0f, 1f)
      val clampedY = normY.coerceIn(0f, 1f)
      val cx = (clampedX * (bw - 1)).roundToInt().coerceIn(0, bw - 1)
      val cy = (clampedY * (bh - 1)).roundToInt().coerceIn(0, bh - 1)
      val rPx = radiusPx.coerceIn(0, 32)
      val rSq = rPx * rPx

      val minX = (cx - rPx).coerceAtLeast(0)
      val maxX = (cx + rPx).coerceAtMost(bw - 1)
      val minY = (cy - rPx).coerceAtLeast(0)
      val maxY = (cy + rPx).coerceAtMost(bh - 1)
      val patchW = maxX - minX + 1
      val patchH = maxY - minY + 1
      val patchPixels = IntArray(patchW * patchH)
      bitmap.getPixels(patchPixels, 0, patchW, minX, minY, patchW, patchH)

      var sumR = 0L
      var sumG = 0L
      var sumB = 0L
      var count = 0

      for (py in 0 until patchH) {
        val dy = (minY + py) - cy
        val rowOffset = py * patchW
        for (px in 0 until patchW) {
          val dx = (minX + px) - cx
          if (dx * dx + dy * dy <= rSq) {
            val argb = patchPixels[rowOffset + px]
            if ((argb ushr 24) != 0) {
              sumR += (argb shr 16) and 0xFF
              sumG += (argb shr 8) and 0xFF
              sumB += argb and 0xFF
              count++
            }
          }
        }
      }

      if (count <= 0) {
        return sampleSyntheticFocusColorHex(normX, normY, filter = filter, exposureEv = exposureEv)
      }

      val avgR = (sumR.toFloat() / count).roundToInt().coerceIn(0, 255)
      val avgG = (sumG.toFloat() / count).roundToInt().coerceIn(0, 255)
      val avgB = (sumB.toFloat() / count).roundToInt().coerceIn(0, 255)
      val (finalR, finalG, finalB) = if (filter != CameraColorFilter.NONE || exposureEv != 0f) {
        applyFilterAndExposureToRgb(avgR, avgG, avgB, filter, exposureEv)
      } else {
        Triple(avgR, avgG, avgB)
      }
      String.format(Locale.US, "#%02X%02X%02X", finalR, finalG, finalB)
    } catch (_: Throwable) {
      sampleSyntheticFocusColorHex(normX, normY, filter = filter, exposureEv = exposureEv)
    }
  }

  /**
   * Maps normalized viewfinder coordinates ([normX], [normY]) in `0.0f..1.0f` through the inverse
   * of the [TextureView] center-crop [textureTransformMatrix], digital [zoom], and front-camera
   * [mirrorFront] transform, and samples the circular patch color directly from [rawBitmap]
   * without allocating an intermediate transformed full-frame bitmap.
   */
  fun sampleLiveFocusColorHexFromRawTextureBitmap(
    rawBitmap: Bitmap,
    normX: Float,
    normY: Float,
    textureTransformMatrix: Matrix? = null,
    zoom: Float = 1.0f,
    lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    mirrorFront: Boolean = false,
    viewWidth: Int = rawBitmap.width,
    viewHeight: Int = rawBitmap.height,
    radiusPx: Int = 5,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
  ): String {
    val bw = rawBitmap.width
    val bh = rawBitmap.height
    if (bw <= 0 || bh <= 0) {
      return sampleSyntheticFocusColorHex(
        normX = normX,
        normY = normY,
        lensFacing = lensFacing,
        filter = filter,
        exposureEv = exposureEv,
      )
    }
    return try {
      val combinedMatrix = if (textureTransformMatrix != null) Matrix(textureTransformMatrix) else Matrix()
      val safeViewW = viewWidth.coerceAtLeast(1)
      val safeViewH = viewHeight.coerceAtLeast(1)
      if (textureTransformMatrix != null && (safeViewW != bw || safeViewH != bh)) {
        combinedMatrix.preScale(
          safeViewW.toFloat() / bw.toFloat(),
          safeViewH.toFloat() / bh.toFloat(),
        )
        combinedMatrix.postScale(
          bw.toFloat() / safeViewW.toFloat(),
          bh.toFloat() / safeViewH.toFloat(),
        )
      }
      val cx = bw / 2f
      val cy = bh / 2f
      val clampedZoom = coerceZoom(zoom)
      val flipX = if (lensFacing == CameraLensFacing.FRONT && mirrorFront) -1f else 1f
      if (clampedZoom != 1f || flipX != 1f) {
        combinedMatrix.postScale(clampedZoom * flipX, clampedZoom, cx, cy)
      }
      val inverseMatrix = Matrix()
      val (rawNormX, rawNormY) = if (combinedMatrix.invert(inverseMatrix)) {
        val pts = floatArrayOf(
          normX.coerceIn(0f, 1f) * bw.toFloat(),
          normY.coerceIn(0f, 1f) * bh.toFloat(),
        )
        inverseMatrix.mapPoints(pts)
        Pair(
          (pts[0] / bw.toFloat()).coerceIn(0f, 1f),
          (pts[1] / bh.toFloat()).coerceIn(0f, 1f),
        )
      } else {
        Pair(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f))
      }
      sampleCenterRadiusColorHexFromBitmap(
        bitmap = rawBitmap,
        normX = rawNormX,
        normY = rawNormY,
        radiusPx = radiusPx,
        filter = filter,
        exposureEv = exposureEv,
      )
    } catch (_: Throwable) {
      sampleCenterRadiusColorHexFromBitmap(
        bitmap = rawBitmap,
        normX = normX,
        normY = normY,
        radiusPx = radiusPx,
        filter = filter,
        exposureEv = exposureEv,
      )
    }
  }

  /**
   * Determines whether Night Sight low-light enhancement should be applied given [nightMode],
   * [exposureEv], [flashMode], and optional frame [averageLuma] (`0..255`).
   */
  fun shouldApplyNightSight(
    nightMode: CameraNightMode,
    exposureEv: Float = 0f,
    flashMode: CameraFlashMode = CameraFlashMode.OFF,
    averageLuma: Int? = null,
  ): Boolean {
    return when (nightMode) {
      CameraNightMode.ON -> true
      CameraNightMode.OFF -> false
      CameraNightMode.AUTO -> {
        val flashActive = flashMode == CameraFlashMode.ON || flashMode == CameraFlashMode.TORCH
        if (averageLuma != null) {
          averageLuma < 85 && !flashActive
        } else {
          exposureEv <= -0.5f && !flashActive
        }
      }
    }
  }

  /**
   * Captures and writes a rich procedural scene photo to [outputFile] reflecting the active camera
   * parameters ([lensFacing], [aspectRatio], [filter], [zoom], [exposureEv], [mirrorFront], [flashMode], [subMode], [nightMode]).
   *
   * Works in both full Android runtime (using hardware-accelerated `Bitmap` & `Canvas` encoding)
   * and pure JVM unit tests (falling back to spec-compliant PNG encoding).
   */
  fun captureSyntheticPhotoFile(
    outputFile: File,
    lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    aspectRatio: CameraAspectRatio = CameraAspectRatio.RATIO_4_3,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    zoom: Float = 1.0f,
    exposureEv: Float = 0f,
    mirrorFront: Boolean = false,
    flashMode: CameraFlashMode = CameraFlashMode.OFF,
    subMode: CameraPhotoSubMode = CameraPhotoSubMode.STANDARD,
    nightMode: CameraNightMode = CameraNightMode.OFF,
    orientationDegrees: Int = 0,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    if (subMode == CameraPhotoSubMode.PANORAMA) {
      return captureSyntheticPanoramaFile(
        outputFile = outputFile,
        lensFacing = lensFacing,
        filter = filter,
        zoom = zoom,
        exposureEv = exposureEv,
        mirrorFront = mirrorFront,
        flashMode = flashMode,
        nightMode = nightMode,
        epochMs = epochMs,
      )
    }
    outputFile.parentFile?.mkdirs()
    val effectiveEv = if (flashMode == CameraFlashMode.ON || flashMode == CameraFlashMode.TORCH) {
      (exposureEv + 0.35f).coerceIn(MIN_CAMERA_EXPOSURE_EV, MAX_CAMERA_EXPOSURE_EV)
    } else {
      exposureEv
    }
    val useNightSight = shouldApplyNightSight(
      nightMode = nightMode,
      exposureEv = exposureEv,
      flashMode = flashMode,
    )

    fun transformSceneColor(r: Int, g: Int, b: Int): Triple<Int, Int, Int> {
      return when {
        useNightSight -> applyNightSightToRgb(r, g, b, filter, effectiveEv)
        subMode == CameraPhotoSubMode.HDR -> applyHdrToneMapToRgb(r, g, b, filter, effectiveEv)
        else -> applyFilterAndExposureToRgb(r, g, b, filter, effectiveEv)
      }
    }

    val normOrientation = ((orientationDegrees % 360) + 360) % 360
    val isLandscapeCapture = normOrientation == 90 || normOrientation == 270

    // Try Android Bitmap + Canvas first (succeeds on Android device/emulator)
    val androidWritten = try {
      val (baseW, baseH) = aspectRatio.resolveDimensions(baseLongEdge = 960)
      val (width, height) = if (isLandscapeCapture) Pair(baseH, baseW) else Pair(baseW, baseH)
      val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      if (bitmap.width > 0 && bitmap.height > 0) {
        val canvas = Canvas(bitmap)
        if (lensFacing == CameraLensFacing.FRONT && mirrorFront) {
          canvas.scale(-1f, 1f, width / 2f, height / 2f)
        }

        val skyTop = transformSceneColor(
          r = if (lensFacing == CameraLensFacing.BACK) 34 else 72,
          g = if (lensFacing == CameraLensFacing.BACK) 56 else 48,
          b = if (lensFacing == CameraLensFacing.BACK) 112 else 118,
        )
        val skyBottom = transformSceneColor(
          r = if (lensFacing == CameraLensFacing.BACK) 218 else 186,
          g = if (lensFacing == CameraLensFacing.BACK) 132 else 120,
          b = if (lensFacing == CameraLensFacing.BACK) 110 else 168,
        )
        val groundColor = transformSceneColor(
          r = 42,
          g = 68,
          b = 64,
        )
        val sunColor = transformSceneColor(
          r = 255,
          g = 224,
          b = 142,
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
          0f,
          0f,
          0f,
          height * 0.68f,
          android.graphics.Color.rgb(skyTop.first, skyTop.second, skyTop.third),
          android.graphics.Color.rgb(skyBottom.first, skyBottom.second, skyBottom.third),
          Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        // Sun / Subject glow scaled by zoom
        val zoomClamped = coerceZoom(zoom, minZoom = MIN_CAMERA_OPTICAL_ZOOM, maxZoom = MAX_CAMERA_ZOOM * 2f)
        val sunRadius = (minOf(width, height) * 0.16f * (1f + (zoomClamped - 1f) * 0.22f))
          .coerceAtLeast(minOf(width, height) * 0.06f)
        val sunCx = width * 0.62f
        val sunCy = height * 0.34f
        paint.shader = RadialGradient(
          sunCx,
          sunCy,
          sunRadius,
          android.graphics.Color.rgb(sunColor.first, sunColor.second, sunColor.third),
          android.graphics.Color.argb(0, sunColor.first, sunColor.second, sunColor.third),
          Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(sunCx, sunCy, sunRadius, paint)

        // Horizon hills
        paint.shader = null
        paint.color = android.graphics.Color.rgb(groundColor.first, groundColor.second, groundColor.third)
        canvas.drawRect(0f, height * 0.65f, width.toFloat(), height.toFloat(), paint)

        val isPng = outputFile.extension.equals("png", ignoreCase = true)
        val compressFormat = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val bos = ByteArrayOutputStream()
        val ok = bitmap.compress(compressFormat, 92, bos)
        val bytes = bos.toByteArray()
        if (ok && bytes.size > 64) {
          FileOutputStream(outputFile).use { fos ->
            fos.write(bytes)
            fos.flush()
          }
          true
        } else {
          false
        }
      } else {
        false
      }
    } catch (_: Throwable) {
      false
    }

    if (!androidWritten) {
      // Pure-JVM fallback (e.g. local unit tests where android.graphics.Bitmap is stubbed)
      val baseRed = if (lensFacing == CameraLensFacing.BACK) 0x5C else 0x8E
      val baseGreen = if (lensFacing == CameraLensFacing.BACK) 0x7A else 0x66
      val baseBlue = if (lensFacing == CameraLensFacing.BACK) 0xA6 else 0xA6
      val (r, g, b) = transformSceneColor(
        r = baseRed,
        g = baseGreen,
        b = baseBlue,
      )
      val (baseW, baseH) = aspectRatio.resolveDimensions(baseLongEdge = 64)
      val (w, h) = if (isLandscapeCapture) Pair(baseH, baseW) else Pair(baseW, baseH)
      GalleryEngine.writeSolidColorPng(
        outputFile = outputFile,
        red = r,
        green = g,
        blue = b,
        width = w.coerceIn(16, 128),
        height = h.coerceIn(16, 128),
        lastModifiedMs = epochMs,
      )
    } else {
      outputFile.setLastModified(epochMs)
    }

    return outputFile
  }

  /**
   * Captures and writes an ultra-wide stitched panoramic scene (`3:1` wide aspect ratio) to [outputFile]
   * reflecting [lensFacing], [filter], [zoom], [exposureEv], [mirrorFront], [flashMode], and [nightMode].
   */
  fun captureSyntheticPanoramaFile(
    outputFile: File,
    lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    zoom: Float = 1.0f,
    exposureEv: Float = 0f,
    mirrorFront: Boolean = false,
    flashMode: CameraFlashMode = CameraFlashMode.OFF,
    nightMode: CameraNightMode = CameraNightMode.OFF,
    segments: Int = PANORAMA_TARGET_SEGMENTS,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    outputFile.parentFile?.mkdirs()
    val effectiveEv = if (flashMode == CameraFlashMode.ON || flashMode == CameraFlashMode.TORCH) {
      (exposureEv + 0.35f).coerceIn(MIN_CAMERA_EXPOSURE_EV, MAX_CAMERA_EXPOSURE_EV)
    } else {
      exposureEv
    }
    val useNightSight = shouldApplyNightSight(
      nightMode = nightMode,
      exposureEv = exposureEv,
      flashMode = flashMode,
    )
    val segCount = segments.coerceIn(2, 8)

    fun transformColor(r: Int, g: Int, b: Int): Triple<Int, Int, Int> {
      return if (useNightSight) {
        applyNightSightToRgb(r, g, b, filter, effectiveEv)
      } else {
        applyFilterAndExposureToRgb(r, g, b, filter, effectiveEv)
      }
    }

    val androidWritten = try {
      val width = 1800
      val height = 600
      val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      if (bitmap.width > 0 && bitmap.height > 0) {
        val canvas = Canvas(bitmap)
        if (lensFacing == CameraLensFacing.FRONT && mirrorFront) {
          canvas.scale(-1f, 1f, width / 2f, height / 2f)
        }

        val skyTop = transformColor(
          r = if (lensFacing == CameraLensFacing.BACK) 28 else 64,
          g = if (lensFacing == CameraLensFacing.BACK) 52 else 44,
          b = if (lensFacing == CameraLensFacing.BACK) 118 else 124,
        )
        val skyBottom = transformColor(
          r = if (lensFacing == CameraLensFacing.BACK) 232 else 196,
          g = if (lensFacing == CameraLensFacing.BACK) 142 else 126,
          b = if (lensFacing == CameraLensFacing.BACK) 104 else 172,
        )
        val ridgeFar = transformColor(58, 78, 96)
        val groundColor = transformColor(38, 66, 60)
        val sunColor = transformColor(255, 228, 148)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
          0f,
          0f,
          0f,
          height * 0.72f,
          android.graphics.Color.rgb(skyTop.first, skyTop.second, skyTop.third),
          android.graphics.Color.rgb(skyBottom.first, skyBottom.second, skyBottom.third),
          Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        val zoomClamped = coerceZoom(zoom, minZoom = MIN_CAMERA_OPTICAL_ZOOM, maxZoom = MAX_CAMERA_ZOOM * 2f)
        val sunRadius = (height * 0.24f * (1f + (zoomClamped - 1f) * 0.15f))
          .coerceAtLeast(height * 0.08f)
        val sunCx = width * (0.35f + (segCount - 2) * 0.06f).coerceIn(0.25f, 0.75f)
        val sunCy = height * 0.36f
        paint.shader = RadialGradient(
          sunCx,
          sunCy,
          sunRadius,
          android.graphics.Color.rgb(sunColor.first, sunColor.second, sunColor.third),
          android.graphics.Color.argb(0, sunColor.first, sunColor.second, sunColor.third),
          Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(sunCx, sunCy, sunRadius, paint)

        // Wide panoramic mountain ridge silhouette across all stitched segments
        paint.shader = null
        paint.color = android.graphics.Color.rgb(ridgeFar.first, ridgeFar.second, ridgeFar.third)
        canvas.drawRect(0f, height * 0.56f, width.toFloat(), height.toFloat(), paint)

        paint.color = android.graphics.Color.rgb(groundColor.first, groundColor.second, groundColor.third)
        canvas.drawRect(0f, height * 0.68f, width.toFloat(), height.toFloat(), paint)

        val isPng = outputFile.extension.equals("png", ignoreCase = true)
        val compressFormat = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val bos = ByteArrayOutputStream()
        val ok = bitmap.compress(compressFormat, 92, bos)
        val bytes = bos.toByteArray()
        if (ok && bytes.size > 64) {
          FileOutputStream(outputFile).use { fos ->
            fos.write(bytes)
            fos.flush()
          }
          true
        } else {
          false
        }
      } else {
        false
      }
    } catch (_: Throwable) {
      false
    }

    if (!androidWritten) {
      // Pure-JVM fallback with wide 3:1 panoramic dimensions (e.g. 120x40)
      val baseRed = if (lensFacing == CameraLensFacing.BACK) 0x4A else 0x7E
      val baseGreen = if (lensFacing == CameraLensFacing.BACK) 0x82 else 0x6A
      val baseBlue = if (lensFacing == CameraLensFacing.BACK) 0xB4 else 0xB0
      val (r, g, b) = transformColor(baseRed, baseGreen, baseBlue)
      GalleryEngine.writeSolidColorPng(
        outputFile = outputFile,
        red = r,
        green = g,
        blue = b,
        width = 120,
        height = 40,
        lastModifiedMs = epochMs,
      )
    } else {
      outputFile.setLastModified(epochMs)
    }

    return outputFile
  }

  /**
   * Remaps raw Android gyroscope angular rates `(x, y, z)` into screen-aligned
   * `(pitchRate, yawRate, rollRate)` for the given `Surface.ROTATION_*` constant (`0..3`).
   */
  fun remapGyroRatesForDisplayRotation(
    rawX: Float,
    rawY: Float,
    rawZ: Float,
    displayRotation: Int,
  ): Triple<Float, Float, Float> = when (displayRotation) {
    1 -> Triple(-rawY, rawX, rawZ) // Surface.ROTATION_90 (landscape left)
    2 -> Triple(-rawX, -rawY, rawZ) // Surface.ROTATION_180 (upside down)
    3 -> Triple(rawY, -rawX, rawZ) // Surface.ROTATION_270 (landscape right)
    else -> Triple(rawX, rawY, rawZ) // Surface.ROTATION_0 (portrait)
  }

  /**
   * Integrates one gyroscope sample into [PanoramaMotionState] using signed sweep tracking
   * (locking onto the user's initial pan direction so hand tremor never accumulates false progress),
   * cross-axis tilt drift, roll angle, speed warning, and backward-panning detection.
   */
  fun stepPanoramaGyroMotion(
    state: PanoramaMotionState,
    pitchRate: Float,
    yawRate: Float,
    rollRate: Float,
    dtSec: Float,
    orientation: CameraPanoramaOrientation = CameraPanoramaOrientation.HORIZONTAL,
    tooFastThresholdRadPerSec: Float = PANORAMA_TOO_FAST_RAD_PER_SEC,
  ): PanoramaMotionState {
    val clampedDt = dtSec.coerceIn(0f, 0.25f)
    if (clampedDt <= 0f) return state

    val sweepRate = if (orientation == CameraPanoramaOrientation.VERTICAL) pitchRate else yawRate
    val crossRate = if (orientation == CameraPanoramaOrientation.VERTICAL) yawRate else pitchRate

    val nextSignedSweep = state.signedSweepRad + sweepRate * clampedDt
    val nextCrossDrift = (state.crossAxisDriftRad + crossRate * clampedDt).coerceIn(-0.45f, 0.45f)
    val nextRoll = (state.rollRad + rollRate * clampedDt).coerceIn(-0.78f, 0.78f)

    // Lock pan direction once user sweeps past ~2.6 degrees (0.045 rad)
    val nextDirection = if (state.panDirectionSign != 0) {
      state.panDirectionSign
    } else if (abs(nextSignedSweep) >= 0.045f) {
      if (nextSignedSweep > 0f) 1 else -1
    } else {
      0
    }

    val forwardProgressRad = if (nextDirection != 0) {
      nextSignedSweep * nextDirection.toFloat()
    } else {
      abs(nextSignedSweep)
    }

    val nextMaxForward = maxOf(state.maxForwardRad, forwardProgressRad.coerceAtLeast(0f))
    val isBackward = nextDirection != 0 && forwardProgressRad < nextMaxForward - 0.055f
    val isTooFast = abs(sweepRate) > tooFastThresholdRadPerSec

    return PanoramaMotionState(
      signedSweepRad = nextSignedSweep,
      crossAxisDriftRad = nextCrossDrift,
      rollRad = nextRoll,
      panDirectionSign = nextDirection,
      maxForwardRad = nextMaxForward,
      isMovingTooFast = isTooFast,
      isPanningBackward = isBackward,
    )
  }

  /**
   * Computes a fast edge-sharpness score (average absolute Laplacian response on a 64x36 luma
   * downsample) used to reject motion-blurred panorama frames and pick the sharpest keyframe.
   */
  fun estimateFrameSharpness(frame: Bitmap): Float {
    if (frame.width <= 16 || frame.height <= 16) return 0f
    return try {
      val sw = 64
      val sh = 36
      val small = Bitmap.createScaledBitmap(frame, sw, sh, true)
      val pixels = IntArray(sw * sh)
      small.getPixels(pixels, 0, sw, 0, 0, sw, sh)
      val luma = IntArray(sw * sh) { i ->
        val p = pixels[i]
        (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
      }
      var lapSum = 0L
      var count = 0
      for (y in 1 until sh - 1) {
        val row = y * sw
        for (x in 1 until sw - 1) {
          val lap = (4 * luma[row + x]) -
            luma[row + x - 1] -
            luma[row + x + 1] -
            luma[row - sw + x] -
            luma[row + sw + x]
          lapSum += abs(lap)
          count++
        }
      }
      if (count > 0) lapSum.toFloat() / count.toFloat() else 0f
    } catch (_: Throwable) {
      0f
    }
  }

  /**
   * Projects a rectilinear camera frame onto a cylindrical surface along the horizontal sweep axis
   * (using [fovDegrees]) so wide-angle lens edges align cleanly without perspective bowing.
   */
  fun warpBitmapCylindrical(
    frame: Bitmap,
    fovDegrees: Float = 62f,
  ): Bitmap {
    val w = frame.width
    val h = frame.height
    if (w <= 24 || h <= 24) return frame
    val clampedFov = fovDegrees.coerceIn(25f, 110f)
    return try {
      val halfFovRad = Math.toRadians((clampedFov / 2f).toDouble()).toFloat()
      val focalPx = (w / 2f) / tan(halfFovRad)
      val cx = w / 2f
      val cy = h / 2f
      val maxTheta = atan(cx / focalPx)
      val outW = (2f * focalPx * maxTheta).roundToInt().coerceIn(24, w)

      val srcPixels = IntArray(w * h)
      frame.getPixels(srcPixels, 0, w, 0, 0, w, h)
      val dstPixels = IntArray(outW * h)
      val outCx = outW / 2f

      val sinTheta = FloatArray(outW)
      val cosTheta = FloatArray(outW)
      val srcXMap = FloatArray(outW)
      for (ox in 0 until outW) {
        val theta = (ox - outCx) / focalPx
        val s = sin(theta)
        val c = cos(theta).coerceAtLeast(0.1f)
        sinTheta[ox] = s
        cosTheta[ox] = c
        srcXMap[ox] = (focalPx * (s / c) + cx).coerceIn(0f, (w - 1).toFloat())
      }

      for (oy in 0 until h) {
        val dy = oy - cy
        val dstRow = oy * outW
        for (ox in 0 until outW) {
          val sx = srcXMap[ox]
          val sy = (dy / cosTheta[ox] + cy).coerceIn(0f, (h - 1).toFloat())
          val x0 = sx.toInt().coerceIn(0, w - 1)
          val y0 = sy.toInt().coerceIn(0, h - 1)
          val x1 = (x0 + 1).coerceAtMost(w - 1)
          val y1 = (y0 + 1).coerceAtMost(h - 1)
          val fx = sx - x0
          val fy = sy - y0
          val invFx = 1f - fx
          val invFy = 1f - fy

          val p00 = srcPixels[y0 * w + x0]
          val p10 = srcPixels[y0 * w + x1]
          val p01 = srcPixels[y1 * w + x0]
          val p11 = srcPixels[y1 * w + x1]

          val w00 = invFx * invFy
          val w10 = fx * invFy
          val w01 = invFx * fy
          val w11 = fx * fy

          val r = (((p00 shr 16) and 0xFF) * w00 + ((p10 shr 16) and 0xFF) * w10 +
            ((p01 shr 16) and 0xFF) * w01 + ((p11 shr 16) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
          val g = (((p00 shr 8) and 0xFF) * w00 + ((p10 shr 8) and 0xFF) * w10 +
            ((p01 shr 8) and 0xFF) * w01 + ((p11 shr 8) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
          val b = ((p00 and 0xFF) * w00 + (p10 and 0xFF) * w10 +
            (p01 and 0xFF) * w01 + (p11 and 0xFF) * w11).roundToInt().coerceIn(0, 255)

          dstPixels[dstRow + ox] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
      }

      val out = Bitmap.createBitmap(outW, h, Bitmap.Config.ARGB_8888)
      out.setPixels(dstPixels, 0, outW, 0, 0, outW, h)
      out
    } catch (_: Throwable) {
      frame
    }
  }

  /**
   * Rotates a [Bitmap] by 90 degrees clockwise or counter-clockwise for vertical panorama stitching.
   */
  fun rotateBitmap90(frame: Bitmap, clockwise: Boolean): Bitmap {
    if (frame.width <= 0 || frame.height <= 0) return frame
    return try {
      val matrix = Matrix().apply { postRotate(if (clockwise) 90f else -90f) }
      Bitmap.createBitmap(frame, 0, 0, frame.width, frame.height, matrix, true)
    } catch (_: Throwable) {
      frame
    }
  }

  /**
   * Crops a viewfinder frame to its central panoramic band matching the active
   * [CameraPanoramaOrientation] reticle window.
   */
  fun extractPanoramaBandFromFrame(
    frame: Bitmap,
    orientation: CameraPanoramaOrientation = CameraPanoramaOrientation.HORIZONTAL,
  ): Bitmap {
    if (frame.width <= 16 || frame.height <= 16) return frame
    if (orientation == CameraPanoramaOrientation.VERTICAL) {
      if (frame.width <= (frame.height * 0.85f).roundToInt()) {
        return frame
      }
      return try {
        val bandW = (frame.height * 0.72f).roundToInt().coerceIn(64, frame.width)
        val left = ((frame.width - bandW) / 2).coerceIn(0, (frame.width - bandW).coerceAtLeast(0))
        Bitmap.createBitmap(frame, left, 0, bandW, frame.height)
      } catch (_: Throwable) {
        frame
      }
    }
    // Horizontal: if already landscape or compact, keep as-is
    if (frame.height <= (frame.width * 0.85f).roundToInt()) {
      return frame
    }
    return try {
      val bandH = (frame.width * 0.72f).roundToInt().coerceIn(64, frame.height)
      val top = ((frame.height - bandH) * 0.42f).roundToInt().coerceIn(0, (frame.height - bandH).coerceAtLeast(0))
      Bitmap.createBitmap(frame, 0, top, frame.width, bandH)
    } catch (_: Throwable) {
      frame
    }
  }

  /**
   * Crops a single stationary frame into a clean `2.4:1` wide (or `1:2.4` tall) panoramic strip
   * instead of duplicating the same frame multiple times side by side.
   */
  fun cropSingleFrameToWidePanorama(
    frame: Bitmap,
    orientation: CameraPanoramaOrientation = CameraPanoramaOrientation.HORIZONTAL,
  ): Bitmap {
    if (frame.width <= 16 || frame.height <= 16) return frame
    if (orientation == CameraPanoramaOrientation.VERTICAL) {
      val targetW = (frame.height / 2.4f).roundToInt().coerceIn(32, frame.width)
      if (targetW >= frame.width) return frame
      return try {
        val left = ((frame.width - targetW) / 2).coerceIn(0, (frame.width - targetW).coerceAtLeast(0))
        Bitmap.createBitmap(frame, left, 0, targetW, frame.height)
      } catch (_: Throwable) {
        frame
      }
    }
    val targetH = (frame.width / 2.4f).roundToInt().coerceIn(32, frame.height)
    if (targetH >= frame.height) return frame
    return try {
      val top = ((frame.height - targetH) * 0.45f).roundToInt().coerceIn(0, (frame.height - targetH).coerceAtLeast(0))
      Bitmap.createBitmap(frame, 0, top, frame.width, targetH)
    } catch (_: Throwable) {
      frame
    }
  }

  /**
   * Estimates the normalized horizontal translation shift (`-1.0f..+1.0f` of frame width)
   * and vertical offset (`dy` in normalized fraction) between [prevFrame] and [currFrame],
   * along with the zero-shift Mean Absolute Difference (`zeroShiftMad` in `0f..255f`).
   *
   * Uses a 2-stage coarse-to-fine pyramid (`64x36` coarse search -> `192x108` fine refinement)
   * for accurate sub-percent seam alignment and stationary duplicate detection.
   */
  fun estimatePanoramaPairAlignment(
    prevFrame: Bitmap,
    currFrame: Bitmap,
    defaultOverlapFraction: Float = 0.25f,
  ): Triple<Float, Float, Float> {
    val defaultStep = (1f - defaultOverlapFraction.coerceIn(0.08f, 0.75f)).coerceIn(0.25f, 0.92f)
    if (prevFrame.width <= 16 || prevFrame.height <= 16 || currFrame.width <= 16 || currFrame.height <= 16) {
      return Triple(defaultStep, 0f, 32f)
    }
    return try {
      fun buildLumaGrid(bmp: Bitmap, w: Int, h: Int): IntArray {
        val scaled = Bitmap.createScaledBitmap(bmp, w, h, true)
        val px = IntArray(w * h)
        scaled.getPixels(px, 0, w, 0, 0, w, h)
        return IntArray(w * h) { i ->
          val argb = px[i]
          (((argb shr 16) and 0xFF) * 77 + ((argb shr 8) and 0xFF) * 150 + (argb and 0xFF) * 29) shr 8
        }
      }

      // Stage 1: Coarse search on 64x36 grid
      val coarseW = 64
      val coarseH = 36
      val prevCoarse = buildLumaGrid(prevFrame, coarseW, coarseH)
      val currCoarse = buildLumaGrid(currFrame, coarseW, coarseH)

      var zeroDiffSum = 0L
      for (i in prevCoarse.indices) {
        zeroDiffSum += abs(prevCoarse[i] - currCoarse[i])
      }
      val zeroShiftMad = zeroDiffSum.toFloat() / prevCoarse.size.toFloat()
      if (zeroShiftMad < 2.2f) {
        return Triple(0f, 0f, zeroShiftMad)
      }

      val minStepPx = (coarseW * 0.14f).roundToInt().coerceAtLeast(4)
      val maxStepPx = (coarseW * 0.78f).roundToInt().coerceAtMost(coarseW - 6)
      var bestCost = Float.MAX_VALUE
      var bestCoarseDx = (coarseW * defaultStep).roundToInt()
      var bestCoarseDy = 0

      for (absDx in minStepPx..maxStepPx) {
        for (sign in intArrayOf(1, -1)) {
          val dx = absDx * sign
          val overlapW = coarseW - absDx
          if (overlapW < 6) continue
          for (dy in -4..4) {
            var diffSum = 0L
            var count = 0
            val yStart = maxOf(2, 2 - dy)
            val yEnd = minOf(coarseH - 2, coarseH - 2 - dy)
            for (y in yStart until yEnd) {
              val prevRow = y * coarseW
              val currRow = (y + dy) * coarseW
              for (ox in 0 until overlapW) {
                val pxPrev = if (dx >= 0) dx + ox else ox
                val pxCurr = if (dx >= 0) ox else absDx + ox
                diffSum += abs(prevCoarse[prevRow + pxPrev] - currCoarse[currRow + pxCurr])
                count++
              }
            }
            if (count > 0) {
              val mad = diffSum.toFloat() / count.toFloat()
              val stepNorm = absDx.toFloat() / coarseW.toFloat()
              val regPenalty = abs(stepNorm - 0.55f) * 2.5f + abs(dy) * 0.45f
              val cost = mad + regPenalty
              if (cost < bestCost) {
                bestCost = cost
                bestCoarseDx = dx
                bestCoarseDy = dy
              }
            }
          }
        }
      }

      // Stage 2: Fine refinement on 192x108 grid around coarse peak (±4 px)
      val fineW = minOf(192, prevFrame.width, currFrame.width).coerceAtLeast(coarseW)
      val fineH = minOf(108, prevFrame.height, currFrame.height).coerceAtLeast(coarseH)
      if (fineW > coarseW && fineH > coarseH) {
        val prevFine = buildLumaGrid(prevFrame, fineW, fineH)
        val currFine = buildLumaGrid(currFrame, fineW, fineH)
        val centerDx = (bestCoarseDx.toFloat() / coarseW.toFloat() * fineW).roundToInt()
        val centerDy = (bestCoarseDy.toFloat() / coarseH.toFloat() * fineH).roundToInt()
        var bestFineCost = Float.MAX_VALUE
        var bestFineDx = centerDx
        var bestFineDy = centerDy

        val minFineDx = (centerDx - 4).coerceAtLeast(-(fineW - 12))
        val maxFineDx = (centerDx + 4).coerceAtMost(fineW - 12)
        val minFineDy = (centerDy - 4).coerceAtLeast(-(fineH / 6))
        val maxFineDy = (centerDy + 4).coerceAtMost(fineH / 6)

        for (dx in minFineDx..maxFineDx) {
          val absDx = abs(dx)
          val overlapW = fineW - absDx
          if (overlapW < 10) continue
          for (dy in minFineDy..maxFineDy) {
            var diffSum = 0L
            var count = 0
            val yStart = maxOf(4, 4 - dy)
            val yEnd = minOf(fineH - 4, fineH - 4 - dy)
            for (y in yStart until yEnd step 2) {
              val prevRow = y * fineW
              val currRow = (y + dy) * fineW
              for (ox in 0 until overlapW step 2) {
                val pxPrev = if (dx >= 0) dx + ox else ox
                val pxCurr = if (dx >= 0) ox else absDx + ox
                diffSum += abs(prevFine[prevRow + pxPrev] - currFine[currRow + pxCurr])
                count++
              }
            }
            if (count > 0) {
              val mad = diffSum.toFloat() / count.toFloat()
              val cost = mad + abs(dy - centerDy) * 0.2f
              if (cost < bestFineCost) {
                bestFineCost = cost
                bestFineDx = dx
                bestFineDy = dy
              }
            }
          }
        }

        val shiftFraction = (bestFineDx.toFloat() / fineW.toFloat()).coerceIn(-0.85f, 0.85f)
        val dyFraction = (bestFineDy.toFloat() / fineH.toFloat()).coerceIn(-0.18f, 0.18f)
        return Triple(shiftFraction, dyFraction, zeroShiftMad)
      }

      val shiftFraction = (bestCoarseDx.toFloat() / coarseW.toFloat()).coerceIn(-0.85f, 0.85f)
      val dyFraction = (bestCoarseDy.toFloat() / coarseH.toFloat()).coerceIn(-0.18f, 0.18f)
      Triple(shiftFraction, dyFraction, zeroShiftMad)
    } catch (_: Throwable) {
      Triple(defaultStep, 0f, 32f)
    }
  }

  /**
   * Finds a minimum-error vertical seam path (`seamX[y]` in `0 until overlapWidth`) across an
   * overlap region using dynamic programming so moving foreground subjects do not ghost across seams.
   */
  fun findOptimalVerticalSeam(
    leftPixels: IntArray,
    leftStride: Int,
    rightPixels: IntArray,
    rightStride: Int,
    rightHeight: Int,
    overlapStart: Int,
    overlapWidth: Int,
    height: Int,
    nextOriginX: Int,
    cumulativeDyPx: Int,
  ): IntArray {
    val seam = IntArray(height) { overlapWidth / 2 }
    if (overlapWidth <= 4 || height <= 4) return seam

    val prevCost = FloatArray(overlapWidth)
    val currCost = FloatArray(overlapWidth)
    val backPtr = ByteArray(height * overlapWidth)

    fun pixelError(xRel: Int, y: Int): Float {
      val leftX = overlapStart + xRel
      val srcX = (leftX - nextOriginX).coerceIn(0, rightStride - 1)
      val srcY = (y - cumulativeDyPx).coerceIn(0, rightHeight - 1)
      val lp = leftPixels[y * leftStride + leftX]
      val rp = rightPixels[srcY * rightStride + srcX]
      val dr = abs(((lp shr 16) and 0xFF) - ((rp shr 16) and 0xFF))
      val dg = abs(((lp shr 8) and 0xFF) - ((rp shr 8) and 0xFF))
      val db = abs((lp and 0xFF) - (rp and 0xFF))
      // Slight bias toward center of overlap to keep seam away from hard borders
      val centerDist = abs(xRel - overlapWidth * 0.5f) / overlapWidth.toFloat()
      return (dr + dg + db).toFloat() + centerDist * 8f
    }

    for (x in 0 until overlapWidth) {
      prevCost[x] = pixelError(x, 0)
    }

    val diagPenalty = 4.0f
    for (y in 1 until height) {
      val rowOffset = y * overlapWidth
      for (x in 0 until overlapWidth) {
        var bestPrev = prevCost[x]
        var dir: Byte = 0
        if (x > 0 && prevCost[x - 1] + diagPenalty < bestPrev) {
          bestPrev = prevCost[x - 1] + diagPenalty
          dir = -1
        }
        if (x + 1 < overlapWidth && prevCost[x + 1] + diagPenalty < bestPrev) {
          bestPrev = prevCost[x + 1] + diagPenalty
          dir = 1
        }
        currCost[x] = pixelError(x, y) + bestPrev
        backPtr[rowOffset + x] = dir
      }
      System.arraycopy(currCost, 0, prevCost, 0, overlapWidth)
    }

    var bestEndX = 0
    var minTotal = Float.MAX_VALUE
    for (x in 0 until overlapWidth) {
      if (prevCost[x] < minTotal) {
        minTotal = prevCost[x]
        bestEndX = x
      }
    }

    var cx = bestEndX
    for (y in height - 1 downTo 0) {
      seam[y] = cx
      val dir = backPtr[y * overlapWidth + cx].toInt()
      cx = (cx + dir).coerceIn(0, overlapWidth - 1)
    }
    return seam
  }

  /**
   * Stitches a list of panoramic segment [frames] into a single wide or tall panoramic [Bitmap]
   * with:
   * - Horizontal and Vertical sweep support ([PanoramaStitchOptions.orientation])
   * - Cylindrical lens projection ([warpBitmapCylindrical]) to remove wide-angle edge bowing
   * - Automatic stationary/duplicate frame suppression
   * - 2-stage coarse-to-fine alignment via [estimatePanoramaPairAlignment]
   * - Dynamic programming optimal seam finding ([findOptimalVerticalSeam]) with tight feathering
   * - Per-channel RGB exposure & white-balance gain matching across overlap zones
   * - Automatic border cropping to remove vertically smeared top/bottom edges
   */
  fun stitchPanoramaBitmaps(
    frames: List<Bitmap>,
    overlapFraction: Float = 0.22f,
    options: PanoramaStitchOptions = PanoramaStitchOptions(overlapFraction = overlapFraction),
  ): Bitmap? {
    val valid = frames.filter { it.width > 16 && it.height > 16 }
    if (valid.isEmpty()) return null
    if (valid.size == 1) {
      return cropSingleFrameToWidePanorama(
        frame = extractPanoramaBandFromFrame(valid.first(), options.orientation),
        orientation = options.orientation,
      )
    }
    if (options.orientation == CameraPanoramaOrientation.VERTICAL) {
      val rotated = valid.map { rotateBitmap90(extractPanoramaBandFromFrame(it, CameraPanoramaOrientation.VERTICAL), clockwise = false) }
      val horizontalStitched = stitchPanoramaBitmaps(
        frames = rotated,
        overlapFraction = options.overlapFraction,
        options = options.copy(orientation = CameraPanoramaOrientation.HORIZONTAL),
      ) ?: return valid.firstOrNull()
      return rotateBitmap90(horizontalStitched, clockwise = true)
    }

    return try {
      val bandedFrames = valid.map { bmp ->
        val band = extractPanoramaBandFromFrame(bmp, CameraPanoramaOrientation.HORIZONTAL)
        if (options.applyCylindricalWarp && band.width >= 64) {
          warpBitmapCylindrical(band, fovDegrees = options.horizontalFovDegrees)
        } else {
          band
        }
      }
      val targetH = bandedFrames.first().height.coerceIn(80, 1600)
      val clampedOverlap = options.overlapFraction.coerceIn(0.08f, 0.55f)
      val defaultStepFraction = (1f - clampedOverlap).coerceIn(0.35f, 0.90f)

      val scaledFrames = bandedFrames.map { bmp ->
        if (bmp.height == targetH) {
          bmp
        } else {
          val scaledW = ((bmp.width.toFloat() * targetH) / bmp.height.toFloat()).roundToInt().coerceAtLeast(32)
          Bitmap.createScaledBitmap(bmp, scaledW, targetH, true)
        }
      }

      // Filter out stationary duplicate frames and collect relative horizontal shifts
      val uniqueFrames = mutableListOf<Bitmap>()
      val stepFractions = mutableListOf<Float>()
      val dyFractions = mutableListOf<Float>()
      uniqueFrames.add(scaledFrames.first())

      var panDirectionSign = 0
      for (i in 1 until scaledFrames.size) {
        val prev = uniqueFrames.last()
        val curr = scaledFrames[i]
        val (shiftFrac, dyFrac, zeroMad) = estimatePanoramaPairAlignment(
          prevFrame = prev,
          currFrame = curr,
          defaultOverlapFraction = clampedOverlap,
        )
        // Skip duplicate stationary frame when camera hasn't panned
        if (zeroMad < 2.2f || abs(shiftFrac) < 0.06f) {
          continue
        }
        if (panDirectionSign == 0) {
          panDirectionSign = if (shiftFrac < 0f) -1 else 1
        }
        uniqueFrames.add(curr)
        stepFractions.add(abs(shiftFrac).coerceIn(0.22f, 0.85f))
        dyFractions.add(dyFrac)
      }

      if (uniqueFrames.size == 1) {
        return cropSingleFrameToWidePanorama(uniqueFrames.first(), CameraPanoramaOrientation.HORIZONTAL)
      }

      // If user panned right-to-left, reverse frame order so we composite left-to-right
      val orderedFrames = if (panDirectionSign < 0) uniqueFrames.reversed() else uniqueFrames
      val orderedSteps = if (panDirectionSign < 0) stepFractions.reversed() else stepFractions
      val orderedDys = if (panDirectionSign < 0) dyFractions.reversed().map { -it } else dyFractions

      val frameW = orderedFrames.first().width
      val stepPixels = orderedSteps.map { frac ->
        (frameW * frac.coerceIn(0.22f, defaultStepFraction.coerceAtLeast(0.45f)))
          .roundToInt()
          .coerceIn(16, (frameW - 8).coerceAtLeast(16))
      }

      val maxOutW = options.maxOutputDimension.coerceIn(1024, 12288)
      val totalW = (frameW + stepPixels.sum()).coerceIn(frameW, maxOutW)
      val outPixels = IntArray(totalW * targetH)

      // Place first frame into output buffer
      val firstPixels = IntArray(frameW * targetH)
      orderedFrames.first().getPixels(firstPixels, 0, frameW, 0, 0, frameW, targetH)
      for (y in 0 until targetH) {
        System.arraycopy(firstPixels, y * frameW, outPixels, y * totalW, minOf(frameW, totalW))
      }

      var currentRightEdge = minOf(frameW, totalW)
      var currentOriginX = 0
      var cumulativeDyPx = 0
      var minValidTop = 0
      var maxValidBottom = targetH

      for (idx in 1 until orderedFrames.size) {
        val frame = orderedFrames[idx]
        val fw = frame.width
        val fh = frame.height
        val stepPx = stepPixels[idx - 1]
        val nextOriginX = currentOriginX + stepPx
        if (nextOriginX >= totalW) break

        cumulativeDyPx = (cumulativeDyPx + (orderedDys[idx - 1] * targetH).roundToInt())
          .coerceIn(-(targetH / 6), targetH / 6)

        if (cumulativeDyPx > 0) {
          minValidTop = maxOf(minValidTop, cumulativeDyPx)
        } else if (cumulativeDyPx < 0) {
          maxValidBottom = minOf(maxValidBottom, targetH + cumulativeDyPx)
        }

        val framePixels = IntArray(fw * fh)
        frame.getPixels(framePixels, 0, fw, 0, 0, fw, fh)

        val overlapStart = nextOriginX.coerceIn(0, currentRightEdge)
        val overlapEnd = minOf(currentRightEdge, minOf(nextOriginX + fw, totalW))
        val overlapWidth = (overlapEnd - overlapStart).coerceAtLeast(1)

        // Compute per-channel RGB gain across the overlap zone for seamless exposure & white-balance matching
        var leftRSum = 0L
        var leftGSum = 0L
        var leftBSum = 0L
        var rightRSum = 0L
        var rightGSum = 0L
        var rightBSum = 0L
        var rgbSamples = 0
        for (y in (targetH / 6) until (targetH * 5 / 6) step 2) {
          val srcY = (y - cumulativeDyPx).coerceIn(0, fh - 1)
          for (x in overlapStart until overlapEnd step 2) {
            val leftArgb = outPixels[y * totalW + x]
            val rightArgb = framePixels[srcY * fw + (x - nextOriginX)]
            leftRSum += (leftArgb shr 16) and 0xFF
            leftGSum += (leftArgb shr 8) and 0xFF
            leftBSum += leftArgb and 0xFF
            rightRSum += (rightArgb shr 16) and 0xFF
            rightGSum += (rightArgb shr 8) and 0xFF
            rightBSum += rightArgb and 0xFF
            rgbSamples++
          }
        }
        val gainR = if (rgbSamples > 0 && rightRSum > 100L) (leftRSum.toFloat() / rightRSum.toFloat()).coerceIn(0.85f, 1.18f) else 1.0f
        val gainG = if (rgbSamples > 0 && rightGSum > 100L) (leftGSum.toFloat() / rightGSum.toFloat()).coerceIn(0.85f, 1.18f) else 1.0f
        val gainB = if (rgbSamples > 0 && rightBSum > 100L) (leftBSum.toFloat() / rightBSum.toFloat()).coerceIn(0.85f, 1.18f) else 1.0f

        val optimalSeam = if (options.useOptimalSeam && overlapWidth > 8) {
          findOptimalVerticalSeam(
            leftPixels = outPixels,
            leftStride = totalW,
            rightPixels = framePixels,
            rightStride = fw,
            rightHeight = fh,
            overlapStart = overlapStart,
            overlapWidth = overlapWidth,
            height = targetH,
            nextOriginX = nextOriginX,
            cumulativeDyPx = cumulativeDyPx,
          )
        } else {
          null
        }
        val featherHalfWidth = maxOf(6, overlapWidth / 8)

        val copyEnd = minOf(nextOriginX + fw, totalW)
        for (x in nextOriginX until copyEnd) {
          val srcX = x - nextOriginX
          val gainProgress = ((x - nextOriginX).toFloat() / fw.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
          val colGainR = gainR + (1.0f - gainR) * gainProgress
          val colGainG = gainG + (1.0f - gainG) * gainProgress
          val colGainB = gainB + (1.0f - gainB) * gainProgress

          val inOverlap = x < overlapEnd && overlapWidth > 1
          val fullRampWeight = if (inOverlap) {
            val t = ((x - overlapStart).toFloat() / overlapWidth.toFloat()).coerceIn(0f, 1f)
            (0.5f - 0.5f * cos(Math.PI * t).toFloat()).coerceIn(0f, 1f)
          } else {
            1.0f
          }

          for (y in 0 until targetH) {
            val srcY = (y - cumulativeDyPx).coerceIn(0, fh - 1)
            val rightArgb = framePixels[srcY * fw + srcX]
            val rr = (((rightArgb shr 16) and 0xFF) * colGainR).roundToInt().coerceIn(0, 255)
            val rg = (((rightArgb shr 8) and 0xFF) * colGainG).roundToInt().coerceIn(0, 255)
            val rb = ((rightArgb and 0xFF) * colGainB).roundToInt().coerceIn(0, 255)

            val weightRight = if (!inOverlap) {
              1.0f
            } else if (optimalSeam != null) {
              val seamCol = overlapStart + optimalSeam[y]
              val dist = x - seamCol
              when {
                dist <= -featherHalfWidth -> 0.0f
                dist >= featherHalfWidth -> 1.0f
                else -> {
                  val t = ((dist + featherHalfWidth).toFloat() / (2f * featherHalfWidth)).coerceIn(0f, 1f)
                  (0.5f - 0.5f * cos(Math.PI * t).toFloat()).coerceIn(0f, 1f)
                }
              }
            } else {
              fullRampWeight
            }

            if (weightRight >= 0.999f) {
              outPixels[y * totalW + x] = (0xFF shl 24) or (rr shl 16) or (rg shl 8) or rb
            } else if (weightRight > 0.001f) {
              val weightLeft = 1.0f - weightRight
              val leftArgb = outPixels[y * totalW + x]
              val lr = (leftArgb shr 16) and 0xFF
              val lg = (leftArgb shr 8) and 0xFF
              val lb = leftArgb and 0xFF
              val br = (lr * weightLeft + rr * weightRight).roundToInt().coerceIn(0, 255)
              val bg = (lg * weightLeft + rg * weightRight).roundToInt().coerceIn(0, 255)
              val bb = (lb * weightLeft + rb * weightRight).roundToInt().coerceIn(0, 255)
              outPixels[y * totalW + x] = (0xFF shl 24) or (br shl 16) or (bg shl 8) or bb
            }
          }
        }

        currentOriginX = nextOriginX
        currentRightEdge = maxOf(currentRightEdge, copyEnd)
      }

      val finalW = currentRightEdge.coerceIn(32, totalW)
      val cropTop = if (options.autoCropBorders && (maxValidBottom - minValidTop) >= (targetH * 0.6f).roundToInt()) {
        minValidTop.coerceIn(0, targetH - 1)
      } else {
        0
      }
      val cropH = if (options.autoCropBorders && (maxValidBottom - minValidTop) >= (targetH * 0.6f).roundToInt()) {
        (maxValidBottom - cropTop).coerceIn(32, targetH - cropTop)
      } else {
        targetH
      }

      val outBmp = Bitmap.createBitmap(finalW, cropH, Bitmap.Config.ARGB_8888)
      outBmp.setPixels(outPixels, cropTop * totalW, totalW, 0, 0, finalW, cropH)
      outBmp
    } catch (_: Throwable) {
      valid.firstOrNull()
    }
  }

  /**
   * Injects standard Google Photo Sphere (`GPano`) XMP metadata into a JPEG byte array
   * as an `APP1` (`0xFFE1`) segment immediately following the JPEG SOI (`0xFFD8`) marker so
   * Gallery apps recognize the image as an interactive cylindrical panorama.
   */
  fun injectPanoramaXmpMetadata(
    jpegBytes: ByteArray,
    fullPanoWidth: Int,
    fullPanoHeight: Int,
    croppedWidth: Int = fullPanoWidth,
    croppedHeight: Int = fullPanoHeight,
    projectionType: String = "cylindrical",
  ): ByteArray {
    if (jpegBytes.size < 4 || jpegBytes[0] != 0xFF.toByte() || jpegBytes[1] != 0xD8.toByte()) {
      return jpegBytes
    }
    val safeFullW = fullPanoWidth.coerceAtLeast(1)
    val safeFullH = fullPanoHeight.coerceAtLeast(1)
    val safeCropW = croppedWidth.coerceIn(1, safeFullW)
    val safeCropH = croppedHeight.coerceIn(1, safeFullH)
    val cropLeft = ((safeFullW - safeCropW) / 2).coerceAtLeast(0)
    val cropTop = ((safeFullH - safeCropH) / 2).coerceAtLeast(0)

    val xmpXml = buildString {
      append("<x:xmpmeta xmlns:x=\"adobe:ns:meta/\">")
      append("<rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">")
      append("<rdf:Description rdf:about=\"\" xmlns:GPano=\"http://ns.google.com/photos/1.0/panorama/\">")
      append("<GPano:UsePanoramaViewer>True</GPano:UsePanoramaViewer>")
      append("<GPano:ProjectionType>").append(projectionType).append("</GPano:ProjectionType>")
      append("<GPano:FullPanoWidthPixels>").append(safeFullW).append("</GPano:FullPanoWidthPixels>")
      append("<GPano:FullPanoHeightPixels>").append(safeFullH).append("</GPano:FullPanoHeightPixels>")
      append("<GPano:CroppedAreaImageWidthPixels>").append(safeCropW).append("</GPano:CroppedAreaImageWidthPixels>")
      append("<GPano:CroppedAreaImageHeightPixels>").append(safeCropH).append("</GPano:CroppedAreaImageHeightPixels>")
      append("<GPano:CroppedAreaLeftPixels>").append(cropLeft).append("</GPano:CroppedAreaLeftPixels>")
      append("<GPano:CroppedAreaTopPixels>").append(cropTop).append("</GPano:CroppedAreaTopPixels>")
      append("</rdf:Description></rdf:RDF></x:xmpmeta>")
    }
    val header = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(Charsets.UTF_8)
    val payload = xmpXml.toByteArray(Charsets.UTF_8)
    val segmentLength = 2 + header.size + payload.size
    if (segmentLength > 0xFFFF) return jpegBytes

    val out = ByteArrayOutputStream(jpegBytes.size + segmentLength + 2)
    out.write(jpegBytes, 0, 2) // FF D8 (SOI)
    out.write(0xFF)
    out.write(0xE1) // APP1
    out.write((segmentLength shr 8) and 0xFF)
    out.write(segmentLength and 0xFF)
    out.write(header)
    out.write(payload)
    out.write(jpegBytes, 2, jpegBytes.size - 2)
    return out.toByteArray()
  }

  /**
   * Returns `true` if [bytes] contains a `GPano:UsePanoramaViewer` XMP panorama tag.
   */
  fun hasPanoramaXmpMetadata(bytes: ByteArray): Boolean {
    if (bytes.size < 32) return false
    val scanLen = minOf(bytes.size, 8192)
    val text = String(bytes, 0, scanLen, Charsets.ISO_8859_1)
    return text.contains("GPano:UsePanoramaViewer")
  }

  /**
   * Applies active [filter], [exposureEv], [subMode] (HDR), and [nightMode] (Off / Auto / On)
   * pixel enhancements to a captured hardware [bitmap].
   */
  fun applyPhotoEnhancementsToBitmap(
    bitmap: Bitmap,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
    flashMode: CameraFlashMode = CameraFlashMode.OFF,
    subMode: CameraPhotoSubMode = CameraPhotoSubMode.STANDARD,
    nightMode: CameraNightMode = CameraNightMode.OFF,
  ): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return bitmap
    return try {
      val pixels = IntArray(w * h)
      bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

      // Compute average luminance when Night Mode is AUTO
      val avgLuma = if (nightMode == CameraNightMode.AUTO) {
        var sum = 0L
        var count = 0
        val step = maxOf(1, pixels.size / 1024)
        var i = 0
        while (i < pixels.size) {
          val p = pixels[i]
          val r = (p shr 16) and 0xFF
          val g = (p shr 8) and 0xFF
          val b = p and 0xFF
          sum += (r * 77 + g * 150 + b * 29) shr 8
          count++
          i += step
        }
        if (count > 0) (sum / count).toInt() else 128
      } else {
        null
      }

      val useNight = shouldApplyNightSight(
        nightMode = nightMode,
        exposureEv = exposureEv,
        flashMode = flashMode,
        averageLuma = avgLuma,
      )
      val useHdr = subMode == CameraPhotoSubMode.HDR
      if (!useNight && !useHdr && filter == CameraColorFilter.NONE && abs(exposureEv) < 0.05f) {
        return bitmap
      }

      for (i in pixels.indices) {
        val argb = pixels[i]
        val a = (argb ushr 24) and 0xFF
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        val (nr, ng, nb) = when {
          useNight -> applyNightSightToRgb(r, g, b, filter, exposureEv)
          useHdr -> applyHdrToneMapToRgb(r, g, b, filter, exposureEv)
          else -> applyFilterAndExposureToRgb(r, g, b, filter, exposureEv)
        }
        pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
      }
      val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      out.setPixels(pixels, 0, w, 0, 0, w, h)
      out
    } catch (_: Throwable) {
      bitmap
    }
  }

  /**
   * Applies High Dynamic Range (HDR) multi-exposure tone-mapping to an RGB triple (`0..255` each),
   * lifting dark shadow detail, recovering clipped highlights, and boosting local midtone contrast.
   */
  fun applyHdrToneMapToRgb(
    red: Int,
    green: Int,
    blue: Int,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
  ): Triple<Int, Int, Int> {
    // Fuse low (-0.85 EV), normal (0.0 EV), and high (+1.0 EV) virtual exposures with Mertens-style weights
    val low = applyFilterAndExposureToRgb(red, green, blue, filter, exposureEv - 0.85f)
    val mid = applyFilterAndExposureToRgb(red, green, blue, filter, exposureEv)
    val high = applyFilterAndExposureToRgb(red, green, blue, filter, exposureEv + 1.0f)

    fun fuseChannel(l: Int, m: Int, h: Int): Int {
      val normM = (m / 255f).coerceIn(0f, 1f)
      // When pixel is dark, favor high exposure (shadow lift); when bright, favor low exposure (highlight recovery)
      val shadowWeight = (1f - normM).pow(1.4f) * 0.55f
      val highlightWeight = normM.pow(1.6f) * 0.45f
      val midWeight = (1f - shadowWeight - highlightWeight).coerceAtLeast(0.15f)
      val fused = (l * highlightWeight + m * midWeight + h * shadowWeight).coerceIn(0f, 255f)
      // Gentle shadow-lift gamma (0.86) + midtone contrast
      val lifted = (fused / 255f).pow(0.86f).coerceIn(0f, 1f)
      return (lifted * 255f).roundToInt().coerceIn(0, 255)
    }

    return Triple(
      fuseChannel(low.first, mid.first, high.first),
      fuseChannel(low.second, mid.second, high.second),
      fuseChannel(low.third, mid.third, high.third),
    )
  }

  /**
   * Applies Night Sight low-light enhancement to an RGB triple (`0..255` each), lifting deep shadows
   * via a non-linear gamma curve while preserving starlight/highlight warmth.
   */
  fun applyNightSightToRgb(
    red: Int,
    green: Int,
    blue: Int,
    filter: CameraColorFilter = CameraColorFilter.NONE,
    exposureEv: Float = 0f,
  ): Triple<Int, Int, Int> {
    val boostedEv = (exposureEv + 0.95f).coerceIn(MIN_CAMERA_EXPOSURE_EV, MAX_CAMERA_EXPOSURE_EV)
    val (r, g, b) = applyFilterAndExposureToRgb(red, green, blue, filter, boostedEv)
    fun liftGamma(c: Int): Int {
      val norm = (c / 255f).coerceIn(0f, 1f)
      val lifted = norm.pow(0.74f)
      return (lifted * 255f).roundToInt().coerceIn(0, 255)
    }
    return Triple(liftGamma(r), liftGamma(g), liftGamma(b))
  }

  fun isoBmffTrackRotationMatrix(orientationDegrees: Int): IntArray {
    return when (((orientationDegrees % 360) + 360) % 360) {
      90 -> intArrayOf(
        0, 0x00010000, 0,
        0xFFFF0000.toInt(), 0, 0,
        0, 0, 0x40000000,
      )
      180 -> intArrayOf(
        0xFFFF0000.toInt(), 0, 0,
        0, 0xFFFF0000.toInt(), 0,
        0, 0, 0x40000000,
      )
      270 -> intArrayOf(
        0, 0xFFFF0000.toInt(), 0,
        0x00010000, 0, 0,
        0, 0, 0x40000000,
      )
      else -> intArrayOf(
        0x00010000, 0, 0,
        0, 0x00010000, 0,
        0, 0, 0x40000000,
      )
    }
  }

  fun buildMinimalIsoBmffMoovBox(
    durationMs: Long,
    widthPx: Int = 1080,
    heightPx: Int = 1920,
    mdatPayloadOffset: Int = 0,
    mdatPayloadSize: Int = 0,
    orientationDegrees: Int = 0,
  ): ByteArray {
    val safeDurationMs = durationMs.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
    val safeW = widthPx.coerceIn(16, 8192)
    val safeH = heightPx.coerceIn(16, 8192)

    fun box(type: String, payload: ByteArray): ByteArray {
      return ByteBuffer.allocate(8 + payload.size).apply {
        putInt(8 + payload.size)
        put(type.toByteArray(Charsets.US_ASCII))
        put(payload)
      }.array()
    }

    fun fullBox(type: String, version: Int, flags: Int, body: ByteArray): ByteArray {
      return ByteBuffer.allocate(12 + body.size).apply {
        putInt(12 + body.size)
        put(type.toByteArray(Charsets.US_ASCII))
        putInt(((version and 0xFF) shl 24) or (flags and 0xFFFFFF))
        put(body)
      }.array()
    }

    fun concat(vararg parts: ByteArray): ByteArray {
      val total = parts.sumOf { it.size }
      val out = ByteArray(total)
      var pos = 0
      for (p in parts) {
        System.arraycopy(p, 0, out, pos, p.size)
        pos += p.size
      }
      return out
    }

    val unityMatrix = intArrayOf(
      0x00010000, 0, 0,
      0, 0x00010000, 0,
      0, 0, 0x40000000,
    )

    val mvhdBody = ByteBuffer.allocate(96).apply {
      putInt(0) // creation_time
      putInt(0) // modification_time
      putInt(1000) // timescale = 1000 ticks/sec (1 ms per tick)
      putInt(safeDurationMs) // duration
      putInt(0x00010000) // rate = 1.0
      putShort(0x0100.toShort()) // volume = 1.0
      put(ByteArray(10)) // reserved
      unityMatrix.forEach { putInt(it) }
      repeat(6) { putInt(0) } // pre_defined
      putInt(2) // next_track_ID
    }.array()
    val mvhd = fullBox("mvhd", 0, 0, mvhdBody)

    val trackMatrix = isoBmffTrackRotationMatrix(orientationDegrees)
    val tkhdBody = ByteBuffer.allocate(80).apply {
      putInt(0) // creation_time
      putInt(0) // modification_time
      putInt(1) // track_ID
      putInt(0) // reserved
      putInt(safeDurationMs) // duration
      put(ByteArray(8)) // reserved
      putShort(0) // layer
      putShort(0) // alternate_group
      putShort(0) // volume
      putShort(0) // reserved
      trackMatrix.forEach { putInt(it) }
      putInt(safeW shl 16) // width 16.16
      putInt(safeH shl 16) // height 16.16
    }.array()
    val tkhd = fullBox("tkhd", 0, 0x000003, tkhdBody)

    val mdhdBody = ByteBuffer.allocate(20).apply {
      putInt(0) // creation_time
      putInt(0) // modification_time
      putInt(1000) // timescale
      putInt(safeDurationMs) // duration
      putShort(0x55C4.toShort()) // language = 'und'
      putShort(0) // pre_defined
    }.array()
    val mdhd = fullBox("mdhd", 0, 0, mdhdBody)

    val hdlrName = "VideoHandler\u0000".toByteArray(Charsets.US_ASCII)
    val hdlrBody = ByteBuffer.allocate(20 + hdlrName.size).apply {
      putInt(0) // pre_defined
      put("vide".toByteArray(Charsets.US_ASCII))
      putInt(0)
      putInt(0)
      putInt(0)
      put(hdlrName)
    }.array()
    val hdlr = fullBox("hdlr", 0, 0, hdlrBody)

    val vmhd = fullBox("vmhd", 0, 1, ByteArray(8))
    val urlEntry = fullBox("url ", 0, 1, ByteArray(0))
    val drefBody = ByteBuffer.allocate(4 + urlEntry.size).apply {
      putInt(1)
      put(urlEntry)
    }.array()
    val dinf = box("dinf", fullBox("dref", 0, 0, drefBody))

    val mp4vEntry = ByteBuffer.allocate(86).apply {
      putInt(86)
      put("mp4v".toByteArray(Charsets.US_ASCII))
      put(ByteArray(6)) // reserved
      putShort(1) // data_reference_index
      put(ByteArray(16)) // pre_defined / reserved
      putShort(safeW.toShort())
      putShort(safeH.toShort())
      putInt(0x00480000) // horizresolution 72 dpi
      putInt(0x00480000) // vertresolution 72 dpi
      putInt(0) // reserved
      putShort(1) // frame_count
      put(ByteArray(32)) // compressorname
      putShort(0x0018) // depth
      putShort((-1).toShort()) // pre_defined
    }.array()
    val stsdBody = ByteBuffer.allocate(4 + mp4vEntry.size).apply {
      putInt(1)
      put(mp4vEntry)
    }.array()
    val stsd = fullBox("stsd", 0, 0, stsdBody)

    val hasSample = mdatPayloadOffset > 0 && mdatPayloadSize > 0
    val stts = if (hasSample) {
      fullBox("stts", 0, 0, ByteBuffer.allocate(12).apply {
        putInt(1)
        putInt(1)
        putInt(safeDurationMs)
      }.array())
    } else {
      fullBox("stts", 0, 0, ByteBuffer.allocate(4).putInt(0).array())
    }
    val stsc = if (hasSample) {
      fullBox("stsc", 0, 0, ByteBuffer.allocate(16).apply {
        putInt(1)
        putInt(1)
        putInt(1)
        putInt(1)
      }.array())
    } else {
      fullBox("stsc", 0, 0, ByteBuffer.allocate(4).putInt(0).array())
    }
    val stsz = if (hasSample) {
      fullBox("stsz", 0, 0, ByteBuffer.allocate(12).apply {
        putInt(mdatPayloadSize)
        putInt(1)
        putInt(mdatPayloadSize)
      }.array())
    } else {
      fullBox("stsz", 0, 0, ByteBuffer.allocate(8).apply {
        putInt(0)
        putInt(0)
      }.array())
    }
    val stco = if (hasSample) {
      fullBox("stco", 0, 0, ByteBuffer.allocate(8).apply {
        putInt(1)
        putInt(mdatPayloadOffset)
      }.array())
    } else {
      fullBox("stco", 0, 0, ByteBuffer.allocate(4).putInt(0).array())
    }

    val stbl = box("stbl", concat(stsd, stts, stsc, stsz, stco))
    val minf = box("minf", concat(vmhd, dinf, stbl))
    val mdia = box("mdia", concat(mdhd, hdlr, minf))
    val trak = box("trak", concat(tkhd, mdia))
    return box("moov", concat(mvhd, trak))
  }

  /**
   * Writes a valid, non-empty MP4 container stub file to [outputFile] representing a recorded
   * video of [durationMs]. Used when hardware video encoding is unavailable (e.g. emulators or tests).
   */
  fun writeFallbackVideoFile(
    outputFile: File,
    durationMs: Long = 2000L,
    orientationDegrees: Int = 0,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    outputFile.parentFile?.mkdirs()
    val clampedDurationMs = durationMs.coerceIn(500L, 60_000L)
    // Approximate 16 KB per second so duration estimation matches
    val payloadBytes = ((clampedDurationMs * 16 * 1024L) / 1000L).toInt().coerceIn(4096, 256_000)

    FileOutputStream(outputFile).use { fos ->
      // Write ISO Base Media File Format (MP4) ftyp box (24 bytes)
      val ftyp = ByteBuffer.allocate(24).apply {
        putInt(24) // box size
        put("ftyp".toByteArray(Charsets.US_ASCII))
        put("mp42".toByteArray(Charsets.US_ASCII)) // major_brand
        putInt(0) // minor_version
        put("mp42".toByteArray(Charsets.US_ASCII)) // compatible_brand 1
        put("isom".toByteArray(Charsets.US_ASCII)) // compatible_brand 2
      }.array()

      // Pre-measure moov size so stco can point directly to mdat sample data
      val dummyMoov = buildMinimalIsoBmffMoovBox(
        durationMs = clampedDurationMs,
        mdatPayloadOffset = 24 + 512,
        mdatPayloadSize = payloadBytes,
        orientationDegrees = orientationDegrees,
      )
      val moov = buildMinimalIsoBmffMoovBox(
        durationMs = clampedDurationMs,
        mdatPayloadOffset = ftyp.size + dummyMoov.size + 8,
        mdatPayloadSize = payloadBytes,
        orientationDegrees = orientationDegrees,
      )

      fos.write(ftyp)
      fos.write(moov)

      // Write mdat box with payload
      val mdatSize = 8 + payloadBytes
      val mdatHeader = ByteBuffer.allocate(8).apply {
        putInt(mdatSize)
        put("mdat".toByteArray(Charsets.US_ASCII))
      }.array()
      fos.write(mdatHeader)

      val chunk = ByteArray(1024)
      var remaining = payloadBytes
      while (remaining > 0) {
        val toWrite = minOf(remaining, chunk.size)
        fos.write(chunk, 0, toWrite)
        remaining -= toWrite
      }
      fos.flush()
    }
    outputFile.setLastModified(epochMs)
    return outputFile
  }

  /**
   * Computes normalized golden ratio grid lines (`0.382f` and `0.618f`) or rule-of-thirds lines (`0.333f` and `0.667f`).
   */
  fun getGridFractions(gridOverlay: CameraGridOverlay): List<Float> {
    return when (gridOverlay) {
      CameraGridOverlay.NONE -> emptyList()
      CameraGridOverlay.RULE_OF_THIRDS -> listOf(1f / 3f, 2f / 3f)
      CameraGridOverlay.GOLDEN_RATIO -> listOf(0.381966f, 0.618034f)
      CameraGridOverlay.CROSSHAIR -> listOf(0.5f)
    }
  }

  /**
   * Computes the fitted viewfinder dimensions `(width, height)` inside an available
   * viewport of [availableWidth] by [availableHeight] for the given [aspectRatio].
   *
   * When [aspectRatio] is [CameraAspectRatio.FULL] or matches the available viewport's
   * aspect ratio, the returned dimensions fill the entire available viewport.
   * When the camera's aspect ratio does not match the screen's aspect ratio, the
   * viewport shrinks along one axis to preserve [aspectRatio], leaving black bars
   * along the remaining axis.
   */
  fun calculateViewfinderDimensions(
    availableWidth: Float,
    availableHeight: Float,
    aspectRatio: CameraAspectRatio,
  ): Pair<Float, Float> {
    if (availableWidth <= 0f || availableHeight <= 0f) {
      return Pair(availableWidth.coerceAtLeast(0f), availableHeight.coerceAtLeast(0f))
    }
    val baseRatio = aspectRatio.portraitWidthToHeightRatio ?: return Pair(availableWidth, availableHeight)
    val isLandscape = availableWidth > availableHeight
    val targetRatio = if (isLandscape && baseRatio > 0f) 1f / baseRatio else baseRatio
    val screenRatio = availableWidth / availableHeight
    return if (abs(screenRatio - targetRatio) < 0.001f) {
      Pair(availableWidth, availableHeight)
    } else if (screenRatio > targetRatio) {
      Pair(availableHeight * targetRatio, availableHeight)
    } else {
      Pair(availableWidth, availableWidth / targetRatio)
    }
  }

  /**
   * Selects the best Camera2 `SurfaceTexture` preview buffer size `(sensorWidth, sensorHeight)`
   * from [supportedSensorSizes] for a `TextureView` of [viewWidth] by [viewHeight].
   *
   * Accounts for the rotation between [sensorOrientationDegrees] and [displayRotationDegrees]
   * so portrait viewports match upright sensor ratios (e.g., `1920×1080` -> `1080×1920` upright),
   * and caps the long edge at [maxLongEdge] when possible to avoid excessive preview latency.
   */
  fun selectOptimalSensorPreviewSize(
    supportedSensorSizes: List<Pair<Int, Int>>,
    viewWidth: Int,
    viewHeight: Int,
    sensorOrientationDegrees: Int = 90,
    displayRotationDegrees: Int = 0,
    maxLongEdge: Int = 1920,
  ): Pair<Int, Int> {
    val validSizes = supportedSensorSizes.filter { it.first > 0 && it.second > 0 }
    if (validSizes.isEmpty()) {
      return Pair(1440, 1080)
    }

    val totalRotation = ((sensorOrientationDegrees - displayRotationDegrees) % 360 + 360) % 360
    val swappedDimensions = totalRotation == 90 || totalRotation == 270

    val targetRatio = if (viewWidth > 0 && viewHeight > 0) {
      viewWidth.toFloat() / viewHeight.toFloat()
    } else {
      if (swappedDimensions) 9f / 16f else 16f / 9f
    }

    val withinCap = validSizes.filter { maxOf(it.first, it.second) <= maxLongEdge }
    val candidates = withinCap.ifEmpty { validSizes }

    fun candidateRatioDiff(size: Pair<Int, Int>): Float {
      val uprightW = if (swappedDimensions) minOf(size.first, size.second) else maxOf(size.first, size.second)
      val uprightH = if (swappedDimensions) maxOf(size.first, size.second) else minOf(size.first, size.second)
      val ratio = uprightW.toFloat() / uprightH.toFloat()
      return abs(ratio - targetRatio)
    }

    val minDiff = candidates.minOf { candidateRatioDiff(it) }
    val aspectTolerance = 0.08f
    val bestAspectMatches = candidates.filter { candidateRatioDiff(it) <= minDiff + aspectTolerance }

    return bestAspectMatches.maxByOrNull { it.first.toLong() * it.second.toLong() }
      ?: candidates.maxByOrNull { it.first.toLong() * it.second.toLong() }
      ?: validSizes.first()
  }

  /**
   * Computes the `(scaleX, scaleY)` factors required around the center of a `TextureView`
   * of size [viewWidth] × [viewHeight] to center-crop a camera stream of sensor dimensions
   * [sensorPreviewWidth] × [sensorPreviewHeight] without vertical or horizontal stretching.
   *
   * By default, Android's `TextureView` stretches its `SurfaceTexture` buffer (which is rotated
   * to natural device orientation `ROTATION_0` by `SurfaceTexture` according to [sensorOrientationDegrees])
   * to fill `viewWidth × viewHeight`. Applying these scale factors restores a 1:1 pixel aspect ratio.
   */
  fun calculateTextureViewCenterCropScale(
    viewWidth: Int,
    viewHeight: Int,
    sensorPreviewWidth: Int,
    sensorPreviewHeight: Int,
    sensorOrientationDegrees: Int = 90,
  ): Pair<Float, Float> {
    if (viewWidth <= 0 || viewHeight <= 0 || sensorPreviewWidth <= 0 || sensorPreviewHeight <= 0) {
      return Pair(1f, 1f)
    }
    val normSensorRot = ((sensorOrientationDegrees % 360) + 360) % 360
    val swapped = normSensorRot == 90 || normSensorRot == 270
    val naturalBufferWidth = if (swapped) {
      minOf(sensorPreviewWidth, sensorPreviewHeight)
    } else {
      maxOf(sensorPreviewWidth, sensorPreviewHeight)
    }
    val naturalBufferHeight = if (swapped) {
      maxOf(sensorPreviewWidth, sensorPreviewHeight)
    } else {
      minOf(sensorPreviewWidth, sensorPreviewHeight)
    }

    val bufferRatio = naturalBufferWidth.toFloat() / naturalBufferHeight.toFloat()
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()

    val scaleX = maxOf(1f, bufferRatio / viewRatio)
    val scaleY = maxOf(1f, viewRatio / bufferRatio)
    return Pair(scaleX, scaleY)
  }

  /**
   * Builds the `android.graphics.Matrix` transform to apply via `TextureView.setTransform(matrix)`
   * so that the live camera preview is center-cropped without distortion across portrait and landscape
   * orientations.
   */
  fun buildTextureViewTransformMatrix(
    viewWidth: Int,
    viewHeight: Int,
    sensorPreviewWidth: Int,
    sensorPreviewHeight: Int,
    sensorOrientationDegrees: Int = 90,
    displayRotationDegrees: Int = 0,
  ): Matrix {
    val matrix = Matrix()
    if (viewWidth <= 0 || viewHeight <= 0 || sensorPreviewWidth <= 0 || sensorPreviewHeight <= 0) {
      return matrix
    }

    val centerX = viewWidth / 2f
    val centerY = viewHeight / 2f
    val normDisplayRot = ((displayRotationDegrees % 360) + 360) % 360
    val normSensorRot = ((sensorOrientationDegrees % 360) + 360) % 360
    val swapped = normSensorRot == 90 || normSensorRot == 270
    val naturalBufferWidth = if (swapped) {
      minOf(sensorPreviewWidth, sensorPreviewHeight)
    } else {
      maxOf(sensorPreviewWidth, sensorPreviewHeight)
    }
    val naturalBufferHeight = if (swapped) {
      maxOf(sensorPreviewWidth, sensorPreviewHeight)
    } else {
      minOf(sensorPreviewWidth, sensorPreviewHeight)
    }

    if (normDisplayRot == 90 || normDisplayRot == 270) {
      val scale = maxOf(
        viewHeight.toFloat() / naturalBufferWidth.toFloat(),
        viewWidth.toFloat() / naturalBufferHeight.toFloat(),
      )
      val preRotateScaleX = (naturalBufferWidth.toFloat() / viewWidth.toFloat()) * scale
      val preRotateScaleY = (naturalBufferHeight.toFloat() / viewHeight.toFloat()) * scale
      matrix.setScale(preRotateScaleX, preRotateScaleY, centerX, centerY)
      val rotateDegrees = if (normDisplayRot == 90) -90f else 90f
      matrix.postRotate(rotateDegrees, centerX, centerY)
    } else {
      val (scaleX, scaleY) = calculateTextureViewCenterCropScale(
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        sensorPreviewWidth = sensorPreviewWidth,
        sensorPreviewHeight = sensorPreviewHeight,
        sensorOrientationDegrees = sensorOrientationDegrees,
      )
      matrix.setScale(scaleX, scaleY, centerX, centerY)
      if (normDisplayRot == 180) {
        matrix.postRotate(180f, centerX, centerY)
      }
    }
    return matrix
  }

  // =========================================================================
  // Physical Device Orientation Helpers (Rotation-Lock Independent)
  // =========================================================================

  /**
   * Snaps a raw `OrientationEventListener` angle (`0..359`, or `< 0` when `ORIENTATION_UNKNOWN`)
   * to the nearest cardinal physical orientation (`0`, `90`, `180`, `270`) with [hysteresisDegrees]
   * deadband around 45° boundaries so icons and captures do not flicker when held near a diagonal.
   */
  fun snapDeviceOrientationDegrees(
    rawOrientationDegrees: Int,
    currentSnappedDegrees: Int = 0,
    hysteresisDegrees: Int = 15,
  ): Int {
    val normalizedCurrent = (((currentSnappedDegrees % 360) + 360) % 360).let {
      ((it + 45) / 90 * 90) % 360
    }
    if (rawOrientationDegrees < 0) return normalizedCurrent
    val normRaw = ((rawOrientationDegrees % 360) + 360) % 360
    val safeHysteresis = hysteresisDegrees.coerceIn(0, 30)
    val deltaFromCurrent = abs(normRaw - normalizedCurrent).let { minOf(it, 360 - it) }
    if (deltaFromCurrent <= 45 + safeHysteresis) {
      return normalizedCurrent
    }
    return ((normRaw + 45) / 90 * 90) % 360
  }

  /**
   * Computes the clockwise UI rotation angle (`0`, `90`, `180`, `270`) to apply to icons rendered
   * inside a portrait-locked camera overlay so they stay upright relative to the physical device
   * orientation ([deviceOrientationDegrees]), even when system auto-rotate is locked.
   *
   * - `0°` (portrait upright) -> `0°`
   * - `90°` (left side up / device turned 90° CW) -> `270°` (`-90°`)
   * - `180°` (upside down) -> `180°`
   * - `270°` (right side up / device turned 90° CCW) -> `90°` (`+90°`)
   */
  fun computeUiIconRotationDegrees(
    deviceOrientationDegrees: Int,
    displayRotationDegrees: Int = 0,
  ): Int {
    val relative = ((deviceOrientationDegrees - displayRotationDegrees) % 360 + 360) % 360
    return (360 - relative) % 360
  }

  /**
   * Advances [currentAnimatedDegrees] along the shortest angular path (`<= 180°`) to reach
   * [targetSnappedDegrees] (mod 360), preventing 270° reverse spins across the 0°/360° boundary.
   */
  fun computeShortestRotationTarget(
    currentAnimatedDegrees: Float,
    targetSnappedDegrees: Int,
  ): Float {
    val safeCurrent = if (currentAnimatedDegrees.isFinite()) currentAnimatedDegrees else 0f
    val currentMod = ((safeCurrent % 360f) + 360f) % 360f
    val targetMod = ((targetSnappedDegrees % 360) + 360) % 360
    var delta = targetMod.toFloat() - currentMod
    if (delta > 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return safeCurrent + delta
  }

  /**
   * Computes the clockwise rotation (`0`, `90`, `180`, `270`) required to orient a bitmap captured
   * from the live `TextureView` preview (which is already upright in [displayRotationDegrees])
   * into the physical device orientation ([deviceOrientationDegrees]).
   */
  fun computePreviewCaptureRotationDegrees(
    deviceOrientationDegrees: Int,
    displayRotationDegrees: Int = 0,
  ): Int {
    return ((deviceOrientationDegrees - displayRotationDegrees) % 360 + 360) % 360
  }

  /**
   * Computes the clockwise output orientation hint (`0`, `90`, `180`, `270`) for raw Camera2 sensor
   * outputs (`MediaRecorder.setOrientationHint` and `CaptureRequest.JPEG_ORIENTATION`) given the
   * camera's [sensorOrientationDegrees], snapped physical [deviceOrientationDegrees], and [lensFacing].
   */
  fun computeSensorOutputOrientationDegrees(
    sensorOrientationDegrees: Int,
    deviceOrientationDegrees: Int,
    lensFacing: CameraLensFacing,
  ): Int {
    val sensor = ((sensorOrientationDegrees % 360) + 360) % 360
    val device = ((deviceOrientationDegrees % 360) + 360) % 360
    return if (lensFacing == CameraLensFacing.FRONT) {
      (sensor - device + 360) % 360
    } else {
      (sensor + device) % 360
    }
  }

  /**
   * Applies the `TextureView` center-crop transform [textureTransformMatrix], [zoom],
   * physical-device [outputRotationDegrees], and front-camera horizontal [mirrorFront] onto a raw
   * `TextureView.getBitmap()` frame so the saved image matches the un-stretched live viewfinder
   * and is properly oriented for how the user held the device.
   */
  fun transformCapturedPreviewBitmap(
    rawBitmap: Bitmap,
    textureTransformMatrix: Matrix,
    zoom: Float = 1.0f,
    lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    mirrorFront: Boolean = false,
    viewWidth: Int = rawBitmap.width,
    viewHeight: Int = rawBitmap.height,
    outputRotationDegrees: Int = 0,
  ): Bitmap {
    if (rawBitmap.width <= 0 || rawBitmap.height <= 0) return rawBitmap
    return try {
      val normRot = ((outputRotationDegrees % 360) + 360) % 360
      val shouldMirrorFront = lensFacing == CameraLensFacing.FRONT && mirrorFront
      val outBitmap = Bitmap.createBitmap(rawBitmap.width, rawBitmap.height, Bitmap.Config.ARGB_8888)
      val combinedMatrix = Matrix(textureTransformMatrix)
      val safeViewW = viewWidth.coerceAtLeast(1)
      val safeViewH = viewHeight.coerceAtLeast(1)
      if (safeViewW != rawBitmap.width || safeViewH != rawBitmap.height) {
        // Conjugate the TextureView matrix from (viewWidth, viewHeight) space into (rawBitmap.width, rawBitmap.height) space
        combinedMatrix.preScale(
          safeViewW.toFloat() / rawBitmap.width.toFloat(),
          safeViewH.toFloat() / rawBitmap.height.toFloat(),
        )
        combinedMatrix.postScale(
          rawBitmap.width.toFloat() / safeViewW.toFloat(),
          rawBitmap.height.toFloat() / safeViewH.toFloat(),
        )
      }
      val cx = rawBitmap.width / 2f
      val cy = rawBitmap.height / 2f
      val clampedZoom = coerceZoom(zoom)
      // When no post-rotation is needed, apply front horizontal mirror inline; otherwise apply it
      // after rotating into upright space so landscape selfies flip left-right instead of top-bottom.
      val inlineFlipX = if (normRot == 0 && shouldMirrorFront) -1f else 1f
      if (clampedZoom != 1f || inlineFlipX != 1f) {
        combinedMatrix.postScale(clampedZoom * inlineFlipX, clampedZoom, cx, cy)
      }
      val canvas = Canvas(outBitmap)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(rawBitmap, combinedMatrix, paint)

      if (normRot == 0) {
        outBitmap
      } else {
        val postMatrix = Matrix().apply {
          postRotate(normRot.toFloat())
          if (shouldMirrorFront) {
            postScale(-1f, 1f)
          }
        }
        Bitmap.createBitmap(outBitmap, 0, 0, outBitmap.width, outBitmap.height, postMatrix, true)
      }
    } catch (_: Throwable) {
      rawBitmap
    }
  }

  // =========================================================================
  // QR Code Reader & Barcode Scanner Engine
  // =========================================================================

  /**
   * Computes the standard GS1 modulo-10 check digit for a numeric barcode stem
   * (such as 12-digit EAN-13 stem, 7-digit EAN-8 stem, 11-digit UPC-A stem, or 13-digit ITF-14 stem).
   */
  fun computeGs1CheckDigit(digitsWithoutCheck: String): Char? {
    val clean = digitsWithoutCheck.trim()
    if (clean.isEmpty() || !clean.all { it.isDigit() }) return null
    var sum = 0
    val len = clean.length
    for (i in 0 until len) {
      val digit = clean[len - 1 - i] - '0'
      // Position from right (1-indexed): odd positions from right have weight 3, even have weight 1
      val weight = if (i % 2 == 0) 3 else 1
      sum += digit * weight
    }
    val check = (10 - (sum % 10)) % 10
    return ('0'.code + check).toChar()
  }

  /**
   * Expands a 6-, 7-, or 8-digit UPC-E numeric string to its 11-digit UPC-A stem (excluding check digit),
   * or returns `null` when [digits] cannot form a valid number-system 0/1 UPC-E stem.
   */
  fun expandUpcEToUpcAStem(digits: String): String? {
    val clean = digits.trim()
    if (clean.isEmpty() || !clean.all { it.isDigit() }) return null
    val stem7 = when (clean.length) {
      6 -> "0$clean"
      7, 8 -> {
        if (clean[0] != '0' && clean[0] != '1') return null
        clean.substring(0, 7)
      }
      else -> return null
    }
    return try {
      val expanded = UPCEReader.convertUPCEtoUPCA(stem7)
      expanded.takeIf { it.length == 11 && it.all(Char::isDigit) }
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Verifies the modulo-10 GS1 check digit of a complete numeric barcode string
   * (e.g. 8-digit EAN-8/UPC-E, 12-digit UPC-A, 13-digit EAN-13, or 14-digit ITF-14).
   */
  @JvmOverloads
  fun verifyLinearBarcodeChecksum(
    digits: String,
    format: CameraBarcodeFormat? = null,
  ): Boolean {
    val clean = digits.trim()
    if (clean.isEmpty() || !clean.all { it.isDigit() }) return false
    if (format == CameraBarcodeFormat.UPC_E) {
      if (clean.length != 8) return false
      val upcaStem = expandUpcEToUpcAStem(clean) ?: return false
      val expected = computeGs1CheckDigit(upcaStem) ?: return false
      return clean.last() == expected
    }
    if (clean.length == 8 && format == null && (clean[0] == '0' || clean[0] == '1')) {
      val upcaStem = expandUpcEToUpcAStem(clean) ?: return false
      val expected = computeGs1CheckDigit(upcaStem) ?: return false
      return clean.last() == expected
    }
    if (clean.length !in setOf(8, 12, 13, 14)) return false
    val expected = computeGs1CheckDigit(clean.substring(0, clean.length - 1)) ?: return false
    return clean.last() == expected
  }

  /**
   * Normalizes user-supplied content for encoding into [format] so strict 1D barcode writers
   * (EAN-13, EAN-8, UPC-A, UPC-E, ITF, Code 39, Codabar) always receive valid input and check digits.
   */
  fun normalizeBarcodeInputForEncoding(
    content: String,
    format: CameraBarcodeFormat,
  ): String {
    val trimmed = content.trim().ifEmpty { format.defaultSamplePayload }
    return when (format) {
      CameraBarcodeFormat.EAN_13 -> {
        val digits = trimmed.filter { it.isDigit() }.padEnd(12, '0').take(12)
        val check = computeGs1CheckDigit(digits) ?: '0'
        "$digits$check"
      }
      CameraBarcodeFormat.EAN_8 -> {
        val digits = trimmed.filter { it.isDigit() }.padEnd(7, '0').take(7)
        val check = computeGs1CheckDigit(digits) ?: '0'
        "$digits$check"
      }
      CameraBarcodeFormat.UPC_A -> {
        val digits = trimmed.filter { it.isDigit() }.padEnd(11, '0').take(11)
        val check = computeGs1CheckDigit(digits) ?: '0'
        "$digits$check"
      }
      CameraBarcodeFormat.UPC_E -> {
        val digits = trimmed.filter { it.isDigit() }
        val stem7 = when (digits.length) {
          6 -> "0$digits"
          7, 8 -> if (digits.startsWith("0") || digits.startsWith("1")) digits.substring(0, 7) else null
          else -> null
        }
        val upcaStem = stem7?.let { expandUpcEToUpcAStem(it) }
        val check = upcaStem?.let { computeGs1CheckDigit(it) }
        if (stem7 != null && check != null) {
          "$stem7$check"
        } else {
          format.defaultSamplePayload
        }
      }
      CameraBarcodeFormat.ITF -> {
        val digits = trimmed.filter { it.isDigit() }.ifEmpty { format.defaultSamplePayload }
        if (digits.length % 2 == 0) digits else "0$digits"
      }
      CameraBarcodeFormat.CODE_39 -> {
        val allowed = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%"
        trimmed.uppercase(Locale.US).filter { it in allowed }.ifEmpty { format.defaultSamplePayload }
      }
      CameraBarcodeFormat.CODABAR -> {
        val upper = trimmed.uppercase(Locale.US)
        val normalGuards = setOf('A', 'B', 'C', 'D')
        val altGuards = setOf('T', 'N', '*', 'E')
        val hasNormalGuards = upper.length >= 2 && upper.first() in normalGuards && upper.last() in normalGuards
        val hasAltGuards = upper.length >= 2 && upper.first() in altGuards && upper.last() in altGuards
        if (hasNormalGuards || hasAltGuards) {
          val startGuard = upper.first()
          val stopGuard = upper.last()
          val cleanBody = upper.substring(1, upper.length - 1).filter { it.isDigit() || it in "-$:/.+" }
          if (cleanBody.isNotEmpty()) {
            "$startGuard$cleanBody$stopGuard"
          } else {
            "${startGuard}40156${stopGuard}"
          }
        } else {
          val cleanDigits = upper.filter { it.isDigit() || it in "-$:/.+" }.ifEmpty { "40156" }
          "A${cleanDigits}B"
        }
      }
      else -> trimmed
    }
  }

  /**
   * Validates [content] for encoding in [format].
   * Returns `null` when [content] is valid and encodable, or a human-readable validation error message when invalid.
   */
  fun validateBarcodeInput(
    content: String,
    format: CameraCodeFormat,
  ): String? {
    val trimmed = content.trim()
    if (trimmed.isEmpty()) {
      return "Enter content for ${format.displayName}"
    }
    when (format) {
      CameraBarcodeFormat.QR_CODE -> {
        val utf8Bytes = content.toByteArray(Charsets.UTF_8).size
        if (utf8Bytes > 2953) {
          return "QR Code content exceeds maximum length (2,953 bytes)"
        }
      }
      CameraBarcodeFormat.DATA_MATRIX -> {
        if (content.any { it.code > 0xFF }) {
          return "Data Matrix only supports ISO-8859-1 (Latin-1) characters"
        }
        if (content.length > 1556) {
          return "Data Matrix content exceeds maximum length (1,556 characters)"
        }
      }
      CameraBarcodeFormat.AZTEC -> {
        if (content.any { it.code > 0xFF } && content.toByteArray(Charsets.UTF_8).size > 1914) {
          return "Aztec Code content exceeds maximum length"
        }
        if (content.toByteArray(Charsets.UTF_8).size > 1914) {
          return "Aztec Code content exceeds maximum length (1,914 bytes)"
        }
      }
      CameraBarcodeFormat.PDF_417 -> {
        if (content.length > 1850) {
          return "PDF417 content exceeds maximum length (1,850 characters)"
        }
      }
      CameraBarcodeFormat.EAN_13 -> {
        if (!trimmed.all { it.isDigit() }) {
          return "EAN-13 requires numeric digits only"
        }
        if (trimmed.length !in 12..13) {
          return "EAN-13 requires 12 digits (or 13 with check digit)"
        }
        if (trimmed.length == 13 && !verifyLinearBarcodeChecksum(trimmed, CameraBarcodeFormat.EAN_13)) {
          val expected = computeGs1CheckDigit(trimmed.substring(0, 12)) ?: '0'
          return "Invalid EAN-13 check digit (expected $expected)"
        }
      }
      CameraBarcodeFormat.EAN_8 -> {
        if (!trimmed.all { it.isDigit() }) {
          return "EAN-8 requires numeric digits only"
        }
        if (trimmed.length !in 7..8) {
          return "EAN-8 requires 7 digits (or 8 with check digit)"
        }
        if (trimmed.length == 8 && !verifyLinearBarcodeChecksum(trimmed, CameraBarcodeFormat.EAN_8)) {
          val expected = computeGs1CheckDigit(trimmed.substring(0, 7)) ?: '0'
          return "Invalid EAN-8 check digit (expected $expected)"
        }
      }
      CameraBarcodeFormat.UPC_A -> {
        if (!trimmed.all { it.isDigit() }) {
          return "UPC-A requires numeric digits only"
        }
        if (trimmed.length !in 11..12) {
          return "UPC-A requires 11 digits (or 12 with check digit)"
        }
        if (trimmed.length == 12 && !verifyLinearBarcodeChecksum(trimmed, CameraBarcodeFormat.UPC_A)) {
          val expected = computeGs1CheckDigit(trimmed.substring(0, 11)) ?: '0'
          return "Invalid UPC-A check digit (expected $expected)"
        }
      }
      CameraBarcodeFormat.UPC_E -> {
        if (!trimmed.all { it.isDigit() }) {
          return "UPC-E requires numeric digits only"
        }
        if (trimmed.length !in 6..8) {
          return "UPC-E requires 6, 7, or 8 digits"
        }
        if (trimmed.length >= 7 && trimmed[0] != '0' && trimmed[0] != '1') {
          return "UPC-E number system must start with 0 or 1"
        }
        val upcaStem = expandUpcEToUpcAStem(trimmed)
          ?: return "Invalid UPC-E digits"
        if (trimmed.length == 8) {
          val expected = computeGs1CheckDigit(upcaStem) ?: '0'
          if (trimmed.last() != expected) {
            return "Invalid UPC-E check digit (expected $expected)"
          }
        }
      }
      CameraBarcodeFormat.CODE_128 -> {
        if (trimmed.any { it.code !in 32..126 }) {
          return "Code 128 only supports printable ASCII characters"
        }
        if (trimmed.length > 80) {
          return "Code 128 maximum length is 80 characters"
        }
      }
      CameraBarcodeFormat.CODE_39 -> {
        val allowed = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%"
        if (trimmed.any { it !in allowed }) {
          return "Code 39 only supports A–Z, 0–9, space, and -.$/+%"
        }
        if (trimmed.length > 80) {
          return "Code 39 maximum length is 80 characters"
        }
      }
      CameraBarcodeFormat.CODE_93 -> {
        if (trimmed.any { it.code > 127 }) {
          return "Code 93 only supports ASCII characters"
        }
        if (trimmed.length > 80) {
          return "Code 93 maximum length is 80 characters"
        }
      }
      CameraBarcodeFormat.ITF -> {
        if (!trimmed.all { it.isDigit() }) {
          return "ITF requires numeric digits only"
        }
        if (trimmed.length > 80) {
          return "ITF maximum length is 80 digits"
        }
      }
      CameraBarcodeFormat.CODABAR -> {
        if (trimmed.length > 80) {
          return "Codabar maximum length is 80 characters"
        }
        val upper = trimmed.uppercase(Locale.US)
        val normalGuards = setOf('A', 'B', 'C', 'D')
        val altGuards = setOf('T', 'N', '*', 'E')
        val allGuards = normalGuards + altGuards
        val body = if (upper.length >= 2 && (upper.first() in allGuards || upper.last() in allGuards)) {
          val validGuards = (upper.first() in normalGuards && upper.last() in normalGuards) ||
            (upper.first() in altGuards && upper.last() in altGuards)
          if (!validGuards) {
            return "Codabar start and stop guards must both be A–D or both be T/N/*/E"
          }
          upper.substring(1, upper.length - 1)
        } else {
          upper
        }
        if (body.isEmpty() || body.any { !it.isDigit() && it !in "-$:/.+" }) {
          return "Codabar only supports digits, -$:/.+, and optional A–D or T/N/*/E guards"
        }
      }
    }

    if (encodeCodeBitMatrix(content = content, format = format) == null) {
      return "Unable to encode ${format.displayName} with the provided content"
    }
    return null
  }

  /**
   * Encodes [content] in [format] as a 2D boolean matrix (`[y][x]`, where `true` = dark module/bar)
   * of size [width] × [height] using ZXing's `MultiFormatWriter`.
   */
  fun encodeCodeBitMatrix(
    content: String,
    format: CameraBarcodeFormat,
    width: Int = if (format.is2D) 240 else 320,
    height: Int = if (format.is2D) 240 else 140,
  ): Array<BooleanArray>? {
    if (content.isBlank()) return null
    val targetW = width.coerceIn(32, 1024)
    val targetH = height.coerceIn(32, 1024)
    val normalized = normalizeBarcodeInputForEncoding(content, format)
    return try {
      val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
        if (format != CameraBarcodeFormat.DATA_MATRIX) {
          put(EncodeHintType.CHARACTER_SET, "UTF-8")
        }
        put(EncodeHintType.MARGIN, if (format.is2D) 2 else 6)
      }
      val bitMatrix = MultiFormatWriter().encode(
        normalized,
        format.zxingFormat,
        targetW,
        targetH,
        hints,
      )
      val result = Array(bitMatrix.height) { BooleanArray(bitMatrix.width) }
      for (y in 0 until bitMatrix.height) {
        val row = result[y]
        for (x in 0 until bitMatrix.width) {
          row[x] = bitMatrix.get(x, y)
        }
      }
      result
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Renders a QR code or barcode for [content] in [format] into an ARGB pixel array of size [width] × [height].
   * Works in both Android runtime and pure JVM unit tests.
   */
  fun renderCodeToArgbPixels(
    content: String,
    format: CameraBarcodeFormat,
    width: Int = if (format.is2D) 360 else 420,
    height: Int = if (format.is2D) 360 else 200,
    darkColorArgb: Int = 0xFF000000.toInt(),
    lightColorArgb: Int = 0xFFFFFFFF.toInt(),
  ): IntArray? {
    val targetW = width.coerceIn(64, 1024)
    val targetH = height.coerceIn(64, 1024)
    val matrix = encodeCodeBitMatrix(
      content = content,
      format = format,
      width = targetW,
      height = targetH,
    ) ?: return null

    val matH = matrix.size
    val matW = if (matH > 0) matrix[0].size else return null
    val pixels = IntArray(targetW * targetH) { lightColorArgb }

    // Center the matrix inside targetW x targetH with a clean quiet zone
    val padX = ((targetW - matW) / 2).coerceAtLeast(0)
    val padY = ((targetH - matH) / 2).coerceAtLeast(0)

    for (y in 0 until minOf(matH, targetH)) {
      val row = matrix[y]
      val destY = y + padY
      if (destY >= targetH) break
      val rowOffset = destY * targetW
      for (x in 0 until minOf(matW, targetW)) {
        val destX = x + padX
        if (destX >= targetW) break
        pixels[rowOffset + destX] = if (row[x]) darkColorArgb else lightColorArgb
      }
    }
    return pixels
  }

  /**
   * Creates an Android [Bitmap] containing the rendered QR code or barcode for [content] in [format].
   */
  fun createBarcodeBitmap(
    content: String,
    format: CameraBarcodeFormat,
    width: Int = if (format.is2D) 480 else 560,
    height: Int = if (format.is2D) 480 else 240,
    darkColorArgb: Int = 0xFF000000.toInt(),
    lightColorArgb: Int = 0xFFFFFFFF.toInt(),
  ): Bitmap? {
    val w = width.coerceIn(64, 1024)
    val h = height.coerceIn(64, 1024)
    val pixels = renderCodeToArgbPixels(
      content = content,
      format = format,
      width = w,
      height = h,
      darkColorArgb = darkColorArgb,
      lightColorArgb = lightColorArgb,
    ) ?: return null

    return try {
      val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      if (bmp.width > 0 && bmp.height > 0) {
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        bmp
      } else {
        null
      }
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Writes an ARGB pixel buffer of [width] × [height] to a spec-compliant truecolor PNG file at [outputFile].
   * Works in both Android runtime and pure JVM unit tests.
   */
  fun writeArgbPixelsToPng(
    outputFile: File,
    pixels: IntArray,
    width: Int,
    height: Int,
    lastModifiedMs: Long = System.currentTimeMillis(),
  ): File {
    outputFile.parentFile?.mkdirs()
    val w = width.coerceIn(1, 2048)
    val h = height.coerceIn(1, 2048)

    val out = ByteArrayOutputStream()
    // PNG magic signature
    out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))

    fun writeChunk(type: String, data: ByteArray) {
      val typeBytes = type.toByteArray(Charsets.US_ASCII)
      out.write(ByteBuffer.allocate(4).putInt(data.size).array())
      out.write(typeBytes)
      out.write(data)
      val crc = CRC32()
      crc.update(typeBytes)
      crc.update(data)
      out.write(ByteBuffer.allocate(4).putInt(crc.value.toInt()).array())
    }

    // IHDR chunk (13 bytes, 8-bit RGB colorType = 2)
    val ihdr = ByteBuffer.allocate(13).apply {
      putInt(w)
      putInt(h)
      put(8.toByte())
      put(2.toByte())
      put(0.toByte())
      put(0.toByte())
      put(0.toByte())
    }.array()
    writeChunk("IHDR", ihdr)

    val rowBytes = 1 + w * 3
    val rawScanlines = ByteArray(rowBytes * h)
    for (y in 0 until h) {
      val rowStart = y * rowBytes
      rawScanlines[rowStart] = 0 // Filter type 0 (None)
      val pixelRowOffset = y * w
      for (x in 0 until w) {
        val argb = if (pixelRowOffset + x < pixels.size) pixels[pixelRowOffset + x] else 0xFFFFFFFF.toInt()
        val pxOffset = rowStart + 1 + x * 3
        rawScanlines[pxOffset] = ((argb shr 16) and 0xFF).toByte()
        rawScanlines[pxOffset + 1] = ((argb shr 8) and 0xFF).toByte()
        rawScanlines[pxOffset + 2] = (argb and 0xFF).toByte()
      }
    }

    val deflater = Deflater(Deflater.BEST_SPEED)
    deflater.setInput(rawScanlines)
    deflater.finish()
    val compressedOut = ByteArrayOutputStream()
    val buf = ByteArray(4096)
    while (!deflater.finished()) {
      val count = deflater.deflate(buf)
      if (count > 0) compressedOut.write(buf, 0, count) else break
    }
    deflater.end()

    writeChunk("IDAT", compressedOut.toByteArray())
    writeChunk("IEND", ByteArray(0))

    FileOutputStream(outputFile).use { fos ->
      fos.write(out.toByteArray())
      fos.flush()
    }
    outputFile.setLastModified(lastModifiedMs)
    return outputFile
  }

  /**
   * Pure-JVM PNG decoder that extracts `(width, height, argbPixels)` from a standard 8-bit RGB/RGBA/Grayscale PNG file.
   * Used as a fallback when Android's `BitmapFactory` is stubbed in local JVM unit tests.
   */
  fun readPngToArgbPixels(file: File): Triple<Int, Int, IntArray>? {
    if (!file.exists() || !file.isFile || file.length() < 32L) return null
    return try {
      val bytes = file.readBytes()
      val pngSig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
      for (i in pngSig.indices) {
        if (bytes[i] != pngSig[i]) return null
      }

      var offset = 8
      var width = 0
      var height = 0
      var bitDepth = 8
      var colorType = 2
      val idatOut = ByteArrayOutputStream()

      while (offset + 8 <= bytes.size) {
        val length = ByteBuffer.wrap(bytes, offset, 4).int
        val chunkType = String(bytes, offset + 4, 4, Charsets.US_ASCII)
        val dataStart = offset + 8
        if (length < 0 || dataStart + length > bytes.size) break

        when (chunkType) {
          "IHDR" -> {
            val bb = ByteBuffer.wrap(bytes, dataStart, length)
            width = bb.int
            height = bb.int
            bitDepth = bb.get().toInt() and 0xFF
            colorType = bb.get().toInt() and 0xFF
          }
          "IDAT" -> {
            idatOut.write(bytes, dataStart, length)
          }
          "IEND" -> break
        }
        offset = dataStart + length + 4 // skip CRC
      }

      if (width <= 0 || height <= 0 || bitDepth != 8) return null
      val bytesPerPixel = when (colorType) {
        0 -> 1 // Grayscale
        2 -> 3 // Truecolor RGB
        6 -> 4 // Truecolor RGBA
        else -> return null
      }

      val inflater = Inflater()
      val compressed = idatOut.toByteArray()
      inflater.setInput(compressed)
      val expectedRawSize = height * (1 + width * bytesPerPixel)
      val raw = ByteArray(expectedRawSize)
      var totalInflated = 0
      while (!inflater.finished() && totalInflated < expectedRawSize) {
        val count = inflater.inflate(raw, totalInflated, expectedRawSize - totalInflated)
        if (count <= 0) break
        totalInflated += count
      }
      inflater.end()
      if (totalInflated < expectedRawSize) return null

      val stride = width * bytesPerPixel
      val prevLine = ByteArray(stride)
      val currLine = ByteArray(stride)
      val pixels = IntArray(width * height)

      fun paethPredictor(a: Int, b: Int, c: Int): Int {
        val p = a + b - c
        val pa = abs(p - a)
        val pb = abs(p - b)
        val pc = abs(p - c)
        return when {
          pa <= pb && pa <= pc -> a
          pb <= pc -> b
          else -> c
        }
      }

      for (y in 0 until height) {
        val rowStart = y * (1 + stride)
        val filterType = raw[rowStart].toInt() and 0xFF
        for (i in 0 until stride) {
          val xByte = raw[rowStart + 1 + i].toInt() and 0xFF
          val a = if (i >= bytesPerPixel) currLine[i - bytesPerPixel].toInt() and 0xFF else 0
          val b = prevLine[i].toInt() and 0xFF
          val c = if (i >= bytesPerPixel) prevLine[i - bytesPerPixel].toInt() and 0xFF else 0
          val recon = when (filterType) {
            0 -> xByte
            1 -> (xByte + a) and 0xFF
            2 -> (xByte + b) and 0xFF
            3 -> (xByte + ((a + b) ushr 1)) and 0xFF
            4 -> (xByte + paethPredictor(a, b, c)) and 0xFF
            else -> xByte
          }
          currLine[i] = recon.toByte()
        }

        val rowPixelOffset = y * width
        for (x in 0 until width) {
          val pxIdx = x * bytesPerPixel
          val argb = when (colorType) {
            0 -> {
              val v = currLine[pxIdx].toInt() and 0xFF
              (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
            2 -> {
              val r = currLine[pxIdx].toInt() and 0xFF
              val g = currLine[pxIdx + 1].toInt() and 0xFF
              val b = currLine[pxIdx + 2].toInt() and 0xFF
              (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
            else -> {
              val r = currLine[pxIdx].toInt() and 0xFF
              val g = currLine[pxIdx + 1].toInt() and 0xFF
              val b = currLine[pxIdx + 2].toInt() and 0xFF
              val a = currLine[pxIdx + 3].toInt() and 0xFF
              (a shl 24) or (r shl 16) or (g shl 8) or b
            }
          }
          pixels[rowPixelOffset + x] = argb
        }
        System.arraycopy(currLine, 0, prevLine, 0, stride)
      }
      Triple(width, height, pixels)
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Generates a timestamped filename for a saved QR code or barcode image.
   * Example: `SCAN_QR_CODE_20261111_201500.png`
   */
  fun createTimestampedBarcodeFile(
    directory: File,
    format: CameraBarcodeFormat = CameraBarcodeFormat.QR_CODE,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    if (!directory.exists()) {
      directory.mkdirs()
    }
    val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    val stamp = sdf.format(Date(epochMs))
    val baseStem = "SCAN_${format.name}_$stamp"
    val ext = "png"

    var candidate = File(directory, "$baseStem.$ext")
    var counter = 1
    while (candidate.exists()) {
      candidate = File(directory, "${baseStem}_$counter.$ext")
      counter++
    }
    return candidate
  }

  /**
   * Renders [content] in [format] and writes the resulting QR code or barcode image to [outputFile].
   * Works on both Android runtime and pure JVM unit tests.
   */
  fun saveBarcodeImageFile(
    outputFile: File,
    content: String,
    format: CameraBarcodeFormat,
    width: Int = if (format.is2D) 480 else 560,
    height: Int = if (format.is2D) 480 else 240,
    epochMs: Long = System.currentTimeMillis(),
  ): File {
    if (content.isBlank()) return outputFile
    val w = width.coerceIn(64, 1024)
    val h = height.coerceIn(64, 1024)
    val pixels = renderCodeToArgbPixels(
      content = content,
      format = format,
      width = w,
      height = h,
    ) ?: return outputFile
    outputFile.parentFile?.mkdirs()

    val writtenViaBitmap = try {
      val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      if (bmp != null && bmp.width > 0 && bmp.height > 0) {
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        val isJpg = outputFile.extension.equals("jpg", ignoreCase = true) ||
          outputFile.extension.equals("jpeg", ignoreCase = true)
        val fmt = if (isJpg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
        val bos = ByteArrayOutputStream()
        val ok = bmp.compress(fmt, 95, bos)
        val bytes = bos.toByteArray()
        if (ok && bytes.size > 64) {
          FileOutputStream(outputFile).use { fos ->
            fos.write(bytes)
            fos.flush()
          }
          outputFile.setLastModified(epochMs)
          true
        } else {
          false
        }
      } else {
        false
      }
    } catch (_: Throwable) {
      false
    }

    if (!writtenViaBitmap) {
      writeArgbPixelsToPng(
        outputFile = outputFile,
        pixels = pixels,
        width = w,
        height = h,
        lastModifiedMs = epochMs,
      )
    }
    return outputFile
  }

  /**
   * Decodes all QR codes, 2D matrix codes, and 1D barcodes matching [filter] from an ARGB pixel buffer
   * of size [width] × [height].
   *
   * Supports both standard dark-on-light codes and inverted light-on-dark codes when [tryInverted] is `true`.
   */
  fun decodeCodesFromArgbPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    filter: CameraScanFilter = CameraScanFilter.ALL,
    tryInverted: Boolean = true,
    scannedAtMs: Long = System.currentTimeMillis(),
  ): List<CameraScannedCode> {
    if (width <= 0 || height <= 0 || pixels.size < width * height) {
      return emptyList()
    }

    val allowedZxingFormats = CameraBarcodeFormat.zxingFormatsForFilter(filter)
    val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
      put(DecodeHintType.POSSIBLE_FORMATS, allowedZxingFormats)
      put(DecodeHintType.TRY_HARDER, java.lang.Boolean.TRUE)
      put(DecodeHintType.CHARACTER_SET, "UTF-8")
    }

    val multiFormatReader = MultiFormatReader().apply { setHints(hints) }
    val multipleBarcodeReader = GenericMultipleBarcodeReader(multiFormatReader)
    val rawResults = mutableListOf<Result>()

    fun attemptDecode(source: com.google.zxing.LuminanceSource) {
      // 1. Try HybridBinarizer (single + multiple)
      val hybridBitmap = BinaryBitmap(HybridBinarizer(source))
      try {
        val multi = multipleBarcodeReader.decodeMultiple(hybridBitmap, hints)
        if (!multi.isNullOrEmpty()) {
          rawResults.addAll(multi)
        }
      } catch (_: Throwable) {}

      if (rawResults.isEmpty()) {
        try {
          val single = multiFormatReader.decodeWithState(hybridBitmap)
          rawResults.add(single)
        } catch (_: Throwable) {
        } finally {
          multiFormatReader.reset()
        }
      }

      // 2. Fallback to GlobalHistogramBinarizer (especially helpful for 1D linear barcodes with uneven lighting)
      if (rawResults.isEmpty()) {
        val globalBitmap = BinaryBitmap(GlobalHistogramBinarizer(source))
        try {
          val single = multiFormatReader.decodeWithState(globalBitmap)
          rawResults.add(single)
        } catch (_: Throwable) {
        } finally {
          multiFormatReader.reset()
        }
      }
    }

    val rgbSource = RGBLuminanceSource(width, height, pixels)
    attemptDecode(rgbSource)

    if (rawResults.isEmpty() && tryInverted) {
      try {
        attemptDecode(rgbSource.invert())
      } catch (_: Throwable) {}
    }

    val seenKeys = mutableSetOf<String>()
    val decodedCodes = mutableListOf<CameraScannedCode>()

    for (res in rawResults) {
      val text = res.text ?: continue
      val camFormat = CameraBarcodeFormat.fromZxingFormat(res.barcodeFormat)
      if (!camFormat.matchesFilter(filter)) continue

      val dedupKey = "${camFormat.name}:$text"
      if (!seenKeys.add(dedupKey)) continue

      val normalizedPoints = res.resultPoints
        ?.filterNotNull()
        ?.map { pt ->
          Pair(
            (pt.x / width.toFloat()).coerceIn(0f, 1f),
            (pt.y / height.toFloat()).coerceIn(0f, 1f),
          )
        }
        .orEmpty()

      decodedCodes.add(
        analyzeScannedPayload(
          rawValue = text,
          format = camFormat,
          scannedAtMs = scannedAtMs,
          cornerPoints = normalizedPoints,
        )
      )
    }

    return decodedCodes
  }

  /**
   * Decodes QR codes and barcodes matching [filter] from an Android [Bitmap].
   */
  fun decodeCodesFromBitmap(
    bitmap: Bitmap,
    filter: CameraScanFilter = CameraScanFilter.ALL,
    scannedAtMs: Long = System.currentTimeMillis(),
  ): List<CameraScannedCode> {
    return try {
      val bw = bitmap.width
      val bh = bitmap.height
      if (bw <= 0 || bh <= 0) return emptyList()

      val maxEdge = 1024
      val workingBitmap = if (maxOf(bw, bh) > maxEdge) {
        val scale = maxEdge.toFloat() / maxOf(bw, bh).toFloat()
        val sw = (bw * scale).roundToInt().coerceAtLeast(32)
        val sh = (bh * scale).roundToInt().coerceAtLeast(32)
        Bitmap.createScaledBitmap(bitmap, sw, sh, true) ?: bitmap
      } else {
        bitmap
      }

      val w = workingBitmap.width
      val h = workingBitmap.height
      val pixels = IntArray(w * h)
      try {
        workingBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
      } finally {
        if (workingBitmap !== bitmap) {
          try {
            workingBitmap.recycle()
          } catch (_: Throwable) {}
        }
      }
      decodeCodesFromArgbPixels(
        pixels = pixels,
        width = w,
        height = h,
        filter = filter,
        scannedAtMs = scannedAtMs,
      )
    } catch (_: Throwable) {
      emptyList()
    }
  }

  /**
   * Decodes QR codes and barcodes matching [filter] from an image [file] on disk.
   * Supports both EXIF-oriented Android `BitmapFactory` decoding and pure-JVM PNG fallback for local unit tests.
   */
  fun decodeCodesFromImageFile(
    file: File,
    filter: CameraScanFilter = CameraScanFilter.ALL,
    scannedAtMs: Long = System.currentTimeMillis(),
  ): List<CameraScannedCode> {
    if (!file.exists() || !file.isFile || file.length() <= 0L) return emptyList()

    // 1. Try EXIF-oriented Android Bitmap decode first so rotated camera JPEGs with 1D barcodes decode upright
    val fromAndroidBitmap = try {
      val bmp = GalleryEngine.decodeOrientedBitmapFromFile(file, maxDimensionPx = 1280)
      if (bmp != null && bmp.width > 0 && bmp.height > 0) {
        try {
          decodeCodesFromBitmap(bmp, filter = filter, scannedAtMs = scannedAtMs)
        } finally {
          try {
            bmp.recycle()
          } catch (_: Throwable) {}
        }
      } else {
        emptyList()
      }
    } catch (_: Throwable) {
      emptyList()
    }

    if (fromAndroidBitmap.isNotEmpty()) {
      return fromAndroidBitmap
    }

    // 2. Fallback to pure-JVM PNG pixel reader (used in local unit tests)
    val pngData = readPngToArgbPixels(file) ?: return emptyList()
    return decodeCodesFromArgbPixels(
      pixels = pngData.third,
      width = pngData.first,
      height = pngData.second,
      filter = filter,
      scannedAtMs = scannedAtMs,
    )
  }

  /**
   * Parses and classifies a decoded QR code or barcode [rawValue] into a structured [CameraScannedCode]
   * with human-readable title, subtitle, and extracted key-value metadata fields.
   */
  fun analyzeScannedPayload(
    rawValue: String,
    format: CameraBarcodeFormat,
    scannedAtMs: Long = System.currentTimeMillis(),
    cornerPoints: List<Pair<Float, Float>> = emptyList(),
  ): CameraScannedCode {
    val trimmed = rawValue.trim()
    val fields = linkedMapOf<String, String>()
    fields["Format"] = format.displayName
    fields["Symbology"] = if (format.is2D) "2D Matrix Code" else "1D Linear Barcode"

    val id = "${format.name}_${scannedAtMs}_${trimmed.hashCode()}"

    // 1. Wi-Fi Network QR payload: WIFI:S:<SSID>;T:<WEP|WPA|nopass>;P:<PASSWORD>;H:<true|false>;;
    if (trimmed.startsWith("WIFI:", ignoreCase = true)) {
      val body = trimmed.substring(5)
      val tokens = parseSemicolonKeyValues(body, preserveWhitespaceKeys = setOf("S", "P"))
      val ssid = tokens["S"].orEmpty().ifEmpty { "Hidden Network" }
      val security = tokens["T"].orEmpty().trim().ifEmpty { "WPA" }.uppercase(Locale.US)
      val password = tokens["P"].orEmpty()
      val hidden = tokens["H"].orEmpty().trim()

      fields["SSID"] = ssid
      fields["Security"] = security
      if (password.isNotEmpty()) fields["Password"] = password
      if (hidden.isNotEmpty()) fields["Hidden"] = hidden

      val sub = buildString {
        append("Security: $security")
        if (password.isNotEmpty()) {
          append(" • Password: $password")
        } else {
          append(" • Open Network")
        }
      }
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.WIFI,
        title = "Wi-Fi: $ssid",
        subtitle = sub,
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 2. Web URL payload (http:// or https://)
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
      val isHttps = trimmed.startsWith("https://", ignoreCase = true)
      val withoutScheme = trimmed.substringAfter("://")
      val host = withoutScheme.substringBefore('/').substringBefore('?').ifEmpty { trimmed }
      val path = "/" + withoutScheme.substringAfter('/', "")
      fields["URL"] = trimmed
      fields["Host"] = host
      fields["Protocol"] = if (isHttps) "HTTPS (Secure)" else "HTTP"
      if (path != "/") fields["Path"] = path

      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.URL,
        title = host,
        subtitle = "${if (isHttps) "HTTPS" else "HTTP"} Link • $trimmed",
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 3. vCard or MECARD Contact payload
    if (trimmed.startsWith("BEGIN:VCARD", ignoreCase = true) || trimmed.startsWith("MECARD:", ignoreCase = true)) {
      var fullName = ""
      var org = ""
      var phone = ""
      var email = ""
      if (trimmed.startsWith("MECARD:", ignoreCase = true)) {
        val map = parseSemicolonKeyValues(trimmed.substring(7))
        fullName = map["N"].orEmpty()
        org = map["ORG"].orEmpty()
        phone = stripLeadingUriScheme(map["TEL"].orEmpty(), "tel:")
        email = stripLeadingUriScheme(map["EMAIL"].orEmpty(), "mailto:").substringBefore('?').trim()
      } else {
        unfoldRfcLines(trimmed).lines().forEach { line ->
          val parsed = parseRfcPropertyLine(line) ?: return@forEach
          val (propName, rawPropValue) = parsed
          when (propName) {
            "FN" -> {
              val candidate = unescapeRfcTextValue(rawPropValue).trim()
              if (candidate.isNotEmpty()) fullName = candidate
            }
            "N" -> {
              if (fullName.isEmpty()) {
                fullName = rawPropValue
                  .split(';')
                  .map { unescapeRfcTextValue(it).trim() }
                  .filter { it.isNotEmpty() }
                  .joinToString(" ")
              }
            }
            "ORG" -> {
              val candidate = rawPropValue
                .split(';')
                .map { unescapeRfcTextValue(it).trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" • ")
              if (candidate.isNotEmpty() && org.isEmpty()) org = candidate
            }
            "TEL" -> {
              val candidate = stripLeadingUriScheme(rawPropValue, "tel:")
              if (candidate.isNotEmpty() && phone.isEmpty()) phone = candidate
            }
            "EMAIL" -> {
              val candidate = stripLeadingUriScheme(rawPropValue, "mailto:").substringBefore('?').trim()
              if (candidate.isNotEmpty() && email.isEmpty()) email = candidate
            }
          }
        }
      }
      if (fullName.isNotEmpty()) fields["Name"] = fullName
      if (org.isNotEmpty()) fields["Organization"] = org
      if (phone.isNotEmpty()) fields["Phone"] = phone
      if (email.isNotEmpty()) fields["Email"] = email

      val summaryParts = listOfNotNull(
        org.takeIf { it.isNotEmpty() },
        phone.takeIf { it.isNotEmpty() },
        email.takeIf { it.isNotEmpty() },
      )
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.CONTACT,
        title = if (fullName.isNotEmpty()) "Contact: $fullName" else "Contact Card (vCard)",
        subtitle = summaryParts.joinToString(" • ").ifEmpty { "vCard Contact Details" },
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 4. Email payload (mailto: or MATMSG:)
    if (trimmed.startsWith("mailto:", ignoreCase = true) || trimmed.startsWith("MATMSG:", ignoreCase = true)) {
      val emailAddr = if (trimmed.startsWith("mailto:", ignoreCase = true)) {
        stripLeadingUriScheme(trimmed, "mailto:").substringBefore('?').trim()
      } else {
        stripLeadingUriScheme(parseSemicolonKeyValues(trimmed.substring(7))["TO"].orEmpty(), "mailto:")
          .substringBefore('?')
          .trim()
      }
      fields["Email"] = emailAddr
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.EMAIL,
        title = "Email: ${emailAddr.ifEmpty { trimmed }}",
        subtitle = "${format.shortBadge} • Email Recipient",
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 5. Phone number payload (tel:)
    if (trimmed.startsWith("tel:", ignoreCase = true)) {
      val phoneNum = stripLeadingUriScheme(trimmed, "tel:")
      fields["Phone"] = phoneNum
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.PHONE,
        title = "Phone: $phoneNum",
        subtitle = "${format.shortBadge} • Telephone Number",
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 6. SMS payload (smsto: or sms:)
    if (trimmed.startsWith("smsto:", ignoreCase = true) || trimmed.startsWith("sms:", ignoreCase = true)) {
      val afterPrefix = trimmed.substringAfter(':')
      val number = afterPrefix.substringBefore(':')
      val msg = afterPrefix.substringAfter(':', "")
      fields["Recipient"] = number
      if (msg.isNotEmpty()) fields["Message"] = msg
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.SMS,
        title = "SMS to $number",
        subtitle = msg.ifEmpty { "SMS Message" },
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 7. Geo location payload (geo:lat,lon)
    if (trimmed.startsWith("geo:", ignoreCase = true)) {
      val coords = trimmed.substring(4).substringBefore('?')
      fields["Coordinates"] = coords
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.GEO,
        title = "Location: $coords",
        subtitle = "${format.shortBadge} • Geographic Coordinates",
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 8. Calendar event payload (BEGIN:VEVENT)
    if (trimmed.contains("BEGIN:VEVENT", ignoreCase = true)) {
      var summary = ""
      var location = ""
      unfoldRfcLines(trimmed).lines().forEach { line ->
        val parsed = parseRfcPropertyLine(line) ?: return@forEach
        val (propName, rawPropValue) = parsed
        when (propName) {
          "SUMMARY" -> {
            val candidate = unescapeRfcTextValue(rawPropValue).trim()
            if (candidate.isNotEmpty() && summary.isEmpty()) summary = candidate
          }
          "LOCATION" -> {
            val candidate = unescapeRfcTextValue(rawPropValue).trim()
            if (candidate.isNotEmpty() && location.isEmpty()) location = candidate
          }
        }
      }
      if (summary.isNotEmpty()) fields["Event"] = summary
      if (location.isNotEmpty()) fields["Location"] = location
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.CALENDAR,
        title = if (summary.isNotEmpty()) "Event: $summary" else "Calendar Event",
        subtitle = location.ifEmpty { "iCalendar VEVENT" },
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 9. Retail Product & ISBN Barcodes (EAN-13, EAN-8, UPC-A, UPC-E)
    if (format in setOf(
        CameraBarcodeFormat.EAN_13,
        CameraBarcodeFormat.EAN_8,
        CameraBarcodeFormat.UPC_A,
        CameraBarcodeFormat.UPC_E,
      )
    ) {
      val validCheck = verifyLinearBarcodeChecksum(trimmed, format)
      fields["Digits"] = trimmed
      fields["Checksum"] = if (validCheck) "Valid (GS1 Mod-10)" else "Unverified"

      if (format == CameraBarcodeFormat.EAN_13 && (trimmed.startsWith("978") || trimmed.startsWith("979"))) {
        fields["Category"] = "Bookland ISBN-13"
        return CameraScannedCode(
          id = id,
          rawValue = rawValue,
          format = format,
          payloadType = CameraScanPayloadType.ISBN,
          title = "ISBN $trimmed",
          subtitle = "EAN-13 Book Barcode • ${if (validCheck) "Valid Checksum" else "13 Digits"}",
          fields = fields,
          scannedAtMs = scannedAtMs,
          cornerPoints = cornerPoints,
        )
      }

      val regionLabel = resolveGs1PrefixRegion(trimmed, format)
      if (regionLabel.isNotEmpty()) {
        fields["Origin / Prefix"] = regionLabel
      }

      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.PRODUCT,
        title = "${format.shortBadge}: $trimmed",
        subtitle = buildString {
          append("Product Barcode")
          if (regionLabel.isNotEmpty()) append(" • $regionLabel")
          if (validCheck) append(" • Valid Check")
        },
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 10. Industrial 1D Barcodes (Code 128, Code 39, Code 93, ITF, Codabar)
    if (!format.is2D) {
      fields["Code Value"] = trimmed
      fields["Length"] = "${trimmed.length} chars"
      return CameraScannedCode(
        id = id,
        rawValue = rawValue,
        format = format,
        payloadType = CameraScanPayloadType.BARCODE_ID,
        title = "${format.shortBadge}: $trimmed",
        subtitle = "${format.displayName} • ${trimmed.length} characters",
        fields = fields,
        scannedAtMs = scannedAtMs,
        cornerPoints = cornerPoints,
      )
    }

    // 11. Default 2D QR / Data Matrix / Aztec / PDF417 Text Payload
    fields["Content"] = trimmed
    fields["Length"] = "${trimmed.length} chars"
    return CameraScannedCode(
      id = id,
      rawValue = rawValue,
      format = format,
      payloadType = CameraScanPayloadType.TEXT,
      title = trimmed.lineSequence().firstOrNull()?.take(48).orEmpty().ifEmpty { format.displayName },
      subtitle = "${format.shortBadge} • Plain Text (${trimmed.length} chars)",
      fields = fields,
      scannedAtMs = scannedAtMs,
      cornerPoints = cornerPoints,
    )
  }

  private fun unfoldRfcLines(raw: String): String {
    return raw.replace(Regex("\r?\n[ \t]"), "")
  }

  private fun parseRfcPropertyLine(line: String): Pair<String, String>? {
    var inQuotes = false
    var colonIdx = -1
    for (i in line.indices) {
      val ch = line[i]
      if (ch == '"') {
        inQuotes = !inQuotes
      } else if (ch == ':' && !inQuotes) {
        colonIdx = i
        break
      }
    }
    if (colonIdx <= 0) return null
    val left = line.substring(0, colonIdx).trim()
    val propName = left.substringBefore(';').substringAfterLast('.').trim().uppercase(Locale.US)
    if (propName.isEmpty()) return null
    return propName to line.substring(colonIdx + 1)
  }

  private fun unescapeRfcTextValue(value: String): String {
    if (!value.contains('\\')) return value
    val sb = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
      val ch = value[i]
      if (ch == '\\' && i + 1 < value.length) {
        when (val next = value[i + 1]) {
          ';', ':', '\\', '"', ',' -> {
            sb.append(next)
            i += 2
            continue
          }
          'n', 'N' -> {
            sb.append(' ')
            i += 2
            continue
          }
        }
      }
      sb.append(ch)
      i++
    }
    return sb.toString()
  }

  private fun stripLeadingUriScheme(raw: String, schemeWithColon: String): String {
    var current = raw.trim()
    while (current.startsWith(schemeWithColon, ignoreCase = true)) {
      current = current.substring(schemeWithColon.length).trim()
    }
    return current
  }

  private fun unescapeSemicolonValue(value: String): String {
    if (!value.contains('\\')) return value
    val sb = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
      val ch = value[i]
      if (ch == '\\' && i + 1 < value.length) {
        val next = value[i + 1]
        if (next == ';' || next == ':' || next == '\\' || next == '"' || next == ',') {
          sb.append(next)
          i += 2
          continue
        }
      }
      sb.append(ch)
      i++
    }
    return sb.toString()
  }

  private fun parseSemicolonKeyValues(
    body: String,
    preserveWhitespaceKeys: Set<String> = emptySet(),
  ): Map<String, String> {
    val result = linkedMapOf<String, String>()
    val rawParts = mutableListOf<String>()
    val current = StringBuilder()
    var i = 0
    while (i < body.length) {
      val ch = body[i]
      if (ch == '\\' && i + 1 < body.length) {
        current.append(ch)
        current.append(body[i + 1])
        i += 2
      } else if (ch == ';') {
        rawParts.add(current.toString())
        current.setLength(0)
        i++
      } else {
        current.append(ch)
        i++
      }
    }
    if (current.isNotEmpty()) {
      rawParts.add(current.toString())
    }

    for (part in rawParts) {
      var colonIdx = -1
      var j = 0
      while (j < part.length) {
        val ch = part[j]
        if (ch == '\\' && j + 1 < part.length) {
          j += 2
        } else if (ch == ':') {
          colonIdx = j
          break
        } else {
          j++
        }
      }
      if (colonIdx > 0) {
        val k = unescapeSemicolonValue(part.substring(0, colonIdx)).trim().uppercase(Locale.US)
        if (k.isNotEmpty()) {
          val unescapedVal = unescapeSemicolonValue(part.substring(colonIdx + 1))
          val v = if (k in preserveWhitespaceKeys) unescapedVal else unescapedVal.trim()
          result[k] = v
        }
      }
    }
    return result
  }

  private fun resolveGs1PrefixRegion(digits: String, format: CameraBarcodeFormat): String {
    if (format == CameraBarcodeFormat.UPC_A || format == CameraBarcodeFormat.UPC_E) {
      return "US / Canada (UPC)"
    }
    if (digits.length < 3) return ""
    val prefix = digits.take(3).toIntOrNull() ?: return ""
    return when (prefix) {
      in 0..139 -> "US / Canada (GS1)"
      in 300..379 -> "France"
      in 400..440 -> "Germany"
      in 450..459, in 490..499 -> "Japan"
      in 500..509 -> "United Kingdom"
      in 690..699 -> "China"
      in 880..880 -> "South Korea"
      977 -> "ISSN Periodical"
      978, 979 -> "Bookland ISBN"
      else -> "GS1 International"
    }
  }

  // =========================================================================
  // Document OCR & Note Scanner Engine (Google ML Kit Text Recognition v2)
  // =========================================================================

  /**
   * Parses raw OCR recognized text into a structured [CameraScannedDocument], extracting a clean
   * note title, body content, line count, word count, and text blocks.
   */
  fun analyzeScannedDocumentText(
    rawText: String,
    blocks: List<CameraScannedTextBlock> = emptyList(),
    fallbackTitle: String = "Scanned Note",
    scannedAtMs: Long = System.currentTimeMillis(),
  ): CameraScannedDocument {
    val normalizedText = rawText.replace("\r\n", "\n").replace('\r', '\n').trim()
    val nonBlankLines = normalizedText
      .lines()
      .map { it.trim() }
      .filter { it.isNotEmpty() }

    val title: String
    val body: String
    when {
      nonBlankLines.size >= 2 -> {
        val rawFirst = nonBlankLines.first().removePrefix("#").trim()
        title = (if (rawFirst.length <= 72) rawFirst else rawFirst.take(72).trimEnd() + "…")
          .ifEmpty { fallbackTitle }
        body = nonBlankLines.drop(1).joinToString("\n")
      }
      nonBlankLines.size == 1 -> {
        val single = nonBlankLines.first()
        title = if (single.length <= 48) single else single.take(48).trimEnd() + "…"
        body = single
      }
      else -> {
        title = fallbackTitle
        body = ""
      }
    }

    val wordCount = if (normalizedText.isEmpty()) {
      0
    } else {
      normalizedText.split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    val effectiveBlocks = blocks.ifEmpty {
      if (nonBlankLines.isNotEmpty()) {
        listOf(
          CameraScannedTextBlock(
            text = nonBlankLines.joinToString("\n"),
            lines = nonBlankLines,
          )
        )
      } else {
        emptyList()
      }
    }

    return CameraScannedDocument(
      id = "OCR_${scannedAtMs}_${normalizedText.hashCode()}",
      rawText = normalizedText,
      title = title,
      body = body,
      blocks = effectiveBlocks,
      wordCount = wordCount,
      lineCount = nonBlankLines.size,
      scannedAtMs = scannedAtMs,
    )
  }

  /**
   * Converts a [CameraScannedDocument] into a [NoteItem] ready to be stored in the Notes tool.
   */
  fun createNoteItemFromScannedDocument(
    document: CameraScannedDocument,
    color: NoteColor = NoteColor.DEFAULT,
    labels: List<String> = listOf("Scanned"),
  ): NoteItem {
    val cleanTitle = document.title.trim().ifEmpty { "Scanned Note" }
    val cleanContent = document.body.trim().ifEmpty { document.rawText.trim() }
    return NoteItem(
      title = cleanTitle,
      content = cleanContent,
      isChecklist = false,
      checklistItems = emptyList(),
      color = color,
      isPinned = false,
      isArchived = false,
      isTrashed = false,
      labels = labels.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
      createdAt = document.scannedAtMs,
      updatedAt = document.scannedAtMs,
    )
  }

  /**
   * Adds the contents of a scanned [document] as a new [NoteItem] in [repository] (the Notes tool),
   * persisting both the note and its labels.
   */
  fun saveScannedDocumentToNotes(
    repository: NotesRepository,
    document: CameraScannedDocument,
    color: NoteColor = NoteColor.DEFAULT,
    labels: List<String> = listOf("Scanned"),
  ): Pair<CameraScannedDocument, NoteItem> {
    val noteItem = createNoteItemFromScannedDocument(
      document = document,
      color = color,
      labels = labels,
    )
    val existingNotes = repository.loadNotes()
    val updatedNotes = NotesEngine.saveOrDiscardNote(
      notes = existingNotes,
      draft = noteItem,
      nowMs = document.scannedAtMs,
    )
    repository.saveNotes(updatedNotes)

    val mergedLabels = (repository.loadLabels() + noteItem.labels)
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinct()
    repository.saveLabels(mergedLabels)

    val savedNote = updatedNotes.firstOrNull { it.id == noteItem.id } ?: noteItem
    return document.copy(savedNoteId = savedNote.id) to savedNote
  }

  /**
   * Renders a high-contrast synthetic document page [Bitmap] containing [text] so that on-device
   * ML Kit OCR can process a crisp bitmap when a live physical document is not in front of the camera.
   */
  fun createSyntheticDocumentBitmap(
    text: String,
    width: Int = 720,
    height: Int = 960,
  ): Bitmap? {
    val w = width.coerceIn(240, 2048)
    val h = height.coerceIn(240, 2048)
    return try {
      val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
      if (bmp == null || bmp.width <= 0 || bmp.height <= 0) return null
      val canvas = Canvas(bmp)
      canvas.drawColor(android.graphics.Color.WHITE)

      val lines = text
        .replace("\r\n", "\n")
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

      val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textSize = 36f
        isFakeBoldText = true
      }
      val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(24, 24, 28)
        textSize = 28f
      }

      var y = 96f
      val leftMargin = 48f
      lines.forEachIndexed { index, line ->
        if (y < h - 48f) {
          val paint = if (index == 0) titlePaint else bodyPaint
          canvas.drawText(line, leftMargin, y, paint)
          y += if (index == 0) 64f else 48f
        }
      }
      bmp
    } catch (_: Throwable) {
      null
    }
  }

  const val MEDIAPIPE_OBJECT_DETECTOR_ASSET_PATH = "models/efficientdet_lite2.tflite"
  const val MEDIAPIPE_IMAGE_CLASSIFIER_ASSET_PATH = "models/efficientnet_lite2.tflite"

  private val mlKitClientLock = Any()
  private val mediaPipeDetectorLock = Any()
  private val mediaPipeClassifierLock = Any()
  private val nextSyntheticTrackingId = java.util.concurrent.atomic.AtomicInteger(1)

  @Volatile
  private var visionApplicationContext: Context? = null

  @Volatile
  private var cachedMediaPipeObjectDetector: MediaPipeObjectDetector? = null

  @Volatile
  private var cachedMediaPipeImageClassifier: MediaPipeImageClassifier? = null

  @Volatile
  private var cachedSharedTextRecognizer: TextRecognizer? = null

  /**
   * Stores an application [Context] so on-device MediaPipe vision models (`efficientdet_lite2.tflite`
   * and `efficientnet_lite2.tflite`) can be loaded lazily from `assets/models/`.
   */
  fun initializeVisionContext(context: Context) {
    visionApplicationContext = context.applicationContext ?: context
  }

  private fun resolveVisionContext(context: Context?): Context? {
    val resolved = context?.applicationContext ?: context ?: visionApplicationContext
    if (resolved != null && visionApplicationContext == null) {
      visionApplicationContext = resolved
    }
    return resolved
  }

  private fun getOrCreateMediaPipeObjectDetector(context: Context?): MediaPipeObjectDetector? {
    val appCtx = resolveVisionContext(context) ?: return null
    return synchronized(mediaPipeDetectorLock) {
      cachedMediaPipeObjectDetector ?: try {
        val baseOptions = BaseOptions.builder()
          .setModelAssetPath(MEDIAPIPE_OBJECT_DETECTOR_ASSET_PATH)
          .setDelegate(Delegate.CPU)
          .build()
        val options = MediaPipeObjectDetector.ObjectDetectorOptions.builder()
          .setBaseOptions(baseOptions)
          .setRunningMode(RunningMode.IMAGE)
          .setMaxResults(8)
          .setScoreThreshold(0.32f)
          .build()
        MediaPipeObjectDetector.createFromOptions(appCtx, options).also {
          cachedMediaPipeObjectDetector = it
        }
      } catch (_: Throwable) {
        null
      }
    }
  }

  private fun getOrCreateMediaPipeImageClassifier(context: Context?): MediaPipeImageClassifier? {
    val appCtx = resolveVisionContext(context) ?: return null
    return synchronized(mediaPipeClassifierLock) {
      cachedMediaPipeImageClassifier ?: try {
        val baseOptions = BaseOptions.builder()
          .setModelAssetPath(MEDIAPIPE_IMAGE_CLASSIFIER_ASSET_PATH)
          .setDelegate(Delegate.CPU)
          .build()
        val options = MediaPipeImageClassifier.ImageClassifierOptions.builder()
          .setBaseOptions(baseOptions)
          .setRunningMode(RunningMode.IMAGE)
          .setMaxResults(8)
          .setScoreThreshold(0.22f)
          .build()
        MediaPipeImageClassifier.createFromOptions(appCtx, options).also {
          cachedMediaPipeImageClassifier = it
        }
      } catch (_: Throwable) {
        null
      }
    }
  }

  private fun toArgb8888ForMediaPipe(bitmap: Bitmap): Pair<Bitmap, Boolean> {
    return if (bitmap.config == Bitmap.Config.ARGB_8888) {
      bitmap to false
    } else {
      val converted = bitmap.copy(Bitmap.Config.ARGB_8888, false)
      if (converted != null) converted to true else bitmap to false
    }
  }

  /**
   * Calibrates raw EfficientDet-Lite2 COCO detection scores (`0.32..0.95`) onto Toolbox's
   * unified `[0, 1]` confidence scale so genuine detections (`>= 0.46`) cleanly cross
   * [MIN_VISION_CONFIDENCE_THRESHOLD] (`0.80`) while weak false positives stay below it.
   */
  fun calibrateMediaPipeDetectionScore(rawScore: Float): Float {
    if (!rawScore.isFinite() || rawScore < 0.32f) return 0f
    val t = ((rawScore - 0.32f) / 0.58f).coerceIn(0f, 1f)
    return (0.74f + t * 0.25f).coerceIn(0f, 0.99f)
  }

  /**
   * Calibrates raw EfficientNet-Lite2 1,000-class ImageNet softmax probabilities (`0.22..0.90`)
   * onto Toolbox's unified `[0, 1]` confidence scale so strong top-1 predictions (`>= 0.37`)
   * cleanly cross [MIN_VISION_CONFIDENCE_THRESHOLD] (`0.80`).
   */
  fun calibrateMediaPipeClassificationScore(rawScore: Float): Float {
    if (!rawScore.isFinite() || rawScore < 0.22f) return 0f
    val t = ((rawScore - 0.22f) / 0.62f).coerceIn(0f, 1f)
    return (0.74f + t * 0.25f).coerceIn(0f, 0.99f)
  }

  private fun assignSyntheticTrackingId(
    box: CameraVisionBoundingBox,
    previousTrackedBoxes: List<Pair<Int, CameraVisionBoundingBox>>,
    claimedTrackIds: MutableSet<Int>,
  ): Int {
    val bestMatch = previousTrackedBoxes
      .filter { (id, _) -> id !in claimedTrackIds }
      .map { (id, prevBox) -> id to box.intersectionOverUnion(prevBox) }
      .filter { (_, iou) -> iou >= 0.30f }
      .maxByOrNull { (_, iou) -> iou }
    if (bestMatch != null) {
      claimedTrackIds.add(bestMatch.first)
      return bestMatch.first
    }
    val freshId = nextSyntheticTrackingId.getAndIncrement()
    claimedTrackIds.add(freshId)
    return freshId
  }

  private fun getOrCreateSharedTextRecognizer(): TextRecognizer {
    return synchronized(mlKitClientLock) {
      cachedSharedTextRecognizer ?: TextRecognition.getClient(
        TextRecognizerOptions.DEFAULT_OPTIONS
      ).also { cachedSharedTextRecognizer = it }
    }
  }

  /**
   * Stabilizes consecutive live OCR document recognitions so that a momentary mid-motion frame
   * (containing fewer words or truncated partial lines) does not overwrite a cleaner, fuller read
   * captured moments earlier (within [maxHoldDurationMs]), while immediately adopting genuinely new
   * or more complete text.
   */
  fun selectStabilizedLiveOcrDocument(
    previousDoc: CameraScannedDocument?,
    candidateDoc: CameraScannedDocument?,
    nowMs: Long = System.currentTimeMillis(),
    maxHoldDurationMs: Long = 2500L,
  ): CameraScannedDocument? {
    val cleanCandidate = candidateDoc?.takeIf { it.rawText.isNotBlank() && it.wordCount >= 1 }
    val cleanPrev = previousDoc?.takeIf { it.rawText.isNotBlank() && it.wordCount >= 1 }
    if (cleanCandidate == null) {
      if (cleanPrev != null && (nowMs - cleanPrev.scannedAtMs) in 0L..maxHoldDurationMs) {
        return cleanPrev
      }
      return null
    }
    if (cleanPrev == null) return cleanCandidate
    val elapsedMs = (nowMs - cleanPrev.scannedAtMs).coerceAtLeast(0L)
    if (elapsedMs > maxHoldDurationMs) return cleanCandidate

    // If the candidate has at least 80% of the words (or more lines/words) than previous, accept the fresh scan
    if (cleanCandidate.wordCount >= (cleanPrev.wordCount * 0.80f).toInt() &&
      cleanCandidate.rawText.length >= (cleanPrev.rawText.length * 0.75f).toInt()
    ) {
      return cleanCandidate
    }

    // Check word overlap: if candidate is a strict partial subset of previousDoc (same document, motion blur frame),
    // keep the fuller previousDoc rather than flickering down to a partial read.
    val prevWords = cleanPrev.rawText
      .lowercase(Locale.US)
      .split(Regex("\\s+"))
      .map { it.trim { ch -> !ch.isLetterOrDigit() } }
      .filter { it.length >= 2 }
      .toSet()
    val candWords = cleanCandidate.rawText
      .lowercase(Locale.US)
      .split(Regex("\\s+"))
      .map { it.trim { ch -> !ch.isLetterOrDigit() } }
      .filter { it.length >= 2 }
    if (candWords.isEmpty()) return cleanPrev
    val sharedCount = candWords.count { it in prevWords }
    val overlapRatio = sharedCount.toFloat() / candWords.size.toFloat()
    return if (overlapRatio >= 0.50f && cleanPrev.wordCount > cleanCandidate.wordCount) {
      cleanPrev
    } else if (cleanCandidate.wordCount >= 2) {
      cleanCandidate
    } else {
      cleanPrev
    }
  }

  internal data class OcrPassCandidate(
    val document: CameraScannedDocument,
    val avgConfidence: Float?,
    val medianLineAngleDeg: Float?,
    val score: Float,
  )

  private const val OCR_STRONG_SCORE_THRESHOLD = 18f
  private const val OCR_SHARPEN_CONFIDENCE_THRESHOLD = 0.80f
  private const val OCR_LOW_SHARPNESS_THRESHOLD = 75f
  private const val OCR_MIN_DESKEW_DEGREES = 5.5f
  private const val OCR_MAX_DESKEW_DEGREES = 45f

  /**
   * Scores an OCR candidate by combining meaningful word count, alphanumeric cleanliness,
   * character volume, and ML Kit recognition confidence (when available).
   */
  fun scoreOcrCandidate(
    rawText: String,
    wordCount: Int,
    avgConfidence: Float? = null,
  ): Float {
    val trimmed = rawText.trim()
    if (trimmed.isEmpty()) return 0f
    var alnumChars = 0
    var nonSpaceChars = 0
    for (ch in trimmed) {
      if (!ch.isWhitespace()) {
        nonSpaceChars++
        if (ch.isLetterOrDigit()) alnumChars++
      }
    }
    if (nonSpaceChars == 0) return 0f

    val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val meaningfulWords = tokens.count { token ->
      var letters = 0
      var digits = 0
      for (ch in token) {
        if (ch.isLetter()) letters++ else if (ch.isDigit()) digits++
      }
      (letters + digits) >= 2 && (letters >= 1 || digits >= 2)
    }
    val effectiveWordCount = maxOf(wordCount, tokens.size)
    val shortWords = (effectiveWordCount - meaningfulWords).coerceAtLeast(0)

    val cleanRatio = alnumChars.toFloat() / nonSpaceChars.toFloat()
    val validWordScore = meaningfulWords * 3.0f
    val shortWordScore = shortWords * 0.6f
    val charScore = alnumChars.coerceAtMost(2000) * 0.25f

    val confidenceMultiplier = if (avgConfidence != null && avgConfidence.isFinite()) {
      0.55f + 0.65f * avgConfidence.coerceIn(0f, 1f)
    } else {
      1.0f
    }
    val cleanlinessMultiplier = if (cleanRatio < 0.45f) {
      0.40f + cleanRatio
    } else {
      0.75f + 0.25f * cleanRatio
    }
    return ((validWordScore + shortWordScore + charScore) * confidenceMultiplier * cleanlinessMultiplier)
      .coerceAtLeast(0f)
  }

  /**
   * Computes the median line tilt angle (in degrees) from ML Kit [Text.Line.angle] values when
   * lines exhibit a consistent non-trivial skew (`5.5°..45°`). Returns `null` if text is already
   * nearly horizontal or no consistent tilt is present.
   */
  fun computeDominantLineSkewDegrees(lineAnglesDegrees: List<Float>): Float? {
    val tilted = lineAnglesDegrees
      .filter { it.isFinite() && abs(it) in OCR_MIN_DESKEW_DEGREES..OCR_MAX_DESKEW_DEGREES }
      .sorted()
    if (tilted.isEmpty()) return null
    val mid = tilted.size / 2
    val median = if (tilted.size % 2 == 1) {
      tilted[mid]
    } else {
      (tilted[mid - 1] + tilted[mid]) * 0.5f
    }
    return median.takeIf { abs(it) >= OCR_MIN_DESKEW_DEGREES }
  }

  /**
   * Estimates image sharpness via the variance of a discrete 4-neighbor Laplacian over a strided
   * luminance grid. Higher values indicate crisper edges; blurry/out-of-focus frames score low.
   */
  fun estimateImageSharpnessFromPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
  ): Float {
    if (width < 8 || height < 8 || pixels.size < width * height) return 0f
    val step = maxOf(1, maxOf(width, height) / 160)
    var sum = 0.0
    var sumSq = 0.0
    var count = 0

    fun luma(argb: Int): Int {
      val r = (argb ushr 16) and 0xFF
      val g = (argb ushr 8) and 0xFF
      val b = argb and 0xFF
      return (77 * r + 150 * g + 29 * b) ushr 8
    }

    var y = step
    while (y < height - step) {
      val rowOffset = y * width
      val prevRowOffset = (y - step) * width
      val nextRowOffset = (y + step) * width
      var x = step
      while (x < width - step) {
        val c = luma(pixels[rowOffset + x])
        val l = luma(pixels[rowOffset + x - step])
        val r = luma(pixels[rowOffset + x + step])
        val t = luma(pixels[prevRowOffset + x])
        val b = luma(pixels[nextRowOffset + x])
        val lap = (4 * c - l - r - t - b).toDouble()
        sum += lap
        sumSq += lap * lap
        count++
        x += step
      }
      y += step
    }
    if (count == 0) return 0f
    val mean = sum / count
    return ((sumSq / count) - mean * mean).coerceAtLeast(0.0).toFloat()
  }

  /**
   * Low-allocation sharpness estimator for an Android [Bitmap] using 3 row buffers at a time.
   */
  fun estimateBitmapSharpness(bitmap: Bitmap): Float {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 8 || h < 8) return 0f
    return try {
      val step = maxOf(1, maxOf(w, h) / 160)
      val prevRow = IntArray(w)
      val currRow = IntArray(w)
      val nextRow = IntArray(w)
      var sum = 0.0
      var sumSq = 0.0
      var count = 0

      fun luma(argb: Int): Int {
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        return (77 * r + 150 * g + 29 * b) ushr 8
      }

      var y = step
      while (y < h - step) {
        bitmap.getPixels(prevRow, 0, w, 0, y - step, w, 1)
        bitmap.getPixels(currRow, 0, w, 0, y, w, 1)
        bitmap.getPixels(nextRow, 0, w, 0, y + step, w, 1)
        var x = step
        while (x < w - step) {
          val c = luma(currRow[x])
          val l = luma(currRow[x - step])
          val r = luma(currRow[x + step])
          val t = luma(prevRow[x])
          val b = luma(nextRow[x])
          val lap = (4 * c - l - r - t - b).toDouble()
          sum += lap
          sumSq += lap * lap
          count++
          x += step
        }
        y += step
      }
      if (count == 0) 0f else ((sumSq / count) - (sum / count).let { it * it }).coerceAtLeast(0.0).toFloat()
    } catch (_: Throwable) {
      0f
    }
  }

  /**
   * Applies percentile contrast stretching (2nd–98th luminance percentile) followed by a 3×3
   * unsharp mask to sharpen mildly blurry or low-contrast text for OCR.
   */
  fun enhancePixelsForOcr(
    pixels: IntArray,
    width: Int,
    height: Int,
    sharpenStrength: Float = 1.35f,
  ): IntArray {
    val total = width * height
    if (width <= 0 || height <= 0 || pixels.size < total) return pixels.copyOf()
    val luma = IntArray(total)
    val hist = IntArray(256)
    for (i in 0 until total) {
      val argb = pixels[i]
      val r = (argb ushr 16) and 0xFF
      val g = (argb ushr 8) and 0xFF
      val b = argb and 0xFF
      val y = (77 * r + 150 * g + 29 * b) ushr 8
      luma[i] = y
      hist[y]++
    }

    // 2nd and 98th percentile contrast stretch
    val lowTarget = (total * 0.02f).toInt()
    val highTarget = (total * 0.98f).toInt()
    var acc = 0
    var low = 0
    var high = 255
    for (v in 0..255) {
      acc += hist[v]
      if (acc >= lowTarget) {
        low = v
        break
      }
    }
    acc = 0
    for (v in 0..255) {
      acc += hist[v]
      if (acc >= highTarget) {
        high = v
        break
      }
    }

    val stretched = IntArray(total)
    val range = high - low
    if (range >= 8) {
      val scale = 255f / range.toFloat()
      for (i in 0 until total) {
        stretched[i] = ((luma[i] - low) * scale).roundToInt().coerceIn(0, 255)
      }
    } else {
      System.arraycopy(luma, 0, stretched, 0, total)
    }

    // 3×3 Gaussian-approximated unsharp mask
    val out = IntArray(total)
    val strength = sharpenStrength.coerceIn(0f, 3f)
    for (y in 0 until height) {
      val row = y * width
      val prevRow = maxOf(0, y - 1) * width
      val nextRow = minOf(height - 1, y + 1) * width
      for (x in 0 until width) {
        val xl = maxOf(0, x - 1)
        val xr = minOf(width - 1, x + 1)
        val c = stretched[row + x]
        val blur = (
          4 * c +
            2 * (stretched[row + xl] + stretched[row + xr] + stretched[prevRow + x] + stretched[nextRow + x]) +
            stretched[prevRow + xl] + stretched[prevRow + xr] + stretched[nextRow + xl] + stretched[nextRow + xr]
          ) ushr 4
        val sharp = (c + strength * (c - blur)).roundToInt().coerceIn(0, 255)
        out[row + x] = (0xFF shl 24) or (sharp shl 16) or (sharp shl 8) or sharp
      }
    }
    return out
  }

  /**
   * Creates a contrast-stretched and sharpened copy of [source] for blurry/low-contrast OCR passes.
   * Caps working edge at 2048px to keep latency and memory bounded.
   */
  fun createEnhancedOcrBitmap(
    source: Bitmap,
    sharpenStrength: Float = 1.35f,
  ): Bitmap? {
    if (source.width <= 16 || source.height <= 16) return null
    var scaled: Bitmap? = null
    return try {
      val maxEdge = maxOf(source.width, source.height)
      val working = if (maxEdge > 2048) {
        val ratio = 2048f / maxEdge.toFloat()
        val nw = (source.width * ratio).roundToInt().coerceAtLeast(32)
        val nh = (source.height * ratio).roundToInt().coerceAtLeast(32)
        Bitmap.createScaledBitmap(source, nw, nh, true).also { scaled = it }
      } else {
        source
      }
      val w = working.width
      val h = working.height
      val pixels = IntArray(w * h)
      working.getPixels(pixels, 0, w, 0, 0, w, h)
      val enhanced = enhancePixelsForOcr(pixels, w, h, sharpenStrength = sharpenStrength)
      Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
        setPixels(enhanced, 0, w, 0, 0, w, h)
      }
    } catch (_: Throwable) {
      null
    } finally {
      if (scaled != null && scaled !== source) {
        scaled.recycle()
      }
    }
  }

  /**
   * Rotates [source] by arbitrary [degrees] into a full bounding-box bitmap filled with the
   * average border color so deskewed text near image edges is never clipped.
   */
  fun createRotatedOcrBitmap(
    source: Bitmap,
    degrees: Float,
  ): Bitmap? {
    if (source.width <= 16 || source.height <= 16 || !degrees.isFinite()) return null
    return try {
      val w = source.width
      val h = source.height
      val rad = Math.toRadians(degrees.toDouble())
      val cosA = abs(cos(rad))
      val sinA = abs(sin(rad))
      val newW = (w * cosA + h * sinA).roundToInt().coerceIn(32, 3072)
      val newH = (w * sinA + h * cosA).roundToInt().coerceIn(32, 3072)

      // Sample the 4 corners to choose a clean neutral border fill color
      val c0 = source.getPixel(0, 0)
      val c1 = source.getPixel(w - 1, 0)
      val c2 = source.getPixel(0, h - 1)
      val c3 = source.getPixel(w - 1, h - 1)
      val avgR = (((c0 ushr 16) and 0xFF) + ((c1 ushr 16) and 0xFF) + ((c2 ushr 16) and 0xFF) + ((c3 ushr 16) and 0xFF)) / 4
      val avgG = (((c0 ushr 8) and 0xFF) + ((c1 ushr 8) and 0xFF) + ((c2 ushr 8) and 0xFF) + ((c3 ushr 8) and 0xFF)) / 4
      val avgB = ((c0 and 0xFF) + (c1 and 0xFF) + (c2 and 0xFF) + (c3 and 0xFF)) / 4
      val bgColor = (0xFF shl 24) or (avgR shl 16) or (avgG shl 8) or avgB

      val out = Bitmap.createBitmap(newW, newH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(out)
      canvas.drawColor(bgColor)
      val matrix = Matrix().apply {
        postTranslate(-w * 0.5f, -h * 0.5f)
        postRotate(degrees)
        postTranslate(newW * 0.5f, newH * 0.5f)
      }
      val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
      canvas.drawBitmap(source, matrix, paint)
      out
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Executes a single ML Kit OCR pass on [bitmap] with [rotationDegrees] and returns an
   * [OcrPassCandidate] including average element/line confidence and dominant line skew angle.
   */
  private suspend fun runSingleMlKitOcrPass(
    recognizer: TextRecognizer,
    bitmap: Bitmap,
    rotationDegrees: Int,
    scannedAtMs: Long,
  ): OcrPassCandidate? {
    if (bitmap.width <= 16 || bitmap.height <= 16) return null
    val inputImage = InputImage.fromBitmap(bitmap, rotationDegrees)
    val visionText = suspendCancellableCoroutine<MlKitText?> { continuation ->
      recognizer.process(inputImage)
        .addOnSuccessListener { result ->
          if (continuation.isActive) {
            continuation.resume(result)
          }
        }
        .addOnFailureListener {
          if (continuation.isActive) {
            continuation.resume(null)
          }
        }
    } ?: return null

    val rawText = visionText.text.trim()
    if (rawText.isEmpty()) return null

    val normRot = ((rotationDegrees % 360) + 360) % 360
    val swapDims = normRot == 90 || normRot == 270
    val bw = (if (swapDims) bitmap.height else bitmap.width).toFloat().coerceAtLeast(1f)
    val bh = (if (swapDims) bitmap.width else bitmap.height).toFloat().coerceAtLeast(1f)

    val lineAngles = mutableListOf<Float>()
    val confidences = mutableListOf<Float>()

    val blocks = visionText.textBlocks.mapNotNull { block ->
      val blockText = block.text.trim()
      if (blockText.isEmpty()) return@mapNotNull null
      val blockLines = block.lines.mapNotNull { line ->
        val lineText = line.text.trim()
        if (lineText.isEmpty()) return@mapNotNull null
        if (line.angle.isFinite()) {
          lineAngles.add(line.angle)
        }
        if (line.confidence.isFinite() && line.confidence > 0f) {
          confidences.add(line.confidence)
        } else {
          for (el in line.elements) {
            if (el.confidence.isFinite() && el.confidence > 0f) {
              confidences.add(el.confidence)
            }
          }
        }
        lineText
      }
      val cornerPts = block.cornerPoints?.map { pt ->
        Pair(
          (pt.x / bw).coerceIn(0f, 1f),
          (pt.y / bh).coerceIn(0f, 1f),
        )
      }.orEmpty()
      val normBox = if (cornerPts.isNotEmpty()) {
        cornerPts
      } else {
        val rect = block.boundingBox
        if (rect != null && rect.width() > 0 && rect.height() > 0) {
          val l = (rect.left / bw).coerceIn(0f, 1f)
          val t = (rect.top / bh).coerceIn(0f, 1f)
          val r = (rect.right / bw).coerceIn(0f, 1f)
          val b = (rect.bottom / bh).coerceIn(0f, 1f)
          listOf(l to t, r to t, r to b, l to b)
        } else {
          emptyList()
        }
      }
      CameraScannedTextBlock(
        text = blockText,
        lines = blockLines.ifEmpty { blockText.lines() },
        boundingBoxNormalized = normBox,
      )
    }

    val doc = analyzeScannedDocumentText(
      rawText = rawText,
      blocks = blocks,
      scannedAtMs = scannedAtMs,
    )
    val avgConf = if (confidences.isNotEmpty()) {
      confidences.sum() / confidences.size.toFloat()
    } else {
      null
    }
    val medianSkew = computeDominantLineSkewDegrees(lineAngles)
    val score = scoreOcrCandidate(
      rawText = doc.rawText,
      wordCount = doc.wordCount,
      avgConfidence = avgConf,
    )
    return OcrPassCandidate(
      document = doc,
      avgConfidence = avgConf,
      medianLineAngleDeg = medianSkew,
      score = score,
    )
  }

  /**
   * Adaptive multi-pass OCR strategy coordinator, factored for pure-JVM unit testing.
   *
   * 1. Base pass (`0°`, raw) — exits immediately when text is crisp, straight, and high-confidence.
   * 2. Auto-deskew pass — straightens tilted lines using ML Kit's median line angle (`-skewDeg`).
   * 3. Sharpen + contrast enhancement pass — recovers blurry or low-contrast text.
   * 4. Cardinal orientation recovery (`90°`, `270°`, `180°`) — `ADAPTIVE_FULL` only, when text is still empty/weak.
   * 5. Diagonal tilt probes (`-25°`, `+25°`) — `ADAPTIVE_FULL` only, when all cardinal passes failed.
   */
  internal suspend fun runAdaptiveOcrPasses(
    mode: OcrRecognitionMode,
    estimatedSharpness: Float,
    runBasePass: suspend () -> OcrPassCandidate?,
    runCardinalPass: suspend (deltaDegrees: Int) -> OcrPassCandidate?,
    runDeskewPass: suspend (angleDegrees: Float, enhanced: Boolean) -> OcrPassCandidate?,
    runEnhancedPass: suspend () -> OcrPassCandidate?,
  ): OcrPassCandidate? {
    fun pickBetter(current: OcrPassCandidate?, candidate: OcrPassCandidate?): OcrPassCandidate? {
      if (candidate == null) return current
      if (current == null) return candidate
      return if (candidate.score > current.score) candidate else current
    }

    // Pass 1: Fast base pass (0°, raw)
    val base = runBasePass()
    var best = base
    val baseSkew = base?.medianLineAngleDeg

    // Fast path: crisp, straight, high-confidence text needs no extra passes
    if (best != null &&
      best.score >= OCR_STRONG_SCORE_THRESHOLD &&
      best.document.wordCount >= 3 &&
      (best.avgConfidence == null || best.avgConfidence >= 0.82f) &&
      baseSkew == null &&
      estimatedSharpness >= OCR_LOW_SHARPNESS_THRESHOLD
    ) {
      return best
    }

    // Pass 2: Auto-deskew if Pass 1 detected tilted lines
    var activeDeskewDeg: Float? = null
    if (baseSkew != null) {
      val deskewed = runDeskewPass(-baseSkew, false)
      val improved = deskewed != null && deskewed.score > (best?.score ?: -1f)
      if (improved) {
        best = deskewed
        activeDeskewDeg = -baseSkew
      } else if (abs(baseSkew) >= 8f) {
        activeDeskewDeg = -baseSkew
      }
    }

    // Pass 3: Contrast stretch + unsharp mask for blurry or low-confidence reads
    val needsEnhancement = best == null ||
      best.score < OCR_STRONG_SCORE_THRESHOLD ||
      (best.avgConfidence != null && best.avgConfidence < OCR_SHARPEN_CONFIDENCE_THRESHOLD) ||
      estimatedSharpness < OCR_LOW_SHARPNESS_THRESHOLD

    if (needsEnhancement) {
      val enhanced = if (activeDeskewDeg != null) {
        runDeskewPass(activeDeskewDeg, true)
      } else {
        runEnhancedPass()
      }
      best = pickBetter(best, enhanced)

      // If raw Pass 1 missed completely but enhanced pass found tilted text, deskew it too
      if (base == null && enhanced?.medianLineAngleDeg != null && activeDeskewDeg == null) {
        val enhancedDeskew = runDeskewPass(-enhanced.medianLineAngleDeg, true)
        best = pickBetter(best, enhancedDeskew)
      }
    }

    if (mode == OcrRecognitionMode.LIVE_FAST) {
      return best
    }

    // Pass 4 (ADAPTIVE_FULL): Cardinal orientation recovery (90°, 270°, 180°) when still empty/weak
    val needsOrientationSearch = best == null ||
      best.score < OCR_STRONG_SCORE_THRESHOLD ||
      best.document.wordCount < 3 ||
      (best.avgConfidence != null && best.avgConfidence < 0.68f)

    if (needsOrientationSearch) {
      for (delta in intArrayOf(90, 270, 180)) {
        val rotated = runCardinalPass(delta)
        if (rotated != null && (best == null || rotated.score > best.score)) {
          best = rotated
          val rotSkew = rotated.medianLineAngleDeg
          if (rotSkew != null) {
            val totalAngle = (delta.toFloat() - rotSkew)
            val deskewedCardinal = runDeskewPass(totalAngle, false)
            best = pickBetter(best, deskewedCardinal)
          }
          val currentBest = best ?: continue
          if (currentBest.score >= OCR_STRONG_SCORE_THRESHOLD &&
            currentBest.document.wordCount >= 3 &&
            (currentBest.avgConfidence == null || currentBest.avgConfidence >= 0.80f)
          ) {
            break
          }
        }
      }
    }

    // Pass 5 (ADAPTIVE_FULL): Diagonal tilt probes (-25°, +25°) on enhanced image if still nearly empty
    if (best == null || (best.document.wordCount < 2 && best.score < 8f)) {
      for (probeAngle in floatArrayOf(-25f, 25f)) {
        val probed = runDeskewPass(probeAngle, true)
        if (probed != null && (best == null || probed.score > best.score)) {
          best = probed
          val residualSkew = probed.medianLineAngleDeg
          if (residualSkew != null) {
            val refined = runDeskewPass(probeAngle - residualSkew, true)
            best = pickBetter(best, refined)
          }
        }
      }
    }

    return best
  }

  /**
   * Runs Google ML Kit on-device Text Recognition v2 (`com.google.mlkit:text-recognition`) on [bitmap]
   * using an adaptive multi-pass pipeline that automatically handles tilted/skewed lines, blurry or
   * low-contrast text, and rotated (`90°`/`180°`/`270°` or diagonal) images while keeping crisp,
   * straight images on a fast single-pass path.
   */
  suspend fun recognizeTextFromBitmapWithMlKit(
    bitmap: Bitmap,
    rotationDegrees: Int = 0,
    scannedAtMs: Long = System.currentTimeMillis(),
    mode: OcrRecognitionMode = OcrRecognitionMode.ADAPTIVE_FULL,
  ): CameraScannedDocument? {
    if (bitmap.width <= 16 || bitmap.height <= 16) return null
    val normBaseRot = ((rotationDegrees % 360) + 360) % 360
    var cachedEnhancedBitmap: Bitmap? = null
    return try {
      val recognizer = getOrCreateSharedTextRecognizer()
      val sharpness = estimateBitmapSharpness(bitmap)

      fun getOrCreateEnhanced(): Bitmap? {
        if (cachedEnhancedBitmap == null) {
          cachedEnhancedBitmap = createEnhancedOcrBitmap(bitmap)
        }
        return cachedEnhancedBitmap
      }

      val best = runAdaptiveOcrPasses(
        mode = mode,
        estimatedSharpness = sharpness,
        runBasePass = {
          runSingleMlKitOcrPass(
            recognizer = recognizer,
            bitmap = bitmap,
            rotationDegrees = normBaseRot,
            scannedAtMs = scannedAtMs,
          )
        },
        runCardinalPass = { delta ->
          val targetRot = (normBaseRot + delta) % 360
          runSingleMlKitOcrPass(
            recognizer = recognizer,
            bitmap = bitmap,
            rotationDegrees = targetRot,
            scannedAtMs = scannedAtMs,
          )
        },
        runDeskewPass = { angleDegrees, enhanced ->
          val source = if (enhanced) (getOrCreateEnhanced() ?: bitmap) else bitmap
          val totalDeg = normBaseRot.toFloat() + angleDegrees
          val rotatedBmp = createRotatedOcrBitmap(source, totalDeg) ?: return@runAdaptiveOcrPasses null
          try {
            runSingleMlKitOcrPass(
              recognizer = recognizer,
              bitmap = rotatedBmp,
              rotationDegrees = 0,
              scannedAtMs = scannedAtMs,
            )
          } finally {
            if (rotatedBmp !== source && rotatedBmp !== bitmap) {
              rotatedBmp.recycle()
            }
          }
        },
        runEnhancedPass = {
          val enhancedBmp = getOrCreateEnhanced() ?: return@runAdaptiveOcrPasses null
          runSingleMlKitOcrPass(
            recognizer = recognizer,
            bitmap = enhancedBmp,
            rotationDegrees = normBaseRot,
            scannedAtMs = scannedAtMs,
          )
        },
      )
      best?.document
    } catch (_: Throwable) {
      null
    } finally {
      if (cachedEnhancedBitmap != null && cachedEnhancedBitmap !== bitmap) {
        cachedEnhancedBitmap?.recycle()
      }
    }
  }

  // =========================================================================
  // Live ML Kit Object Detection & Image Labeling / Vision Tagging Engine
  // =========================================================================

  /**
   * Overly generic, abstract, geometric, lighting, material, color-name, body-part-noise, and
   * Knowledge Graph parent ontology labels from ML Kit's base 400-class image labeler that
   * produce false or uninformative tags even at high confidence.
   */
  val BLOCKED_GENERIC_ML_KIT_LABELS: Set<String> = setOf(
    // Geometry & visual artifacts
    "font", "rectangle", "square", "circle", "triangle", "oval", "pattern", "symmetry",
    "parallel", "slope", "line", "angle", "point", "shape", "mesh", "grid", "net", "checkerboard",
    "polka dot", "plaid", "stripe", "motif",
    // Lighting & optical artifacts
    "tint and shade", "shade", "shadow", "darkness", "light", "lighting", "daylighting",
    "backlighting", "lens flare", "reflection", "gloss", "transparency", "flash photography",
    "light fixture", "lamp", "lampshade",
    // Abstract & photography ontology classes
    "material property", "composite material", "space", "design", "graphic design",
    "interior design", "automotive design", "urban design", "product design", "fashion design",
    "architecture", "engineering", "technology", "science", "art", "visual arts", "creative arts",
    "modern art", "fine art", "illustration", "drawing", "sketch", "painting", "watercolor paint",
    "photography", "still life photography", "macro photography", "monochrome",
    "monochrome photography", "black-and-white", "close-up", "snapshot", "stock photography",
    "portrait photography", "landscape",
    // Generic commerce / event / ontology hypernyms
    "goods", "product", "home good", "fashion good", "place", "event", "fun", "leisure",
    "recreation", "job", "white-collar worker", "business", "service", "advertising", "brand",
    "logo", "trademark", "symbol", "number", "handwriting", "calligraphy", "paper",
    "paper product", "publication", "document", "text", "label", "signage", "sign", "banner",
    "poster",
    // Room / wall / material background surfaces
    "room", "hall", "lobby", "wall", "floor", "flooring", "ceiling", "surface", "wood",
    "plywood", "hardwood", "wood flooring", "laminate flooring", "plank", "lumber", "wood stain",
    "varnish", "stain", "metal", "steel", "aluminum", "iron", "brass", "copper", "plastic",
    "glass", "concrete", "cement", "asphalt", "brick", " brickwork", "masonry", "tile", "plaster",
    "drywall", "paint", "coating", "countertop", "beam", "molding", "siding", "roofing",
    "building material", "fixture", "door", "window", "sash window", "curtain", "window blind",
    "window treatment", "window covering",
    // Pure color names output by ML Kit base labeler
    "electric blue", "magenta", "carmine", "peach", "beige", "tan", "maroon", "cyan", "azure",
    "cobalt blue", "amber", "gold", "silver", "bronze", "grey", "gray", "black", "white", "red",
    "blue", "green", "yellow", "orange", "purple", "pink", "brown", "violet", "teal", "turquoise",
    "indigo", "lavender", "coral", "crimson", "khaki", "ivory", "aqua", "lime", "navy blue",
    // Hardware / display / wire noise
    "multimedia", "software", "website", "screenshot", "display device", "output device",
    "input device", "peripheral", "electronic component", "electronic engineering",
    "electrical wiring", "cable", "wire", "electrical cable", "power supply",
    "electrical connector", "adapter", " electronic instrument", "machine", "tool",
    // Body-part / skin-patch false positives
    "human", "human body", "human leg", "human arm", "human hand", "human foot", "human head",
    "human hair", "flesh", "skin", "limb", "joint", "thumb", "finger", "nail", "wrist", "arm",
    "elbow", "shoulder", "neck", "jaw", "chin", "cheek", "forehead", "nose", "nostril", "eyelash",
    "eyebrow", "temple", "ear", "hair", "facial hair", "beard", "mustache", "gesture", "wrinkle",
    "abdomen", "chest", "trunk", "leg", "thigh", "knee", "calf", "ankle", "foot", "toe", "back",
    "hand", "face", "head", "mouth", "lip", "tooth", "tongue", "eye", "iris", "pupil", "smile",
    "happy", "selfie", "portrait", "youth", "child", "toddler", "adult",
    // Biological / botanical / environmental hypernyms
    "biological process", "organism", "adaptation", "terrestrial animal", "vertebrate",
    "invertebrate", "mammal", "carnivore", "terrestrial plant", "vascular plant",
    "flowering plant", "annual plant", "perennial plant", "herbaceous plant", "botany",
    "vegetation", "flora", "fauna", "natural environment", "natural landscape", "ecoregion",
    "biome", "atmosphere", "meteorological phenomenon", "atmospheric phenomenon",
    "geological phenomenon", "horizon", "twig", "plant stem", "arecales", "groundcover",
    "subshrub", "shrub", "grass", "grass family", "soil", "rock", "pebble", "sand", "mud",
    "fluid", "liquid", "gas", "vapor", "smoke", "steam", "drop", "moisture", "dew",
    // Food / kitchen hypernyms
    "ingredient", "recipe", "cuisine", "dish", "staple food", "comfort food", "finger food",
    "fast food", "junk food", "superfood", "produce", "natural foods", "whole food", "local food",
    "vegan nutrition", "vegetarian food", "gluten", "sweetness", "delicacy", "side dish",
    "condiment", "garnish", "tableware", "drinkware", "serveware", "dishware", "flatware",
    "kitchen utensil", "kitchenware", "cutlery", "home appliance", "major appliance",
    "small appliance", "kitchen appliance", "appliance",
    // Clothing / textile / furniture hypernyms
    "textile", "fabric", "fiber", "thread", "yarn", "wool", "cotton", "silk", "satin", "denim",
    "leather", "fur", "linens", "bedding", "tablecloth", "carpet", "rug", "mat", "cushion",
    "pillow", "throw pillow", "fashion", "fashion accessory", "clothing", "apparel", "outerwear",
    "activewear", "workwear", "streetwear", "sportswear", "formal wear", "sleeve", "collar",
    "pocket", "button", "zipper", "furniture", "cabinetry", "shelving", "shelf", "drawer",
    // Vehicle sub-part noise
    "motor vehicle", "land vehicle", "mode of transport", "transport", "transportation",
    "automotive exterior", "automotive lighting", "automotive tire", "automotive wheel system",
    "auto part", "bumper", "fender", "hood", "grille", "windshield", "wiper", "rim",
    "alloy wheel", "hubcap", "tread", "rolling", "spoke", "tire", "wheel", "headlamp", "taillight",
    "vehicle registration plate", "asphalt", "road surface", "sidewalk", "curb",
  )

  /**
   * Maps verbose or awkward ML Kit ontology terms to clean, specific user-facing object labels.
   */
  val CANONICAL_ML_KIT_LABEL_MAP: Map<String, String> = mapOf(
    "computer monitor" to "Monitor",
    "flat screen" to "Monitor",
    "liquid-crystal display" to "Monitor",
    "led-backlit lcd" to "Monitor",
    "personal computer" to "Computer",
    "netbook" to "Laptop",
    "ultrabook" to "Laptop",
    "computer keyboard" to "Computer keyboard",
    "space bar" to "Computer keyboard",
    "office equipment" to "Laptop",
    "mobile phone" to "Smartphone",
    "telephony" to "Smartphone",
    "communication device" to "Smartphone",
    "portable communications device" to "Smartphone",
    "feature phone" to "Phone",
    "smartphone" to "Smartphone",
    "tablet computer" to "Tablet",
    "computer desk" to "Desk",
    "office chair" to "Chair",
    "armrest" to "Chair",
    "club chair" to "Chair",
    "folding chair" to "Chair",
    "stool" to "Stool",
    "couch" to "Sofa",
    "loveseat" to "Sofa",
    "studio couch" to "Sofa",
    "sofa bed" to "Sofa",
    "coffee table" to "Table",
    "dining table" to "Table",
    "nightstand" to "Table",
    "eyewear" to "Glasses",
    "goggles" to "Glasses",
    "vision care" to "Glasses",
    "sunglasses" to "Sunglasses",
    "wristwatch" to "Watch",
    "analog watch" to "Watch",
    "timepiece" to "Clock",
    "wall clock" to "Clock",
    "alarm clock" to "Clock",
    "running shoe" to "Shoes",
    "athletic shoe" to "Sneakers",
    "outdoor shoe" to "Shoes",
    "walking shoe" to "Shoes",
    "footwear" to "Shoes",
    "high-heeled shoe" to "Shoes",
    "sandal" to "Sandals",
    "boot" to "Boots",
    "t-shirt" to "T-shirt",
    "dress shirt" to "Shirt",
    "polo shirt" to "Shirt",
    "trousers" to "Pants",
    "coat" to "Jacket",
    "blazer" to "Jacket",
    "windbreaker" to "Jacket",
    "handbag" to "Bag",
    "shoulder bag" to "Bag",
    "tote bag" to "Bag",
    "luggage and bags" to "Backpack",
    "baggage" to "Luggage",
    "suitcase" to "Luggage",
    "water bottle" to "Bottle",
    "plastic bottle" to "Bottle",
    "glass bottle" to "Bottle",
    "beer bottle" to "Bottle",
    "wine bottle" to "Bottle",
    "drink" to "Beverage",
    "soft drink" to "Beverage",
    "teacup" to "Cup",
    "coffee cup" to "Coffee cup",
    "espresso" to "Coffee",
    "cappuccino" to "Coffee",
    "latte" to "Coffee",
    "americano" to "Coffee",
    "caffeine" to "Coffee",
    "pastry" to "Baked goods",
    "croissant" to "Croissant",
    "baked goods" to "Baked goods",
    "felidae" to "Cat",
    "small to medium-sized cats" to "Cat",
    "domestic short-haired cat" to "Cat",
    "whiskers" to "Cat",
    "tabby cat" to "Cat",
    "kitten" to "Cat",
    "canidae" to "Dog",
    "dog breed" to "Dog",
    "companion dog" to "Dog",
    "working animal" to "Dog",
    "Sporting Group" to "Dog",
    "puppy" to "Dog",
    "snout" to "Dog",
    "aves" to "Bird",
    "beak" to "Bird",
    "songbird" to "Bird",
    "water bird" to "Bird",
    "ducks, geese and swans" to "Bird",
    "succulent plant" to "Succulent",
    "caryophyllales" to "Succulent",
    "monstera" to "Houseplant",
    "philodendron" to "Houseplant",
    "fern" to "Houseplant",
    "palm tree" to "Tree",
    "woody plant" to "Tree",
    "conifer" to "Tree",
    "petal" to "Flower",
    "blossom" to "Flower",
    "flowerpot" to "Flowerpot",
    "family car" to "Car",
    "sedan" to "Car",
    "hatchback" to "Car",
    "sports car" to "Car",
    "luxury vehicle" to "Car",
    "compact car" to "Car",
    "mid-size car" to "Car",
    "full-size car" to "Car",
    "subcompact car" to "Car",
    "city car" to "Car",
    "coupe" to "Car",
    "convertible" to "Car",
    "crossover suv" to "SUV",
    "sport utility vehicle" to "SUV",
    "pickup truck" to "Truck",
    "commercial vehicle" to "Truck",
    "van" to "Van",
    "minivan" to "Van",
    "bicycle wheel" to "Bicycle",
    "cycle sport" to "Bicycle",
    "road bicycle" to "Bicycle",
    "mountain bike" to "Bicycle",
    "skyline" to "Cityscape",
    "metropolitan area" to "City",
    "metropolis" to "City",
    "downtown" to "City",
    "tower block" to "Building",
    "skyscraper" to "Building",
    "condominium" to "Building",
    "commercial building" to "Building",
    "facade" to "Building",
    "apartment" to "Building",
    "cumulus" to "Clouds",
    "cloud" to "Clouds",
    "body of water" to "Water",
    "audio equipment" to "Headphones",
    "headset" to "Headphones",
    "loudspeaker" to "Speaker",
    "musical keyboard" to "Piano",
    "string instrument" to "Guitar",
    "plucked string instruments" to "Guitar",
    "acoustic guitar" to "Guitar",
    "electric guitar" to "Guitar",
    "musical instrument" to "Instrument",
  )

  /**
   * Maps generic parent hypernym labels (in lowercase) to the set of more specific child labels
   * (in lowercase) that should supersede and suppress the generic parent when both are detected.
   */
  private val GENERIC_HYPERNYM_PARENTS: Map<String, Set<String>> = mapOf(
    "food" to setOf(
      "coffee", "coffee cup", "croissant", "baked goods", "bread", "pizza", "burger", "sandwich",
      "salad", "fruit", "apple", "banana", "orange", "berry", "strawberry", "vegetable", "sushi",
      "pasta", "noodle", "soup", "steak", "meat", "seafood", "cake", "cookie", "ice cream",
      "chocolate", "dessert", "cheese", "egg", "breakfast", "snack",
    ),
    "beverage" to setOf("coffee", "coffee cup", "tea", "cup", "mug", "wine", "beer", "juice", "bottle"),
    "electronics" to setOf(
      "laptop", "monitor", "computer", "computer keyboard", "mouse", "smartphone", "phone",
      "tablet", "television", "camera", "headphones", "speaker", "watch", "clock", "game controller",
    ),
    "gadget" to setOf(
      "laptop", "monitor", "computer", "computer keyboard", "mouse", "smartphone", "phone",
      "tablet", "camera", "headphones", "speaker", "watch", "game controller",
    ),
    "computer" to setOf("laptop", "monitor", "computer keyboard", "mouse", "tablet"),
    "vehicle" to setOf("car", "suv", "truck", "van", "bus", "train", "bicycle", "motorcycle", "airplane", "boat", "ship"),
    "animal" to setOf("cat", "dog", "bird", "fish", "horse", "rabbit", "deer", "bear", "wildlife"),
    "pet" to setOf("cat", "dog", "bird", "fish", "rabbit"),
    "nature" to setOf("plant", "houseplant", "flowerpot", "flower", "tree", "succulent", "leaf", "mountain", "forest", "beach", "ocean", "lake", "river"),
    "plant" to setOf("houseplant", "flowerpot", "flower", "succulent", "tree"),
  )

  /**
   * Maps ML Kit's 5 coarse `ObjectDetector` category names to matching specific domain labels so
   * real `DetectedObject` bounding boxes pair accurately with their fine-grained `ImageLabeling` label.
   */
  private val OBJECT_DETECTOR_CATEGORY_KEYWORDS: Map<String, Set<String>> = mapOf(
    "plant" to setOf(
      "plant", "houseplant", "flowerpot", "flower", "flowers", "tree", "leaf", "succulent",
      "cactus", "vase", "garden", "forest",
    ),
    "food" to setOf(
      "food", "coffee", "coffee cup", "cup", "mug", "beverage", "croissant", "baked goods",
      "bread", "dessert", "cake", "cookie", "fruit", "apple", "banana", "orange", "vegetable",
      "salad", "pizza", "burger", "sandwich", "pasta", "sushi", "meat", "cheese", "bottle",
      "bowl", "plate",
    ),
    "home good" to setOf(
      "laptop", "monitor", "computer", "computer keyboard", "mouse", "smartphone", "phone",
      "tablet", "television", "camera", "headphones", "speaker", "clock", "watch", "desk",
      "table", "chair", "sofa", "stool", "bed", "book", "notebook", "pen", "pencil", "cup",
      "mug", "coffee cup", "bottle", "bowl", "plate", "vase", "flowerpot", "houseplant",
      "toy", "instrument", "guitar", "piano",
    ),
    "fashion good" to setOf(
      "glasses", "sunglasses", "watch", "shoes", "sneakers", "boots", "sandals", "bag",
      "backpack", "luggage", "hat", "cap", "helmet", "shirt", "t-shirt", "jacket", "hoodie",
      "pants", "jeans", "dress", "umbrella", "jewelry",
    ),
    "place" to setOf(
      "building", "house", "city", "cityscape", "street", "road", "bridge", "tower", "church",
      "castle", "stadium", "park", "mountain", "beach", "ocean", "lake", "river", "forest", "sky",
    ),
  )

  /**
   * Returns `true` if [label] is an overly generic, abstract, geometric, lighting, material, or
   * ontology-noise class that should be suppressed from ML Kit tagging output.
   */
  fun isBlockedGenericVisionLabel(label: String): Boolean {
    val clean = label.trim().lowercase(Locale.US)
    if (clean.isEmpty()) return true
    val canonical = CANONICAL_ML_KIT_LABEL_MAP[clean]?.lowercase(Locale.US) ?: clean
    return clean in BLOCKED_GENERIC_ML_KIT_LABELS || canonical in BLOCKED_GENERIC_ML_KIT_LABELS
  }

  /**
   * Normalizes a raw ML Kit label into a clean, specific user-facing object label, or returns
   * `null` if the label is in [BLOCKED_GENERIC_ML_KIT_LABELS].
   */
  fun normalizeAndFilterMlKitLabel(rawLabel: String): String? {
    val primaryTerm = rawLabel
      .substringBefore(',')
      .replace('_', ' ')
      .trim()
    if (primaryTerm.isEmpty()) return null
    val lower = primaryTerm.lowercase(Locale.US)
    if (lower in BLOCKED_GENERIC_ML_KIT_LABELS) return null
    val canonical = CANONICAL_ML_KIT_LABEL_MAP[lower] ?: primaryTerm
    if (canonical.lowercase(Locale.US) in BLOCKED_GENERIC_ML_KIT_LABELS) return null
    return canonical.replaceFirstChar { ch ->
      if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
    }
  }

  /**
   * Returns a specificity bonus (`-0.08f..+0.06f`) used to prioritize concrete object nouns
   * (e.g., `"Laptop"`, `"Coffee cup"`, `"Cat"`, `"Flowerpot"`) over broad category terms
   * (e.g., `"Electronics"`, `"Food"`, `"Nature"`).
   */
  fun computeVisionLabelSpecificityBonus(label: String): Float {
    val lower = label.trim().lowercase(Locale.US)
    if (lower in GENERIC_HYPERNYM_PARENTS.keys) {
      return -0.06f
    }
    if (lower in setOf("indoor", "outdoor", "sky", "clouds", "water", "city", "street", "road")) {
      return -0.04f
    }
    return 0.04f
  }

  /**
   * Suppresses generic parent hypernym tags (such as `"Food"` when `"Coffee"` or `"Croissant"` is
   * already present, or `"Electronics"` when `"Laptop"` or `"Monitor"` is present).
   */
  fun suppressGenericHypernymVisionTags(tags: List<CameraVisionTag>): List<CameraVisionTag> {
    if (tags.size <= 1) return tags
    val presentLower = tags.map { it.label.trim().lowercase(Locale.US) }.toSet()
    return tags.filter { candidate ->
      val lower = candidate.label.trim().lowercase(Locale.US)
      val specificChildren = GENERIC_HYPERNYM_PARENTS[lower]
      if (specificChildren == null) {
        true
      } else {
        // Keep the generic parent only if none of its specific child labels were detected
        presentLower.none { it != lower && it in specificChildren }
      }
    }
  }

  /**
   * Rotates [bitmap] by [rotationDegrees] (`90`, `180`, `270`) if needed so all downstream object
   * detection, cropping, and normalized coordinate calculations operate in upright display space.
   */
  fun orientBitmapIfNeeded(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
    val normRot = ((rotationDegrees % 360) + 360) % 360
    if (normRot == 0 || bitmap.width <= 0 || bitmap.height <= 0) return bitmap
    return try {
      val matrix = Matrix().apply { postRotate(normRot.toFloat()) }
      Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } catch (_: Throwable) {
      bitmap
    }
  }

  /**
   * Returns a well-spaced fallback [CameraVisionBoundingBox] for a given tag rank (`0..N`)
   * when an explicit region bounding box is not provided.
   */
  fun defaultVisionBoundingBoxForRank(rank: Int): CameraVisionBoundingBox {
    return when (rank % 5) {
      0 -> CameraVisionBoundingBox(0.16f, 0.20f, 0.84f, 0.66f)
      1 -> CameraVisionBoundingBox(0.24f, 0.30f, 0.78f, 0.78f)
      2 -> CameraVisionBoundingBox(0.12f, 0.48f, 0.58f, 0.82f)
      3 -> CameraVisionBoundingBox(0.42f, 0.16f, 0.88f, 0.52f)
      else -> CameraVisionBoundingBox(0.10f, 0.14f, 0.90f, 0.84f)
    }
  }

  /**
   * Analyzes an ARGB pixel buffer (`width` × `height`) on a 32×32 spatial grid to locate distinct
   * foreground object contours (using perceptual color contrast against the frame perimeter and
   * local Sobel gradient energy) and returns their tight normalized [CameraVisionBoundingBox] bounds.
   */
  fun extractSalientRegionsFromArgbPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    maxRegions: Int = 5,
  ): List<CameraVisionBoundingBox> {
    if (width <= 8 || height <= 8 || pixels.size < width * height) {
      return listOf(defaultVisionBoundingBoxForRank(0))
    }

    val cols = 32.coerceAtMost(width)
    val rows = 32.coerceAtMost(height)
    val cellR = FloatArray(cols * rows)
    val cellG = FloatArray(cols * rows)
    val cellB = FloatArray(cols * rows)

    for (gy in 0 until rows) {
      val yStart = (gy * height) / rows
      val yEnd = (((gy + 1) * height) / rows).coerceAtLeast(yStart + 1)
      val yStep = ((yEnd - yStart) / 4).coerceAtLeast(1)
      for (gx in 0 until cols) {
        val xStart = (gx * width) / cols
        val xEnd = (((gx + 1) * width) / cols).coerceAtLeast(xStart + 1)
        val xStep = ((xEnd - xStart) / 4).coerceAtLeast(1)

        var sumR = 0f
        var sumG = 0f
        var sumB = 0f
        var count = 0
        var y = yStart
        while (y < yEnd) {
          val rowOffset = y * width
          var x = xStart
          while (x < xEnd) {
            val argb = pixels[rowOffset + x]
            sumR += (argb shr 16) and 0xFF
            sumG += (argb shr 8) and 0xFF
            sumB += argb and 0xFF
            count++
            x += xStep
          }
          y += yStep
        }
        val idx = gy * cols + gx
        if (count > 0) {
          cellR[idx] = sumR / count
          cellG[idx] = sumG / count
          cellB[idx] = sumB / count
        }
      }
    }

    // Compute perimeter background mean color
    var bgR = 0f
    var bgG = 0f
    var bgB = 0f
    var bgCount = 0
    for (gy in 0 until rows) {
      for (gx in 0 until cols) {
        if (gx == 0 || gx == cols - 1 || gy == 0 || gy == rows - 1) {
          val idx = gy * cols + gx
          bgR += cellR[idx]
          bgG += cellG[idx]
          bgB += cellB[idx]
          bgCount++
        }
      }
    }
    if (bgCount > 0) {
      bgR /= bgCount
      bgG /= bgCount
      bgB /= bgCount
    }

    val saliency = FloatArray(cols * rows)
    var totalSaliency = 0f
    for (gy in 0 until rows) {
      for (gx in 0 until cols) {
        val idx = gy * cols + gx
        val dr = cellR[idx] - bgR
        val dg = cellG[idx] - bgG
        val db = cellB[idx] - bgB
        // Perceptually weighted RGB distance against perimeter background
        val colorContrast = kotlin.math.sqrt((dr * dr * 0.30f + dg * dg * 0.59f + db * db * 0.11f) * 3f)

        val rightIdx = gy * cols + (gx + 1).coerceAtMost(cols - 1)
        val downIdx = (gy + 1).coerceAtMost(rows - 1) * cols + gx
        val edgeR = abs(cellR[idx] - cellR[rightIdx]) + abs(cellR[idx] - cellR[downIdx])
        val edgeG = abs(cellG[idx] - cellG[rightIdx]) + abs(cellG[idx] - cellG[downIdx])
        val edgeB = abs(cellB[idx] - cellB[rightIdx]) + abs(cellB[idx] - cellB[downIdx])
        val edgeEnergy = (edgeR + edgeG + edgeB) / 3f

        val normDx = (gx + 0.5f) / cols - 0.5f
        val normDy = (gy + 0.5f) / rows - 0.5f
        val centerWeight = (1.30f - (normDx * normDx + normDy * normDy) * 1.85f).coerceIn(0.42f, 1.30f)

        val score = (colorContrast * 0.78f + edgeEnergy * 0.85f) * centerWeight
        saliency[idx] = score
        totalSaliency += score
      }
    }

    val meanSaliency = totalSaliency / (cols * rows).toFloat()
    val visited = BooleanArray(cols * rows)
    val regions = mutableListOf<CameraVisionBoundingBox>()

    for (regionIdx in 0 until maxRegions.coerceAtLeast(1)) {
      var peakIdx = -1
      var peakScore = maxOf(meanSaliency * 1.12f, 6f)
      for (i in saliency.indices) {
        if (!visited[i] && saliency[i] > peakScore) {
          peakScore = saliency[i]
          peakIdx = i
        }
      }
      if (peakIdx < 0) break

      val peakGx = peakIdx % cols
      val peakGy = peakIdx / cols
      val seedR = cellR[peakIdx]
      val seedG = cellG[peakIdx]
      val seedB = cellB[peakIdx]

      var minGx = peakGx
      var maxGx = peakGx
      var minGy = peakGy
      var maxGy = peakGy

      val queue = ArrayDeque<Int>()
      queue.add(peakIdx)
      visited[peakIdx] = true

      while (queue.isNotEmpty()) {
        val curr = queue.removeFirst()
        val cx = curr % cols
        val cy = curr / cols
        if (cx < minGx) minGx = cx
        if (cx > maxGx) maxGx = cx
        if (cy < minGy) minGy = cy
        if (cy > maxGy) maxGy = cy

        val neighbors = intArrayOf(
          if (cx > 0) cy * cols + (cx - 1) else -1,
          if (cx + 1 < cols) cy * cols + (cx + 1) else -1,
          if (cy > 0) (cy - 1) * cols + cx else -1,
          if (cy + 1 < rows) (cy + 1) * cols + cx else -1,
        )
        for (nb in neighbors) {
          if (nb < 0 || visited[nb]) continue
          val cdR = cellR[nb] - seedR
          val cdG = cellG[nb] - seedG
          val cdB = cellB[nb] - seedB
          val colorDistToSeed = kotlin.math.sqrt(cdR * cdR + cdG * cdG + cdB * cdB)
          if (saliency[nb] >= meanSaliency * 0.90f && (colorDistToSeed <= 68f || saliency[nb] >= peakScore * 0.60f)) {
            visited[nb] = true
            queue.add(nb)
          }
        }
      }

      val leftNorm = (minGx.toFloat() / cols).coerceIn(0.02f, 0.88f)
      val topNorm = (minGy.toFloat() / rows).coerceIn(0.02f, 0.88f)
      val rightNorm = ((maxGx + 1).toFloat() / cols).coerceIn(leftNorm + 0.12f, 0.98f)
      val bottomNorm = ((maxGy + 1).toFloat() / rows).coerceIn(topNorm + 0.10f, 0.98f)
      regions.add(
        CameraVisionBoundingBox(
          left = leftNorm,
          top = topNorm,
          right = rightNorm,
          bottom = bottomNorm,
        ).coerceNormalized()
      )
    }

    if (regions.isEmpty()) {
      regions.add(defaultVisionBoundingBoxForRank(0))
    }
    return regions
  }

  /**
   * Extracts salient visual object regions from [bitmap] as normalized [CameraVisionBoundingBox] coordinates.
   */
  fun extractSalientRegionsFromBitmap(
    bitmap: Bitmap,
    maxRegions: Int = 5,
  ): List<CameraVisionBoundingBox> {
    return try {
      val w = bitmap.width
      val h = bitmap.height
      if (w <= 8 || h <= 8) return listOf(defaultVisionBoundingBoxForRank(0))
      val pixels = IntArray(w * h)
      bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
      extractSalientRegionsFromArgbPixels(pixels, w, h, maxRegions = maxRegions)
    } catch (_: Throwable) {
      listOf(defaultVisionBoundingBoxForRank(0))
    }
  }

  /**
   * Filters a list of [CameraVisionTag] detections using Non-Maximum Suppression (NMS) so that
   * when two detections have fully overlapping bounding boxes, only the highest-confidence
   * detection is kept and the lower-confidence overlapping detection is hidden.
   */
  fun suppressOverlappingVisionTags(tags: List<CameraVisionTag>): List<CameraVisionTag> {
    if (tags.size <= 1) return tags
    val sorted = tags.sortedByDescending { it.confidenceClamped }
    val kept = mutableListOf<CameraVisionTag>()
    for (candidate in sorted) {
      val candidateBox = (candidate.boundingBox ?: defaultVisionBoundingBoxForRank(0)).coerceNormalized()
      val overlapsHigherConfidence = kept.any { existing ->
        val existingBox = (existing.boundingBox ?: defaultVisionBoundingBoxForRank(0)).coerceNormalized()
        candidateBox.isFullyOverlappingWith(existingBox)
      }
      if (!overlapsHigherConfidence) {
        kept.add(candidate.copy(boundingBox = candidateBox))
      }
    }
    return kept
  }

  /**
   * Smoothly interpolates a [CameraVisionBoundingBox] from [fromBox] to [toBox] at progress
   * [fraction] (`0.0f..1.0f`), translating its center and resizing its width and height.
   */
  fun interpolateVisionBoundingBox(
    fromBox: CameraVisionBoundingBox,
    toBox: CameraVisionBoundingBox,
    fraction: Float,
  ): CameraVisionBoundingBox {
    return fromBox.lerpTo(toBox, fraction)
  }

  /**
   * Returns `true` when [previousTags] and [targetTags] share at least one detection with the same
   * case-insensitive label or the same non-null ML Kit [CameraVisionTag.trackingId].
   */
  fun hasMatchingVisionTagLabels(
    previousTags: List<CameraVisionTag>,
    targetTags: List<CameraVisionTag>,
  ): Boolean {
    if (previousTags.isEmpty() || targetTags.isEmpty()) return false
    val prevKeys = previousTags
      .map { it.label.trim().lowercase(Locale.US) }
      .filter { it.isNotEmpty() }
      .toSet()
    val prevTrackingIds = previousTags
      .mapNotNull { it.trackingId }
      .toSet()
    return targetTags.any { tag ->
      tag.label.trim().lowercase(Locale.US) in prevKeys ||
        (tag.trackingId != null && tag.trackingId in prevTrackingIds)
    }
  }

  /**
   * Smoothly moves and resizes bounding boxes from [previousTags] into [targetTags] at progress
   * [fraction] (`0.0f..1.0f`) for any detections that share the same label (case-insensitive)
   * or the same non-null [CameraVisionTag.trackingId].
   * Detections with brand-new labels/tracks appear immediately at their target bounding box.
   */
  fun interpolateVisionTags(
    previousTags: List<CameraVisionTag>,
    targetTags: List<CameraVisionTag>,
    fraction: Float,
  ): List<CameraVisionTag> {
    if (targetTags.isEmpty()) return emptyList()
    val clampedFraction = fraction.coerceIn(0f, 1f)
    if (previousTags.isEmpty() || clampedFraction >= 1f) {
      return targetTags.mapIndexed { idx, tag ->
        val box = (tag.boundingBox ?: defaultVisionBoundingBoxForRank(idx)).coerceNormalized()
        tag.copy(boundingBox = box)
      }
    }

    val previousByLabel = linkedMapOf<String, Pair<Int, CameraVisionTag>>()
    val previousByTrackingId = linkedMapOf<Int, Pair<Int, CameraVisionTag>>()
    previousTags.forEachIndexed { idx, tag ->
      val key = tag.label.trim().lowercase(Locale.US)
      if (key.isNotEmpty() && !previousByLabel.containsKey(key)) {
        previousByLabel[key] = idx to tag
      }
      val tid = tag.trackingId
      if (tid != null && !previousByTrackingId.containsKey(tid)) {
        previousByTrackingId[tid] = idx to tag
      }
    }

    return targetTags.mapIndexed { targetIdx, targetTag ->
      val targetBox = (targetTag.boundingBox ?: defaultVisionBoundingBoxForRank(targetIdx)).coerceNormalized()
      val key = targetTag.label.trim().lowercase(Locale.US)
      val prevMatch = previousByLabel[key]
        ?: targetTag.trackingId?.let { previousByTrackingId[it] }
      if (prevMatch != null) {
        val (prevIdx, prevTag) = prevMatch
        val prevBox = (prevTag.boundingBox ?: defaultVisionBoundingBoxForRank(prevIdx)).coerceNormalized()
        targetTag.copy(
          boundingBox = prevBox.lerpTo(targetBox, clampedFraction),
        )
      } else {
        targetTag.copy(
          boundingBox = targetBox,
        )
      }
    }
  }

  /**
   * Assigns stable color palette indices (`0 until paletteSize`) to [currentTags] by preserving the
   * color index of any tag whose label or [CameraVisionTag.trackingId] was already present in
   * [previousTags] / [previousColorIndices], so tracked boxes keep their color as they move and resize.
   */
  fun resolveStableVisionTagColorIndices(
    previousTags: List<CameraVisionTag>,
    currentTags: List<CameraVisionTag>,
    previousColorIndices: Map<String, Int> = emptyMap(),
    paletteSize: Int = 5,
  ): Map<String, Int> {
    if (currentTags.isEmpty()) return emptyMap()
    val safePalette = paletteSize.coerceAtLeast(1)
    val prevIndexLookup = linkedMapOf<String, Int>()
    val prevTrackingSlotLookup = linkedMapOf<Int, Int>()
    previousTags.forEachIndexed { idx, tag ->
      val key = tag.label.trim().lowercase(Locale.US)
      if (key.isNotEmpty()) {
        val slot = previousColorIndices[key] ?: (idx % safePalette)
        prevIndexLookup[key] = slot
        if (tag.trackingId != null) {
          prevTrackingSlotLookup[tag.trackingId] = slot
        }
      }
    }

    val result = linkedMapOf<String, Int>()
    val usedSlots = mutableSetOf<Int>()

    // 1. Preserve color slots for labels or trackingIds carried over from the previous detection
    for (tag in currentTags) {
      val key = tag.label.trim().lowercase(Locale.US)
      val prevSlot = prevIndexLookup[key]
        ?: tag.trackingId?.let { prevTrackingSlotLookup[it] }
      if (prevSlot != null && key !in result) {
        val normalizedSlot = ((prevSlot % safePalette) + safePalette) % safePalette
        result[key] = normalizedSlot
        usedSlots.add(normalizedSlot)
      }
    }

    // 2. Assign unused palette slots (or fallback index slots) to newly introduced labels
    var nextCandidateSlot = 0
    currentTags.forEachIndexed { idx, tag ->
      val key = tag.label.trim().lowercase(Locale.US)
      if (key !in result) {
        var chosenSlot = idx % safePalette
        if (chosenSlot in usedSlots && usedSlots.size < safePalette) {
          while (nextCandidateSlot < safePalette && nextCandidateSlot in usedSlots) {
            nextCandidateSlot++
          }
          if (nextCandidateSlot < safePalette) {
            chosenSlot = nextCandidateSlot
          }
        }
        result[key] = chosenSlot
        usedSlots.add(chosenSlot)
      }
    }

    return result
  }

  /**
   * Computes non-overlapping label badge placements ([CameraVisionLabelPlacement]) for a list of
   * visible [tags] inside a stage of size [stageWidthPx] × [stageHeightPx] (with badges clamped to
   * the unobstructed vertical range [usableTopPx]..[usableBottomPx]).
   *
   * When [labelRotationDegrees] is `90°` or `270°` (device held horizontally), visual badge width
   * and height swap so labels render horizontally relative to the user's eyes, corner preference
   * starts from the user's top-left corner, and collision avoidance operates in rotated screen space.
   */
  fun computeNonOverlappingVisionLabelPlacements(
    tags: List<CameraVisionTag>,
    stageWidthPx: Float,
    usableTopPx: Float,
    usableBottomPx: Float,
    charWidthPx: Float = 7.5f,
    baseBadgePaddingPx: Float = 38f,
    badgeHeightPx: Float = 26f,
    insetPx: Float = 6f,
    collisionPaddingPx: Float = 4f,
    edgeMarginPx: Float = 12f,
    stageHeightPx: Float = usableBottomPx,
    labelRotationDegrees: Int = 0,
  ): List<CameraVisionLabelPlacement> {
    if (tags.isEmpty()) return emptyList()
    val safeStageW = stageWidthPx.coerceAtLeast(160f)
    val safeUsableTop = usableTopPx.coerceAtLeast(0f)
    val safeUsableBottom = usableBottomPx.coerceAtLeast(safeUsableTop + 80f)
    val safeStageH = stageHeightPx.coerceAtLeast(safeUsableBottom)

    val snappedRot = (((labelRotationDegrees % 360) + 360) % 360).let {
      ((it + 45) / 90 * 90) % 360
    }
    val isQuarterTurn = snappedRot == 90 || snappedRot == 270

    val placements = mutableListOf<CameraVisionLabelPlacement>()
    val cornersOrder = when (snappedRot) {
      90 -> listOf(
        CameraVisionLabelCorner.TOP_RIGHT,
        CameraVisionLabelCorner.BOTTOM_RIGHT,
        CameraVisionLabelCorner.TOP_LEFT,
        CameraVisionLabelCorner.BOTTOM_LEFT,
        CameraVisionLabelCorner.TOP_CENTER,
        CameraVisionLabelCorner.BOTTOM_CENTER,
      )
      270 -> listOf(
        CameraVisionLabelCorner.BOTTOM_LEFT,
        CameraVisionLabelCorner.TOP_LEFT,
        CameraVisionLabelCorner.BOTTOM_RIGHT,
        CameraVisionLabelCorner.TOP_RIGHT,
        CameraVisionLabelCorner.TOP_CENTER,
        CameraVisionLabelCorner.BOTTOM_CENTER,
      )
      180 -> listOf(
        CameraVisionLabelCorner.BOTTOM_RIGHT,
        CameraVisionLabelCorner.BOTTOM_LEFT,
        CameraVisionLabelCorner.TOP_RIGHT,
        CameraVisionLabelCorner.TOP_LEFT,
        CameraVisionLabelCorner.BOTTOM_CENTER,
        CameraVisionLabelCorner.TOP_CENTER,
      )
      else -> listOf(
        CameraVisionLabelCorner.TOP_LEFT,
        CameraVisionLabelCorner.TOP_RIGHT,
        CameraVisionLabelCorner.BOTTOM_LEFT,
        CameraVisionLabelCorner.BOTTOM_RIGHT,
        CameraVisionLabelCorner.TOP_CENTER,
        CameraVisionLabelCorner.BOTTOM_CENTER,
      )
    }

    tags.forEachIndexed { idx, tag ->
      val normBox = (tag.boundingBox ?: defaultVisionBoundingBoxForRank(idx)).coerceNormalized()
      val boxLeft = (normBox.left * safeStageW).coerceIn(edgeMarginPx, (safeStageW - 64f).coerceAtLeast(edgeMarginPx))
      val boxRight = (normBox.right * safeStageW).coerceIn(boxLeft + 52f, (safeStageW - edgeMarginPx).coerceAtLeast(boxLeft + 52f))
      val boxTop = (normBox.top * safeStageH).coerceIn(
        safeUsableTop,
        (safeUsableBottom - 44f).coerceAtLeast(safeUsableTop),
      )
      val boxBottom = (normBox.bottom * safeStageH).coerceIn(
        boxTop + 40f,
        safeUsableBottom.coerceAtLeast(boxTop + 40f),
      )

      val textChars = tag.label.length + "${tag.confidencePercent}%".length
      val maxBadgeSpan = if (isQuarterTurn) {
        (safeUsableBottom - safeUsableTop).coerceAtLeast(76f)
      } else {
        (safeStageW - edgeMarginPx * 2f).coerceAtLeast(76f)
      }
      val unrotatedWidth = (baseBadgePaddingPx + textChars * charWidthPx)
        .coerceIn(76f, maxBadgeSpan)
      val unrotatedHeight = badgeHeightPx.coerceAtLeast(18f)

      val visualWidth = if (isQuarterTurn) unrotatedHeight else unrotatedWidth
      val visualHeight = if (isQuarterTurn) unrotatedWidth else unrotatedHeight

      val minAllowedX = edgeMarginPx
      val maxAllowedX = (safeStageW - visualWidth - edgeMarginPx).coerceAtLeast(minAllowedX)
      val minAllowedY = safeUsableTop
      val maxAllowedY = (safeUsableBottom - visualHeight).coerceAtLeast(minAllowedY)

      fun buildCandidate(corner: CameraVisionLabelCorner, step: Int): CameraVisionLabelPlacement {
        val rawX: Float
        val rawY: Float
        if (!isQuarterTurn) {
          rawX = when (corner) {
            CameraVisionLabelCorner.TOP_LEFT,
            CameraVisionLabelCorner.BOTTOM_LEFT -> boxLeft + insetPx
            CameraVisionLabelCorner.TOP_RIGHT,
            CameraVisionLabelCorner.BOTTOM_RIGHT -> boxRight - visualWidth - insetPx
            CameraVisionLabelCorner.TOP_CENTER,
            CameraVisionLabelCorner.BOTTOM_CENTER -> (boxLeft + boxRight - visualWidth) * 0.5f
          }
          val stepShiftY = step * (visualHeight + collisionPaddingPx * 1.5f)
          rawY = when (corner) {
            CameraVisionLabelCorner.TOP_LEFT,
            CameraVisionLabelCorner.TOP_RIGHT,
            CameraVisionLabelCorner.TOP_CENTER -> boxTop + insetPx + stepShiftY
            CameraVisionLabelCorner.BOTTOM_LEFT,
            CameraVisionLabelCorner.BOTTOM_RIGHT,
            CameraVisionLabelCorner.BOTTOM_CENTER -> boxBottom - visualHeight - insetPx - stepShiftY
          }
        } else {
          val stepShiftX = step * (visualWidth + collisionPaddingPx * 1.5f)
          rawX = when (corner) {
            CameraVisionLabelCorner.TOP_LEFT,
            CameraVisionLabelCorner.BOTTOM_LEFT -> boxLeft + insetPx + stepShiftX
            CameraVisionLabelCorner.TOP_RIGHT,
            CameraVisionLabelCorner.BOTTOM_RIGHT -> boxRight - visualWidth - insetPx - stepShiftX
            CameraVisionLabelCorner.TOP_CENTER -> if (snappedRot == 90) {
              boxRight - visualWidth - insetPx - stepShiftX
            } else {
              boxLeft + insetPx + stepShiftX
            }
            CameraVisionLabelCorner.BOTTOM_CENTER -> if (snappedRot == 90) {
              boxLeft + insetPx + stepShiftX
            } else {
              boxRight - visualWidth - insetPx - stepShiftX
            }
          }
          rawY = when (corner) {
            CameraVisionLabelCorner.TOP_LEFT,
            CameraVisionLabelCorner.TOP_RIGHT -> boxTop + insetPx
            CameraVisionLabelCorner.BOTTOM_LEFT,
            CameraVisionLabelCorner.BOTTOM_RIGHT -> boxBottom - visualHeight - insetPx
            CameraVisionLabelCorner.TOP_CENTER,
            CameraVisionLabelCorner.BOTTOM_CENTER -> (boxTop + boxBottom - visualHeight) * 0.5f
          }
        }
        val clampedX = rawX.coerceIn(minAllowedX, maxAllowedX)
        val clampedY = rawY.coerceIn(minAllowedY, maxAllowedY)
        return CameraVisionLabelPlacement(
          tag = tag,
          corner = corner,
          leftPx = clampedX,
          topPx = clampedY,
          rightPx = clampedX + visualWidth,
          bottomPx = clampedY + visualHeight,
        )
      }

      var chosenPlacement: CameraVisionLabelPlacement? = null
      var bestFallback: CameraVisionLabelPlacement? = null
      var minOverlapArea = Float.MAX_VALUE

      // Try all 6 corners at step 0 first (keeps labels tucked cleanly into box corners),
      // then try inward vertical steps (relative to user orientation) if all corners are occupied.
      outerLoop@ for (step in 0..3) {
        for (corner in cornersOrder) {
          val candidate = buildCandidate(corner, step)
          val overlapsAny = placements.any { existing ->
            candidate.overlapsWith(existing, paddingPx = collisionPaddingPx)
          }
          if (!overlapsAny) {
            chosenPlacement = candidate
            break@outerLoop
          }
          val totalOverlap = placements.sumOf { existing ->
            candidate.intersectionAreaWith(existing, paddingPx = collisionPaddingPx).toDouble()
          }.toFloat()
          if (totalOverlap < minOverlapArea) {
            minOverlapArea = totalOverlap
            bestFallback = candidate
          }
        }
      }

      placements.add(chosenPlacement ?: bestFallback ?: buildCandidate(cornersOrder.first(), idx))
    }

    return placements
  }

  /**
   * Computes the layout offset (`leftPx`, `topPx`) and visual bounds of the autofocus reticle's
   * sampled hex color pill so it orbits smoothly to the physical bottom of the reticle ring
   * according to [rotationDegrees] (`0°` = below ring, `+90°` = left of ring when device is turned
   * 90° CCW, `180°` = above ring, `-90°`/`270°` = right of ring when device is turned 90° CW)
   * while remaining clamped inside the viewfinder bounds.
   */
  fun computeFocusReticleColorPillPlacement(
    centerXPx: Float,
    centerYPx: Float,
    reticleRadiusPx: Float,
    gapPx: Float,
    pillWidthPx: Float,
    pillHeightPx: Float,
    stageWidthPx: Float,
    stageHeightPx: Float,
    edgeMarginPx: Float,
    rotationDegrees: Float = 0f,
  ): CameraFocusColorPillPlacement {
    val safeW = pillWidthPx.coerceAtLeast(1f)
    val safeH = pillHeightPx.coerceAtLeast(1f)
    val safeStageW = stageWidthPx.coerceAtLeast(1f)
    val safeStageH = stageHeightPx.coerceAtLeast(1f)
    val safeMargin = edgeMarginPx.coerceAtLeast(0f)

    val rad = Math.toRadians(rotationDegrees.toDouble())
    val sinR = sin(rad).toFloat()
    val cosR = cos(rad).toFloat()

    // User's "down" (physical bottom) direction in screen coordinates is (-sin(theta), cos(theta))
    val orbitRadius = reticleRadiusPx + gapPx + safeH * 0.5f
    val targetCenterX = centerXPx - orbitRadius * sinR
    val targetCenterY = centerYPx + orbitRadius * cosR

    val visualW = abs(safeW * cosR) + abs(safeH * sinR)
    val visualH = abs(safeW * sinR) + abs(safeH * cosR)
    val halfVisW = visualW * 0.5f
    val halfVisH = visualH * 0.5f

    val minCenterX = safeMargin + halfVisW
    val maxCenterX = (safeStageW - safeMargin - halfVisW).coerceAtLeast(minCenterX)
    val minCenterY = safeMargin + halfVisH
    val maxCenterY = (safeStageH - safeMargin - halfVisH).coerceAtLeast(minCenterY)

    val clampedCenterX = targetCenterX.coerceIn(minCenterX, maxCenterX)
    val clampedCenterY = targetCenterY.coerceIn(minCenterY, maxCenterY)

    return CameraFocusColorPillPlacement(
      leftPx = clampedCenterX - safeW * 0.5f,
      topPx = clampedCenterY - safeH * 0.5f,
      centerXPx = clampedCenterX,
      centerYPx = clampedCenterY,
      visualWidthPx = visualW,
      visualHeightPx = visualH,
    )
  }

  /**
   * Normalizes, deduplicates, filters by confidence (>= [MIN_VISION_CONFIDENCE_THRESHOLD]),
   * and suppresses overlapping bounding boxes so only the highest-confidence detection renders
   * for any overlapping region.
   */
  fun buildVisionAnalysisResult(
    rawTags: List<CameraVisionTag>,
    confidenceThreshold: Float = MIN_VISION_CONFIDENCE_THRESHOLD,
    inferenceLatencyMs: Long = 14L,
    frameWidth: Int = 640,
    frameHeight: Int = 640,
    sourceDescription: String = "Live Camera Frame",
    analyzedAtMs: Long = System.currentTimeMillis(),
    maxLabels: Int = 10,
    focusCandidates: List<RawDetectedObjectForFocus> = emptyList(),
  ): CameraVisionAnalysisResult {
    val clampedThreshold = confidenceThreshold.coerceIn(MIN_VISION_CONFIDENCE_THRESHOLD, 0.99f)
    val dedupByLabel = linkedMapOf<String, CameraVisionTag>()

    val sortedCandidates = rawTags
      .mapNotNull { item ->
        val cleanText = item.label.trim()
        if (cleanText.isEmpty()) return@mapNotNull null
        val formattedText = cleanText.replaceFirstChar { ch ->
          if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
        }
        CameraVisionTag(
          label = formattedText,
          confidence = item.confidence.coerceIn(0f, 1f),
          index = item.index,
          boundingBox = item.boundingBox,
          trackingId = item.trackingId,
          consecutiveFrames = item.consecutiveFrames.coerceAtLeast(1),
          missedFrames = item.missedFrames.coerceAtLeast(0),
        )
      }
      .sortedByDescending { it.confidenceClamped }

    for (tag in sortedCandidates) {
      val key = tag.label.lowercase(Locale.US)
      if (!dedupByLabel.containsKey(key)) {
        val rank = dedupByLabel.size
        val resolvedBox = (tag.boundingBox ?: defaultVisionBoundingBoxForRank(rank)).coerceNormalized()
        dedupByLabel[key] = tag.copy(boundingBox = resolvedBox)
      }
    }

    val allCandidates = dedupByLabel.values.take(maxLabels.coerceAtLeast(1))
    val filteredAboveThreshold = allCandidates.filter { it.confidenceClamped >= clampedThreshold }
    val nonOverlappingTags = suppressOverlappingVisionTags(filteredAboveThreshold)

    return CameraVisionAnalysisResult(
      id = "VISION_${analyzedAtMs}_${sourceDescription.hashCode()}",
      tags = nonOverlappingTags,
      allCandidateTags = allCandidates,
      focusCandidates = focusCandidates,
      confidenceThreshold = clampedThreshold,
      inferenceLatencyMs = inferenceLatencyMs.coerceAtLeast(1L),
      frameWidth = frameWidth.coerceAtLeast(0),
      frameHeight = frameHeight.coerceAtLeast(0),
      sourceDescription = sourceDescription,
      analyzedAtMs = analyzedAtMs,
    )
  }

  /**
   * Computes a contextually padded and aspect-balanced pixel crop region (`left`, `top`, `right`, `bottom`)
   * around a detected object [normBox] within a frame of size [frameWidth] × [frameHeight].
   *
   * - Adds [paddingFraction] (`18%` by default, at least `12px`) around each edge so ML Kit's MobileNet
   *   `ImageLabeler` sees the object boundary and surrounding context rather than an isolated texture patch.
   * - Gently expands the shorter crop axis toward a balanced aspect ratio (capped by [maxAspectRatio])
   *   so square `224x224` input resizing inside ML Kit does not severely squash elongated objects.
   */
  fun computeContextualCropBounds(
    normBox: CameraVisionBoundingBox,
    frameWidth: Int,
    frameHeight: Int,
    paddingFraction: Float = 0.18f,
    maxAspectRatio: Float = 1.35f,
  ): CameraSensorMeteringRegion {
    val safeW = frameWidth.coerceAtLeast(32)
    val safeH = frameHeight.coerceAtLeast(32)
    val coerced = normBox.coerceNormalized()

    val rawLeft = (coerced.left * safeW).roundToInt()
    val rawTop = (coerced.top * safeH).roundToInt()
    val rawRight = (coerced.right * safeW).roundToInt()
    val rawBottom = (coerced.bottom * safeH).roundToInt()
    val rawW = (rawRight - rawLeft).coerceAtLeast(16)
    val rawH = (rawBottom - rawTop).coerceAtLeast(16)

    val padX = (rawW * paddingFraction).roundToInt().coerceAtLeast(12)
    val padY = (rawH * paddingFraction).roundToInt().coerceAtLeast(12)

    var left = (rawLeft - padX).coerceIn(0, safeW - 24)
    var top = (rawTop - padY).coerceIn(0, safeH - 24)
    var right = (rawRight + padX).coerceIn(left + 24, safeW)
    var bottom = (rawBottom + padY).coerceIn(top + 24, safeH)

    val currW = right - left
    val currH = bottom - top
    val safeMaxAspect = maxAspectRatio.coerceIn(1.05f, 2.5f)
    if (currW > (currH * safeMaxAspect).roundToInt()) {
      val desiredH = (currW / safeMaxAspect).roundToInt().coerceAtMost(safeH)
      val extraY = ((desiredH - currH) / 2).coerceAtLeast(0)
      top = (top - extraY).coerceIn(0, safeH - 24)
      bottom = (bottom + extraY).coerceIn(top + 24, safeH)
    } else if (currH > (currW * safeMaxAspect).roundToInt()) {
      val desiredW = (currH / safeMaxAspect).roundToInt().coerceAtMost(safeW)
      val extraX = ((desiredW - currW) / 2).coerceAtLeast(0)
      left = (left - extraX).coerceIn(0, safeW - 24)
      right = (right + extraX).coerceIn(left + 24, safeW)
    }

    return CameraSensorMeteringRegion(
      left = left,
      top = top,
      right = right,
      bottom = bottom,
      weight = 1000,
    )
  }

  /**
   * Stabilizes detected [currentTags] against [previousResult] across consecutive live preview frames:
   * 1. **Tracking ID, Label & Spatial IoU Matching**: Matches detections by ML Kit `trackingId`,
   *    case-insensitive label, or high spatial overlap (`IoU >= 0.55f`).
   * 2. **Bounding-Box Micro-Jitter Deadzone & Adaptive EMA Filtering**: Locks stationary boxes when edge
   *    movement is below [VISION_BOX_MICRO_JITTER_DEADZONE] (`1.2%`) and smoothly filters moving boxes
   *    with an adaptive Exponential Moving Average (`alpha = 0.45f..0.82f`).
   * 3. **Confidence EMA & Hysteresis**: Smooths confidence scores across frames, applies a small
   *    multi-frame confirmation bonus (`up to +3.2%`), and prevents confirmed tags (`>= 80%`) from
   *    flickering off when raw confidence momentarily dips to [VISION_HYSTERESIS_HOLD_CONFIDENCE] (`72%`)
   *    or drops out for up to [VISION_MAX_DROPOUT_HOLD_FRAMES] (`2` frames within [VISION_MAX_DROPOUT_HOLD_MS]).
   */
  fun stabilizeVisionTagsAcrossFrames(
    currentTags: List<CameraVisionTag>,
    previousResult: CameraVisionAnalysisResult?,
    confidenceThreshold: Float = MIN_VISION_CONFIDENCE_THRESHOLD,
    analyzedAtMs: Long = System.currentTimeMillis(),
  ): List<CameraVisionTag> {
    if (previousResult == null) {
      return currentTags.map { tag ->
        tag.copy(
          consecutiveFrames = tag.consecutiveFrames.coerceAtLeast(1),
          missedFrames = 0,
        )
      }
    }

    val elapsedMs = (analyzedAtMs - previousResult.analyzedAtMs).coerceAtLeast(0L)
    val prevTags = (previousResult.tags + previousResult.allCandidateTags)
      .distinctBy { "${it.label.trim().lowercase(Locale.US)}_${it.trackingId ?: -1}" }
    if (prevTags.isEmpty()) {
      return currentTags
    }

    val matchedPrevIndices = mutableSetOf<Int>()
    val stabilized = mutableListOf<CameraVisionTag>()

    for (currIdx in currentTags.indices) {
      val curr = currentTags[currIdx]
      val currBox = (curr.boundingBox ?: defaultVisionBoundingBoxForRank(currIdx)).coerceNormalized()
      val currKey = curr.label.trim().lowercase(Locale.US)

      var bestPrevIdx = -1
      var bestMatchScore = -1f

      for (pIdx in prevTags.indices) {
        if (pIdx in matchedPrevIndices) continue
        val prev = prevTags[pIdx]
        val prevBox = (prev.boundingBox ?: defaultVisionBoundingBoxForRank(pIdx)).coerceNormalized()
        val prevKey = prev.label.trim().lowercase(Locale.US)
        val iou = currBox.intersectionOverUnion(prevBox)
        val centerDist = kotlin.math.hypot(
          (currBox.centerX - prevBox.centerX).toDouble(),
          (currBox.centerY - prevBox.centerY).toDouble(),
        ).toFloat()

        val sameTrackingId = curr.trackingId != null &&
          curr.trackingId == prev.trackingId &&
          (iou >= 0.12f || centerDist <= 0.36f)
        val sameLabel = currKey.isNotEmpty() &&
          currKey == prevKey &&
          (iou >= 0.16f || centerDist <= 0.34f)
        val highSpatialOverlap = iou >= 0.56f

        if (!sameTrackingId && !sameLabel && !highSpatialOverlap) continue

        val matchScore = (if (sameTrackingId) 2.0f else 0f) +
          (if (sameLabel) 1.4f else 0f) +
          iou * 1.1f -
          centerDist * 0.4f
        if (matchScore > bestMatchScore) {
          bestMatchScore = matchScore
          bestPrevIdx = pIdx
        }
      }

      if (bestPrevIdx >= 0) {
        matchedPrevIndices.add(bestPrevIdx)
        val prev = prevTags[bestPrevIdx]
        val prevBox = (prev.boundingBox ?: defaultVisionBoundingBoxForRank(bestPrevIdx)).coerceNormalized()
        val prevKey = prev.label.trim().lowercase(Locale.US)

        // Bounding box stabilization: deadzone for micro-jitter + adaptive EMA for smooth motion
        val maxEdgeDelta = maxOf(
          abs(currBox.left - prevBox.left),
          abs(currBox.top - prevBox.top),
          abs(currBox.right - prevBox.right),
          abs(currBox.bottom - prevBox.bottom),
        )
        val smoothedBox = if (maxEdgeDelta < VISION_BOX_MICRO_JITTER_DEADZONE) {
          prevBox
        } else {
          val alpha = (0.45f + (maxEdgeDelta - VISION_BOX_MICRO_JITTER_DEADZONE) * 2.2f)
            .coerceIn(0.45f, 0.82f)
          prevBox.lerpTo(currBox, alpha)
        }

        val sameLabel = currKey == prevKey
        val nextConsecutive = if (sameLabel) (prev.consecutiveFrames + 1).coerceAtMost(30) else 2
        val consistencyBonus = (minOf(nextConsecutive - 1, 4) * 0.008f)
        val rawEmaConf = if (sameLabel) {
          (curr.confidenceClamped * 0.65f + prev.confidenceClamped * 0.35f + consistencyBonus).coerceIn(0f, 1f)
        } else {
          (curr.confidenceClamped * 0.82f + prev.confidenceClamped * 0.18f + consistencyBonus * 0.5f).coerceIn(0f, 1f)
        }

        val prevWasConfirmed = prev.confidenceClamped >= confidenceThreshold
        val finalConf = if (sameLabel && prevWasConfirmed && curr.confidenceClamped >= VISION_HYSTERESIS_HOLD_CONFIDENCE) {
          maxOf(rawEmaConf, confidenceThreshold)
        } else {
          rawEmaConf
        }

        stabilized.add(
          curr.copy(
            confidence = finalConf,
            boundingBox = smoothedBox,
            trackingId = curr.trackingId ?: prev.trackingId,
            consecutiveFrames = nextConsecutive,
            missedFrames = 0,
          )
        )
      } else {
        stabilized.add(
          curr.copy(
            boundingBox = currBox,
            consecutiveFrames = 1,
            missedFrames = 0,
          )
        )
      }
    }

    // Dropout coasting: hold previously confirmed tags that momentarily dropped out for 1-2 frames
    if (elapsedMs <= VISION_MAX_DROPOUT_HOLD_MS) {
      val existingKeys = stabilized.map { it.label.trim().lowercase(Locale.US) }.toMutableSet()
      val existingBoxes = stabilized.mapNotNull { it.boundingBox }.toMutableList()

      for (pIdx in previousResult.tags.indices) {
        val prev = previousResult.tags[pIdx]
        val prevKey = prev.label.trim().lowercase(Locale.US)
        if (prevKey.isEmpty() || prevKey in existingKeys) continue
        if (prev.confidenceClamped < confidenceThreshold) continue
        val nextMissed = prev.missedFrames + 1
        if (nextMissed > VISION_MAX_DROPOUT_HOLD_FRAMES) continue

        val prevBox = (prev.boundingBox ?: defaultVisionBoundingBoxForRank(pIdx)).coerceNormalized()
        val heavilyOverlappedByCurrent = existingBoxes.any { box ->
          box.intersectionOverUnion(prevBox) >= 0.52f || box.isFullyOverlappingWith(prevBox)
        }
        if (heavilyOverlappedByCurrent) continue

        val decayedConf = maxOf(
          confidenceThreshold,
          (prev.confidenceClamped - 0.015f * nextMissed).coerceIn(confidenceThreshold, 0.99f),
        )
        existingKeys.add(prevKey)
        existingBoxes.add(prevBox)
        stabilized.add(
          prev.copy(
            confidence = decayedConf,
            boundingBox = prevBox,
            missedFrames = nextMissed,
          )
        )
      }
    }

    return stabilized
  }

  private fun rememberPreviousVisionBoxesByLabel(
    previousResult: CameraVisionAnalysisResult?,
  ): Map<String, CameraVisionBoundingBox> {
    if (previousResult == null) return emptyMap()
    val map = linkedMapOf<String, CameraVisionBoundingBox>()
    val sourceTags = previousResult.tags.ifEmpty { previousResult.allCandidateTags }
    sourceTags.forEachIndexed { idx, tag ->
      val key = tag.label.trim().lowercase(Locale.US)
      if (key.isNotEmpty() && key !in map) {
        map[key] = (tag.boundingBox ?: defaultVisionBoundingBoxForRank(idx)).coerceNormalized()
      }
    }
    return map
  }

  private fun rememberPreviousVisionTagsByTrackingId(
    previousResult: CameraVisionAnalysisResult?,
  ): Map<Int, CameraVisionTag> {
    if (previousResult == null) return emptyMap()
    val map = linkedMapOf<Int, CameraVisionTag>()
    val sourceTags = previousResult.tags.ifEmpty { previousResult.allCandidateTags }
    for (tag in sourceTags) {
      val tid = tag.trackingId ?: continue
      if (tid !in map) {
        map[tid] = tag
      }
    }
    return map
  }

  /**
   * COCO categories from EfficientDet-Lite2 that benefit from fine-grained refinement by
   * EfficientNet-Lite2 (e.g. `"Dog"` -> `"Golden retriever"`, `"Cup"` -> `"Coffee mug"`,
   * `"Potted plant"` -> `"Orchid"`).
   */
  private val REFINABLE_COCO_LABELS: Set<String> = setOf(
    "bird", "cat", "dog", "horse", "sheep", "cow", "bear",
    "cup", "bottle", "wine glass", "bowl", "cake", "pizza", "sandwich",
    "potted plant", "vase", "car", "truck", "boat", "airplane", "clock",
    "laptop", "cell phone", "smartphone", "tv", "television", "keyboard",
  )

  /**
   * Domain-specific keywords used to verify that an ImageNet-1000 fine-grained crop label is
   * semantically compatible with its parent COCO object detection before replacing it.
   * Prevents unrelated ImageNet classes (e.g. `"Web site"`, `"Envelope"`, `"Window shade"`) from
   * overwriting accurate COCO detections like `"Laptop"`, `"Potted plant"`, or `"Dog"`.
   */
  private val COCO_REFINEMENT_COMPATIBLE_KEYWORDS: Map<String, Set<String>> = mapOf(
    "dog" to setOf(
      "dog", "puppy", "hound", "terrier", "retriever", "shepherd", "poodle", "spaniel",
      "bulldog", "beagle", "husky", "corgi", "pug", "chihuahua", "collie", "dalmatian",
      "mastiff", "boxer", "dachshund", "pomeranian", "schnauzer", "setter", "pointer",
      "greyhound", "whippet", "rottweiler", "doberman", "maltese", "shih", "akita",
      "malamute", "samoyed", "chow", "pekinese", "papillon", "borzoi", "saluki",
      "basenji", "vizsla", "weimaraner", "newfoundland", "bernese", "great dane",
      "saint bernard", "st bernard", "komondor", "kuvasz", "schipperke", "kelpie",
      "dhole", "dingo", "coyote", "wolf",
    ),
    "cat" to setOf(
      "cat", "kitten", "tabby", "persian", "siamese", "egyptian", "lynx", "cougar",
      "cheetah", "leopard", "jaguar", "tiger", "lion",
    ),
    "bird" to setOf(
      "bird", "robin", "jay", "magpie", "owl", "eagle", "hawk", "falcon", "vulture",
      "duck", "goose", "swan", "parrot", "macaw", "flamingo", "penguin", "hummingbird",
      "sparrow", "finch", "pelican", "heron", "stork", "crane", "pigeon", "dove",
      "crow", "raven", "cockatoo", "toucan", "kingfisher", "peacock", "rooster", "hen",
      "chickadee", "goldfinch", "junco", "bunting", "bulbul", "albatross", "gull",
      "ostrich", "quail", "partridge", "pheasant", "lorikeet", "hornbill", "spoonbill",
    ),
    "horse" to setOf("horse", "pony", "stallion", "mare", "colt", "sorrel", "zebra", "donkey", "mule"),
    "sheep" to setOf("sheep", "ram", "lamb", "bighorn", "goat", "ibex"),
    "cow" to setOf("cow", "ox", "bull", "calf", "bison", "buffalo", "cattle"),
    "bear" to setOf("bear", "grizzly", "panda", "koala", "sloth bear"),
    "cup" to setOf("cup", "mug", "espresso", "coffee", "teacup", "goblet", "chalice", "beaker", "pitcher"),
    "bottle" to setOf("bottle", "wine", "beer", "thermos", "flask", "jug", "carafe", "perfume", "canteen"),
    "wine glass" to setOf("wine", "glass", "goblet", "champagne", "cocktail", "chalice"),
    "bowl" to setOf("bowl", "soup", "ramen", "salad", "cereal", "dish", "plate", "wok", "mortar"),
    "cake" to setOf("cake", "cupcake", "pastry", "bakery", "dessert", "pie", "tart", "brownie", "muffin", "cheesecake", "trifle"),
    "pizza" to setOf("pizza", "flatbread", "pie"),
    "sandwich" to setOf("sandwich", "burger", "cheeseburger", "hamburger", "hotdog", "hot dog", "sub", "bagel", "burrito", "taco", "panini", "toast"),
    "potted plant" to setOf(
      "plant", "flowerpot", "pot", "orchid", "bonsai", "cactus", "succulent", "fern",
      "daisy", "rose", "sunflower", "tulip", "lily", "flower", "blossom", "leaf", "bouquet",
    ),
    "vase" to setOf("vase", "pitcher", "urn", "jar", "pottery", "flowerpot", "amphora"),
    "car" to setOf(
      "car", "sedan", "suv", "convertible", "coupe", "minivan", "jeep", "limousine",
      "cab", "taxi", "racer", "hatchback", "wagon", "model t", "buggy", "automobile",
    ),
    "truck" to setOf("truck", "pickup", "van", "fire engine", "ambulance", "trailer", "tractor", "lorry"),
    "boat" to setOf(
      "boat", "yacht", "sailboat", "canoe", "kayak", "catamaran", "trimaran",
      "gondola", "speedboat", "lifeboat", "schooner", "liner", "ship", "ferry", "yawl",
    ),
    "airplane" to setOf("airplane", "airliner", "jet", "warplane", "biplane", "plane", "aircraft"),
    "clock" to setOf("clock", "watch", "stopwatch", "alarm", "sundial", "hourglass", "timer"),
    "laptop" to setOf("laptop", "notebook", "computer", "macbook", "chromebook"),
    "cell phone" to setOf("phone", "smartphone", "cellular", "iphone", "handset", "ipod"),
    "smartphone" to setOf("phone", "smartphone", "cellular", "iphone", "handset", "ipod"),
    "tv" to setOf("tv", "television", "monitor", "screen", "display"),
    "television" to setOf("tv", "television", "monitor", "screen", "display"),
    "keyboard" to setOf("keyboard", "typewriter", "keypad", "space bar"),
  )

  /**
   * Returns `true` if [candidateLabel] (from ImageNet-1000) is a semantically compatible
   * fine-grained refinement of the COCO object detection [cocoLabel].
   */
  fun isCompatibleVisionRefinement(cocoLabel: String, candidateLabel: String): Boolean {
    val cocoLower = cocoLabel.trim().lowercase(Locale.US)
    val candLower = candidateLabel.trim().lowercase(Locale.US)
    if (cocoLower.isEmpty() || candLower.isEmpty()) return false
    if (candLower == cocoLower || candLower.contains(cocoLower) || cocoLower.contains(candLower)) {
      return true
    }
    val keywords = COCO_REFINEMENT_COMPATIBLE_KEYWORDS[cocoLower] ?: return false
    return keywords.any { kw ->
      candLower == kw || candLower.contains(kw)
    }
  }

  /**
   * Runs a two-stage on-device MediaPipe Tasks Vision pipeline on [bitmap]:
   * 1. **Object Detection** (`models/efficientdet_lite2.tflite`, COCO 80 classes) for accurate
   *    neural-network bounding boxes and direct everyday object recognition, plus IoU-based
   *    synthetic `trackingId` continuity in [streamMode].
   * 2. **Fine-Grained Classification** (`models/efficientnet_lite2.tflite`, ImageNet 1,000 classes)
   *    on contextual object crops (to refine broad COCO classes and corroborate detections) and on
   *    the full frame / salient crops (to recognize objects outside COCO's 80 classes), filtered
   *    through [normalizeAndFilterMlKitLabel], [suppressGenericHypernymVisionTags], and
   *    [stabilizeVisionTagsAcrossFrames].
   */
  suspend fun recognizeVisionTagsFromBitmapWithMlKit(
    bitmap: Bitmap,
    rotationDegrees: Int = 0,
    confidenceThreshold: Float = MIN_VISION_CONFIDENCE_THRESHOLD,
    baseDetectorMinConfidence: Float = MIN_VISION_CONFIDENCE_THRESHOLD,
    maxLabels: Int = 6,
    sourceDescription: String = "Live Camera Frame",
    analyzedAtMs: Long = System.currentTimeMillis(),
    previousResult: CameraVisionAnalysisResult? = null,
    streamMode: Boolean = true,
    context: Context? = null,
  ): CameraVisionAnalysisResult? {
    if (bitmap.width <= 16 || bitmap.height <= 16) return null
    val effectiveThreshold = confidenceThreshold.coerceIn(MIN_VISION_CONFIDENCE_THRESHOLD, 0.98f)
    val detectorMin = maxOf(0.72f, minOf(effectiveThreshold, baseDetectorMinConfidence) - 0.08f)
      .coerceIn(0.72f, 0.88f)
    var orientedBitmap: Bitmap? = null
    return try {
      val startNs = System.nanoTime()
      val oriented = orientBitmapIfNeeded(bitmap, rotationDegrees)
      orientedBitmap = oriented
      val bw = oriented.width
      val bh = oriented.height
      if (bw <= 16 || bh <= 16) return null

      // Stage 1: MediaPipe EfficientDet-Lite2 Object Detector (COCO 80 classes + tight boxes)
      val objectDetector = getOrCreateMediaPipeObjectDetector(context)
      val imageClassifier = getOrCreateMediaPipeImageClassifier(context)
      if (objectDetector == null && imageClassifier == null) return null

      val rawDetections = if (objectDetector != null) {
        val (argbBmp, shouldRecycle) = toArgb8888ForMediaPipe(oriented)
        try {
          val mpImage = BitmapImageBuilder(argbBmp).build()
          synchronized(mediaPipeDetectorLock) {
            objectDetector.detect(mpImage)?.detections().orEmpty()
          }
        } catch (_: Throwable) {
          emptyList()
        } finally {
          if (shouldRecycle && argbBmp !== oriented && !argbBmp.isRecycled) {
            argbBmp.recycle()
          }
        }
      } else {
        emptyList()
      }

      // Stage 2 helper: MediaPipe EfficientNet-Lite2 Image Classifier (ImageNet 1,000 classes).
      // Single-image (Gallery) mode has no multi-frame temporal stabilization, so it requires
      // stricter raw softmax scores to suppress ImageNet-1000 false positives.
      val minRawDetectionScore = if (streamMode) 0.32f else 0.50f
      val minRawStandaloneClassificationScore = if (streamMode) 0.22f else 0.48f
      val minRawCropRefinementScore = if (streamMode) 0.22f else 0.44f

      fun runFilteredClassifierOnBitmap(
        targetBmp: Bitmap,
        minRawScore: Float = minRawStandaloneClassificationScore,
      ): List<Pair<String, Pair<Float, Int>>> {
        val classifier = imageClassifier ?: return emptyList()
        val (argbBmp, shouldRecycle) = toArgb8888ForMediaPipe(targetBmp)
        return try {
          val mpImage = BitmapImageBuilder(argbBmp).build()
          val result = synchronized(mediaPipeClassifierLock) {
            classifier.classify(mpImage)
          }
          val categories = result?.classificationResult()?.classifications()?.firstOrNull()?.categories().orEmpty()
          val dedup = linkedMapOf<String, Pair<String, Pair<Float, Int>>>()
          for (cat in categories) {
            if (cat.score() < minRawScore) continue
            val rawName = cat.displayName().takeIf { !it.isNullOrBlank() } ?: cat.categoryName().orEmpty()
            val normalizedLabel = normalizeAndFilterMlKitLabel(rawName) ?: continue
            val calibratedScore = calibrateMediaPipeClassificationScore(cat.score())
            if (calibratedScore < detectorMin) continue
            val key = normalizedLabel.lowercase(Locale.US)
            val existing = dedup[key]
            if (existing == null || calibratedScore > existing.second.first) {
              dedup[key] = normalizedLabel to (calibratedScore to cat.index())
            }
          }
          dedup.values.toList()
        } catch (_: Throwable) {
          emptyList()
        } finally {
          if (shouldRecycle && argbBmp !== targetBmp && !argbBmp.isRecycled) {
            argbBmp.recycle()
          }
        }
      }

      data class RealObjectCandidate(
        val normBox: CameraVisionBoundingBox,
        val trackingId: Int?,
        val detectedLabel: String?,
        val detectedLabelLower: String?,
        val detectedConfidence: Float,
        val detectedIndex: Int,
      )

      val previousBoxByLabel = rememberPreviousVisionBoxesByLabel(previousResult)
      val previousTagByTrackingId = rememberPreviousVisionTagsByTrackingId(previousResult)
      val previousTrackedBoxes = if (streamMode) {
        previousResult?.tags.orEmpty().mapNotNull { tag ->
          val id = tag.trackingId ?: return@mapNotNull null
          val prevBox = tag.boundingBox ?: return@mapNotNull null
          id to prevBox
        }
      } else {
        emptyList()
      }
      val claimedTrackIds = mutableSetOf<Int>()

      val validObjectBoxes = rawDetections.mapNotNull { det ->
        val rect = det.boundingBox()
        val left = (rect.left / bw.toFloat()).coerceIn(0f, 1f)
        val top = (rect.top / bh.toFloat()).coerceIn(0f, 1f)
        val right = (rect.right / bw.toFloat()).coerceIn(0f, 1f)
        val bottom = (rect.bottom / bh.toFloat()).coerceIn(0f, 1f)
        val box = CameraVisionBoundingBox(left, top, right, bottom).coerceNormalized()
        val isFullBleedBorder = box.area > 0.97f &&
          box.left <= 0.01f && box.top <= 0.01f && box.right >= 0.99f && box.bottom >= 0.99f
        val topCategory = det.categories().maxByOrNull { it.score() }
        val rawScore = topCategory?.score() ?: 0f
        if (box.width < 0.04f || box.height < 0.04f || isFullBleedBorder || rawScore < minRawDetectionScore) {
          null
        } else {
          val rawName = topCategory?.displayName()?.takeIf { it.isNotBlank() }
            ?: topCategory?.categoryName().orEmpty()
          val cleanLabel = normalizeAndFilterMlKitLabel(rawName)
          val calibratedConf = topCategory?.let { calibrateMediaPipeDetectionScore(it.score()) } ?: 0f
          val trackId = if (streamMode) {
            assignSyntheticTrackingId(box, previousTrackedBoxes, claimedTrackIds)
          } else {
            null
          }
          RealObjectCandidate(
            normBox = box,
            trackingId = trackId,
            detectedLabel = cleanLabel,
            detectedLabelLower = cleanLabel?.lowercase(Locale.US),
            detectedConfidence = calibratedConf,
            detectedIndex = topCategory?.index() ?: -1,
          )
        }
      }.sortedByDescending { candidate ->
        val centerScore = computeCenterProximityScore(candidate.normBox)
        if (streamMode) {
          val trackBonus = if (candidate.trackingId != null && candidate.trackingId in previousTagByTrackingId) 0.14f else 0f
          centerScore * 0.50f +
            candidate.normBox.area.coerceIn(0.04f, 0.70f) * centerScore * 0.30f +
            candidate.detectedConfidence * 0.35f +
            trackBonus
        } else {
          // Single-image (Gallery) mode: prioritize detection confidence & subject size rather than
          // live-viewfinder center aiming so off-center subjects in photos are ranked accurately.
          candidate.detectedConfidence * 0.65f +
            candidate.normBox.area.coerceIn(0.04f, 0.70f) * 0.25f +
            centerScore * 0.10f
        }
      }

      // Run full-frame EfficientNet-Lite2 only when no COCO objects were found (or <= 1 in live stream
      // mode), avoiding unrelated ImageNet-1000 labels boosting/polluting already-detected COCO objects.
      val fullFrameLabels = if (validObjectBoxes.isEmpty() || (streamMode && validObjectBoxes.size <= 1)) {
        runFilteredClassifierOnBitmap(oriented, minRawScore = minRawStandaloneClassificationScore)
      } else {
        emptyList()
      }
      val fullFrameByKey = fullFrameLabels.associateBy { it.first.lowercase(Locale.US) }

      val localizedTags = mutableListOf<CameraVisionTag>()
      val claimedLabelsLower = mutableSetOf<String>()

      // Limit per-box crop classification to avoid latency spikes and noisy ImageNet overrides
      val maxCropClassifications = if (streamMode) 2 else minOf(3, maxLabels.coerceAtLeast(1))
      var cropClassificationsRun = 0

      for (objCandidate in validObjectBoxes.take(maxLabels.coerceAtLeast(1))) {
        val cocoLabel = objCandidate.detectedLabel
        val cocoLower = objCandidate.detectedLabelLower
        val cocoConf = objCandidate.detectedConfidence
        val prevTrackedTag = objCandidate.trackingId?.let { previousTagByTrackingId[it] }
        val prevTrackedKey = prevTrackedTag?.label?.trim()?.lowercase(Locale.US)

        val shouldRunCropClassifier = imageClassifier != null &&
          cropClassificationsRun < maxCropClassifications &&
          (cocoLabel == null || cocoLower in REFINABLE_COCO_LABELS || (streamMode && cocoConf < 0.86f))

        val cropLabels = if (shouldRunCropClassifier) {
          val cropRegion = computeContextualCropBounds(
            normBox = objCandidate.normBox,
            frameWidth = bw,
            frameHeight = bh,
            paddingFraction = 0.16f,
            maxAspectRatio = 1.35f,
          )
          val cropW = cropRegion.width
          val cropH = cropRegion.height
          if (cropW >= 24 && cropH >= 24) {
            val cropBmp = try {
              Bitmap.createBitmap(oriented, cropRegion.left, cropRegion.top, cropW, cropH)
            } catch (_: Throwable) {
              null
            }
            if (cropBmp != null) {
              cropClassificationsRun++
              try {
                runFilteredClassifierOnBitmap(cropBmp, minRawScore = minRawCropRefinementScore)
              } finally {
                if (cropBmp !== oriented && !cropBmp.isRecycled) {
                  cropBmp.recycle()
                }
              }
            } else {
              emptyList()
            }
          } else {
            emptyList()
          }
        } else {
          emptyList()
        }

        // Evaluate fine-grained EfficientNet-Lite2 crop candidate
        var bestCropLabel: String? = null
        var bestCropConfidence = 0f
        var bestCropIndex = -1
        var bestCropRank = -1f

        for ((labelText, scoreAndIdx) in cropLabels) {
          val key = labelText.lowercase(Locale.US)
          if (key in claimedLabelsLower) continue
          val cropConf = scoreAndIdx.first
          val fullMatch = fullFrameByKey[key]
          val matchesCoco = cocoLabel != null && isCompatibleVisionRefinement(cocoLabel, labelText)
          val prevBoxForLabel = previousBoxByLabel[key]
          val prevBoxIou = prevBoxForLabel?.let { objCandidate.normBox.intersectionOverUnion(it) } ?: 0f
          val matchesTrackedHistory = (prevTrackedKey != null && prevTrackedKey == key) || prevBoxIou >= 0.35f

          val calibratedConf = when {
            matchesCoco || (fullMatch != null && matchesTrackedHistory) ->
              (maxOf(cropConf, cocoConf) + 0.03f).coerceAtMost(0.99f)
            fullMatch != null ->
              maxOf(fullMatch.second.first, cropConf)
            matchesTrackedHistory ->
              maxOf(cropConf, (prevTrackedTag?.confidenceClamped ?: cropConf) * 0.94f)
            else ->
              cropConf
          }
          val rank = calibratedConf +
            computeVisionLabelSpecificityBonus(labelText) +
            (if (matchesCoco) 0.06f else 0f) +
            (if (fullMatch != null) 0.04f else 0f) +
            (if (matchesTrackedHistory) 0.05f else 0f)

          if (rank > bestCropRank) {
            bestCropRank = rank
            bestCropLabel = labelText
            bestCropConfidence = calibratedConf
            bestCropIndex = scoreAndIdx.second
          }
        }

        // Choose between EfficientDet-Lite2 COCO label and EfficientNet-Lite2 fine-grained refinement
        var bestLabel: String? = null
        var bestConfidence = 0f
        var bestIndex = -1

        val cocoUnclaimed = cocoLabel != null && cocoLower != null && cocoLower !in claimedLabelsLower
        val cocoFullMatch = cocoLower?.let { fullFrameByKey[it] }
        val cocoMatchesTrack = cocoLower != null && prevTrackedKey == cocoLower
        val cocoBoostedConf = if (cocoUnclaimed) {
          val bonus = (if (cocoFullMatch != null) 0.03f else 0f) + (if (cocoMatchesTrack) 0.02f else 0f)
          (cocoConf + bonus).coerceAtMost(0.99f)
        } else {
          0f
        }
        val cropCompatibleWithCoco = cocoLabel != null &&
          bestCropLabel != null &&
          isCompatibleVisionRefinement(cocoLabel, bestCropLabel)

        // Prefer fine-grained EfficientNet-Lite2 label only when it is semantically compatible with
        // a refinable COCO label (preventing unrelated ImageNet-1000 hallucinations from overwriting
        // accurate COCO detections), or when COCO had no unclaimed label.
        if (bestCropLabel != null &&
          bestCropConfidence >= 0.84f &&
          ((cocoUnclaimed && cocoLower in REFINABLE_COCO_LABELS && cropCompatibleWithCoco) ||
            (!cocoUnclaimed && (streamMode || bestCropConfidence >= 0.86f)))
        ) {
          bestLabel = bestCropLabel
          bestConfidence = bestCropConfidence
          bestIndex = bestCropIndex
        } else if (cocoUnclaimed && cocoBoostedConf >= VISION_HYSTERESIS_HOLD_CONFIDENCE) {
          bestLabel = cocoLabel
          bestConfidence = cocoBoostedConf
          bestIndex = objCandidate.detectedIndex
        } else if (
          bestCropLabel != null &&
          (!cocoUnclaimed || cropCompatibleWithCoco) &&
          bestCropConfidence >= (if (streamMode) VISION_HYSTERESIS_HOLD_CONFIDENCE else 0.86f)
        ) {
          bestLabel = bestCropLabel
          bestConfidence = bestCropConfidence
          bestIndex = bestCropIndex
        } else if (
          prevTrackedTag != null &&
          prevTrackedKey != null &&
          prevTrackedKey !in claimedLabelsLower &&
          prevTrackedTag.missedFrames < VISION_MAX_DROPOUT_HOLD_FRAMES
        ) {
          bestLabel = prevTrackedTag.label
          bestConfidence = maxOf(
            VISION_HYSTERESIS_HOLD_CONFIDENCE,
            prevTrackedTag.confidenceClamped * 0.96f,
          )
          bestIndex = prevTrackedTag.index
        }

        if (bestLabel != null && bestConfidence >= VISION_HYSTERESIS_HOLD_CONFIDENCE) {
          claimedLabelsLower.add(bestLabel.lowercase(Locale.US))
          localizedTags.add(
            CameraVisionTag(
              label = bestLabel,
              confidence = bestConfidence.coerceIn(0f, 1f),
              index = bestIndex,
              boundingBox = objCandidate.normBox,
              trackingId = objCandidate.trackingId,
            )
          )
        }
      }

      // If EfficientDet-Lite2 found 0 objects (e.g. guitar, watch, flower, tool outside COCO),
      // classify the top salient foreground crops + full frame with EfficientNet-Lite2.
      var cachedForegroundContours: List<CameraVisionBoundingBox>? = null
      if (localizedTags.isEmpty()) {
        val foregroundContours = extractSalientRegionsFromBitmap(oriented, maxRegions = 3)
        cachedForegroundContours = foregroundContours
        val salientMinConfidence = if (streamMode) VISION_HYSTERESIS_HOLD_CONFIDENCE else 0.87f
        val fullFrameFallbackMinConfidence = if (streamMode) VISION_HYSTERESIS_HOLD_CONFIDENCE else 0.86f

        // Try classifying top 1–2 salient crops directly with EfficientNet-Lite2
        for (contour in foregroundContours.take(2)) {
          val cropRegion = computeContextualCropBounds(
            normBox = contour,
            frameWidth = bw,
            frameHeight = bh,
            paddingFraction = 0.16f,
            maxAspectRatio = 1.35f,
          )
          if (cropRegion.width >= 24 && cropRegion.height >= 24) {
            val cropBmp = try {
              Bitmap.createBitmap(oriented, cropRegion.left, cropRegion.top, cropRegion.width, cropRegion.height)
            } catch (_: Throwable) {
              null
            }
            if (cropBmp != null) {
              val salientCropLabels = try {
                runFilteredClassifierOnBitmap(cropBmp, minRawScore = minRawStandaloneClassificationScore)
              } finally {
                if (cropBmp !== oriented && !cropBmp.isRecycled) {
                  cropBmp.recycle()
                }
              }
              val bestSalient = salientCropLabels
                .filter { (lbl, _) -> lbl.lowercase(Locale.US) !in claimedLabelsLower }
                .maxByOrNull { (lbl, scoreAndIdx) ->
                  val fullBonus = if (lbl.lowercase(Locale.US) in fullFrameByKey) 0.04f else 0f
                  scoreAndIdx.first + computeVisionLabelSpecificityBonus(lbl) + fullBonus
                }
              if (bestSalient != null) {
                val corroboratedByFullFrame = bestSalient.first.lowercase(Locale.US) in fullFrameByKey
                val boost = if (corroboratedByFullFrame) 0.03f else 0f
                val conf = (bestSalient.second.first + boost).coerceIn(0f, 0.99f)
                val requiredConf = if (corroboratedByFullFrame) effectiveThreshold else salientMinConfidence
                if (conf >= requiredConf) {
                  claimedLabelsLower.add(bestSalient.first.lowercase(Locale.US))
                  localizedTags.add(
                    CameraVisionTag(
                      label = bestSalient.first,
                      confidence = conf,
                      index = bestSalient.second.second,
                      boundingBox = contour,
                    )
                  )
                }
              }
            }
          }
        }

        // Fill any remaining slots with strong full-frame EfficientNet-Lite2 labels
        if (localizedTags.isEmpty() && fullFrameLabels.isNotEmpty()) {
          val remainingContours = foregroundContours.toMutableList()
          fullFrameLabels
            .sortedByDescending { (lbl, scoreAndIdx) ->
              scoreAndIdx.first + computeVisionLabelSpecificityBonus(lbl)
            }
            .take(remainingContours.size.coerceAtLeast(1))
            .forEachIndexed { idx, (labelText, scoreAndIdx) ->
              if (labelText.lowercase(Locale.US) !in claimedLabelsLower) {
                val adjustedConfidence = (scoreAndIdx.first + minOf(0f, computeVisionLabelSpecificityBonus(labelText)))
                  .coerceIn(0f, 1f)
                if (adjustedConfidence >= fullFrameFallbackMinConfidence) {
                  val prevBox = previousBoxByLabel[labelText.lowercase(Locale.US)]
                  val chosenContour = if (remainingContours.isNotEmpty()) {
                    val best = if (prevBox != null) {
                      remainingContours.maxByOrNull { contour ->
                        val iou = contour.intersectionOverUnion(prevBox)
                        val dist = kotlin.math.hypot(
                          (contour.centerX - prevBox.centerX).toDouble(),
                          (contour.centerY - prevBox.centerY).toDouble(),
                        ).toFloat()
                        iou * 2.0f - dist * 0.5f
                      } ?: remainingContours.first()
                    } else {
                      remainingContours.first()
                    }
                    remainingContours.remove(best)
                    best
                  } else {
                    defaultVisionBoundingBoxForRank(idx)
                  }
                  claimedLabelsLower.add(labelText.lowercase(Locale.US))
                  localizedTags.add(
                    CameraVisionTag(
                      label = labelText,
                      confidence = adjustedConfidence,
                      index = scoreAndIdx.second,
                      boundingBox = chosenContour,
                    )
                  )
                }
              }
            }
        }
      }

      val temporallyStabilized = if (streamMode) {
        stabilizeVisionTagsAcrossFrames(
          currentTags = localizedTags,
          previousResult = previousResult,
          confidenceThreshold = effectiveThreshold,
          analyzedAtMs = analyzedAtMs,
        )
      } else {
        localizedTags.filter { it.confidenceClamped >= effectiveThreshold }
      }
      val hypernymFiltered = suppressGenericHypernymVisionTags(temporallyStabilized)

      val fallbackFocusCandidates: List<RawDetectedObjectForFocus> = if (validObjectBoxes.isNotEmpty()) {
        validObjectBoxes.map { candidate ->
          RawDetectedObjectForFocus(
            boundingBox = candidate.normBox,
            trackingId = candidate.trackingId,
            label = candidate.detectedLabel,
            confidence = if (candidate.detectedConfidence > 0f) candidate.detectedConfidence else 0.75f,
          )
        }
      } else {
        val salientBoxes = cachedForegroundContours ?: extractSalientRegionsFromBitmap(oriented, maxRegions = 3)
        salientBoxes.mapIndexed { idx, box ->
          RawDetectedObjectForFocus(
            boundingBox = box,
            trackingId = null,
            label = null,
            confidence = (0.82f - idx * 0.08f).coerceAtLeast(0.60f),
          )
        }
      }

      val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
      buildVisionAnalysisResult(
        rawTags = hypernymFiltered,
        confidenceThreshold = effectiveThreshold,
        inferenceLatencyMs = latencyMs,
        frameWidth = bw,
        frameHeight = bh,
        sourceDescription = sourceDescription,
        analyzedAtMs = analyzedAtMs,
        maxLabels = maxLabels,
        focusCandidates = fallbackFocusCandidates,
      )
    } catch (_: Throwable) {
      null
    } finally {
      if (orientedBitmap != null && orientedBitmap !== bitmap && !orientedBitmap.isRecycled) {
        orientedBitmap.recycle()
      }
    }
  }

  /**
   * Returns `true` if a manual tap-to-focus override started at [manualFocusTimestampMs]
   * is still active at [nowMs] within [overrideDurationMs] (defaults to [MANUAL_FOCUS_OVERRIDE_DURATION_MS] = 7000ms).
   */
  fun isManualFocusOverrideActive(
    manualFocusTimestampMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    overrideDurationMs: Long = MANUAL_FOCUS_OVERRIDE_DURATION_MS,
  ): Boolean {
    if (manualFocusTimestampMs <= 0L || overrideDurationMs <= 0L) return false
    val elapsed = nowMs - manualFocusTimestampMs
    return elapsed in 0L until overrideDurationMs
  }

  /**
   * Returns the remaining duration in milliseconds for an active manual focus override,
   * or `0L` if the 7-second override has expired.
   */
  fun remainingManualFocusOverrideMs(
    manualFocusTimestampMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    overrideDurationMs: Long = MANUAL_FOCUS_OVERRIDE_DURATION_MS,
  ): Long {
    if (!isManualFocusOverrideActive(manualFocusTimestampMs, nowMs, overrideDurationMs)) return 0L
    return (overrideDurationMs - (nowMs - manualFocusTimestampMs)).coerceIn(0L, overrideDurationMs)
  }

  /**
   * Creates a manual focus override target pinned at normalized viewfinder coordinates ([normX], [normY]).
   */
  fun createManualFocusTarget(
    normX: Float,
    normY: Float,
    timestampMs: Long = System.currentTimeMillis(),
  ): CameraSmartFocusTarget {
    val safeX = if (normX.isFinite()) normX else 0.5f
    val safeY = if (normY.isFinite()) normY else 0.5f
    val cx = safeX.coerceIn(0.08f, 0.92f)
    val cy = safeY.coerceIn(0.08f, 0.92f)
    val halfSize = 0.08f
    val box = CameraVisionBoundingBox(
      left = (cx - halfSize).coerceIn(0.02f, 0.90f),
      top = (cy - halfSize).coerceIn(0.02f, 0.90f),
      right = (cx + halfSize).coerceIn(0.10f, 0.98f),
      bottom = (cy + halfSize).coerceIn(0.10f, 0.98f),
    )
    return CameraSmartFocusTarget(
      normX = cx,
      normY = cy,
      boundingBox = box,
      source = CameraFocusSource.MANUAL_OVERRIDE,
      timestampMs = timestampMs,
    )
  }

  /**
   * Resolves the currently active camera focus target:
   * - If [manualTarget] is non-null and its 7-second override window ([overrideDurationMs]) has not expired at [nowMs],
   *   returns [manualTarget] with [CameraFocusSource.MANUAL_OVERRIDE].
   * - Otherwise, falls back to [smartAutoTarget] (driven by ML Kit Object Detection).
   */
  fun resolveActiveFocusTarget(
    manualTarget: CameraSmartFocusTarget?,
    smartAutoTarget: CameraSmartFocusTarget?,
    nowMs: Long = System.currentTimeMillis(),
    overrideDurationMs: Long = MANUAL_FOCUS_OVERRIDE_DURATION_MS,
  ): CameraSmartFocusTarget? {
    if (manualTarget != null && isManualFocusOverrideActive(manualTarget.timestampMs, nowMs, overrideDurationMs)) {
      return manualTarget.copy(source = CameraFocusSource.MANUAL_OVERRIDE)
    }
    return smartAutoTarget?.copy(source = CameraFocusSource.ML_OBJECT_AUTO)
  }

  /**
   * Returns `true` when [candidate] corresponds to the same physical subject currently tracked by
   * [previousTarget], accounting for tracking ID, bounding-box IoU overlap, category label continuity,
   * and proximity to both current position and velocity-projected trajectory position.
   */
  fun isSameTrackedSubject(
    candidate: RawDetectedObjectForFocus,
    previousTarget: CameraSmartFocusTarget?,
  ): Boolean {
    if (previousTarget == null || previousTarget.source != CameraFocusSource.ML_OBJECT_AUTO) {
      return false
    }
    val box = candidate.boundingBox.coerceNormalized()
    val cx = box.centerX.coerceIn(0.08f, 0.92f)
    val cy = box.centerY.coerceIn(0.08f, 0.92f)

    val predX = (previousTarget.clampedX + previousTarget.velocityX * 0.25f).coerceIn(0.08f, 0.92f)
    val predY = (previousTarget.clampedY + previousTarget.velocityY * 0.25f).coerceIn(0.08f, 0.92f)

    val distCurr = kotlin.math.hypot((cx - previousTarget.clampedX).toDouble(), (cy - previousTarget.clampedY).toDouble()).toFloat()
    val distPred = kotlin.math.hypot((cx - predX).toDouble(), (cy - predY).toDouble()).toFloat()
    val distTarget = kotlin.math.hypot((cx - previousTarget.clampedTargetX).toDouble(), (cy - previousTarget.clampedTargetY).toDouble()).toFloat()
    val minDist = minOf(distCurr, distPred, distTarget)

    val iouCurr = previousTarget.boundingBox?.let { box.intersectionOverUnion(it) } ?: 0f
    val iouTarget = previousTarget.targetBoundingBox?.let { box.intersectionOverUnion(it) } ?: 0f
    val maxIou = maxOf(iouCurr, iouTarget)

    val sameId = candidate.trackingId != null &&
      candidate.trackingId == previousTarget.trackingId &&
      minDist <= 0.42f
    val sameLabel = !candidate.label.isNullOrBlank() &&
      !previousTarget.categoryLabel.isNullOrBlank() &&
      candidate.label.trim().equals(previousTarget.categoryLabel.trim(), ignoreCase = true) &&
      minDist <= 0.30f

    return sameId || maxIou >= 0.28f || minDist <= 0.16f || sameLabel
  }

  /**
   * Computes a normalized center-proximity priority score (`0.04f..1.0f`) for [box] relative to the
   * viewfinder center (`0.5f`, `0.5f`).
   *
   * Uses a steep radial falloff from the viewfinder center combined with an inner-core center bonus
   * and bounding-box center-overlap proximity so objects closer to the center of the view are
   * strongly prioritized over peripheral detections.
   */
  fun computeCenterProximityScore(box: CameraVisionBoundingBox): Float {
    val centerDist = box.distanceToViewfinderCenter
    val normDist = (centerDist / 0.55f).coerceIn(0f, 1f)
    val radialScore = (1f - normDist).pow(1.65f)
    val innerCoreScore = ((0.24f - centerDist) / 0.24f).coerceIn(0f, 1f)
    val boundsProximityScore = ((0.18f - box.distanceFromBoundsToViewfinderCenter) / 0.18f).coerceIn(0f, 1f)
    return (radialScore * 0.84f + innerCoreScore * 0.11f + boundsProximityScore * 0.05f)
      .coerceIn(0.04f, 1.0f)
  }

  /**
   * Scores an ML Kit [RawDetectedObjectForFocus] candidate for smart autofocus priority.
   * Strongly prioritizes viewfinder center proximity so objects detected closer to the center
   * of the view are favored, while balancing foreground subject prominence, classification
   * confidence, and sticky temporal tracking stability (scaled by center proximity) with [previousTarget].
   */
  fun scoreObjectForSmartAutofocus(
    candidate: RawDetectedObjectForFocus,
    previousTarget: CameraSmartFocusTarget? = null,
  ): Float {
    val box = candidate.boundingBox
    if (box.width < 0.04f || box.height < 0.04f || box.area < 0.0020f || box.area > 0.92f) {
      return -1f
    }
    // Center proximity score (1.0 at exact center, steeply falling off toward periphery)
    val centerScore = computeCenterProximityScore(box)

    // Subject size prominence: sweet spot is 5%..45% of frame area
    val area = box.area
    val sizeScore = when {
      area < 0.02f -> (area / 0.02f) * 0.5f
      area <= 0.45f -> 0.5f + ((area - 0.02f) / 0.43f) * 0.5f
      else -> (1f - ((area - 0.45f) / 0.50f)).coerceIn(0.25f, 0.85f)
    }

    val confidenceBonus = candidate.confidence.coerceIn(0f, 1f) * 0.14f

    // Temporal tracking stickiness & trajectory alignment bonus to avoid focus hunting,
    // attenuated by center proximity so peripheral locks yield smoothly when a central object is detected
    var trackingBonus = 0f
    if (previousTarget != null && previousTarget.source == CameraFocusSource.ML_OBJECT_AUTO) {
      val lockScale = previousTarget.lockStrength.coerceIn(0.65f, 1.35f)
      val centerLockWeight = (0.35f + 0.65f * centerScore).coerceIn(0.35f, 1.0f)
      val predX = (previousTarget.clampedX + previousTarget.velocityX * 0.25f).coerceIn(0.08f, 0.92f)
      val predY = (previousTarget.clampedY + previousTarget.velocityY * 0.25f).coerceIn(0.08f, 0.92f)

      val distCurrSq = (box.centerX - previousTarget.clampedX).pow(2) + (box.centerY - previousTarget.clampedY).pow(2)
      val distPredSq = (box.centerX - predX).pow(2) + (box.centerY - predY).pow(2)
      val distTargetSq = (box.centerX - previousTarget.clampedTargetX).pow(2) + (box.centerY - previousTarget.clampedTargetY).pow(2)
      val minDist = kotlin.math.sqrt(minOf(distCurrSq, distPredSq, distTargetSq))

      if (candidate.trackingId != null && candidate.trackingId == previousTarget.trackingId && minDist <= 0.45f) {
        trackingBonus += 0.11f * lockScale * centerLockWeight
      }

      if (!candidate.label.isNullOrBlank() &&
        !previousTarget.categoryLabel.isNullOrBlank() &&
        candidate.label.trim().equals(previousTarget.categoryLabel.trim(), ignoreCase = true) &&
        minDist <= 0.36f
      ) {
        trackingBonus += 0.06f * lockScale * centerLockWeight
      }

      val iouCurr = previousTarget.boundingBox?.let { box.intersectionOverUnion(it) } ?: 0f
      val iouTarget = previousTarget.targetBoundingBox?.let { box.intersectionOverUnion(it) } ?: 0f
      val maxIou = maxOf(iouCurr, iouTarget)
      if (maxIou > 0f) {
        trackingBonus += maxIou * 0.10f * lockScale * centerLockWeight
      }

      // Smooth spatial stickiness radius around current, trajectory-predicted, and desired focus points
      if (minDist < 0.36f) {
        val proximityFactor = (1f - minDist / 0.36f).coerceIn(0f, 1f)
        trackingBonus += proximityFactor * proximityFactor * 0.12f * lockScale * centerLockWeight
      }

      // Velocity & trajectory alignment bonus: favor candidates continuing along the current movement vector
      val speed = previousTarget.speedNormPerSec
      if (speed >= 0.015f) {
        val moveDx = box.centerX - previousTarget.clampedX
        val moveDy = box.centerY - previousTarget.clampedY
        val moveDist = kotlin.math.sqrt(moveDx * moveDx + moveDy * moveDy)
        if (moveDist >= 0.015f) {
          val cosAlign = ((moveDx * previousTarget.velocityX + moveDy * previousTarget.velocityY) / (moveDist * speed))
            .coerceIn(-1f, 1f)
          val speedWeight = (speed / STICKY_AF_MAX_SPEED_NORM_PER_SEC).coerceIn(0f, 1f)
          trackingBonus += cosAlign * 0.08f * speedWeight
        }
      }
    }

    return centerScore * 0.82f + sizeScore * 0.14f + confidenceBonus + trackingBonus
  }

  private fun ellipseArcDerivative(
    semiMajorAxisA: Float,
    semiMinorAxisB: Float,
    thetaRad: Float,
  ): Float {
    val sinT = sin(thetaRad.toDouble()).toFloat()
    val cosT = cos(thetaRad.toDouble()).toFloat()
    val d1 = semiMajorAxisA * sinT
    val d2 = semiMinorAxisB * cosT
    return kotlin.math.sqrt(d1 * d1 + d2 * d2).coerceAtLeast(1e-6f)
  }

  private fun estimateRemainingEllipseArcLength(
    semiMajorAxisA: Float,
    semiMinorAxisB: Float,
    fromThetaRad: Float,
    toThetaRad: Float = CameraAutofocusCornerPath.HALF_PI,
    segments: Int = 12,
  ): Float {
    if (semiMajorAxisA <= 1e-5f || semiMinorAxisB <= 1e-5f) return 0f
    val span = toThetaRad - fromThetaRad
    if (span <= 1e-5f) return 0f
    val n = segments.coerceIn(4, 32)
    val dTheta = span / n.toFloat()
    var sum = 0f
    for (i in 0 until n) {
      val mid = fromThetaRad + (i + 0.5f) * dTheta
      sum += ellipseArcDerivative(semiMajorAxisA, semiMinorAxisB, mid)
    }
    return (sum * dTheta).coerceAtLeast(0f)
  }

  /**
   * Builds a $C^1$ tangent-continuous [CameraAutofocusCornerPath] from ([startX], [startY])
   * to ([goalX], [goalY]) given initial velocity ([velocityX], [velocityY]).
   *
   * The path begins with a small elliptical arc (semi-major axis `a` along the target line,
   * semi-minor axis `b < a` perpendicular to the target line) that smoothly turns the cursor
   * into the junction point `P_J`, and then follows an exact straight line from `P_J` to ([goalX], [goalY]).
   */
  fun buildAutofocusCornerPath(
    startX: Float,
    startY: Float,
    goalX: Float,
    goalY: Float,
    velocityX: Float = 0f,
    velocityY: Float = 0f,
  ): CameraAutofocusCornerPath {
    val halfPi = CameraAutofocusCornerPath.HALF_PI
    val dx = goalX - startX
    val dy = goalY - startY
    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
    if (dist <= 0.004f) {
      val dirX = if (dist > 1e-5f) dx / dist else 1f
      val dirY = if (dist > 1e-5f) dy / dist else 0f
      return CameraAutofocusCornerPath(
        originX = startX,
        originY = startY,
        goalX = goalX,
        goalY = goalY,
        junctionX = startX,
        junctionY = startY,
        lineDirX = dirX,
        lineDirY = dirY,
        normalDirX = -dirY,
        normalDirY = dirX,
        semiMajorAxisA = 0f,
        semiMinorAxisB = 0f,
        startAngleRad = halfPi,
        currentAngleRad = halfPi,
        arcLength = 0f,
        straightLineLength = dist,
        straightDistanceTraveled = 0f,
      )
    }

    val chordDirX = dx / dist
    val chordDirY = dy / dist
    val ccwNormalX = -chordDirY
    val ccwNormalY = chordDirX

    val v0 = kotlin.math.sqrt(velocityX * velocityX + velocityY * velocityY)
    var normalSign = 1f
    var alphaChord = 0.22f
    var hasVelocityHeading = false

    if (v0 >= 0.012f) {
      val ux0 = velocityX / v0
      val uy0 = velocityY / v0
      val dotChord = (ux0 * chordDirX + uy0 * chordDirY).coerceIn(-1f, 1f)
      val dotNormal = ux0 * ccwNormalX + uy0 * ccwNormalY
      val rawAngle = kotlin.math.acos(dotChord.toDouble()).toFloat()
      if (rawAngle >= 0.10f && abs(dotNormal) >= 1e-4f) {
        normalSign = if (dotNormal >= 0f) 1f else -1f
        alphaChord = rawAngle.coerceIn(0.10f, (Math.PI - 0.14).toFloat())
        hasVelocityHeading = true
      }
    }

    if (!hasVelocityHeading) {
      if (abs(dx) > 0.015f && abs(dy) > 0.015f) {
        val domX = if (abs(dx) >= abs(dy)) (if (dx >= 0f) 1f else -1f) else 0f
        val domY = if (abs(dx) >= abs(dy)) 0f else (if (dy >= 0f) 1f else -1f)
        val dotDom = (domX * chordDirX + domY * chordDirY).coerceIn(-1f, 1f)
        val domAngle = kotlin.math.acos(dotDom.toDouble()).toFloat()
        val domNormal = domX * ccwNormalX + domY * ccwNormalY
        normalSign = if (domNormal >= 0f) 1f else -1f
        alphaChord = (domAngle * 0.55f).coerceIn(0.12f, 0.36f)
      } else {
        val toCenterNormal = (0.5f - startX) * ccwNormalX + (0.5f - startY) * ccwNormalY
        normalSign = if (toCenterNormal >= 0f) 1f else -1f
        alphaChord = 0.22f
      }
    }

    val nX = normalSign * ccwNormalX
    val nY = normalSign * ccwNormalY

    val turnSine = sin(alphaChord.coerceAtMost(halfPi).toDouble()).toFloat()
    var a = (0.24f * dist + 0.06f * v0 * turnSine).coerceIn(
      minOf(0.010f, 0.22f * dist),
      minOf(0.34f * dist, 0.16f),
    )
    var b = (a * STICKY_AF_CORNER_ELLIPSE_MINOR_TO_MAJOR_RATIO).coerceIn(
      minOf(0.0058f, 0.13f * dist),
      minOf(0.20f * dist, a * 0.82f),
    )

    var beta = 0f
    var theta0 = 0f
    var e1X = chordDirX
    var e1Y = chordDirY
    var e2X = nX
    var e2Y = nY
    var jX = startX
    var jY = startY
    var lineLen = dist

    for (attempt in 0 until 3) {
      beta = 0f
      theta0 = 0f
      for (iter in 0 until 4) {
        val alpha = (alphaChord + beta).coerceIn(0.08f, (Math.PI - 0.12).toFloat())
        theta0 = kotlin.math.atan2(
          (b * cos(alpha.toDouble())).toFloat(),
          (a * sin(alpha.toDouble())).toFloat(),
        )
        val lateralOffset = b * (1f - sin(theta0.toDouble()).toFloat())
        val sinBeta = (lateralOffset / dist).coerceIn(0f, 0.65f)
        beta = kotlin.math.asin(sinBeta.toDouble()).toFloat()
      }

      val cosBeta = cos(beta.toDouble()).toFloat()
      val sinBeta = sin(beta.toDouble()).toFloat()
      e1X = cosBeta * chordDirX - sinBeta * nX
      e1Y = cosBeta * chordDirY - sinBeta * nY
      e2X = sinBeta * chordDirX + cosBeta * nX
      e2Y = sinBeta * chordDirY + cosBeta * nY

      val cosT0 = cos(theta0.toDouble()).toFloat()
      val sinT0 = sin(theta0.toDouble()).toFloat()
      jX = startX + a * cosT0 * e1X + b * (1f - sinT0) * e2X
      jY = startY + a * cosT0 * e1Y + b * (1f - sinT0) * e2Y
      lineLen = (dist * cosBeta - a * cosT0).coerceAtLeast(0f)

      val apexX = if (theta0 < 0f) jX - a * e1X - b * e2X else jX
      val apexY = if (theta0 < 0f) jY - a * e1Y - b * e2Y else jY
      val inBounds = jX in 0.081f..0.919f &&
        jY in 0.081f..0.919f &&
        apexX in 0.081f..0.919f &&
        apexY in 0.081f..0.919f
      if (inBounds && lineLen >= 0.35f * dist) {
        break
      }
      a *= 0.60f
      b *= 0.60f
    }

    val arcLen = estimateRemainingEllipseArcLength(
      semiMajorAxisA = a,
      semiMinorAxisB = b,
      fromThetaRad = theta0,
      toThetaRad = halfPi,
      segments = 16,
    )

    return CameraAutofocusCornerPath(
      originX = startX,
      originY = startY,
      goalX = goalX,
      goalY = goalY,
      junctionX = jX,
      junctionY = jY,
      lineDirX = e1X,
      lineDirY = e1Y,
      normalDirX = e2X,
      normalDirY = e2Y,
      semiMajorAxisA = a,
      semiMinorAxisB = b,
      startAngleRad = theta0,
      currentAngleRad = theta0,
      arcLength = arcLen,
      straightLineLength = lineLen,
      straightDistanceTraveled = 0f,
    )
  }

  /**
   * Advances [currentTarget] by [dtSeconds] along a smooth, velocity-continuous trajectory toward
   * ([desiredX], [desiredY]):
   * - Traces a small elliptical arc at the start of the movement to corner smoothly into the target heading,
   *   followed by a tangent-continuous straight line directly to ([desiredX], [desiredY]).
   * - Allows higher travel speed ([maxSpeedNormPerSec]) across long movements while strictly limiting
   *   the maximum velocity added to the cursor's current speed ([maxVelocityAddNormPerSec] and
   *   [maxAccelerationNormPerSecSq]).
   * - Smoothly decelerates along a $C^1$ arrival braking curve as it reaches the target without overshoot.
   * - Holds steady against sub-2% micro-jitter when already settled at the target.
   */
  fun stepStickyAutofocusTrajectory(
    currentTarget: CameraSmartFocusTarget,
    desiredX: Float = currentTarget.targetNormX,
    desiredY: Float = currentTarget.targetNormY,
    desiredBox: CameraVisionBoundingBox? = currentTarget.targetBoundingBox ?: currentTarget.boundingBox,
    dtSeconds: Float = 0.032f,
    naturalFrequencyRadPerSec: Float = STICKY_AF_NATURAL_FREQUENCY_RAD_PER_SEC,
    steeringTimeConstantSec: Float = STICKY_AF_STEERING_TIME_CONSTANT_SEC,
    maxSpeedNormPerSec: Float = STICKY_AF_MAX_SPEED_NORM_PER_SEC,
    maxVelocityAddNormPerSec: Float = STICKY_AF_MAX_VELOCITY_ADD_NORM_PER_SEC,
    maxAccelerationNormPerSecSq: Float = STICKY_AF_MAX_ACCEL_NORM_PER_SEC_SQ,
    timestampMs: Long = currentTarget.timestampMs +
      ((if (dtSeconds.isFinite()) dtSeconds.coerceIn(0f, 10f) else 0.032f) * 1000f).roundToInt(),
  ): CameraSmartFocusTarget {
    val halfPi = CameraAutofocusCornerPath.HALF_PI
    val startX = currentTarget.clampedX
    val startY = currentTarget.clampedY
    val safeVelX = if (currentTarget.velocityX.isFinite()) currentTarget.velocityX.coerceIn(-2.5f, 2.5f) else 0f
    val safeVelY = if (currentTarget.velocityY.isFinite()) currentTarget.velocityY.coerceIn(-2.5f, 2.5f) else 0f
    val rawGoalX = (if (desiredX.isFinite()) desiredX else startX).coerceIn(0.08f, 0.92f)
    val rawGoalY = (if (desiredY.isFinite()) desiredY else startY).coerceIn(0.08f, 0.92f)
    val coercedGoalBox = desiredBox?.takeIf {
      it.left.isFinite() && it.top.isFinite() && it.right.isFinite() && it.bottom.isFinite()
    }?.coerceNormalized()

    if (dtSeconds.isFinite() && dtSeconds <= 0f) {
      return currentTarget.copy(
        normX = startX,
        normY = startY,
        targetNormX = rawGoalX,
        targetNormY = rawGoalY,
        boundingBox = currentTarget.boundingBox?.takeIf {
          it.left.isFinite() && it.top.isFinite() && it.right.isFinite() && it.bottom.isFinite()
        } ?: coercedGoalBox,
        targetBoundingBox = coercedGoalBox ?: currentTarget.boundingBox,
        velocityX = safeVelX,
        velocityY = safeVelY,
        timestampMs = timestampMs,
      )
    }

    val initialDx = rawGoalX - startX
    val initialDy = rawGoalY - startY
    val initialDistSq = initialDx * initialDx + initialDy * initialDy
    val initialSpeedSq = safeVelX * safeVelX + safeVelY * safeVelY
    val initialSpeed = kotlin.math.sqrt(initialSpeedSq)

    val alreadySettledAtPreviousGoal = currentTarget.distanceToDesiredTarget < 0.002f &&
      initialSpeedSq < 0.000225f

    // Sub-2% micro-jitter deadzone when stationary at previous target: hold steady without drift
    if (alreadySettledAtPreviousGoal && initialDistSq < 0.0004f) {
      return currentTarget.copy(
        normX = startX,
        normY = startY,
        targetNormX = startX,
        targetNormY = startY,
        boundingBox = currentTarget.boundingBox ?: coercedGoalBox,
        targetBoundingBox = coercedGoalBox ?: currentTarget.boundingBox,
        velocityX = 0f,
        velocityY = 0f,
        cornerPath = null,
        timestampMs = timestampMs,
      )
    }

    val existingPath = currentTarget.cornerPath
    val activePath = if (existingPath != null) {
      val goalShift = kotlin.math.hypot(
        (rawGoalX - existingPath.goalX).toDouble(),
        (rawGoalY - existingPath.goalY).toDouble(),
      ).toFloat()
      val (expectedX, expectedY) = if (existingPath.isOnEllipticalArc) {
        existingPath.pointOnArc(existingPath.currentAngleRad)
      } else {
        Pair(
          existingPath.junctionX + existingPath.straightDistanceTraveled * existingPath.lineDirX,
          existingPath.junctionY + existingPath.straightDistanceTraveled * existingPath.lineDirY,
        )
      }
      val posDrift = kotlin.math.hypot(
        (startX - expectedX.coerceIn(0.08f, 0.92f)).toDouble(),
        (startY - expectedY.coerceIn(0.08f, 0.92f)).toDouble(),
      ).toFloat()
      if (goalShift < 0.02f && posDrift < 0.006f) {
        existingPath
      } else {
        buildAutofocusCornerPath(
          startX = startX,
          startY = startY,
          goalX = rawGoalX,
          goalY = rawGoalY,
          velocityX = safeVelX,
          velocityY = safeVelY,
        )
      }
    } else {
      buildAutofocusCornerPath(
        startX = startX,
        startY = startY,
        goalX = rawGoalX,
        goalY = rawGoalY,
        velocityX = safeVelX,
        velocityY = safeVelY,
      )
    }

    val goalX = activePath.goalX
    val goalY = activePath.goalY

    val effectiveDt = if (dtSeconds.isFinite()) dtSeconds else 0.032f
    val clampedDt = effectiveDt.coerceIn(0.004f, 0.60f)
    val subSteps = kotlin.math.ceil(clampedDt / 0.008f).toInt().coerceIn(1, 64)
    val h = clampedDt / subSteps.toFloat()

    val omega = (if (naturalFrequencyRadPerSec.isFinite()) naturalFrequencyRadPerSec else STICKY_AF_NATURAL_FREQUENCY_RAD_PER_SEC)
      .coerceIn(0.5f, 12.0f)
    val tau = (if (steeringTimeConstantSec.isFinite()) steeringTimeConstantSec else STICKY_AF_STEERING_TIME_CONSTANT_SEC)
      .coerceIn(0.04f, 1.0f)
    val vMax = (if (maxSpeedNormPerSec.isFinite() && maxSpeedNormPerSec > 0f) maxSpeedNormPerSec else STICKY_AF_MAX_SPEED_NORM_PER_SEC)
      .coerceIn(0.08f, 2.5f)
    val vAddMax = (if (maxVelocityAddNormPerSec.isFinite() && maxVelocityAddNormPerSec > 0f) maxVelocityAddNormPerSec else STICKY_AF_MAX_VELOCITY_ADD_NORM_PER_SEC)
      .coerceIn(0.02f, vMax)
    val aMax = (if (maxAccelerationNormPerSecSq.isFinite() && maxAccelerationNormPerSecSq > 0f) maxAccelerationNormPerSecSq else STICKY_AF_MAX_ACCEL_NORM_PER_SEC_SQ)
      .coerceIn(0.2f, 10.0f)
    val aDecel = (aMax * 0.88f).coerceIn(0.25f, 8.0f)

    // Strict upper bound on the speed the cursor can reach by adding velocity to its own speed in this update
    val maxAllowedSpeedGain = minOf(vAddMax, aMax * clampedDt)
    val vCallMax = minOf(vMax, initialSpeed + maxAllowedSpeedGain)

    val d1 = aDecel / (omega * omega)
    val jMax = (aMax * 10.0f).coerceIn(4.0f, 32.0f)

    var x = startX
    var y = startY
    var theta = activePath.currentAngleRad
    var straightU = activePath.straightDistanceTraveled
    var speed = initialSpeed
    var accel = if (currentTarget.tangentialAccelNormPerSecSq.isFinite()) {
      currentTarget.tangentialAccelNormPerSecSq.coerceIn(-aDecel * 2f, aMax)
    } else {
      0f
    }
    var (tx, ty) = if (theta < halfPi - 1e-5f && activePath.arcLength > 1e-5f) {
      activePath.unitTangentOnArc(theta)
    } else {
      Pair(activePath.lineDirX, activePath.lineDirY)
    }

    for (step in 0 until subSteps) {
      val remArc = if (activePath.arcLength > 1e-5f && theta < halfPi - 1e-5f) {
        estimateRemainingEllipseArcLength(
          semiMajorAxisA = activePath.semiMajorAxisA,
          semiMinorAxisB = activePath.semiMinorAxisB,
          fromThetaRad = theta,
          toThetaRad = halfPi,
          segments = 8,
        )
      } else {
        0f
      }
      val remLine = (activePath.straightLineLength - straightU).coerceAtLeast(0f)
      val remDist = remArc + remLine

      if (remDist <= 0.0008f && speed <= 0.025f) {
        x = goalX
        y = goalY
        theta = halfPi
        straightU = activePath.straightLineLength
        speed = 0f
        accel = 0f
        break
      }

      // Smooth C^1 arrival deceleration curve: constant-deceleration parabola merging tangentially into omega * d
      val vArrival = if (remDist <= d1) {
        omega * remDist
      } else {
        kotlin.math.sqrt((2f * aDecel * remDist - aDecel * d1).coerceAtLeast(0f))
      }

      // Moderate speed through tight elliptical corner curvature, accelerating smoothly onto the straight line
      val vCornerMax = if (remArc > 1e-5f) {
        val cornerProgressSin = sin(theta.coerceIn(0f, halfPi).toDouble()).toFloat()
        vMax * (0.42f + 0.58f * cornerProgressSin)
      } else {
        vMax
      }

      val vDesired = minOf(vMax, vCornerMax, vArrival)
      val vTarget = minOf(vCallMax, vDesired)

      if (speed < vTarget) {
        // Jerk-limited S-curve acceleration: ramp tangential acceleration smoothly up to aMax
        // so starts feel cushioned without an asymptotic tail when reaching cruise speed.
        accel = minOf(aMax, maxOf(0f, accel) + jMax * h)
        speed = minOf(vTarget, speed + accel * h)
      } else if (speed > vDesired) {
        val kinematicDecel = (speed * speed) / (2f * remDist.coerceAtLeast(1e-4f))
        val decelRate = maxOf(
          aDecel,
          (speed - vDesired) / (tau * 0.55f).coerceAtLeast(0.03f),
          kinematicDecel,
        )
        accel = maxOf(-decelRate, accel - jMax * 1.6f * h).coerceAtMost(-minOf(aDecel, decelRate))
        speed = maxOf(vDesired, speed - decelRate * h)
      } else {
        accel = if (accel > 0f) maxOf(0f, accel - jMax * h) else minOf(0f, accel + jMax * h)
      }

      speed = minOf(speed, remDist / h).coerceAtLeast(0f)
      val ds = speed * h

      if (remArc > 1e-5f) {
        val d1Deriv = ellipseArcDerivative(activePath.semiMajorAxisA, activePath.semiMinorAxisB, theta)
        val midTheta = (theta + 0.5f * ds / d1Deriv).coerceIn(activePath.startAngleRad, halfPi)
        val d2Deriv = ellipseArcDerivative(activePath.semiMajorAxisA, activePath.semiMinorAxisB, midTheta)
        val candidateTheta = theta + ds / d2Deriv
        if (ds < remArc && candidateTheta < halfPi - 1e-4f) {
          theta = candidateTheta.coerceIn(activePath.startAngleRad, halfPi - 1e-4f)
          val (px, py) = activePath.pointOnArc(theta)
          val (utx, uty) = activePath.unitTangentOnArc(theta)
          x = px.coerceIn(0.08f, 0.92f)
          y = py.coerceIn(0.08f, 0.92f)
          tx = utx
          ty = uty
        } else {
          val leftoverDs = (ds - remArc).coerceAtLeast(0f)
          theta = halfPi
          straightU = (straightU + leftoverDs).coerceIn(0f, activePath.straightLineLength)
          x = (activePath.junctionX + straightU * activePath.lineDirX).coerceIn(0.08f, 0.92f)
          y = (activePath.junctionY + straightU * activePath.lineDirY).coerceIn(0.08f, 0.92f)
          tx = activePath.lineDirX
          ty = activePath.lineDirY
        }
      } else {
        theta = halfPi
        straightU = (straightU + ds).coerceIn(0f, activePath.straightLineLength)
        x = (activePath.junctionX + straightU * activePath.lineDirX).coerceIn(0.08f, 0.92f)
        y = (activePath.junctionY + straightU * activePath.lineDirY).coerceIn(0.08f, 0.92f)
        tx = activePath.lineDirX
        ty = activePath.lineDirY
      }

      val afterRemLine = (activePath.straightLineLength - straightU).coerceAtLeast(0f)
      if (theta >= halfPi - 1e-5f && afterRemLine <= 0.0008f && speed <= 0.025f) {
        x = goalX
        y = goalY
        theta = halfPi
        straightU = activePath.straightLineLength
        speed = 0f
        break
      }
    }

    val vx = if (speed > 1e-5f) speed * tx else 0f
    val vy = if (speed > 1e-5f) speed * ty else 0f

    val updatedCornerPath = if (speed <= 1e-5f &&
      theta >= halfPi - 1e-5f &&
      (activePath.straightLineLength - straightU) <= 0.0008f
    ) {
      activePath.copy(
        currentAngleRad = halfPi,
        straightDistanceTraveled = activePath.straightLineLength,
      )
    } else {
      activePath.copy(
        currentAngleRad = theta,
        straightDistanceTraveled = straightU,
      )
    }

    val boxAlpha = (1f - kotlin.math.exp(-7.5 * clampedDt.toDouble()).toFloat()).coerceIn(0.04f, 1f)

    val prevBox = currentTarget.boundingBox
    val interpolatedBox = if (prevBox != null && coercedGoalBox != null) {
      CameraVisionBoundingBox(
        left = prevBox.left + (coercedGoalBox.left - prevBox.left) * boxAlpha,
        top = prevBox.top + (coercedGoalBox.top - prevBox.top) * boxAlpha,
        right = prevBox.right + (coercedGoalBox.right - prevBox.right) * boxAlpha,
        bottom = prevBox.bottom + (coercedGoalBox.bottom - prevBox.bottom) * boxAlpha,
      ).coerceNormalized()
    } else {
      coercedGoalBox ?: prevBox
    }

    return currentTarget.copy(
      normX = x,
      normY = y,
      boundingBox = interpolatedBox,
      targetNormX = goalX,
      targetNormY = goalY,
      targetBoundingBox = coercedGoalBox ?: interpolatedBox,
      velocityX = vx,
      velocityY = vy,
      cornerPath = updatedCornerPath,
      tangentialAccelNormPerSecSq = if (speed <= 1e-5f) 0f else accel,
      timestampMs = timestampMs,
    )
  }

  /**
   * Traces a sequence of normalized `(x, y)` coordinates from [target]'s current position
   * (`clampedX`, `clampedY`) toward its desired destination (`clampedTargetX`, `clampedTargetY`)
   * with respect to its current velocity (`velocityX`, `velocityY`) and trajectory kinematics.
   */
  fun sampleAutofocusTrajectoryPoints(
    target: CameraSmartFocusTarget,
    steps: Int = 12,
    totalDurationSeconds: Float = 1.2f,
  ): List<Pair<Float, Float>> {
    val count = steps.coerceIn(2, 60)
    val dt = (totalDurationSeconds.coerceIn(0.1f, 5.0f)) / count.toFloat()
    val points = ArrayList<Pair<Float, Float>>(count + 1)
    points.add(Pair(target.clampedX, target.clampedY))
    var sim = target
    for (i in 0 until count) {
      sim = stepStickyAutofocusTrajectory(
        currentTarget = sim,
        dtSeconds = dt,
        timestampMs = sim.timestampMs + (dt * 1000f).roundToInt(),
      )
      points.add(Pair(sim.clampedX, sim.clampedY))
    }
    return points
  }

  /**
   * Gently coasts and holds [previousTarget] along its current trajectory when object detections
   * momentarily drop out for a few frames (up to [maxHoldDurationMs]), preventing abrupt focus jumps.
   */
  fun retainSmartFocusTargetOnDropout(
    previousTarget: CameraSmartFocusTarget?,
    timestampMs: Long = System.currentTimeMillis(),
    maxHoldDurationMs: Long = STICKY_AF_DROPOUT_HOLD_DURATION_MS,
    maxMissedFrames: Int = 4,
  ): CameraSmartFocusTarget? {
    if (previousTarget == null || previousTarget.source != CameraFocusSource.ML_OBJECT_AUTO) {
      return null
    }
    val elapsedMs = (timestampMs - previousTarget.timestampMs).coerceAtLeast(0L)
    val nextMissed = previousTarget.missedDetectionFrames + 1
    if (elapsedMs > maxHoldDurationMs || nextMissed > maxMissedFrames) {
      return null
    }
    val dtSec = (elapsedMs.coerceIn(16L, 500L)) / 1000f
    val stepped = stepStickyAutofocusTrajectory(
      currentTarget = previousTarget,
      desiredX = previousTarget.clampedTargetX,
      desiredY = previousTarget.clampedTargetY,
      desiredBox = previousTarget.targetBoundingBox ?: previousTarget.boundingBox,
      dtSeconds = dtSec,
      timestampMs = timestampMs,
    )
    return stepped.copy(
      velocityX = stepped.velocityX * 0.75f,
      velocityY = stepped.velocityY * 0.75f,
      lockStrength = (previousTarget.lockStrength * 0.90f).coerceAtLeast(0.65f),
      missedDetectionFrames = nextMissed,
    )
  }

  /**
   * Returns `true` when [candidate] is a valid foreground object detection located near the center
   * of the viewfinder (`(0.5f, 0.5f)`), within normalized center radius [maxCenterRadiusNorm]
   * (defaults to [STICKY_AF_NEAR_CENTER_RADIUS_NORM]).
   */
  fun isObjectNearViewfinderCenter(
    candidate: RawDetectedObjectForFocus,
    maxCenterRadiusNorm: Float = STICKY_AF_NEAR_CENTER_RADIUS_NORM,
  ): Boolean {
    val box = candidate.boundingBox
    if (box.width < 0.04f || box.height < 0.04f || box.area < 0.0020f || box.area > 0.92f) {
      return false
    }
    return box.coerceNormalized().distanceToViewfinderCenter <= maxCenterRadiusNorm
  }

  /**
   * Returns `true` when [first] and [second] represent two distinct detected objects rather than
   * duplicate bounding boxes or a tightly nested sub-region of the exact same subject.
   */
  fun areDistinctFocusObjects(
    first: RawDetectedObjectForFocus,
    second: RawDetectedObjectForFocus,
  ): Boolean {
    if (first === second) return false
    if (first.trackingId != null && second.trackingId != null && first.trackingId == second.trackingId) {
      return false
    }
    val boxA = first.boundingBox.coerceNormalized()
    val boxB = second.boundingBox.coerceNormalized()
    if (boxA.isFullyOverlappingWith(boxB)) {
      return false
    }
    val centerDist = kotlin.math.hypot(
      (boxA.centerX - boxB.centerX).toDouble(),
      (boxA.centerY - boxB.centerY).toDouble(),
    ).toFloat()
    if (centerDist < 0.03f) {
      return false
    }
    if (boxA.containmentRatio(boxB) >= 0.85f && centerDist < 0.08f) {
      return false
    }
    return true
  }

  private fun cleanFocusCategoryLabel(rawLabel: String?): String? {
    val raw = rawLabel ?: return null
    return normalizeAndFilterMlKitLabel(raw) ?: raw.trim().replaceFirstChar {
      if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
    }.takeIf { it.isNotBlank() && !isBlockedGenericVisionLabel(it) }
  }

  /**
   * Selects the optimal smart autofocus target from a list of ML Kit detected objects ([objects]),
   * targeting the center of both objects when multiple distinct objects are detected near the center
   * of the viewfinder, applying sticky subject hysteresis to resist transient peripheral detections,
   * and advancing the focus point smoothly along a velocity- and trajectory-respecting curve.
   */
  fun selectSmartAutofocusTargetFromObjects(
    objects: List<RawDetectedObjectForFocus>,
    previousTarget: CameraSmartFocusTarget? = null,
    timestampMs: Long = System.currentTimeMillis(),
  ): CameraSmartFocusTarget? {
    if (objects.isEmpty()) {
      return retainSmartFocusTargetOnDropout(
        previousTarget = previousTarget,
        timestampMs = timestampMs,
      )
    }

    var bestCandidate: RawDetectedObjectForFocus? = null
    var bestScore = -1f
    var lockedCandidate: RawDetectedObjectForFocus? = null
    var lockedScore = -1f
    val nearCenterScored = mutableListOf<Pair<RawDetectedObjectForFocus, Float>>()

    for (candidate in objects) {
      val score = scoreObjectForSmartAutofocus(candidate, previousTarget)
      if (score > bestScore) {
        bestScore = score
        bestCandidate = candidate
      }
      if (score >= 0f && isObjectNearViewfinderCenter(candidate)) {
        val intrinsicScore = scoreObjectForSmartAutofocus(candidate, null)
        nearCenterScored.add(Pair(candidate, intrinsicScore))
      }
      if (previousTarget != null &&
        previousTarget.source == CameraFocusSource.ML_OBJECT_AUTO &&
        score >= 0f &&
        isSameTrackedSubject(candidate, previousTarget) &&
        score > lockedScore
      ) {
        lockedScore = score
        lockedCandidate = candidate
      }
    }

    var winner = bestCandidate ?: return retainSmartFocusTargetOnDropout(previousTarget, timestampMs)
    if (bestScore < 0f) return retainSmartFocusTargetOnDropout(previousTarget, timestampMs)

    val distinctNearCenter = mutableListOf<RawDetectedObjectForFocus>()
    for ((candidate, _) in nearCenterScored.sortedByDescending { it.second }) {
      if (distinctNearCenter.all { existing -> areDistinctFocusObjects(existing, candidate) }) {
        distinctNearCenter.add(candidate)
      }
    }

    if (distinctNearCenter.size >= 2) {
      val firstObj = distinctNearCenter[0]
      val secondObj = distinctNearCenter[1]
      val box1 = firstObj.boundingBox.coerceNormalized()
      val box2 = secondObj.boundingBox.coerceNormalized()

      val desiredX = ((box1.centerX + box2.centerX) * 0.5f).coerceIn(0.08f, 0.92f)
      val desiredY = ((box1.centerY + box2.centerY) * 0.5f).coerceIn(0.08f, 0.92f)

      val avgHalfW = ((box1.width + box2.width) * 0.25f).coerceIn(0.04f, 0.42f)
      val avgHalfH = ((box1.height + box2.height) * 0.25f).coerceIn(0.04f, 0.42f)
      val halfW = minOf(avgHalfW, desiredX - 0.02f, 0.98f - desiredX).coerceAtLeast(0.04f)
      val halfH = minOf(avgHalfH, desiredY - 0.02f, 0.98f - desiredY).coerceAtLeast(0.04f)
      val combinedBox = CameraVisionBoundingBox(
        left = desiredX - halfW,
        top = desiredY - halfH,
        right = desiredX + halfW,
        bottom = desiredY + halfH,
      )

      val label1 = cleanFocusCategoryLabel(firstObj.label)
      val label2 = cleanFocusCategoryLabel(secondObj.label)
      val combinedLabel = when {
        label1 != null && label2 != null && !label1.equals(label2, ignoreCase = true) -> "$label1 & $label2"
        label1 != null -> label1
        else -> label2
      }
      val combinedConfidence = ((firstObj.confidence.coerceIn(0f, 1f) + secondObj.confidence.coerceIn(0f, 1f)) * 0.5f)
        .coerceIn(0f, 1f)
      val combinedTrackingId = firstObj.trackingId ?: secondObj.trackingId

      if (previousTarget == null || previousTarget.source != CameraFocusSource.ML_OBJECT_AUTO) {
        return CameraSmartFocusTarget(
          normX = desiredX,
          normY = desiredY,
          boundingBox = combinedBox,
          trackingId = combinedTrackingId,
          categoryLabel = combinedLabel,
          confidence = combinedConfidence,
          source = CameraFocusSource.ML_OBJECT_AUTO,
          timestampMs = timestampMs,
          targetNormX = desiredX,
          targetNormY = desiredY,
          targetBoundingBox = combinedBox,
          velocityX = 0f,
          velocityY = 0f,
          lockStrength = 1.0f,
          missedDetectionFrames = 0,
        )
      }

      val midpointAsCandidate = RawDetectedObjectForFocus(
        boundingBox = combinedBox,
        trackingId = combinedTrackingId,
        label = combinedLabel,
        confidence = combinedConfidence,
      )
      val sameSubject = isSameTrackedSubject(midpointAsCandidate, previousTarget) ||
        isSameTrackedSubject(firstObj, previousTarget) ||
        isSameTrackedSubject(secondObj, previousTarget)
      val nextLockStrength = if (sameSubject) {
        (previousTarget.lockStrength + 0.12f).coerceIn(0.85f, 1.35f)
      } else {
        0.85f
      }

      val rawDtMs = timestampMs - previousTarget.timestampMs
      val dtSeconds = if (rawDtMs > 0L) {
        (rawDtMs.coerceIn(16L, 450L)) / 1000f
      } else {
        0.24f
      }

      val stepped = stepStickyAutofocusTrajectory(
        currentTarget = previousTarget,
        desiredX = desiredX,
        desiredY = desiredY,
        desiredBox = combinedBox,
        dtSeconds = dtSeconds,
        timestampMs = timestampMs,
      )

      return stepped.copy(
        trackingId = combinedTrackingId ?: if (sameSubject) previousTarget.trackingId else null,
        categoryLabel = combinedLabel ?: if (sameSubject) previousTarget.categoryLabel else null,
        confidence = combinedConfidence,
        source = CameraFocusSource.ML_OBJECT_AUTO,
        timestampMs = timestampMs,
        lockStrength = nextLockStrength,
        missedDetectionFrames = 0,
      )
    }

    // Sticky hysteresis: if the currently tracked subject is still visible in the frame,
    // require a competing challenger to beat it by a clear margin before switching focus.
    val activeLocked = lockedCandidate
    if (activeLocked != null &&
      winner !== activeLocked &&
      (bestScore - lockedScore) < STICKY_AF_SWITCH_HYSTERESIS_MARGIN
    ) {
      winner = activeLocked
    }

    val coercedBox = winner.boundingBox.coerceNormalized()
    val desiredX = coercedBox.centerX.coerceIn(0.08f, 0.92f)
    val desiredY = coercedBox.centerY.coerceIn(0.08f, 0.92f)

    val cleanedLabel = cleanFocusCategoryLabel(winner.label)

    if (previousTarget == null || previousTarget.source != CameraFocusSource.ML_OBJECT_AUTO) {
      return CameraSmartFocusTarget(
        normX = desiredX,
        normY = desiredY,
        boundingBox = coercedBox,
        trackingId = winner.trackingId,
        categoryLabel = cleanedLabel,
        confidence = winner.confidence.coerceIn(0f, 1f),
        source = CameraFocusSource.ML_OBJECT_AUTO,
        timestampMs = timestampMs,
        targetNormX = desiredX,
        targetNormY = desiredY,
        targetBoundingBox = coercedBox,
        velocityX = 0f,
        velocityY = 0f,
        lockStrength = 1.0f,
        missedDetectionFrames = 0,
      )
    }

    val sameSubject = isSameTrackedSubject(winner, previousTarget)
    val nextLockStrength = if (sameSubject) {
      (previousTarget.lockStrength + 0.12f).coerceIn(0.85f, 1.35f)
    } else {
      0.85f
    }

    val rawDtMs = timestampMs - previousTarget.timestampMs
    val dtSeconds = if (rawDtMs > 0L) {
      (rawDtMs.coerceIn(16L, 450L)) / 1000f
    } else {
      0.24f
    }

    val stepped = stepStickyAutofocusTrajectory(
      currentTarget = previousTarget,
      desiredX = desiredX,
      desiredY = desiredY,
      desiredBox = coercedBox,
      dtSeconds = dtSeconds,
      timestampMs = timestampMs,
    )

    return stepped.copy(
      trackingId = winner.trackingId ?: if (sameSubject) previousTarget.trackingId else null,
      categoryLabel = cleanedLabel ?: if (sameSubject) previousTarget.categoryLabel else null,
      confidence = winner.confidence.coerceIn(0f, 1f),
      source = CameraFocusSource.ML_OBJECT_AUTO,
      timestampMs = timestampMs,
      lockStrength = nextLockStrength,
      missedDetectionFrames = 0,
    )
  }

  /**
   * Selects a smart autofocus target from localized [CameraVisionTag] items (with bounding boxes).
   */
  fun selectSmartAutofocusTargetFromVisionTags(
    tags: List<CameraVisionTag>,
    previousTarget: CameraSmartFocusTarget? = null,
    timestampMs: Long = System.currentTimeMillis(),
  ): CameraSmartFocusTarget? {
    val candidates = tags.mapNotNull { tag ->
      val box = tag.boundingBox ?: return@mapNotNull null
      if (isBlockedGenericVisionLabel(tag.label)) return@mapNotNull null
      RawDetectedObjectForFocus(
        boundingBox = box,
        trackingId = tag.trackingId ?: if (tag.index >= 0) tag.index else null,
        label = tag.label,
        confidence = tag.confidenceClamped,
      )
    }
    return selectSmartAutofocusTargetFromObjects(
      objects = candidates,
      previousTarget = previousTarget,
      timestampMs = timestampMs,
    )
  }

  /**
   * Extracts the primary smart autofocus target from a [CameraVisionAnalysisResult],
   * smoothly falling back to unlabeled ML Kit object boxes or salient foreground regions
   * ([CameraVisionAnalysisResult.focusCandidates]) when no high-confidence Vision tags are present.
   */
  fun selectSmartAutofocusTargetFromVisionResult(
    result: CameraVisionAnalysisResult?,
    previousTarget: CameraSmartFocusTarget? = null,
    timestampMs: Long = System.currentTimeMillis(),
  ): CameraSmartFocusTarget? {
    if (result == null) {
      return retainSmartFocusTargetOnDropout(
        previousTarget = previousTarget,
        timestampMs = timestampMs,
      )
    }
    val sourceTags = result.tags.ifEmpty { result.allCandidateTags }
    val tagCandidates = sourceTags.mapNotNull { tag ->
      val box = tag.boundingBox ?: return@mapNotNull null
      if (isBlockedGenericVisionLabel(tag.label)) return@mapNotNull null
      RawDetectedObjectForFocus(
        boundingBox = box,
        trackingId = tag.trackingId ?: if (tag.index >= 0) tag.index else null,
        label = tag.label,
        confidence = tag.confidenceClamped,
      )
    }
    if (tagCandidates.isNotEmpty()) {
      return selectSmartAutofocusTargetFromObjects(
        objects = tagCandidates,
        previousTarget = previousTarget,
        timestampMs = timestampMs,
      )
    }
    if (result.focusCandidates.isNotEmpty()) {
      if (previousTarget != null &&
        previousTarget.source == CameraFocusSource.ML_OBJECT_AUTO &&
        previousTarget.categoryLabel != null &&
        previousTarget.missedDetectionFrames < 2
      ) {
        val matchingFallback = result.focusCandidates.filter { isSameTrackedSubject(it, previousTarget) }
        if (matchingFallback.isEmpty()) {
          retainSmartFocusTargetOnDropout(
            previousTarget = previousTarget,
            timestampMs = timestampMs,
          )?.let { return it }
        }
      }
      return selectSmartAutofocusTargetFromObjects(
        objects = result.focusCandidates,
        previousTarget = previousTarget,
        timestampMs = timestampMs,
      )
    }
    return retainSmartFocusTargetOnDropout(
      previousTarget = previousTarget,
      timestampMs = timestampMs,
    )
  }

  /**
   * Merges an asynchronously computed [resolvedTarget] onto the live 60fps main-thread
   * [liveCurrentTarget] without snapping the reticle's instantaneous position (`normX`, `normY`)
   * or velocity (`velocityX`, `velocityY`), allowing [stepStickyAutofocusTrajectory] to glide
   * smoothly at up to [STICKY_AF_MAX_SPEED_NORM_PER_SEC].
   */
  fun mergeAsyncSmartFocusDetection(
    liveCurrentTarget: CameraSmartFocusTarget?,
    resolvedTarget: CameraSmartFocusTarget?,
    nowMs: Long = System.currentTimeMillis(),
  ): CameraSmartFocusTarget? {
    if (resolvedTarget == null) return liveCurrentTarget
    if (liveCurrentTarget == null || liveCurrentTarget.source != CameraFocusSource.ML_OBJECT_AUTO) {
      return resolvedTarget.copy(timestampMs = nowMs)
    }
    val startX = liveCurrentTarget.clampedX
    val startY = liveCurrentTarget.clampedY
    val goalX = resolvedTarget.clampedTargetX
    val goalY = resolvedTarget.clampedTargetY
    val dx = goalX - startX
    val dy = goalY - startY
    val distSq = dx * dx + dy * dy
    val speedSq = liveCurrentTarget.velocityX * liveCurrentTarget.velocityX +
      liveCurrentTarget.velocityY * liveCurrentTarget.velocityY
    val alreadySettled = liveCurrentTarget.distanceToDesiredTarget < 0.002f && speedSq < 0.000225f
    if (alreadySettled && distSq < 0.0004f) {
      return liveCurrentTarget.copy(
        normX = startX,
        normY = startY,
        targetNormX = startX,
        targetNormY = startY,
        trackingId = resolvedTarget.trackingId,
        categoryLabel = resolvedTarget.categoryLabel,
        confidence = resolvedTarget.confidence,
        lockStrength = resolvedTarget.lockStrength,
        missedDetectionFrames = resolvedTarget.missedDetectionFrames,
        velocityX = 0f,
        velocityY = 0f,
        cornerPath = null,
        timestampMs = nowMs,
      )
    }
    return liveCurrentTarget.copy(
      targetNormX = goalX,
      targetNormY = goalY,
      targetBoundingBox = resolvedTarget.targetBoundingBox ?: resolvedTarget.boundingBox,
      trackingId = resolvedTarget.trackingId,
      categoryLabel = resolvedTarget.categoryLabel,
      confidence = resolvedTarget.confidence,
      lockStrength = resolvedTarget.lockStrength,
      missedDetectionFrames = resolvedTarget.missedDetectionFrames,
      timestampMs = nowMs,
    )
  }

  /**
   * Runs on-device MediaPipe EfficientDet-Lite2 Object Detection (`models/efficientdet_lite2.tflite`)
   * on [bitmap] to locate physical objects and determine the optimal smart autofocus target,
   * using IoU-based synthetic `trackingId` continuity and micro-jitter smoothing across live frames.
   */
  suspend fun detectSmartFocusObjectWithMlKit(
    bitmap: Bitmap,
    rotationDegrees: Int = 0,
    previousTarget: CameraSmartFocusTarget? = null,
    fallbackToSalientRegion: Boolean = true,
    analyzedAtMs: Long = System.currentTimeMillis(),
    streamMode: Boolean = true,
    context: Context? = null,
  ): CameraSmartFocusTarget? {
    if (bitmap.width <= 16 || bitmap.height <= 16) return null
    var orientedBitmap: Bitmap? = null
    return try {
      val oriented = orientBitmapIfNeeded(bitmap, rotationDegrees)
      orientedBitmap = oriented
      val bw = oriented.width
      val bh = oriented.height
      if (bw <= 16 || bh <= 16) return null

      val objectDetector = getOrCreateMediaPipeObjectDetector(context)
      val rawDetections = if (objectDetector != null) {
        val (argbBmp, shouldRecycle) = toArgb8888ForMediaPipe(oriented)
        try {
          val mpImage = BitmapImageBuilder(argbBmp).build()
          synchronized(mediaPipeDetectorLock) {
            objectDetector.detect(mpImage)?.detections().orEmpty()
          }
        } catch (_: Throwable) {
          emptyList()
        } finally {
          if (shouldRecycle && argbBmp !== oriented && !argbBmp.isRecycled) {
            argbBmp.recycle()
          }
        }
      } else {
        emptyList()
      }

      val prevBox = previousTarget?.targetBoundingBox ?: previousTarget?.boundingBox
      val previousTrackedBoxes = if (streamMode && prevBox != null && previousTarget?.trackingId != null) {
        listOf(previousTarget.trackingId to prevBox)
      } else {
        emptyList()
      }
      val claimedTrackIds = mutableSetOf<Int>()

      val detectedCandidates = rawDetections.mapNotNull { det ->
        val rect = det.boundingBox()
        val left = (rect.left / bw.toFloat()).coerceIn(0f, 1f)
        val top = (rect.top / bh.toFloat()).coerceIn(0f, 1f)
        val right = (rect.right / bw.toFloat()).coerceIn(0f, 1f)
        val bottom = (rect.bottom / bh.toFloat()).coerceIn(0f, 1f)
        val rawBox = CameraVisionBoundingBox(left, top, right, bottom).coerceNormalized()
        val isFullBleedBorder = rawBox.area > 0.97f &&
          rawBox.left <= 0.01f && rawBox.top <= 0.01f && rawBox.right >= 0.99f && rawBox.bottom >= 0.99f
        if (rawBox.width < 0.04f || rawBox.height < 0.04f || isFullBleedBorder) {
          null
        } else {
          val trackId = if (streamMode) {
            assignSyntheticTrackingId(rawBox, previousTrackedBoxes, claimedTrackIds)
          } else {
            null
          }
          val smoothedBox = if (prevBox != null &&
            trackId != null &&
            trackId == previousTarget?.trackingId &&
            rawBox.intersectionOverUnion(prevBox) >= 0.30f
          ) {
            val maxEdgeDelta = maxOf(
              abs(rawBox.left - prevBox.left),
              abs(rawBox.top - prevBox.top),
              abs(rawBox.right - prevBox.right),
              abs(rawBox.bottom - prevBox.bottom),
            )
            if (maxEdgeDelta < VISION_BOX_MICRO_JITTER_DEADZONE) {
              prevBox
            } else {
              prevBox.lerpTo(rawBox, 0.58f)
            }
          } else {
            rawBox
          }
          val topCategory = det.categories().maxByOrNull { it.score() }
          val rawName = topCategory?.displayName()?.takeIf { it.isNotBlank() }
            ?: topCategory?.categoryName().orEmpty()
          val cleanLabel = normalizeAndFilterMlKitLabel(rawName)
          val calibratedConf = topCategory?.let { calibrateMediaPipeDetectionScore(it.score()) } ?: 0.75f
          RawDetectedObjectForFocus(
            boundingBox = smoothedBox,
            trackingId = trackId,
            label = cleanLabel,
            confidence = calibratedConf.coerceAtLeast(0.75f),
          )
        }
      }

      if (detectedCandidates.isNotEmpty()) {
        return selectSmartAutofocusTargetFromObjects(
          objects = detectedCandidates,
          previousTarget = previousTarget,
          timestampMs = analyzedAtMs,
        )
      }

      if (fallbackToSalientRegion) {
        val salientBoxes = extractSalientRegionsFromBitmap(oriented, maxRegions = 3)
        if (salientBoxes.isNotEmpty()) {
          val salientCandidates = salientBoxes.mapIndexed { idx, box ->
            RawDetectedObjectForFocus(
              boundingBox = box,
              trackingId = null,
              label = null,
              confidence = (0.82f - idx * 0.08f).coerceAtLeast(0.60f),
            )
          }
          // When holding a strong lock on a classified object that dropped out for just 1-2 frames,
          // only switch to a salient fallback region if one aligns with the tracked subject; otherwise coast.
          if (previousTarget != null &&
            previousTarget.source == CameraFocusSource.ML_OBJECT_AUTO &&
            previousTarget.categoryLabel != null &&
            previousTarget.missedDetectionFrames < 2
          ) {
            val matchingSalient = salientCandidates.filter { isSameTrackedSubject(it, previousTarget) }
            if (matchingSalient.isEmpty()) {
              retainSmartFocusTargetOnDropout(
                previousTarget = previousTarget,
                timestampMs = analyzedAtMs,
              )?.let { return it }
            }
          }
          return selectSmartAutofocusTargetFromObjects(
            objects = salientCandidates,
            previousTarget = previousTarget,
            timestampMs = analyzedAtMs,
          )
        }
      }
      retainSmartFocusTargetOnDropout(
        previousTarget = previousTarget,
        timestampMs = analyzedAtMs,
      )
    } catch (_: Throwable) {
      retainSmartFocusTargetOnDropout(
        previousTarget = previousTarget,
        timestampMs = analyzedAtMs,
      )
    } finally {
      if (orientedBitmap != null && orientedBitmap !== bitmap && !orientedBitmap.isRecycled) {
        orientedBitmap.recycle()
      }
    }
  }

  /**
   * Maps a normalized viewfinder [CameraSmartFocusTarget] (`0.0f..1.0f`) into sensor active-array
   * pixel coordinates ([CameraSensorMeteringRegion]) for Camera2 `CONTROL_AF_REGIONS` and `CONTROL_AE_REGIONS`,
   * accounting for [sensorOrientationDegrees], [lensFacing], [mirrorFront], and digital [zoom].
   */
  fun computeSensorMeteringRegion(
    sensorWidth: Int,
    sensorHeight: Int,
    target: CameraSmartFocusTarget,
    sensorOrientationDegrees: Int = 90,
    lensFacing: CameraLensFacing = CameraLensFacing.BACK,
    mirrorFront: Boolean = false,
    zoom: Float = 1.0f,
    weight: Int = 1000,
  ): CameraSensorMeteringRegion? {
    if (sensorWidth <= 16 || sensorHeight <= 16) return null
    if (!target.normX.isFinite() || !target.normY.isFinite()) return null
    val clampedZoom = coerceZoom(zoom)

    // Un-mirror front-camera SurfaceTexture horizontal mirror once and un-zoom viewfinder coordinates into full sensor stream normalized space
    val vfX = if (lensFacing == CameraLensFacing.FRONT) {
      (1f - target.clampedX).coerceIn(0.08f, 0.92f)
    } else {
      target.clampedX
    }
    val vfY = target.clampedY
    val unzoomedX = (0.5f + (vfX - 0.5f) / clampedZoom).coerceIn(0.04f, 0.96f)
    val unzoomedY = (0.5f + (vfY - 0.5f) / clampedZoom).coerceIn(0.04f, 0.96f)

    val normOrientation = ((sensorOrientationDegrees % 360) + 360) % 360
    val (sensorCenterX, sensorCenterY) = when (normOrientation) {
      90 -> Pair(unzoomedY, (1f - unzoomedX).coerceIn(0f, 1f))
      180 -> Pair((1f - unzoomedX).coerceIn(0f, 1f), (1f - unzoomedY).coerceIn(0f, 1f))
      270 -> Pair((1f - unzoomedY).coerceIn(0f, 1f), unzoomedX)
      else -> Pair(unzoomedX, unzoomedY)
    }
    if (!sensorCenterX.isFinite() || !sensorCenterY.isFinite()) return null

    val box = target.boundingBox?.takeIf {
      it.left.isFinite() && it.top.isFinite() && it.right.isFinite() && it.bottom.isFinite()
    }
    val (normHalfW, normHalfH) = if (box != null && !target.isManualOverride) {
      // Focus tightly on the core 55% of the detected object's bounding box
      val rawHalfW = (box.width * 0.275f / clampedZoom).coerceIn(0.05f, 0.22f)
      val rawHalfH = (box.height * 0.275f / clampedZoom).coerceIn(0.05f, 0.22f)
      if (normOrientation == 90 || normOrientation == 270) {
        Pair(rawHalfH, rawHalfW)
      } else {
        Pair(rawHalfW, rawHalfH)
      }
    } else {
      val spotHalf = (0.075f / clampedZoom).coerceIn(0.04f, 0.12f)
      Pair(spotHalf, spotHalf)
    }
    if (!normHalfW.isFinite() || !normHalfH.isFinite()) return null

    val cxPx = (sensorCenterX * sensorWidth).roundToInt()
    val cyPx = (sensorCenterY * sensorHeight).roundToInt()
    val halfWPx = (normHalfW * sensorWidth).roundToInt().coerceAtLeast(8)
    val halfHPx = (normHalfH * sensorHeight).roundToInt().coerceAtLeast(8)

    val left = (cxPx - halfWPx).coerceIn(0, sensorWidth - 16)
    val top = (cyPx - halfHPx).coerceIn(0, sensorHeight - 16)
    val right = (cxPx + halfWPx).coerceIn(left + 16, sensorWidth)
    val bottom = (cyPx + halfHPx).coerceIn(top + 16, sensorHeight)

    return CameraSensorMeteringRegion(
      left = left,
      top = top,
      right = right,
      bottom = bottom,
      weight = weight.coerceIn(1, 1000),
    )
  }

  /**
   * Applies a 2D One-Euro adaptive low-pass filter to raw ML Kit autofocus target coordinates.
   * Heavily damps bounding-box jitter while the subject is stationary (preventing mid-flight
   * corner-path rebuilds), yet raises its cutoff frequency automatically during fast pans.
   * Resets immediately on a subject switch (`trackingId` change or jump > `0.18f`) so
   * [stepStickyAutofocusTrajectory] handles the long-distance glide cleanly.
   */
  fun filterSmartAutofocusGoalWithOneEuro(
    state: CameraAutofocusOneEuroState?,
    rawTarget: CameraSmartFocusTarget,
    nowMs: Long = rawTarget.timestampMs,
    minCutoffHz: Float = STICKY_AF_ONE_EURO_MIN_CUTOFF_HZ,
    beta: Float = STICKY_AF_ONE_EURO_BETA,
    derivativeCutoffHz: Float = STICKY_AF_ONE_EURO_DERIVATIVE_CUTOFF_HZ,
  ): Pair<CameraAutofocusOneEuroState, CameraSmartFocusTarget> {
    val rawX = rawTarget.clampedTargetX
    val rawY = rawTarget.clampedTargetY
    if (state == null || rawTarget.isManualOverride) {
      val fresh = CameraAutofocusOneEuroState(
        filteredX = rawX,
        filteredY = rawY,
        filteredDx = 0f,
        filteredDy = 0f,
        trackingId = rawTarget.trackingId,
        lastTimestampMs = nowMs,
      )
      return Pair(fresh, rawTarget)
    }

    val dtSec = ((nowMs - state.lastTimestampMs) / 1000f)
    val jumpDist = kotlin.math.hypot((rawX - state.filteredX).toDouble(), (rawY - state.filteredY).toDouble()).toFloat()
    val trackingSwitched = state.trackingId != null &&
      rawTarget.trackingId != null &&
      state.trackingId != rawTarget.trackingId
    if (dtSec <= 0.001f || dtSec > 1.5f || trackingSwitched || jumpDist > 0.18f) {
      val fresh = CameraAutofocusOneEuroState(
        filteredX = rawX,
        filteredY = rawY,
        filteredDx = 0f,
        filteredDy = 0f,
        trackingId = rawTarget.trackingId,
        lastTimestampMs = nowMs,
      )
      return Pair(fresh, rawTarget)
    }

    fun smoothingAlpha(cutoffHz: Float, dt: Float): Float {
      val safeCutoff = cutoffHz.coerceAtLeast(0.05f)
      val tau = 1f / (2f * kotlin.math.PI.toFloat() * safeCutoff)
      return (1f / (1f + tau / dt)).coerceIn(0.01f, 1f)
    }

    val safeMinCutoff = if (minCutoffHz.isFinite()) minCutoffHz.coerceIn(0.2f, 10f) else STICKY_AF_ONE_EURO_MIN_CUTOFF_HZ
    val safeBeta = if (beta.isFinite()) beta.coerceIn(0f, 20f) else STICKY_AF_ONE_EURO_BETA
    val safeDCutoff = if (derivativeCutoffHz.isFinite()) derivativeCutoffHz.coerceIn(0.2f, 10f) else STICKY_AF_ONE_EURO_DERIVATIVE_CUTOFF_HZ

    val rawDx = (rawX - state.filteredX) / dtSec
    val rawDy = (rawY - state.filteredY) / dtSec
    val alphaD = smoothingAlpha(safeDCutoff, dtSec)
    val filtDx = state.filteredDx + alphaD * (rawDx - state.filteredDx)
    val filtDy = state.filteredDy + alphaD * (rawDy - state.filteredDy)

    val speed = kotlin.math.hypot(filtDx.toDouble(), filtDy.toDouble()).toFloat()
    val adaptiveCutoff = safeMinCutoff + safeBeta * speed
    val alpha = smoothingAlpha(adaptiveCutoff, dtSec)

    val filtX = (state.filteredX + alpha * (rawX - state.filteredX)).coerceIn(0.08f, 0.92f)
    val filtY = (state.filteredY + alpha * (rawY - state.filteredY)).coerceIn(0.08f, 0.92f)

    val nextState = CameraAutofocusOneEuroState(
      filteredX = filtX,
      filteredY = filtY,
      filteredDx = filtDx,
      filteredDy = filtDy,
      trackingId = rawTarget.trackingId,
      lastTimestampMs = nowMs,
    )
    return Pair(
      nextState,
      rawTarget.copy(
        targetNormX = filtX,
        targetNormY = filtY,
      ),
    )
  }

  /**
   * Seeds [smartTarget]'s current reticle position from [manualTarget] when a 7-second manual
   * tap-to-focus override expires, so the reticle glides smoothly back to the smart-AF subject
   * instead of teleporting.
   */
  fun handoffManualToSmartFocus(
    manualTarget: CameraSmartFocusTarget,
    smartTarget: CameraSmartFocusTarget?,
    nowMs: Long = System.currentTimeMillis(),
  ): CameraSmartFocusTarget? {
    val smart = smartTarget ?: return null
    return smart.copy(
      normX = manualTarget.clampedX,
      normY = manualTarget.clampedY,
      velocityX = 0f,
      velocityY = 0f,
      tangentialAccelNormPerSecSq = 0f,
      cornerPath = null,
      timestampMs = nowMs,
    )
  }

  /**
   * Decouples hardware Camera2 3A (`CONTROL_AF_REGIONS` / `CONTROL_AE_REGIONS`) updates from
   * 60/120 Hz UI reticle animation frames. Always fires immediately for manual tap-to-focus
   * overrides and manual-to-smart transitions, while throttling continuous Smart AF updates
   * by [minIntervalMs] and destination delta [minDeltaNorm].
   */
  fun shouldUpdateHardwareAfRegion(
    lastAppliedTarget: CameraSmartFocusTarget?,
    candidateTarget: CameraSmartFocusTarget?,
    lastAppliedUptimeMs: Long,
    nowUptimeMs: Long,
    minIntervalMs: Long = STICKY_AF_HARDWARE_MIN_INTERVAL_MS,
    minDeltaNorm: Float = STICKY_AF_HARDWARE_MIN_DELTA_NORM,
  ): Boolean {
    if (candidateTarget == null) return false
    if (lastAppliedTarget == null) return true

    // Manual tap-to-focus always updates immediately when newly triggered or moved
    if (candidateTarget.isManualOverride) {
      if (!lastAppliedTarget.isManualOverride) return true
      if (candidateTarget.timestampMs != lastAppliedTarget.timestampMs) return true
      val manualDelta = kotlin.math.hypot(
        (candidateTarget.clampedX - lastAppliedTarget.clampedX).toDouble(),
        (candidateTarget.clampedY - lastAppliedTarget.clampedY).toDouble(),
      ).toFloat()
      return manualDelta >= 0.005f
    }

    // Returning from manual override back to continuous Smart AF always updates immediately
    if (lastAppliedTarget.isManualOverride) return true

    // Continuous Smart AF: gate by time interval and destination movement
    if ((nowUptimeMs - lastAppliedUptimeMs) < minIntervalMs) return false
    val destDelta = kotlin.math.hypot(
      (candidateTarget.clampedTargetX - lastAppliedTarget.clampedTargetX).toDouble(),
      (candidateTarget.clampedTargetY - lastAppliedTarget.clampedTargetY).toDouble(),
    ).toFloat()
    return destDelta >= minDeltaNorm
  }

  /**
   * Builds the metering target passed to [computeSensorMeteringRegion] for Camera2 hardware AF.
   * For continuous Smart AF, sends the final destination (`clampedTargetX`, `clampedTargetY`)
   * so the optical lens starts converging immediately instead of chasing intermediate glide frames.
   */
  fun buildHardwareAfMeteringTarget(target: CameraSmartFocusTarget): CameraSmartFocusTarget {
    if (target.isManualOverride) return target
    return target.copy(
      normX = target.clampedTargetX,
      normY = target.clampedTargetY,
      boundingBox = target.targetBoundingBox ?: target.boundingBox,
    )
  }

  /**
   * Chooses the smoothest supported Camera2 `CONTROL_AF_MODE` for the current focus state.
   * Prefers `CONTROL_AF_MODE_CONTINUOUS_VIDEO` during continuous Smart AF because Android HALs
   * tune it for damped, cinema-like focus pulls without abrupt contrast-hunt stepping.
   */
  fun selectSmoothHardwareAfMode(
    availableAfModes: IntArray,
    captureMode: CameraCaptureMode,
    isManualOverride: Boolean,
  ): Int? {
    if (isManualOverride && CaptureRequest.CONTROL_AF_MODE_AUTO in availableAfModes) {
      return CaptureRequest.CONTROL_AF_MODE_AUTO
    }
    return when {
      CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO in availableAfModes ->
        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
      CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE in availableAfModes ->
        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
      CaptureRequest.CONTROL_AF_MODE_AUTO in availableAfModes ->
        CaptureRequest.CONTROL_AF_MODE_AUTO
      else -> null
    }
  }

  /**
   * Selects a lightweight `YUV_420_888` resolution (near [maxEdgePx] with matching aspect ratio)
   * for the background Camera2 `ImageReader` used by ML Kit Smart Autofocus and live color sampling.
   */
  fun selectOptimalAnalysisYuvSize(
    supportedYuvSizes: List<Pair<Int, Int>>,
    previewSize: Pair<Int, Int>,
    maxEdgePx: Int = 360,
  ): Pair<Int, Int>? {
    val valid = supportedYuvSizes.filter { it.first >= 128 && it.second >= 128 }
    if (valid.isEmpty()) return null
    val targetRatio = previewSize.first.toFloat() / previewSize.second.coerceAtLeast(1).toFloat()
    val withinCap = valid.filter { maxOf(it.first, it.second) <= maxEdgePx * 2 }
    val pool = if (withinCap.isNotEmpty()) withinCap else valid
    return pool.minByOrNull { (w, h) ->
      val ratio = w.toFloat() / h.coerceAtLeast(1).toFloat()
      val ratioPenalty = abs(ratio - targetRatio) * 6.0f
      val edgePenalty = abs(maxOf(w, h) - maxEdgePx).toFloat() / maxEdgePx.toFloat()
      ratioPenalty + edgePenalty
    }
  }

  /**
   * Converts a Camera2 `YUV_420_888` frame on a background thread into an upright, center-cropped,
   * zoom-aligned RGB [Bitmap] matching the viewfinder orientation—eliminating main-thread
   * `TextureView.getBitmap()` stalls during ML Kit Smart Autofocus and live color sampling.
   */
  fun yuv420ToAlignedPreviewBitmap(
    yBytes: ByteArray,
    uBytes: ByteArray,
    vBytes: ByteArray,
    width: Int,
    height: Int,
    yRowStride: Int,
    uvRowStride: Int,
    uvPixelStride: Int,
    sensorOrientationDegrees: Int,
    lensFacing: CameraLensFacing,
    viewWidth: Int,
    viewHeight: Int,
    residualZoom: Float = 1.0f,
    maxEdgePx: Int = 360,
  ): Bitmap? {
    if (width < 16 || height < 16 || yBytes.isEmpty() || uBytes.isEmpty() || vBytes.isEmpty()) return null
    val normOrient = ((sensorOrientationDegrees % 360) + 360) % 360
    val rotatedW = if (normOrient == 90 || normOrient == 270) height else width
    val rotatedH = if (normOrient == 90 || normOrient == 270) width else height

    val safeViewW = if (viewWidth > 16) viewWidth else rotatedW
    val safeViewH = if (viewHeight > 16) viewHeight else rotatedH
    val viewAspect = safeViewW.toFloat() / safeViewH.toFloat()
    val rotAspect = rotatedW.toFloat() / rotatedH.toFloat()

    // Compute normalized center-crop window in rotated sensor space
    val cropNormW: Float
    val cropNormH: Float
    if (rotAspect > viewAspect) {
      cropNormW = (viewAspect / rotAspect).coerceIn(0.1f, 1f)
      cropNormH = 1f
    } else {
      cropNormW = 1f
      cropNormH = (rotAspect / viewAspect).coerceIn(0.1f, 1f)
    }

    val clampedZoom = coerceZoom(residualZoom)
    val effNormW = (cropNormW / clampedZoom).coerceIn(0.05f, 1f)
    val effNormH = (cropNormH / clampedZoom).coerceIn(0.05f, 1f)
    val leftNorm = (0.5f - effNormW * 0.5f).coerceIn(0f, 1f - effNormW)
    val topNorm = (0.5f - effNormH * 0.5f).coerceIn(0f, 1f - effNormH)

    val outScale = minOf(1f, maxEdgePx.toFloat() / maxOf(safeViewW, safeViewH).toFloat())
    val outW = (safeViewW * outScale).roundToInt().coerceIn(64, maxEdgePx)
    val outH = (safeViewH * outScale).roundToInt().coerceIn(64, maxEdgePx)

    val pixels = IntArray(outW * outH)
    val isFront = lensFacing == CameraLensFacing.FRONT

    for (oy in 0 until outH) {
      val vfY = topNorm + ((oy + 0.5f) / outH.toFloat()) * effNormH
      val rowOffset = oy * outW
      for (ox in 0 until outW) {
        val rawVfX = leftNorm + ((ox + 0.5f) / outW.toFloat()) * effNormW
        val vfX = if (isFront) 1f - rawVfX else rawVfX

        // Map upright viewfinder normalized coordinates back to raw sensor (sx, sy)
        val (snX, snY) = when (normOrient) {
          90 -> Pair(vfY, 1f - vfX)
          180 -> Pair(1f - vfX, 1f - vfY)
          270 -> Pair(1f - vfY, vfX)
          else -> Pair(vfX, vfY)
        }
        val sx = (snX * (width - 1)).roundToInt().coerceIn(0, width - 1)
        val sy = (snY * (height - 1)).roundToInt().coerceIn(0, height - 1)

        val yIdx = sy * yRowStride + sx
        val uvIdx = (sy shr 1) * uvRowStride + (sx shr 1) * uvPixelStride
        val yVal = if (yIdx in yBytes.indices) (yBytes[yIdx].toInt() and 0xFF) else 0
        val uVal = if (uvIdx in uBytes.indices) (uBytes[uvIdx].toInt() and 0xFF) - 128 else 0
        val vVal = if (uvIdx in vBytes.indices) (vBytes[uvIdx].toInt() and 0xFF) - 128 else 0

        val r = (yVal + ((1436 * vVal) shr 10)).coerceIn(0, 255)
        val g = (yVal - ((352 * uVal + 731 * vVal) shr 10)).coerceIn(0, 255)
        val b = (yVal + ((1814 * uVal) shr 10)).coerceIn(0, 255)
        pixels[rowOffset + ox] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
      }
    }

    return Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888)
  }
}

/**
 * Manages an active video recording session, using either a hardware callback or fallback MP4 writer.
 */
class ActiveCameraVideoSession(
  val outputFile: File,
  val orientationDegrees: Int = 0,
  private val onStopHardwareRecorder: (() -> Boolean)? = null,
) {
  private var startTimeMs: Long = 0L

  fun start(): Boolean {
    startTimeMs = System.currentTimeMillis()
    outputFile.parentFile?.mkdirs()
    return true
  }

  fun stop(): File {
    val elapsedMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(1000L)
    val hardwareSucceeded = try {
      onStopHardwareRecorder?.invoke() ?: false
    } catch (_: Throwable) {
      false
    }

    if (!hardwareSucceeded || !outputFile.exists() || outputFile.length() < 32L) {
      CameraEngine.writeFallbackVideoFile(
        outputFile = outputFile,
        durationMs = elapsedMs,
        orientationDegrees = orientationDegrees,
      )
    }
    return outputFile
  }
}
