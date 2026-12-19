package dev.knoir.toolbox.ui.tools

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import java.io.File
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure-Kotlin 2D point used by [ToolboxOcrEngine]'s geometry helpers so JVM unit tests can run
 * without Android framework mocks.
 */
internal data class OcrPoint(
  val x: Float,
  val y: Float,
)

/**
 * Pure-Kotlin integer rectangle used internally before converting to [android.graphics.Rect].
 */
internal data class OcrRect(
  val left: Int,
  val top: Int,
  val right: Int,
  val bottom: Int,
) {
  val width: Int get() = (right - left).coerceAtLeast(0)
  val height: Int get() = (bottom - top).coerceAtLeast(0)
  fun toAndroidRect(): Rect = Rect(left, top, right, bottom)
}

/**
 * Represents a single recognized word and its pixel-space bounding box within a line.
 */
data class OcrWord(
  val text: String,
  val boundingBox: Rect,
  val confidence: Float,
)

/**
 * Represents a single recognized line of text with its pixel-space bounding box, oriented 4-point
 * quad, dominant tilt angle in degrees, average confidence (`0f..1f`), and word-level boxes.
 */
data class OcrLine(
  val text: String,
  val boundingBox: Rect,
  val cornerPoints: List<PointF>,
  val angleDegrees: Float,
  val confidence: Float,
  val words: List<OcrWord>,
)

/**
 * Represents a grouped paragraph/block of recognized text lines.
 */
data class OcrBlock(
  val text: String,
  val lines: List<OcrLine>,
  val boundingBox: Rect,
  val cornerPoints: List<PointF>,
)

/**
 * Top-level result returned by [ToolboxOcrEngine.recognize].
 */
data class OcrResult(
  val text: String,
  val blocks: List<OcrBlock>,
)

internal data class DetectedTextQuad(
  val corners: List<OcrPoint>, // TL, TR, BR, BL in source bitmap pixel coordinates
  val score: Float,
)

internal data class DecodedWordSpan(
  val text: String,
  val confidence: Float,
  val startStep: Int,
  val endStep: Int, // inclusive
)

internal data class DecodedCtcLine(
  val text: String,
  val confidence: Float,
  val totalSteps: Int,
  val words: List<DecodedWordSpan>,
)

internal data class GroupingLineInput(
  val index: Int,
  val text: String,
  val bounds: OcrRect,
  val corners: List<OcrPoint>,
)

/**
 * On-device FOSS OCR engine powered by **ONNX Runtime Android** (MIT) and **PaddleOCR PP-OCRv5**
 * (Apache-2.0) mobile English/Latin models.
 *
 * Replaces proprietary Google ML Kit Text Recognition across Camera (Document Scanner), Gallery
 * (smart tag indexing), Document Viewer (clickable PDF link extraction), and File Converter
 * (Image/PDF OCR) with zero Play Services dependencies.
 */
object ToolboxOcrEngine {
  const val DET_MODEL_ASSET_PATH = "ocr/ppocrv5_det_mobile.onnx"
  const val REC_MODEL_ASSET_PATH = "ocr/ppocrv5_rec_latin_mobile.onnx"

  private const val DET_MAX_SIDE_FAST = 640
  private const val DET_MAX_SIDE_FULL = 960
  private const val DET_BIN_THRESH = 0.30f
  private const val DET_BOX_THRESH = 0.55f
  private const val DET_UNCLIP_RATIO = 1.60f
  private const val DET_MIN_BOX_SIZE_PX = 4f
  private const val REC_IMG_HEIGHT = 48
  private const val REC_MAX_IMG_WIDTH = 1600
  private const val REC_MIN_CONFIDENCE = 0.35f
  private const val MAX_DETECTIONS_PER_IMAGE = 256

  // ImageNet normalization constants used by PaddleOCR DBNet (BGR channel order)
  private val DET_MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
  private val DET_STD = floatArrayOf(0.229f, 0.224f, 0.225f)

  @Volatile
  private var appContext: Context? = null

  private val sessionLock = Any()

  @Volatile
  private var ortEnv: OrtEnvironment? = null

  @Volatile
  private var detSession: OrtSession? = null

  @Volatile
  private var recSession: OrtSession? = null

  @Volatile
  private var detInputName: String = "x"

  @Volatile
  private var recInputName: String = "x"

  @Volatile
  private var vocabulary: List<String> = emptyList()

  /**
   * Stores the application [Context] so ONNX OCR models can be extracted from `assets/ocr/`
   * lazily on first inference from any tool.
   */
  fun initialize(context: Context) {
    appContext = context.applicationContext ?: context
  }

