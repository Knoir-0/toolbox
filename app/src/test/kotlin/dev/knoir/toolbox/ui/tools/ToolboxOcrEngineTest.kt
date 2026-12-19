package dev.knoir.toolbox.ui.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolboxOcrEngineTest {

  @Test
  fun buildCtcVocabulary_prependsBlankAndAppendsSpace() {
    val vocab = ToolboxOcrEngine.buildCtcVocabulary("a\nb\nc\n")
    assertEquals(listOf("", "a", "b", "c", " "), vocab)
  }

  @Test
  fun decodeCtcOutput_collapsesDuplicatesSkipsBlanksAndTracksWordSpans() {
    // Vocabulary: 0="", 1="h", 2="i", 3="g", 4="o", 5=" "
    val vocab = ToolboxOcrEngine.buildCtcVocabulary("h\ni\ng\no")
    val vocabSize = vocab.size
    // Sequence: [blank, h, h, i, blank, space, g, o, o, blank]
    val indices = intArrayOf(0, 1, 1, 2, 0, 5, 3, 4, 4, 0)
    val probs = FloatArray(indices.size * vocabSize) { 0.01f }
    for (t in indices.indices) {
      probs[t * vocabSize + indices[t]] = 0.92f
    }

    val decoded = ToolboxOcrEngine.decodeCtcOutput(
      probs = probs,
      timeSteps = indices.size,
      vocabSize = vocabSize,
      vocabulary = vocab,
    )

    assertNotNull(decoded)
    assertEquals("hi go", decoded!!.text)
    assertEquals(0.92f, decoded.confidence, 0.001f)
    assertEquals(10, decoded.totalSteps)
    assertEquals(2, decoded.words.size)

    assertEquals("hi", decoded.words[0].text)
    assertEquals(1, decoded.words[0].startStep)
    assertEquals(3, decoded.words[0].endStep)

    assertEquals("go", decoded.words[1].text)
    assertEquals(6, decoded.words[1].startStep)
    assertEquals(7, decoded.words[1].endStep)
  }

  @Test
  fun decodeCtcOutput_returnsNullWhenAllBlank() {
    val vocab = ToolboxOcrEngine.buildCtcVocabulary("a\nb")
    val probs = FloatArray(4 * vocab.size) { 0f }
    for (t in 0 until 4) {
      probs[t * vocab.size] = 0.99f
    }

    val decoded = ToolboxOcrEngine.decodeCtcOutput(probs, 4, vocab.size, vocab)
    assertNull(decoded)
  }

  @Test
  fun extractDetectedBoxes_findsMultipleComponentsSortedInReadingOrderAndFiltersNoise() {
    val mapW = 64
    val mapH = 64
    val probMap = FloatArray(mapW * mapH)

    // Top-right box (same visual row as top-left, should sort AFTER top-left)
    for (y in 8..13) {
      for (x in 36..56) {
        probMap[y * mapW + x] = 0.90f
      }
    }
    // Top-left box
    for (y in 9..14) {
      for (x in 4..24) {
        probMap[y * mapW + x] = 0.88f
      }
    }
    // Bottom box
    for (y in 40..46) {
      for (x in 10..48) {
        probMap[y * mapW + x] = 0.95f
      }
    }
    // Low-confidence noise blob (below boxThresh 0.55)
    for (y in 24..28) {
      for (x in 10..20) {
        probMap[y * mapW + x] = 0.40f
      }
    }

    val quads = ToolboxOcrEngine.extractDetectedBoxes(
      probMap = probMap,
      mapWidth = mapW,
      mapHeight = mapH,
      srcWidth = 640,
      srcHeight = 640,
    )

    assertEquals(3, quads.size)
    // First should be top-left, second top-right, third bottom
    assertTrue(quads[0].corners[0].x < quads[1].corners[0].x)
    assertTrue(quads[1].corners[0].y < quads[2].corners[0].y)
    // Coordinates should be scaled up to 640x640
    assertTrue(quads[2].corners[0].y > 300f)
  }

  @Test
  fun groupLinesIntoBlocks_groupsNearbyParagraphLinesAndSeparatesDistantBlocks() {
    val lines = listOf(
      GroupingLineInput(0, "Line 1", OcrRect(20, 20, 300, 44), emptyList()),
      GroupingLineInput(1, "Line 2", OcrRect(22, 50, 290, 74), emptyList()),
      GroupingLineInput(2, "Paragraph 2", OcrRect(20, 180, 310, 204), emptyList()),
    )

    val blocks = ToolboxOcrEngine.groupLinesIntoBlocks(lines)
    assertEquals(2, blocks.size)
    assertEquals(listOf(0, 1), blocks[0])
    assertEquals(listOf(2), blocks[1])
  }

  @Test
  fun computeQuadTiltAngleDegrees_recoversHorizontalAndTiltedAngles() {
    val flat = listOf(
      OcrPoint(0f, 10f),
      OcrPoint(100f, 10f),
      OcrPoint(100f, 30f),
      OcrPoint(0f, 30f),
    )
    assertEquals(0f, ToolboxOcrEngine.computeQuadTiltAngleDegrees(flat), 0.1f)

    val tilted = listOf(
      OcrPoint(0f, 0f),
      OcrPoint(100f, 100f),
      OcrPoint(80f, 120f),
      OcrPoint(-20f, 20f),
    )
    assertEquals(45f, ToolboxOcrEngine.computeQuadTiltAngleDegrees(tilted), 0.1f)
  }
}
