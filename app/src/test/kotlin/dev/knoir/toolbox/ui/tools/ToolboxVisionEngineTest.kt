package dev.knoir.toolbox.ui.tools

import kotlin.math.ln
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolboxVisionEngineTest {

  @Test
  fun cocoLabels_containsStandard80Classes() {
    assertEquals(80, ToolboxVisionEngine.COCO_LABELS.size)
    assertEquals("person", ToolboxVisionEngine.COCO_LABELS.first())
    assertEquals("toothbrush", ToolboxVisionEngine.COCO_LABELS.last())
  }

  @Test
  fun decodeYoloxOutput_decodesStrideAndLetterboxCoordinatesAccurately() {
    val numAnchors = 3549 // 52*52 + 26*26 + 13*13
    val numCols = 85
    val flat = FloatArray(numAnchors * numCols)

    // Place a "cat" (class 15) detection at stride 32, grid cell (gx=6, gy=4).
    // Anchor index = 2704 (stride 8) + 676 (stride 16) + (4 * 13 + 6) = 3438
    val anchorIdx = 2704 + 676 + (4 * 13 + 6)
    val offset = anchorIdx * numCols
    flat[offset + 0] = 0.5f // tx -> cx_input = (6 + 0.5) * 32 = 208
    flat[offset + 1] = 0.5f // ty -> cy_input = (4 + 0.5) * 32 = 144
    flat[offset + 2] = ln(4f) // tw -> w_input = 4 * 32 = 128
    flat[offset + 3] = ln(3f) // th -> h_input = 3 * 32 = 96
    flat[offset + 4] = 0.90f // obj_conf
    flat[offset + 5 + 15] = 0.85f // class 15 ("cat")

    // Source image 832x624 -> scaleRatio = 416 / 832 = 0.5
    val detections = ToolboxVisionEngine.decodeYoloxOutput(
      flatOutput = flat,
      numAnchors = numAnchors,
      numCols = numCols,
      inputSize = 416,
      scaleRatio = 0.5f,
      origWidth = 832,
      origHeight = 624,
      scoreThreshold = 0.32f,
    )

    assertEquals(1, detections.size)
    val det = detections.first()
    assertEquals("cat", det.label)
    assertEquals(15, det.classIndex)
    assertEquals(0.90f * 0.85f, det.score, 0.001f)
    // cx=416, cy=288, w=256, h=192 -> left=288, top=192, right=544, bottom=384
    assertEquals(288f, det.left, 0.5f)
    assertEquals(192f, det.top, 0.5f)
    assertEquals(544f, det.right, 0.5f)
    assertEquals(384f, det.bottom, 0.5f)
  }

  @Test
  fun applyClassAwareNms_suppressesOverlappingSameClassButKeepsDifferentClass() {
    val highCat = OnnxVisionDetection(100f, 100f, 300f, 300f, "cat", 0.92f, 15)
    val dupCat = OnnxVisionDetection(105f, 105f, 295f, 295f, "cat", 0.78f, 15)
    val overlappingDog = OnnxVisionDetection(102f, 102f, 298f, 298f, "dog", 0.70f, 16)

    val kept = ToolboxVisionEngine.applyClassAwareNms(
      candidates = listOf(dupCat, overlappingDog, highCat),
      iouThreshold = 0.45f,
      maxResults = 8,
    )

    assertEquals(2, kept.size)
    assertEquals("cat", kept[0].label)
    assertEquals(0.92f, kept[0].score, 0.001f)
    assertEquals("dog", kept[1].label)
  }

  @Test
  fun decodeTopClassifications_appliesStableSoftmaxAndFiltersByThreshold() {
    val labels = listOf("tench", "goldfish", "tabby, tabby cat", "coffee mug")
    val logits = floatArrayOf(100.0f, 101.0f, 104.0f, 99.0f)

    val results = ToolboxVisionEngine.decodeTopClassifications(
      logits = logits,
      labels = labels,
      scoreThreshold = 0.04f,
      maxResults = 3,
    )

    assertTrue(results.isNotEmpty())
    assertEquals("tabby, tabby cat", results[0].label)
    assertEquals(2, results[0].classIndex)
    assertTrue(results[0].score > 0.90f)
    assertEquals("goldfish", results[1].label)
  }
}