  /**
   * Releases cached ONNX Runtime sessions. Safe to call on app teardown or low-memory pressure;
   * subsequent [recognize] calls will re-initialize lazily.
   */
  fun close() {
    synchronized(sessionLock) {
      runCatching { detSession?.close() }
      runCatching { recSession?.close() }
      detSession = null
      recSession = null
      vocabulary = emptyList()
    }
  }

  /**
   * Runs full two-stage PaddleOCR (DBNet detection + SVTR/CRNN English/Latin CTC recognition)
   * on [bitmap].
   *
   * @param bitmap Source bitmap to inspect.
   * @param rotationDegrees Optional clockwise rotation (`0`, `90`, `180`, `270`) applied before OCR.
   * @param fastMode When `true`, uses a smaller detection input cap (`640px`) suited for live
   *   camera previews; when `false`, uses `960px` for crisp documents, receipts, and PDF pages.
   */
  suspend fun recognize(
    bitmap: Bitmap,
    rotationDegrees: Int = 0,
    fastMode: Boolean = false,
  ): OcrResult? = withContext(Dispatchers.Default) {
    if (bitmap.isRecycled || bitmap.width <= 16 || bitmap.height <= 16) return@withContext null
    val context = appContext ?: return@withContext null

    val sessionsReady = ensureSessionsLoaded(context)
    if (!sessionsReady) return@withContext null

    val normRot = ((rotationDegrees % 360) + 360) % 360
    val workingBitmap = if (normRot != 0) {
      rotateBitmapClockwise(bitmap, normRot) ?: return@withContext null
    } else {
      bitmap
    }

    try {
      recognizeUprightBitmap(workingBitmap, fastMode = fastMode)
    } catch (_: Throwable) {
      null
    } finally {
      if (workingBitmap !== bitmap && !workingBitmap.isRecycled) {
        workingBitmap.recycle()
      }
    }
  }

