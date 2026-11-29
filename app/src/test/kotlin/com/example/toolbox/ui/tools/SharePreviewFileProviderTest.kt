package com.example.toolbox.ui.tools

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SharePreviewFileProviderTest {

  @Test
  fun matchesMimeTypeFilter_handlesExactAndWildcardPatterns() {
    assertTrue(ToolboxFileProvider.matchesMimeTypeFilter("image/jpeg", "image/*"))
    assertTrue(ToolboxFileProvider.matchesMimeTypeFilter("image/png", "image/png"))
    assertTrue(ToolboxFileProvider.matchesMimeTypeFilter("video/mp4", "*/*"))
    assertTrue(ToolboxFileProvider.matchesMimeTypeFilter("video/mp4", "video/*"))
    assertFalse(ToolboxFileProvider.matchesMimeTypeFilter("video/mp4", "image/*"))
    assertFalse(ToolboxFileProvider.matchesMimeTypeFilter("application/pdf", "image/*"))
  }

  @Test
  fun computeStreamTypesForFile_advertisesImageJpegThumbnailStreamForVideos() {
    val videoFile = File("/tmp/sample_recording.mp4")

    // When Android Sharesheet queries getStreamTypes(videoUri, "image/*"), it must return ["image/jpeg"]
    val imageStreams = ToolboxFileProvider.computeStreamTypesForFile(videoFile, "image/*")
    assertArrayEquals(arrayOf("image/jpeg"), imageStreams)

    // When queried with "*/*", it returns both the primary video MIME type and "image/jpeg"
    val allStreams = ToolboxFileProvider.computeStreamTypesForFile(videoFile, "*/*")
    assertArrayEquals(arrayOf("video/mp4", "image/jpeg"), allStreams)

    // When queried with "video/*", it returns only the video MIME type
    val videoStreams = ToolboxFileProvider.computeStreamTypesForFile(videoFile, "video/*")
    assertArrayEquals(arrayOf("video/mp4"), videoStreams)
  }

  @Test
  fun computeStreamTypesForFile_advertisesImageStreamForImagesAndNullForNonMedia() {
    val jpegFile = File("/tmp/photo.jpg")
    assertArrayEquals(
      arrayOf("image/jpeg"),
      ToolboxFileProvider.computeStreamTypesForFile(jpegFile, "image/*"),
    )

    val svgFile = File("/tmp/diagram.svg")
    assertArrayEquals(
      arrayOf("image/svg+xml", "image/png"),
      ToolboxFileProvider.computeStreamTypesForFile(svgFile, "image/*"),
    )

    val pdfFile = File("/tmp/document.pdf")
    assertNull(ToolboxFileProvider.computeStreamTypesForFile(pdfFile, "image/*"))
  }

  @Test
  fun shouldServeVideoThumbnailStream_distinguishesThumbnailRequestsFromVideoReads() {
    // ContentResolver.loadThumbnail requests "image/*" on a "video/mp4" URI -> serve thumbnail
    assertTrue(
      ToolboxFileProvider.shouldServeVideoThumbnailStream(
        primaryMime = "video/mp4",
        mimeTypeFilter = "image/*",
      )
    )
    assertTrue(
      ToolboxFileProvider.shouldServeVideoThumbnailStream(
        primaryMime = "video/x-matroska",
        mimeTypeFilter = "image/jpeg",
      )
    )

    // Target app opening the video as "video/*" or "*/*" without EXTRA_SIZE -> serve raw video
    assertFalse(
      ToolboxFileProvider.shouldServeVideoThumbnailStream(
        primaryMime = "video/mp4",
        mimeTypeFilter = "video/*",
      )
    )
    assertFalse(
      ToolboxFileProvider.shouldServeVideoThumbnailStream(
        primaryMime = "video/mp4",
        mimeTypeFilter = "*/*",
      )
    )
  }

  @Test
  fun resolveShareClipMimeTypes_and_resolveAggregateShareMimeType_coverImagesAndVideos() {
    val img1 = File("/tmp/one.png")
    val img2 = File("/tmp/two.jpg")
    val vid1 = File("/tmp/clip.mp4")
    val vid2 = File("/tmp/movie.mkv")

    assertArrayEquals(
      arrayOf("image/png"),
      CrossToolActions.resolveShareClipMimeTypes(img1),
    )
    assertArrayEquals(
      arrayOf("video/mp4", "image/jpeg"),
      CrossToolActions.resolveShareClipMimeTypes(vid1),
    )

    assertEquals("image/*", CrossToolActions.resolveAggregateShareMimeType(listOf(img1, img2)))
    assertEquals("video/*", CrossToolActions.resolveAggregateShareMimeType(listOf(vid1, vid2)))
    assertEquals("*/*", CrossToolActions.resolveAggregateShareMimeType(listOf(img1, vid1)))
  }

  @Test
  fun resolveContainedFile_blocksPathTraversalSiblingPrefixAndSensitiveDirectories() {
    val sandboxRoot = Files.createTempDirectory("toolbox_provider_test").toFile()
    try {
      val baseDir = File(sandboxRoot, "base").apply { mkdirs() }
      val siblingEvilDir = File(sandboxRoot, "base_evil").apply { mkdirs() }
      val sharedPrefsDir = File(sandboxRoot, "shared_prefs").apply { mkdirs() }
      val nestedAllowedDir = File(baseDir, "images").apply { mkdirs() }

      val validFile = File(nestedAllowedDir, "photo.jpg").apply { writeText("img") }
      val siblingSecret = File(siblingEvilDir, "secret.txt").apply { writeText("secret") }
      val prefsSecret = File(sharedPrefsDir, "navigation_preferences.xml").apply { writeText("<map/>") }

      // 1. Valid file inside baseDir resolves to canonical path
      val resolvedValid = ToolboxFileProvider.resolveContainedFile(baseDir, "images/photo.jpg")
      assertNotNull(resolvedValid)
      assertEquals(validFile.canonicalPath, resolvedValid!!.path)

      // 2. "../shared_prefs/..." traversal escaping baseDir returns null
      assertNull(
        ToolboxFileProvider.resolveContainedFile(
          baseDir = baseDir,
          relativePath = "../shared_prefs/${prefsSecret.name}",
        )
      )

      // 3. Sibling prefix attack ("/tmp/.../base_evil/secret.txt" vs "/tmp/.../base") returns null
      assertNull(
        ToolboxFileProvider.resolveContainedFile(
          baseDir = baseDir,
          relativePath = "../base_evil/${siblingSecret.name}",
        )
      )

      // 4. Sensitive blocked directories (e.g. shared_prefs) are rejected even under root/parent baseDir
      assertNull(
        ToolboxFileProvider.resolveContainedFile(
          baseDir = sandboxRoot,
          relativePath = "shared_prefs/${prefsSecret.name}",
          blockedDirs = listOf(sharedPrefsDir),
        )
      )
      assertNull(
        ToolboxFileProvider.resolveContainedFile(
          baseDir = File("/"),
          relativePath = prefsSecret.canonicalPath.removePrefix("/"),
          blockedDirs = listOf(sharedPrefsDir),
        )
      )
    } finally {
      sandboxRoot.deleteRecursively()
    }
  }
}
