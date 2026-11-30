package com.example.toolbox.ui.tools

import com.example.toolbox.ui.main.Tool
import com.example.toolbox.ui.main.ToolCategory
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

class FileConverterEngineTest {

  private lateinit var tempDir: File

  @Before
  fun setUp() {
    tempDir = Files.createTempDirectory("file_converter_test_").toFile()
  }

  @After
  fun tearDown() {
    tempDir.deleteRecursively()
  }

  @Test
  fun toolEnum_includesFileConverterUnderFiles() {
    assertEquals("Convert", Tool.FILE_CONVERTER.title)
    assertEquals(ToolCategory.FILES, Tool.FILE_CONVERTER.category)
  }

  @Test
  fun detectFormat_recognizesPrimaryExtensionsAndAliases() {
    assertEquals(ConvertibleFormat.PNG, ConvertibleFormat.fromFileName("photo.png"))
    assertEquals(ConvertibleFormat.JPG, ConvertibleFormat.fromFileName("photo.jpg"))
    assertEquals(ConvertibleFormat.JPG, ConvertibleFormat.fromFileName("photo.JPEG"))
    assertEquals(ConvertibleFormat.WEBP, ConvertibleFormat.fromFileName("image.webp"))
    assertEquals(ConvertibleFormat.HEIC, ConvertibleFormat.fromFileName("apple.heif"))
    assertEquals(ConvertibleFormat.TIFF, ConvertibleFormat.fromFileName("scan.tif"))
    assertEquals(ConvertibleFormat.MP3, ConvertibleFormat.fromFileName("song.mp3"))
    assertEquals(ConvertibleFormat.WAV, ConvertibleFormat.fromFileName("voice.wav"))
    assertEquals(ConvertibleFormat.M4A, ConvertibleFormat.fromFileName("recording.m4a"))
    assertEquals(ConvertibleFormat.THREE_GPP, ConvertibleFormat.fromFileName("clip.amr"))
    assertEquals(ConvertibleFormat.MP4, ConvertibleFormat.fromFileName("movie.mp4"))
    assertEquals(ConvertibleFormat.MKV, ConvertibleFormat.fromFileName("video.mkv"))
    assertEquals(ConvertibleFormat.MPEG, ConvertibleFormat.fromFileName("clip.mpg"))
    assertEquals(ConvertibleFormat.PDF, ConvertibleFormat.fromFileName("report.pdf"))
    assertEquals(ConvertibleFormat.HTML, ConvertibleFormat.fromFileName("index.htm"))
    assertEquals(ConvertibleFormat.TAR_GZ, ConvertibleFormat.fromFileName("backup.tar.gz"))
    assertEquals(ConvertibleFormat.TAR_GZ, ConvertibleFormat.fromFileName("backup.tgz"))
    assertNull(ConvertibleFormat.fromFileName("unknown.xyz"))
    assertNull(ConvertibleFormat.fromFileName("no_extension"))
  }

  @Test
  fun extractFileStem_handlesSingleAndDoubleExtensions() {
    assertEquals("vacation_photo", FileConverterEngine.extractFileStem("vacation_photo.jpg"))
    assertEquals("project_backup", FileConverterEngine.extractFileStem("project_backup.tar.gz"))
    assertEquals("archive.v1", FileConverterEngine.extractFileStem("archive.v1.zip"))
  }

  @Test
  fun resolveOutputFile_andNextEditedStem_usesEdited1Edited2PatternAndIncrementsExistingPostfix() {
    assertEquals("photo_edited_1", FileConverterEngine.nextEditedStem("photo"))
    assertEquals("photo_edited_1", FileConverterEngine.nextEditedStem("photo_edited"))
    assertEquals("photo_edited_2", FileConverterEngine.nextEditedStem("photo_edited_1"))
    assertEquals("photo_edited_3", FileConverterEngine.nextEditedStem("photo_edited_2"))

    val srcPng = File(tempDir, "report.png").apply { writeText("png") }
    // No collision for report.jpg -> keeps original stem
    val firstJpg = FileConverterEngine.resolveOutputFile(
      outputDir = tempDir,
      desiredStem = "report",
      targetFormat = ConvertibleFormat.JPG,
      sourceFile = srcPng,
    )
    assertEquals("report.jpg", firstJpg.name)
    firstJpg.writeText("jpg1")

    // Collision on report.jpg -> report_edited_1.jpg
    val secondJpg = FileConverterEngine.resolveOutputFile(
      outputDir = tempDir,
      desiredStem = "report",
      targetFormat = ConvertibleFormat.JPG,
      sourceFile = srcPng,
    )
    assertEquals("report_edited_1.jpg", secondJpg.name)
    secondJpg.writeText("jpg2")

    // Converting report_edited_1.jpg or report.png again -> report_edited_2.jpg
    val thirdFromOriginal = FileConverterEngine.resolveOutputFile(
      outputDir = tempDir,
      desiredStem = "report",
      targetFormat = ConvertibleFormat.JPG,
      sourceFile = srcPng,
    )
    assertEquals("report_edited_2.jpg", thirdFromOriginal.name)

    val thirdFromEdited = FileConverterEngine.resolveOutputFile(
      outputDir = tempDir,
      desiredStem = "report_edited_1",
      targetFormat = ConvertibleFormat.JPG,
      sourceFile = secondJpg,
    )
    assertEquals("report_edited_2.jpg", thirdFromEdited.name)
  }