  private fun ensureSessionsLoaded(context: Context): Boolean {
    if (detSession != null && recSession != null && vocabulary.isNotEmpty()) return true
    synchronized(sessionLock) {
      if (detSession != null && recSession != null && vocabulary.isNotEmpty()) return true
      return try {
        val env = ortEnv ?: OrtEnvironment.getEnvironment().also { ortEnv = it }
        val detFile = extractAssetModelIfNeeded(context, DET_MODEL_ASSET_PATH, "ppocrv5_det_mobile.onnx")
        val recFile = extractAssetModelIfNeeded(context, REC_MODEL_ASSET_PATH, "ppocrv5_rec_latin_mobile.onnx")

        val cpuThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val detOpts = OrtSession.SessionOptions().apply {
          setIntraOpNumThreads(cpuThreads)
          setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
        val recOpts = OrtSession.SessionOptions().apply {
          setIntraOpNumThreads(cpuThreads)
          setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }

        val loadedDet = env.createSession(detFile.absolutePath, detOpts)
        val loadedRec = env.createSession(recFile.absolutePath, recOpts)
        detOpts.close()
        recOpts.close()

        val rawDict = loadedRec.metadata.customMetadata["character"].orEmpty()
        val parsedVocab = buildCtcVocabulary(rawDict)
        if (parsedVocab.size <= 2) {
          loadedDet.close()
          loadedRec.close()
          return false
        }

        detInputName = loadedDet.inputNames.firstOrNull() ?: "x"
        recInputName = loadedRec.inputNames.firstOrNull() ?: "x"
        vocabulary = parsedVocab
        detSession = loadedDet
        recSession = loadedRec
        true
      } catch (_: Throwable) {
        false
      }
    }
  }

  private fun extractAssetModelIfNeeded(
    context: Context,
    assetPath: String,
    targetFileName: String,
  ): File {
    val dir = File(context.filesDir, "ocr")
    if (!dir.exists()) dir.mkdirs()
    val targetFile = File(dir, targetFileName)

    val expectedSize = runCatching {
      context.assets.openFd(assetPath).use { it.length }
    }.getOrElse { -1L }

    if (targetFile.exists() && targetFile.length() > 0L) {
      if (expectedSize <= 0L || targetFile.length() == expectedSize) {
        return targetFile
      }
    }

    val tmpFile = File(dir, "$targetFileName.tmp")
    context.assets.open(assetPath).use { input ->
      tmpFile.outputStream().buffered().use { output ->
        input.copyTo(output)
      }
    }
    if (targetFile.exists()) targetFile.delete()
    if (!tmpFile.renameTo(targetFile)) {
      tmpFile.copyTo(targetFile, overwrite = true)
      tmpFile.delete()
    }
    return targetFile
  }

  private fun recognizeUprightBitmap(
    bitmap: Bitmap,
    fastMode: Boolean,
  ): OcrResult? {
    val env = ortEnv ?: return null
    val det = detSession ?: return null
    val rec = recSession ?: return null
    val vocab = vocabulary
    if (vocab.size <= 2) return null

    // Stage 1: DBNet text detection
    val detectedQuads = runDetection(
      env = env,
      session = det,
      bitmap = bitmap,
      maxSideLen = if (fastMode) DET_MAX_SIDE_FAST else DET_MAX_SIDE_FULL,
    )
    if (detectedQuads.isEmpty()) return null

    // Stage 2: Perspective-unwarp each detected line and run CTC recognition
    val recognizedLines = mutableListOf<OcrLine>()
    for (quad in detectedQuads.take(MAX_DETECTIONS_PER_IMAGE)) {
      val cropped = warpQuadToHorizontalStrip(bitmap, quad.corners) ?: continue
      val decoded = try {
        runRecognition(env = env, session = rec, strip = cropped, vocab = vocab)
      } finally {
        if (!cropped.isRecycled) cropped.recycle()
      } ?: continue

      val trimmedText = decoded.text.trim()
      if (trimmedText.isEmpty() || decoded.confidence < REC_MIN_CONFIDENCE) continue

      val lineBounds = computeQuadBoundingRect(quad.corners, bitmap.width, bitmap.height)
      val angleDeg = computeQuadTiltAngleDegrees(quad.corners)
      val words = projectWordBoundingBoxes(
        lineBounds = lineBounds,
        decoded = decoded,
      )
      recognizedLines.add(
        OcrLine(
          text = trimmedText,
          boundingBox = lineBounds.toAndroidRect(),
          cornerPoints = quad.corners.map { PointF(it.x, it.y) },
          angleDegrees = angleDeg,
          confidence = decoded.confidence,
          words = words,
        ),
      )
    }

    if (recognizedLines.isEmpty()) return null

    // Stage 3: Group lines into logical blocks/paragraphs
    val groupingInputs = recognizedLines.mapIndexed { idx, line ->
      GroupingLineInput(
        index = idx,
        text = line.text,
        bounds = OcrRect(
          left = line.boundingBox.left,
          top = line.boundingBox.top,
          right = line.boundingBox.right,
          bottom = line.boundingBox.bottom,
        ),
        corners = line.cornerPoints.map { OcrPoint(it.x, it.y) },
      )
    }
    val blockIndices = groupLinesIntoBlocks(groupingInputs)

    val blocks = blockIndices.map { indices ->
      val linesInBlock = indices.map { recognizedLines[it] }
      val union = Rect(linesInBlock.first().boundingBox)
      for (i in 1 until linesInBlock.size) {
        union.union(linesInBlock[i].boundingBox)
      }
      val blockText = linesInBlock.joinToString("\n") { it.text }
      val blockCorners = listOf(
        PointF(union.left.toFloat(), union.top.toFloat()),
        PointF(union.right.toFloat(), union.top.toFloat()),
        PointF(union.right.toFloat(), union.bottom.toFloat()),
        PointF(union.left.toFloat(), union.bottom.toFloat()),
      )
      OcrBlock(
        text = blockText,
        lines = linesInBlock,
        boundingBox = union,
        cornerPoints = blockCorners,
      )
    }

    val fullText = blocks.joinToString("\n\n") { it.text }.trim()
    if (fullText.isEmpty()) return null
    return OcrResult(text = fullText, blocks = blocks)
  }

  private fun runDetection(
    env: OrtEnvironment,
    session: OrtSession,
    bitmap: Bitmap,
    maxSideLen: Int,
  ): List<DetectedTextQuad> {
    val srcW = bitmap.width
    val srcH = bitmap.height
    val maxSide = max(srcW, srcH)
    val scale = if (maxSide > maxSideLen) maxSideLen.toFloat() / maxSide.toFloat() else 1f
    val resizedW = max(32, ((srcW * scale) / 32f).roundToInt() * 32)
    val resizedH = max(32, ((srcH * scale) / 32f).roundToInt() * 32)

    val scaledBmp = if (resizedW != srcW || resizedH != srcH) {
      Bitmap.createScaledBitmap(bitmap, resizedW, resizedH, true)
    } else {
      bitmap
    }

    val inputFloats = try {
      bitmapToDetTensorData(scaledBmp)
    } finally {
      if (scaledBmp !== bitmap && !scaledBmp.isRecycled) {
        scaledBmp.recycle()
      }
    }

    val shape = longArrayOf(1L, 3L, resizedH.toLong(), resizedW.toLong())
    val probMap = OnnxTensor.createTensor(env, FloatBuffer.wrap(inputFloats), shape).use { inputTensor ->
      session.run(mapOf(detInputName to inputTensor)).use { results ->
        val outputTensor = results[0] as? OnnxTensor ?: return emptyList()
        val buf = outputTensor.floatBuffer
        val out = FloatArray(buf.remaining())
        buf.get(out)
        out
      }
    }

    if (probMap.size < resizedW * resizedH) return emptyList()

    return extractDetectedBoxes(
      probMap = probMap,
      mapWidth = resizedW,
      mapHeight = resizedH,
      srcWidth = srcW,
      srcHeight = srcH,
      binThresh = DET_BIN_THRESH,
      boxThresh = DET_BOX_THRESH,
      unclipRatio = DET_UNCLIP_RATIO,
    )
  }

  private fun bitmapToDetTensorData(bitmap: Bitmap): FloatArray {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val planeSize = w * h
    val out = FloatArray(3 * planeSize)
    val mean0 = DET_MEAN[0]
    val mean1 = DET_MEAN[1]
    val mean2 = DET_MEAN[2]
    val invStd0 = 1f / DET_STD[0]
    val invStd1 = 1f / DET_STD[1]
    val invStd2 = 1f / DET_STD[2]
    val inv255 = 1f / 255f

    for (i in 0 until planeSize) {
      val px = pixels[i]
      val r = ((px ushr 16) and 0xFF) * inv255
      val g = ((px ushr 8) and 0xFF) * inv255
      val b = (px and 0xFF) * inv255
      // BGR order matching PaddleOCR / RapidOCR training
      out[i] = (b - mean0) * invStd0
      out[planeSize + i] = (g - mean1) * invStd1
      out[2 * planeSize + i] = (r - mean2) * invStd2
    }
    return out
  }

  private fun runRecognition(
    env: OrtEnvironment,
    session: OrtSession,
    strip: Bitmap,
    vocab: List<String>,
  ): DecodedCtcLine? {
    val w = strip.width
    val h = strip.height
    val pixels = IntArray(w * h)
    strip.getPixels(pixels, 0, w, 0, 0, w, h)
    val planeSize = w * h
    val inputFloats = FloatArray(3 * planeSize)
    val inv1275 = 1f / 127.5f

    for (i in 0 until planeSize) {
      val px = pixels[i]
      val r = ((px ushr 16) and 0xFF) * inv1275 - 1f
      val g = ((px ushr 8) and 0xFF) * inv1275 - 1f
      val b = (px and 0xFF) * inv1275 - 1f
      // BGR order matching PaddleOCR / RapidOCR training
      inputFloats[i] = b
      inputFloats[planeSize + i] = g
      inputFloats[2 * planeSize + i] = r
    }

    val shape = longArrayOf(1L, 3L, h.toLong(), w.toLong())
    return OnnxTensor.createTensor(env, FloatBuffer.wrap(inputFloats), shape).use { inputTensor ->
      session.run(mapOf(recInputName to inputTensor)).use { results ->
        val outputTensor = results[0] as? OnnxTensor ?: return null
        val outShape = outputTensor.info.shape
        if (outShape.size != 3) return null
        val timeSteps = outShape[1].toInt()
        val vocabSize = outShape[2].toInt()
        if (timeSteps <= 0 || vocabSize <= 0) return null
        val buf = outputTensor.floatBuffer
        val logits = FloatArray(buf.remaining())
        buf.get(logits)
        decodeCtcOutput(
          probs = logits,
          timeSteps = timeSteps,
          vocabSize = vocabSize,
          vocabulary = vocab,
        )
      }
    }
  }

  private fun warpQuadToHorizontalStrip(
    source: Bitmap,
    corners: List<OcrPoint>,
  ): Bitmap? {
    if (corners.size != 4) return null
    val tl = corners[0]
    val tr = corners[1]
    val br = corners[2]
    val bl = corners[3]

    val topEdge = hypot((tr.x - tl.x).toDouble(), (tr.y - tl.y).toDouble()).toFloat()
    val bottomEdge = hypot((br.x - bl.x).toDouble(), (br.y - bl.y).toDouble()).toFloat()
    val leftEdge = hypot((bl.x - tl.x).toDouble(), (bl.y - tl.y).toDouble()).toFloat()
    val rightEdge = hypot((br.x - tr.x).toDouble(), (br.y - tr.y).toDouble()).toFloat()

    val boxW = max(topEdge, bottomEdge)
    val boxH = max(leftEdge, rightEdge)
    if (boxW < 2f || boxH < 2f) return null

    val isVerticalText = boxH > boxW * 1.5f
    val dstH = REC_IMG_HEIGHT
    val aspect = if (isVerticalText) boxH / boxW else boxW / boxH
    val dstW = (dstH * aspect).roundToInt().coerceIn(16, REC_MAX_IMG_WIDTH)

    val srcPts = if (isVerticalText) {
      // Rotate 90° counterclockwise so vertical text reads left-to-right
      floatArrayOf(
        tr.x, tr.y,
        br.x, br.y,
        bl.x, bl.y,
        tl.x, tl.y,
      )
    } else {
      floatArrayOf(
        tl.x, tl.y,
        tr.x, tr.y,
        br.x, br.y,
        bl.x, bl.y,
      )
    }
    val dstPts = floatArrayOf(
      0f, 0f,
      dstW.toFloat(), 0f,
      dstW.toFloat(), dstH.toFloat(),
      0f, dstH.toFloat(),
    )

    val matrix = Matrix()
    if (!matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) return null

    return try {
      val out = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(out)
      val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
      canvas.drawBitmap(source, matrix, paint)
      out
    } catch (_: Throwable) {
      null
    }
  }

  private fun rotateBitmapClockwise(bitmap: Bitmap, degrees: Int): Bitmap? {
    return try {
      val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
      Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    } catch (_: Throwable) {
      null
    }
  }

  private fun projectWordBoundingBoxes(
    lineBounds: OcrRect,
    decoded: DecodedCtcLine,
  ): List<OcrWord> {
    if (decoded.words.isEmpty() || decoded.totalSteps <= 0 || lineBounds.width <= 0) {
      return emptyList()
    }
    val totalStepsF = decoded.totalSteps.toFloat()
    val lineW = lineBounds.width.toFloat()
    return decoded.words.map { span ->
      val fracStart = (span.startStep / totalStepsF).coerceIn(0f, 1f)
      val fracEnd = ((span.endStep + 1) / totalStepsF).coerceIn(fracStart, 1f)
      val left = (lineBounds.left + fracStart * lineW).roundToInt().coerceIn(lineBounds.left, lineBounds.right)
      val right = (lineBounds.left + fracEnd * lineW).roundToInt().coerceIn(max(left + 1, lineBounds.left), lineBounds.right)
      OcrWord(
        text = span.text,
        boundingBox = Rect(left, lineBounds.top, right, lineBounds.bottom),
        confidence = span.confidence,
      )
    }
  }

  // =========================================================================
  // Pure-Kotlin Geometry, DBNet Post-Processing, CTC Decoding & Block Grouping
  // (internal for direct JVM unit testing)
  // =========================================================================

  /**
   * Builds the RapidOCR / PaddleOCR CTC vocabulary table from the ONNX `character` metadata string:
   * index `0` = `"blank"`, indices `1..N` = characters, index `N+1` = `" "` (space).
   */
  internal fun buildCtcVocabulary(rawMetadataCharacter: String): List<String> {
    if (rawMetadataCharacter.isEmpty()) return emptyList()
    val chars = rawMetadataCharacter
      .split('\n')
      .map { it.trimEnd('\r') }
      .filter { it.isNotEmpty() }
    val result = ArrayList<String>(chars.size + 2)
    result.add("") // index 0 = CTC blank
    result.addAll(chars)
    result.add(" ") // trailing space token (use_space_char = true in PaddleOCR)
    return result
  }

  /**
   * Decodes a `[1, timeSteps, vocabSize]` CTC probability tensor using greedy decoding (collapsing
   * consecutive duplicate indices and ignoring index `0` blanks), also recording per-word timestep
   * spans for sub-line bounding box projection.
   */
  internal fun decodeCtcOutput(
    probs: FloatArray,
    timeSteps: Int,
    vocabSize: Int,
    vocabulary: List<String>,
  ): DecodedCtcLine? {
    if (timeSteps <= 0 || vocabSize <= 0 || probs.size < timeSteps * vocabSize || vocabulary.isEmpty()) {
      return null
    }

    val sb = StringBuilder()
    var confSum = 0f
    var confCount = 0
    var prevIdx = -1

    val words = mutableListOf<DecodedWordSpan>()
    val curWord = StringBuilder()
    var curWordConfSum = 0f
    var curWordConfCount = 0
    var curWordStartStep = -1
    var curWordEndStep = -1

    fun flushWord() {
      if (curWord.isNotEmpty() && curWordStartStep >= 0) {
        words.add(
          DecodedWordSpan(
            text = curWord.toString(),
            confidence = if (curWordConfCount > 0) curWordConfSum / curWordConfCount else 0f,
            startStep = curWordStartStep,
            endStep = curWordEndStep,
          ),
        )
        curWord.setLength(0)
        curWordConfSum = 0f
        curWordConfCount = 0
        curWordStartStep = -1
        curWordEndStep = -1
      }
    }

    for (t in 0 until timeSteps) {
      val rowOffset = t * vocabSize
      var bestIdx = 0
      var bestVal = probs[rowOffset]
      for (v in 1 until vocabSize) {
        val p = probs[rowOffset + v]
        if (p > bestVal) {
          bestVal = p
          bestIdx = v
        }
      }

      if (bestIdx != 0 && bestIdx != prevIdx && bestIdx < vocabulary.size) {
        val token = vocabulary[bestIdx]
        sb.append(token)
        confSum += bestVal
        confCount++

        if (token.isBlank()) {
          flushWord()
        } else {
          if (curWordStartStep < 0) curWordStartStep = t
          curWordEndStep = t
          curWord.append(token)
          curWordConfSum += bestVal
          curWordConfCount++
        }
      }
      prevIdx = bestIdx
    }
    flushWord()

    if (confCount == 0) return null
    val text = sb.toString()
    if (text.isBlank()) return null

    return DecodedCtcLine(
      text = text,
      confidence = (confSum / confCount).coerceIn(0f, 1f),
      totalSteps = timeSteps,
      words = words,
    )
  }

  /**
   * Pure-Kotlin DBNet probability map post-processor:
   * 1. Thresholds [probMap] at [binThresh] and finds 4-connected components.
   * 2. Filters components by minimum area and mean probability >= [boxThresh].
   * 3. Computes the minimum-area oriented bounding rectangle via convex hull + rotating calipers.
   * 4. Expands each rectangle by DBNet's unclip distance (`area * unclipRatio / perimeter`).
   * 5. Scales quads back to `(srcWidth, srcHeight)` and sorts in reading order.
   */
  internal fun extractDetectedBoxes(
    probMap: FloatArray,
    mapWidth: Int,
    mapHeight: Int,
    srcWidth: Int,
    srcHeight: Int,
    binThresh: Float = DET_BIN_THRESH,
    boxThresh: Float = DET_BOX_THRESH,
    unclipRatio: Float = DET_UNCLIP_RATIO,
  ): List<DetectedTextQuad> {
    val totalPixels = mapWidth * mapHeight
    if (mapWidth <= 0 || mapHeight <= 0 || probMap.size < totalPixels) return emptyList()

    val visited = BooleanArray(totalPixels)
    val queue = IntArray(totalPixels)
    val scaleX = srcWidth.toFloat() / mapWidth.toFloat()
    val scaleY = srcHeight.toFloat() / mapHeight.toFloat()

    val quads = mutableListOf<DetectedTextQuad>()

    for (y in 0 until mapHeight) {
      val rowOffset = y * mapWidth
      for (x in 0 until mapWidth) {
        val startIdx = rowOffset + x
        if (visited[startIdx] || probMap[startIdx] <= binThresh) continue

        // Iterative BFS for 4-connected component
        var head = 0
        var tail = 0
        queue[tail++] = startIdx
        visited[startIdx] = true

        var probSum = 0f
        var count = 0
        var minX = x
        var maxX = x
        var minY = y
        var maxY = y
        val boundaryPoints = ArrayList<OcrPoint>(64)

        while (head < tail) {
          val idx = queue[head++]
          val cx = idx % mapWidth
          val cy = idx / mapWidth
          probSum += probMap[idx]
          count++

          if (cx < minX) minX = cx
          if (cx > maxX) maxX = cx
          if (cy < minY) minY = cy
          if (cy > maxY) maxY = cy

          var isBoundary = false

          // Left
          if (cx > 0) {
            val n = idx - 1
            if (probMap[n] > binThresh) {
              if (!visited[n]) {
                visited[n] = true
                queue[tail++] = n
              }
            } else {
              isBoundary = true
            }
          } else {
            isBoundary = true
          }

          // Right
          if (cx + 1 < mapWidth) {
            val n = idx + 1
            if (probMap[n] > binThresh) {
              if (!visited[n]) {
                visited[n] = true
                queue[tail++] = n
              }
            } else {
              isBoundary = true
            }
          } else {
            isBoundary = true
          }

          // Up
          if (cy > 0) {
            val n = idx - mapWidth
            if (probMap[n] > binThresh) {
              if (!visited[n]) {
                visited[n] = true
                queue[tail++] = n
              }
            } else {
              isBoundary = true
            }
          } else {
            isBoundary = true
          }

          // Down
          if (cy + 1 < mapHeight) {
            val n = idx + mapWidth
            if (probMap[n] > binThresh) {
              if (!visited[n]) {
                visited[n] = true
                queue[tail++] = n
              }
            } else {
              isBoundary = true
            }
          } else {
            isBoundary = true
          }

          if (isBoundary) {
            boundaryPoints.add(OcrPoint(cx.toFloat(), cy.toFloat()))
          }
        }

        if (count < 8) continue
        val meanProb = probSum / count.toFloat()
        if (meanProb < boxThresh) continue

        val rawW = (maxX - minX + 1).toFloat()
        val rawH = (maxY - minY + 1).toFloat()
        if (min(rawW, rawH) < 2f) continue

        val oriented = computeOrientedBoundingQuad(boundaryPoints)
          ?: listOf(
            OcrPoint(minX.toFloat(), minY.toFloat()),
            OcrPoint(maxX.toFloat(), minY.toFloat()),
            OcrPoint(maxX.toFloat(), maxY.toFloat()),
            OcrPoint(minX.toFloat(), maxY.toFloat()),
          )

        val unclipped = unclipQuad(oriented, unclipRatio)
        val ordered = orderQuadClockwise(unclipped)

        val scaledCorners = ordered.map { pt ->
          OcrPoint(
            x = (pt.x * scaleX).coerceIn(0f, srcWidth.toFloat()),
            y = (pt.y * scaleY).coerceIn(0f, srcHeight.toFloat()),
          )
        }

        val edgeW = hypot(
          (scaledCorners[1].x - scaledCorners[0].x).toDouble(),
          (scaledCorners[1].y - scaledCorners[0].y).toDouble(),
        ).toFloat()
        val edgeH = hypot(
          (scaledCorners[3].x - scaledCorners[0].x).toDouble(),
          (scaledCorners[3].y - scaledCorners[0].y).toDouble(),
        ).toFloat()
        if (min(edgeW, edgeH) < DET_MIN_BOX_SIZE_PX) continue

        quads.add(DetectedTextQuad(corners = scaledCorners, score = meanProb))
      }
    }

    return sortQuadsInReadingOrder(quads)
  }

  /**
   * Computes the minimum-area oriented bounding rectangle of [points] using Andrew's monotone
   * chain convex hull + edge-aligned projection search.
   */
  internal fun computeOrientedBoundingQuad(points: List<OcrPoint>): List<OcrPoint>? {
    if (points.size < 3) return null
    val hull = computeConvexHull(points)
    if (hull.size < 3) return null

    var bestArea = Float.MAX_VALUE
    var bestQuad: List<OcrPoint>? = null

    val n = hull.size
    for (i in 0 until n) {
      val p1 = hull[i]
      val p2 = hull[(i + 1) % n]
      val dx = p2.x - p1.x
      val dy = p2.y - p1.y
      val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
      if (len < 1e-5f) continue

      val ux = dx / len
      val uy = dy / len
      val vx = -uy
      val vy = ux

      var minU = Float.MAX_VALUE
      var maxU = -Float.MAX_VALUE
      var minV = Float.MAX_VALUE
      var maxV = -Float.MAX_VALUE

      for (p in hull) {
        val u = p.x * ux + p.y * uy
        val v = p.x * vx + p.y * vy
        if (u < minU) minU = u
        if (u > maxU) maxU = u
        if (v < minV) minV = v
        if (v > maxV) maxV = v
      }

      val area = (maxU - minU) * (maxV - minV)
      if (area < bestArea) {
        bestArea = area
        bestQuad = listOf(
          OcrPoint(minU * ux + minV * vx, minU * uy + minV * vy),
          OcrPoint(maxU * ux + minV * vx, maxU * uy + minV * vy),
          OcrPoint(maxU * ux + maxV * vx, maxU * uy + maxV * vy),
          OcrPoint(minU * ux + maxV * vx, minU * uy + maxV * vy),
        )
      }
    }
    return bestQuad
  }

  private fun computeConvexHull(points: List<OcrPoint>): List<OcrPoint> {
    val sorted = points.sortedWith(compareBy<OcrPoint> { it.x }.thenBy { it.y })
    if (sorted.size <= 2) return sorted

    fun cross(o: OcrPoint, a: OcrPoint, b: OcrPoint): Float {
      return (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
    }

    val lower = ArrayList<OcrPoint>(sorted.size)
    for (p in sorted) {
      while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0f) {
        lower.removeAt(lower.size - 1)
      }
      lower.add(p)
    }

    val upper = ArrayList<OcrPoint>(sorted.size)
    for (i in sorted.indices.reversed()) {
      val p = sorted[i]
      while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0f) {
        upper.removeAt(upper.size - 1)
      }
      upper.add(p)
    }

    lower.removeAt(lower.size - 1)
    upper.removeAt(upper.size - 1)
    lower.addAll(upper)
    return lower
  }

