package dev.knoir.toolbox.ui.tools

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pixel-space object detection result produced by [ToolboxVisionEngine.detectObjects].
 */
data class OnnxVisionDetection(
  val left: Float,
  val top: Float,
  val right: Float,
  val bottom: Float,
  val label: String,
  val score: Float,
  val classIndex: Int,
)

/**
 * ImageNet-1K classification result produced by [ToolboxVisionEngine.classifyImage].
 */
data class OnnxVisionClassification(
  val label: String,
  val score: Float,
  val classIndex: Int,
)

/**
 * On-device FOSS computer vision engine powered by **ONNX Runtime Android** (MIT):
 * 1. **Object Detection**: **YOLOX-Tiny** (`models/yolox_tiny.onnx`, Apache-2.0, COCO 80 classes,
 *    `416x416` anchor-free multi-scale detector).
 * 2. **Fine-Grained Image Classification**: **MobileNetV4-Conv-Medium**
 *    (`models/mobilenetv4_conv_medium_quantized.onnx`, Apache-2.0, ImageNet-1K 1,000 classes,
 *    `256x256` input).
 *
 * Replaces `com.google.mediapipe:tasks-vision` (which transitively pulled in Google Firelog
 * telemetry via `com.google.android.datatransport` and `com.google.firebase`) with a 100%
 * offline, zero-telemetry FOSS pipeline sharing the same ONNX Runtime binary as [ToolboxOcrEngine].
 */
object ToolboxVisionEngine {

  const val OBJECT_DETECTOR_ASSET_PATH = "models/yolox_tiny.onnx"
  const val IMAGE_CLASSIFIER_ASSET_PATH = "models/mobilenetv4_conv_medium_quantized.onnx"
  const val IMAGENET_LABELS_ASSET_PATH = "models/imagenet_labels.txt"

  const val YOLOX_INPUT_SIZE = 416
  private const val YOLOX_PAD_VALUE = 114
  private const val YOLOX_DEFAULT_NMS_IOU = 0.45f
  private val YOLOX_STRIDES = intArrayOf(8, 16, 32)

  const val MOBILENET_RESIZE_SHORTEST_EDGE = 269
  const val MOBILENET_INPUT_SIZE = 256
  private val IMAGENET_MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
  private val IMAGENET_STD = floatArrayOf(0.229f, 0.224f, 0.225f)

  /**
   * Standard 80-class MS COCO label ordering used by Megvii YOLOX models.
   */
  val COCO_LABELS: List<String> = listOf(
    "person", "bicycle", "car", "motorcycle", "airplane", "bus", "train", "truck", "boat",
    "traffic light", "fire hydrant", "stop sign", "parking meter", "bench", "bird", "cat", "dog",
    "horse", "sheep", "cow", "elephant", "bear", "zebra", "giraffe", "backpack", "umbrella",
    "handbag", "tie", "suitcase", "frisbee", "skis", "snowboard", "sports ball", "kite",
    "baseball bat", "baseball glove", "skateboard", "surfboard", "tennis racket", "bottle",
    "wine glass", "cup", "fork", "knife", "spoon", "bowl", "banana", "apple", "sandwich",
    "orange", "broccoli", "carrot", "hot dog", "pizza", "donut", "cake", "chair", "couch",
    "potted plant", "bed", "dining table", "toilet", "tv", "laptop", "mouse", "remote",
    "keyboard", "cell phone", "microwave", "oven", "toaster", "sink", "refrigerator", "book",
    "clock", "vase", "scissors", "teddy bear", "hair drier", "toothbrush",
  )

  private val detectorLock = Any()
  private val classifierLock = Any()

  @Volatile
  private var appContext: Context? = null

  @Volatile
  private var ortEnv: OrtEnvironment? = null

  @Volatile
  private var detectorSession: OrtSession? = null

  @Volatile
  private var detectorInputName: String = "images"

  @Volatile
  private var classifierSession: OrtSession? = null

