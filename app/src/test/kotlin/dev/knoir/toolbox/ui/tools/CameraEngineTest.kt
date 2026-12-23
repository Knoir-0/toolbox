package dev.knoir.toolbox.ui.tools

import java.io.File
import java.nio.file.Files
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test

class CameraEngineTest {

  private lateinit var tempDir: File

  @Before
  fun setUp() {
    tempDir = Files.createTempDirectory("camera_engine_test").toFile()
  }

  @After
  fun tearDown() {
    tempDir.deleteRecursively()
  }

  @Test
  fun zoomCoercionAndFormatting_clampsAndFormatsCorrectly() {
    assertEquals(1.0f, CameraEngine.coerceZoom(0.2f))
    assertEquals(1.0f, CameraEngine.coerceZoom(Float.NaN))
    assertEquals(2.5f, CameraEngine.coerceZoom(2.5f))
    assertEquals(8.0f, CameraEngine.coerceZoom(15.0f))

    assertEquals("1x", CameraEngine.formatZoomLabel(1.0f))
    assertEquals("2x", CameraEngine.formatZoomLabel(2.0f))
    assertEquals("2.5x", CameraEngine.formatZoomLabel(2.52f))
    assertEquals("8x", CameraEngine.formatZoomLabel(9.0f))

    // Pinch zoom
    assertEquals(2.0f, CameraEngine.calculatePinchZoom(1.0f, 2.0f))
    assertEquals(1.0f, CameraEngine.calculatePinchZoom(2.0f, 0.25f))
    assertEquals(8.0f, CameraEngine.calculatePinchZoom(4.0f, 3.0f))
  }

  @Test
  fun exposureEvCoercionAndFormatting_handlesNegativeZeroAndPositiveValues() {
    assertEquals(-2.0f, CameraEngine.coerceExposureEv(-5.0f))
    assertEquals(0.0f, CameraEngine.coerceExposureEv(Float.NaN))
    assertEquals(1.3f, CameraEngine.coerceExposureEv(1.34f))
    assertEquals(2.0f, CameraEngine.coerceExposureEv(4.0f))

    assertEquals("0.0 EV", CameraEngine.formatExposureEvLabel(0f))
    assertEquals("+1.5 EV", CameraEngine.formatExposureEvLabel(1.5f))
    assertEquals("-1.2 EV", CameraEngine.formatExposureEvLabel(-1.2f))
  }

  @Test
  fun enums_cycleAndResolveFromNameOrDefault() {
    // Lens facing
    assertEquals(CameraLensFacing.FRONT, CameraLensFacing.BACK.toggle())
    assertEquals(CameraLensFacing.BACK, CameraLensFacing.FRONT.toggle())
    assertEquals(CameraLensFacing.FRONT, CameraLensFacing.fromNameOrDefault("front"))
    assertEquals(CameraLensFacing.BACK, CameraLensFacing.fromNameOrDefault("invalid"))

    // Flash mode
    assertEquals(CameraFlashMode.AUTO, CameraFlashMode.OFF.next())
    assertEquals(CameraFlashMode.ON, CameraFlashMode.AUTO.next())
    assertEquals(CameraFlashMode.TORCH, CameraFlashMode.ON.next())
    assertEquals(CameraFlashMode.OFF, CameraFlashMode.TORCH.next())

    // Timer duration
    assertEquals(CameraTimerDuration.THREE_SEC, CameraTimerDuration.OFF.next())
    assertEquals(CameraTimerDuration.FIVE_SEC, CameraTimerDuration.THREE_SEC.next())
    assertEquals(CameraTimerDuration.TEN_SEC, CameraTimerDuration.FIVE_SEC.next())
    assertEquals(CameraTimerDuration.OFF, CameraTimerDuration.TEN_SEC.next())
    assertEquals(CameraTimerDuration.FIVE_SEC, CameraTimerDuration.fromNameOrDefault("5s"))

    // Aspect ratio
    assertEquals(CameraAspectRatio.FULL, CameraAspectRatio.DEFAULT)
    assertEquals(CameraAspectRatio.FULL, CameraAspectRatio.fromNameOrDefault(null))
    assertEquals(CameraAspectRatio.RATIO_16_9, CameraAspectRatio.RATIO_4_3.next())
    assertEquals(CameraAspectRatio.RATIO_1_1, CameraAspectRatio.RATIO_16_9.next())
    assertEquals(CameraAspectRatio.FULL, CameraAspectRatio.RATIO_1_1.next())
    assertEquals(CameraAspectRatio.RATIO_4_3, CameraAspectRatio.FULL.next())
    assertEquals(Pair(1080, 1440), CameraAspectRatio.RATIO_4_3.resolveDimensions(1440))
    assertEquals(Pair(810, 1440), CameraAspectRatio.RATIO_16_9.resolveDimensions(1440))
    assertEquals(Pair(1440, 1440), CameraAspectRatio.RATIO_1_1.resolveDimensions(1440))

    // Viewfinder dimensions (full viewport by default, shrinks when aspect ratio does not match screen)
    assertEquals(
      Pair(400f, 800f),
      CameraEngine.calculateViewfinderDimensions(400f, 800f, CameraAspectRatio.FULL),
    )
    assertEquals(
      Pair(300f, 400f),
      CameraEngine.calculateViewfinderDimensions(300f, 800f, CameraAspectRatio.RATIO_4_3),
    )
    assertEquals(
      Pair(400f, 400f),
      CameraEngine.calculateViewfinderDimensions(400f, 800f, CameraAspectRatio.RATIO_1_1),
    )
    assertEquals(
      Pair(600f, 800f),
      CameraEngine.calculateViewfinderDimensions(700f, 800f, CameraAspectRatio.RATIO_4_3),
    )

    // Optimal sensor preview size selection & TextureView center-crop scale (prevents vertical stretching)
    val supportedSensorSizes = listOf(
      Pair(3840, 2160),
      Pair(1920, 1440),
      Pair(1920, 1080),
      Pair(1440, 1080),
      Pair(1280, 720),
      Pair(640, 480),
    )
    assertEquals(
      Pair(1920, 1080),
      CameraEngine.selectOptimalSensorPreviewSize(
        supportedSensorSizes = supportedSensorSizes,
        viewWidth = 1080,
        viewHeight = 2400,
        sensorOrientationDegrees = 90,
        displayRotationDegrees = 0,
      ),
    )
    assertEquals(
      Pair(1920, 1440),
      CameraEngine.selectOptimalSensorPreviewSize(
        supportedSensorSizes = supportedSensorSizes,
        viewWidth = 1080,
        viewHeight = 1440,
        sensorOrientationDegrees = 90,
        displayRotationDegrees = 0,
      ),
    )

    // Full-screen 9:20 portrait view (1080x2400) with 16:9 sensor stream (1920x1080 rotated 90 deg -> 1080x1920)
    // expands X by 1.25x and keeps Y at 1.0x so the camera feed is center-cropped instead of stretched vertically.
    val (fullScaleX, fullScaleY) = CameraEngine.calculateTextureViewCenterCropScale(
      viewWidth = 1080,
      viewHeight = 2400,
      sensorPreviewWidth = 1920,
      sensorPreviewHeight = 1080,
      sensorOrientationDegrees = 90,
    )
    assertEquals(1.25f, fullScaleX, 0.001f)
    assertEquals(1.0f, fullScaleY, 0.001f)

    // 1:1 square view (1080x1080) with 4:3 sensor stream (1440x1080 rotated 90 deg -> 1080x1440)
    // keeps X at 1.0x and expands Y by 4/3 (1.333x) to center-crop top and bottom.
    val (squareScaleX, squareScaleY) = CameraEngine.calculateTextureViewCenterCropScale(
      viewWidth = 1080,
      viewHeight = 1080,
      sensorPreviewWidth = 1440,
      sensorPreviewHeight = 1080,
      sensorOrientationDegrees = 90,
    )
    assertEquals(1.0f, squareScaleX, 0.001f)
    assertEquals(4f / 3f, squareScaleY, 0.001f)

    // Grid overlay
    assertEquals(CameraGridOverlay.RULE_OF_THIRDS, CameraGridOverlay.NONE.next())
    assertEquals(CameraGridOverlay.GOLDEN_RATIO, CameraGridOverlay.RULE_OF_THIRDS.next())
    assertEquals(CameraGridOverlay.CROSSHAIR, CameraGridOverlay.GOLDEN_RATIO.next())
    assertEquals(CameraGridOverlay.NONE, CameraGridOverlay.CROSSHAIR.next())
    assertTrue(CameraEngine.getGridFractions(CameraGridOverlay.NONE).isEmpty())
    assertEquals(2, CameraEngine.getGridFractions(CameraGridOverlay.RULE_OF_THIRDS).size)
    assertEquals(2, CameraEngine.getGridFractions(CameraGridOverlay.GOLDEN_RATIO).size)
    assertEquals(listOf(0.5f), CameraEngine.getGridFractions(CameraGridOverlay.CROSSHAIR))
  }

  @Test
  fun createTimestampedPhotoAndVideoFiles_avoidsCollisions() {
    val fixedEpochMs = 1794335400000L
    val photo1 = CameraEngine.createTimestampedPhotoFile(
      directory = tempDir,
      format = CameraPhotoFormat.JPG,
      epochMs = fixedEpochMs,
    )
    assertTrue(photo1.name.startsWith("IMG_"))
    assertTrue(photo1.name.endsWith(".jpg"))
    photo1.writeText("stub")

    val photo2 = CameraEngine.createTimestampedPhotoFile(
      directory = tempDir,
      format = CameraPhotoFormat.JPG,
      epochMs = fixedEpochMs,
    )
    assertTrue(photo2.name.endsWith("_1.jpg"))

    val video1 = CameraEngine.createTimestampedVideoFile(
      directory = tempDir,
      epochMs = fixedEpochMs,
    )
    assertTrue(video1.name.startsWith("VID_"))
    assertTrue(video1.name.endsWith(".mp4"))
    video1.writeText("stub")

    val video2 = CameraEngine.createTimestampedVideoFile(
      directory = tempDir,
      epochMs = fixedEpochMs,
    )
    assertTrue(video2.name.endsWith("_1.mp4"))
  }

  @Test
  fun directoryResolutionAndDisplayFormatting_resolvesRelativeToUserRoot() {
    val fakeRoot = File(tempDir, "emulated_0").apply { mkdirs() }
    val resolvedDefault = CameraEngine.resolveDirectoryInput("", userRoot = fakeRoot)
    assertEquals(File(fakeRoot, "DCIM/Camera").absolutePath, resolvedDefault.absolutePath)
    assertEquals("/DCIM/Camera", CameraEngine.formatDirectoryDisplayPath(resolvedDefault, fakeRoot))

    val resolvedCustom = CameraEngine.resolveDirectoryInput("/Photos/Snaps", userRoot = fakeRoot)
    assertEquals(File(fakeRoot, "Photos/Snaps").absolutePath, resolvedCustom.absolutePath)
    assertEquals("/Photos/Snaps", CameraEngine.formatDirectoryDisplayPath(resolvedCustom, fakeRoot))

    val resolvedFromTree = CameraEngine.resolveDisplayPathFromTreeUriString(
      rawUriString = "content://com.android.externalstorage.documents/tree/primary%3ADCIM%2FCamera",
      userRoot = fakeRoot,
    )
    assertEquals("/DCIM/Camera", resolvedFromTree)

    // 1. Default detection falls back to /DCIM/Camera when no camera folders exist yet
    val freshRoot = File(tempDir, "fresh_device").apply { mkdirs() }
    val detectedFresh = CameraEngine.detectDefaultCameraDirectory(userRoot = freshRoot)
    assertEquals(File(freshRoot, "DCIM/Camera").absolutePath, detectedFresh.absolutePath)

    // 2. Weird OEM device (Sony Xperia / DCF style: DCIM/100ANDRO) without DCIM/Camera
    val sonyRoot = File(tempDir, "sony_device").apply { mkdirs() }
    val sonyCameraDir = File(sonyRoot, "DCIM/100ANDRO").apply { mkdirs() }
    File(sonyRoot, "DCIM/Screenshots").apply { mkdirs() }
    File(sonyRoot, "DCIM/.thumbnails").apply { mkdirs() }
    val detectedSony = CameraEngine.detectDefaultCameraDirectory(userRoot = sonyRoot)
    assertEquals(sonyCameraDir.absolutePath, detectedSony.absolutePath)

    // 3. Weird OEM device (HTC style: DCIM/100MEDIA with existing photos, even if an empty DCIM/Camera folder exists)
    val htcRoot = File(tempDir, "htc_device").apply { mkdirs() }
    File(htcRoot, "DCIM/Camera").apply { mkdirs() }
    val htcMediaDir = File(htcRoot, "DCIM/100MEDIA").apply { mkdirs() }
    File(htcMediaDir, "IMAG0001.jpg").writeText("photo")
    val detectedHtc = CameraEngine.detectDefaultCameraDirectory(userRoot = htcRoot)
    assertEquals(htcMediaDir.absolutePath, detectedHtc.absolutePath)

    // 4. Alternative OEM path: Pictures/Camera when DCIM/Camera does not exist
    val altRoot = File(tempDir, "alt_pictures_device").apply { mkdirs() }
    val picturesCameraDir = File(altRoot, "Pictures/Camera").apply { mkdirs() }
    val detectedAlt = CameraEngine.detectDefaultCameraDirectory(userRoot = altRoot)
    assertEquals(picturesCameraDir.absolutePath, detectedAlt.absolutePath)

    // 5. Meizu-style device storing camera photos directly in /DCIM without a /Camera subfolder
    val meizuRoot = File(tempDir, "meizu_device").apply { mkdirs() }
    val meizuDcim = File(meizuRoot, "DCIM").apply { mkdirs() }
    File(meizuDcim, "IMG_20261110_120000.jpg").writeText("photo")
    val detectedMeizu = CameraEngine.detectDefaultCameraDirectory(userRoot = meizuRoot)
    assertEquals(meizuDcim.absolutePath, detectedMeizu.absolutePath)
  }

  @Test
  fun colorFiltersAndExposure_transformRgbValuesPredictably() {
    // Mono converts RGB into equal grayscale components
    val (mr, mg, mb) = CameraEngine.applyFilterAndExposureToRgb(
      red = 200,
      green = 100,
      blue = 50,
      filter = CameraColorFilter.MONO,
      exposureEv = 0f,
    )
    assertEquals(mr, mg)
    assertEquals(mg, mb)

    // Warm boosts red relative to blue
    val (wr, _, wb) = CameraEngine.applyFilterAndExposureToRgb(
      red = 120,
      green = 120,
      blue = 120,
      filter = CameraColorFilter.WARM,
      exposureEv = 0f,
    )
    assertTrue(wr > wb)

    // Cool boosts blue relative to red
    val (cr, _, cb) = CameraEngine.applyFilterAndExposureToRgb(
      red = 120,
      green = 120,
      blue = 120,
      filter = CameraColorFilter.COOL,
      exposureEv = 0f,
    )
    assertTrue(cb > cr)

    // Positive exposure increases brightness
    val (baseR, _, _) = CameraEngine.applyFilterAndExposureToRgb(100, 100, 100, CameraColorFilter.NONE, 0f)
    val (brightR, _, _) = CameraEngine.applyFilterAndExposureToRgb(100, 100, 100, CameraColorFilter.NONE, 1.5f)
    val (darkR, _, _) = CameraEngine.applyFilterAndExposureToRgb(100, 100, 100, CameraColorFilter.NONE, -1.5f)
    assertTrue(brightR > baseR)
    assertTrue(darkR < baseR)
  }

  @Test
  fun captureSyntheticPhotoAndVideo_writesValidFilesAndListsNewestFirst() {
    val photoFile = File(tempDir, "IMG_20261110_100000.png")
    CameraEngine.captureSyntheticPhotoFile(
      outputFile = photoFile,
      lensFacing = CameraLensFacing.BACK,
      aspectRatio = CameraAspectRatio.RATIO_4_3,
      filter = CameraColorFilter.VIVID,
      zoom = 2.0f,
      exposureEv = 0.5f,
      epochMs = 1000L,
    )
    assertTrue(photoFile.exists())
    assertTrue(photoFile.length() > 32L)
    assertTrue(CameraEngine.isCameraMediaFile(photoFile))
    assertFalse(CameraEngine.isVideoFile(photoFile))

    val videoFile = File(tempDir, "VID_20261110_100500.mp4")
    val session = ActiveCameraVideoSession(outputFile = videoFile)
    assertTrue(session.start())
    val stoppedFile = session.stop()
    stoppedFile.setLastModified(2000L)
    assertTrue(stoppedFile.exists())
    assertTrue(stoppedFile.length() > 1024L)
    assertTrue(CameraEngine.isVideoFile(stoppedFile))

    val listed = CameraEngine.listCapturedMedia(tempDir)
    assertEquals(2, listed.size)
    // Video has newer timestamp (2000L vs 1000L), so it is first
    assertEquals("VID_20261110_100500.mp4", listed[0].name)
    assertTrue(listed[0].isVideo)
    assertEquals("IMG_20261110_100000.png", listed[1].name)
    assertFalse(listed[1].isVideo)
  }

  @Test
  fun qrCodeAndBarcodeEncodingAndDecoding_roundTrips2DAnd1DFormats() {
    // 1. QR Code (Web URL)
    val qrPayload = "https://toolbox.example.com/qr-scanner?mode=test"
    val qrPixels = CameraEngine.renderCodeToArgbPixels(
      content = qrPayload,
      format = CameraBarcodeFormat.QR_CODE,
      width = 320,
      height = 320,
    )
    assertNotNull(qrPixels)
    val qrResults = CameraEngine.decodeCodesFromArgbPixels(
      pixels = qrPixels!!,
      width = 320,
      height = 320,
      filter = CameraScanFilter.QR_CODE,
    )
    assertEquals(1, qrResults.size)
    assertEquals(qrPayload, qrResults[0].rawValue)
    assertEquals(CameraBarcodeFormat.QR_CODE, qrResults[0].format)
    assertEquals(CameraScanPayloadType.URL, qrResults[0].payloadType)
    assertEquals("toolbox.example.com", qrResults[0].title)

    // Filter BARCODE should exclude QR_CODE
    val excludedByBarcodeFilter = CameraEngine.decodeCodesFromArgbPixels(
      pixels = qrPixels,
      width = 320,
      height = 320,
      filter = CameraScanFilter.BARCODE,
    )
    assertTrue(excludedByBarcodeFilter.isEmpty())

    // 2. Inverted (light-on-dark) QR Code decoding
    val invertedQrPixels = CameraEngine.renderCodeToArgbPixels(
      content = "WIFI:S:ToolboxNet;T:WPA;P:secret99;;",
      format = CameraBarcodeFormat.QR_CODE,
      width = 320,
      height = 320,
      darkColorArgb = 0xFFFFFFFF.toInt(),
      lightColorArgb = 0xFF000000.toInt(),
    )
    assertNotNull(invertedQrPixels)
    val invertedDecoded = CameraEngine.decodeCodesFromArgbPixels(
      pixels = invertedQrPixels!!,
      width = 320,
      height = 320,
      filter = CameraScanFilter.ALL,
      tryInverted = true,
    )
    assertEquals(1, invertedDecoded.size)
    assertEquals(CameraScanPayloadType.WIFI, invertedDecoded[0].payloadType)
    assertEquals("Wi-Fi: ToolboxNet", invertedDecoded[0].title)
    assertEquals("secret99", invertedDecoded[0].primaryCopyValue)

    // 3. EAN-13 Barcode (ISBN-13)
    val ean13Payload = "9780201379624"
    assertTrue(CameraEngine.verifyLinearBarcodeChecksum(ean13Payload))
    val eanPixels = CameraEngine.renderCodeToArgbPixels(
      content = ean13Payload,
      format = CameraBarcodeFormat.EAN_13,
      width = 420,
      height = 180,
    )
    assertNotNull(eanPixels)
    val eanResults = CameraEngine.decodeCodesFromArgbPixels(
      pixels = eanPixels!!,
      width = 420,
      height = 180,
      filter = CameraScanFilter.BARCODE,
    )
    assertEquals(1, eanResults.size)
    assertEquals(ean13Payload, eanResults[0].rawValue)
    assertEquals(CameraBarcodeFormat.EAN_13, eanResults[0].format)
    assertEquals(CameraScanPayloadType.ISBN, eanResults[0].payloadType)

    // 4. UPC-A & Code 128 & Code 39 Barcodes
    val code128Payload = "TOOLBOX-SCAN-2026"
    val code128Pixels = CameraEngine.renderCodeToArgbPixels(
      content = code128Payload,
      format = CameraBarcodeFormat.CODE_128,
      width = 440,
      height = 180,
    )
    assertNotNull(code128Pixels)
    val code128Decoded = CameraEngine.decodeCodesFromArgbPixels(
      pixels = code128Pixels!!,
      width = 440,
      height = 180,
      filter = CameraScanFilter.BARCODE,
    )
    assertEquals(1, code128Decoded.size)
    assertEquals(code128Payload, code128Decoded[0].rawValue)
    assertEquals(CameraBarcodeFormat.CODE_128, code128Decoded[0].format)
    assertEquals(CameraScanPayloadType.BARCODE_ID, code128Decoded[0].payloadType)
  }