  @Test
  fun capabilityMap_coversAllFormatsAndPrefersNativeWhereSupported() {
    val map = FileConverterEngine.CONVERSION_CAPABILITY_MAP
    assertTrue("Should have over 200 total conversion routes", FileConverterEngine.totalConversionRoutesCount >= 200)

    for (format in ConvertibleFormat.entries) {
      val routes = FileConverterEngine.getAvailableRoutes(format)
      assertTrue("Format ${format.name} must have conversion targets", routes.isNotEmpty())
      assertFalse("Format ${format.name} should not convert to itself", routes.any { it.target == format })
    }

    // Native primary + FFmpeg backup for standard images
    val pngToJpg = FileConverterEngine.getRoute(ConvertibleFormat.PNG, ConvertibleFormat.JPG)
    assertNotNull(pngToJpg)
    assertEquals(ConverterBackend.NATIVE, pngToJpg!!.preferredBackend)
    assertEquals(ConverterBackend.FFMPEG, pngToJpg.fallbackBackend)

    // Native primary + FFmpeg backup for Image -> PDF
    val jpgToPdf = FileConverterEngine.getRoute(ConvertibleFormat.JPG, ConvertibleFormat.PDF)
    assertNotNull(jpgToPdf)
    assertEquals(ConverterBackend.NATIVE, jpgToPdf!!.preferredBackend)
    assertEquals(ConverterBackend.FFMPEG, jpgToPdf.fallbackBackend)

    // Native primary for PDF -> PNG
    val pdfToPng = FileConverterEngine.getRoute(ConvertibleFormat.PDF, ConvertibleFormat.PNG)
    assertNotNull(pdfToPng)
    assertEquals(ConverterBackend.NATIVE, pdfToPng!!.preferredBackend)

    // Native primary + FFmpeg backup for MP3 -> WAV and MP3 -> M4A
    val mp3ToWav = FileConverterEngine.getRoute(ConvertibleFormat.MP3, ConvertibleFormat.WAV)
    assertNotNull(mp3ToWav)
    assertEquals(ConverterBackend.NATIVE, mp3ToWav!!.preferredBackend)
    assertEquals(ConverterBackend.FFMPEG, mp3ToWav.fallbackBackend)

    // FFmpeg primary for WAV -> MP3 and WAV -> FLAC
    val wavToMp3 = FileConverterEngine.getRoute(ConvertibleFormat.WAV, ConvertibleFormat.MP3)
    assertNotNull(wavToMp3)
    assertEquals(ConverterBackend.FFMPEG, wavToMp3!!.preferredBackend)

    // Native Media3 primary + FFmpeg backup for MKV -> MP4
    val mkvToMp4 = FileConverterEngine.getRoute(ConvertibleFormat.MKV, ConvertibleFormat.MP4)
    assertNotNull(mkvToMp4)
    assertEquals(ConverterBackend.NATIVE, mkvToMp4!!.preferredBackend)
    assertEquals(ConverterBackend.FFMPEG, mkvToMp4.fallbackBackend)

    // FFmpeg primary for MP4 -> MKV and MP4 -> GIF
    val mp4ToMkv = FileConverterEngine.getRoute(ConvertibleFormat.MP4, ConvertibleFormat.MKV)
    assertNotNull(mp4ToMkv)
    assertEquals(ConverterBackend.FFMPEG, mp4ToMkv!!.preferredBackend)

    val mp4ToGif = FileConverterEngine.getRoute(ConvertibleFormat.MP4, ConvertibleFormat.GIF)
    assertNotNull(mp4ToGif)
    assertEquals(ConverterBackend.FFMPEG, mp4ToGif!!.preferredBackend)
    assertEquals(ConverterBackend.NATIVE, mp4ToGif.fallbackBackend)
  }

  @Test
  fun selectBackend_dynamicallySwitchesToFallbackWhenPrimaryUnavailable() {
    // PNG -> JPG: Native preferred, FFmpeg fallback
    assertEquals(
      ConverterBackend.NATIVE,
      FileConverterEngine.selectBackend(ConvertibleFormat.PNG, ConvertibleFormat.JPG, nativeAvailable = true, ffmpegAvailable = true),
    )
    assertEquals(
      ConverterBackend.FFMPEG,
      FileConverterEngine.selectBackend(ConvertibleFormat.PNG, ConvertibleFormat.JPG, nativeAvailable = false, ffmpegAvailable = true),
    )
    assertNull(
      FileConverterEngine.selectBackend(ConvertibleFormat.PNG, ConvertibleFormat.JPG, nativeAvailable = false, ffmpegAvailable = false),
    )

    // WAV -> MP3: FFmpeg only
    assertEquals(
      ConverterBackend.FFMPEG,
      FileConverterEngine.selectBackend(ConvertibleFormat.WAV, ConvertibleFormat.MP3, nativeAvailable = true, ffmpegAvailable = true),
    )
    assertNull(
      FileConverterEngine.selectBackend(ConvertibleFormat.WAV, ConvertibleFormat.MP3, nativeAvailable = true, ffmpegAvailable = false),
    )
  }

