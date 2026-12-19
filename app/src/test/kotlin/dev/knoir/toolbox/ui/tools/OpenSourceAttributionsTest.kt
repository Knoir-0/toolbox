package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.main.Tool
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenSourceAttributionsTest {

  @Test
  fun cameraAttributions_includeOnnxPaddleOcrYoloxMobileNetAndZxing() {
    val ids = OpenSourceAttributions.forTool(Tool.CAMERA).map { it.id }.toSet()
    assertTrue("onnxruntime" in ids)
    assertTrue("paddleocr" in ids)
    assertTrue("yolox" in ids)
    assertTrue("mobilenetv4" in ids)
    assertTrue("zxing" in ids)
    assertFalse("mediapipe_vision" in ids)
  }

  @Test
  fun fileConverterAttributions_includeFfmpegWhisperOnnxPaddleOcrAndMedia3() {
    val ids = OpenSourceAttributions.forTool(Tool.FILE_CONVERTER).map { it.id }.toSet()
    assertTrue("ffmpeg" in ids)
    assertTrue("whisper_cpp" in ids)
    assertTrue("onnxruntime" in ids)
    assertTrue("paddleocr" in ids)
    assertTrue("androidx_media3" in ids)
  }

  @Test
  fun diceRollerAttributions_includeVerbatimSrdNotice() {
    val diceItems = OpenSourceAttributions.forTool(Tool.DICE_ROLLER)
    val srd = diceItems.firstOrNull { it.id == "srd_5_2_1" }
    assertTrue(srd != null)
    assertTrue(srd!!.noticeText == DndSpellCatalog.SRD_ATTRIBUTION_TEXT)
    assertTrue(srd.licenseName == "CC-BY-4.0")
  }

  @Test
  fun pureNativeTools_haveNoSpuriousThirdPartyToolAttributions() {
    assertTrue(OpenSourceAttributions.forTool(Tool.CALCULATOR).isEmpty())
    assertTrue(OpenSourceAttributions.forTool(Tool.TIC_TAC_TOE).isEmpty())
  }

  @Test
  fun search_matchesByNameLicenseAndToolTitle() {
    assertTrue(OpenSourceAttributions.search("PaddleOCR").any { it.id == "paddleocr" })
    assertTrue(OpenSourceAttributions.search("CC-BY-4.0").any { it.id == "srd_5_2_1" })
    assertTrue(OpenSourceAttributions.search("Record").any { it.id == "whisper_cpp" })
    assertFalse(OpenSourceAttributions.search("nonexistent_xyz_library").isNotEmpty())
  }

  @Test
  fun allAttributions_haveUniqueIdsValidUrlsAndNonBlankFields() {
    val ids = OpenSourceAttributions.all.map { it.id }
    assertTrue(ids.size == ids.toSet().size)
    for (item in OpenSourceAttributions.all) {
      assertTrue(item.name.isNotBlank())
      assertTrue(item.licenseName.isNotBlank())
      assertTrue(item.author.isNotBlank())
      assertTrue(item.description.isNotBlank())
      assertTrue(item.url.startsWith("https://"))
    }
  }
}
