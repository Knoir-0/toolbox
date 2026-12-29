package dev.knoir.toolbox.ui.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Standalone, modular media thumbnail decoder and two-tier (RAM + disk) cache dedicated to the
 * Files tool (`:feature:files`).
 *
 * Intentionally has zero dependency on Gallery or Video Editor engines so `:feature:files` can be
 * split into a standalone module/app cleanly. Uses tighter memory, disk, and resolution budgets
 * tailored for Files list/grid thumbnails (`224 px` max edge, `~16 MB` RAM LRU, `20 MB` / `2000`
 * file disk cache under `cacheDir/files_thumbs`).
 */
object FileThumbnailCache {

  const val DISK_CACHE_DIR_NAME: String = "files_thumbs"

  /** Single compact max-edge pixel target shared across Files list rows, grid tiles, and dialogs. */
  const val THUMBNAIL_MAX_PX: Int = 224

  internal const val MAX_MEMORY_CACHE_ENTRIES: Int = 250
  internal const val MAX_DISK_CACHE_FILES: Int = 2000
  internal const val MAX_DISK_CACHE_BYTES: Long = 20L * 1024L * 1024L
  internal const val MAX_NEGATIVE_CACHE_ENTRIES: Int = 512
  private const val PREFETCH_RAM_WARM_COUNT: Int = 36
  private const val DISK_PRUNE_WRITE_INTERVAL: Int = 48
  private const val MIN_EXIF_THUMB_EDGE_PX: Int = 128

  val SUPPORTED_IMAGE_EXTENSIONS: Set<String> = setOf(
    "jpg", "jpeg", "jpe", "jfif", "png", "webp", "gif", "bmp", "dib",
    "heic", "heif", "avif", "tiff", "tif", "ico",
  )

  val SUPPORTED_VIDEO_EXTENSIONS: Set<String> = setOf(
    "mp4", "m4v", "mkv", "mov", "qt", "webm", "avi",
    "3gp", "3gpp", "flv", "mpeg", "mpg", "ts", "mts", "m2ts",
  )

  private val OPAQUE_IMAGE_EXTENSIONS: Set<String> = setOf(
    "jpg", "jpeg", "jpe", "jfif", "bmp", "dib",
  )