  @Test
  fun saveAndDecodeBarcodeImageFile_persistsAndReadsPngOnDisk() {
    val barcodeFile = CameraEngine.createTimestampedBarcodeFile(
      directory = tempDir,
      format = CameraBarcodeFormat.UPC_A,
      epochMs = 1794335400000L,
    )
    CameraEngine.saveBarcodeImageFile(
      outputFile = barcodeFile,
      content = "012345678905",
      format = CameraBarcodeFormat.UPC_A,
      width = 440,
      height = 200,
    )
    assertTrue(barcodeFile.exists())
    assertTrue(barcodeFile.length() > 128L)

    val decodedFromFile = CameraEngine.decodeCodesFromImageFile(
      file = barcodeFile,
      filter = CameraScanFilter.ALL,
    )
    assertEquals(1, decodedFromFile.size)
    assertEquals("012345678905", decodedFromFile[0].rawValue)
    assertEquals(CameraBarcodeFormat.UPC_A, decodedFromFile[0].format)
    assertEquals(CameraScanPayloadType.PRODUCT, decodedFromFile[0].payloadType)
  }

  @Test
  fun payloadClassification_preservesAllMetadata() {
    val vcard = "BEGIN:VCARD\nVERSION:3.0\nFN:Jane Doe\nORG:DeepMind\nTEL:+1-555-0100\nEMAIL:jane@example.com\nEND:VCARD"
    val analyzedContact = CameraEngine.analyzeScannedPayload(
      rawValue = vcard,
      format = CameraBarcodeFormat.QR_CODE,
      scannedAtMs = 5000L,
    )
    assertEquals(CameraScanPayloadType.CONTACT, analyzedContact.payloadType)
    assertEquals("Contact: Jane Doe", analyzedContact.title)
    assertEquals("DeepMind", analyzedContact.fields["Organization"])
    assertEquals("+1-555-0100", analyzedContact.fields["Phone"])

    val analyzedEan = CameraEngine.analyzeScannedPayload(
      rawValue = "4006381333931",
      format = CameraBarcodeFormat.EAN_13,
      scannedAtMs = 6000L,
    )
    assertEquals(CameraScanPayloadType.PRODUCT, analyzedEan.payloadType)
    assertEquals("Germany", analyzedEan.fields["Origin / Prefix"])
  }

  @Test
  fun captureMode_supportsNoteModeResolution() {
    assertEquals(CameraCaptureMode.NOTE, CameraCaptureMode.fromNameOrDefault("NOTE"))
    assertEquals(CameraCaptureMode.NOTE, CameraCaptureMode.fromNameOrDefault("Note"))
    assertEquals(CameraCaptureMode.NOTE, CameraCaptureMode.fromNameOrDefault("ocr"))
    assertEquals("Note", CameraCaptureMode.NOTE.displayName)
    assertEquals("NOTE", CameraCaptureMode.NOTE.shortLabel)
  }

  @Test
  fun analyzeScannedDocumentText_andSaveToNotes_addsScannedNoteToNotesRepository() {
    val rawOcrText = """
      Sprint Architecture Review
      - Finalize on-device ML Kit OCR pipeline
      - Move adjustment and filter buttons to shutter row
      - Persist scanned document into NotesRepository
    """.trimIndent()

    val scannedDoc = CameraEngine.analyzeScannedDocumentText(
      rawText = rawOcrText,
      scannedAtMs = 1794335400000L,
    )
    assertEquals("Sprint Architecture Review", scannedDoc.title)
    assertTrue(scannedDoc.bodyContent.contains("Finalize on-device ML Kit OCR pipeline"))
    assertEquals(4, scannedDoc.lineCount)
    assertTrue(scannedDoc.wordCount >= 18)

    val notesRepo = InMemoryNotesRepository(initialNotes = emptyList())
    val (savedDoc, createdNote) = CameraEngine.saveScannedDocumentToNotes(
      repository = notesRepo,
      document = scannedDoc,
    )

    assertEquals(createdNote.id, savedDoc.savedNoteId)
    assertEquals("Sprint Architecture Review", createdNote.title)
    assertTrue(createdNote.content.contains("Finalize on-device ML Kit OCR pipeline"))
    assertTrue(createdNote.labels.contains("Scanned"))

    val storedNotes = notesRepo.loadNotes()
    assertEquals(1, storedNotes.size)
    assertEquals(createdNote.id, storedNotes.first().id)
    assertEquals("Sprint Architecture Review", storedNotes.first().title)
    assertEquals(createdNote.content, storedNotes.first().content)
  }

  @Test
  fun captureMode_supportsVisionModeAndMlKitTagAccuracyAnalysis() {
    assertEquals(CameraCaptureMode.VISION, CameraCaptureMode.fromNameOrDefault("VISION"))
    assertEquals(CameraCaptureMode.VISION, CameraCaptureMode.fromNameOrDefault("Vision"))
    assertEquals(CameraCaptureMode.VISION, CameraCaptureMode.fromNameOrDefault("tags"))
    assertEquals(CameraCaptureMode.VISION, CameraCaptureMode.fromNameOrDefault("mlkit"))
    assertEquals("Vision", CameraCaptureMode.VISION.displayName)
    assertEquals("VISION", CameraCaptureMode.VISION.shortLabel)

    assertEquals(0.80f, MIN_VISION_CONFIDENCE_THRESHOLD)
    assertEquals(GalleryEngine.DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD, MIN_VISION_CONFIDENCE_THRESHOLD)

    val rawTags = CameraVisionSamplePreset.BOTANICAL.sampleTags
    val standardResult = CameraEngine.buildVisionAnalysisResult(
      rawTags = rawTags,
      confidenceThreshold = MIN_VISION_CONFIDENCE_THRESHOLD,
      inferenceLatencyMs = 18L,
      sourceDescription = "Indoor Monstera Plant",
    )
    // Plant (96.2%), Flowerpot (89.1%), and Leaf (86.4% nested sub-region with moderate overlap) are >= 80% and kept.
    // Houseplant (91.4%) has an identical duplicate box to Plant (96.2%) and is suppressed.
    // Room (58.2%) and Furniture (39.4%) are below 80% and are hidden.
    assertEquals(3, standardResult.tags.size)
    assertEquals(listOf("Plant", "Flowerpot", "Leaf"), standardResult.tags.map { it.label })
    assertTrue(standardResult.tags.all { it.confidence >= 0.80f && it.boundingBox != null })
    assertEquals(6, standardResult.allCandidateTags.size)
    assertEquals(3, standardResult.galleryPassingCount)
    assertEquals("Plant", standardResult.topTag?.label)
    assertEquals("96.2%", standardResult.topTag?.confidenceFormatted)
    assertTrue(standardResult.topTag?.passesGalleryThreshold == true)

    // Verify overlapping boxes arrange their labels in different corners so labels never overlap
    val placements = CameraEngine.computeNonOverlappingVisionLabelPlacements(
      tags = standardResult.tags,
      stageWidthPx = 420f,
      usableTopPx = 80f,
      usableBottomPx = 640f,
    )
    assertEquals(3, placements.size)
    for (i in placements.indices) {
      for (j in i + 1 until placements.size) {
        assertFalse(
          "Labels for ${placements[i].tag.label} and ${placements[j].tag.label} must not overlap",
          placements[i].overlapsWith(placements[j], paddingPx = 2f),
        )
      }
    }

    // Even when multiple boxes share nearly identical top-left coordinates, their labels are placed in different corners
    val heavilyOverlappingTags = listOf(
      CameraVisionTag("Monitor", 0.92f, boundingBox = CameraVisionBoundingBox(0.18f, 0.20f, 0.80f, 0.62f)),
      CameraVisionTag("Screen", 0.86f, boundingBox = CameraVisionBoundingBox(0.20f, 0.22f, 0.72f, 0.54f)),
      CameraVisionTag("Keyboard", 0.81f, boundingBox = CameraVisionBoundingBox(0.20f, 0.22f, 0.68f, 0.50f)),
      CameraVisionTag("Laptop", 0.78f, boundingBox = CameraVisionBoundingBox(0.18f, 0.20f, 0.76f, 0.58f)),
    )
    val cornerPlacements = CameraEngine.computeNonOverlappingVisionLabelPlacements(
      tags = heavilyOverlappingTags,
      stageWidthPx = 420f,
      usableTopPx = 80f,
      usableBottomPx = 640f,
    )
    assertEquals(4, cornerPlacements.size)
    assertTrue("Overlapping boxes use distinct corners", cornerPlacements.map { it.corner }.distinct().size >= 3)
    for (i in cornerPlacements.indices) {
      for (j in i + 1 until cornerPlacements.size) {
        assertFalse(cornerPlacements[i].overlapsWith(cornerPlacements[j], paddingPx = 2f))
      }
    }

    // Verify salient region extraction locates foreground object bounding box in pixel buffer
    val w = 64
    val h = 64
    val pixels = IntArray(w * h) { 0xFF101014.toInt() }
    for (y in 16 until 48) {
      for (x in 20 until 52) {
        pixels[y * w + x] = 0xFF34D399.toInt()
      }
    }
    val salientBoxes = CameraEngine.extractSalientRegionsFromArgbPixels(pixels, w, h, maxRegions = 2)
    assertTrue(salientBoxes.isNotEmpty())
    val primaryBox = salientBoxes.first()
    assertTrue(primaryBox.left >= 0.04f && primaryBox.right <= 0.96f)
    assertTrue(primaryBox.width >= 0.12f && primaryBox.height >= 0.10f)

    // Filtering with linked 80% Gallery threshold keeps the 3 non-overlapping >= 80% tags
    val galleryStrictResult = standardResult.withThreshold(CameraVisionThresholdPreset.GALLERY_80.minConfidence)
    assertEquals(3, galleryStrictResult.tags.size)
    assertTrue(galleryStrictResult.tags.all { it.passesGalleryThreshold })

    // Filtering with 90% High preset keeps only Plant (96.2%)
    val high90Result = standardResult.withThreshold(CameraVisionThresholdPreset.HIGH_70.minConfidence)
    assertEquals(1, high90Result.tags.size)
    assertEquals(listOf("Plant"), high90Result.tags.map { it.label })

    val report = galleryStrictResult.formatSummaryReport()
    assertTrue(report.contains("ML Kit Vision Tagging Report (Indoor Monstera Plant)"))
    assertTrue(report.contains("Plant: 96.2%"))
    assertTrue(report.contains("[GALLERY ≥80%]"))

    // Verify generic/abstract ontology labels are blocked and verbose ML Kit classes map to canonical nouns
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Font"))
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Rectangle"))
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Material property"))
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Room"))
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Furniture"))
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Tableware"))
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Home good"))
    assertTrue(CameraEngine.isBlockedGenericVisionLabel("Fashion good"))
    assertEquals(null, CameraEngine.normalizeAndFilterMlKitLabel("Tint and shade"))
    assertEquals("Cat", CameraEngine.normalizeAndFilterMlKitLabel("Felidae"))
    assertEquals("Dog", CameraEngine.normalizeAndFilterMlKitLabel("Canidae"))
    assertEquals("Laptop", CameraEngine.normalizeAndFilterMlKitLabel("Netbook"))
    assertEquals("Smartphone", CameraEngine.normalizeAndFilterMlKitLabel("Mobile phone"))
    assertEquals("Tabby", CameraEngine.normalizeAndFilterMlKitLabel("tabby, tabby cat"))
    assertEquals("Coffee mug", CameraEngine.normalizeAndFilterMlKitLabel("coffee_mug"))

    // Verify ONNX YOLOX-Tiny & MobileNetV4 score calibration and asset paths
    assertEquals("models/yolox_tiny.onnx", CameraEngine.VISION_OBJECT_DETECTOR_ASSET_PATH)
    assertEquals("models/mobilenetv4_conv_medium_quantized.onnx", CameraEngine.VISION_IMAGE_CLASSIFIER_ASSET_PATH)
    assertEquals(0f, CameraEngine.calibrateVisionDetectionScore(0.25f), 0.0001f)
    assertTrue(CameraEngine.calibrateVisionDetectionScore(0.46f) >= MIN_VISION_CONFIDENCE_THRESHOLD)
    assertTrue(CameraEngine.calibrateVisionDetectionScore(0.85f) <= 0.99f)
    assertEquals(0f, CameraEngine.calibrateVisionClassificationScore(0.15f), 0.0001f)
    assertTrue(CameraEngine.calibrateVisionClassificationScore(0.37f) >= MIN_VISION_CONFIDENCE_THRESHOLD)
    assertTrue(CameraEngine.calibrateVisionClassificationScore(0.85f) <= 0.99f)

    // Verify generic parent hypernyms ("Food", "Electronics") are suppressed when specific child labels exist
    val hypernymFiltered = CameraEngine.suppressGenericHypernymVisionTags(
      listOf(
        CameraVisionTag("Food", 0.94f),
        CameraVisionTag("Coffee cup", 0.89f),
        CameraVisionTag("Electronics", 0.91f),
        CameraVisionTag("Laptop", 0.88f),
      )
    )
    assertEquals(listOf("Coffee cup", "Laptop"), hypernymFiltered.map { it.label })

    // Verify COCO -> ImageNet-1000 crop refinement compatibility guardrails
    assertTrue(CameraEngine.isCompatibleVisionRefinement("Dog", "Golden retriever"))
    assertTrue(CameraEngine.isCompatibleVisionRefinement("Cup", "Coffee mug"))
    assertTrue(CameraEngine.isCompatibleVisionRefinement("Potted plant", "Orchid"))
    assertTrue(CameraEngine.isCompatibleVisionRefinement("Cat", "Tabby"))
    assertFalse(CameraEngine.isCompatibleVisionRefinement("Laptop", "Web site"))
    assertFalse(CameraEngine.isCompatibleVisionRefinement("Potted plant", "Window shade"))
    assertFalse(CameraEngine.isCompatibleVisionRefinement("Dog", "Envelope"))
    assertFalse(CameraEngine.isCompatibleVisionRefinement("Person", "Web site"))
  }

  @Test
  fun sampleCenterRadiusColorHex_samplesCircularRadiusAroundFocusPoint() {
    val w = 32
    val h = 32
    // Fill background with dark navy (#102030) and a 9x9 center patch around (16, 16) with coral (#E65A46)
    val pixels = IntArray(w * h) { 0xFF102030.toInt() }
    for (y in 12..20) {
      for (x in 12..20) {
        pixels[y * w + x] = 0xFFE65A46.toInt()
      }
    }
    val sampledCenterHex = CameraEngine.sampleCenterRadiusColorHexFromArgbPixels(
      pixels = pixels,
      width = w,
      height = h,
      normX = 16f / 31f,
      normY = 16f / 31f,
      radiusPx = 3,
    )
    assertEquals("#E65A46", sampledCenterHex)

    val sampledCornerHex = CameraEngine.sampleCenterRadiusColorHexFromArgbPixels(
      pixels = pixels,
      width = w,
      height = h,
      normX = 0.05f,
      normY = 0.05f,
      radiusPx = 2,
    )
    assertEquals("#102030", sampledCornerHex)

    // Live scene update under the same focus coordinate updates the sampled hex color immediately
    for (y in 12..20) {
      for (x in 12..20) {
        pixels[y * w + x] = 0xFF34D399.toInt()
      }
    }
    val updatedCenterHex = CameraEngine.sampleCenterRadiusColorHexFromArgbPixels(
      pixels = pixels,
      width = w,
      height = h,
      normX = 16f / 31f,
      normY = 16f / 31f,
      radiusPx = 3,
    )
    assertEquals("#34D399", updatedCenterHex)

    // Unrendered transparent buffers fall back cleanly instead of returning #000000
    val transparentPixels = IntArray(w * h) { 0x00000000 }
    val fallbackFromTransparent = CameraEngine.sampleCenterRadiusColorHexFromArgbPixels(
      pixels = transparentPixels,
      width = w,
      height = h,
      normX = 0.5f,
      normY = 0.5f,
      radiusPx = 3,
    )
    assertFalse(fallbackFromTransparent == "#000000")

    // Synthetic fallback hex color also varies continuously across both upper and lower viewfinder coordinates
    val synthTopLeft = CameraEngine.sampleSyntheticFocusColorHex(0.20f, 0.20f)
    val synthBottomLeft = CameraEngine.sampleSyntheticFocusColorHex(0.20f, 0.75f)
    val synthBottomRight = CameraEngine.sampleSyntheticFocusColorHex(0.80f, 0.85f)
    assertFalse(synthTopLeft == synthBottomLeft)
    assertFalse(synthBottomLeft == synthBottomRight)
  }

