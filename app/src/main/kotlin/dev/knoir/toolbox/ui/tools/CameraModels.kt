package dev.knoir.toolbox.ui.tools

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
import android.hardware.camera2.CameraExtensionCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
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
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Indicates whether the active camera focus target is driven by default continuous autofocus,
 * ML Kit Object Detection smart autofocus, or a 9-second manual user override.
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
      CameraFocusSource.MANUAL_OVERRIDE -> "Manual • 9s"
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
 * Live Camera2 hardware 3A autofocus & lens telemetry extracted from `TotalCaptureResult`.
 */
data class CameraHardwareAfStatus(
  val afState: Int = CaptureResult.CONTROL_AF_STATE_INACTIVE,
  val lensState: Int = CaptureResult.LENS_STATE_STATIONARY,
  val updatedUptimeMs: Long = 0L,
) {
  val isScanning: Boolean
    get() = afState == CaptureResult.CONTROL_AF_STATE_PASSIVE_SCAN ||
      afState == CaptureResult.CONTROL_AF_STATE_ACTIVE_SCAN ||
      lensState == CaptureResult.LENS_STATE_MOVING

  val isFocused: Boolean
    get() = afState == CaptureResult.CONTROL_AF_STATE_PASSIVE_FOCUSED ||
      afState == CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED
}

/**
 * Multi-frame confirmation state preventing single-frame ML detection flicker from
 * causing Smart Autofocus to jump to a competing subject.
 */
data class CameraAutofocusSwitchDebounceState(
  val pendingTargetX: Float,
  val pendingTargetY: Float,
  val pendingTrackingId: Int? = null,
  val pendingCategoryLabel: String? = null,
  val consecutiveFrames: Int = 1,
  val firstSeenMs: Long = 0L,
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
 * Lightweight snapshot of a single Camera2 `YUV_420_888` frame used for multi-frame Night Sight
 * pyramid alignment, ghost-free temporal stacking, and `-1.5 EV` highlight recovery.
 */
data class CameraYuvFrame(
  val yBytes: ByteArray,
  val uBytes: ByteArray,
  val vBytes: ByteArray,
  val width: Int,
  val height: Int,
  val yRowStride: Int = width,
  val uvRowStride: Int = (width + 1) / 2,
  val uvPixelStride: Int = 1,
  val isHighlightProtectionFrame: Boolean = false,
  val evOffset: Float = 0f,
)

/**
 * Pure-JVM RGBA pixel buffer produced by [CameraEngine.mergeNightSightYuvFramesToPixels] before
 * wrapping into an Android [Bitmap], allowing deterministic pixel-level verification in unit tests.
 */
data class CameraMergedRgbaBuffer(
  val pixels: IntArray,
  val width: Int,
  val height: Int,
  val referenceFrameIndex: Int,
  val mergedNormalFrameCount: Int,
)

/**
 * Live sensor & luma telemetry used to drive automatic Night Mode hysteresis and multi-frame burst planning.
 *
 * - [exposureIndex] (`ISO * exposureTimeMs`) reflects true physical scene darkness before post-AE brightness normalization.
 * - [averageLuma], [p75Luma], and [p99Luma] (`0..255`) provide fallback scene luminance & highlight point-source detection.
 * - [gyroMagnitudeRadPerSec] tracks device angular motion so steady hands / tripods can integrate more frames safely.
 */
data class CameraNightTelemetry(
  val sensorIso: Int? = null,
  val exposureTimeNs: Long? = null,
  val averageLuma: Int? = null,
  val p75Luma: Int? = null,
  val p99Luma: Int? = null,
  val gyroMagnitudeRadPerSec: Float = 0f,
) {
  val exposureIndex: Float?
    get() {
      val iso = sensorIso?.takeIf { it > 0 } ?: return null
      val expNs = exposureTimeNs?.takeIf { it > 0L } ?: return null
      return iso.toFloat() * (expNs.toDouble() / 1_000_000.0).toFloat()
    }
}

/**
 * Planned multi-frame Night Sight burst configuration adapted to scene darkness, bright point highlights,
 * and handheld vs. steady gyroscope stability.
 */
data class CameraNightBurstPlan(
  val totalFrames: Int,
  val includeHighlightProtectionFrame: Boolean,
  val highlightFrameEvOffset: Float = -1.5f,
  val baseExposureBoostEv: Float = 0.35f,
  val estimatedDurationMs: Long,
) {
  val formattedDurationLabel: String
    get() = String.format(Locale.US, "%.1fs", (estimatedDurationMs.coerceAtLeast(100L) / 1000f))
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
  APP_LINK(displayName = "App Link", primaryActionLabel = "Open App"),
  WIFI(displayName = "Wi-Fi Network", primaryActionLabel = "Wi-Fi Settings"),
  EMAIL(displayName = "Email", primaryActionLabel = "Send Email"),
  PHONE(displayName = "Phone Number", primaryActionLabel = "Dial Number"),
  SMS(displayName = "SMS Message", primaryActionLabel = "Send SMS"),
  GEO(displayName = "Geo Coordinates", primaryActionLabel = "Open Map"),
  CONTACT(displayName = "Contact Card", primaryActionLabel = "Add Contact"),
  CALENDAR(displayName = "Calendar Event", primaryActionLabel = "Add Event"),
  ISBN(displayName = "ISBN Book Barcode", primaryActionLabel = "Copy ISBN"),
  PRODUCT(displayName = "Product Barcode", primaryActionLabel = "Copy Barcode"),
  BARCODE_ID(displayName = "Industrial Barcode", primaryActionLabel = "Copy Code"),
  TEXT(displayName = "Plain Text", primaryActionLabel = "Copy Text"),
}

/**
 * Actionable intent category extracted from a decoded QR code or barcode payload.
 */
enum class CameraScanActionKind {
  OPEN_URL,
  OPEN_APP,
  DIAL_PHONE,
  SEND_EMAIL,
  SEND_SMS,
  OPEN_MAP,
  ADD_CONTACT,
  ADD_EVENT,
  WIFI_SETTINGS,
}

/**
 * Represents an actionable entity (web link, app deep link, phone number, email address,
 * SMS recipient, map location, contact, calendar event, or Wi-Fi settings) detected inside
 * a decoded QR code.
 */
data class CameraScanDetectedAction(
  val kind: CameraScanActionKind,
  val label: String,
  val value: String,
  val targetUri: String = value,
  val secondaryText: String? = null,
  val packageName: String? = null,
)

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
  val detectedActions: List<CameraScanDetectedAction> = emptyList(),
) {
  val timestampFormatted: String get() = FileManagerEngine.formatTimestamp(scannedAtMs)
  val is2D: Boolean get() = format.is2D
  val primaryAction: CameraScanDetectedAction? get() = detectedActions.firstOrNull()
  val hasDirectAction: Boolean get() = detectedActions.isNotEmpty()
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
  val supportsNightExtension: Boolean = false,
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
  val supportsNightExtension: Boolean = false,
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


