package dev.knoir.toolbox.ui.tools

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentViewerEngineTest {

  @Test
  fun isPdfFile_recognizesValidPdfFilesAndRejectsOthers() {
    val tempDir = Files.createTempDirectory("doc_viewer_pdf_test").toFile()
    try {
      val pdfFile = File(tempDir, "sample.PDF").apply { writeText("%PDF-1.4") }
      val txtFile = File(tempDir, "notes.txt").apply { writeText("hello") }
      val subDir = File(tempDir, "folder.pdf").apply { mkdirs() }

      assertTrue(DocumentViewerEngine.isPdfFile(pdfFile))
      assertTrue(FileManagerEngine.isPdfFile(pdfFile))
      assertFalse(DocumentViewerEngine.isPdfFile(txtFile))
      assertFalse(FileManagerEngine.isPdfFile(txtFile))
      assertFalse(DocumentViewerEngine.isPdfFile(subDir))
      assertFalse(FileManagerEngine.isPdfFile(subDir))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun isSupportedDocumentFile_recognizesPdfTextMarkupAndOfficeFormats() {
    val tempDir = Files.createTempDirectory("doc_viewer_formats_test").toFile()
    try {
      val supportedExtensions = listOf(
        "pdf" to DocumentFormat.PDF,
        "txt" to DocumentFormat.TXT,
        "md" to DocumentFormat.MD,
        "markdown" to DocumentFormat.MD,
        "rtf" to DocumentFormat.RTF,
        "html" to DocumentFormat.HTML,
        "htm" to DocumentFormat.HTML,
        "log" to DocumentFormat.LOG,
        "docx" to DocumentFormat.DOCX,
        "doc" to DocumentFormat.DOCX,
        "xlsx" to DocumentFormat.XLSX,
        "xls" to DocumentFormat.XLSX,
        "pptx" to DocumentFormat.PPTX,
        "ppt" to DocumentFormat.PPTX,
        "odt" to DocumentFormat.ODT,
        "ods" to DocumentFormat.ODS,
        "odp" to DocumentFormat.ODP,
      )

      for ((ext, expectedFormat) in supportedExtensions) {
        val file = File(tempDir, "sample.$ext").apply { writeText("content") }
        assertTrue("Expected .$ext to be supported", DocumentViewerEngine.isSupportedDocumentFile(file))
        assertTrue("Expected FileManagerEngine to recognize .$ext", FileManagerEngine.isDocumentViewerFile(file))
        assertEquals(expectedFormat, DocumentViewerEngine.detectFormat(file))
      }

      val unsupportedFile = File(tempDir, "song.mp3").apply { writeText("audio") }
      val dirWithDocExt = File(tempDir, "folder.docx").apply { mkdirs() }
      assertFalse(DocumentViewerEngine.isSupportedDocumentFile(unsupportedFile))
      assertFalse(FileManagerEngine.isDocumentViewerFile(unsupportedFile))
      assertNull(DocumentViewerEngine.detectFormat(unsupportedFile))
      assertFalse(DocumentViewerEngine.isSupportedDocumentFile(dirWithDocExt))
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun parseDocumentContent_parsesMarkdownHeadingsChecklistsTablesAndCode() {
    val tempDir = Files.createTempDirectory("doc_viewer_md_test").toFile()
    try {
      val mdFile = File(tempDir, "guide.md")
      DocumentViewerEngine.generateSampleDocumentFile(mdFile, DocumentFormat.MD)

      val parsed = DocumentViewerEngine.parseDocumentContent(mdFile)
      assertEquals(DocumentFormat.MD, parsed.format)
      assertTrue(parsed.blocks.any { it is DocumentBlock.Heading && it.level == 1 })
      assertTrue(parsed.blocks.any { it is DocumentBlock.BulletItem && it.marker == "☑" })
      assertTrue(parsed.blocks.any { it is DocumentBlock.Table })
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun parseDocumentContent_parsesRtfAndHtmlIntoStructuredBlocks() {
    val tempDir = Files.createTempDirectory("doc_viewer_rtf_html_test").toFile()
    try {
      val rtfFile = File(tempDir, "memo.rtf")
      DocumentViewerEngine.generateSampleDocumentFile(rtfFile, DocumentFormat.RTF)
      val parsedRtf = DocumentViewerEngine.parseDocumentContent(rtfFile)
      assertEquals(DocumentFormat.RTF, parsedRtf.format)
      val rtfText = parsedRtf.blocks.joinToString("\n") { block ->
        when (block) {
          is DocumentBlock.Heading -> block.text
          is DocumentBlock.Paragraph -> block.text
          is DocumentBlock.BulletItem -> block.text
          else -> ""
        }
      }
      assertTrue(rtfText.contains("Toolbox Rich Text Document"))

      val htmlFile = File(tempDir, "report.html")
      DocumentViewerEngine.generateSampleDocumentFile(htmlFile, DocumentFormat.HTML)
      val parsedHtml = DocumentViewerEngine.parseDocumentContent(htmlFile)
      assertEquals(DocumentFormat.HTML, parsedHtml.format)
      assertTrue(parsedHtml.blocks.any { it is DocumentBlock.Heading })
      assertTrue(parsedHtml.blocks.any { it is DocumentBlock.BulletItem })
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun parseDocumentContent_parsesOfficeOpenXmlDocxXlsxAndPptx() {
    val tempDir = Files.createTempDirectory("doc_viewer_office_test").toFile()
    try {
      // 1. DOCX
      val docxFile = File(tempDir, "spec.docx")
      DocumentViewerEngine.generateSampleDocxFile(docxFile)
      val parsedDocx = DocumentViewerEngine.parseDocumentContent(docxFile)
      assertEquals(DocumentFormat.DOCX, parsedDocx.format)
      assertTrue(
        parsedDocx.blocks.any {
          it is DocumentBlock.Heading && it.text.contains("Toolbox Word Document")
        }
      )
      assertTrue(parsedDocx.blocks.any { it is DocumentBlock.Table })

      // 2. XLSX
      val xlsxFile = File(tempDir, "metrics.xlsx")
      DocumentViewerEngine.generateSampleXlsxFile(xlsxFile)
      val parsedXlsx = DocumentViewerEngine.parseDocumentContent(xlsxFile)
      assertEquals(DocumentFormat.XLSX, parsedXlsx.format)
      val table = parsedXlsx.blocks.filterIsInstance<DocumentBlock.Table>().firstOrNull()
      assertNotNull(table)
      assertEquals("Project Metrics", table!!.title)
      assertEquals(listOf("Task", "Owner", "Status"), table.headers)
      assertEquals(2, table.rows.size)

      // 3. PPTX
      val pptxFile = File(tempDir, "deck.pptx")
      DocumentViewerEngine.generateSamplePptxFile(pptxFile)
      val parsedPptx = DocumentViewerEngine.parseDocumentContent(pptxFile)
      assertEquals(DocumentFormat.PPTX, parsedPptx.format)
      val slides = parsedPptx.blocks.filterIsInstance<DocumentBlock.SlideCard>()
      assertEquals(2, slides.size)
      assertEquals("Toolbox Document Viewer Deck", slides[0].title)
      assertEquals("Export & Share Workflow", slides[1].title)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun documentEditHistory_tracksStrokesAndTextsPerPageWithUndoAndRedo() {
    val history = DocumentEditHistory()
    assertFalse(history.canUndo)
    assertFalse(history.canRedo)
    assertFalse(history.hasAnyEdits)
    assertTrue(history.pageEdits(0).isEmpty)

    // Add a drawing stroke on page 0
    val stroke1 =
      DocumentDrawStroke(
        points = listOf(Offset(0.1f, 0.1f), Offset(0.5f, 0.5f)),
        color = Color.Red,
        strokeWidth = 8f,
      )
    history.addStroke(0, stroke1)
    assertTrue(history.canUndo)
    assertFalse(history.canRedo)
    assertTrue(history.hasAnyEdits)
    assertEquals(1, history.pageEdits(0).strokes.size)
    assertEquals(1, history.pageEdits(0).editCount)

    // Add a text annotation on page 1
    val text1 =
      DocumentTextItem(
        id = 100L,
        text = "Approved",
        xRatio = 0.4f,
        yRatio = 0.6f,
        color = Color.Blue,
        fontSizeSp = 24f,
        hasBackground = true,
      )
    history.addText(1, text1)
    assertEquals(1, history.pageEdits(1).texts.size)
    assertEquals("Approved", history.pageEdits(1).texts.first().text)

    // Update text annotation on page 1
    val updatedText1 = text1.copy(text = "Approved & Signed", xRatio = 0.7f)
    history.updateText(1, updatedText1)
    assertEquals("Approved & Signed", history.pageEdits(1).texts.first().text)
    assertEquals(0.7f, history.pageEdits(1).texts.first().xRatio, 0.001f)

    // Undo text update -> reverts to "Approved"
    assertTrue(history.undo())
    assertEquals("Approved", history.pageEdits(1).texts.first().text)
    assertTrue(history.canRedo)

    // Redo text update -> restores "Approved & Signed"
    assertTrue(history.redo())
    assertEquals("Approved & Signed", history.pageEdits(1).texts.first().text)

    // Remove text annotation from page 1
    history.removeText(1, 100L)
    assertTrue(history.pageEdits(1).isEmpty)
    assertFalse(history.pageEdits(0).isEmpty)

    // Clear page 0
    history.clearPage(0)
    assertTrue(history.pageEdits(0).isEmpty)
    assertFalse(history.hasAnyEdits)
  }

  @Test
  fun documentEditHistory_ignoresEmptyStrokeOrBlankText() {
    val history = DocumentEditHistory()
    history.addStroke(0, DocumentDrawStroke(points = emptyList(), color = Color.Black))
    history.addText(0, DocumentTextItem(text = "   "))

    assertFalse(history.canUndo)
    assertFalse(history.hasAnyEdits)
    assertTrue(history.pageEdits(0).isEmpty)
  }

  @Test
  fun calculateFitWidthPageSize_fitsContainerWidthAndPreservesAspectRatio() {
    // Portrait A4 page (595 x 842) inside a 1080px wide container
    val (portraitW, portraitH) =
      DocumentViewerEngine.calculateFitWidthPageSize(
        containerWidth = 1080f,
        bitmapWidth = 595,
        bitmapHeight = 842,
      )
    assertEquals(1080f, portraitW, 0.01f)
    assertEquals(1080f * (842f / 595f), portraitH, 0.1f)
    assertTrue("Portrait page height should exceed width when fitting width", portraitH > portraitW)

    // Landscape page (1200 x 800) inside a 900px wide container
    val (landscapeW, landscapeH) =
      DocumentViewerEngine.calculateFitWidthPageSize(
        containerWidth = 900f,
        bitmapWidth = 1200,
        bitmapHeight = 800,
      )
    assertEquals(900f, landscapeW, 0.01f)
    assertEquals(600f, landscapeH, 0.01f)
  }

  @Test
  fun resolveVisiblePageIndex_tracksCurrentPageAcrossVerticalScroll() {
    val pageHeights = listOf(1400f, 1400f, 1400f)
    val spacing = 24f
    val viewportHeight = 1000f

    // At initial load (scroll = 0), viewport center is 500 -> Page 0
    assertEquals(
      0,
      DocumentViewerEngine.resolveVisiblePageIndex(
        scrollOffsetPx = 0,
        viewportHeightPx = viewportHeight,
        pageHeightsPx = pageHeights,
        pageSpacingPx = spacing,
      ),
    )

    // Scrolled to middle of Page 1 (page 1 spans 1424..2824, scroll = 1500 -> center = 2000)
    assertEquals(
      1,
      DocumentViewerEngine.resolveVisiblePageIndex(
        scrollOffsetPx = 1500,
        viewportHeightPx = viewportHeight,
        pageHeightsPx = pageHeights,
        pageSpacingPx = spacing,
      ),
    )

    // Scrolled to Page 2 (page 2 spans 2848..4248, scroll = 3000 -> center = 3500)
    assertEquals(
      2,
      DocumentViewerEngine.resolveVisiblePageIndex(
        scrollOffsetPx = 3000,
        viewportHeightPx = viewportHeight,
        pageHeightsPx = pageHeights,
        pageSpacingPx = spacing,
      ),
    )
  }

  private fun writeTenSheetXlsx(target: File, includeWorkbook: Boolean) {
    ZipOutputStream(target.outputStream()).use { zos ->
      fun put(name: String, xml: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(xml.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
      }
      put(
        "[Content_Types].xml",
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"/>",
      )
      if (includeWorkbook) {
        val sheetsXml = (1..10).joinToString("") { n ->
          "<sheet name=\"Tab $n\" sheetId=\"$n\" r:id=\"rId$n\"/>"
        }
        put(
          "xl/workbook.xml",
          "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
            "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets>$sheetsXml</sheets></workbook>",
        )
        val relsXml = (1..10).joinToString("") { n ->
          "<Relationship Id=\"rId$n\" " +
            "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" " +
            "Target=\"worksheets/sheet$n.xml\"/>"
        }
        put(
          "xl/_rels/workbook.xml.rels",
          "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">$relsXml</Relationships>",
        )
      }
      // Write worksheets in lexicographic order (sheet1, sheet10, sheet2, ...) to mimic naive sorting.
      for (n in (1..10).map { it.toString() }.sorted().map { it.toInt() }) {
        put(
          "xl/worksheets/sheet$n.xml",
          "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
            "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>" +
            "<row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>Header $n</t></is></c></row>" +
            "<row r=\"2\"><c r=\"A2\"><v>$n</v></c></row>" +
            "</sheetData></worksheet>",
        )
      }
    }
  }

  @Test
  fun parseXlsxBlocks_tenSheetWorkbook_ordersSheet10AfterSheet9() {
    val tempDir = Files.createTempDirectory("doc_viewer_xlsx_order_test").toFile()
    try {
      val xlsxFile = File(tempDir, "ten_sheets.xlsx")
      writeTenSheetXlsx(xlsxFile, includeWorkbook = true)

      val tables = DocumentViewerEngine.parseDocumentContent(xlsxFile)
        .blocks.filterIsInstance<DocumentBlock.Table>()
      assertEquals(10, tables.size)
      assertEquals((1..10).map { "Tab $it" }, tables.map { it.title })
      assertEquals((1..10).map { listOf("Header $it") }, tables.map { it.headers })
      assertEquals(listOf(listOf("10")), tables[9].rows)
      assertEquals(listOf(listOf("9")), tables[8].rows)
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun parseXlsxBlocks_withoutWorkbookRels_fallsBackToNumericSheetOrder() {
    val tempDir = Files.createTempDirectory("doc_viewer_xlsx_fallback_test").toFile()
    try {
      val xlsxFile = File(tempDir, "ten_sheets_no_workbook.xlsx")
      writeTenSheetXlsx(xlsxFile, includeWorkbook = false)

      val tables = DocumentViewerEngine.parseXlsxBlocks(xlsxFile)
        .filterIsInstance<DocumentBlock.Table>()
      assertEquals(10, tables.size)
      assertEquals((1..10).map { listOf("Header $it") }, tables.map { it.headers })
      assertEquals((1..10).map { "Sheet $it" }, tables.map { it.title })
    } finally {
      tempDir.deleteRecursively()
    }
  }

  @Test
  fun unescapeHtmlEntities_decodesOnceAndSupportsHexAndSupplementaryCodepoints() {
    // Double-escaped entity must only be decoded one level.
    assertEquals("&lt;", DocumentViewerEngine.unescapeHtmlEntities("&amp;lt;"))
    assertEquals("&amp;", DocumentViewerEngine.unescapeHtmlEntities("&amp;amp;"))
    assertEquals("a < b & c > d", DocumentViewerEngine.unescapeHtmlEntities("a &lt; b &amp; c &gt; d"))
    // Hex numeric references (lower/upper x)
    assertEquals("\u2014", DocumentViewerEngine.unescapeHtmlEntities("&#x2014;"))
    assertEquals("\u2014", DocumentViewerEngine.unescapeHtmlEntities("&#X2014;"))
    // Decimal supplementary-plane codepoint -> surrogate pair
    assertEquals("\uD83D\uDE00", DocumentViewerEngine.unescapeHtmlEntities("&#128512;"))
    assertEquals("\uD83D\uDE00", DocumentViewerEngine.unescapeHtmlEntities("&#x1F600;"))
    // Named entities and pass-through of unknown / invalid references
    assertEquals("It\u2019s \"ok\"", DocumentViewerEngine.unescapeHtmlEntities("It&rsquo;s &quot;ok&quot;"))
    assertEquals("&bogus; &#xD800;", DocumentViewerEngine.unescapeHtmlEntities("&bogus; &#xD800;"))
    assertEquals("plain text", DocumentViewerEngine.unescapeHtmlEntities("plain text"))
  }

  @Test
  fun detectLinksInText_detectsUrlsEmailsAndPhoneNumbersWithoutFalsePositives() {
    val line =
      "Visit https://developer.android.com/docs_(v2). Also www.example.org, " +
        "email support@example.com or call +1 (555) 234-5678! " +
        "Ignore date 2026-12-07 and IP 192.168.1.1."

    val detected = DocumentViewerEngine.detectLinksInText(line)
    assertEquals(4, detected.size)

    assertEquals(DocumentLinkType.URL, detected[0].type)
    assertEquals("https://developer.android.com/docs_(v2)", detected[0].target)
    assertEquals("https://developer.android.com/docs_(v2)", detected[0].displayText)

    assertEquals(DocumentLinkType.URL, detected[1].type)
    assertEquals("https://www.example.org", detected[1].target)
    assertEquals("www.example.org", detected[1].displayText)

    assertEquals(DocumentLinkType.EMAIL, detected[2].type)
    assertEquals("mailto:support@example.com", detected[2].target)
    assertEquals("support@example.com", detected[2].displayText)

    assertEquals(DocumentLinkType.PHONE, detected[3].type)
    assertEquals("tel:+15552345678", detected[3].target)
    assertEquals("+1 (555) 234-5678", detected[3].displayText)
  }

  @Test
  fun classifyLinkUri_handlesSupportedSchemesAndRejectsUnsafeSchemes() {
    val url = DocumentViewerEngine.classifyLinkUri("https://example.com/path")
    assertNotNull(url)
    assertEquals(DocumentLinkType.URL, url!!.type)
    assertEquals("https://example.com/path", url.target)

    val mail = DocumentViewerEngine.classifyLinkUri("mailto:hello@example.org?subject=Hi")
    assertNotNull(mail)
    assertEquals(DocumentLinkType.EMAIL, mail!!.type)
    assertEquals("mailto:hello@example.org?subject=Hi", mail.target)
    assertEquals("hello@example.org", mail.displayLabel)

    val phone = DocumentViewerEngine.classifyLinkUri("tel:+1 (800) 555-0199")
    assertNotNull(phone)
    assertEquals(DocumentLinkType.PHONE, phone!!.type)
    assertEquals("tel:+18005550199", phone.target)

    assertNull(DocumentViewerEngine.classifyLinkUri("javascript:alert(1)"))
    assertNull(DocumentViewerEngine.classifyLinkUri("file:///etc/passwd"))
  }

  @Test
  fun findLinkAtNormalizedPoint_matchesWithTouchPaddingAndPicksClosest() {
    val leftLink =
      DocumentLinkRegion(
        pageIndex = 0,
        leftRatio = 0.10f,
        topRatio = 0.20f,
        rightRatio = 0.30f,
        bottomRatio = 0.24f,
        type = DocumentLinkType.URL,
        target = "https://example.com",
        displayLabel = "example.com",
      )
    val rightLink =
      DocumentLinkRegion(
        pageIndex = 0,
        leftRatio = 0.32f,
        topRatio = 0.20f,
        rightRatio = 0.60f,
        bottomRatio = 0.24f,
        type = DocumentLinkType.EMAIL,
        target = "mailto:team@example.com",
        displayLabel = "team@example.com",
      )
    val links = listOf(leftLink, rightLink)

    assertEquals(leftLink, DocumentViewerEngine.findLinkAtNormalizedPoint(links, 0.20f, 0.22f))
    // Slightly outside bottom edge still hits within touch padding
    assertEquals(rightLink, DocumentViewerEngine.findLinkAtNormalizedPoint(links, 0.45f, 0.25f))
    // Far away returns null
    assertNull(DocumentViewerEngine.findLinkAtNormalizedPoint(links, 0.85f, 0.85f))
  }

  @Test
  fun extractPdfAnnotationLinksFromRawPdf_parsesRectAndUriWithTopDownCoordinates() {
    val fakePdf =
      """
      1 0 obj
      << /Type /Page /MediaBox [0 0 600 800] /Annots [2 0 R 3 0 R] >>
      endobj
      2 0 obj
      << /Type /Annot /Subtype /Link /Rect [60 600 300 640] /A << /S /URI /URI (https://example.com) >> >>
      endobj
      3 0 obj
      << /Type /Annot /Subtype /Link /Rect [60 500 240 540] /A 4 0 R >>
      endobj
      4 0 obj
      << /S /URI /URI (mailto:info@example.com) >>
      endobj
      """.trimIndent()

    val linksByPage = DocumentViewerEngine.extractPdfAnnotationLinksFromRawPdf(fakePdf)
    val page0Links = linksByPage[0]
    assertNotNull(page0Links)
    assertEquals(2, page0Links!!.size)

    val urlLink = page0Links[0]
    assertEquals(DocumentLinkType.URL, urlLink.type)
    assertEquals("https://example.com", urlLink.target)
    assertEquals(0.10f, urlLink.leftRatio, 0.001f)
    assertEquals(0.50f, urlLink.rightRatio, 0.001f)
    // y=640 on height=800 -> top = 1 - 640/800 = 0.20; y=600 -> bottom = 1 - 600/800 = 0.25
    assertEquals(0.20f, urlLink.topRatio, 0.001f)
    assertEquals(0.25f, urlLink.bottomRatio, 0.001f)

    val mailLink = page0Links[1]
    assertEquals(DocumentLinkType.EMAIL, mailLink.type)
    assertEquals("mailto:info@example.com", mailLink.target)
  }

  @Test
  fun parseHtmlAndDocx_preserveExplicitHyperlinkTargets() {
    val htmlBlocks =
      DocumentViewerEngine.parseHtmlBlocks(
        "<p>Read our <a href=\"https://example.com/guide\">guide</a> or <a href=\"mailto:help@example.com\">email us</a>.</p>"
      )
    val htmlText = htmlBlocks.filterIsInstance<DocumentBlock.Paragraph>().joinToString(" ") { it.text }
    assertTrue(htmlText.contains("https://example.com/guide"))
    assertTrue(htmlText.contains("mailto:help@example.com"))

    val tempDir = Files.createTempDirectory("doc_viewer_docx_links_test").toFile()
    try {
      val docxFile = File(tempDir, "links.docx")
      ZipOutputStream(docxFile.outputStream()).use { zos ->
        zos.putNextEntry(ZipEntry("word/_rels/document.xml.rels"))
        zos.write(
          """
          <?xml version="1.0" encoding="UTF-8"?>
          <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId5" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/hyperlink" Target="https://kotlinlang.org" TargetMode="External"/>
          </Relationships>
          """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        zos.closeEntry()
        zos.putNextEntry(ZipEntry("word/document.xml"))
        zos.write(
          """
          <?xml version="1.0" encoding="UTF-8"?>
          <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
            <w:body>
              <w:p>
                <w:r><w:t>Docs: </w:t></w:r>
                <w:hyperlink r:id="rId5"><w:r><w:t>Kotlin Website</w:t></w:r></w:hyperlink>
              </w:p>
            </w:body>
          </w:document>
          """.trimIndent().toByteArray(Charsets.UTF_8)
        )
        zos.closeEntry()
      }
      val docxBlocks = DocumentViewerEngine.parseDocxBlocks(docxFile)
      val docxText = docxBlocks.filterIsInstance<DocumentBlock.Paragraph>().joinToString(" ") { it.text }
      assertTrue(docxText.contains("Kotlin Website"))
      assertTrue(docxText.contains("https://kotlinlang.org"))
    } finally {
      tempDir.deleteRecursively()
    }
  }
}