  @Test
  fun nightMode_cyclesAndAppliesNightSightEnhancement() {
    // Floating Night Mode cycles Auto -> On -> Off -> Auto
    assertEquals(CameraNightMode.AUTO, CameraNightMode.DEFAULT)
    assertEquals(CameraNightMode.ON, CameraNightMode.AUTO.next())
    assertEquals(CameraNightMode.OFF, CameraNightMode.ON.next())
    assertEquals(CameraNightMode.AUTO, CameraNightMode.OFF.next())
    assertEquals(CameraNightMode.ON, CameraNightMode.fromNameOrDefault("On"))
    assertEquals(CameraNightMode.OFF, CameraNightMode.fromNameOrDefault("Off"))
    assertEquals(CameraNightMode.AUTO, CameraNightMode.fromNameOrDefault("Auto"))

    assertTrue(CameraEngine.shouldApplyNightSight(CameraNightMode.ON, exposureEv = 0f))
    assertFalse(CameraEngine.shouldApplyNightSight(CameraNightMode.OFF, exposureEv = -1.5f, averageLuma = 20))
    assertTrue(CameraEngine.shouldApplyNightSight(CameraNightMode.AUTO, exposureEv = 0f, averageLuma = 45))
    assertFalse(CameraEngine.shouldApplyNightSight(CameraNightMode.AUTO, exposureEv = 0f, averageLuma = 140))

    val fixedEpoch = 1794335400000L
    val standardPhotoFile = CameraEngine.createTimestampedPhotoFile(
      directory = tempDir,
      format = CameraPhotoFormat.PNG,
      epochMs = fixedEpoch,
    )
    assertTrue(standardPhotoFile.name.startsWith("IMG_"))
    CameraEngine.captureSyntheticPhotoFile(
      outputFile = standardPhotoFile,
      nightMode = CameraNightMode.ON,
      epochMs = fixedEpoch,
    )
    assertTrue(standardPhotoFile.exists() && standardPhotoFile.length() > 32L)

    // Night Sight low-light shadow lift
    val (baseR, _, _) = CameraEngine.applyFilterAndExposureToRgb(40, 40, 40, CameraColorFilter.NONE, 0f)
    val (nightR, _, _) = CameraEngine.applyNightSightToRgb(40, 40, 40, CameraColorFilter.NONE, 0f)
    assertTrue("Night Sight significantly lifts low-light shadows", nightR > baseR + 35)

    // 1. Black-floor noise toe: near-zero read noise stays dark instead of turning milky gray
    val (noiseR, noiseG, noiseB) = CameraEngine.applyNightSightToRgb(2, 3, 2, CameraColorFilter.NONE, 0f)
    assertTrue("Dark read noise must stay near black (got $noiseR,$noiseG,$noiseB)", maxOf(noiseR, noiseG, noiseB) <= 6)

    // 2. Highlight Reinhard shoulder: bright streetlights & neon signs (170..250) never hard-clip to 255
    val (hi170, _, _) = CameraEngine.applyNightSightToRgb(170, 170, 170, CameraColorFilter.NONE, 0f)
    val (hi200, _, _) = CameraEngine.applyNightSightToRgb(200, 200, 200, CameraColorFilter.NONE, 0f)
    val (hi230, _, _) = CameraEngine.applyNightSightToRgb(230, 230, 230, CameraColorFilter.NONE, 0f)
    val (hi250, _, _) = CameraEngine.applyNightSightToRgb(250, 250, 250, CameraColorFilter.NONE, 0f)
    val (hi255, _, _) = CameraEngine.applyNightSightToRgb(255, 255, 255, CameraColorFilter.NONE, 0f)
    assertTrue("170..255 must remain strictly monotonic without flat clipping", hi170 < hi200 && hi200 < hi230 && hi230 < hi250 && hi250 <= hi255)
    assertTrue("230 highlight must not clip to 255 (got $hi230)", hi230 < 254)

    // Warm amber streetlight preserves R > G > B hue ordering instead of bleaching to white
    val (amberR, amberG, amberB) = CameraEngine.applyNightSightToRgb(240, 175, 90, CameraColorFilter.NONE, 0f)
    assertTrue("Amber highlight preserves warm channel hierarchy ($amberR, $amberG, $amberB)", amberR > amberG && amberG > amberB)

    // 3. Sensor Exposure Index (ISO * ms) hysteresis & flash / screen fill-light guards
    val daylightTelemetry = CameraNightTelemetry(sensorIso = 100, exposureTimeNs = 4_000_000L) // EI = 400
    val borderlineTelemetry = CameraNightTelemetry(sensorIso = 550, exposureTimeNs = 33_333_333L) // EI ~ 18,333
    val nightTelemetry = CameraNightTelemetry(sensorIso = 1200, exposureTimeNs = 33_333_333L) // EI ~ 40,000
    assertFalse(CameraEngine.evaluateAutoLowLightWithHysteresis(daylightTelemetry, previouslyLowLight = false))
    assertFalse("Borderline EI below 22k should not enter Auto Night", CameraEngine.evaluateAutoLowLightWithHysteresis(borderlineTelemetry, previouslyLowLight = false))
    assertTrue("EI >= 22k enters Auto Night", CameraEngine.evaluateAutoLowLightWithHysteresis(nightTelemetry, previouslyLowLight = false))
    assertTrue("Hysteresis keeps Auto Night engaged at EI ~18.3k (> 14.5k exit)", CameraEngine.evaluateAutoLowLightWithHysteresis(borderlineTelemetry, previouslyLowLight = true))
    assertFalse("Daylight EI exits Auto Night", CameraEngine.evaluateAutoLowLightWithHysteresis(daylightTelemetry, previouslyLowLight = true))

    // Hardware flash ON suppresses Night Sight curve boost even when Night Mode is ON
    assertFalse(
      CameraEngine.shouldApplyNightSight(
        nightMode = CameraNightMode.ON,
        flashMode = CameraFlashMode.ON,
        hasHardwareFlash = true,
      )
    )
    // Front flashless camera uses Screen Fill-Light when Flash is ON or AUTO in low light, and pure Night Sight when Flash is OFF
    assertTrue(CameraEngine.shouldUseFrontScreenFillLight(CameraLensFacing.FRONT, hasHardwareFlash = false, flashMode = CameraFlashMode.AUTO, isLowLight = true))
    assertFalse(CameraEngine.shouldUseFrontScreenFillLight(CameraLensFacing.FRONT, hasHardwareFlash = false, flashMode = CameraFlashMode.AUTO, isLowLight = false))
    assertFalse(CameraEngine.shouldUseFrontScreenFillLight(CameraLensFacing.FRONT, hasHardwareFlash = false, flashMode = CameraFlashMode.OFF, isLowLight = true))
    assertFalse(CameraEngine.shouldUseFrontScreenFillLight(CameraLensFacing.BACK, hasHardwareFlash = true, flashMode = CameraFlashMode.ON, isLowLight = true))

    // Mode scoping & low-light Video AE FPS selection
    assertTrue(CameraEngine.isNightModeSupportedInCaptureMode(CameraCaptureMode.PHOTO))
    assertTrue(CameraEngine.isNightModeSupportedInCaptureMode(CameraCaptureMode.VISION))
    assertTrue(CameraEngine.isNightModeSupportedInCaptureMode(CameraCaptureMode.VIDEO))
    assertFalse(CameraEngine.isNightModeSupportedInCaptureMode(CameraCaptureMode.NOTE))

    val fpsRanges = listOf(Pair(15, 15), Pair(15, 30), Pair(24, 24), Pair(30, 30))
    assertEquals(Pair(15, 30), CameraEngine.selectLowLightVideoAeFpsRange(fpsRanges, nightEngaged = true))
    assertEquals(Pair(30, 30), CameraEngine.selectLowLightVideoAeFpsRange(fpsRanges, nightEngaged = false))
  }

  @Test
  fun nightSightMultiFrameStacker_alignsShiftedTiles_rejectsMotionGhosts_andDenoisesShadowChroma() {
    // 1. Verify shadow-weighted bilateral chroma denoiser suppresses purple/green color blotches in shadows
    val w = 24
    val h = 24
    val noisyShadowPixels = IntArray(w * h) { idx ->
      val x = idx % w
      val y = idx / w
      if ((x + y) % 2 == 0) {
        // Purple blotch around luma ~36
        (0xFF shl 24) or (56 shl 16) or (24 shl 8) or 58
      } else {
        // Green blotch around luma ~36
        (0xFF shl 24) or (20 shl 16) or (46 shl 8) or 22
      }
    }
    CameraEngine.denoiseShadowChromaInPlace(noisyShadowPixels, w, h)
    val centerP = noisyShadowPixels[(h / 2) * w + (w / 2)]
    val cr = (centerP shr 16) and 0xFF
    val cg = (centerP shr 8) and 0xFF
    val cb = centerP and 0xFF
    assertTrue(
      "Shadow chroma blotches should converge toward neutral gray (got R=$cr G=$cg B=$cb)",
      kotlin.math.abs(cr - cg) <= 8 && kotlin.math.abs(cb - cg) <= 8,
    )

    // 2. Multi-frame YUV pyramid alignment, sharpest-reference selection, ghost rejection & -1.5 EV highlight recovery
    val fw = 64
    val fh = 48
    val uvW = fw / 2
    val uvH = fh / 2

    fun buildSyntheticYuvFrame(
      shiftX: Int = 0,
      shiftY: Int = 0,
      blurEdges: Boolean = false,
      extraSharpCenterDetail: Boolean = false,
      noiseSeed: Int = 0,
      addMovingGhostBlock: Boolean = false,
      isHighlightFrame: Boolean = false,
      evOffset: Float = 0f,
    ): CameraYuvFrame {
      val yArr = ByteArray(fw * fh)
      val uArr = ByteArray(uvW * uvH) { 128.toByte() }
      val vArr = ByteArray(uvW * uvH) { 128.toByte() }

      for (y in 0 until fh) {
        for (x in 0 until fw) {
          val srcX = x - shiftX
          val srcY = y - shiftY
          val inSign = srcX in 18..34 && srcY in 14..28
          val inTexture = srcX in 10..17 && srcY in 12..34
          var luma = if (inSign) {
            // Bright sign with internal detail (clipped in normal exposure, preserved in -1.5 EV frame)
            if (isHighlightFrame) {
              if ((srcX + srcY) % 4 < 2) 118 else 92
            } else {
              248
            }
          } else if (inTexture) {
            if (extraSharpCenterDetail && ((srcX / 2) + (srcY / 2)) % 2 == 0) 118 else 42
          } else {
            38
          }
          if (blurEdges && (srcX == 18 || srcX == 34 || srcY == 14 || srcY == 28)) {
            luma = 135
          }
          if (addMovingGhostBlock && x in 46..56 && y in 30..40) {
            luma = 210 // Fast-moving bright object present in only one non-reference frame
          }
          if (!isHighlightFrame && noiseSeed > 0 && !inSign && !(addMovingGhostBlock && x in 46..56 && y in 30..40)) {
            val deterministicNoise = (((x * 37 + y * 17 + noiseSeed * 13) % 13) - 6) * 2
            luma = (luma + deterministicNoise).coerceIn(0, 255)
          }
          yArr[y * fw + x] = luma.toByte()
        }
      }
      if (blurEdges) {
        // Soften entire frame so sharpness scorer prefers crisp frames
        val copy = yArr.copyOf()
        for (y in 1 until fh - 1) {
          for (x in 1 until fw - 1) {
            val avg = (
              (copy[y * fw + x - 1].toInt() and 0xFF) +
                (copy[y * fw + x].toInt() and 0xFF) +
                (copy[y * fw + x + 1].toInt() and 0xFF) +
                (copy[(y - 1) * fw + x].toInt() and 0xFF) +
                (copy[(y + 1) * fw + x].toInt() and 0xFF)
              ) / 5
            yArr[y * fw + x] = avg.toByte()
          }
        }
      }
      return CameraYuvFrame(
        yBytes = yArr,
        uBytes = uArr,
        vBytes = vArr,
        width = fw,
        height = fh,
        isHighlightProtectionFrame = isHighlightFrame,
        evOffset = evOffset,
      )
    }

    val highlightFrame = buildSyntheticYuvFrame(shiftX = 2, shiftY = -1, isHighlightFrame = true, evOffset = -1.5f)
    val blurryFrame = buildSyntheticYuvFrame(shiftX = 0, shiftY = 0, blurEdges = true, noiseSeed = 1)
    val sharpRefFrame = buildSyntheticYuvFrame(shiftX = 0, shiftY = 0, extraSharpCenterDetail = true, noiseSeed = 2)
    val shiftedStaticFrame = buildSyntheticYuvFrame(shiftX = 3, shiftY = -2, noiseSeed = 3)
    val movingObjectFrame = buildSyntheticYuvFrame(shiftX = -2, shiftY = 2, noiseSeed = 4, addMovingGhostBlock = true)

    val merged = CameraEngine.mergeNightSightYuvFramesToPixels(
      frames = listOf(highlightFrame, blurryFrame, sharpRefFrame, shiftedStaticFrame, movingObjectFrame),
      sensorOrientationDegrees = 0,
      lensFacing = CameraLensFacing.BACK,
      aspectRatio = CameraAspectRatio.FULL,
      useNightSight = false, // Inspect raw merged luma before Night curve lift
    )
    assertNotNull(merged)
    // Blurry frame (index 1) and highlight frame (index 0) must NOT be chosen as reference
    assertTrue("Sharpest normal frame must be selected as reference (got ${merged!!.referenceFrameIndex})", merged.referenceFrameIndex >= 2)
    assertEquals(4, merged.mergedNormalFrameCount)

    // Ghosting check: pixel inside (50, 35) had a bright 210 block in movingObjectFrame only, while reference was ~38
    val ghostAreaPixel = merged.pixels[35 * merged.width + 50]
    val ghostAreaLuma = (ghostAreaPixel shr 16) and 0xFF
    assertTrue("Moving transient object must be rejected without bright ghosting (got $ghostAreaLuma)", ghostAreaLuma < 55)

    // Highlight recovery check: sign interior (24, 20) was clipped at 248 in normal frames, recovered < 245 via -1.5 EV frame
    val signPixel = merged.pixels[20 * merged.width + 24]
    val signLuma = (signPixel shr 16) and 0xFF
    assertTrue("Underexposed -1.5 EV frame should recover clipped highlight detail (got $signLuma)", signLuma in 175..244)
  }

  @Test
  fun systemCameraCatalog_detectsMultipleBackAndFrontLenses_andCyclesBetweenThem() {
    val rawCameras = listOf(
      // Main Wide Back Camera (ID 0, ~27mm 35mm-eq)
      RawCameraCharacteristicsInfo(
        cameraId = "0",
        openCameraId = "0",
        lensFacing = CameraLensFacing.BACK,
        focalLengthMm = 4.8f,
        sensorWidthMm = 6.4f,
        sensorHeightMm = 4.8f,
        aperture = 1.8f,
        hasFlash = true,
      ),
      // Front Selfie Camera (ID 1, ~29mm 35mm-eq)
      RawCameraCharacteristicsInfo(
        cameraId = "1",
        openCameraId = "1",
        lensFacing = CameraLensFacing.FRONT,
        focalLengthMm = 3.2f,
        sensorWidthMm = 4.0f,
        sensorHeightMm = 3.0f,
        aperture = 2.0f,
        hasFlash = false,
      ),
      // Ultra-Wide Back Camera (ID 2, ~14mm 35mm-eq -> 0.5x optical zoom)
      RawCameraCharacteristicsInfo(
        cameraId = "2",
        openCameraId = "0",
        physicalCameraId = "2",
        lensFacing = CameraLensFacing.BACK,
        focalLengthMm = 1.85f,
        sensorWidthMm = 4.8f,
        sensorHeightMm = 3.6f,
        aperture = 2.2f,
        hasFlash = false,
      ),
      // Telephoto Back Camera (ID 3, ~81mm 35mm-eq -> 3x optical zoom)
      RawCameraCharacteristicsInfo(
        cameraId = "3",
        openCameraId = "3",
        lensFacing = CameraLensFacing.BACK,
        focalLengthMm = 10.8f,
        sensorWidthMm = 4.8f,
        sensorHeightMm = 3.6f,
        aperture = 2.8f,
        hasFlash = false,
      ),
      // Macro Back Camera (ID 4, high diopter close focus)
      RawCameraCharacteristicsInfo(
        cameraId = "4",
        openCameraId = "4",
        lensFacing = CameraLensFacing.BACK,
        focalLengthMm = 4.8f,
        sensorWidthMm = 6.4f,
        sensorHeightMm = 4.8f,
        aperture = 2.4f,
        minFocusDistanceDiopters = 25.0f,
      ),
    )

    val catalog = CameraEngine.buildSystemCameraCatalog(rawCameras)
    assertEquals(5, catalog.size)

    // Back cameras are sorted by ascending optical zoom (0.5x Ultra -> 1x Wide -> 1x Macro -> 3x Tele), followed by Front
    assertEquals(listOf("2", "0", "4", "3", "1"), catalog.map { it.cameraId })
    assertEquals(CameraLensType.ULTRA_WIDE, catalog[0].lensType)
    assertEquals("0.5x Ultra", catalog[0].chipLabel)
    assertEquals("0", catalog[0].openCameraId)
    assertEquals("2", catalog[0].physicalCameraId)

    assertEquals(CameraLensType.WIDE, catalog[1].lensType)
    assertTrue(catalog[1].isPrimaryForFacing)
    assertEquals("1x Wide", catalog[1].chipLabel)
    assertEquals("Back • Wide 1x", catalog[1].shortLabel)

    assertEquals(CameraLensType.MACRO, catalog[2].lensType)
    assertEquals("1x Macro", catalog[2].chipLabel)

    assertEquals(CameraLensType.TELEPHOTO, catalog[3].lensType)
    assertEquals("3x Tele", catalog[3].chipLabel)
    assertEquals("Back • Tele 3x", catalog[3].shortLabel)

    assertEquals(CameraLensFacing.FRONT, catalog[4].lensFacing)
    assertEquals("Front", catalog[4].chipLabel)

    // Default selected camera resolves to the primary 1x Wide back camera (ID 0), not the 0.5x ultra-wide
    val defaultBack = CameraEngine.resolveSelectedCamera(catalog, requestedCameraId = null, fallbackFacing = CameraLensFacing.BACK)
    assertEquals("0", defaultBack.cameraId)

    // Back and front camera selector lists are separated by facing direction
    val backCameras = CameraEngine.getCamerasForFacing(catalog, CameraLensFacing.BACK)
    val frontCameras = CameraEngine.getCamerasForFacing(catalog, CameraLensFacing.FRONT)
    assertEquals(listOf("2", "0", "4", "3"), backCameras.map { it.cameraId })
    assertEquals(listOf("1"), frontCameras.map { it.cameraId })

    // Primary camera resolution for each facing direction
    assertEquals("0", CameraEngine.resolvePrimaryCameraForFacing(catalog, CameraLensFacing.BACK).cameraId)
    assertEquals("1", CameraEngine.resolvePrimaryCameraForFacing(catalog, CameraLensFacing.FRONT).cameraId)

    // Front/back switch button toggles between the primary front camera (ID 1) and primary back camera (ID 0)
    // regardless of which back lens (0.5x Ultra, 1x Wide, or 3x Tele) was active
    val toggledFromWideBack = CameraEngine.togglePrimaryFrontBackCamera(catalog, currentCameraId = "0")
    assertEquals("1", toggledFromWideBack.cameraId)
    val toggledFromTeleBack = CameraEngine.togglePrimaryFrontBackCamera(catalog, currentCameraId = "3")
    assertEquals("1", toggledFromTeleBack.cameraId)
    val toggledFromUltraBack = CameraEngine.togglePrimaryFrontBackCamera(catalog, currentCameraId = "2")
    assertEquals("1", toggledFromUltraBack.cameraId)
    val toggledBackToPrimaryBack = CameraEngine.togglePrimaryFrontBackCamera(catalog, currentCameraId = "1")
    assertEquals("0", toggledBackToPrimaryBack.cameraId)

    // Cycling through all system cameras visits every back and front camera in order and wraps around
    val step1 = CameraEngine.nextSystemCamera(catalog, defaultBack.cameraId)
    assertEquals("4", step1.cameraId)
    val step2 = CameraEngine.nextSystemCamera(catalog, step1.cameraId)
    assertEquals("3", step2.cameraId)
    val step3 = CameraEngine.nextSystemCamera(catalog, step2.cameraId)
    assertEquals("1", step3.cameraId)
    val step4 = CameraEngine.nextSystemCamera(catalog, step3.cameraId)
    assertEquals("2", step4.cameraId)
    val step5 = CameraEngine.nextSystemCamera(catalog, step4.cameraId)
    assertEquals("0", step5.cameraId)
  }