  @Volatile
  private var classifierInputName: String = "pixel_values"

  @Volatile
  private var cachedImageNetLabels: List<String> = emptyList()

  /**
   * Stores an application [Context] so ONNX vision models can be extracted and loaded lazily.
   */
  fun initialize(context: Context) {
    appContext = context.applicationContext ?: context
  }

  private fun resolveContext(context: Context?): Context? {
    val resolved = context?.applicationContext ?: context ?: appContext
    if (resolved != null && appContext == null) {
      appContext = resolved
    }
    return resolved
  }

  /**
   * Releases cached ONNX Runtime vision sessions. Subsequent calls re-initialize lazily.
   */
  fun close() {
    synchronized(detectorLock) {
      runCatching { detectorSession?.close() }
      detectorSession = null
    }
    synchronized(classifierLock) {
      runCatching { classifierSession?.close() }
      classifierSession = null
    }
  }

  /**
   * Runs YOLOX-Tiny object detection on [bitmap] and returns up to [maxResults] pixel-space
   * bounding boxes whose confidence meets [scoreThreshold].
   */
  fun detectObjects(
    bitmap: Bitmap,
    context: Context? = null,
    maxResults: Int = 8,
    scoreThreshold: Float = 0.32f,
    nmsIouThreshold: Float = YOLOX_DEFAULT_NMS_IOU,
  ): List<OnnxVisionDetection> {
    if (bitmap.isRecycled || bitmap.width <= 16 || bitmap.height <= 16) return emptyList()
    val ctx = resolveContext(context) ?: return emptyList()
    val session = ensureDetectorLoaded(ctx) ?: return emptyList()
    val env = ortEnv ?: return emptyList()

    val origW = bitmap.width
    val origH = bitmap.height
    val ratio = min(
      YOLOX_INPUT_SIZE.toFloat() / origW.toFloat(),
      YOLOX_INPUT_SIZE.toFloat() / origH.toFloat(),
    )
    val resizedW = (origW * ratio).roundToInt().coerceIn(1, YOLOX_INPUT_SIZE)
    val resizedH = (origH * ratio).roundToInt().coerceIn(1, YOLOX_INPUT_SIZE)

    val paddedBitmap = Bitmap.createBitmap(YOLOX_INPUT_SIZE, YOLOX_INPUT_SIZE, Bitmap.Config.ARGB_8888)
    try {
      val canvas = Canvas(paddedBitmap)
      canvas.drawColor(Color.rgb(YOLOX_PAD_VALUE, YOLOX_PAD_VALUE, YOLOX_PAD_VALUE))
      val paint = Paint(Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(
        bitmap,
        Rect(0, 0, origW, origH),
        Rect(0, 0, resizedW, resizedH),
        paint,
      )

      val hw = YOLOX_INPUT_SIZE * YOLOX_INPUT_SIZE
      val pixels = IntArray(hw)
      paddedBitmap.getPixels(pixels, 0, YOLOX_INPUT_SIZE, 0, 0, YOLOX_INPUT_SIZE, YOLOX_INPUT_SIZE)

      // Official Megvii YOLOX ONNX expects BGR float32 in [0..255] with NCHW layout [1, 3, 416, 416]
      val inputData = FloatArray(3 * hw)
      for (i in 0 until hw) {
        val px = pixels[i]
        inputData[i] = (px and 0xFF).toFloat() // B
        inputData[hw + i] = ((px shr 8) and 0xFF).toFloat() // G
        inputData[2 * hw + i] = ((px shr 16) and 0xFF).toFloat() // R
      }

      val tensorShape = longArrayOf(1L, 3L, YOLOX_INPUT_SIZE.toLong(), YOLOX_INPUT_SIZE.toLong())
      return synchronized(detectorLock) {
        OnnxTensor.createTensor(env, FloatBuffer.wrap(inputData), tensorShape).use { inputTensor ->
          session.run(mapOf(detectorInputName to inputTensor)).use { results ->
            val outTensor = results[0] as? OnnxTensor ?: return@synchronized emptyList()
            val outShape = outTensor.info.shape
            if (outShape.size != 3 || outShape[0] != 1L) return@synchronized emptyList()
            val numAnchors = outShape[1].toInt()
            val numCols = outShape[2].toInt()
            val floatBuf = outTensor.floatBuffer
            val flatOutput = FloatArray(floatBuf.remaining())
            floatBuf.get(flatOutput)
            decodeYoloxOutput(
              flatOutput = flatOutput,
              numAnchors = numAnchors,
              numCols = numCols,
              inputSize = YOLOX_INPUT_SIZE,
              scaleRatio = ratio,
              origWidth = origW,
              origHeight = origH,
              scoreThreshold = scoreThreshold,
              nmsIouThreshold = nmsIouThreshold,
              maxResults = maxResults,
            )
          }
        }
      }
    } catch (_: Throwable) {
      return emptyList()
    } finally {
      if (!paddedBitmap.isRecycled) paddedBitmap.recycle()
    }
  }

  /**
   * Runs MobileNetV4-Conv-Medium ImageNet-1K classification on [bitmap] and returns up to
   * [maxResults] top predictions whose softmax probability meets [scoreThreshold].
   */
  fun classifyImage(
    bitmap: Bitmap,
    context: Context? = null,
    maxResults: Int = 8,
    scoreThreshold: Float = 0.22f,
  ): List<OnnxVisionClassification> {
    if (bitmap.isRecycled || bitmap.width <= 16 || bitmap.height <= 16) return emptyList()
    val ctx = resolveContext(context) ?: return emptyList()
    val session = ensureClassifierLoaded(ctx) ?: return emptyList()
    val labels = ensureImageNetLabelsLoaded(ctx)
    if (labels.isEmpty()) return emptyList()
    val env = ortEnv ?: return emptyList()

    val origW = bitmap.width
    val origH = bitmap.height
    val scale = MOBILENET_RESIZE_SHORTEST_EDGE.toFloat() / min(origW, origH).toFloat()
    val scaledW = (origW * scale).roundToInt().coerceAtLeast(MOBILENET_INPUT_SIZE)
    val scaledH = (origH * scale).roundToInt().coerceAtLeast(MOBILENET_INPUT_SIZE)

    val croppedBitmap = Bitmap.createBitmap(MOBILENET_INPUT_SIZE, MOBILENET_INPUT_SIZE, Bitmap.Config.ARGB_8888)
    try {
      // Resize shortest edge to 269 and center-crop 256x256 in a single filtered draw call
      val offsetX = (scaledW - MOBILENET_INPUT_SIZE) / 2f
      val offsetY = (scaledH - MOBILENET_INPUT_SIZE) / 2f
      val srcLeft = (offsetX / scale).coerceIn(0f, origW.toFloat()).roundToInt()
      val srcTop = (offsetY / scale).coerceIn(0f, origH.toFloat()).roundToInt()
      val srcRight = ((offsetX + MOBILENET_INPUT_SIZE) / scale).coerceIn(srcLeft + 1f, origW.toFloat()).roundToInt()
      val srcBottom = ((offsetY + MOBILENET_INPUT_SIZE) / scale).coerceIn(srcTop + 1f, origH.toFloat()).roundToInt()

      val canvas = Canvas(croppedBitmap)
      val paint = Paint(Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(
        bitmap,
        Rect(srcLeft, srcTop, srcRight, srcBottom),
        Rect(0, 0, MOBILENET_INPUT_SIZE, MOBILENET_INPUT_SIZE),
        paint,
      )

      val hw = MOBILENET_INPUT_SIZE * MOBILENET_INPUT_SIZE
      val pixels = IntArray(hw)
      croppedBitmap.getPixels(pixels, 0, MOBILENET_INPUT_SIZE, 0, 0, MOBILENET_INPUT_SIZE, MOBILENET_INPUT_SIZE)

      // RGB float32 NCHW [1, 3, 256, 256] normalized with ImageNet mean/std
      val inputData = FloatArray(3 * hw)
      val inv255 = 1f / 255f
      val meanR = IMAGENET_MEAN[0]
      val meanG = IMAGENET_MEAN[1]
      val meanB = IMAGENET_MEAN[2]
      val invStdR = 1f / IMAGENET_STD[0]
      val invStdG = 1f / IMAGENET_STD[1]
      val invStdB = 1f / IMAGENET_STD[2]
      for (i in 0 until hw) {
        val px = pixels[i]
        val r = ((px shr 16) and 0xFF) * inv255
        val g = ((px shr 8) and 0xFF) * inv255
        val b = (px and 0xFF) * inv255
        inputData[i] = (r - meanR) * invStdR
        inputData[hw + i] = (g - meanG) * invStdG
        inputData[2 * hw + i] = (b - meanB) * invStdB
      }

      val tensorShape = longArrayOf(1L, 3L, MOBILENET_INPUT_SIZE.toLong(), MOBILENET_INPUT_SIZE.toLong())
      return synchronized(classifierLock) {
        OnnxTensor.createTensor(env, FloatBuffer.wrap(inputData), tensorShape).use { inputTensor ->
          session.run(mapOf(classifierInputName to inputTensor)).use { results ->
            val outTensor = results[0] as? OnnxTensor ?: return@synchronized emptyList()
            val floatBuf = outTensor.floatBuffer
            val logits = FloatArray(floatBuf.remaining())
            floatBuf.get(logits)
            decodeTopClassifications(
              logits = logits,
              labels = labels,
              scoreThreshold = scoreThreshold,
              maxResults = maxResults,
            )
          }
        }
      }
    } catch (_: Throwable) {
      return emptyList()
    } finally {
      if (!croppedBitmap.isRecycled) croppedBitmap.recycle()
    }
  }

  private fun ensureDetectorLoaded(context: Context): OrtSession? {
    detectorSession?.let { return it }
    return synchronized(detectorLock) {
      detectorSession ?: try {
        val env = ortEnv ?: OrtEnvironment.getEnvironment().also { ortEnv = it }
        val modelFile = extractAssetModelIfNeeded(context, OBJECT_DETECTOR_ASSET_PATH, "yolox_tiny.onnx")
        val cpuThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val opts = OrtSession.SessionOptions().apply {
          setIntraOpNumThreads(cpuThreads)
          setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        val session = env.createSession(modelFile.absolutePath, opts)
        opts.close()
        detectorInputName = session.inputNames.firstOrNull() ?: "images"
        detectorSession = session
        session
      } catch (_: Throwable) {
        null
      }
    }
  }

  private fun ensureClassifierLoaded(context: Context): OrtSession? {
    classifierSession?.let { return it }
    return synchronized(classifierLock) {
      classifierSession ?: try {
        val env = ortEnv ?: OrtEnvironment.getEnvironment().also { ortEnv = it }
        val modelFile = extractAssetModelIfNeeded(
          context,
          IMAGE_CLASSIFIER_ASSET_PATH,
          "mobilenetv4_conv_medium_quantized.onnx",
        )
        val cpuThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val opts = OrtSession.SessionOptions().apply {
          setIntraOpNumThreads(cpuThreads)
          setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        val session = env.createSession(modelFile.absolutePath, opts)
        opts.close()
        classifierInputName = session.inputNames.firstOrNull() ?: "pixel_values"
        classifierSession = session
        session
      } catch (_: Throwable) {
        null
      }
    }
  }

  private fun ensureImageNetLabelsLoaded(context: Context): List<String> {
    if (cachedImageNetLabels.isNotEmpty()) return cachedImageNetLabels
    return synchronized(classifierLock) {
      if (cachedImageNetLabels.isNotEmpty()) return@synchronized cachedImageNetLabels
      try {
        context.assets.open(IMAGENET_LABELS_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { reader ->
          reader.readLines().map { it.trim() }.filter { it.isNotEmpty() }
        }.also { cachedImageNetLabels = it }
      } catch (_: Throwable) {
        emptyList()
      }
    }
  }

  private fun extractAssetModelIfNeeded(context: Context, assetPath: String, fileName: String): File {
    val dir = File(context.cacheDir, "onnx_vision")
    if (!dir.exists()) dir.mkdirs()
    val outFile = File(dir, fileName)
    val expectedSize = try {
      context.assets.openFd(assetPath).use { it.length }
    } catch (_: Throwable) {
      -1L
    }
    if (outFile.exists() && outFile.length() > 0L && (expectedSize <= 0L || outFile.length() == expectedSize)) {
      return outFile
    }
    val tmpFile = File(dir, "$fileName.tmp")
    context.assets.open(assetPath).use { input ->
      tmpFile.outputStream().buffered().use { output ->
        input.copyTo(output)
      }
    }
    if (outFile.exists()) outFile.delete()
    if (!tmpFile.renameTo(outFile)) {
      tmpFile.copyTo(outFile, overwrite = true)
      tmpFile.delete()
    }
    return outFile
  }

  /**
   * Decodes raw Megvii YOLOX output tensor `[1, numAnchors, 5 + numClasses]` across feature
   * strides `[8, 16, 32]`, converts letterbox coordinates back to `[origWidth] x [origHeight]`
   * pixel space, and applies class-aware NMS.
   */
  internal fun decodeYoloxOutput(
    flatOutput: FloatArray,
    numAnchors: Int,
    numCols: Int,
    inputSize: Int,
    scaleRatio: Float,
    origWidth: Int,
    origHeight: Int,
    scoreThreshold: Float,
    nmsIouThreshold: Float = YOLOX_DEFAULT_NMS_IOU,
    maxResults: Int = 8,
    labels: List<String> = COCO_LABELS,
  ): List<OnnxVisionDetection> {
    if (numAnchors <= 0 || numCols <= 5 || scaleRatio <= 0f || origWidth <= 0 || origHeight <= 0) {
      return emptyList()
    }
    if (flatOutput.size < numAnchors * numCols) return emptyList()
    val numClasses = min(numCols - 5, labels.size)
    if (numClasses <= 0) return emptyList()

    val candidates = mutableListOf<OnnxVisionDetection>()
    var anchorIdx = 0
    val invScale = 1f / scaleRatio

    for (stride in YOLOX_STRIDES) {
      val gridW = inputSize / stride
      val gridH = inputSize / stride
      for (gy in 0 until gridH) {
        for (gx in 0 until gridW) {
          if (anchorIdx >= numAnchors) break
          val offset = anchorIdx * numCols
          anchorIdx++

          val objConf = flatOutput[offset + 4]
          if (!objConf.isFinite() || objConf < scoreThreshold) continue

          var bestClassIdx = -1
          var bestClassProb = 0f
          for (c in 0 until numClasses) {
            val prob = flatOutput[offset + 5 + c]
            if (prob > bestClassProb) {
              bestClassProb = prob
              bestClassIdx = c
            }
          }
          val combinedScore = objConf * bestClassProb
          if (bestClassIdx < 0 || !combinedScore.isFinite() || combinedScore < scoreThreshold) continue

          val tx = flatOutput[offset]
          val ty = flatOutput[offset + 1]
          val tw = flatOutput[offset + 2].coerceIn(-10f, 10f)
          val th = flatOutput[offset + 3].coerceIn(-10f, 10f)

          val cx = (tx + gx) * stride * invScale
          val cy = (ty + gy) * stride * invScale
          val bw = exp(tw) * stride * invScale
          val bh = exp(th) * stride * invScale

          val left = (cx - bw * 0.5f).coerceIn(0f, origWidth.toFloat())
          val top = (cy - bh * 0.5f).coerceIn(0f, origHeight.toFloat())
          val right = (cx + bw * 0.5f).coerceIn(0f, origWidth.toFloat())
          val bottom = (cy + bh * 0.5f).coerceIn(0f, origHeight.toFloat())

          if (right - left >= 2f && bottom - top >= 2f) {
            candidates.add(
              OnnxVisionDetection(
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                label = labels[bestClassIdx],
                score = combinedScore.coerceIn(0f, 1f),
                classIndex = bestClassIdx,
              ),
            )
          }
        }
      }
    }

    return applyClassAwareNms(
      candidates = candidates,
      iouThreshold = nmsIouThreshold,
      maxResults = maxResults,
    )
  }

  internal fun applyClassAwareNms(
    candidates: List<OnnxVisionDetection>,
    iouThreshold: Float = YOLOX_DEFAULT_NMS_IOU,
    maxResults: Int = 8,
  ): List<OnnxVisionDetection> {
    if (candidates.isEmpty() || maxResults <= 0) return emptyList()
    val sorted = candidates.sortedByDescending { it.score }
    val kept = mutableListOf<OnnxVisionDetection>()
    for (cand in sorted) {
      var suppressed = false
      for (existing in kept) {
        if (existing.classIndex == cand.classIndex && computeBoxIoU(existing, cand) >= iouThreshold) {
          suppressed = true
          break
        }
      }
      if (!suppressed) {
        kept.add(cand)
        if (kept.size >= maxResults) break
      }
    }
    return kept
  }

  internal fun computeBoxIoU(a: OnnxVisionDetection, b: OnnxVisionDetection): Float {
    val interLeft = max(a.left, b.left)
    val interTop = max(a.top, b.top)
    val interRight = min(a.right, b.right)
    val interBottom = min(a.bottom, b.bottom)
    val interW = (interRight - interLeft).coerceAtLeast(0f)
    val interH = (interBottom - interTop).coerceAtLeast(0f)
    val interArea = interW * interH
    if (interArea <= 0f) return 0f
    val areaA = (a.right - a.left).coerceAtLeast(0f) * (a.bottom - a.top).coerceAtLeast(0f)
    val areaB = (b.right - b.left).coerceAtLeast(0f) * (b.bottom - b.top).coerceAtLeast(0f)
    val unionArea = areaA + areaB - interArea
    return if (unionArea > 0f) interArea / unionArea else 0f
  }

  /**
   * Applies numerically stable softmax over [logits] and returns up to [maxResults] classifications
   * whose probability meets [scoreThreshold], ordered by descending probability.
   */
  internal fun decodeTopClassifications(
    logits: FloatArray,
    labels: List<String>,
    scoreThreshold: Float,
    maxResults: Int = 8,
  ): List<OnnxVisionClassification> {
    val count = min(logits.size, labels.size)
    if (count <= 0 || maxResults <= 0) return emptyList()

    var maxLogit = Float.NEGATIVE_INFINITY
    for (i in 0 until count) {
      val v = logits[i]
      if (v.isFinite() && v > maxLogit) maxLogit = v
    }
    if (!maxLogit.isFinite()) return emptyList()

    val exps = DoubleArray(count)
    var sumExp = 0.0
    for (i in 0 until count) {
      val v = logits[i]
      if (v.isFinite()) {
        val e = kotlin.math.exp((v - maxLogit).toDouble())
        exps[i] = e
        sumExp += e
      }
    }
    if (sumExp <= 0.0) return emptyList()

    val results = mutableListOf<OnnxVisionClassification>()
    for (i in 0 until count) {
      val prob = (exps[i] / sumExp).toFloat()
      if (prob >= scoreThreshold) {
        results.add(
          OnnxVisionClassification(
            label = labels[i],
            score = prob.coerceIn(0f, 1f),
            classIndex = i,
          ),
        )
      }
    }
    return results.sortedByDescending { it.score }.take(maxResults)
  }
}