  /**
   * Expands a 4-point oriented rectangle outward by DBNet's unclip distance
   * `d = (area * unclipRatio) / perimeter`.
   */
  internal fun unclipQuad(quad: List<OcrPoint>, unclipRatio: Float): List<OcrPoint> {
    if (quad.size != 4) return quad
    val p0 = quad[0]
    val p1 = quad[1]
    val p2 = quad[2]
    val p3 = quad[3]

    val w = hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble()).toFloat()
    val h = hypot((p3.x - p0.x).toDouble(), (p3.y - p0.y).toDouble()).toFloat()
    val perimeter = 2f * (w + h)
    if (perimeter < 1e-4f || w < 1e-4f || h < 1e-4f) return quad

    val distance = (w * h * unclipRatio) / perimeter

    val ux = (p1.x - p0.x) / w
    val uy = (p1.y - p0.y) / w
    val vx = (p3.x - p0.x) / h
    val vy = (p3.y - p0.y) / h

    return listOf(
      OcrPoint(p0.x - ux * distance - vx * distance, p0.y - uy * distance - vy * distance),
      OcrPoint(p1.x + ux * distance - vx * distance, p1.y + uy * distance - vy * distance),
      OcrPoint(p2.x + ux * distance + vx * distance, p2.y + uy * distance + vy * distance),
      OcrPoint(p3.x - ux * distance + vx * distance, p3.y - uy * distance + vy * distance),
    )
  }

  /**
   * Orders 4 quad corners consistently as `[TL, TR, BR, BL]` (clockwise starting from top-left).
   */
  internal fun orderQuadClockwise(quad: List<OcrPoint>): List<OcrPoint> {
    if (quad.size != 4) return quad
    val sortedByX = quad.sortedBy { it.x }
    val leftPair = sortedByX.subList(0, 2).sortedBy { it.y }
    val rightPair = sortedByX.subList(2, 4).sortedBy { it.y }
    val tl = leftPair[0]
    val bl = leftPair[1]
    val tr = rightPair[0]
    val br = rightPair[1]
    return listOf(tl, tr, br, bl)
  }

  internal fun computeQuadTiltAngleDegrees(corners: List<OcrPoint>): Float {
    if (corners.size != 4) return 0f
    val dx = corners[1].x - corners[0].x
    val dy = corners[1].y - corners[0].y
    return (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
  }

  internal fun computeQuadBoundingRect(
    corners: List<OcrPoint>,
    maxW: Int,
    maxH: Int,
  ): OcrRect {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    for (pt in corners) {
      if (pt.x < minX) minX = pt.x
      if (pt.y < minY) minY = pt.y
      if (pt.x > maxX) maxX = pt.x
      if (pt.y > maxY) maxY = pt.y
    }
    return OcrRect(
      left = minX.roundToInt().coerceIn(0, maxW),
      top = minY.roundToInt().coerceIn(0, maxH),
      right = maxX.roundToInt().coerceIn(0, maxW),
      bottom = maxY.roundToInt().coerceIn(0, maxH),
    )
  }

  internal fun sortQuadsInReadingOrder(quads: List<DetectedTextQuad>): List<DetectedTextQuad> {
    if (quads.size <= 1) return quads
    val sorted = quads.sortedWith(compareBy<DetectedTextQuad> { it.corners[0].y }.thenBy { it.corners[0].x }).toMutableList()
    // Bubble-adjust adjacent boxes that lie on the same visual text row (y diff < 0.5 * height)
    for (i in 0 until sorted.size - 1) {
      for (j in i downTo 0) {
        val a = sorted[j]
        val b = sorted[j + 1]
        val hA = abs(a.corners[3].y - a.corners[0].y).coerceAtLeast(8f)
        val sameRow = abs(b.corners[0].y - a.corners[0].y) < hA * 0.55f
        if (sameRow && b.corners[0].x < a.corners[0].x) {
          sorted[j] = b
          sorted[j + 1] = a
        } else {
          break
        }
      }
    }
    return sorted
  }

  /**
   * Groups sorted [lines] into logical paragraph blocks based on vertical spacing and horizontal
   * overlap, returning lists of original line indices in reading order.
   */
  internal fun groupLinesIntoBlocks(lines: List<GroupingLineInput>): List<List<Int>> {
    if (lines.isEmpty()) return emptyList()
    if (lines.size == 1) return listOf(listOf(lines[0].index))

    val blocks = mutableListOf<MutableList<GroupingLineInput>>()
    for (line in lines) {
      var attached = false
      for (block in blocks.asReversed()) {
        val last = block.last()
        val avgH = ((last.bounds.height + line.bounds.height) * 0.5f).coerceAtLeast(10f)
        val verticalGap = (line.bounds.top - last.bounds.bottom).toFloat()
        val horizOverlap = (min(last.bounds.right, line.bounds.right) - max(last.bounds.left, line.bounds.left)).toFloat()
        val closeHorizontally = horizOverlap >= -avgH * 1.5f
        val similarLeftEdge = abs(line.bounds.left - last.bounds.left).toFloat() <= avgH * 3.0f
        if (verticalGap in (-avgH * 0.6f)..(avgH * 1.35f) && (closeHorizontally || similarLeftEdge)) {
          block.add(line)
          attached = true
          break
        }
      }
      if (!attached) {
        blocks.add(mutableListOf(line))
      }
    }
    return blocks.map { block -> block.map { it.index } }
  }
}