  private val maxMemoryCacheBytes: Long by lazy {
    val maxHeap = Runtime.getRuntime().maxMemory()
    if (maxHeap > 0L) {
      (maxHeap / 16L).coerceIn(8L * 1024L * 1024L, 16L * 1024L * 1024L)
    } else {
      12L * 1024L * 1024L
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private val visibleDecodeDispatcher = Dispatchers.IO.limitedParallelism(3)

  @OptIn(ExperimentalCoroutinesApi::class)
  private val backgroundPrefetchDispatcher = Dispatchers.IO.limitedParallelism(2)

  private val activeVisibleDecodeCount = AtomicInteger(0)
  private val inFlightDecodeLocks = ConcurrentHashMap<String, Any>()

  @Volatile
  private var diskCacheDir: File? = null
  private val diskCacheWriteCounter = AtomicInteger(0)

  private val memoryCacheLock = Any()
  private var currentMemoryCacheBytes: Long = 0L
  private val memoryCacheSizes = HashMap<String, Int>()
  private val memoryCache = LinkedHashMap<String, Bitmap>(128, 0.75f, true)

  private val negativeCacheLock = Any()
  private val negativeCache = LinkedHashMap<String, Boolean>(64, 0.75f, true)

  /**
   * Configures the persistent disk cache directory for Files thumbnails
   * (`File(context.cacheDir, "files_thumbs")`).
   */
  fun configureDiskCache(context: Context) {
    configureDiskCacheDir(File(context.cacheDir, DISK_CACHE_DIR_NAME))
  }

  /**
   * Configures the persistent disk cache directory directly (also usable in unit tests).
   */
  fun configureDiskCacheDir(cacheDir: File) {
    if (diskCacheDir?.absolutePath == cacheDir.absolutePath) return
    diskCacheDir = cacheDir
  }

  fun isImageFile(file: File): Boolean {
    if (file.isDirectory) return false
    return file.extension.lowercase(Locale.ROOT) in SUPPORTED_IMAGE_EXTENSIONS
  }

  fun isVideoFile(file: File): Boolean {
    if (file.isDirectory) return false
    return file.extension.lowercase(Locale.ROOT) in SUPPORTED_VIDEO_EXTENSIONS
  }

  fun supportsThumbnail(file: File): Boolean {
    if (file.isDirectory) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in SUPPORTED_IMAGE_EXTENSIONS || ext in SUPPORTED_VIDEO_EXTENSIONS
  }

  fun supportsThumbnail(item: FileItem): Boolean {
    if (item.isDirectory) return false
    val ext = item.extension.lowercase(Locale.ROOT)
    return ext in SUPPORTED_IMAGE_EXTENSIONS || ext in SUPPORTED_VIDEO_EXTENSIONS
  }

  /**
   * Returns `true` while visible thumbnail decodes are actively running so directory-level
   * background prefetch yields CPU and disk I/O.
   */
  fun isVisibleDecodingActive(): Boolean = activeVisibleDecodeCount.get() > 0

  internal fun cacheKey(
    path: String,
    lastModifiedMs: Long,
    sizeBytes: Long,
    maxPx: Int = THUMBNAIL_MAX_PX,
  ): String = "$path:$lastModifiedMs:$sizeBytes:$maxPx"

  internal fun cacheKey(
    file: File,
    lastModifiedMs: Long = -1L,
    sizeBytes: Long = -1L,
    maxPx: Int = THUMBNAIL_MAX_PX,
  ): String {
    val resolvedMod = if (lastModifiedMs > 0L) lastModifiedMs else file.lastModified()
    val resolvedSize = if (sizeBytes >= 0L) sizeBytes else file.length()
    return cacheKey(file.absolutePath, resolvedMod, resolvedSize, maxPx)
  }

  internal fun diskCacheFileForKey(key: String): File? {
    val dir = diskCacheDir ?: return null
    val digest = try {
      MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
    } catch (_: Throwable) {
      return null
    }
    val hex = StringBuilder(32)
    for (i in 0 until 16) {
      val b = digest[i].toInt() and 0xFF
      hex.append(Character.forDigit(b ushr 4, 16))
      hex.append(Character.forDigit(b and 0x0F, 16))
    }
    return File(dir, "$hex.thumb")
  }

  /**
   * Fast main-thread-safe lookup in the in-memory LRU cache.
   */
  fun getCachedThumbnail(
    file: File,
    lastModifiedMs: Long = -1L,
    sizeBytes: Long = -1L,
  ): Bitmap? {
    val key = cacheKey(file, lastModifiedMs, sizeBytes)
    synchronized(memoryCacheLock) {
      return memoryCache[key]
    }
  }

  fun getCachedThumbnail(item: FileItem): Bitmap? {
    if (!supportsThumbnail(item)) return null
    return getCachedThumbnail(item.file, item.lastModifiedMs, item.sizeBytes)
  }

  internal fun isKnownFailed(key: String): Boolean {
    synchronized(negativeCacheLock) {
      return negativeCache.containsKey(key)
    }
  }

  internal fun markFailed(key: String) {
    synchronized(negativeCacheLock) {
      negativeCache[key] = true
      val iter = negativeCache.entries.iterator()
      while (negativeCache.size > MAX_NEGATIVE_CACHE_ENTRIES && iter.hasNext()) {
        iter.next()
        iter.remove()
      }
    }
  }

  private fun clearFailed(key: String) {
    synchronized(negativeCacheLock) {
      negativeCache.remove(key)
    }
  }

  /**
   * Evicts cached entries associated with [path] from the in-memory and negative caches
   * (e.g. after deleting, moving, or renaming a file).
   */
  fun invalidatePath(path: String) {
    val prefix = "$path:"
    synchronized(memoryCacheLock) {
      val iter = memoryCache.entries.iterator()
      while (iter.hasNext()) {
        val entry = iter.next()
        if (entry.key.startsWith(prefix)) {
          val removedBytes = memoryCacheSizes.remove(entry.key) ?: 0
          currentMemoryCacheBytes = (currentMemoryCacheBytes - removedBytes).coerceAtLeast(0L)
          iter.remove()
        }
      }
    }
    synchronized(negativeCacheLock) {
      val iter = negativeCache.entries.iterator()
      while (iter.hasNext()) {
        if (iter.next().key.startsWith(prefix)) {
          iter.remove()
        }
      }
    }
  }

  /**
   * Clears in-memory and negative caches (and optionally removes files from the disk cache).
   */
  fun clearCaches(clearDisk: Boolean = false) {
    synchronized(memoryCacheLock) {
      memoryCache.clear()
      memoryCacheSizes.clear()
      currentMemoryCacheBytes = 0L
    }
    synchronized(negativeCacheLock) {
      negativeCache.clear()
    }
    if (clearDisk) {
      val dir = diskCacheDir ?: return
      try {
        dir.listFiles { f -> f.isFile && (f.name.endsWith(".thumb") || f.name.endsWith(".tmp")) }
          ?.forEach { runCatching { it.delete() } }
      } catch (_: Throwable) {
        // Best-effort cleanup
      }
    }
  }

  /**
   * Asynchronously loads a thumbnail for a visible file item on the high-priority visible decode
   * pool, checking RAM cache → disk cache → decoding from source media.
   */
  suspend fun loadThumbnailAsync(
    file: File,
    lastModifiedMs: Long = -1L,
    sizeBytes: Long = -1L,
  ): Bitmap? {
    if (!supportsThumbnail(file)) return null
    val key = cacheKey(file, lastModifiedMs, sizeBytes)
    synchronized(memoryCacheLock) {
      memoryCache[key]?.let { return it }
    }
    if (isKnownFailed(key)) return null

    return withContext(visibleDecodeDispatcher) {
      ensureActive()
      activeVisibleDecodeCount.incrementAndGet()
      try {
        decodeAndCacheThumbnail(
          file = file,
          key = key,
          populateMemoryCache = true,
        )
      } finally {
        activeVisibleDecodeCount.decrementAndGet()
      }
    }
  }

  /**
   * Directory-scoped background caching: warms the persistent `files_thumbs` disk cache (and RAM
   * cache for the first [PREFETCH_RAM_WARM_COUNT] media items) for image/video files in the
   * currently opened folder. Yields automatically whenever visible decodes are active and cancels
   * immediately when the caller's coroutine scope cancels (e.g. on folder navigation).
   */
  suspend fun prefetchDirectoryThumbnails(
    items: List<FileItem>,
    maxItems: Int = 150,
  ) = withContext(backgroundPrefetchDispatcher) {
    var prefetchedCount = 0
    for (item in items) {
      ensureActive()
      if (prefetchedCount >= maxItems) break
      if (!supportsThumbnail(item)) continue

      while (isVisibleDecodingActive()) {
        ensureActive()
        delay(80L)
      }

      val key = cacheKey(item.file, item.lastModifiedMs, item.sizeBytes)
      val inRam = synchronized(memoryCacheLock) { memoryCache.containsKey(key) }
      if (inRam || isKnownFailed(key)) continue

      val diskFile = diskCacheFileForKey(key)
      val onDisk = diskFile != null && diskFile.exists() && diskFile.isFile
      if (onDisk) {
        // Already cached on disk; warm RAM only for the top viewport items
        if (prefetchedCount < PREFETCH_RAM_WARM_COUNT) {
          val preferRgb565 = isVideoFile(item.file) || isOpaqueImage(item.file)
          readThumbnailFromDisk(key, preferRgb565)?.let { bmp ->
            putMemoryCache(key, bmp)
          }
        }
        prefetchedCount++
        continue
      }

      decodeAndCacheThumbnail(
        file = item.file,
        key = key,
        populateMemoryCache = prefetchedCount < PREFETCH_RAM_WARM_COUNT,
      )
      prefetchedCount++
    }
  }

  private fun decodeAndCacheThumbnail(
    file: File,
    key: String,
    populateMemoryCache: Boolean,
  ): Bitmap? {
    if (!file.exists() || !file.isFile) return null
    synchronized(memoryCacheLock) {
      memoryCache[key]?.let { return it }
    }
    if (isKnownFailed(key)) return null

    val keyLock = inFlightDecodeLocks.computeIfAbsent(key) { Any() }
    return try {
      synchronized(keyLock) {
        synchronized(memoryCacheLock) {
          memoryCache[key]?.let { return it }
        }
        if (isKnownFailed(key)) return null

        val isVideo = isVideoFile(file)
        val preferRgb565 = isVideo || isOpaqueImage(file)

        // 1. Check persistent disk cache
        readThumbnailFromDisk(key, preferRgb565)?.let { diskBmp ->
          if (populateMemoryCache) {
            putMemoryCache(key, diskBmp)
          }
          return diskBmp
        }

        // 2. Decode downsampled thumbnail from source file
        val decoded = if (isVideo) {
          decodeVideoThumbnail(file, THUMBNAIL_MAX_PX)
        } else {
          decodeImageThumbnail(file, THUMBNAIL_MAX_PX)
        }

        if (decoded != null) {
          clearFailed(key)
          writeThumbnailToDisk(key, decoded)
          if (populateMemoryCache) {
            putMemoryCache(key, decoded)
          }
        } else {
          markFailed(key)
        }
        decoded
      }
    } finally {
      inFlightDecodeLocks.remove(key, keyLock)
    }
  }

  private fun isOpaqueImage(file: File): Boolean =
    file.extension.lowercase(Locale.ROOT) in OPAQUE_IMAGE_EXTENSIONS

  internal fun resolveScaledDimensions(
    srcWidth: Int,
    srcHeight: Int,
    maxEdgePx: Int,
  ): Pair<Int, Int> {
    if (srcWidth <= 0 || srcHeight <= 0 || maxEdgePx <= 0) {
      return maxEdgePx.coerceAtLeast(1) to maxEdgePx.coerceAtLeast(1)
    }
    val longest = maxOf(srcWidth, srcHeight)
    if (longest <= maxEdgePx) return srcWidth to srcHeight
    val scale = maxEdgePx.toFloat() / longest.toFloat()
    val dstW = (srcWidth * scale).roundToInt().coerceAtLeast(1)
    val dstH = (srcHeight * scale).roundToInt().coerceAtLeast(1)
    return dstW to dstH
  }

  internal fun computeInSampleSize(
    srcWidth: Int,
    srcHeight: Int,
    targetMaxPx: Int,
  ): Int {
    if (srcWidth <= 0 || srcHeight <= 0 || targetMaxPx <= 0) return 1
    var sampleSize = 1
    val longest = maxOf(srcWidth, srcHeight)
    val upperThreshold = (targetMaxPx * 1.4f).roundToInt().coerceAtLeast(targetMaxPx)
    while ((longest / sampleSize) > upperThreshold) {
      sampleSize *= 2
    }
    return sampleSize
  }

  internal fun resolveVideoDisplayDimensions(
    rawWidth: Int,
    rawHeight: Int,
    rotationDegrees: Int,
  ): Pair<Int, Int> {
    val norm = ((rotationDegrees % 360) + 360) % 360
    return if (norm == 90 || norm == 270) rawHeight to rawWidth else rawWidth to rawHeight
  }

  private fun decodeImageThumbnail(file: File, targetMaxPx: Int): Bitmap? {
    return try {
      val ext = file.extension.lowercase(Locale.ROOT)
      var exifOrientation: Int? = null

      // Fast path: JPEG embedded EXIF thumbnail (typically 160x120 / 320x240)
      if (ext == "jpg" || ext == "jpeg" || ext == "jpe" || ext == "jfif") {
        try {
          val exif = ExifInterface(file.absolutePath)
          val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
          exifOrientation = orientation
          if (exif.hasThumbnail()) {
            val thumbBytes = exif.thumbnailBytes
            if (thumbBytes != null && thumbBytes.isNotEmpty()) {
              val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
              BitmapFactory.decodeByteArray(thumbBytes, 0, thumbBytes.size, bounds)
              if (maxOf(bounds.outWidth, bounds.outHeight) >= MIN_EXIF_THUMB_EDGE_PX) {
                val opts = BitmapFactory.Options().apply {
                  inPreferredConfig = Bitmap.Config.RGB_565
                }
                val thumbBmp = BitmapFactory.decodeByteArray(thumbBytes, 0, thumbBytes.size, opts)
                if (thumbBmp != null) {
                  val oriented = applyExifOrientation(thumbBmp, orientation)
                  return scaleDownIfNeeded(oriented, targetMaxPx)
                }
              }
            }
          }
        } catch (_: Throwable) {
          // Fall back to full-file downsampled decode
        }
      }

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(file.absolutePath, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        return null
      }

      val preferRgb565 = isOpaqueImage(file)
      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetMaxPx)
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
      }
      val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
      val orientation = exifOrientation ?: readExifOrientation(file)
      val oriented = applyExifOrientation(decoded, orientation)
      scaleDownIfNeeded(oriented, targetMaxPx)
    } catch (_: Throwable) {
      null
    }
  }