  @Test
  fun smartObjectAutofocus_andManual9sFocusOverride_prioritizeObjectsAndRespect9SecondOverrideWindow() {
    assertEquals(9000L, MANUAL_FOCUS_OVERRIDE_DURATION_MS)

    // 1. ML Kit Object Detection candidate scoring prioritizes prominent central subjects over peripheral specks or background boxes
    val peripheralTinySpeck = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.02f, 0.02f, 0.08f, 0.08f),
      trackingId = 10,
      label = "Label",
      confidence = 0.65f,
    )
    val centralSubject = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.28f, 0.26f, 0.72f, 0.70f),
      trackingId = 42,
      label = "Plant",
      confidence = 0.94f,
    )
    val offCenterSecondary = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.62f, 0.58f, 0.90f, 0.86f),
      trackingId = 77,
      label = "Flowerpot",
      confidence = 0.85f,
    )
    val hugeBackground = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.0f, 0.0f, 0.99f, 0.99f),
      trackingId = 99,
      label = "Room",
      confidence = 0.95f,
    )

    // Huge background (> 92% area) is rejected with negative score
    assertTrue(CameraEngine.scoreObjectForSmartAutofocus(hugeBackground) < 0f)

    // Center proximity scoring strictly prioritizes objects closer to the center of the view (0.5, 0.5)
    assertTrue(
      CameraEngine.computeCenterProximityScore(centralSubject.boundingBox) >
        CameraEngine.computeCenterProximityScore(offCenterSecondary.boundingBox)
    )
    assertTrue(
      CameraEngine.computeCenterProximityScore(offCenterSecondary.boundingBox) >
        CameraEngine.computeCenterProximityScore(peripheralTinySpeck.boundingBox)
    )

    // Even when an off-center object is larger and has higher confidence, the object detected closer
    // to the center of the view is prioritized for smoother autofocus behavior
    val compactCenterObject = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.42f, 0.42f, 0.58f, 0.58f), // center (0.50, 0.50), area 0.0256
      trackingId = 55,
      label = "Coffee cup",
      confidence = 0.80f,
    )
    val largeOffCenterObject = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.54f, 0.50f, 0.92f, 0.88f), // center (0.73, 0.69), area 0.1444
      trackingId = 56,
      label = "Laptop",
      confidence = 0.96f,
    )
    assertTrue(
      "Object closer to the center of the view must score higher than a larger off-center object",
      CameraEngine.scoreObjectForSmartAutofocus(compactCenterObject) >
        CameraEngine.scoreObjectForSmartAutofocus(largeOffCenterObject),
    )
    val centerPrioritized = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(largeOffCenterObject, compactCenterObject),
      previousTarget = null,
      timestampMs = 950L,
    )
    assertEquals(55, centerPrioritized?.trackingId)
    assertEquals("Coffee cup", centerPrioritized?.categoryLabel)

    // When focus was initially on a peripheral object and an object appears closer to the center of the view,
    // autofocus smoothly transitions toward the central object instead of staying stuck on the edge
    val initialPeripheralLock = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(offCenterSecondary),
      previousTarget = null,
      timestampMs = 900L,
    )
    assertEquals(77, initialPeripheralLock?.trackingId)
    val switchedToCenter = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(offCenterSecondary, compactCenterObject),
      previousTarget = initialPeripheralLock,
      timestampMs = 980L,
    )
    assertEquals(55, switchedToCenter?.trackingId)
    assertEquals(0.50f, switchedToCenter?.targetNormX ?: 0f, 0.01f)
    assertEquals(0.50f, switchedToCenter?.targetNormY ?: 0f, 0.01f)

    val selectedTarget = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(peripheralTinySpeck, offCenterSecondary, centralSubject, hugeBackground),
      previousTarget = null,
      timestampMs = 1000L,
    )
    assertNotNull(selectedTarget)
    assertEquals(CameraFocusSource.ML_OBJECT_AUTO, selectedTarget!!.source)
    assertTrue(selectedTarget.isSmartObjectFocus)
    assertFalse(selectedTarget.isManualOverride)
    assertEquals(42, selectedTarget.trackingId)
    assertEquals("Plant", selectedTarget.categoryLabel)
    assertEquals("Smart AF • Plant", selectedTarget.badgeLabel)
    assertEquals(0.50f, selectedTarget.normX, 0.01f)
    assertEquals(0.48f, selectedTarget.normY, 0.01f)

    // When multiple distinct objects are detected near the center of the view, focus targets the center of both objects
    val nearCenterLeft = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.20f, 0.30f, 0.52f, 0.62f), // center (0.36, 0.46), dist = 0.146
      trackingId = 61,
      label = "Coffee cup",
      confidence = 0.91f,
    )
    val nearCenterRight = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.48f, 0.38f, 0.80f, 0.70f), // center (0.64, 0.54), dist = 0.146
      trackingId = 62,
      label = "Flowerpot",
      confidence = 0.89f,
    )
    assertTrue(CameraEngine.isObjectNearViewfinderCenter(nearCenterLeft))
    assertTrue(CameraEngine.isObjectNearViewfinderCenter(nearCenterRight))
    assertFalse(CameraEngine.isObjectNearViewfinderCenter(offCenterSecondary))
    val dualCenterTarget = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(nearCenterLeft, nearCenterRight, offCenterSecondary),
      previousTarget = null,
      timestampMs = 1020L,
    )
    assertNotNull(dualCenterTarget)
    assertEquals(0.50f, dualCenterTarget!!.normX, 0.01f)
    assertEquals(0.50f, dualCenterTarget.normY, 0.01f)
    assertEquals(0.50f, dualCenterTarget.targetNormX, 0.01f)
    assertEquals(0.50f, dualCenterTarget.targetNormY, 0.01f)

    // Transitioning from a single central object to two objects near the center smoothly sets the desired target to the center of both objects
    val singleLeftTarget = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(nearCenterLeft),
      previousTarget = null,
      timestampMs = 1040L,
    )
    assertEquals(0.36f, singleLeftTarget?.normX ?: 0f, 0.01f)
    assertEquals(0.46f, singleLeftTarget?.normY ?: 0f, 0.01f)
    val transitionedToDualCenter = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(nearCenterLeft, nearCenterRight),
      previousTarget = singleLeftTarget,
      timestampMs = 1120L,
    )
    assertNotNull(transitionedToDualCenter)
    assertEquals(0.50f, transitionedToDualCenter!!.targetNormX, 0.01f)
    assertEquals(0.50f, transitionedToDualCenter.targetNormY, 0.01f)

    // 2. Temporal stability & jitter smoothing when tracking the same object across consecutive frames
    val microJitterFrame = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.285f, 0.265f, 0.725f, 0.705f),
      trackingId = 42,
      label = "Plant",
      confidence = 0.93f,
    )
    val stabilizedTarget = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(microJitterFrame),
      previousTarget = selectedTarget,
      timestampMs = 1350L,
    )
    assertNotNull(stabilizedTarget)
    // Micro-jitter (< 2% movement) holds steady at previous coordinates
    assertEquals(selectedTarget.normX, stabilizedTarget!!.normX, 0.001f)
    assertEquals(selectedTarget.normY, stabilizedTarget.normY, 0.001f)

    // 3. Manual tap-to-focus override for 9 seconds (9000ms) before returning to smart autofocus
    val tapTimeMs = 2000L
    val manualTarget = CameraEngine.createManualFocusTarget(
      normX = 0.78f,
      normY = 0.32f,
      timestampMs = tapTimeMs,
    )
    assertEquals(CameraFocusSource.MANUAL_OVERRIDE, manualTarget.source)
    assertTrue(manualTarget.isManualOverride)
    assertFalse(manualTarget.isSmartObjectFocus)
    assertEquals("Manual • 9s", manualTarget.badgeLabel)

    // At t = 2000ms (0s elapsed), manual override is active with 9000ms remaining
    assertTrue(CameraEngine.isManualFocusOverrideActive(tapTimeMs, nowMs = 2000L))
    assertEquals(9000L, CameraEngine.remainingManualFocusOverrideMs(tapTimeMs, nowMs = 2000L))
    val resolvedAt0s = CameraEngine.resolveActiveFocusTarget(
      manualTarget = manualTarget,
      smartAutoTarget = selectedTarget,
      nowMs = 2000L,
    )
    assertEquals(CameraFocusSource.MANUAL_OVERRIDE, resolvedAt0s?.source)
    assertEquals(0.78f, resolvedAt0s?.normX ?: 0f, 0.001f)
    assertEquals(0.32f, resolvedAt0s?.normY ?: 0f, 0.001f)

    // At t = 9500ms (7.5s elapsed — past the old 7.0s timeout, still within 9s window), manual override is STILL active
    assertTrue(CameraEngine.isManualFocusOverrideActive(tapTimeMs, nowMs = 9500L))
    assertEquals(1500L, CameraEngine.remainingManualFocusOverrideMs(tapTimeMs, nowMs = 9500L))
    val resolvedAt7_5s = CameraEngine.resolveActiveFocusTarget(
      manualTarget = manualTarget,
      smartAutoTarget = selectedTarget,
      nowMs = 9500L,
    )
    assertEquals(CameraFocusSource.MANUAL_OVERRIDE, resolvedAt7_5s?.source)
    assertEquals(0.78f, resolvedAt7_5s?.normX ?: 0f, 0.001f)

    // At t = 10999ms (8.999s elapsed), manual override is STILL active
    assertTrue(CameraEngine.isManualFocusOverrideActive(tapTimeMs, nowMs = 10999L))
    assertEquals(1L, CameraEngine.remainingManualFocusOverrideMs(tapTimeMs, nowMs = 10999L))

    // At t = 11000ms (9.0s elapsed), manual override expires and automatically returns to ML Kit smart object autofocus
    assertFalse(CameraEngine.isManualFocusOverrideActive(tapTimeMs, nowMs = 11000L))
    assertEquals(0L, CameraEngine.remainingManualFocusOverrideMs(tapTimeMs, nowMs = 11000L))
    val resolvedAfter9s = CameraEngine.resolveActiveFocusTarget(
      manualTarget = manualTarget,
      smartAutoTarget = selectedTarget,
      nowMs = 11000L,
    )
    assertNotNull(resolvedAfter9s)
    assertEquals(CameraFocusSource.ML_OBJECT_AUTO, resolvedAfter9s?.source)
    assertEquals(selectedTarget.normX, resolvedAfter9s?.normX ?: 0f, 0.001f)
    assertEquals(selectedTarget.normY, resolvedAfter9s?.normY ?: 0f, 0.001f)
    assertEquals("Plant", resolvedAfter9s?.categoryLabel)

    // 4. Camera2 sensor metering region calculation for smart object bounding boxes and manual focus points
    val smartMetering = CameraEngine.computeSensorMeteringRegion(
      sensorWidth = 4000,
      sensorHeight = 3000,
      target = selectedTarget,
      sensorOrientationDegrees = 90,
      lensFacing = CameraLensFacing.BACK,
      zoom = 1.0f,
    )
    assertNotNull(smartMetering)
    assertTrue(smartMetering!!.left >= 0 && smartMetering.right <= 4000)
    assertTrue(smartMetering.top >= 0 && smartMetering.bottom <= 3000)
    assertTrue(smartMetering.width >= 16 && smartMetering.height >= 16)
    assertEquals(1000, smartMetering.weight)

    val manualMetering = CameraEngine.computeSensorMeteringRegion(
      sensorWidth = 4000,
      sensorHeight = 3000,
      target = manualTarget,
      sensorOrientationDegrees = 90,
      lensFacing = CameraLensFacing.BACK,
      zoom = 2.0f,
    )
    assertNotNull(manualMetering)
    assertTrue(manualMetering!!.left >= 0 && manualMetering.right <= 4000)
    assertTrue(manualMetering.top >= 0 && manualMetering.bottom <= 3000)
  }

  @Test
  fun stickyAutofocus_resistsTransientDistractors_andTracesGentleVelocityAwareTrajectory() {
    // 1. Acquire initial focus on a subject on the left side of the frame (center ~ 0.32, 0.45)
    val subjectA = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.16f, 0.29f, 0.48f, 0.61f),
      trackingId = 101,
      label = "Coffee cup",
      confidence = 0.88f,
    )
    val initialLock = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(subjectA),
      previousTarget = null,
      timestampMs = 1000L,
    )
    assertNotNull(initialLock)
    assertEquals(0.32f, initialLock!!.normX, 0.01f)
    assertEquals(0.45f, initialLock.normY, 0.01f)

    // 2. Sticky hysteresis: a competing peripheral object pops in on the right side with slightly higher confidence
    // while subjectA is still present near the center. Sticky autofocus stays locked on subjectA instead of jumping.
    val transientDistractor = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.60f, 0.50f, 0.92f, 0.86f),
      trackingId = 202,
      label = "Laptop",
      confidence = 0.94f,
    )
    val afterDistractor = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(subjectA, transientDistractor),
      previousTarget = initialLock,
      timestampMs = 1350L,
    )
    assertNotNull(afterDistractor)
    assertEquals(101, afterDistractor!!.trackingId)
    assertEquals("Coffee cup", afterDistractor.categoryLabel)
    assertEquals(0.32f, afterDistractor.normX, 0.015f)
    assertEquals(0.45f, afterDistractor.normY, 0.015f)

    // 3. Transient 1-frame detection dropout: when objects list is momentarily empty,
    // autofocus holds its position rather than resetting to null.
    val afterDropout = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = emptyList(),
      previousTarget = afterDistractor,
      timestampMs = 1700L,
    )
    assertNotNull(afterDropout)
    assertEquals(1, afterDropout!!.missedDetectionFrames)
    assertEquals(afterDistractor.normX, afterDropout.normX, 0.01f)

    // 4. Gentle trajectory when transitioning to a new target: when subjectA leaves the scene and only
    // a new subject at (0.76, 0.72) remains, autofocus does NOT teleport there in one step.
    // Instead, it sets targetNormX/Y to (0.76, 0.72) and begins gliding gently along the line toward it.
    val newDestinationSubject = RawDetectedObjectForFocus(
      boundingBox = CameraVisionBoundingBox(0.60f, 0.56f, 0.92f, 0.88f),
      trackingId = 303,
      label = "Flowerpot",
      confidence = 0.92f,
    )
    val glideStart = CameraEngine.selectSmartAutofocusTargetFromObjects(
      objects = listOf(newDestinationSubject),
      previousTarget = afterDistractor,
      timestampMs = 1750L,
    )
    assertNotNull(glideStart)
    assertEquals(0.76f, glideStart!!.targetNormX, 0.01f)
    assertEquals(0.72f, glideStart.targetNormY, 0.01f)
    // Moved only a fraction of the way in the first frame (slower, gentle movement)
    assertTrue(glideStart.normX > 0.32f && glideStart.normX < 0.52f)
    assertTrue(glideStart.normY > 0.45f && glideStart.normY < 0.60f)
    assertTrue(glideStart.velocityX > 0f && glideStart.velocityY > 0f)
    assertTrue(glideStart.speedNormPerSec <= STICKY_AF_MAX_SPEED_NORM_PER_SEC + 0.001f)

    // Trace the full trajectory from glideStart to its destination and verify smooth monotonic convergence
    val trajectoryPoints = CameraEngine.sampleAutofocusTrajectoryPoints(
      target = glideStart,
      steps = 20,
      totalDurationSeconds = 1.6f,
    )
    assertTrue(trajectoryPoints.size == 21)
    for (i in 1 until trajectoryPoints.size) {
      val prev = trajectoryPoints[i - 1]
      val curr = trajectoryPoints[i]
      // Monotonically advances along the gentle line toward (0.76, 0.72) without overshoot
      assertTrue(curr.first >= prev.first - 1e-4f && curr.first <= 0.76f + 1e-3f)
      assertTrue(curr.second >= prev.second - 1e-4f && curr.second <= 0.72f + 1e-3f)
    }
    val finalPoint = trajectoryPoints.last()
    assertEquals(0.76f, finalPoint.first, 0.03f)
    assertEquals(0.72f, finalPoint.second, 0.03f)

    // 5. Velocity & trajectory continuity on mid-flight target change:
    // Start at (0.40, 0.50) moving right with velocity (+0.32, 0.0), and redirect desired target straight down to (0.40, 0.82).
    // Because of velocity inertia, the next step continues forward in +X while curving downward in +Y.
    val movingRightTarget = CameraSmartFocusTarget(
      normX = 0.40f,
      normY = 0.50f,
      targetNormX = 0.80f,
      targetNormY = 0.50f,
      velocityX = 0.32f,
      velocityY = 0.0f,
      timestampMs = 2000L,
    )
    val curvedStep = CameraEngine.stepStickyAutofocusTrajectory(
      currentTarget = movingRightTarget,
      desiredX = 0.40f,
      desiredY = 0.82f,
      dtSeconds = 0.08f,
      timestampMs = 2080L,
    )
    assertTrue(curvedStep.normX > 0.405f) // Carried rightward by existing velocity trajectory
    assertTrue(curvedStep.normY > 0.502f) // Smoothly steering downward toward new desired target
    assertTrue(curvedStep.velocityX > 0f && curvedStep.velocityX < 0.32f)
    assertTrue(curvedStep.velocityY > 0f)

    // 6. Verify elliptical cornering arc at the start of movement followed by a straight line to the target,
    // higher allowed top speed, capped velocity gain per step, and smooth deceleration into the destination.
    val cornerPath = curvedStep.cornerPath
    assertNotNull(cornerPath)
    // True ellipse (semi-major axis a > semi-minor axis b > 0)
    assertTrue(cornerPath!!.semiMajorAxisA > cornerPath.semiMinorAxisB)
    assertTrue(cornerPath.semiMinorAxisB > 0f)
    assertTrue(cornerPath.isOnEllipticalArc)
    assertEquals(1.0f, cornerPath.evaluateEllipseEquation(curvedStep.clampedX, curvedStep.clampedY), 0.01f)

    // Step through the rest of the cornering trajectory from movingRightTarget to (0.40, 0.82)
    var simCorner = movingRightTarget
    var sawEllipticalArcPoints = 0
    var sawStraightLinePoints = 0
    for (stepIdx in 0 until 36) {
      val prevSpeed = simCorner.speedNormPerSec
      simCorner = CameraEngine.stepStickyAutofocusTrajectory(
        currentTarget = simCorner,
        desiredX = 0.40f,
        desiredY = 0.82f,
        dtSeconds = 0.04f,
        timestampMs = simCorner.timestampMs + 40L,
      )
      val activeCorner = simCorner.cornerPath
      // Velocity added to its own speed in any step is strictly capped by STICKY_AF_MAX_VELOCITY_ADD_NORM_PER_SEC
      val speedAdded = simCorner.speedNormPerSec - prevSpeed
      assertTrue(speedAdded <= STICKY_AF_MAX_VELOCITY_ADD_NORM_PER_SEC + 1e-4f)
      assertTrue(speedAdded <= STICKY_AF_MAX_ACCEL_NORM_PER_SEC_SQ * 0.04f + 1e-4f)

      if (activeCorner != null) {
        if (activeCorner.isOnEllipticalArc) {
          sawEllipticalArcPoints++
          assertEquals(1.0f, activeCorner.evaluateEllipseEquation(simCorner.clampedX, simCorner.clampedY), 0.01f)
        } else if (simCorner.distanceToDesiredTarget > 0.002f) {
          sawStraightLinePoints++
          assertEquals(0.0f, activeCorner.crossTrackDistanceToStraightLine(simCorner.clampedX, simCorner.clampedY), 1e-3f)
        }
      }
    }
    assertTrue("Path traces an elliptical arc at the start of movement", sawEllipticalArcPoints >= 2)
    assertTrue("Path moves in a straight line after the elliptical arc", sawStraightLinePoints >= 4)
    assertEquals(0.40f, simCorner.clampedX, 0.01f)
    assertEquals(0.82f, simCorner.clampedY, 0.01f)

    // 7. Long-distance traverse: strictly caps top speed at the reduced STICKY_AF_MAX_SPEED_NORM_PER_SEC (0.40f),
    // respects the per-step velocity-addition limit from rest, and smoothly decelerates as it reaches the target.
    assertEquals(0.40f, STICKY_AF_MAX_SPEED_NORM_PER_SEC, 0.001f)
    var longTraverse = CameraSmartFocusTarget(
      normX = 0.12f,
      normY = 0.14f,
      targetNormX = 0.88f,
      targetNormY = 0.86f,
      velocityX = 0f,
      velocityY = 0f,
      timestampMs = 3000L,
    )
    val speedHistory = mutableListOf<Float>()
    val distHistory = mutableListOf<Float>()
    for (stepIdx in 0 until 56) {
      val prevSpeed = longTraverse.speedNormPerSec
      longTraverse = CameraEngine.stepStickyAutofocusTrajectory(
        currentTarget = longTraverse,
        desiredX = 0.88f,
        desiredY = 0.86f,
        dtSeconds = 0.06f,
        timestampMs = longTraverse.timestampMs + 60L,
      )
      val newSpeed = longTraverse.speedNormPerSec
      assertTrue(newSpeed - prevSpeed <= STICKY_AF_MAX_VELOCITY_ADD_NORM_PER_SEC + 1e-4f)
      assertTrue(newSpeed <= STICKY_AF_MAX_SPEED_NORM_PER_SEC + 1e-4f)
      speedHistory.add(newSpeed)
      distHistory.add(longTraverse.distanceToDesiredTarget)
    }
    val peakSpeed = speedHistory.maxOrNull() ?: 0f
    val peakIndex = speedHistory.indexOfFirst { it == peakSpeed }
    assertTrue("Peak speed ($peakSpeed) stays within reduced 0.40f cap", peakSpeed in 0.35f..0.401f)
    assertTrue("peakIndex=$peakIndex, speedHistory=$speedHistory", peakIndex in 2..20)
    // After peak speed, smoothly decelerates monotonically all the way to the target
    for (i in (peakIndex + 1) until speedHistory.size) {
      assertTrue(
        "Speed smoothly decelerates on approach (${speedHistory[i]} <= ${speedHistory[i - 1]})",
        speedHistory[i] <= speedHistory[i - 1] + 1e-4f,
      )
      assertTrue(distHistory[i] <= distHistory[i - 1] + 1e-4f)
    }
    assertEquals(0.88f, longTraverse.clampedX, 0.01f)
    assertEquals(0.86f, longTraverse.clampedY, 0.01f)
    assertTrue(longTraverse.speedNormPerSec <= 0.03f)
  }

  @Test
  fun visionModeSmartAutofocus_continuesTrackingFallbackCandidatesWhenNoVisionTagsAreDetected() {
    val initialVisionResult = CameraEngine.buildVisionAnalysisResult(
      rawTags = listOf(
        CameraVisionTag(
          label = "Plant",
          confidence = 0.92f,
          index = 284,
          boundingBox = CameraVisionBoundingBox(0.18f, 0.20f, 0.48f, 0.50f),
        )
      ),
      analyzedAtMs = 1000L,
    )
    var focusTarget = CameraEngine.selectSmartAutofocusTargetFromVisionResult(
      result = initialVisionResult,
      previousTarget = null,
      timestampMs = 1000L,
    )
    assertNotNull(focusTarget)
    assertEquals(0.33f, focusTarget!!.normX, 0.01f)
    assertEquals(0.35f, focusTarget.normY, 0.01f)

    // Simulate Vision mode frames with ZERO >=80% Vision detections for > 3 seconds (past dropout hold),
    // while salient/unlabeled focusCandidates move toward (0.68, 0.64).
    val unlabeledSalientBox = CameraVisionBoundingBox(0.52f, 0.48f, 0.84f, 0.80f) // center (0.68, 0.64)
    for (frameIdx in 1..10) {
      val tMs = 1000L + frameIdx * 300L
      val emptyVisionResultWithFallback = CameraEngine.buildVisionAnalysisResult(
        rawTags = emptyList(),
        analyzedAtMs = tMs,
        focusCandidates = listOf(
          RawDetectedObjectForFocus(
            boundingBox = unlabeledSalientBox,
            trackingId = null,
            label = null,
            confidence = 0.80f,
          )
        ),
      )
      assertTrue(emptyVisionResultWithFallback.tags.isEmpty())
      val resolved = CameraEngine.selectSmartAutofocusTargetFromVisionResult(
        result = emptyVisionResultWithFallback,
        previousTarget = focusTarget,
        timestampMs = tMs,
      )
      assertNotNull("Autofocus reticle must keep working in Vision mode even with 0 Vision detections", resolved)
      // Merge asynchronously without snapping instantaneous position, then step at 60fps
      focusTarget = CameraEngine.mergeAsyncSmartFocusDetection(
        liveCurrentTarget = focusTarget,
        resolvedTarget = resolved,
        nowMs = tMs,
      )
      var stepClock = tMs
      repeat(18) {
        stepClock += 16L
        val stepped = CameraEngine.stepStickyAutofocusTrajectory(
          currentTarget = focusTarget!!,
          dtSeconds = 0.016f,
          timestampMs = stepClock,
        )
        assertTrue(stepped.speedNormPerSec <= STICKY_AF_MAX_SPEED_NORM_PER_SEC + 1e-4f)
        focusTarget = stepped
      }
    }

    assertNotNull(focusTarget)
    assertEquals(0.68f, focusTarget!!.clampedX, 0.02f)
    assertEquals(0.64f, focusTarget!!.clampedY, 0.02f)
  }

  @Test
  fun visionBoundingBoxes_withSameLabels_smoothlyMoveAndResizeIntoNewDetections() {
    val previousTags = listOf(
      CameraVisionTag(
        label = "Plant",
        confidence = 0.95f,
        index = 284,
        boundingBox = CameraVisionBoundingBox(0.10f, 0.12f, 0.50f, 0.52f),
      ),
      CameraVisionTag(
        label = "Flowerpot",
        confidence = 0.88f,
        index = 148,
        boundingBox = CameraVisionBoundingBox(0.20f, 0.56f, 0.60f, 0.86f),
      ),
    )

    // Next detection: "Plant" moves right/down and grows wider/taller; "Flowerpot" moves and shrinks;
    // "Leaf" is a brand-new label that was not in the previous detection.
    val nextTags = listOf(
      CameraVisionTag(
        label = "Flowerpot",
        confidence = 0.94f,
        index = 148,
        boundingBox = CameraVisionBoundingBox(0.36f, 0.60f, 0.68f, 0.84f),
      ),
      CameraVisionTag(
        label = "Plant",
        confidence = 0.91f,
        index = 284,
        boundingBox = CameraVisionBoundingBox(0.26f, 0.20f, 0.78f, 0.72f),
      ),
      CameraVisionTag(
        label = "Leaf",
        confidence = 0.86f,
        index = 211,
        boundingBox = CameraVisionBoundingBox(0.30f, 0.24f, 0.62f, 0.48f),
      ),
    )

    assertTrue(CameraEngine.hasMatchingVisionTagLabels(previousTags, nextTags))
    assertFalse(
      CameraEngine.hasMatchingVisionTagLabels(
        previousTags,
        listOf(CameraVisionTag("Laptop", 0.95f)),
      )
    )

    // At fraction = 0.0f, same-label boxes start at their previous detection's position and size,
    // while the new "Leaf" box starts immediately at its target position and size.
    val atStart = CameraEngine.interpolateVisionTags(
      previousTags = previousTags,
      targetTags = nextTags,
      fraction = 0.0f,
    )
    val startPlantBox = atStart.first { it.label == "Plant" }.boundingBox!!
    val startPotBox = atStart.first { it.label == "Flowerpot" }.boundingBox!!
    val startLeafBox = atStart.first { it.label == "Leaf" }.boundingBox!!
    assertEquals(0.10f, startPlantBox.left, 0.001f)
    assertEquals(0.12f, startPlantBox.top, 0.001f)
    assertEquals(0.50f, startPlantBox.right, 0.001f)
    assertEquals(0.52f, startPlantBox.bottom, 0.001f)
    assertEquals(0.20f, startPotBox.left, 0.001f)
    assertEquals(0.60f, startPotBox.right, 0.001f)
    assertEquals(0.30f, startLeafBox.left, 0.001f)
    assertEquals(0.62f, startLeafBox.right, 0.001f)

    // At fraction = 0.5f, "Plant" and "Flowerpot" have smoothly moved and resized halfway to their new boxes
    val atMid = CameraEngine.interpolateVisionTags(
      previousTags = previousTags,
      targetTags = nextTags,
      fraction = 0.5f,
    )
    val midPlantBox = atMid.first { it.label == "Plant" }.boundingBox!!
    assertEquals(0.18f, midPlantBox.left, 0.001f)
    assertEquals(0.16f, midPlantBox.top, 0.001f)
    assertEquals(0.64f, midPlantBox.right, 0.001f)
    assertEquals(0.62f, midPlantBox.bottom, 0.001f)
    assertEquals(0.46f, midPlantBox.width, 0.001f) // Resized halfway between width 0.40 and width 0.52
    assertEquals(0.46f, midPlantBox.height, 0.001f) // Resized halfway between height 0.40 and height 0.52

    // At fraction = 1.0f, all boxes have arrived at their new detection bounds
    val atEnd = CameraEngine.interpolateVisionTags(
      previousTags = previousTags,
      targetTags = nextTags,
      fraction = 1.0f,
    )
    val endPlantBox = atEnd.first { it.label == "Plant" }.boundingBox!!
    assertEquals(0.26f, endPlantBox.left, 0.001f)
    assertEquals(0.20f, endPlantBox.top, 0.001f)
    assertEquals(0.78f, endPlantBox.right, 0.001f)
    assertEquals(0.72f, endPlantBox.bottom, 0.001f)

    // Color indices remain stable for same-label boxes even when rank order swaps between detections
    val initialColors = CameraEngine.resolveStableVisionTagColorIndices(
      previousTags = emptyList(),
      currentTags = previousTags,
    )
    assertEquals(0, initialColors["plant"])
    assertEquals(1, initialColors["flowerpot"])

    val updatedColors = CameraEngine.resolveStableVisionTagColorIndices(
      previousTags = previousTags,
      currentTags = nextTags,
      previousColorIndices = initialColors,
    )
    assertEquals(0, updatedColors["plant"])
    assertEquals(1, updatedColors["flowerpot"])
    assertEquals(2, updatedColors["leaf"])
  }

  @Test
  fun stabilizeVisionTagsAcrossFrames_appliesMicroJitterDeadzoneEmaHysteresisAndDropoutCoasting() {
    val initialTag = CameraVisionTag(
      label = "Laptop",
      confidence = 0.88f,
      index = 174,
      boundingBox = CameraVisionBoundingBox(0.20f, 0.25f, 0.70f, 0.65f),
      trackingId = 11,
      consecutiveFrames = 1,
      missedFrames = 0,
    )
    val frame1Result = CameraEngine.buildVisionAnalysisResult(
      rawTags = listOf(initialTag),
      analyzedAtMs = 1000L,
    )

    // 1. Micro-jitter (< 1.2% edge delta) + confidence dip to 75% (within hysteresis hold >= 72%):
    // Bounding box holds rock-solid at the previous coordinates and stabilized confidence stays >= 80%.
    val frame2Raw = listOf(
      CameraVisionTag(
        label = "Laptop",
        confidence = 0.75f,
        index = 174,
        boundingBox = CameraVisionBoundingBox(0.205f, 0.254f, 0.706f, 0.645f),
        trackingId = 11,
      )
    )
    val stabilizedFrame2 = CameraEngine.stabilizeVisionTagsAcrossFrames(
      currentTags = frame2Raw,
      previousResult = frame1Result,
      confidenceThreshold = MIN_VISION_CONFIDENCE_THRESHOLD,
      analyzedAtMs = 1260L,
    )
    assertEquals(1, stabilizedFrame2.size)
    val tag2 = stabilizedFrame2.first()
    assertEquals(2, tag2.consecutiveFrames)
    assertEquals(0, tag2.missedFrames)
    assertTrue("Hysteresis holds confirmed tag >= 80%", tag2.confidence >= MIN_VISION_CONFIDENCE_THRESHOLD)
    assertEquals(0.20f, tag2.boundingBox!!.left, 0.001f)
    assertEquals(0.25f, tag2.boundingBox!!.top, 0.001f)
    assertEquals(0.70f, tag2.boundingBox!!.right, 0.001f)
    assertEquals(0.65f, tag2.boundingBox!!.bottom, 0.001f)

    val frame2Result = CameraEngine.buildVisionAnalysisResult(
      rawTags = stabilizedFrame2,
      analyzedAtMs = 1260L,
    )

    // 2. Real movement (> 1.2% deadzone): adaptive EMA smoothly moves the bounding box without a jarring jump
    val frame3Raw = listOf(
      CameraVisionTag(
        label = "Laptop",
        confidence = 0.90f,
        index = 174,
        boundingBox = CameraVisionBoundingBox(0.30f, 0.35f, 0.80f, 0.75f),
        trackingId = 11,
      )
    )
    val stabilizedFrame3 = CameraEngine.stabilizeVisionTagsAcrossFrames(
      currentTags = frame3Raw,
      previousResult = frame2Result,
      confidenceThreshold = MIN_VISION_CONFIDENCE_THRESHOLD,
      analyzedAtMs = 1520L,
    )
    val tag3 = stabilizedFrame3.first()
    assertEquals(3, tag3.consecutiveFrames)
    assertTrue(tag3.boundingBox!!.left > 0.23f && tag3.boundingBox!!.left < 0.29f)
    assertTrue(tag3.boundingBox!!.top > 0.28f && tag3.boundingBox!!.top < 0.34f)

    val frame3Result = CameraEngine.buildVisionAnalysisResult(
      rawTags = stabilizedFrame3,
      analyzedAtMs = 1520L,
    )

    // 3. Transient 1-2 frame dropout coasting: tag persists for 2 missed frames, then expires on frame 3
    val dropout1 = CameraEngine.stabilizeVisionTagsAcrossFrames(
      currentTags = emptyList(),
      previousResult = frame3Result,
      analyzedAtMs = 1780L,
    )
    assertEquals(1, dropout1.size)
    assertEquals(1, dropout1.first().missedFrames)
    val dropout1Result = CameraEngine.buildVisionAnalysisResult(rawTags = dropout1, analyzedAtMs = 1780L)

    val dropout2 = CameraEngine.stabilizeVisionTagsAcrossFrames(
      currentTags = emptyList(),
      previousResult = dropout1Result,
      analyzedAtMs = 2040L,
    )
    assertEquals(1, dropout2.size)
    assertEquals(2, dropout2.first().missedFrames)
    val dropout2Result = CameraEngine.buildVisionAnalysisResult(rawTags = dropout2, analyzedAtMs = 2040L)

    val dropout3 = CameraEngine.stabilizeVisionTagsAcrossFrames(
      currentTags = emptyList(),
      previousResult = dropout2Result,
      analyzedAtMs = 2300L,
    )
    assertTrue("Tag expires after exceeding max dropout hold frames", dropout3.isEmpty())
  }

  @Test
  fun contextualCropAndTrackingIdContinuity_balanceCropAspectAndPreserveTrackColors() {
    // 1. Contextual crop expands by 18% and balances elongated aspect ratio within frame bounds
    val narrowTallBox = CameraVisionBoundingBox(0.40f, 0.20f, 0.52f, 0.70f)
    val crop = CameraEngine.computeContextualCropBounds(
      normBox = narrowTallBox,
      frameWidth = 640,
      frameHeight = 640,
      paddingFraction = 0.18f,
      maxAspectRatio = 1.35f,
    )
    assertTrue(crop.left < (0.40f * 640).toInt())
    assertTrue(crop.right > (0.52f * 640).toInt())
    assertTrue(crop.top < (0.20f * 640).toInt())
    assertTrue(crop.bottom > (0.70f * 640).toInt())
    val aspect = crop.height.toFloat() / crop.width.toFloat()
    assertTrue("Elongated box crop is aspect-balanced ($aspect <= 1.38)", aspect <= 1.38f)

    // 2. TrackingId continuity preserves box morphing and color slot even when label refines ("Plant" -> "Houseplant")
    val prevTracked = listOf(
      CameraVisionTag(
        label = "Plant",
        confidence = 0.86f,
        boundingBox = CameraVisionBoundingBox(0.12f, 0.16f, 0.52f, 0.56f),
        trackingId = 42,
      )
    )
    val nextRefined = listOf(
      CameraVisionTag(
        label = "Houseplant",
        confidence = 0.92f,
        boundingBox = CameraVisionBoundingBox(0.24f, 0.24f, 0.64f, 0.64f),
        trackingId = 42,
      )
    )
    assertTrue(CameraEngine.hasMatchingVisionTagLabels(prevTracked, nextRefined))
    val morphedMid = CameraEngine.interpolateVisionTags(prevTracked, nextRefined, fraction = 0.5f)
    assertEquals(0.18f, morphedMid.first().boundingBox!!.left, 0.001f)

    val prevColors = mapOf("plant" to 3)
    val resolvedColors = CameraEngine.resolveStableVisionTagColorIndices(
      previousTags = prevTracked,
      currentTags = nextRefined,
      previousColorIndices = prevColors,
    )
    assertEquals(3, resolvedColors["houseplant"])
  }

  @Test
  fun selectStabilizedLiveOcrDocument_retainsCleanReadOverNoisyMotionBlurFrame() {
    val cleanFullDoc = CameraEngine.analyzeScannedDocumentText(
      rawText = "Hardware Store Receipt\nPrecision Screwdriver Set $18.50\nDigital Caliper 150mm $29.00\nTotal Paid: $47.50",
      scannedAtMs = 1000L,
    )
    val noisyPartialBlurFrame = CameraEngine.analyzeScannedDocumentText(
      rawText = "Hardware Store\nTotal",
      scannedAtMs = 1400L,
    )
    // Partial subset during hand motion within 2.5s hold window keeps the fuller clean scan
    val retained = CameraEngine.selectStabilizedLiveOcrDocument(
      previousDoc = cleanFullDoc,
      candidateDoc = noisyPartialBlurFrame,
      nowMs = 1400L,
    )
    assertEquals(cleanFullDoc.rawText, retained?.rawText)

    // Genuinely new document or fuller scan replaces the previous document immediately
    val fullerNewScan = CameraEngine.analyzeScannedDocumentText(
      rawText = "Product Roadmap Sync\nFinalize Q4 mobile release milestones\nReview camera OCR document scanner metrics\nSync recognized notes with offline board",
      scannedAtMs = 1800L,
    )
    val updated = CameraEngine.selectStabilizedLiveOcrDocument(
      previousDoc = cleanFullDoc,
      candidateDoc = fullerNewScan,
      nowMs = 1800L,
    )
    assertEquals(fullerNewScan.rawText, updated?.rawText)
  }

  @Test
  fun cameraWidget_resolvesPillBarModesAndPendingModeRequest() {
    CameraWidgets.clearInMemoryModeForTesting()
    val defaultState = CameraWidgets.resolveWidgetState(context = null)
    assertEquals(CameraCaptureMode.PHOTO, defaultState.activeMode)
    assertEquals(
      listOf(
        CameraCaptureMode.PHOTO,
        CameraCaptureMode.VIDEO,
        CameraCaptureMode.NOTE,
        CameraCaptureMode.VISION,
      ),
      defaultState.modes,
    )

    CameraWidgets.saveActiveCaptureMode(null, CameraCaptureMode.NOTE, refreshWidgets = false)
    val noteState = CameraWidgets.resolveWidgetState(context = null)
    assertEquals(CameraCaptureMode.NOTE, noteState.activeMode)

    CameraEngine.requestCaptureMode(CameraCaptureMode.VISION)
    val pending = CameraEngine.consumePendingCaptureModeRequest()
    assertEquals(CameraCaptureMode.VISION, pending?.mode)
    assertEquals(null, CameraEngine.consumePendingCaptureModeRequest())
  }

  @Test
  fun wifiAndMecardEscapes_unescapeDelimitersAndPreserveSsidAndPasswordSpaces() {
    val wifiRaw = """WIFI:S: My\;Cafe\:5G\\Guest ;T:WPA;P: s3cr3t\;p\:ss\\99\"ok\,! ;H:true;;"""
    val analyzedWifi = CameraEngine.analyzeScannedPayload(
      rawValue = wifiRaw,
      format = CameraBarcodeFormat.QR_CODE,
      scannedAtMs = 1000L,
    )
    assertEquals(CameraScanPayloadType.WIFI, analyzedWifi.payloadType)
    assertEquals(" My;Cafe:5G\\Guest ", analyzedWifi.fields["SSID"])
    assertEquals(" s3cr3t;p:ss\\99\"ok,! ", analyzedWifi.fields["Password"])
    assertEquals(" s3cr3t;p:ss\\99\"ok,! ", analyzedWifi.primaryCopyValue)
    assertEquals("WPA", analyzedWifi.fields["Security"])

    val mecardRaw = """MECARD:N:Doe\, Jane;ORG:Toolbox\; Labs\: R&D;TEL:tel:+1-555-0142;EMAIL:mailto:jane@toolbox.example.com;;"""
    val analyzedMecard = CameraEngine.analyzeScannedPayload(
      rawValue = mecardRaw,
      format = CameraBarcodeFormat.QR_CODE,
      scannedAtMs = 1100L,
    )
    assertEquals(CameraScanPayloadType.CONTACT, analyzedMecard.payloadType)
    assertEquals("Doe, Jane", analyzedMecard.fields["Name"])
    assertEquals("Toolbox; Labs: R&D", analyzedMecard.fields["Organization"])
    assertEquals("+1-555-0142", analyzedMecard.fields["Phone"])
    assertEquals("jane@toolbox.example.com", analyzedMecard.fields["Email"])
  }

  @Test
  fun parameterizedVcardAndVevent_unfoldContinuationLinesAndStripUriPrefixes() {
    val vcard = "BEGIN:VCARD\r\n" +
      "VERSION:3.0\r\n" +
      "FN;CHARSET=UTF-8:Dr. Elena\r\n" +
      "  Rostova\r\n" +
      "ORG;CHARSET=UTF-8:DeepMind;Applied Science\r\n" +
      "item1.TEL;TYPE=CELL;VALUE=uri:tel:+1-555-0199\r\n" +
      "EMAIL;TYPE=WORK:mailto:elena@example.com\r\n" +
      "END:VCARD"
    val contact = CameraEngine.analyzeScannedPayload(
      rawValue = vcard,
      format = CameraBarcodeFormat.QR_CODE,
      scannedAtMs = 2000L,
    )
    assertEquals(CameraScanPayloadType.CONTACT, contact.payloadType)
    assertEquals("Contact: Dr. Elena Rostova", contact.title)
    assertEquals("Dr. Elena Rostova", contact.fields["Name"])
    assertEquals("+1-555-0199", contact.fields["Phone"])
    assertEquals("elena@example.com", contact.fields["Email"])

    val vevent = "BEGIN:VCALENDAR\r\n" +
      "BEGIN:VEVENT\r\n" +
      "SUMMARY;LANGUAGE=en-US:Quarterly Design\r\n" +
      " \tReview\r\n" +
      "LOCATION;ALTREP=\"https://maps.example.com:8443/room\":Building 4\\, Room 201\r\n" +
      "END:VEVENT\r\n" +
      "END:VCALENDAR"
    val event = CameraEngine.analyzeScannedPayload(
      rawValue = vevent,
      format = CameraBarcodeFormat.QR_CODE,
      scannedAtMs = 2100L,
    )
    assertEquals(CameraScanPayloadType.CALENDAR, event.payloadType)
    assertEquals("Quarterly Design\tReview".replace("\t", "\t"), event.fields["Event"])
    assertEquals("Building 4, Room 201", event.fields["Location"])
  }

  @Test
  fun analyzeScannedPayload_detectsWebLinksAppLinksEmailsPhonesSmsAndEmbeddedEntities() {
    // 1. Bare web links without http(s)://
    val bareUrl = CameraEngine.analyzeScannedPayload("www.example.com/menu", CameraBarcodeFormat.QR_CODE, 100L)
    assertEquals(CameraScanPayloadType.URL, bareUrl.payloadType)
    assertEquals("https://www.example.com/menu", bareUrl.fields["URL"])
    assertEquals(CameraScanActionKind.OPEN_URL, bareUrl.primaryAction?.kind)
    assertEquals("https://www.example.com/menu", bareUrl.primaryAction?.targetUri)

    val bareDomain = CameraEngine.analyzeScannedPayload("docs.example.org/guide", CameraBarcodeFormat.QR_CODE, 101L)
    assertEquals(CameraScanPayloadType.URL, bareDomain.payloadType)
    assertEquals("https://docs.example.org/guide", bareDomain.primaryAction?.targetUri)

    // 2. Links to apps: Play Store, market://, intent://, custom scheme, universal app link
    val playStore = CameraEngine.analyzeScannedPayload(
      "https://play.google.com/store/apps/details?id=com.spotify.music",
      CameraBarcodeFormat.QR_CODE,
      102L,
    )
    assertEquals(CameraScanPayloadType.APP_LINK, playStore.payloadType)
    assertEquals("com.spotify.music", playStore.fields["Package"])
    assertEquals(CameraScanActionKind.OPEN_APP, playStore.primaryAction?.kind)
    assertEquals("Open in Play Store", playStore.primaryAction?.label)

    val marketLink = CameraEngine.analyzeScannedPayload(
      "market://details?id=org.mozilla.firefox",
      CameraBarcodeFormat.QR_CODE,
      103L,
    )
    assertEquals(CameraScanPayloadType.APP_LINK, marketLink.payloadType)
    assertEquals("org.mozilla.firefox", marketLink.primaryAction?.packageName)

    val intentLink = CameraEngine.analyzeScannedPayload(
      "intent://scan/#Intent;scheme=zxing;package=com.google.zxing.client.android;S.browser_fallback_url=https%3A%2F%2Fexample.com;end",
      CameraBarcodeFormat.QR_CODE,
      104L,
    )
    assertEquals(CameraScanPayloadType.APP_LINK, intentLink.payloadType)
    assertEquals("com.google.zxing.client.android", intentLink.primaryAction?.packageName)
    assertEquals("https://example.com", intentLink.primaryAction?.secondaryText)

    val customScheme = CameraEngine.analyzeScannedPayload(
      "otpauth://totp/Toolbox:alice@example.com?secret=JBSWY3DPEHPK3PXP",
      CameraBarcodeFormat.QR_CODE,
      105L,
    )
    assertEquals(CameraScanPayloadType.APP_LINK, customScheme.payloadType)
    assertEquals("Authenticator", customScheme.fields["App"])

    val universalSpotify = CameraEngine.analyzeScannedPayload(
      "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT",
      CameraBarcodeFormat.QR_CODE,
      106L,
    )
    assertEquals(CameraScanPayloadType.APP_LINK, universalSpotify.payloadType)
    assertEquals("Open in Spotify", universalSpotify.primaryAction?.label)
    assertEquals("com.spotify.music", universalSpotify.primaryAction?.packageName)

    // Dangerous schemes must never be classified as APP_LINK
    val jsPayload = CameraEngine.analyzeScannedPayload("javascript:alert(1)", CameraBarcodeFormat.QR_CODE, 107L)
    assertEquals(CameraScanPayloadType.TEXT, jsPayload.payloadType)
    val filePayload = CameraEngine.analyzeScannedPayload("file:///etc/passwd", CameraBarcodeFormat.QR_CODE, 108L)
    assertEquals(CameraScanPayloadType.TEXT, filePayload.payloadType)

    // 3. Bare email, mailto with subject/body, and MATMSG
    val bareEmail = CameraEngine.analyzeScannedPayload("support@toolbox.dev", CameraBarcodeFormat.QR_CODE, 109L)
    assertEquals(CameraScanPayloadType.EMAIL, bareEmail.payloadType)
    assertEquals("support@toolbox.dev", bareEmail.fields["Email"])
    assertEquals("mailto:support@toolbox.dev", bareEmail.primaryAction?.targetUri)

    val mailtoWithQuery = CameraEngine.analyzeScannedPayload(
      "mailto:alice@example.com?subject=Hello%20World&body=Quick%20note",
      CameraBarcodeFormat.QR_CODE,
      110L,
    )
    assertEquals(CameraScanPayloadType.EMAIL, mailtoWithQuery.payloadType)
    assertEquals("Hello World", mailtoWithQuery.fields["Subject"])
    assertEquals("Quick note", mailtoWithQuery.fields["Body"])
    assertTrue(mailtoWithQuery.primaryAction?.targetUri?.contains("subject=Hello%20World") == true)

    // 4. Bare phone numbers (and non-phone dates/IPs rejected)
    val barePhone = CameraEngine.analyzeScannedPayload("+1 (555) 123-4567", CameraBarcodeFormat.QR_CODE, 111L)
    assertEquals(CameraScanPayloadType.PHONE, barePhone.payloadType)
    assertEquals(CameraScanActionKind.DIAL_PHONE, barePhone.primaryAction?.kind)
    assertEquals("tel:+15551234567", barePhone.primaryAction?.targetUri)
    assertTrue(barePhone.detectedActions.any { it.kind == CameraScanActionKind.SEND_SMS })

    val isoDate = CameraEngine.analyzeScannedPayload("2026-12-08", CameraBarcodeFormat.QR_CODE, 112L)
    assertEquals(CameraScanPayloadType.TEXT, isoDate.payloadType)
    val ipAddr = CameraEngine.analyzeScannedPayload("192.168.1.1", CameraBarcodeFormat.QR_CODE, 113L)
    assertEquals(CameraScanPayloadType.TEXT, ipAddr.payloadType)

    // 5. SMS query syntax
    val smsQuery = CameraEngine.analyzeScannedPayload("sms:+15550199?body=On%20my%20way", CameraBarcodeFormat.QR_CODE, 114L)
    assertEquals(CameraScanPayloadType.SMS, smsQuery.payloadType)
    assertEquals("+15550199", smsQuery.fields["Recipient"])
    assertEquals("On my way", smsQuery.fields["Message"])
    assertEquals(CameraScanActionKind.SEND_SMS, smsQuery.primaryAction?.kind)
    assertEquals("On my way", smsQuery.primaryAction?.secondaryText)

    // 6. Plain text with embedded link, email, and phone number
    val mixedText = CameraEngine.analyzeScannedPayload(
      "Need help? Visit https://acme.example.com/help, email help@acme.example.com, or call +1-555-0199.",
      CameraBarcodeFormat.QR_CODE,
      115L,
    )
    assertEquals(CameraScanPayloadType.TEXT, mixedText.payloadType)
    assertTrue(mixedText.detectedActions.any { it.kind == CameraScanActionKind.OPEN_URL && it.targetUri == "https://acme.example.com/help" })
    assertTrue(mixedText.detectedActions.any { it.kind == CameraScanActionKind.SEND_EMAIL && it.value == "help@acme.example.com" })
    assertTrue(mixedText.detectedActions.any { it.kind == CameraScanActionKind.DIAL_PHONE && it.targetUri == "tel:+15550199" })
  }

  @Test
  fun upcEChecksum_codabarGuards_andValidateBarcodeInput_enforceSpecsAndPreventBlankPng() {
    // 1. UPC-E "04252614" expands to UPC-A stem "04210000526" with GS1 check digit 4
    assertTrue(CameraEngine.verifyLinearBarcodeChecksum("04252614"))
    assertTrue(CameraEngine.verifyLinearBarcodeChecksum("04252614", CameraBarcodeFormat.UPC_E))
    assertFalse(CameraEngine.verifyLinearBarcodeChecksum("04252610", CameraBarcodeFormat.UPC_E))
    assertEquals("04252614", CameraEngine.normalizeBarcodeInputForEncoding("425261", CameraBarcodeFormat.UPC_E))
    assertEquals("04252614", CameraEngine.normalizeBarcodeInputForEncoding("0425261", CameraBarcodeFormat.UPC_E))
    assertEquals("04252614", CameraEngine.normalizeBarcodeInputForEncoding("04252619", CameraBarcodeFormat.UPC_E))

    // 2. Codabar preserves valid A-D and T/N/*/E start/stop guards
    assertEquals("C12345D", CameraEngine.normalizeBarcodeInputForEncoding("C12345D", CameraBarcodeFormat.CODABAR))
    assertEquals("T9876*", CameraEngine.normalizeBarcodeInputForEncoding("t9876*", CameraBarcodeFormat.CODABAR))
    assertEquals("A40156B", CameraEngine.normalizeBarcodeInputForEncoding("40156", CameraBarcodeFormat.CODABAR))

    // 3. validateBarcodeInput accepts valid inputs and rejects invalid ones
    assertEquals(null, CameraEngine.validateBarcodeInput("04252614", CameraBarcodeFormat.UPC_E))
    assertEquals(null, CameraEngine.validateBarcodeInput("C12345D", CameraBarcodeFormat.CODABAR))
    assertNotNull(CameraEngine.validateBarcodeInput("   ", CameraBarcodeFormat.QR_CODE))
    assertNotNull(CameraEngine.validateBarcodeInput("🚀✨", CameraBarcodeFormat.DATA_MATRIX))
    assertNotNull(CameraEngine.validateBarcodeInput("Café-128", CameraBarcodeFormat.CODE_128))
    assertNotNull(CameraEngine.validateBarcodeInput("A".repeat(85), CameraBarcodeFormat.CODE_128))
    assertNotNull(CameraEngine.validateBarcodeInput("9780201379629", CameraBarcodeFormat.EAN_13))
    assertNotNull(CameraEngine.validateBarcodeInput("24252614", CameraBarcodeFormat.UPC_E))
    assertNotNull(CameraEngine.validateBarcodeInput("04252610", CameraBarcodeFormat.UPC_E))
    assertNotNull(CameraEngine.validateBarcodeInput("A12345E", CameraBarcodeFormat.CODABAR))

    // 4. saveBarcodeImageFile never writes a blank white PNG when encoding fails
    val invalidOut = File(tempDir, "should_not_exist.png")
    CameraEngine.saveBarcodeImageFile(
      outputFile = invalidOut,
      content = "🚀✨",
      format = CameraBarcodeFormat.DATA_MATRIX,
    )
    assertFalse(invalidOut.exists())
  }

  @Test
  fun autofocusNanAndZeroDtSafety_andFront270MeteringAndFallbackMoovAtom() {
    // 1. NaN / 0f safety in createManualFocusTarget, stepStickyAutofocusTrajectory, and computeSensorMeteringRegion
    val nanManual = CameraEngine.createManualFocusTarget(Float.NaN, Float.POSITIVE_INFINITY, timestampMs = 500L)
    assertTrue(nanManual.normX.isFinite() && nanManual.normY.isFinite())
    assertEquals(0.5f, nanManual.normX, 0.001f)
    assertEquals(0.5f, nanManual.normY, 0.001f)

    val corruptedTarget = CameraSmartFocusTarget(
      normX = Float.NaN,
      normY = Float.NaN,
      targetNormX = Float.NaN,
      targetNormY = Float.NaN,
      velocityX = Float.NaN,
      velocityY = Float.POSITIVE_INFINITY,
      timestampMs = 1000L,
    )
    val steppedZeroDt = CameraEngine.stepStickyAutofocusTrajectory(
      currentTarget = corruptedTarget,
      desiredX = 0.75f,
      desiredY = 0.25f,
      dtSeconds = 0f,
    )
    assertTrue(steppedZeroDt.normX.isFinite() && steppedZeroDt.normY.isFinite())
    assertTrue(steppedZeroDt.velocityX.isFinite() && steppedZeroDt.velocityY.isFinite())

    val steppedNanDt = CameraEngine.stepStickyAutofocusTrajectory(
      currentTarget = corruptedTarget,
      desiredX = Float.NaN,
      desiredY = Float.NaN,
      dtSeconds = Float.NaN,
      maxSpeedNormPerSec = 0f,
      maxVelocityAddNormPerSec = Float.NaN,
      maxAccelerationNormPerSecSq = 0f,
    )
    assertTrue(steppedNanDt.normX.isFinite() && steppedNanDt.normY.isFinite())
    assertTrue(steppedNanDt.velocityX.isFinite() && steppedNanDt.velocityY.isFinite())

    assertEquals(
      null,
      CameraEngine.computeSensorMeteringRegion(
        sensorWidth = 4000,
        sensorHeight = 3000,
        target = corruptedTarget,
      ),
    )

    // 2. Front camera 270° metering region does not double-flip when mirrorFront = true
    val leftTapTarget = CameraEngine.createManualFocusTarget(normX = 0.25f, normY = 0.20f, timestampMs = 1200L)
    val frontUnmirrored = CameraEngine.computeSensorMeteringRegion(
      sensorWidth = 4000,
      sensorHeight = 3000,
      target = leftTapTarget,
      sensorOrientationDegrees = 270,
      lensFacing = CameraLensFacing.FRONT,
      mirrorFront = false,
      zoom = 1.0f,
    )
    val frontMirroredPref = CameraEngine.computeSensorMeteringRegion(
      sensorWidth = 4000,
      sensorHeight = 3000,
      target = leftTapTarget,
      sensorOrientationDegrees = 270,
      lensFacing = CameraLensFacing.FRONT,
      mirrorFront = true,
      zoom = 1.0f,
    )
    assertNotNull(frontUnmirrored)
    assertNotNull(frontMirroredPref)
    assertEquals(frontUnmirrored, frontMirroredPref)
    // normX = 0.25 -> un-mirrored front = 0.75 -> sy = 0.75 * 3000 = 2250; normY = 0.20 -> sx = 0.80 * 4000 = 3200
    val centerX = (frontMirroredPref!!.left + frontMirroredPref.right) / 2
    val centerY = (frontMirroredPref.top + frontMirroredPref.bottom) / 2
    assertTrue(kotlin.math.abs(3200 - centerX) <= 20)
    assertTrue(kotlin.math.abs(2250 - centerY) <= 20)

    // 3. Fallback MP4 video file contains valid ISO-BMFF ftyp, moov (with mvhd & trak), and mdat boxes
    val fallbackMp4 = File(tempDir, "fallback_valid.mp4")
    CameraEngine.writeFallbackVideoFile(outputFile = fallbackMp4, durationMs = 3000L)
    val mp4Bytes = fallbackMp4.readBytes()
    val topLevelTypes = mutableListOf<String>()
    var offset = 0
    while (offset + 8 <= mp4Bytes.size) {
      val boxSize = java.nio.ByteBuffer.wrap(mp4Bytes, offset, 4).int
      val boxType = String(mp4Bytes, offset + 4, 4, Charsets.US_ASCII)
      assertTrue("Valid box size at offset $offset", boxSize >= 8 && offset + boxSize <= mp4Bytes.size)
      topLevelTypes.add(boxType)
      offset += boxSize
    }
    assertEquals(mp4Bytes.size, offset)
    assertTrue(topLevelTypes.containsAll(listOf("ftyp", "moov", "mdat")))
    val ascii = String(mp4Bytes, Charsets.ISO_8859_1)
    assertTrue(ascii.contains("mvhd") && ascii.contains("trak"))
  }

  @Test
  fun deviceOrientationSnappingAndIconRotation_handlesHysteresisAndShortestPath() {
    // Unknown (-1) preserves current snapped orientation
    assertEquals(90, CameraEngine.snapDeviceOrientationDegrees(-1, currentSnappedDegrees = 90))
    assertEquals(270, CameraEngine.snapDeviceOrientationDegrees(-1, currentSnappedDegrees = 270))

    // Hysteresis around 45° boundary: 55° stays at 0° when coming from 0°, 65° switches to 90°
    assertEquals(0, CameraEngine.snapDeviceOrientationDegrees(55, currentSnappedDegrees = 0))
    assertEquals(90, CameraEngine.snapDeviceOrientationDegrees(65, currentSnappedDegrees = 0))
    // Returning from 90°: 35° stays at 90°, 25° switches back to 0°
    assertEquals(90, CameraEngine.snapDeviceOrientationDegrees(35, currentSnappedDegrees = 90))
    assertEquals(0, CameraEngine.snapDeviceOrientationDegrees(25, currentSnappedDegrees = 90))

    // Cardinal orientations snap accurately
    assertEquals(180, CameraEngine.snapDeviceOrientationDegrees(182, currentSnappedDegrees = 0))
    assertEquals(270, CameraEngine.snapDeviceOrientationDegrees(268, currentSnappedDegrees = 0))

    // UI icon counter-rotation on portrait-locked overlay (displayRotation = 0)
    assertEquals(0, CameraEngine.computeUiIconRotationDegrees(0))
    assertEquals(270, CameraEngine.computeUiIconRotationDegrees(90))
    assertEquals(180, CameraEngine.computeUiIconRotationDegrees(180))
    assertEquals(90, CameraEngine.computeUiIconRotationDegrees(270))

    // Shortest-path unwrapped angle avoids 270° reverse spin across 0°/360°
    assertEquals(-90f, CameraEngine.computeShortestRotationTarget(0f, 270), 0.001f)
    assertEquals(0f, CameraEngine.computeShortestRotationTarget(-90f, 0), 0.001f)
    assertEquals(90f, CameraEngine.computeShortestRotationTarget(0f, 90), 0.001f)
    assertEquals(180f, CameraEngine.computeShortestRotationTarget(90f, 180), 0.001f)
    assertEquals(270f, CameraEngine.computeShortestRotationTarget(180f, 270), 0.001f)
    assertEquals(360f, CameraEngine.computeShortestRotationTarget(270f, 0), 0.001f)
  }

  @Test
  fun mediaCaptureOrientation_computesCorrectPhotoAndVideoOrientations() {
    // Preview capture rotation matches physical device orientation relative to portrait display
    assertEquals(0, CameraEngine.computePreviewCaptureRotationDegrees(0))
    assertEquals(90, CameraEngine.computePreviewCaptureRotationDegrees(90))
    assertEquals(180, CameraEngine.computePreviewCaptureRotationDegrees(180))
    assertEquals(270, CameraEngine.computePreviewCaptureRotationDegrees(270))

    // Back camera (sensorOrientation = 90): (sensor + device) % 360
    assertEquals(90, CameraEngine.computeSensorOutputOrientationDegrees(90, 0, CameraLensFacing.BACK))
    assertEquals(180, CameraEngine.computeSensorOutputOrientationDegrees(90, 90, CameraLensFacing.BACK))
    assertEquals(270, CameraEngine.computeSensorOutputOrientationDegrees(90, 180, CameraLensFacing.BACK))
    assertEquals(0, CameraEngine.computeSensorOutputOrientationDegrees(90, 270, CameraLensFacing.BACK))

    // Front camera (sensorOrientation = 270): (sensor - device + 360) % 360
    assertEquals(270, CameraEngine.computeSensorOutputOrientationDegrees(270, 0, CameraLensFacing.FRONT))
    assertEquals(180, CameraEngine.computeSensorOutputOrientationDegrees(270, 90, CameraLensFacing.FRONT))
    assertEquals(90, CameraEngine.computeSensorOutputOrientationDegrees(270, 180, CameraLensFacing.FRONT))
    assertEquals(0, CameraEngine.computeSensorOutputOrientationDegrees(270, 270, CameraLensFacing.FRONT))

    // Synthetic photo swaps width/height when captured in landscape (90° or 270°)
    val portraitPhoto = File(tempDir, "portrait_4_3.png")
    CameraEngine.captureSyntheticPhotoFile(
      outputFile = portraitPhoto,
      aspectRatio = CameraAspectRatio.RATIO_4_3,
      orientationDegrees = 0,
    )
    val landscapePhoto = File(tempDir, "landscape_4_3.png")
    CameraEngine.captureSyntheticPhotoFile(
      outputFile = landscapePhoto,
      aspectRatio = CameraAspectRatio.RATIO_4_3,
      orientationDegrees = 270,
    )
    fun readPngDims(file: File): Pair<Int, Int> {
      val bytes = file.readBytes()
      val buf = java.nio.ByteBuffer.wrap(bytes)
      val w = buf.getInt(16)
      val h = buf.getInt(20)
      return Pair(w, h)
    }
    val (pW, pH) = readPngDims(portraitPhoto)
    val (lW, lH) = readPngDims(landscapePhoto)
    assertTrue("Portrait 4:3 should have height > width ($pW x $pH)", pH > pW)
    assertTrue("Landscape 4:3 should have width > height ($lW x $lH)", lW > lH)
    assertEquals(pH, lW)
    assertEquals(pW, lH)

    // ISO-BMFF tkhd rotation matrix encodes 0°, 90°, 180°, 270° accurately
    val m0 = CameraEngine.isoBmffTrackRotationMatrix(0)
    val m90 = CameraEngine.isoBmffTrackRotationMatrix(90)
    val m180 = CameraEngine.isoBmffTrackRotationMatrix(180)
    val m270 = CameraEngine.isoBmffTrackRotationMatrix(270)
    assertEquals(0x00010000, m0[0])
    assertEquals(0x00010000, m0[4])
    assertEquals(0, m90[0])
    assertEquals(0x00010000, m90[1])
    assertEquals(0xFFFF0000.toInt(), m90[3])
    assertEquals(0xFFFF0000.toInt(), m180[0])
    assertEquals(0xFFFF0000.toInt(), m180[4])
    assertEquals(0, m270[0])
    assertEquals(0xFFFF0000.toInt(), m270[1])
    assertEquals(0x00010000, m270[3])

    // Fallback MP4 embeds the requested tkhd orientation matrix
    val orientedMp4 = File(tempDir, "oriented_270.mp4")
    val session = ActiveCameraVideoSession(outputFile = orientedMp4, orientationDegrees = 270)
    session.start()
    session.stop()
    val bytes = orientedMp4.readBytes()
    val tkhdIndex = String(bytes, Charsets.ISO_8859_1).indexOf("tkhd")
    assertTrue("tkhd box should be present", tkhdIndex > 0)
    // tkhd: 4 bytes type + 4 bytes version/flags + 36 bytes header fields before 3x3 matrix
    val matrixOffset = tkhdIndex + 4 + 4 + 36
    val buf = java.nio.ByteBuffer.wrap(bytes, matrixOffset, 36)
    val readMatrix = IntArray(9) { buf.int }
    assertEquals(m270.toList(), readMatrix.toList())
  }

  @Test
  fun smoothAutofocus_oneEuroFilter_hardwareThrottling_handoff_andYuvSelection() {
    // 1. One-Euro filter damps small stationary jitter while resetting cleanly on subject switch
    val base = CameraSmartFocusTarget(
      normX = 0.50f,
      normY = 0.50f,
      targetNormX = 0.50f,
      targetNormY = 0.50f,
      trackingId = 10,
      timestampMs = 1000L,
    )
    val (s1, f1) = CameraEngine.filterSmartAutofocusGoalWithOneEuro(null, base, nowMs = 1000L)
    assertEquals(0.50f, f1.clampedTargetX, 1e-4f)

    val jittered = base.copy(targetNormX = 0.53f, targetNormY = 0.48f, timestampMs = 1240L)
    val (s2, f2) = CameraEngine.filterSmartAutofocusGoalWithOneEuro(s1, jittered, nowMs = 1240L)
    // Filtered goal moves less than the raw 0.03f jitter step
    assertTrue("One-Euro should damp small jitter (${f2.clampedTargetX})", f2.clampedTargetX in 0.502f..0.528f)
    assertTrue("One-Euro should damp small Y jitter (${f2.clampedTargetY})", f2.clampedTargetY in 0.482f..0.498f)

    // Tracking ID switch resets the filter immediately to the new subject's goal
    val switched = base.copy(targetNormX = 0.78f, targetNormY = 0.66f, trackingId = 99, timestampMs = 1480L)
    val (_, fSwitched) = CameraEngine.filterSmartAutofocusGoalWithOneEuro(s2, switched, nowMs = 1480L)
    assertEquals(0.78f, fSwitched.clampedTargetX, 1e-4f)
    assertEquals(0.66f, fSwitched.clampedTargetY, 1e-4f)

    // 2. Manual -> Smart AF handoff seeds starting position from manual tap without losing smart destination
    val manual = CameraEngine.createManualFocusTarget(0.22f, 0.30f, timestampMs = 2000L)
    val smart = CameraSmartFocusTarget(
      normX = 0.70f,
      normY = 0.74f,
      targetNormX = 0.72f,
      targetNormY = 0.76f,
      velocityX = 0.15f,
      velocityY = 0.10f,
      timestampMs = 2000L,
    )
    val handedOff = CameraEngine.handoffManualToSmartFocus(manual, smart, nowMs = 9000L)
    assertNotNull(handedOff)
    assertEquals(0.22f, handedOff!!.clampedX, 1e-4f)
    assertEquals(0.30f, handedOff.clampedY, 1e-4f)
    assertEquals(0.72f, handedOff.clampedTargetX, 1e-4f)
    assertEquals(0.76f, handedOff.clampedTargetY, 1e-4f)
    assertEquals(0f, handedOff.speedNormPerSec, 1e-4f)

    // 3. Hardware Camera2 3A throttling suppresses 60/120 Hz mid-glide frames & sends destination
    val glideFrame1 = smart.copy(normX = 0.40f, normY = 0.40f, targetNormX = 0.72f, targetNormY = 0.76f)
    val glideFrame2 = smart.copy(normX = 0.41f, normY = 0.41f, targetNormX = 0.72f, targetNormY = 0.76f)
    assertTrue(CameraEngine.shouldUpdateHardwareAfRegion(null, glideFrame1, 0L, 1000L))
    assertFalse(
      "Mid-glide frames with same destination must not thrash Camera2 repeating requests",
      CameraEngine.shouldUpdateHardwareAfRegion(glideFrame1, glideFrame2, 1000L, 1016L),
    )
    val shiftedDest = glideFrame2.copy(targetNormX = 0.80f, targetNormY = 0.80f)
    assertFalse(
      "Destination shift within minIntervalMs is throttled",
      CameraEngine.shouldUpdateHardwareAfRegion(glideFrame1, shiftedDest, 1000L, 1300L),
    )
    assertFalse(
      "Continuous AF update is deferred while hardware AF is actively scanning within maxScanDeferralMs",
      CameraEngine.shouldUpdateHardwareAfRegion(
        glideFrame1,
        shiftedDest,
        1000L,
        1600L,
        isHardwareAfScanning = true,
      ),
    )
    assertTrue(
      "Continuous AF update fires once maxScanDeferralMs expires even if still scanning",
      CameraEngine.shouldUpdateHardwareAfRegion(
        glideFrame1,
        shiftedDest,
        1000L,
        2250L,
        isHardwareAfScanning = true,
      ),
    )
    assertFalse(
      "Continuous AF update is paused while device is panning fast",
      CameraEngine.shouldUpdateHardwareAfRegion(
        glideFrame1,
        shiftedDest,
        1000L,
        1600L,
        isDeviceMovingFast = true,
      ),
    )
    assertTrue(
      "Destination shift past minIntervalMs and minDeltaNorm triggers hardware AF update when settled",
      CameraEngine.shouldUpdateHardwareAfRegion(glideFrame1, shiftedDest, 1000L, 1520L),
    )
    assertTrue(
      "Clearing focusTarget back to null triggers hardware AF region reset",
      CameraEngine.shouldUpdateHardwareAfRegion(glideFrame1, null, 1000L, 1020L),
    )
    assertTrue(
      "Manual tap-to-focus always updates hardware AF immediately even if scanning or moving",
      CameraEngine.shouldUpdateHardwareAfRegion(
        glideFrame1,
        manual,
        1000L,
        1010L,
        isHardwareAfScanning = true,
        isDeviceMovingFast = true,
      ),
    )
    assertTrue(
      "Returning from manual override to Smart AF updates hardware AF immediately",
      CameraEngine.shouldUpdateHardwareAfRegion(manual, glideFrame1, 1010L, 1020L),
    )

    val hwTarget = CameraEngine.buildHardwareAfMeteringTarget(glideFrame1)
    assertEquals(0.72f, hwTarget.clampedX, 1e-4f)
    assertEquals(0.76f, hwTarget.clampedY, 1e-4f)

    // 4. Smooth hardware AF mode prefers CONTINUOUS_PICTURE for still modes, CONTINUOUS_VIDEO for VIDEO, AUTO for manual
    val modes = intArrayOf(
      android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_AUTO,
      android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
      android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
    )
    assertEquals(
      android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
      CameraEngine.selectSmoothHardwareAfMode(modes, CameraCaptureMode.PHOTO, isManualOverride = false),
    )
    assertEquals(
      android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO,
      CameraEngine.selectSmoothHardwareAfMode(modes, CameraCaptureMode.VIDEO, isManualOverride = false),
    )
    assertEquals(
      android.hardware.camera2.CaptureRequest.CONTROL_AF_MODE_AUTO,
      CameraEngine.selectSmoothHardwareAfMode(modes, CameraCaptureMode.PHOTO, isManualOverride = true),
    )

    // 4b. Multi-frame switch debounce resists single-frame challenger flicker and commits on consecutive frames
    val lockedSubject = base.copy(targetNormX = 0.28f, targetNormY = 0.50f, trackingId = 10, timestampMs = 3000L)
    val challenger = base.copy(targetNormX = 0.78f, targetNormY = 0.52f, trackingId = 77, timestampMs = 3240L)
    val (deb1, res1) = CameraEngine.debounceSmartAutofocusTargetSwitch(
      currentTarget = lockedSubject,
      candidateTarget = challenger,
      debounceState = null,
      nowMs = 3240L,
    )
    assertNotNull("First challenger frame should be held in debounce state", deb1)
    assertEquals(lockedSubject, res1)
    val (deb2, res2) = CameraEngine.debounceSmartAutofocusTargetSwitch(
      currentTarget = lockedSubject,
      candidateTarget = challenger.copy(timestampMs = 3480L),
      debounceState = deb1,
      nowMs = 3480L,
    )
    assertEquals("Second consecutive challenger frame commits the switch and clears debounce state", null, deb2)
    assertEquals(77, res2.trackingId)

    // 4c. Aspect-ratio center-crop mapping pulls off-center taps inward along cropped axis
    val edgeManual = CameraEngine.createManualFocusTarget(0.90f, 0.50f, timestampMs = 4000L)
    val uncroppedRegion = CameraEngine.computeSensorMeteringRegion(
      sensorWidth = 4000,
      sensorHeight = 3000,
      target = edgeManual,
      sensorOrientationDegrees = 90,
    )
    val cropped16x9Region = CameraEngine.computeSensorMeteringRegion(
      sensorWidth = 4000,
      sensorHeight = 3000,
      target = edgeManual,
      sensorOrientationDegrees = 90,
      viewWidth = 1080,
      viewHeight = 1920,
      previewWidth = 1440,
      previewHeight = 1080,
    )
    assertNotNull(uncroppedRegion)
    assertNotNull(cropped16x9Region)
    // In 90° sensor orientation, viewfinder X maps to inverted sensor Y; cropping horizontally pulls tap closer to sensor center Y (1500)
    val uncroppedCenterY = (uncroppedRegion!!.top + uncroppedRegion.bottom) / 2
    val croppedCenterY = (cropped16x9Region!!.top + cropped16x9Region.bottom) / 2
    assertTrue(
      "Center-cropped 16:9 viewfinder X=0.90 should map closer to sensor center Y than uncropped 4:3 ($croppedCenterY > $uncroppedCenterY)",
      croppedCenterY > uncroppedCenterY,
    )

    // 5. Background ImageReader YUV size selector picks lightweight ~360px aspect-matched stream
    val yuvSizes = listOf(Pair(1920, 1080), Pair(1280, 960), Pair(640, 480), Pair(320, 240), Pair(176, 144))
    val chosenYuv = CameraEngine.selectOptimalAnalysisYuvSize(yuvSizes, Pair(1440, 1080), maxEdgePx = 360)
    assertEquals(Pair(320, 240), chosenYuv)
  }

  @Test
  fun adaptiveOcrHelpers_scoringSkewSharpnessAndEnhancement_behaveAccurately() {
    // 1. OCR quality scoring ranks crisp text > blurry partial > symbol noise > blank
    val blankScore = CameraEngine.scoreOcrCandidate("   ", 0, 0.9f)
    val noiseScore = CameraEngine.scoreOcrCandidate("| / ~ ; ;; !", 5, 0.4f)
    val partialScore = CameraEngine.scoreOcrCandidate("Rec pt 12", 3, 0.55f)
    val crispScore = CameraEngine.scoreOcrCandidate("Receipt Total $12.50 Paid", 4, 0.94f)
    assertEquals(0f, blankScore, 1e-4f)
    assertTrue("Partial text ($partialScore) should beat symbol noise ($noiseScore)", partialScore > noiseScore)
    assertTrue("Crisp text ($crispScore) should beat blurry partial ($partialScore)", crispScore > partialScore)

    // 2. Dominant line skew angle ignores near-horizontal lines and computes median tilt
    assertEquals(null, CameraEngine.computeDominantLineSkewDegrees(listOf(-2.0f, 0.5f, 3.1f, -4.0f)))
    assertEquals(null, CameraEngine.computeDominantLineSkewDegrees(listOf(89f, -90f, Float.NaN)))
    val skew = CameraEngine.computeDominantLineSkewDegrees(listOf(14.0f, 18.0f, 22.0f, 1.0f))
    assertNotNull(skew)
    assertEquals(18.0f, skew!!, 0.01f)

    // 3. Sharpness estimator distinguishes sharp edges from blurred/flat images
    val w = 32
    val h = 32
    val flatPixels = IntArray(w * h) { 0xFF808080.toInt() }
    val sharpPixels = IntArray(w * h) { idx ->
      val x = idx % w
      val y = idx / w
      if ((x / 4 + y / 4) % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF101010.toInt()
    }
    // Simple 3x3 box-blurred version of sharpPixels
    val blurredPixels = IntArray(w * h) { idx ->
      val x = idx % w
      val y = idx / w
      var sum = 0
      var cnt = 0
      for (dy in -2..2) {
        for (dx in -2..2) {
          val nx = (x + dx).coerceIn(0, w - 1)
          val ny = (y + dy).coerceIn(0, h - 1)
          sum += sharpPixels[ny * w + nx] and 0xFF
          cnt++
        }
      }
      val v = sum / cnt
      (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    val flatSharpness = CameraEngine.estimateImageSharpnessFromPixels(flatPixels, w, h)
    val blurSharpness = CameraEngine.estimateImageSharpnessFromPixels(blurredPixels, w, h)
    val crispSharpness = CameraEngine.estimateImageSharpnessFromPixels(sharpPixels, w, h)
    assertEquals(0f, flatSharpness, 1e-3f)
    assertTrue("Crisp ($crispSharpness) must exceed blurred ($blurSharpness)", crispSharpness > blurSharpness * 2f)

    // 4. enhancePixelsForOcr expands low-contrast range and sharpens edges
    val lowContrast = IntArray(w * h) { idx ->
      val x = idx % w
      val v = if (x < w / 2) 110 else 145
      (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    }
    val enhanced = CameraEngine.enhancePixelsForOcr(lowContrast, w, h, sharpenStrength = 1.35f)
    val minOut = enhanced.minOf { it and 0xFF }
    val maxOut = enhanced.maxOf { it and 0xFF }
    assertTrue("Enhanced low-contrast pixels should span wide dynamic range ($minOut..$maxOut)", maxOut - minOut >= 200)
  }

  @Test
  fun adaptiveMultiPassOcr_handlesFastPathDeskewBlurCardinalAndDiagonalRecovery() = kotlinx.coroutines.test.runTest {
    fun makeCandidate(
      text: String,
      conf: Float? = 0.90f,
      skew: Float? = null,
    ): CameraEngine.OcrPassCandidate {
      val doc = CameraEngine.analyzeScannedDocumentText(rawText = text, scannedAtMs = 1000L)
      return CameraEngine.OcrPassCandidate(
        document = doc,
        avgConfidence = conf,
        medianLineAngleDeg = skew,
        score = CameraEngine.scoreOcrCandidate(doc.rawText, doc.wordCount, conf),
      )
    }

    // 1. Crisp, straight, high-confidence Pass 1 exits immediately (no extra passes)
    var extraCalls = 0
    val fastResult = CameraEngine.runAdaptiveOcrPasses(
      mode = OcrRecognitionMode.ADAPTIVE_FULL,
      estimatedSharpness = 350f,
      runBasePass = { makeCandidate("Meeting Agenda Monday Morning Notes", conf = 0.95f, skew = null) },
      runCardinalPass = { extraCalls++; null },
      runDeskewPass = { _, _ -> extraCalls++; null },
      runEnhancedPass = { extraCalls++; null },
    )
    assertNotNull(fastResult)
    assertEquals(0, extraCalls)

    // 2. Tilted Pass 1 triggers auto-deskew at -skewDeg and selects the cleaner deskewed read
    val deskewAnglesCalled = mutableListOf<Pair<Float, Boolean>>()
    val deskewResult = CameraEngine.runAdaptiveOcrPasses(
      mode = OcrRecognitionMode.ADAPTIVE_FULL,
      estimatedSharpness = 260f,
      runBasePass = { makeCandidate("Tlt d txt", conf = 0.62f, skew = 19.5f) },
      runCardinalPass = { null },
      runDeskewPass = { deg, enh ->
        deskewAnglesCalled.add(deg to enh)
        if (!enh && kotlin.math.abs(deg + 19.5f) < 0.1f) {
          makeCandidate("Tilted document text recovered cleanly", conf = 0.93f, skew = null)
        } else {
          null
        }
      },
      runEnhancedPass = { null },
    )
    assertNotNull(deskewResult)
    assertTrue(deskewAnglesCalled.any { kotlin.math.abs(it.first + 19.5f) < 0.1f && !it.second })
    assertEquals("Tilted document text recovered cleanly", deskewResult!!.document.rawText)

    // 3. Blurry / low-confidence Pass 1 triggers contrast+sharpen enhancement pass
    var enhancedCalled = false
    val blurResult = CameraEngine.runAdaptiveOcrPasses(
      mode = OcrRecognitionMode.ADAPTIVE_FULL,
      estimatedSharpness = 35f,
      runBasePass = { makeCandidate("Blry", conf = 0.45f, skew = null) },
      runCardinalPass = { null },
      runDeskewPass = { _, _ -> null },
      runEnhancedPass = {
        enhancedCalled = true
        makeCandidate("Blurry receipt total $42.80 thank you", conf = 0.89f, skew = null)
      },
    )
    assertTrue(enhancedCalled)
    assertEquals("Blurry receipt total $42.80 thank you", blurResult!!.document.rawText)

    // 4. Sideways (90° rotated) image recovers via cardinal pass and stops early once strong
    val cardinalDeltasTried = mutableListOf<Int>()
    val rotatedResult = CameraEngine.runAdaptiveOcrPasses(
      mode = OcrRecognitionMode.ADAPTIVE_FULL,
      estimatedSharpness = 220f,
      runBasePass = { null },
      runCardinalPass = { delta ->
        cardinalDeltasTried.add(delta)
        if (delta == 90) {
          makeCandidate("Invoice #8841 Subtotal $120.00 Paid", conf = 0.92f, skew = null)
        } else {
          null
        }
      },
      runDeskewPass = { _, _ -> null },
      runEnhancedPass = { null },
    )
    assertEquals(listOf(90), cardinalDeltasTried)
    assertEquals("Invoice #8841 Subtotal $120.00 Paid", rotatedResult!!.document.rawText)

    // 5. Heavily tilted text missed at all cardinal angles recovers via diagonal ±25° probes
    val probedAngles = mutableListOf<Float>()
    val diagonalResult = CameraEngine.runAdaptiveOcrPasses(
      mode = OcrRecognitionMode.ADAPTIVE_FULL,
      estimatedSharpness = 180f,
      runBasePass = { null },
      runCardinalPass = { null },
      runDeskewPass = { deg, enh ->
        if (enh) probedAngles.add(deg)
        if (enh && kotlin.math.abs(deg - 25f) < 0.1f) {
          makeCandidate("CAUTION WET FLOOR SIGN", conf = 0.88f, skew = null)
        } else {
          null
        }
      },
      runEnhancedPass = { null },
    )
    assertTrue(probedAngles.contains(-25f) && probedAngles.contains(25f))
    assertEquals("CAUTION WET FLOOR SIGN", diagonalResult!!.document.rawText)

    // 6. LIVE_FAST skips expensive cardinal & diagonal sweeps
    var liveCardinalCalls = 0
    CameraEngine.runAdaptiveOcrPasses(
      mode = OcrRecognitionMode.LIVE_FAST,
      estimatedSharpness = 180f,
      runBasePass = { null },
      runCardinalPass = { liveCardinalCalls++; null },
      runDeskewPass = { _, _ -> liveCardinalCalls++; null },
      runEnhancedPass = { null },
    )
    assertEquals(0, liveCardinalCalls)
  }

  @Test
  fun visionLabelPlacements_rotateAndStayNonOverlappingWhenDeviceHeldHorizontally() {
    val tags = listOf(
      CameraVisionTag("Monitor", 0.92f, boundingBox = CameraVisionBoundingBox(0.18f, 0.20f, 0.80f, 0.62f)),
      CameraVisionTag("Screen", 0.86f, boundingBox = CameraVisionBoundingBox(0.20f, 0.22f, 0.72f, 0.54f)),
      CameraVisionTag("Keyboard", 0.81f, boundingBox = CameraVisionBoundingBox(0.20f, 0.22f, 0.68f, 0.50f)),
    )

    // 90° (device turned 90° CCW): visual height > visual width, starts from TOP_RIGHT (user's top-left)
    val rot90 = CameraEngine.computeNonOverlappingVisionLabelPlacements(
      tags = tags,
      stageWidthPx = 420f,
      usableTopPx = 80f,
      usableBottomPx = 640f,
      labelRotationDegrees = 90,
    )
    assertEquals(3, rot90.size)
    assertEquals(CameraVisionLabelCorner.TOP_RIGHT, rot90.first().corner)
    rot90.forEach { p ->
      assertTrue("At 90° visual height (${p.heightPx}) must exceed visual width (${p.widthPx})", p.heightPx > p.widthPx)
      assertTrue(p.leftPx >= 12f && p.rightPx <= 408f)
      assertTrue(p.topPx >= 80f && p.bottomPx <= 640f)
    }
    for (i in rot90.indices) {
      for (j in i + 1 until rot90.size) {
        assertFalse(rot90[i].overlapsWith(rot90[j], paddingPx = 2f))
      }
    }

    // 270° (device turned 90° CW): visual height > visual width, starts from BOTTOM_LEFT (user's top-left)
    val rot270 = CameraEngine.computeNonOverlappingVisionLabelPlacements(
      tags = tags,
      stageWidthPx = 420f,
      usableTopPx = 80f,
      usableBottomPx = 640f,
      labelRotationDegrees = 270,
    )
    assertEquals(3, rot270.size)
    assertEquals(CameraVisionLabelCorner.BOTTOM_LEFT, rot270.first().corner)
    rot270.forEach { p ->
      assertTrue("At 270° visual height (${p.heightPx}) must exceed visual width (${p.widthPx})", p.heightPx > p.widthPx)
      assertTrue(p.leftPx >= 12f && p.rightPx <= 408f)
      assertTrue(p.topPx >= 80f && p.bottomPx <= 640f)
    }
    for (i in rot270.indices) {
      for (j in i + 1 until rot270.size) {
        assertFalse(rot270[i].overlapsWith(rot270[j], paddingPx = 2f))
      }
    }

    // 180° (upside down): visual width > visual height, starts from BOTTOM_RIGHT (user's top-left)
    val rot180 = CameraEngine.computeNonOverlappingVisionLabelPlacements(
      tags = tags,
      stageWidthPx = 420f,
      usableTopPx = 80f,
      usableBottomPx = 640f,
      labelRotationDegrees = 180,
    )
    assertEquals(3, rot180.size)
    assertEquals(CameraVisionLabelCorner.BOTTOM_RIGHT, rot180.first().corner)
    rot180.forEach { p ->
      assertTrue(p.widthPx > p.heightPx)
    }
  }

  @Test
  fun focusReticleColorPillPlacement_orbitsToPhysicalBottomAndClampsToStage() {
    val cx = 200f
    val cy = 300f
    val radius = 32f
    val gap = 6f
    val pillW = 86f
    val pillH = 28f
    val stageW = 400f
    val stageH = 600f
    val margin = 8f
    val expectedOrbit = radius + gap + pillH * 0.5f

    // Portrait (0°): below reticle ring
    val portrait = CameraEngine.computeFocusReticleColorPillPlacement(
      cx, cy, radius, gap, pillW, pillH, stageW, stageH, margin, rotationDegrees = 0f,
    )
    assertEquals(cx, portrait.centerXPx, 0.5f)
    assertEquals(cy + expectedOrbit, portrait.centerYPx, 0.5f)
    assertEquals(pillW, portrait.visualWidthPx, 0.5f)
    assertEquals(pillH, portrait.visualHeightPx, 0.5f)

    // Horizontal (+90°, device turned 90° CCW): physical bottom is screen left
    val landscapeCcw = CameraEngine.computeFocusReticleColorPillPlacement(
      cx, cy, radius, gap, pillW, pillH, stageW, stageH, margin, rotationDegrees = 90f,
    )
    assertEquals(cx - expectedOrbit, landscapeCcw.centerXPx, 0.5f)
    assertEquals(cy, landscapeCcw.centerYPx, 0.5f)
    assertEquals(pillH, landscapeCcw.visualWidthPx, 0.5f)
    assertEquals(pillW, landscapeCcw.visualHeightPx, 0.5f)

    // Horizontal (-90° / 270°, device turned 90° CW): physical bottom is screen right
    val landscapeCw = CameraEngine.computeFocusReticleColorPillPlacement(
      cx, cy, radius, gap, pillW, pillH, stageW, stageH, margin, rotationDegrees = -90f,
    )
    assertEquals(cx + expectedOrbit, landscapeCw.centerXPx, 0.5f)
    assertEquals(cy, landscapeCw.centerYPx, 0.5f)
    assertEquals(pillH, landscapeCw.visualWidthPx, 0.5f)
    assertEquals(pillW, landscapeCw.visualHeightPx, 0.5f)

    // Upside down (180°): physical bottom is screen top
    val upsideDown = CameraEngine.computeFocusReticleColorPillPlacement(
      cx, cy, radius, gap, pillW, pillH, stageW, stageH, margin, rotationDegrees = 180f,
    )
    assertEquals(cx, upsideDown.centerXPx, 0.5f)
    assertEquals(cy - expectedOrbit, upsideDown.centerYPx, 0.5f)

    // Edge clamping near left border when rotated +90°
    val clampedLeft = CameraEngine.computeFocusReticleColorPillPlacement(
      centerXPx = 20f,
      centerYPx = cy,
      reticleRadiusPx = radius,
      gapPx = gap,
      pillWidthPx = pillW,
      pillHeightPx = pillH,
      stageWidthPx = stageW,
      stageHeightPx = stageH,
      edgeMarginPx = margin,
      rotationDegrees = 90f,
    )
    assertTrue(clampedLeft.centerXPx - clampedLeft.visualWidthPx * 0.5f >= margin - 0.1f)
  }

  @Test
  fun multiLensZoom_resolvesRange_switchesLensesWithHysteresis_andTargetsLogicalOrStandaloneSessions() {
    val catalog = CameraEngine.buildSystemCameraCatalog(
      listOf(
        // Logical primary 1x Wide Back camera (~26mm eq, zoomRatioRange 0.6f..10.0f)
        RawCameraCharacteristicsInfo(
          cameraId = "0",
          openCameraId = "0",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 4.62f,
          sensorWidthMm = 6.4f,
          sensorHeightMm = 4.8f,
          aperture = 1.8f,
          hasFlash = true,
          isLogicalMultiCamera = true,
          zoomRatioRangeLower = 0.6f,
          zoomRatioRangeUpper = 10.0f,
          backedPhysicalCameraIds = setOf("2", "3"),
        ),
        // Hidden physical 0.6x Ultra-Wide Back camera (~15.6mm -> 16mm / 26mm ≈ 0.6x)
        RawCameraCharacteristicsInfo(
          cameraId = "2",
          openCameraId = "0",
          physicalCameraId = "2",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 2.1f,
          sensorWidthMm = 4.8f,
          sensorHeightMm = 3.6f,
          aperture = 2.2f,
        ),
        // Hidden physical 2.9x Telephoto Back camera (~75mm / 26mm ≈ 2.9x)
        RawCameraCharacteristicsInfo(
          cameraId = "3",
          openCameraId = "0",
          physicalCameraId = "3",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 10.0f,
          sensorWidthMm = 4.8f,
          sensorHeightMm = 3.6f,
          aperture = 2.8f,
        ),
        // Standalone 1x Macro Back camera (excluded from auto-zoom switching)
        RawCameraCharacteristicsInfo(
          cameraId = "4",
          openCameraId = "4",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 4.62f,
          sensorWidthMm = 6.4f,
          sensorHeightMm = 4.8f,
          minFocusDistanceDiopters = 22.0f,
        ),
        // Front camera
        RawCameraCharacteristicsInfo(
          cameraId = "1",
          openCameraId = "1",
          lensFacing = CameraLensFacing.FRONT,
          focalLengthMm = 3.2f,
          sensorWidthMm = 4.0f,
          sensorHeightMm = 3.0f,
        ),
      )
    )

    val ultra = catalog.first { it.cameraId == "2" }
    val wide = catalog.first { it.cameraId == "0" }
    val tele = catalog.first { it.cameraId == "3" }
    val macro = catalog.first { it.cameraId == "4" }
    val front = catalog.first { it.cameraId == "1" }

    assertEquals(0.6f, ultra.opticalZoomFactor, 0.01f)
    assertEquals(1.0f, wide.opticalZoomFactor, 0.01f)
    assertEquals(2.9f, tele.opticalZoomFactor, 0.01f)
    assertEquals("0.6x", CameraEngine.formatZoomLabel(0.6f))
    assertEquals("2.9x", CameraEngine.formatZoomLabel(2.9f))

    // Auto-zoom ladder includes Ultra, Wide, Tele in ascending optical order and excludes Macro
    val autoBack = CameraEngine.getAutoZoomCamerasForFacing(catalog, CameraLensFacing.BACK)
    assertEquals(listOf("2", "0", "3"), autoBack.map { it.cameraId })

    // Unified zoom range spans 0.6x..8.0x on Back, 1.0x..8.0x on Front, and 1.0x..8.0x when Macro is pinned
    assertEquals(Pair(0.6f, 8.0f), CameraEngine.resolveZoomRangeForFacing(catalog, CameraLensFacing.BACK, activeCamera = wide))
    assertEquals(Pair(1.0f, 8.0f), CameraEngine.resolveZoomRangeForFacing(catalog, CameraLensFacing.FRONT, activeCamera = front))
    assertEquals(Pair(1.0f, 8.0f), CameraEngine.resolveZoomRangeForFacing(catalog, CameraLensFacing.BACK, activeCamera = macro))

    // Tier 1 (API 30+ logical multi-camera): Ultra, Wide, and Tele share a single logical session ("0", null)
    val ultraTargetApi30 = CameraEngine.resolveHardwareSessionTarget(ultra, catalog, isApi30Plus = true)
    val wideTargetApi30 = CameraEngine.resolveHardwareSessionTarget(wide, catalog, isApi30Plus = true)
    val teleTargetApi30 = CameraEngine.resolveHardwareSessionTarget(tele, catalog, isApi30Plus = true)
    assertTrue(ultraTargetApi30.isSeamlessLogicalStream)
    assertEquals("0", ultraTargetApi30.openCameraId)
    assertEquals(null, ultraTargetApi30.pinnedPhysicalCameraId)
    assertEquals(ultraTargetApi30, wideTargetApi30)
    assertEquals(wideTargetApi30, teleTargetApi30)
    assertTrue(CameraEngine.usesSameCaptureSession(ultra, tele, catalog, isApi30Plus = true))
    assertEquals(0.6f, CameraEngine.computeSensorTargetZoom(0.6f, ultraTargetApi30.activeSensorOpticalZoom, isSeamlessLogicalStream = true), 0.001f)
    assertEquals(1.0f, CameraEngine.computeResidualDigitalZoom(0.6f, 0.6f), 0.001f)

    // Tier 2 (Pre-API 30 / standalone sessions): pins physical cameras and scales sensor zoom relative to opticalZoomFactor
    val ultraTargetLegacy = CameraEngine.resolveHardwareSessionTarget(ultra, catalog, isApi30Plus = false)
    val teleTargetLegacy = CameraEngine.resolveHardwareSessionTarget(tele, catalog, isApi30Plus = false)
    assertFalse(ultraTargetLegacy.isSeamlessLogicalStream)
    assertEquals("2", ultraTargetLegacy.pinnedPhysicalCameraId)
    assertEquals(0.6f, ultraTargetLegacy.activeSensorOpticalZoom, 0.01f)
    assertEquals(1.5f, CameraEngine.computeSensorTargetZoom(0.9f, ultraTargetLegacy.activeSensorOpticalZoom, isSeamlessLogicalStream = false), 0.001f)
    assertEquals(2.0f, CameraEngine.computeSensorTargetZoom(5.8f, teleTargetLegacy.activeSensorOpticalZoom, isSeamlessLogicalStream = false), 0.01f)
    assertFalse(CameraEngine.usesSameCaptureSession(ultra, tele, catalog, isApi30Plus = false))

    // Continuous zoom in: 0.6x -> 0.95x (Ultra) -> 1.0x..2.8x (Wide) -> 2.9x..6.0x (Tele)
    var active = ultra
    active = CameraEngine.resolveCameraForZoom(catalog, active, 0.95f, isApi30Plus = true)
    assertEquals("2", active.cameraId)
    active = CameraEngine.resolveCameraForZoom(catalog, active, 1.0f, isApi30Plus = true)
    assertEquals("0", active.cameraId)
    active = CameraEngine.resolveCameraForZoom(catalog, active, 2.8f, isApi30Plus = true)
    assertEquals("0", active.cameraId)
    active = CameraEngine.resolveCameraForZoom(catalog, active, 2.9f, isApi30Plus = true)
    assertEquals("3", active.cameraId)
    active = CameraEngine.resolveCameraForZoom(catalog, active, 6.0f, isApi30Plus = true)
    assertEquals("3", active.cameraId)

    // Downward hysteresis prevents jitter right at 2.89x, then cleanly drops to Wide at 2.8x and Ultra at 0.9x
    active = CameraEngine.resolveCameraForZoom(catalog, active, 2.89f, isApi30Plus = false)
    assertEquals("3", active.cameraId)
    active = CameraEngine.resolveCameraForZoom(catalog, active, 2.8f, isApi30Plus = false)
    assertEquals("0", active.cameraId)
    active = CameraEngine.resolveCameraForZoom(catalog, active, 0.99f, isApi30Plus = false)
    assertEquals("0", active.cameraId)
    active = CameraEngine.resolveCameraForZoom(catalog, active, 0.9f, isApi30Plus = false)
    assertEquals("2", active.cameraId)

    // Lock capture session during recording: allowed on Tier 1 seamless logical stream, locked on Tier 2 separate sessions
    assertEquals(
      "3",
      CameraEngine.resolveCameraForZoom(catalog, wide, 3.5f, isApi30Plus = true, lockCaptureSession = true).cameraId,
    )
    assertEquals(
      "0",
      CameraEngine.resolveCameraForZoom(catalog, wide, 3.5f, isApi30Plus = false, lockCaptureSession = true).cameraId,
    )

    // Explicitly selected Macro lens remains pinned while zooming
    assertEquals(
      "4",
      CameraEngine.resolveCameraForZoom(catalog, macro, 3.5f, isApi30Plus = true).cameraId,
    )

    // Logarithmic zoom slider round-trip & magnetic optical-stop snapping (1.0x and 2.9x stops inside 0.6x..8.0x)
    val stopFracs = CameraEngine.computeZoomSliderStopFractions(listOf(0.6f, 1.0f, 2.9f), minZoom = 0.6f, maxZoom = 8.0f)
    assertEquals(2, stopFracs.size)
    val oneXFrac = CameraEngine.zoomToSliderFraction(1.0f, minZoom = 0.6f, maxZoom = 8.0f)
    val teleFrac = CameraEngine.zoomToSliderFraction(2.9f, minZoom = 0.6f, maxZoom = 8.0f)
    assertEquals(1.0f, CameraEngine.sliderFractionToZoom(oneXFrac + 0.01f, 0.6f, 8.0f, snapOpticalStops = listOf(0.6f, 1.0f, 2.9f)), 0.001f)
    assertEquals(2.9f, CameraEngine.sliderFractionToZoom(teleFrac - 0.01f, 0.6f, 8.0f, snapOpticalStops = listOf(0.6f, 1.0f, 2.9f)), 0.001f)
    assertEquals(0.6f, CameraEngine.sliderFractionToZoom(0f, 0.6f, 8.0f), 0.001f)
    assertEquals(8.0f, CameraEngine.sliderFractionToZoom(1f, 0.6f, 8.0f), 0.001f)
  }

  @Test
  fun shouldShowDeviceCameraSelector_hidesWhenSingleOrAllHandledByZoom_andShowsWhenSpecialtyOrDuplicateExists() {
    // 1. Default single-lens fallback: hidden for both back and front
    val defaultFallback = CameraEngine.getDefaultFallbackSystemCameras()
    assertFalse(CameraEngine.shouldShowDeviceCameraSelector(defaultFallback, CameraLensFacing.BACK))
    assertFalse(CameraEngine.shouldShowDeviceCameraSelector(defaultFallback, CameraLensFacing.FRONT))

    // 2. Multi-lens back array where every lens (Ultra, Wide, Tele) is handled by continuous zoom: hidden
    val autoZoomOnlyCatalog = CameraEngine.buildSystemCameraCatalog(
      listOf(
        RawCameraCharacteristicsInfo(
          cameraId = "0",
          openCameraId = "0",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 4.2f,
          sensorWidthMm = 5.6f,
          aperture = 1.8f,
          hasFlash = true,
        ),
        RawCameraCharacteristicsInfo(
          cameraId = "2",
          openCameraId = "2",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 2.1f,
          sensorWidthMm = 5.6f,
          aperture = 2.2f,
          hasFlash = false,
        ),
        RawCameraCharacteristicsInfo(
          cameraId = "3",
          openCameraId = "3",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 12.6f,
          sensorWidthMm = 5.6f,
          aperture = 2.8f,
          hasFlash = false,
        ),
        RawCameraCharacteristicsInfo(
          cameraId = "1",
          openCameraId = "1",
          lensFacing = CameraLensFacing.FRONT,
          focalLengthMm = 3.2f,
          sensorWidthMm = 4.0f,
          aperture = 2.0f,
          hasFlash = false,
        ),
      )
    )
    assertFalse(CameraEngine.shouldShowDeviceCameraSelector(autoZoomOnlyCatalog, CameraLensFacing.BACK))
    assertFalse(CameraEngine.shouldShowDeviceCameraSelector(autoZoomOnlyCatalog, CameraLensFacing.FRONT))

    // 3. Adding a Macro lens (not eligible for auto-zoom) reveals the back selector while front stays hidden
    val catalogWithMacro = CameraEngine.buildSystemCameraCatalog(
      listOf(
        RawCameraCharacteristicsInfo(
          cameraId = "0",
          openCameraId = "0",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 4.2f,
          sensorWidthMm = 5.6f,
          aperture = 1.8f,
          hasFlash = true,
        ),
        RawCameraCharacteristicsInfo(
          cameraId = "4",
          openCameraId = "4",
          lensFacing = CameraLensFacing.BACK,
          focalLengthMm = 1.6f,
          sensorWidthMm = 2.2f,
          aperture = 2.4f,
          hasFlash = false,
          minFocusDistanceDiopters = 25f,
        ),
        RawCameraCharacteristicsInfo(
          cameraId = "1",
          openCameraId = "1",
          lensFacing = CameraLensFacing.FRONT,
          focalLengthMm = 3.2f,
          sensorWidthMm = 4.0f,
          aperture = 2.0f,
          hasFlash = false,
        ),
      )
    )
    assertTrue(CameraEngine.shouldShowDeviceCameraSelector(catalogWithMacro, CameraLensFacing.BACK))
    assertFalse(CameraEngine.shouldShowDeviceCameraSelector(catalogWithMacro, CameraLensFacing.FRONT))

    // 4. Two cameras at the same optical zoom stop (only primary is in auto-zoom ladder): selector is shown
    val duplicateStopCatalog = listOf(
      CameraSystemDevice(
        cameraId = "0",
        openCameraId = "0",
        lensFacing = CameraLensFacing.BACK,
        lensType = CameraLensType.WIDE,
        opticalZoomFactor = 1.0f,
        isPrimaryForFacing = true,
        shortLabel = "1x",
        chipLabel = "1x",
        displayName = "Back • Wide 1x",
        specsSummary = "26mm • f/1.8",
      ),
      CameraSystemDevice(
        cameraId = "5",
        openCameraId = "5",
        lensFacing = CameraLensFacing.BACK,
        lensType = CameraLensType.WIDE,
        opticalZoomFactor = 1.0f,
        isPrimaryForFacing = false,
        shortLabel = "1x #2",
        chipLabel = "1x #2",
        displayName = "Back • Wide 1x #2",
        specsSummary = "26mm • f/2.0",
      ),
    )
    assertTrue(CameraEngine.shouldShowDeviceCameraSelector(duplicateStopCatalog, CameraLensFacing.BACK))
  }
}