  @Test
  fun convertFile_structuredDataRoundTrip_csvJsonXmlTsvHtmlMd() = runTest {
    val csvFile = File(tempDir, "employees.csv")
    csvFile.writeText("name,role,score\nAlice,Engineer,95\nBob,Designer,88\n")

    // CSV -> JSON
    val toJson = FileConverterEngine.convertFile(
      context = null,
      sourceFile = csvFile,
      targetFormat = ConvertibleFormat.JSON,
      outputDir = tempDir,
    )
    assertTrue(toJson.success)
    assertEquals(ConverterBackend.NATIVE, toJson.backendUsed)
    assertFalse(toJson.usedFallback)
    val jsonFile = toJson.outputFile!!
    val jsonContent = jsonFile.readText()
    assertTrue(jsonContent.contains("\"Alice\""))
    assertTrue(jsonContent.contains("\"Engineer\""))

    // JSON -> XML
    val toXml = FileConverterEngine.convertFile(
      context = null,
      sourceFile = jsonFile,
      targetFormat = ConvertibleFormat.XML,
      outputDir = tempDir,
    )
    assertTrue(toXml.success)
    val xmlFile = toXml.outputFile!!
    val xmlContent = xmlFile.readText()
    assertTrue(xmlContent.contains("<name>Alice</name>"))

    // XML -> TSV
    val toTsv = FileConverterEngine.convertFile(
      context = null,
      sourceFile = xmlFile,
      targetFormat = ConvertibleFormat.TSV,
      outputDir = tempDir,
    )
    assertTrue(toTsv.success)
    val tsvContent = toTsv.outputFile!!.readText()
    assertTrue(tsvContent.contains("Alice"))
    assertTrue(tsvContent.contains("Engineer"))
    assertTrue(tsvContent.contains("95"))
    assertTrue(tsvContent.contains("\t"))

    // CSV -> Markdown Table
    val toMd = FileConverterEngine.convertFile(
      context = null,
      sourceFile = csvFile,
      targetFormat = ConvertibleFormat.MD,
      outputDir = tempDir,
    )
    assertTrue(toMd.success)
    assertTrue(toMd.outputFile!!.readText().contains("| Alice | Engineer | 95 |"))
  }

  @Test
  fun convertFile_markdownHtmlTxtConversions() = runTest {
    val mdFile = File(tempDir, "notes.md")
    mdFile.writeText("# Project Title\n\n- First item\n- Second item\n")

    val toHtml = FileConverterEngine.convertFile(
      context = null,
      sourceFile = mdFile,
      targetFormat = ConvertibleFormat.HTML,
      outputDir = tempDir,
    )
    assertTrue(toHtml.success)
    val htmlFile = toHtml.outputFile!!
    val htmlText = htmlFile.readText()
    assertTrue(htmlText.contains("<h1>Project Title</h1>"))
    assertTrue(htmlText.contains("<li>First item</li>"))

    val toTxt = FileConverterEngine.convertFile(
      context = null,
      sourceFile = htmlFile,
      targetFormat = ConvertibleFormat.TXT,
      outputDir = tempDir,
    )
    assertTrue(toTxt.success)
    val plainText = toTxt.outputFile!!.readText()
    assertTrue(plainText.contains("Project Title"))
    assertTrue(plainText.contains("First item"))
  }

  @Test
  fun convertFile_archiveRoundTrip_zipToTarToTarGzToZip() = runTest {
    val zipFile = File(tempDir, "bundle.zip")
    ZipOutputStream(zipFile.outputStream()).use { zos ->
      zos.putNextEntry(ZipEntry("hello.txt"))
      zos.write("Hello Archive World!".toByteArray(Charsets.UTF_8))
      zos.closeEntry()
      zos.putNextEntry(ZipEntry("nested/data.json"))
      zos.write("{\"ok\":true}".toByteArray(Charsets.UTF_8))
      zos.closeEntry()
    }

    // ZIP -> TAR
    val toTar = FileConverterEngine.convertFile(
      context = null,
      sourceFile = zipFile,
      targetFormat = ConvertibleFormat.TAR,
      outputDir = tempDir,
    )
    assertTrue(toTar.success)
    assertEquals(ConverterBackend.NATIVE, toTar.backendUsed)
    val tarFile = toTar.outputFile!!
    assertTrue(tarFile.exists())

    // TAR -> TAR.GZ
    val toTarGz = FileConverterEngine.convertFile(
      context = null,
      sourceFile = tarFile,
      targetFormat = ConvertibleFormat.TAR_GZ,
      outputDir = tempDir,
    )
    assertTrue(toTarGz.success)
    val tarGzFile = toTarGz.outputFile!!
    assertTrue(tarGzFile.name.endsWith(".tar.gz"))

    // TAR.GZ -> ZIP
    val backToZip = FileConverterEngine.convertFile(
      context = null,
      sourceFile = tarGzFile,
      targetFormat = ConvertibleFormat.ZIP,
      outputDir = tempDir,
      desiredStem = "restored_bundle",
    )
    assertTrue(backToZip.success)
    assertEquals("restored_bundle.zip", backToZip.outputFile!!.name)
  }

