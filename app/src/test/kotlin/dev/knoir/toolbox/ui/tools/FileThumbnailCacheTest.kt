package dev.knoir.toolbox.ui.tools

import java.io.File
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNotNull
import junit.framework.TestCase.assertNotSame
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileThumbnailCacheTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  @After
  fun tearDown() {
    FileThumbnailCache.clearCaches(clearDisk = true)
  }

  @Test
  fun supportsThumbnail_classifiesImagesVideosAndExcludesDirectoriesAndDocs() {
    val dir = tempFolder.newFolder("Photos.jpg")
    val jpg = File(tempFolder.root, "holiday.JPG")
    val webp = File(tempFolder.root, "sticker.webp")
    val mp4 = File(tempFolder.root, "clip.mp4")
    val mkv = File(tempFolder.root, "movie.MKV")
    val pdf = File(tempFolder.root, "manual.pdf")
    val txt = File(tempFolder.root, "notes.txt")

    assertFalse(FileThumbnailCache.supportsThumbnail(dir))
    assertFalse(FileThumbnailCache.isImageFile(dir))
    assertFalse(FileThumbnailCache.isVideoFile(dir))

    assertTrue(FileThumbnailCache.isImageFile(jpg))
    assertTrue(FileThumbnailCache.isImageFile(webp))
    assertTrue(FileThumbnailCache.supportsThumbnail(jpg))
    assertFalse(FileThumbnailCache.isVideoFile(jpg))

    assertTrue(FileThumbnailCache.isVideoFile(mp4))
    assertTrue(FileThumbnailCache.isVideoFile(mkv))
    assertTrue(FileThumbnailCache.supportsThumbnail(mp4))
    assertFalse(FileThumbnailCache.isImageFile(mp4))

    assertFalse(FileThumbnailCache.supportsThumbnail(pdf))
    assertFalse(FileThumbnailCache.supportsThumbnail(txt))

    val item = FileItem(
      file = mp4,
      name = mp4.name,
      path = mp4.absolutePath,
      isDirectory = false,
      sizeBytes = 1024L,
      lastModifiedMs = 1000L,
      extension = "mp4",
      mimeType = "video/mp4",
    )
    assertTrue(FileThumbnailCache.supportsThumbnail(item))
  }

  @Test
  fun cacheKey_changesWhenPathTimestampOrSizeChanges() {
    val k1 = FileThumbnailCache.cacheKey("/storage/a.jpg", 1000L, 500L)
    val k2 = FileThumbnailCache.cacheKey("/storage/a.jpg", 2000L, 500L)
    val k3 = FileThumbnailCache.cacheKey("/storage/a.jpg", 1000L, 600L)
    val k4 = FileThumbnailCache.cacheKey("/storage/b.jpg", 1000L, 500L)

    assertNotSame(k1, k2)
    assertTrue(k1 != k2)
    assertTrue(k1 != k3)
    assertTrue(k1 != k4)
  }

  @Test
  fun diskCacheFileForKey_isDeterministicAndUsesThumbExtension() {
    val cacheDir = tempFolder.newFolder("files_thumbs")
    FileThumbnailCache.configureDiskCacheDir(cacheDir)

    val keyA = FileThumbnailCache.cacheKey("/storage/img1.jpg", 1000L, 4200L)
    val keyB = FileThumbnailCache.cacheKey("/storage/img2.jpg", 1000L, 4200L)

    val fA1 = FileThumbnailCache.diskCacheFileForKey(keyA)
    val fA2 = FileThumbnailCache.diskCacheFileForKey(keyA)
    val fB = FileThumbnailCache.diskCacheFileForKey(keyB)

    assertNotNull(fA1)
    assertEquals(fA1!!.absolutePath, fA2!!.absolutePath)
    assertTrue(fA1.name.endsWith(".thumb"))
    assertEquals(cacheDir.absolutePath, fA1.parentFile!!.absolutePath)
    assertTrue(fA1.absolutePath != fB!!.absolutePath)
  }

  @Test
  fun pruneDiskCacheIfNeeded_evictsOldestThumbnailsDownToBudget() {
    val cacheDir = tempFolder.newFolder("prune_test")
    val payload = ByteArray(100) { 1 }
    val created = (1..10).map { i ->
      File(cacheDir, "t$i.thumb").apply {
        writeBytes(payload)
        setLastModified(100_000L + i * 1_000L)
      }
    }
    // Non-thumb file should be left untouched
    val unrelated = File(cacheDir, "keep.txt").apply { writeText("ok") }

    // Trigger prune with maxFiles = 5 -> targetFiles = 4 (80% of 5)
    FileThumbnailCache.pruneDiskCacheIfNeeded(cacheDir, maxFiles = 5, maxBytes = 10_000L)

    val remaining = cacheDir.listFiles { f -> f.name.endsWith(".thumb") }?.map { it.name }?.toSet() ?: emptySet()
    assertEquals(4, remaining.size)
    // Oldest 6 (t1..t6) evicted; newest 4 (t7..t10) retained
    for (i in 1..6) assertFalse("Expected ${created[i - 1].name} evicted", created[i - 1].name in remaining)
    for (i in 7..10) assertTrue("Expected ${created[i - 1].name} retained", created[i - 1].name in remaining)
    assertTrue(unrelated.exists())
  }

  @Test
  fun pruneDiskCacheIfNeeded_enforcesByteBudget() {
    val cacheDir = tempFolder.newFolder("prune_bytes_test")
    val payload = ByteArray(200) { 2 }
    for (i in 1..6) {
      File(cacheDir, "b$i.thumb").apply {
        writeBytes(payload)
        setLastModified(200_000L + i * 1_000L)
      }
    }
    // 6 * 200 = 1200 bytes > maxBytes = 1000 -> targetBytes = 800 -> 4 files remain (800 bytes)
    FileThumbnailCache.pruneDiskCacheIfNeeded(cacheDir, maxFiles = 100, maxBytes = 1000L)

    val remaining = cacheDir.listFiles { f -> f.name.endsWith(".thumb") } ?: emptyArray()
    assertEquals(4, remaining.size)
    assertTrue(remaining.sumOf { it.length() } <= 800L)
  }

  @Test
  fun negativeCache_tracksAndInvalidatesByPath() {
    val path = "/storage/corrupt.jpg"
    val key = FileThumbnailCache.cacheKey(path, 1234L, 99L)
    assertFalse(FileThumbnailCache.isKnownFailed(key))

    FileThumbnailCache.markFailed(key)
    assertTrue(FileThumbnailCache.isKnownFailed(key))

    FileThumbnailCache.invalidatePath(path)
    assertFalse(FileThumbnailCache.isKnownFailed(key))
  }

  @Test
  fun resolveScaledDimensionsAndInSampleSize_preserveAspectRatioWithinMaxEdge() {
    assertEquals(224 to 112, FileThumbnailCache.resolveScaledDimensions(4000, 2000, 224))
    assertEquals(112 to 224, FileThumbnailCache.resolveScaledDimensions(2000, 4000, 224))
    assertEquals(120 to 80, FileThumbnailCache.resolveScaledDimensions(120, 80, 224))

    assertEquals(1, FileThumbnailCache.computeInSampleSize(224, 224, 224))
    assertEquals(16, FileThumbnailCache.computeInSampleSize(4000, 3000, 224))

    assertEquals(1080 to 1920, FileThumbnailCache.resolveVideoDisplayDimensions(1920, 1080, 90))
    assertEquals(1080 to 1920, FileThumbnailCache.resolveVideoDisplayDimensions(1920, 1080, 270))
    assertEquals(1920 to 1080, FileThumbnailCache.resolveVideoDisplayDimensions(1920, 1080, 180))
    assertEquals(1920 to 1080, FileThumbnailCache.resolveVideoDisplayDimensions(1920, 1080, 0))
  }

  @Test
  fun prefetchDirectoryThumbnails_skipsNonMediaItemsSafely() = runTest {
    val cacheDir = tempFolder.newFolder("prefetch_test")
    FileThumbnailCache.configureDiskCacheDir(cacheDir)

    val txtFile = tempFolder.newFile("readme.txt").apply { writeText("hello") }
    val subDir = tempFolder.newFolder("SubFolder")

    val items = listOf(
      FileManagerEngine.toFileItem(subDir),
      FileManagerEngine.toFileItem(txtFile),
    )

    FileThumbnailCache.prefetchDirectoryThumbnails(items)
    val cachedFiles = cacheDir.listFiles { f -> f.name.endsWith(".thumb") } ?: emptyArray()
    assertEquals(0, cachedFiles.size)
  }
}