  private fun readExifOrientation(file: File): Int {
    return try {
      ExifInterface(file.absolutePath).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL,
      )
    } catch (_: Throwable) {
      ExifInterface.ORIENTATION_NORMAL
    }
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.setScale(-1f, 1f)
        matrix.postRotate(270f)
      }
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.setScale(-1f, 1f)
        matrix.postRotate(90f)
      }
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
      else -> return bitmap
    }
    return try {
      val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
      if (transformed !== bitmap) {
        bitmap.recycle()
      }
      transformed
    } catch (_: Throwable) {
      bitmap
    }
  }

  private fun decodeVideoThumbnail(file: File, targetMaxPx: Int): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(file.absolutePath)
      val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        val metaW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val metaH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val metaRot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val (dispW, dispH) = resolveVideoDisplayDimensions(metaW, metaH, metaRot)
        val (dstW, dstH) = if (dispW > 0 && dispH > 0) {
          resolveScaledDimensions(dispW, dispH, targetMaxPx)
        } else {
          targetMaxPx to targetMaxPx
        }
        retriever.getScaledFrameAtTime(
          0L,
          MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
          dstW.coerceAtLeast(32),
          dstH.coerceAtLeast(32),
        ) ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
          ?: retriever.getFrameAtTime(-1L)
      } else {
        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
          ?: retriever.getFrameAtTime(-1L)
      } ?: return null

      scaleDownIfNeeded(rawFrame, targetMaxPx)
    } catch (_: Throwable) {
      null
    } finally {
      runCatching { retriever.release() }
    }
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
    val longest = maxOf(bitmap.width, bitmap.height)
    if (longest <= maxEdgePx || bitmap.width <= 0 || bitmap.height <= 0) return bitmap
    val (dstW, dstH) = resolveScaledDimensions(bitmap.width, bitmap.height, maxEdgePx)
    return try {
      val scaled = Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
      if (scaled !== bitmap) {
        bitmap.recycle()
      }
      scaled
    } catch (_: Throwable) {
      bitmap
    }
  }

  private fun estimateBitmapBytes(bitmap: Bitmap): Int {
    return try {
      val alloc = bitmap.allocationByteCount
      if (alloc > 0) {
        alloc
      } else {
        val bpp = if (bitmap.config == Bitmap.Config.RGB_565) 2 else 4
        (bitmap.width.coerceAtLeast(1) * bitmap.height.coerceAtLeast(1) * bpp).coerceAtLeast(1024)
      }
    } catch (_: Throwable) {
      1024
    }
  }

  private fun putMemoryCache(key: String, bitmap: Bitmap) {
    val sizeBytes = estimateBitmapBytes(bitmap)
    synchronized(memoryCacheLock) {
      val prevSize = memoryCacheSizes.remove(key)
      if (prevSize != null) {
        currentMemoryCacheBytes = (currentMemoryCacheBytes - prevSize).coerceAtLeast(0L)
      }
      memoryCache[key] = bitmap
      memoryCacheSizes[key] = sizeBytes
      currentMemoryCacheBytes += sizeBytes

      val iter = memoryCache.entries.iterator()
      while (iter.hasNext() &&
        (memoryCache.size > MAX_MEMORY_CACHE_ENTRIES ||
          (currentMemoryCacheBytes > maxMemoryCacheBytes && memoryCache.size > 1))
      ) {
        val eldest = iter.next()
        val removedBytes = memoryCacheSizes.remove(eldest.key) ?: 0
        currentMemoryCacheBytes = (currentMemoryCacheBytes - removedBytes).coerceAtLeast(0L)
        iter.remove()
      }
    }
  }

  private fun readThumbnailFromDisk(key: String, preferRgb565: Boolean): Bitmap? {
    val cacheFile = diskCacheFileForKey(key) ?: return null
    if (!cacheFile.exists() || !cacheFile.isFile) return null
    return try {
      val opts = BitmapFactory.Options().apply {
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
      }
      BitmapFactory.decodeFile(cacheFile.absolutePath, opts)?.also {
        runCatching { cacheFile.setLastModified(System.currentTimeMillis()) }
      }
    } catch (_: Throwable) {
      null
    }
  }

  private fun writeThumbnailToDisk(key: String, bitmap: Bitmap) {
    val cacheFile = diskCacheFileForKey(key) ?: return
    val dir = cacheFile.parentFile ?: return
    try {
      if (!dir.exists()) {
        dir.mkdirs()
      }
      val tmpFile = File(dir, "${cacheFile.name}.${System.nanoTime()}.tmp")
      val usePng = bitmap.hasAlpha()
      val format = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
      val quality = if (usePng) 100 else 78
      val written = FileOutputStream(tmpFile).use { out ->
        bitmap.compress(format, quality, out)
      }
      if (written) {
        if (!tmpFile.renameTo(cacheFile)) {
          tmpFile.copyTo(cacheFile, overwrite = true)
          tmpFile.delete()
        }
        if (diskCacheWriteCounter.incrementAndGet() % DISK_PRUNE_WRITE_INTERVAL == 0) {
          pruneDiskCacheIfNeeded(dir)
        }
      } else {
        tmpFile.delete()
      }
    } catch (_: Throwable) {
      // Non-fatal: disk cache is best-effort
    }
  }

  internal fun pruneDiskCacheIfNeeded(
    dir: File,
    maxFiles: Int = MAX_DISK_CACHE_FILES,
    maxBytes: Long = MAX_DISK_CACHE_BYTES,
  ) {
    try {
      val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".thumb") } ?: return
      var totalBytes = files.sumOf { it.length() }
      if (files.size <= maxFiles && totalBytes <= maxBytes) return

      val targetFiles = (maxFiles * 0.8).toInt().coerceAtLeast(1)
      val targetBytes = (maxBytes * 0.8).toLong().coerceAtLeast(1L)
      val oldestFirst = files.sortedBy { it.lastModified() }
      var remaining = files.size
      for (file in oldestFirst) {
        if (remaining <= targetFiles && totalBytes <= targetBytes) break
        val len = file.length()
        if (file.delete()) {
          remaining--
          totalBytes = (totalBytes - len).coerceAtLeast(0L)
        }
      }
    } catch (_: Throwable) {
      // Best-effort cleanup
    }
  }
}