  @Test
  fun convertFile_whenNativeFails_automaticallyUsesFfmpegBackup() = runTest {
    // In JVM unit tests without Robolectric, BitmapFactory.decodeFile returns null so Native PNG->JPG fails;
    // verify that convertFile automatically falls back to FFmpeg and succeeds when FFmpeg runner produces output!
    val dummyPng = File(tempDir, "sample.png").apply {
      writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
    }

    var capturedFfmpegArgs: List<String>? = null
    val result = FileConverterEngine.convertFile(
      context = null,
      sourceFile = dummyPng,
      targetFormat = ConvertibleFormat.JPG,
      outputDir = tempDir,
      ffmpegRunner = { args, outFile ->
        capturedFfmpegArgs = args
        outFile.writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))
        true
      },
    )

    assertTrue(result.success)
    assertEquals(ConverterBackend.FFMPEG, result.backendUsed)
    assertTrue("Should indicate that fallback backend was used", result.usedFallback)
    assertNotNull(capturedFfmpegArgs)
    assertTrue(capturedFfmpegArgs!!.contains("-i"))
    assertEquals("sample.jpg", result.outputFile?.name)
  }

  @Test
  fun isSupportedFile_returnsTrueForSupportedFiletypes_andFalseForDirectoriesOrUnsupported() {
    assertFalse(FileConverterEngine.isSupportedFile(null))
    assertFalse(FileConverterEngine.isSupportedFile(tempDir))

    val pngFile = File(tempDir, "photo.png")
    val mp4File = File(tempDir, "clip.mp4")
    val jsonFile = File(tempDir, "config.json")
    val tarGzFile = File(tempDir, "archive.tar.gz")
    val unsupportedFile = File(tempDir, "binary.unknownext")
    val noExtFile = File(tempDir, "README")

    assertTrue(FileConverterEngine.isSupportedFile(pngFile))
    assertTrue(FileConverterEngine.isSupportedFile(mp4File))
    assertTrue(FileConverterEngine.isSupportedFile(jsonFile))
    assertTrue(FileConverterEngine.isSupportedFile(tarGzFile))
    assertFalse(FileConverterEngine.isSupportedFile(unsupportedFile))
    assertFalse(FileConverterEngine.isSupportedFile(noExtFile))
  }

  @Test
  fun capabilityMap_includesOcrRoutesForImagesAndPdfsToTextMarkupAndStructuredData() {
    val ocrTargets = listOf(
      ConvertibleFormat.TXT,
      ConvertibleFormat.MD,
      ConvertibleFormat.HTML,
      ConvertibleFormat.JSON,
      ConvertibleFormat.CSV,
      ConvertibleFormat.TSV,
      ConvertibleFormat.XML,
    )

    // Standard decodable images use NATIVE preferred + FFMPEG fallback for OCR
    for (target in ocrTargets) {
      val pngRoute = FileConverterEngine.getRoute(ConvertibleFormat.PNG, target)
      assertNotNull("Expected PNG -> ${target.name} OCR route", pngRoute)
      assertEquals(ConverterBackend.NATIVE, pngRoute!!.preferredBackend)
      assertEquals(ConverterBackend.FFMPEG, pngRoute.fallbackBackend)
      assertTrue("Expected PNG -> ${target.name} to be marked usesOcr", pngRoute.usesOcr)

      val jpgRoute = FileConverterEngine.getRoute(ConvertibleFormat.JPG, target)
      assertNotNull("Expected JPG -> ${target.name} OCR route", jpgRoute)
      assertEquals(ConverterBackend.NATIVE, jpgRoute!!.preferredBackend)
      assertTrue("Expected JPG -> ${target.name} to be marked usesOcr", jpgRoute.usesOcr)

      // TIFF uses FFMPEG decode + ML Kit OCR
      val tiffRoute = FileConverterEngine.getRoute(ConvertibleFormat.TIFF, target)
      assertNotNull("Expected TIFF -> ${target.name} OCR route", tiffRoute)
      assertEquals(ConverterBackend.FFMPEG, tiffRoute!!.preferredBackend)
      assertTrue("Expected TIFF -> ${target.name} to be marked usesOcr", tiffRoute.usesOcr)

      // PDF uses NATIVE PdfRenderer + ML Kit OCR
      val pdfRoute = FileConverterEngine.getRoute(ConvertibleFormat.PDF, target)
      assertNotNull("Expected PDF -> ${target.name} OCR route", pdfRoute)
      assertEquals(ConverterBackend.NATIVE, pdfRoute!!.preferredBackend)
      assertTrue("Expected PDF -> ${target.name} to be marked usesOcr", pdfRoute.usesOcr)
    }

    // Non-OCR routes should have usesOcr = false
    assertFalse(FileConverterEngine.getRoute(ConvertibleFormat.PNG, ConvertibleFormat.JPG)!!.usesOcr)
    assertFalse(FileConverterEngine.getRoute(ConvertibleFormat.PNG, ConvertibleFormat.PDF)!!.usesOcr)
    assertFalse(FileConverterEngine.getRoute(ConvertibleFormat.PDF, ConvertibleFormat.PNG)!!.usesOcr)
    assertFalse(FileConverterEngine.getRoute(ConvertibleFormat.CSV, ConvertibleFormat.JSON)!!.usesOcr)
  }

  @Test
  fun convertFile_imageOcrToTextMarkupAndStructuredData() = runTest {
    val imageFile = File(tempDir, "receipt_scan.png").apply {
      writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
    }

    val mockOcrDoc = CameraEngine.analyzeScannedDocumentText(
      rawText = "Grocery Receipt\nApples $3.50\nCoffee Beans $12.00\nTotal $15.50",
      blocks = listOf(
        CameraScannedTextBlock(
          text = "Grocery Receipt",
          lines = listOf("Grocery Receipt"),
        ),
        CameraScannedTextBlock(
          text = "Apples $3.50\nCoffee Beans $12.00\nTotal $15.50",
          lines = listOf("Apples $3.50", "Coffee Beans $12.00", "Total $15.50"),
        ),
      ),
      fallbackTitle = "receipt_scan",
    )

    val ocrRunner: suspend (File, ConvertibleFormat) -> List<CameraScannedDocument> = { _, _ ->
      listOf(mockOcrDoc)
    }

    // 1. Image -> TXT
    val toTxt = FileConverterEngine.convertFile(
      context = null,
      sourceFile = imageFile,
      targetFormat = ConvertibleFormat.TXT,
      outputDir = tempDir,
      ocrRunner = ocrRunner,
    )
    assertTrue(toTxt.success)
    val txtContent = toTxt.outputFile!!.readText()
    assertTrue(txtContent.contains("Grocery Receipt"))
    assertTrue(txtContent.contains("Coffee Beans $12.00"))

    // 2. Image -> MD
    val toMd = FileConverterEngine.convertFile(
      context = null,
      sourceFile = imageFile,
      targetFormat = ConvertibleFormat.MD,
      outputDir = tempDir,
      ocrRunner = ocrRunner,
    )
    assertTrue(toMd.success)
    val mdContent = toMd.outputFile!!.readText()
    assertTrue(mdContent.contains("# Grocery Receipt"))
    assertTrue(mdContent.contains("Total $15.50"))

    // 3. Image -> HTML
    val toHtml = FileConverterEngine.convertFile(
      context = null,
      sourceFile = imageFile,
      targetFormat = ConvertibleFormat.HTML,
      outputDir = tempDir,
      ocrRunner = ocrRunner,
    )
    assertTrue(toHtml.success)
    val htmlContent = toHtml.outputFile!!.readText()
    assertTrue(htmlContent.contains("<h1>Grocery Receipt</h1>"))
    assertTrue(htmlContent.contains("Apples $3.50"))

    // 4. Image -> JSON
    val toJson = FileConverterEngine.convertFile(
      context = null,
      sourceFile = imageFile,
      targetFormat = ConvertibleFormat.JSON,
      outputDir = tempDir,
      ocrRunner = ocrRunner,
    )
    assertTrue(toJson.success)
    val jsonContent = toJson.outputFile!!.readText()
    assertTrue(jsonContent.contains("\"Grocery Receipt\""))
    assertTrue(jsonContent.contains("\"Coffee Beans $12.00\""))

    // 5. Image -> CSV & TSV & XML
    for (structuredFormat in listOf(ConvertibleFormat.CSV, ConvertibleFormat.TSV, ConvertibleFormat.XML)) {
      val res = FileConverterEngine.convertFile(
        context = null,
        sourceFile = imageFile,
        targetFormat = structuredFormat,
        outputDir = tempDir,
        ocrRunner = ocrRunner,
      )
      assertTrue("Expected PNG -> ${structuredFormat.name} to succeed", res.success)
      val text = res.outputFile!!.readText()
      assertTrue(text.contains("Grocery Receipt"))
      assertTrue(text.contains("Total $15.50"))
    }
  }

  @Test
  fun convertFile_pdfOcrMultiPageToTextMarkupAndStructuredData() = runTest {
    val pdfFile = File(tempDir, "handbook.pdf").apply {
      writeBytes("%PDF-1.4 mock".toByteArray(Charsets.UTF_8))
    }

    val page1 = CameraEngine.analyzeScannedDocumentText(
      rawText = "Chapter 1: Getting Started\nWelcome to the handbook.",
      fallbackTitle = "Page 1",
    )
    val page2 = CameraEngine.analyzeScannedDocumentText(
      rawText = "Chapter 2: Advanced Usage\nConfigure settings and shortcuts.",
      fallbackTitle = "Page 2",
    )

    val ocrRunner: suspend (File, ConvertibleFormat) -> List<CameraScannedDocument> = { _, _ ->
      listOf(page1, page2)
    }

    // PDF -> TXT (multi-page markers)
    val toTxt = FileConverterEngine.convertFile(
      context = null,
      sourceFile = pdfFile,
      targetFormat = ConvertibleFormat.TXT,
      outputDir = tempDir,
      ocrRunner = ocrRunner,
    )
    assertTrue(toTxt.success)
    val txtContent = toTxt.outputFile!!.readText()
    assertTrue(txtContent.contains("--- Page 1 ---"))
    assertTrue(txtContent.contains("--- Page 2 ---"))
    assertTrue(txtContent.contains("Welcome to the handbook."))
    assertTrue(txtContent.contains("Configure settings and shortcuts."))

    // PDF -> MD (multi-page headings)
    val toMd = FileConverterEngine.convertFile(
      context = null,
      sourceFile = pdfFile,
      targetFormat = ConvertibleFormat.MD,
      outputDir = tempDir,
      ocrRunner = ocrRunner,
    )
    assertTrue(toMd.success)
    val mdContent = toMd.outputFile!!.readText()
    assertTrue(mdContent.contains("## Page 1"))
    assertTrue(mdContent.contains("## Page 2"))

    // PDF -> CSV (page column numbers)
    val toCsv = FileConverterEngine.convertFile(
      context = null,
      sourceFile = pdfFile,
      targetFormat = ConvertibleFormat.CSV,
      outputDir = tempDir,
      ocrRunner = ocrRunner,
    )
    assertTrue(toCsv.success)
    val csvContent = toCsv.outputFile!!.readText()
    assertTrue(csvContent.contains("page,block,line,title,text"))
    assertTrue(csvContent.contains("Welcome to the handbook."))
    assertTrue(csvContent.contains("Configure settings and shortcuts."))
  }

  @Test
  fun capabilityMap_includesWhisperSpeechToTextRoutesForAllAudioAndVideoFormats() {
    val sttTargets = listOf(
      ConvertibleFormat.TXT,
      ConvertibleFormat.SRT,
      ConvertibleFormat.MD,
      ConvertibleFormat.HTML,
      ConvertibleFormat.JSON,
      ConvertibleFormat.CSV,
      ConvertibleFormat.TSV,
      ConvertibleFormat.XML,
    )

    for (target in sttTargets) {
      // Standard decodable audio (MP3, WAV, M4A, etc.) uses NATIVE primary + FFMPEG backup
      val mp3Route = FileConverterEngine.getRoute(ConvertibleFormat.MP3, target)
      assertNotNull("Expected MP3 -> ${target.name} STT route", mp3Route)
      assertEquals(ConverterBackend.NATIVE, mp3Route!!.preferredBackend)
      assertEquals(ConverterBackend.FFMPEG, mp3Route.fallbackBackend)
      assertTrue("Expected MP3 -> ${target.name} to be marked usesSpeechToText", mp3Route.usesSpeechToText)

      val wavRoute = FileConverterEngine.getRoute(ConvertibleFormat.WAV, target)
      assertNotNull("Expected WAV -> ${target.name} STT route", wavRoute)
      assertEquals(ConverterBackend.NATIVE, wavRoute!!.preferredBackend)
      assertTrue(wavRoute.usesSpeechToText)

      // WMA / AIFF use FFMPEG decode + Whisper STT
      val wmaRoute = FileConverterEngine.getRoute(ConvertibleFormat.WMA, target)
      assertNotNull("Expected WMA -> ${target.name} STT route", wmaRoute)
      assertEquals(ConverterBackend.FFMPEG, wmaRoute!!.preferredBackend)
      assertTrue(wmaRoute.usesSpeechToText)

      // Video formats (MP4, MKV, etc.) use NATIVE primary + FFMPEG backup for Whisper STT
      val mp4Route = FileConverterEngine.getRoute(ConvertibleFormat.MP4, target)
      assertNotNull("Expected MP4 -> ${target.name} STT route", mp4Route)
      assertEquals(ConverterBackend.NATIVE, mp4Route!!.preferredBackend)
      assertEquals(ConverterBackend.FFMPEG, mp4Route.fallbackBackend)
      assertTrue(mp4Route.usesSpeechToText)
    }

    assertEquals(ConvertibleFormat.SRT, ConvertibleFormat.fromFileName("captions.srt"))
    assertEquals(ConvertibleFormat.SRT, ConvertibleFormat.fromFileName("captions.subrip"))
  }

  @Test
  fun convertFile_audioAndVideoSpeechToTextToTxtSrtMdHtmlJsonCsvAndSrtRoundTrip() = runTest {
    val audioFile = File(tempDir, "interview_clip.mp3").apply {
      writeBytes(byteArrayOf(0x49, 0x44, 0x33, 0x03))
    }

    val mockTranscript = SpeechTranscriptDocument(
      rawText = "Hello and welcome to Toolbox. Today we are testing offline Whisper speech to text.",
      segments = listOf(
        SpeechTranscriptSegment(
          startMs = 0L,
          endMs = 2450L,
          text = "Hello and welcome to Toolbox.",
        ),
        SpeechTranscriptSegment(
          startMs = 2450L,
          endMs = 6800L,
          text = "Today we are testing offline Whisper speech to text.",
        ),
      ),
      title = "interview_clip",
    )

    val sttRunner: suspend (File, ConvertibleFormat) -> SpeechTranscriptDocument = { _, _ ->
      mockTranscript
    }

    // 1. Audio (MP3) -> TXT
    val toTxt = FileConverterEngine.convertFile(
      context = null,
      sourceFile = audioFile,
      targetFormat = ConvertibleFormat.TXT,
      outputDir = tempDir,
      speechToTextRunner = sttRunner,
    )
    assertTrue(toTxt.success)
    val txtContent = toTxt.outputFile!!.readText()
    assertTrue(txtContent.contains("Hello and welcome to Toolbox."))
    assertTrue(txtContent.contains("Today we are testing offline Whisper speech to text."))

    // 2. Audio (MP3) -> SRT (SubRip timestamped subtitles)
    val toSrt = FileConverterEngine.convertFile(
      context = null,
      sourceFile = audioFile,
      targetFormat = ConvertibleFormat.SRT,
      outputDir = tempDir,
      speechToTextRunner = sttRunner,
    )
    assertTrue(toSrt.success)
    val srtFile = toSrt.outputFile!!
    val srtContent = srtFile.readText()
    assertTrue(srtContent.contains("00:00:00,000 --> 00:00:02,450"))
    assertTrue(srtContent.contains("00:00:02,450 --> 00:00:06,800"))
    assertTrue(srtContent.contains("Hello and welcome to Toolbox."))

    // 3. SRT -> TXT & SRT -> JSON round-trip
    val srtToTxt = FileConverterEngine.convertFile(
      context = null,
      sourceFile = srtFile,
      targetFormat = ConvertibleFormat.TXT,
      outputDir = tempDir,
      desiredStem = "from_srt",
    )
    assertTrue(srtToTxt.success)
    assertTrue(srtToTxt.outputFile!!.readText().contains("Today we are testing offline Whisper speech to text."))

    // 4. Audio (MP3) -> MD, HTML, JSON, CSV
    for (fmt in listOf(ConvertibleFormat.MD, ConvertibleFormat.HTML, ConvertibleFormat.JSON, ConvertibleFormat.CSV)) {
      val res = FileConverterEngine.convertFile(
        context = null,
        sourceFile = audioFile,
        targetFormat = fmt,
        outputDir = tempDir,
        speechToTextRunner = sttRunner,
      )
      assertTrue("Expected MP3 -> ${fmt.name} STT conversion to succeed", res.success)
      val outText = res.outputFile!!.readText()
      assertTrue(outText.contains("Hello and welcome to Toolbox."))
      assertTrue(outText.contains("Today we are testing offline Whisper speech to text."))
    }
  }

  @Test
  fun converterFixes_protectsSameSourcePath_parsesMultilineCsv_validatesXmlTags_resamplesJunkWav_andPropagatesCancellation() = runTest {
    val dir = File(tempDir, "conv_audit").apply { mkdirs() }

    // 1. 4-arg convertFile must never clobber sourceFile when outputFile == sourceFile
    val srcTxt = File(dir, "keep_me.txt").apply { writeText("Original source text") }
    val samePathRes = FileConverterEngine.convertFile(null, srcTxt, srcTxt, ConvertibleFormat.MD)
    assertTrue(samePathRes.success)
    assertEquals("Original source text", srcTxt.readText())
    assertTrue(samePathRes.outputFile!!.canonicalPath != srcTxt.canonicalPath)

    // 2. Multi-line quoted CSV + padded whitespace + numeric/hyphen column names -> JSON & valid XML
    val trickyCsv = File(dir, "tricky.csv").apply {
      writeText("\uFEFF2026,-delta,note\n1,\"  padded  \",\"Line A\n\"\"Line B\"\"\"\n")
    }
    val csvToJson = FileConverterEngine.convertFile(null, trickyCsv, ConvertibleFormat.JSON, outputDir = dir)
    assertTrue(csvToJson.success)
    val jsonArr = org.json.JSONArray(csvToJson.outputFile!!.readText())
    assertEquals(1, jsonArr.length())
    val rowObj = jsonArr.getJSONObject(0)
    assertEquals("1", rowObj.getString("2026"))
    assertEquals("  padded  ", rowObj.getString("-delta"))
    assertEquals("Line A\n\"Line B\"", rowObj.getString("note"))

    val csvToXml = FileConverterEngine.convertFile(null, trickyCsv, ConvertibleFormat.XML, outputDir = dir)
    assertTrue(csvToXml.success)
    val xmlDoc = javax.xml.parsers.DocumentBuilderFactory.newInstance()
      .newDocumentBuilder()
      .parse(csvToXml.outputFile!!)
    assertNotNull(xmlDoc.documentElement)

    // 3. 48kHz stereo WAV with JUNK + LIST chunks -> resampled to 16kHz mono float for Whisper
    val wav48k = File(dir, "junk_48k_stereo.wav")
    val frames48k = 48_000 // 1.0 second
    val pcmDataBytes = frames48k * 2 * 2 // stereo 16-bit
    val junkPayload = ByteArray(28) { 0x20 }
    val listPayload = "INFOISFT\u0008\u0000\u0000\u0000Lavf60\u0000\u0000".toByteArray(Charsets.US_ASCII)
    val totalRiffBody = 4 + (8 + junkPayload.size) + (8 + 16) + (8 + listPayload.size) + (8 + pcmDataBytes)
    val bb = java.nio.ByteBuffer.allocate(8 + totalRiffBody).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    bb.put("RIFF".toByteArray())
    bb.putInt(totalRiffBody)
    bb.put("WAVE".toByteArray())
    bb.put("JUNK".toByteArray()); bb.putInt(junkPayload.size); bb.put(junkPayload)
    bb.put("fmt ".toByteArray()); bb.putInt(16)
    bb.putShort(1) // PCM
    bb.putShort(2) // Stereo
    bb.putInt(48_000) // 48 kHz
    bb.putInt(48_000 * 4)
    bb.putShort(4)
    bb.putShort(16)
    bb.put("LIST".toByteArray()); bb.putInt(listPayload.size); bb.put(listPayload)
    bb.put("data".toByteArray()); bb.putInt(pcmDataBytes)
    for (i in 0 until frames48k) {
      val sample = (kotlin.math.sin(2.0 * kotlin.math.PI * 440.0 * i / 48_000.0) * 16384).toInt().toShort()
      bb.putShort(sample)
      bb.putShort(sample)
    }
    wav48k.writeBytes(bb.array())

    val whisperFloats = FileConverterEngine.readWavSamplesAsFloatForWhisper(wav48k)
    assertEquals("Expected 1.0s of 48kHz stereo WAV to resample to 16,000 mono samples", 16_000, whisperFloats.size)
    assertTrue((whisperFloats.maxOrNull() ?: 0f) in 0.45f..0.55f)

    // 4. CancellationException must propagate without invoking FFmpeg fallback
    val dummyImg = File(dir, "cancel_test.png").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
    var ffmpegInvoked = false
    var caughtCancel = false
    try {
      FileConverterEngine.convertFile(
        context = null,
        sourceFile = dummyImg,
        targetFormat = ConvertibleFormat.TXT,
        outputDir = dir,
        ocrRunner = { _, _ ->
          throw kotlinx.coroutines.CancellationException("User cancelled")
        },
        ffmpegRunner = { _, _ ->
          ffmpegInvoked = true
          false
        },
      )
    } catch (_: kotlinx.coroutines.CancellationException) {
      caughtCancel = true
    }
    assertTrue("Expected CancellationException to be rethrown", caughtCancel)
    assertFalse("Cancelling primary conversion must NOT trigger FFmpeg fallback", ffmpegInvoked)
  }

  @Test
  fun outputDirectoryResolution_rejectsTempCacheBuckets_andReturnsNullWhenNoFolderAvailable() {
    val fakeCacheDir = File(tempDir, "app_cache").apply { mkdirs() }
    val importRoot = File(fakeCacheDir, "converter_imports").apply { mkdirs() }
    val importBucket = File(importRoot, "abc123_999999").apply { mkdirs() }
    val exportBucket = File(fakeCacheDir, "converter_exports/555555").apply { mkdirs() }
    val stagingBucket = File(fakeCacheDir, "converter_staging/777777").apply { mkdirs() }
    val nonConverterTestDir = File(fakeCacheDir, "files_menu_test_123").apply { mkdirs() }
    val userFolder = File(tempDir, "Documents").apply { mkdirs() }

    assertTrue(isConverterTempCacheDirectory(fakeCacheDir, importRoot))
    assertTrue(isConverterTempCacheDirectory(fakeCacheDir, importBucket))
    assertTrue(isConverterTempCacheDirectory(fakeCacheDir, exportBucket))
    assertTrue(isConverterTempCacheDirectory(fakeCacheDir, stagingBucket))
    assertFalse(isConverterTempCacheDirectory(fakeCacheDir, nonConverterTestDir))
    assertFalse(isConverterTempCacheDirectory(fakeCacheDir, userFolder))
    assertFalse(isConverterTempCacheDirectory(fakeCacheDir, null))

    // Temp-imported file without an initialDirectory has no writable user folder -> null (prompts user)
    val importedFile = File(importBucket, "cloud_doc.pdf").apply { writeBytes(byteArrayOf(1, 2, 3)) }
    assertNull(
      resolveAvailableOutputDirectory(
        cacheDir = fakeCacheDir,
        sourceFile = importedFile,
        initialDirectory = null,
      )
    )

    // Even if initialDirectory was derived from importedFile.parentFile (e.g. via share intent), still null
    assertNull(
      resolveAvailableOutputDirectory(
        cacheDir = fakeCacheDir,
        sourceFile = importedFile,
        initialDirectory = importBucket,
      )
    )

    // Temp-imported file when converter was opened from a real folder falls back to initialDirectory
    assertEquals(
      userFolder,
      resolveAvailableOutputDirectory(
        cacheDir = fakeCacheDir,
        sourceFile = importedFile,
        initialDirectory = userFolder,
      )
    )

    // Local file in a writable user folder resolves directly to its parent folder
    val localFile = File(userFolder, "photo.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
    assertEquals(
      userFolder,
      resolveAvailableOutputDirectory(
        cacheDir = fakeCacheDir,
        sourceFile = localFile,
        initialDirectory = null,
      )
    )

    // Verify no "Converted" directory is created anywhere under tempDir
    assertFalse(File(tempDir, "Converted").exists())
  }
}
