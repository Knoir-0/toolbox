package dev.knoir.toolbox.ui.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import androidx.compose.ui.graphics.Color
import dev.knoir.toolbox.ui.main.NavigationPreferencesBridge
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.main.Tool
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

const val GALLERY_PREFS_NAME = "gallery_tool_preferences"
const val PREF_KEY_GALLERY_FOLDERS = "gallery_loaded_folders"
const val PREF_KEY_GALLERY_VIEW_MODE = "gallery_view_mode"
const val PREF_KEY_GALLERY_ALBUMS_PER_ROW = "gallery_albums_per_row"
const val PREF_KEY_GALLERY_SORT_ORDER = "gallery_sort_order"
const val PREF_KEY_GALLERY_GROUP_OPTION = "gallery_group_option"
const val PREF_KEY_GALLERY_DEFAULT_SORT_GROUP = "gallery_default_sort_group"
const val PREF_PREFIX_GALLERY_FOLDER_SORT_GROUP = "gallery_folder_sort_group_"
const val PREF_KEY_GRANTED_GALLERY_FOLDERS = "granted_gallery_folders"
const val PREF_KEY_GRANTED_GALLERY_FOLDER_PATHS = "granted_gallery_folder_paths"
const val PREF_KEY_GALLERY_FOLDER_PILLS = "gallery_folder_pills"
const val GALLERY_ROOT_FOLDER_KEY = "__gallery_root__"
const val GALLERY_ALBUMS_PILL_NAME = "Albums"

const val DEFAULT_DCIM_FOLDER_NAME = "DCIM"
const val DEFAULT_DCIM_PILL_LABEL = "Camera"
const val DEFAULT_PICTURES_FOLDER_NAME = "Pictures"
const val DEFAULT_GALLERY_DOWNLOADS_FOLDER_NAME = "Download"

const val DEFAULT_DCIM_FOLDER_DISPLAY = "/DCIM"
const val DEFAULT_PICTURES_FOLDER_DISPLAY = "/Pictures"
const val DEFAULT_GALLERY_DOWNLOADS_FOLDER_DISPLAY = "/Download"

const val MIN_ALBUMS_PER_ROW = 2
const val MAX_ALBUMS_PER_ROW = 5
const val DEFAULT_ALBUMS_PER_ROW = 3

const val MIN_PHOTO_ZOOM = 0.5f
const val DEFAULT_PHOTO_ZOOM = 1f
const val DOUBLE_TAP_PHOTO_ZOOM = 2.5f
const val MAX_PHOTO_ZOOM = 5f
const val PHOTO_ZOOMED_IN_THRESHOLD = 1.02f

data class PhotoDoubleTapZoomResult(
  val zoomScale: Float,
  val panOffsetX: Float,
  val panOffsetY: Float,
)

const val DEFAULT_VIDEO_PREVIEW_PLAY_DURATION_MS = 4_500L
const val DEFAULT_VIDEO_PREVIEW_CYCLE_PAUSE_DURATION_MS = 3_000L
const val DEFAULT_VIDEO_PREVIEW_SCROLL_OUT_COOLDOWN_MS = 2_500L

/**
 * Playback phases for inline muted video previews while browsing/scrolling the Gallery:
 * - [IDLE]: No videos currently in view or inline preview disabled.
 * - [PLAYING]: Playing a muted preview of the current active video in view (for 3–6s).
 * - [CYCLE_PAUSE]: All videos currently in view have finished their preview; pausing (for 3s)
 *   before starting again with the first video in view.
 * - [SCROLL_COOLDOWN]: The video that was playing was scrolled out of view; pausing (for 2–3s
 *   after the user stops scrolling) before starting again with the first video currently in view.
 */
enum class GalleryVideoPreviewPhase {
  IDLE,
  PLAYING,
  CYCLE_PAUSE,
  SCROLL_COOLDOWN,
}

/**
 * Immutable state snapshot for the inline muted video preview scheduler in the Gallery.
 */
data class GalleryVideoPreviewState(
  val phase: GalleryVideoPreviewPhase = GalleryVideoPreviewPhase.IDLE,
  val activeVideoPath: String? = null,
  val playedInCurrentCycle: Set<String> = emptySet(),
  val playSessionToken: Int = 0,
)

val DEFAULT_GALLERY_FOLDER_NAMES: List<String> = listOf(
  DEFAULT_DCIM_FOLDER_NAME,
  DEFAULT_PICTURES_FOLDER_NAME,
)

val FULL_FILES_DEFAULT_GALLERY_FOLDER_NAMES: List<String> = listOf(
  DEFAULT_DCIM_FOLDER_NAME,
  DEFAULT_PICTURES_FOLDER_NAME,
  DEFAULT_GALLERY_DOWNLOADS_FOLDER_NAME,
)

val DEFAULT_GALLERY_FOLDER_DISPLAY_PATHS: List<String> = listOf(
  DEFAULT_DCIM_FOLDER_DISPLAY,
  DEFAULT_PICTURES_FOLDER_DISPLAY,
)

val FULL_FILES_DEFAULT_GALLERY_FOLDER_DISPLAY_PATHS: List<String> = listOf(
  DEFAULT_DCIM_FOLDER_DISPLAY,
  DEFAULT_PICTURES_FOLDER_DISPLAY,
  DEFAULT_GALLERY_DOWNLOADS_FOLDER_DISPLAY,
)

const val DEFAULT_NEW_ALBUM_FOLDER_NAME: String = "Pictures"

/**
 * Default folders accessed by the Gallery tool (`DCIM`, `Pictures`, and `Download` when full files permission is granted).
 */
enum class GalleryDefaultFolder(
  val folderName: String,
  val displayPath: String,
  val pillLabel: String = folderName,
  val requiresFullFilesPermission: Boolean = false,
) {
  DCIM(
    folderName = DEFAULT_DCIM_FOLDER_NAME,
    displayPath = DEFAULT_DCIM_FOLDER_DISPLAY,
    pillLabel = DEFAULT_DCIM_PILL_LABEL,
  ),
  PICTURES(
    folderName = DEFAULT_PICTURES_FOLDER_NAME,
    displayPath = DEFAULT_PICTURES_FOLDER_DISPLAY,
  ),
  DOWNLOADS(
    folderName = DEFAULT_GALLERY_DOWNLOADS_FOLDER_NAME,
    displayPath = DEFAULT_GALLERY_DOWNLOADS_FOLDER_DISPLAY,
    requiresFullFilesPermission = true,
  ),
  ;

  companion object {
    val DEFAULT: GalleryDefaultFolder = DCIM

    fun defaultEntries(hasFullFilesPermission: Boolean = false): List<GalleryDefaultFolder> {
      return if (hasFullFilesPermission) {
        entries
      } else {
        entries.filterNot { it.requiresFullFilesPermission }
      }
    }

    fun fromPathOrName(pathOrName: String?): GalleryDefaultFolder? {
      if (pathOrName.isNullOrBlank()) return null
      val decoded = try {
        URLDecoder.decode(pathOrName, "UTF-8")
      } catch (_: Throwable) {
        pathOrName
      }
      val cleaned = decoded
        .trim()
        .trim('/')
        .substringAfterLast('/')
        .substringAfterLast(':')
        .trim()
      return when {
        cleaned.equals(DEFAULT_DCIM_FOLDER_NAME, ignoreCase = true) ||
          cleaned.equals(DCIM.name, ignoreCase = true) -> DCIM
        cleaned.equals(DEFAULT_PICTURES_FOLDER_NAME, ignoreCase = true) ||
          cleaned.equals(PICTURES.name, ignoreCase = true) -> PICTURES
        cleaned.equals(DEFAULT_GALLERY_DOWNLOADS_FOLDER_NAME, ignoreCase = true) ||
          cleaned.equals("Downloads", ignoreCase = true) ||
          cleaned.equals(DOWNLOADS.name, ignoreCase = true) -> DOWNLOADS
        else -> null
      }
    }
  }

  fun toGalleryFolder(): GalleryFolder = GalleryFolder(
    folderName = folderName,
    displayPath = displayPath,
  )
}

/**
 * Represents a folder navigation pill in the Gallery tool (either one of the default folders
 * `DCIM`, `Pictures`, `Download` or a user-added custom folder via Android's scoped storage access).
 */
data class GalleryFolder(
  val folderName: String,
  val displayPath: String,
  val treeUri: String? = null,
  val customAbsolutePath: String? = null,
) {
  val defaultFolder: GalleryDefaultFolder?
    get() = if (customAbsolutePath == null && displayPath.count { it == '/' } <= 1) {
      GalleryDefaultFolder.fromPathOrName(displayPath)
    } else {
      null
    }

  val isDefault: Boolean
    get() = defaultFolder != null

  val isCustom: Boolean
    get() = !isDefault

  val pillLabel: String
    get() = defaultFolder?.pillLabel ?: folderName
}

val DEFAULT_GALLERY_FOLDERS: List<GalleryFolder> =
  GalleryDefaultFolder.defaultEntries(hasFullFilesPermission = false).map { it.toGalleryFolder() }

val FULL_FILES_DEFAULT_GALLERY_FOLDERS: List<GalleryFolder> =
  GalleryDefaultFolder.defaultEntries(hasFullFilesPermission = true).map { it.toGalleryFolder() }

/**
 * Presentation modes for the Gallery tool:
 * - [TILE]: Default grid view (3 to 6 albums per row) with cover photo tile and folder label underneath.
 * - [LIST]: Secondary list view with album cover photo icon on the left and folder label to the right.
 */
enum class GalleryViewMode(val displayName: String) {
  TILE("Tile"),
  LIST("List"),
  ;

  companion object {
    val DEFAULT: GalleryViewMode = TILE

    fun fromNameOrDefault(name: String?): GalleryViewMode {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Sorting options for albums and photos in the Gallery tool.
 */
enum class GallerySortOrder(val displayName: String) {
  DATE_DESC("Date (Newest first)"),
  DATE_ASC("Date (Oldest first)"),
  NAME_ASC("Name (A to Z)"),
  NAME_DESC("Name (Z to A)"),
  SIZE_DESC("Size (Largest first)"),
  SIZE_ASC("Size (Smallest first)"),
  RANDOM("Random"),
  ;

  companion object {
    val DEFAULT: GallerySortOrder = DATE_DESC

    fun fromNameOrDefault(name: String?): GallerySortOrder {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Grouping options for organizing media in the Gallery tool:
 * - [FOLDERS]: Groups albums and photos by the default root folders (`DCIM` and `Pictures`).
 * - [DATE]: Groups photos & videos chronologically (Today, Yesterday, This Week, Month & Year).
 * - [MEDIA_TYPE]: Groups items into Photos, Videos, GIFs, and Screenshots.
 * - [SMART_TAGS]: Groups items by detected smart tags (Receipts, Documents, QR Codes, visual labels, Untagged).
 * - [NONE]: Un-nested view (default) combining `Pictures` and `DCIM` without group headers.
 */
enum class GalleryGroupOption(val displayName: String) {
  FOLDERS("Folders"),
  DATE("Date"),
  MEDIA_TYPE("Media Type"),
  SMART_TAGS("Smart Tags"),
  NONE("None"),
  ;

  companion object {
    val DEFAULT: GalleryGroupOption = NONE

    fun fromNameOrDefault(name: String?): GalleryGroupOption {
      if (name.isNullOrBlank()) return DEFAULT
      return entries.find { it.name.equals(name.trim(), ignoreCase = true) } ?: DEFAULT
    }
  }
}

/**
 * Holds a combined group-by and sort-by configuration for a gallery folder/album or default preference.
 */
data class GallerySortGroupConfig(
  val groupOption: GalleryGroupOption = GalleryGroupOption.DEFAULT,
  val sortOrder: GallerySortOrder = GallerySortOrder.DEFAULT,
)

/**
 * Represents a grouped section of [GalleryPhoto] items under a common [title] header.
 */
data class GalleryPhotoGroup(
  val title: String,
  val photos: List<GalleryPhoto>,
)

/**
 * Represents a root-folder group (such as `"DCIM"` or `"Pictures"`) containing that root folder's
 * [albums] and direct [photos].
 */
data class GalleryFolderGroup(
  val title: String,
  val albums: List<GalleryAlbum>,
  val photos: List<GalleryPhoto>,
) {
  val totalCount: Int get() = albums.size + photos.size
}

/**
 * Represents an individual photo file inside an album.
 */
data class GalleryPhoto(
  val file: File,
  val name: String,
  val path: String,
  val sizeBytes: Long,
  val lastModifiedMs: Long,
  val extension: String,
) {
  val sizeFormatted: String get() = FileManagerEngine.formatFileSize(sizeBytes)
  val timestampFormatted: String get() = FileManagerEngine.formatTimestamp(lastModifiedMs)
  val isVideo: Boolean get() = VideoEditorEngine.isVideoFile(file)
  val isAnimatedImage: Boolean get() = GalleryEngine.isAnimatedImageFile(file)
  val supportsInlinePreview: Boolean get() = isVideo || isAnimatedImage
}

/**
 * Represents an album (folder) in the Gallery, including its most recent photo and nested counts.
 * When multiple root folders (such as `Pictures` and `DCIM`) are un-nested as if they were the same folder,
 * same-named subfolders across those roots are unified via [directories].
 */
data class GalleryAlbum(
  val directory: File,
  val name: String,
  val path: String,
  val mostRecentPhoto: File?,
  val directPhotoCount: Int,
  val totalPhotoCount: Int,
  val subAlbumCount: Int,
  val lastModifiedMs: Long,
  val directories: List<File> = listOf(directory),
  val bypassNoMedia: Boolean = false,
) {
  val hasNestedAlbums: Boolean get() = subAlbumCount > 0

  val summaryText: String
    get() = when {
      subAlbumCount > 0 && totalPhotoCount > 0 -> {
        val photoLabel = if (totalPhotoCount == 1) "1 photo" else "$totalPhotoCount photos"
        val albumLabel = if (subAlbumCount == 1) "1 folder" else "$subAlbumCount folders"
        "$photoLabel • $albumLabel"
      }
      subAlbumCount > 0 -> {
        if (subAlbumCount == 1) "1 folder" else "$subAlbumCount folders"
      }
      else -> {
        if (totalPhotoCount == 1) "1 photo" else "$totalPhotoCount photos"
      }
    }
}

/**
 * Holds the contents of an opened album directory (or merged root directories):
 * its nested sub-albums and direct photos.
 */
data class AlbumContents(
  val directory: File,
  val nestedAlbums: List<GalleryAlbum>,
  val photos: List<GalleryPhoto>,
  val directories: List<File> = listOf(directory),
)

/**
 * Aggregated info for a multi-selection of albums and photos in the Gallery.
 */
data class GalleryBulkSelectionInfo(
  val albumCount: Int,
  val photoCount: Int,
  val totalMediaFileCount: Int,
  val totalSizeBytes: Long,
  val formattedSize: String,
) {
  val totalItems: Int get() = albumCount + photoCount
}

/**
 * Clipboard operation for multi-selected albums and photos in the Gallery.
 */
enum class GalleryClipboardOperation {
  COPY,
  CUT,
}

/**
 * Holds albums and photos cut or copied from the Gallery for pasting into another album/folder.
 */
data class GalleryClipboardState(
  val operation: GalleryClipboardOperation,
  val albums: List<GalleryAlbum>,
  val photos: List<GalleryPhoto>,
) {
  val totalCount: Int get() = albums.size + photos.size
}

/**
 * Cached recognition metadata for a single photo/media item in the Gallery:
 * - [ocrText]: Recognized text extracted via ML Kit Text Recognition v2 (or embedded PNG text).
 * - [barcodePayloads]: Raw QR code and 1D/2D barcode payloads decoded via ZXing.
 * - [barcodeSummaries]: Human-readable summaries for each decoded code (e.g. `"QR Code: https://..."`).
 * - [autoTags]: Combined automatic tags from ML Kit Image Labeling, OCR document classification,
 *   QR/barcode payload classification, and file/folder metadata heuristics.
 * - [tagBoundingBoxes]: Normalized (`0f..1f`) spatial bounding boxes in image coordinates for recognized tags.
 * - [tagConfidences]: Optional confidence scores (`0f..1f`) for ML Kit visual recognition tags.
 */
data class GalleryPhotoIndexEntry(
  val path: String,
  val lastModifiedMs: Long,
  val sizeBytes: Long,
  val ocrText: String = "",
  val barcodePayloads: List<String> = emptyList(),
  val barcodeSummaries: List<String> = emptyList(),
  val autoTags: List<String> = emptyList(),
  val tagBoundingBoxes: Map<String, CameraVisionBoundingBox> = emptyMap(),
  val tagConfidences: Map<String, Float> = emptyMap(),
  val indexedAtMs: Long = System.currentTimeMillis(),
) {
  val hasOcrText: Boolean get() = ocrText.isNotBlank()
  val hasBarcodes: Boolean get() = barcodePayloads.isNotEmpty()

  fun matchesSignature(file: File): Boolean {
    return file.lastModified() == lastModifiedMs && file.length() == sizeBytes
  }

  fun toJson(): JSONObject {
    return JSONObject().apply {
      put("path", path)
      put("lastModifiedMs", lastModifiedMs)
      put("sizeBytes", sizeBytes)
      put("ocrText", ocrText)
      put("barcodePayloads", JSONArray(barcodePayloads))
      put("barcodeSummaries", JSONArray(barcodeSummaries))
      put("autoTags", JSONArray(autoTags))
      if (tagBoundingBoxes.isNotEmpty() || tagConfidences.isNotEmpty()) {
        val detectionsArr = JSONArray()
        val allKeys = (tagBoundingBoxes.keys + tagConfidences.keys).distinct()
        for (tag in allKeys) {
          val detObj = JSONObject().apply {
            put("tag", tag)
            tagBoundingBoxes[tag]?.let { box ->
              put("left", box.left.toDouble())
              put("top", box.top.toDouble())
              put("right", box.right.toDouble())
              put("bottom", box.bottom.toDouble())
            }
            tagConfidences[tag]?.let { conf ->
              put("confidence", conf.toDouble())
            }
          }
          detectionsArr.put(detObj)
        }
        put("tagDetections", detectionsArr)
      }
      put("indexedAtMs", indexedAtMs)
    }
  }

  companion object {
    fun fromJson(obj: JSONObject): GalleryPhotoIndexEntry? {
      val path = obj.optString("path", "").trim()
      if (path.isEmpty()) return null
      val lastMod = obj.optLong("lastModifiedMs", 0L)
      val size = obj.optLong("sizeBytes", 0L)
      val ocr = obj.optString("ocrText", "")
      val payloadsArr = obj.optJSONArray("barcodePayloads")
      val payloads = mutableListOf<String>()
      if (payloadsArr != null) {
        for (i in 0 until payloadsArr.length()) {
          val v = payloadsArr.optString(i, "").trim()
          if (v.isNotEmpty()) payloads.add(v)
        }
      }
      val summariesArr = obj.optJSONArray("barcodeSummaries")
      val summaries = mutableListOf<String>()
      if (summariesArr != null) {
        for (i in 0 until summariesArr.length()) {
          val v = summariesArr.optString(i, "").trim()
          if (v.isNotEmpty()) summaries.add(v)
        }
      }
      val tagsArr = obj.optJSONArray("autoTags")
      val tags = mutableListOf<String>()
      if (tagsArr != null) {
        for (i in 0 until tagsArr.length()) {
          val v = tagsArr.optString(i, "").trim()
          if (v.isNotEmpty()) tags.add(v)
        }
      }
      val boxesMap = LinkedHashMap<String, CameraVisionBoundingBox>()
      val confidencesMap = LinkedHashMap<String, Float>()
      val detectionsArr = obj.optJSONArray("tagDetections")
      if (detectionsArr != null) {
        for (i in 0 until detectionsArr.length()) {
          val detObj = detectionsArr.optJSONObject(i) ?: continue
          val tagKey = detObj.optString("tag", "").trim()
          if (tagKey.isEmpty()) continue
          val left = detObj.optDouble("left", Double.NaN).toFloat()
          val top = detObj.optDouble("top", Double.NaN).toFloat()
          val right = detObj.optDouble("right", Double.NaN).toFloat()
          val bottom = detObj.optDouble("bottom", Double.NaN).toFloat()
          if (!left.isNaN() && !top.isNaN() && !right.isNaN() && !bottom.isNaN() && right > left && bottom > top) {
            boxesMap[tagKey] = CameraVisionBoundingBox(
              left = left.coerceIn(0f, 1f),
              top = top.coerceIn(0f, 1f),
              right = right.coerceIn(0f, 1f),
              bottom = bottom.coerceIn(0f, 1f),
            )
          }
          val conf = detObj.optDouble("confidence", Double.NaN).toFloat()
          if (!conf.isNaN()) {
            confidencesMap[tagKey] = conf.coerceIn(0f, 1f)
          }
        }
      }
      val indexedAt = obj.optLong("indexedAtMs", 0L)
      return GalleryPhotoIndexEntry(
        path = path,
        lastModifiedMs = lastMod,
        sizeBytes = size,
        ocrText = ocr,
        barcodePayloads = payloads.distinct(),
        barcodeSummaries = summaries.distinct(),
        autoTags = tags.distinct(),
        tagBoundingBoxes = boxesMap,
        tagConfidences = confidencesMap,
        indexedAtMs = indexedAt,
      )
    }
  }
}

/**
 * Results of searching and filtering Gallery albums and photos by query and/or smart tag.
 */
data class GallerySearchResult(
  val matchingAlbums: List<GalleryAlbum>,
  val matchingPhotos: List<GalleryPhoto>,
  val matchSnippetsByPath: Map<String, String> = emptyMap(),
) {
  val isEmpty: Boolean get() = matchingAlbums.isEmpty() && matchingPhotos.isEmpty()
}

/**
 * Core engine for the Gallery tool:
 * - Resolves default gallery folders (`Pictures` and `DCIM`)
 * - Scans albums and nested folders for the most recent photo cover image
 * - Supports hierarchical navigation into nested albums/folders
 * - Coerces and calculates pinch-to-zoom column density (`3..6` albums per row)
 */
object GalleryEngine {

  val SUPPORTED_IMAGE_EXTENSIONS: Set<String> = setOf(
    "jpg", "jpeg", "jpe", "jfif", "png", "webp", "gif", "bmp", "dib",
    "heic", "heif", "avif", "tiff", "tif", "ico",
  )

  val SUPPORTED_VIDEO_EXTENSIONS: Set<String> = VideoEditorEngine.SUPPORTED_VIDEO_EXTENSIONS

  const val NO_MEDIA_FILE_NAME: String = ".nomedia"

  private const val MAX_THUMBNAIL_CACHE_ENTRIES = 400
  private val maxThumbnailCacheBytes: Long by lazy {
    val maxHeap = Runtime.getRuntime().maxMemory()
    if (maxHeap > 0L) {
      (maxHeap / 8L).coerceIn(32L * 1024L * 1024L, 64L * 1024L * 1024L)
    } else {
      48L * 1024L * 1024L
    }
  }
  private const val MAX_DISK_THUMBNAIL_CACHE_FILES = 3000
  private const val MAX_DISK_THUMBNAIL_CACHE_BYTES = 80L * 1024L * 1024L

  @OptIn(ExperimentalCoroutinesApi::class)
  private val thumbnailDecodeDispatcher = Dispatchers.IO.limitedParallelism(4)

  @OptIn(ExperimentalCoroutinesApi::class)
  private val thumbnailPrefetchDispatcher = Dispatchers.IO.limitedParallelism(2)

  private val activeThumbnailDecodeCount = AtomicInteger(0)
  private val inFlightDecodeLocks = ConcurrentHashMap<String, Any>()
  @Volatile
  private var thumbnailDiskCacheDir: File? = null
  private val diskCacheWriteCounter = AtomicInteger(0)

  private val thumbnailCacheLock = Any()
  private var currentThumbnailCacheBytes: Long = 0L
  private val thumbnailCacheSizes = HashMap<String, Int>()
  private val thumbnailCache = LinkedHashMap<String, Bitmap>(128, 0.75f, true)

  /**
   * Configures the persistent disk thumbnail cache directory (typically `File(context.cacheDir, "gallery_thumbs")`).
   */
  fun configureThumbnailDiskCache(cacheDir: File) {
    if (thumbnailDiskCacheDir?.absolutePath == cacheDir.absolutePath) return
    thumbnailDiskCacheDir = cacheDir
  }

  /**
   * Returns `true` while visible thumbnail decodes are actively in progress so background tasks
   * (e.g. ML Kit indexing or speculative prefetching) can yield CPU and disk I/O.
   */
  fun isThumbnailDecodingActive(): Boolean = activeThumbnailDecodeCount.get() > 0

  /**
   * Returns an appropriate thumbnail target size in pixels for the given tile column count.
   */
  fun recommendedThumbnailSizePx(albumsPerRow: Int): Int {
    return when (coerceAlbumsPerRow(albumsPerRow)) {
      1 -> 512
      2 -> 400
      3 -> 320
      4 -> 260
      else -> 200
    }
  }

  /**
   * Normalizes requested thumbnail sizes into discrete buckets to avoid fragmenting the cache.
   */
  internal fun normalizeThumbnailSizePx(reqSizePx: Int): Int {
    return when {
      reqSizePx <= 220 -> 220
      reqSizePx <= 360 -> 360
      reqSizePx <= 512 -> 512
      else -> reqSizePx.coerceAtMost(1024)
    }
  }

  private fun estimateBitmapSizeBytes(bitmap: Bitmap): Int {
    return try {
      val alloc = bitmap.allocationByteCount
      if (alloc > 0) {
        alloc
      } else {
        val bytesPerPixel = if (bitmap.config == Bitmap.Config.RGB_565) 2 else 4
        (bitmap.width.coerceAtLeast(1) * bitmap.height.coerceAtLeast(1) * bytesPerPixel).coerceAtLeast(1024)
      }
    } catch (_: Throwable) {
      1024
    }
  }

  private fun putCachedThumbnailBitmap(key: String, bitmap: Bitmap) {
    val sizeBytes = estimateBitmapSizeBytes(bitmap)
    synchronized(thumbnailCacheLock) {
      val prevSize = thumbnailCacheSizes.remove(key)
      if (prevSize != null) {
        currentThumbnailCacheBytes = (currentThumbnailCacheBytes - prevSize).coerceAtLeast(0L)
      }
      thumbnailCache[key] = bitmap
      thumbnailCacheSizes[key] = sizeBytes
      currentThumbnailCacheBytes += sizeBytes

      val iterator = thumbnailCache.entries.iterator()
      while (iterator.hasNext() &&
        (thumbnailCache.size > MAX_THUMBNAIL_CACHE_ENTRIES ||
          (currentThumbnailCacheBytes > maxThumbnailCacheBytes && thumbnailCache.size > 1))
      ) {
        val eldest = iterator.next()
        val removedBytes = thumbnailCacheSizes.remove(eldest.key) ?: 0
        currentThumbnailCacheBytes = (currentThumbnailCacheBytes - removedBytes).coerceAtLeast(0L)
        iterator.remove()
      }
    }
  }

  private fun thumbnailCacheKey(
    file: File,
    reqSizePx: Int,
    lastModifiedMs: Long = -1L,
  ): String {
    val bucketSize = normalizeThumbnailSizePx(reqSizePx)
    val modTime = if (lastModifiedMs > 0L) lastModifiedMs else file.lastModified()
    return "${file.absolutePath}:$modTime:$bucketSize"
  }

  private fun diskCacheFileForKey(key: String): File? {
    val dir = thumbnailDiskCacheDir ?: return null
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

  private fun readThumbnailFromDiskCache(key: String, preferRgb565: Boolean): Bitmap? {
    val cacheFile = diskCacheFileForKey(key) ?: return null
    if (!cacheFile.exists() || !cacheFile.isFile) return null
    return try {
      val opts = BitmapFactory.Options().apply {
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
      }
      BitmapFactory.decodeFile(cacheFile.absolutePath, opts)?.also {
        cacheFile.setLastModified(System.currentTimeMillis())
      }
    } catch (_: Throwable) {
      null
    }
  }

  private fun writeThumbnailToDiskCache(key: String, bitmap: Bitmap) {
    val cacheFile = diskCacheFileForKey(key) ?: return
    val dir = cacheFile.parentFile ?: return
    try {
      if (!dir.exists()) {
        dir.mkdirs()
      }
      val tmpFile = File(dir, "${cacheFile.name}.${Thread.currentThread().id}.tmp")
      val usePng = bitmap.hasAlpha()
      val format = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
      val quality = if (usePng) 100 else 82
      val written = FileOutputStream(tmpFile).use { out ->
        bitmap.compress(format, quality, out)
      }
      if (written) {
        if (!tmpFile.renameTo(cacheFile)) {
          tmpFile.copyTo(cacheFile, overwrite = true)
          tmpFile.delete()
        }
        if (diskCacheWriteCounter.incrementAndGet() % 64 == 0) {
          pruneDiskThumbnailCacheIfNeeded(dir)
        }
      } else {
        tmpFile.delete()
      }
    } catch (_: Throwable) {
      // Non-fatal: disk cache is best-effort
    }
  }

  private fun pruneDiskThumbnailCacheIfNeeded(dir: File) {
    try {
      val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".thumb") } ?: return
      var totalBytes = files.sumOf { it.length() }
      if (files.size <= MAX_DISK_THUMBNAIL_CACHE_FILES && totalBytes <= MAX_DISK_THUMBNAIL_CACHE_BYTES) {
        return
      }
      val sortedOldestFirst = files.sortedBy { it.lastModified() }
      var remaining = files.size
      for (file in sortedOldestFirst) {
        if (remaining <= (MAX_DISK_THUMBNAIL_CACHE_FILES * 0.8).toInt() &&
          totalBytes <= (MAX_DISK_THUMBNAIL_CACHE_BYTES * 0.8).toLong()
        ) {
          break
        }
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

  /**
   * Returns a previously decoded thumbnail [Bitmap] from the in-memory LRU cache if available,
   * or `null` if it has not been decoded yet. Safe to call on the main UI thread without blocking.
   */
  fun getCachedThumbnailBitmap(
    file: File,
    reqSizePx: Int = 360,
    lastModifiedMs: Long = -1L,
  ): Bitmap? {
    val key = thumbnailCacheKey(file, reqSizePx, lastModifiedMs)
    synchronized(thumbnailCacheLock) {
      return thumbnailCache[key]
    }
  }

  /**
   * Clears the in-memory album art / thumbnail cache.
   */
  fun clearThumbnailCache() {
    synchronized(thumbnailCacheLock) {
      thumbnailCache.clear()
      thumbnailCacheSizes.clear()
      currentThumbnailCacheBytes = 0L
    }
  }

  /**
   * Coerces an albums-per-row count into the valid range [MIN_ALBUMS_PER_ROW]..[MAX_ALBUMS_PER_ROW] (2..5).
   */
  fun coerceAlbumsPerRow(count: Int): Int {
    return count.coerceIn(MIN_ALBUMS_PER_ROW, MAX_ALBUMS_PER_ROW)
  }

  /**
   * Resolves the pure black (`Color.Black`) or pure white (`Color.White`) background color behind
   * albums and photos in the Gallery tool according to the user's [themeMode] setting (and
   * [systemInDarkTheme] when [themeMode] is [ThemeMode.SYSTEM]), independent of any active Music
   * Player theme colors.
   */
  fun resolveContentBackgroundColor(
    themeMode: ThemeMode = NavigationPreferencesBridge.themeMode,
    systemInDarkTheme: Boolean = false,
  ): Color {
    val isDark = when (themeMode) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> systemInDarkTheme
    }
    return if (isDark) Color.Black else Color.White
  }

  /**
   * Calculates the updated zoom scale (`0.5f..5f`) for an individual photo in the viewer from a pinch
   * gesture [zoomChange].
   */
  fun calculatePhotoZoom(currentZoom: Float, zoomChange: Float): Float {
    val base = currentZoom.coerceIn(MIN_PHOTO_ZOOM, MAX_PHOTO_ZOOM)
    if (zoomChange <= 0f || zoomChange.isNaN()) return base
    return (base * zoomChange).coerceIn(MIN_PHOTO_ZOOM, MAX_PHOTO_ZOOM)
  }

  /**
   * Calculates the target zoom scale and pan offset for a double-tap gesture at ([tapX], [tapY])
   * inside a viewport of size ([containerWidth], [containerHeight]):
   * - If already zoomed in (`currentZoom > PHOTO_ZOOMED_IN_THRESHOLD`), resets zoom back to
   *   [DEFAULT_PHOTO_ZOOM] (`1f`) and pan offset to `(0f, 0f)`.
   * - Otherwise zooms in to [DOUBLE_TAP_PHOTO_ZOOM] (`2.5f`), anchored around the tapped point
   *   and clamped so the zoomed content stays within viewport bounds.
   */
  fun calculateDoubleTapPhotoZoom(
    currentZoom: Float,
    tapX: Float,
    tapY: Float,
    containerWidth: Float,
    containerHeight: Float,
  ): PhotoDoubleTapZoomResult {
    if (currentZoom > PHOTO_ZOOMED_IN_THRESHOLD) {
      return PhotoDoubleTapZoomResult(
        zoomScale = DEFAULT_PHOTO_ZOOM,
        panOffsetX = 0f,
        panOffsetY = 0f,
      )
    }
    val targetZoom = DOUBLE_TAP_PHOTO_ZOOM.coerceIn(MIN_PHOTO_ZOOM, MAX_PHOTO_ZOOM)
    val cw = containerWidth.coerceAtLeast(0f)
    val ch = containerHeight.coerceAtLeast(0f)
    if (cw <= 0f || ch <= 0f) {
      return PhotoDoubleTapZoomResult(
        zoomScale = targetZoom,
        panOffsetX = 0f,
        panOffsetY = 0f,
      )
    }
    val safeCurrentZoom = currentZoom.coerceIn(MIN_PHOTO_ZOOM, MAX_PHOTO_ZOOM)
    val centerX = cw / 2f
    val centerY = ch / 2f
    val unzoomedDeltaX = (tapX - centerX) / safeCurrentZoom
    val unzoomedDeltaY = (tapY - centerY) / safeCurrentZoom
    val maxPanX = (cw * (targetZoom - 1f)) / 2f
    val maxPanY = (ch * (targetZoom - 1f)) / 2f
    val targetPanX = ((tapX - centerX) - unzoomedDeltaX * targetZoom).coerceIn(-maxPanX, maxPanX)
    val targetPanY = ((tapY - centerY) - unzoomedDeltaY * targetZoom).coerceIn(-maxPanY, maxPanY)
    return PhotoDoubleTapZoomResult(
      zoomScale = targetZoom,
      panOffsetX = targetPanX,
      panOffsetY = targetPanY,
    )
  }

  /**
   * Updates [state] when the ordered list of [visibleVideoPaths] in the Gallery viewport changes
   * or when inline previews are [enabled]/disabled:
   * - If disabled, resets to [GalleryVideoPreviewPhase.IDLE].
   * - If [GalleryVideoPreviewPhase.PLAYING] and the currently playing video is scrolled out of view
   *   (`activeVideoPath !in visibleVideoPaths`), immediately pauses playback and transitions to
   *   [GalleryVideoPreviewPhase.SCROLL_COOLDOWN].
   * - If [GalleryVideoPreviewPhase.IDLE] and at least one video is in view, begins playing the
   *   first video in view.
   */
  fun onVisibleVideosChanged(
    state: GalleryVideoPreviewState,
    visibleVideoPaths: List<String>,
    enabled: Boolean = true,
  ): GalleryVideoPreviewState {
    if (!enabled) {
      return GalleryVideoPreviewState()
    }

    val playingPath = state.activeVideoPath
    if (state.phase == GalleryVideoPreviewPhase.PLAYING && playingPath != null) {
      if (playingPath !in visibleVideoPaths) {
        return state.copy(
          phase = GalleryVideoPreviewPhase.SCROLL_COOLDOWN,
          activeVideoPath = null,
          playedInCurrentCycle = emptySet(),
        )
      }
      return state
    }

    if (visibleVideoPaths.isEmpty()) {
      return if (state.phase == GalleryVideoPreviewPhase.SCROLL_COOLDOWN) {
        state.copy(
          activeVideoPath = null,
          playedInCurrentCycle = emptySet(),
        )
      } else {
        GalleryVideoPreviewState()
      }
    }

    if (state.phase == GalleryVideoPreviewPhase.IDLE) {
      val first = visibleVideoPaths.first()
      return state.copy(
        phase = GalleryVideoPreviewPhase.PLAYING,
        activeVideoPath = first,
        playedInCurrentCycle = emptySet(),
        playSessionToken = state.playSessionToken + 1,
      )
    }

    return state
  }

  /**
   * Advances [state] when the currently playing video finishes its preview slice (3–6s):
   * - Marks the video as played in [GalleryVideoPreviewState.playedInCurrentCycle].
   * - Moves on to the next unplayed video in [visibleVideoPaths].
   * - If all videos in [visibleVideoPaths] have been played, pauses and transitions to
   *   [GalleryVideoPreviewPhase.CYCLE_PAUSE] (3s).
   */
  fun onActiveVideoPreviewCompleted(
    state: GalleryVideoPreviewState,
    visibleVideoPaths: List<String>,
  ): GalleryVideoPreviewState {
    val playingPath = state.activeVideoPath ?: return state
    if (state.phase != GalleryVideoPreviewPhase.PLAYING) return state
    if (playingPath !in visibleVideoPaths) {
      return state.copy(
        phase = GalleryVideoPreviewPhase.SCROLL_COOLDOWN,
        activeVideoPath = null,
        playedInCurrentCycle = emptySet(),
      )
    }

    val updatedPlayed = state.playedInCurrentCycle + playingPath
    val nextVideo = visibleVideoPaths.firstOrNull { it !in updatedPlayed }
    return if (nextVideo != null) {
      state.copy(
        phase = GalleryVideoPreviewPhase.PLAYING,
        activeVideoPath = nextVideo,
        playedInCurrentCycle = updatedPlayed,
        playSessionToken = state.playSessionToken + 1,
      )
    } else {
      state.copy(
        phase = GalleryVideoPreviewPhase.CYCLE_PAUSE,
        activeVideoPath = null,
        playedInCurrentCycle = updatedPlayed,
      )
    }
  }

  /**
   * Resumes preview playback from the first video currently in [visibleVideoPaths] after either
   * [GalleryVideoPreviewPhase.CYCLE_PAUSE] (3s) or [GalleryVideoPreviewPhase.SCROLL_COOLDOWN]
   * (2–3s after scrolling stops) completes.
   */
  fun onPreviewPauseOrCooldownCompleted(
    state: GalleryVideoPreviewState,
    visibleVideoPaths: List<String>,
  ): GalleryVideoPreviewState {
    val first = visibleVideoPaths.firstOrNull()
    return if (first != null) {
      state.copy(
        phase = GalleryVideoPreviewPhase.PLAYING,
        activeVideoPath = first,
        playedInCurrentCycle = emptySet(),
        playSessionToken = state.playSessionToken + 1,
      )
    } else {
      GalleryVideoPreviewState()
    }
  }

  /**
   * Resolves the effective display dimensions `(width, height)` of a video frame after applying
   * container rotation metadata ([rotationDegrees]), or falling back to the oriented thumbnail
   * dimensions when rotation metadata is unavailable (`rotationDegrees == 0`) and the decoded
   * frame vs. thumbnail orientations are transposed (e.g. a portrait video recorded with a 90°/270°
   * container rotation matrix where `MediaPlayer.getVideoWidth()` returns the unrotated landscape buffer width).
   */
  fun resolveVideoDisplayDimensions(
    rawVideoWidth: Int,
    rawVideoHeight: Int,
    rotationDegrees: Int = 0,
    thumbnailWidth: Int = 0,
    thumbnailHeight: Int = 0,
  ): Pair<Int, Int> {
    if (rawVideoWidth <= 0 || rawVideoHeight <= 0) {
      return if (thumbnailWidth > 0 && thumbnailHeight > 0) {
        thumbnailWidth to thumbnailHeight
      } else {
        0 to 0
      }
    }
    val normRotation = ((rotationDegrees % 360) + 360) % 360
    if (normRotation == 90 || normRotation == 270) {
      return rawVideoHeight to rawVideoWidth
    }
    if (normRotation == 0 && thumbnailWidth > 0 && thumbnailHeight > 0) {
      val rawIsLandscape = rawVideoWidth > rawVideoHeight
      val rawIsPortrait = rawVideoHeight > rawVideoWidth
      val thumbIsLandscape = thumbnailWidth > thumbnailHeight
      val thumbIsPortrait = thumbnailHeight > thumbnailWidth
      if ((rawIsLandscape && thumbIsPortrait) || (rawIsPortrait && thumbIsLandscape)) {
        return rawVideoHeight to rawVideoWidth
      }
    }
    return rawVideoWidth to rawVideoHeight
  }

  /**
   * Computes the center-crop `(widthPx, heightPx)` dimensions for a video surface of display
   * dimensions [displayVideoWidth] × [displayVideoHeight] inside a container of
   * [containerWidthPx] × [containerHeightPx], preserving the video's native aspect ratio without
   * stretching.
   */
  fun calculateVideoCenterCropSizePx(
    containerWidthPx: Float,
    containerHeightPx: Float,
    displayVideoWidth: Int,
    displayVideoHeight: Int,
  ): Pair<Float, Float> {
    if (containerWidthPx <= 0f || containerHeightPx <= 0f) {
      return 120f to 120f
    }
    val videoAspect = if (displayVideoWidth > 0 && displayVideoHeight > 0) {
      displayVideoWidth.toFloat() / displayVideoHeight.toFloat()
    } else {
      containerWidthPx / containerHeightPx
    }
    val containerAspect = containerWidthPx / containerHeightPx
    return if (containerAspect > videoAspect) {
      containerWidthPx to (containerWidthPx / videoAspect)
    } else {
      (containerHeightPx * videoAspect) to containerHeightPx
    }
  }

  /**
   * Computes the `(scaleX, scaleY)` factors required around the center of a [TextureView] of size
   * [viewWidth] × [viewHeight] so that a video of display dimensions [displayVideoWidth] ×
   * [displayVideoHeight] is center-cropped to fill the view while preserving its true aspect ratio
   * (counteracting [TextureView]'s default behavior of stretching the video buffer to the view's bounds).
   */
  fun calculateVideoTextureCenterCropScale(
    viewWidth: Int,
    viewHeight: Int,
    displayVideoWidth: Int,
    displayVideoHeight: Int,
  ): Pair<Float, Float> {
    if (viewWidth <= 0 || viewHeight <= 0 || displayVideoWidth <= 0 || displayVideoHeight <= 0) {
      return 1f to 1f
    }
    val videoAspect = displayVideoWidth.toFloat() / displayVideoHeight.toFloat()
    val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
    return if (videoAspect > viewAspect) {
      (videoAspect / viewAspect) to 1f
    } else {
      1f to (viewAspect / videoAspect)
    }
  }

  /**
   * Builds an [android.graphics.Matrix] for `TextureView.setTransform(matrix)` that center-crops
   * a video of display dimensions [displayVideoWidth] × [displayVideoHeight] inside a [TextureView]
   * of size [viewWidth] × [viewHeight] without aspect-ratio stretching.
   */
  fun buildVideoTextureCenterCropMatrix(
    viewWidth: Int,
    viewHeight: Int,
    displayVideoWidth: Int,
    displayVideoHeight: Int,
  ): Matrix {
    val matrix = Matrix()
    val (scaleX, scaleY) = calculateVideoTextureCenterCropScale(
      viewWidth = viewWidth,
      viewHeight = viewHeight,
      displayVideoWidth = displayVideoWidth,
      displayVideoHeight = displayVideoHeight,
    )
    if (viewWidth > 0 && viewHeight > 0 && (scaleX != 1f || scaleY != 1f)) {
      matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    }
    return matrix
  }

  /**
   * Extracts the video container rotation metadata in degrees (`0`, `90`, `180`, or `270`) from [file],
   * or `0` if unavailable.
   */
  fun extractVideoRotationDegrees(file: File): Int {
    if (!file.exists() || !file.isFile) return 0
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(file.absolutePath)
      val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
      ((rot % 360) + 360) % 360
    } catch (_: Throwable) {
      0
    } finally {
      try {
        retriever.release()
      } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
    }
  }

  /**
   * Extracts the video duration in milliseconds from [file] using [MediaMetadataRetriever],
   * returning `0L` if unavailable.
   */
  fun extractVideoDurationMs(file: File): Long {
    if (!file.exists() || !file.isFile || file.length() <= 0L) return 0L
    val retriever = MediaMetadataRetriever()
    val retrieverDuration = try {
      retriever.setDataSource(file.absolutePath)
      retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (_: Throwable) {
      0L
    } finally {
      try {
        retriever.release()
      } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
    }
    return retrieverDuration.coerceAtLeast(0L)
  }

  /**
   * Calculates the updated albums-per-row count (2..5) from a pinch gesture [zoomFactor].
   *
   * - Pinching in (`zoomFactor < 1f`, fingers moving together) shrinks tiles to show MORE albums per row (up to 5).
   * - Pinching out (`zoomFactor > 1f`, fingers moving apart) enlarges tiles to show FEWER albums per row (down to 2).
   */
  fun calculatePinchAlbumsPerRow(currentPerRow: Int, zoomFactor: Float): Int {
    val current = coerceAlbumsPerRow(currentPerRow)
    if (zoomFactor <= 0f || zoomFactor.isNaN()) return current

    val delta = when {
      zoomFactor <= 0.48f -> 3
      zoomFactor <= 0.65f -> 2
      zoomFactor <= 0.85f -> 1
      zoomFactor >= 1.85f -> -3
      zoomFactor >= 1.48f -> -2
      zoomFactor >= 1.18f -> -1
      else -> 0
    }
    return coerceAlbumsPerRow(current + delta)
  }

  /**
   * Checks whether [file] is a supported photo/image or video media file in the gallery.
   */
  fun isPhotoFile(file: File): Boolean {
    if (!file.exists() || !file.isFile) return false
    if (file.name.startsWith(".")) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in SUPPORTED_IMAGE_EXTENSIONS ||
      ext in SUPPORTED_VIDEO_EXTENSIONS ||
      FileManagerEngine.isImageFile(file) ||
      VideoEditorEngine.isVideoFile(file)
  }

  /**
   * Checks whether [file] is a supported video file in the gallery.
   */
  fun isVideoFile(file: File): Boolean {
    if (!file.exists() || !file.isFile) return false
    if (file.name.startsWith(".")) return false
    return VideoEditorEngine.isVideoFile(file)
  }

  /**
   * Checks whether [file] is an animated image file (such as a `.gif` or an animated `.webp`).
   */
  fun isAnimatedImageFile(file: File): Boolean {
    if (!file.exists() || !file.isFile) return false
    if (file.name.startsWith(".")) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    if (ext == "gif") return true
    if (ext == "webp") {
      return try {
        val header = ByteArray(64)
        val readCount = file.inputStream().use { it.read(header) }
        if (readCount >= 21 &&
          header[0] == 'R'.code.toByte() &&
          header[1] == 'I'.code.toByte() &&
          header[2] == 'F'.code.toByte() &&
          header[3] == 'F'.code.toByte() &&
          header[8] == 'W'.code.toByte() &&
          header[9] == 'E'.code.toByte() &&
          header[10] == 'B'.code.toByte() &&
          header[11] == 'P'.code.toByte()
        ) {
          val isVp8x = header[12] == 'V'.code.toByte() &&
            header[13] == 'P'.code.toByte() &&
            header[14] == '8'.code.toByte() &&
            header[15] == 'X'.code.toByte()
          val hasAnimFlag = isVp8x && ((header[20].toInt() and 0x02) != 0)
          val headerStr = String(header, 0, readCount, Charsets.US_ASCII)
          hasAnimFlag || headerStr.contains("ANIM")
        } else {
          false
        }
      } catch (_: Throwable) {
        false
      }
    }
    return false
  }

  /**
   * Checks whether [file] supports inline auto-playing previews while browsing the Gallery
   * (either a video file or an animated image file).
   */
  fun isInlinePreviewMediaFile(file: File): Boolean {
    return isVideoFile(file) || isAnimatedImageFile(file)
  }

  /**
   * Checks whether [file] is a visible subdirectory representing a nested album/folder.
   */
  fun isAlbumDirectory(file: File, bypassNoMedia: Boolean = false): Boolean {
    return file.exists() &&
      file.isDirectory &&
      !file.name.startsWith(".") &&
      (bypassNoMedia || !hasNoMediaFile(file))
  }

  /**
   * Checks whether [directory] directly contains a `.nomedia` marker file. Following Android
   * MediaStore conventions, such a directory (and its entire subtree) is excluded from the gallery.
   */
  fun hasNoMediaFile(directory: File): Boolean {
    return try {
      File(directory, NO_MEDIA_FILE_NAME).exists()
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Checks whether [directory] is hidden from the gallery because it, or any of its ancestor
   * directories, contains a `.nomedia` marker file.
   */
  fun isHiddenByNoMedia(directory: File): Boolean {
    var current: File? = directory.absoluteFile
    while (current != null) {
      if (hasNoMediaFile(current)) return true
      current = current.parentFile
    }
    return false
  }

  /**
   * Checks whether [directory] (or any ancestor or nested directory within it up to [maxDepth])
   * contains a `.nomedia` marker file.
   */
  fun containsNoMediaFile(directory: File, maxDepth: Int = 8): Boolean {
    if (isHiddenByNoMedia(directory)) return true
    fun scan(currentDir: File, depth: Int): Boolean {
      if (depth > maxDepth) return false
      if (hasNoMediaFile(currentDir)) return true
      val children = try {
        currentDir.listFiles()
      } catch (_: Throwable) {
        null
      } ?: return false
      for (child in children) {
        if (child.isDirectory && !child.name.startsWith(".") && depth < maxDepth) {
          if (scan(child, depth + 1)) return true
        }
      }
      return false
    }
    return if (directory.exists() && directory.isDirectory) scan(directory, 0) else false
  }

  /**
   * Checks whether the app currently has the full files access permission (`MANAGE_EXTERNAL_STORAGE`
   * on Android 11+ / `READ_EXTERNAL_STORAGE` on older versions) and [AppPermission.STORAGE] is enabled.
   */
  fun hasFullFilesPermission(context: Context): Boolean {
    return NavigationPreferencesBridge.isPermissionGranted(dev.knoir.toolbox.ui.main.AppPermission.STORAGE) &&
      FileManagerEngine.hasStoragePermission(context)
  }

  /**
   * Filters [folders] for navigation pills:
   * - `Download` ([GalleryDefaultFolder.DOWNLOADS]) is never shown as a folder navigation pill in
   *   Gallery (it appears as an album in the Albums view when [hasFullFilesPermission] is `true`).
   * - Ensures the default navigation pills (`DCIM` / Camera and `Pictures`) are present.
   */
  fun filterFolderPillsForPermission(
    folders: List<GalleryFolder>,
  ): List<GalleryFolder> {
    val withoutDownloads = folders.filterNot { it.defaultFolder == GalleryDefaultFolder.DOWNLOADS }
    val existingPaths = withoutDownloads.map { it.displayPath.lowercase(Locale.ROOT) }.toSet()
    val missingDefaults = DEFAULT_GALLERY_FOLDERS.filter {
      it.displayPath.lowercase(Locale.ROOT) !in existingPaths
    }
    return withoutDownloads + missingDefaults
  }

  /**
   * Returns the default folders loaded into the gallery (`DCIM` and `Pictures` under scoped storage,
   * plus `Download` when [hasFullFilesPermission] is `true`) under [rootDirectory].
   */
  fun getDefaultGalleryFolders(
    rootDirectory: File = FileManagerEngine.getUserRootDirectory(),
    hasFullFilesPermission: Boolean = false,
  ): List<File> {
    val folderNames = if (hasFullFilesPermission) {
      FULL_FILES_DEFAULT_GALLERY_FOLDER_NAMES
    } else {
      DEFAULT_GALLERY_FOLDER_NAMES
    }
    return folderNames.map { folderName ->
      File(rootDirectory, folderName)
    }
  }

  /**
   * Returns the default location for creating a new top-level album (`Pictures`) under [rootDirectory].
   */
  fun getDefaultNewAlbumFolder(
    rootDirectory: File = FileManagerEngine.getUserRootDirectory(),
  ): File {
    return File(rootDirectory, DEFAULT_NEW_ALBUM_FOLDER_NAME)
  }

  /**
   * Resolves the list of folders loaded into the gallery, starting with the default `DCIM` and `Pictures`
   * folders (and `Download` when [hasFullFilesPermission] is `true`) and appending any user-added folder paths.
   */
  fun resolveGalleryFolders(
    rootDirectory: File = FileManagerEngine.getUserRootDirectory(),
    additionalPaths: List<String> = emptyList(),
    hasFullFilesPermission: Boolean = false,
  ): List<File> {
    val defaults = getDefaultGalleryFolders(
      rootDirectory = rootDirectory,
      hasFullFilesPermission = hasFullFilesPermission,
    ).toMutableList()
    // Also include plural "Downloads" folder when present on storage and full files permission is granted
    if (hasFullFilesPermission) {
      val downloadsDir = File(rootDirectory, "Downloads")
      if (downloadsDir.exists() && downloadsDir.isDirectory) {
        defaults.add(downloadsDir)
      }
    }
    val extras = additionalPaths.mapNotNull { raw ->
      val trimmed = raw.trim()
      if (trimmed.isEmpty()) {
        null
      } else if (trimmed.startsWith("/")) {
        val candidate = File(trimmed)
        if (candidate.exists() || trimmed.startsWith(rootDirectory.absolutePath)) {
          candidate
        } else {
          File(rootDirectory, trimmed.trimStart('/'))
        }
      } else {
        File(rootDirectory, trimmed)
      }
    }
    val combined = mutableListOf<File>()
    for (folder in defaults + extras) {
      if (combined.none { it.absolutePath.equals(folder.absolutePath, ignoreCase = true) }) {
        combined.add(folder)
      }
    }
    return combined
  }

  /**
   * Resolves a user-friendly display path for [directory] (e.g. `/DCIM` when inside [userRoot]).
   */
  fun formatDirectoryDisplayPath(
    directory: File,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): String {
    return ToolboxFormatters.formatDirectoryDisplayPath(directory, userRoot) { dir ->
      GalleryDefaultFolder.fromPathOrName(dir.name)?.displayPath
    }
  }

  /**
   * Resolves the concrete [File] directory on disk for a [GalleryFolder] pill.
   */
  fun resolveDirectoryForFolder(
    folder: GalleryFolder,
    rootDirectory: File = FileManagerEngine.getUserRootDirectory(),
  ): File {
    if (!folder.customAbsolutePath.isNullOrBlank()) {
      return File(folder.customAbsolutePath)
    }
    val defaultFolder = folder.defaultFolder
    if (defaultFolder != null) {
      return File(rootDirectory, defaultFolder.folderName)
    }
    val subPath = folder.displayPath.trim().trimStart('/')
    return if (subPath.isEmpty()) rootDirectory else File(rootDirectory, subPath)
  }

  /**
   * Parses a comma-separated string of folder names or enum names into a set of [GalleryDefaultFolder]s
   * that have been granted storage access. Returns an empty set when [rawString] is null or blank.
   */
  fun parseGrantedFolders(rawString: String?): Set<GalleryDefaultFolder> {
    if (rawString.isNullOrBlank()) return emptySet()
    return rawString
      .split(",")
      .mapNotNull { token -> GalleryDefaultFolder.fromPathOrName(token) }
      .toSet()
  }

  /**
   * Serializes a set of granted [GalleryDefaultFolder]s into a comma-separated string.
   */
  fun serializeGrantedFolders(folders: Set<GalleryDefaultFolder>): String {
    return GalleryDefaultFolder.entries
      .filter { it in folders }
      .joinToString(",") { it.name }
  }

  /**
   * Returns the set of [GalleryDefaultFolder]s that have been granted scoped storage access.
   */
  fun getGrantedFolders(context: Context): Set<GalleryDefaultFolder> {
    val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
    return parseGrantedFolders(prefs.getString(PREF_KEY_GRANTED_GALLERY_FOLDERS, null))
  }

  /**
   * Persists the set of [GalleryDefaultFolder]s that have been granted scoped storage access.
   */
  fun setGrantedFolders(context: Context, folders: Set<GalleryDefaultFolder>) {
    val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(PREF_KEY_GRANTED_GALLERY_FOLDERS, serializeGrantedFolders(folders)).apply()
  }

  /**
   * Returns whether [folder] has been granted scoped storage access.
   */
  fun isFolderAccessGranted(context: Context, folder: GalleryDefaultFolder): Boolean {
    return folder in getGrantedFolders(context)
  }

  /**
   * Updates the granted state of [folder] in preferences and returns the updated set of granted folders.
   */
  fun setFolderAccessGranted(
    context: Context,
    folder: GalleryDefaultFolder,
    granted: Boolean = true,
  ): Set<GalleryDefaultFolder> {
    val current = getGrantedFolders(context).toMutableSet()
    if (granted) {
      current.add(folder)
    } else {
      current.remove(folder)
    }
    val updated = GalleryDefaultFolder.entries.filter { it in current }.toSet()
    setGrantedFolders(context, updated)
    return updated
  }

  /**
   * Builds the external storage document ID for [folder] (e.g. `primary:DCIM`, `primary:Pictures`, `primary:Download`).
   */
  fun buildFolderDocumentId(folder: GalleryDefaultFolder): String {
    return "primary:${folder.folderName}"
  }

  /**
   * Builds the initial [Uri] targeting [folder] for `Intent.ACTION_OPEN_DOCUMENT_TREE`.
   */
  fun buildInitialDocumentUriForFolder(folder: GalleryDefaultFolder): Uri {
    val docId = buildFolderDocumentId(folder)
    return try {
      DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY, docId)
    } catch (_: Throwable) {
      Uri.parse("content://$EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY/document/primary%3A${folder.folderName}")
    }
  }

  /**
   * Resolves a [GalleryDefaultFolder] from a SAF tree or document [Uri] if it matches one of the default folders.
   */
  fun resolveFolderFromTreeUri(uri: Uri?): GalleryDefaultFolder? {
    if (uri == null) return null
    val docId = try {
      DocumentsContract.getTreeDocumentId(uri)
    } catch (_: Throwable) {
      null
    }
    if (!docId.isNullOrBlank()) {
      GalleryDefaultFolder.fromPathOrName(docId)?.let { return it }
    }
    return GalleryDefaultFolder.fromPathOrName(uri.toString())
  }

  /**
   * Creates the Android system prompt [Intent] (`Intent.ACTION_OPEN_DOCUMENT_TREE`) scoped to [folder]
   * so the user can grant access to files in that location.
   */
  fun createFolderAccessIntent(
    context: Context? = null,
    folder: GalleryDefaultFolder,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): Intent {
    try {
      val targetDir = File(userRoot, folder.folderName)
      if (!targetDir.exists()) {
        targetDir.mkdirs()
      }
    } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }

    val initialUri = buildInitialDocumentUriForFolder(folder)
    val baseIntent = if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      try {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        storageManager?.primaryStorageVolume?.createOpenDocumentTreeIntent()
      } catch (_: Throwable) {
        null
      }
    } else {
      null
    } ?: Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)

    return baseIntent.apply {
      action = Intent.ACTION_OPEN_DOCUMENT_TREE
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri)
      }
      addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
          Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
          Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
          Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
      )
    }
  }

  /**
   * Creates the Android system prompt [Intent] (`Intent.ACTION_OPEN_DOCUMENT_TREE`) scoped to a
   * [GalleryFolder] (default or custom) so the user can grant access to files in that location.
   */
  fun createFolderAccessIntent(
    context: Context? = null,
    folder: GalleryFolder,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): Intent {
    folder.defaultFolder?.let { defaultFolder ->
      return createFolderAccessIntent(context = context, folder = defaultFolder, userRoot = userRoot)
    }
    val relativePath = folder.displayPath.trim().trim('/')
    try {
      val targetDir = if (!folder.customAbsolutePath.isNullOrBlank()) {
        File(folder.customAbsolutePath)
      } else {
        File(userRoot, relativePath)
      }
      if (!targetDir.exists()) {
        targetDir.mkdirs()
      }
    } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }

    val docId = "primary:$relativePath"
    val initialUri = try {
      DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY, docId)
    } catch (_: Throwable) {
      Uri.parse("content://$EXTERNAL_STORAGE_DOCUMENTS_AUTHORITY/document/primary%3A$relativePath")
    }
    val baseIntent = if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      try {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        storageManager?.primaryStorageVolume?.createOpenDocumentTreeIntent()
      } catch (_: Throwable) {
        null
      }
    } else {
      null
    } ?: Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)

    return baseIntent.apply {
      action = Intent.ACTION_OPEN_DOCUMENT_TREE
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        putExtra(DocumentsContract.EXTRA_INITIAL_URI, initialUri)
      }
      addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
          Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
          Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
          Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
      )
    }
  }

  /**
   * Builds the Android system prompt [Intent] (`Intent.ACTION_OPEN_DOCUMENT_TREE`) for adding a
   * custom storage location via Android's scoped storage access.
   */
  fun createAddCustomFolderIntent(
    context: Context? = null,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): Intent {
    return AudioRecorderEngine.createAddCustomFolderIntent(context = context, userRoot = userRoot)
  }

  /**
   * Resolves a custom or default [GalleryFolder] from a SAF tree/document [Uri] or file path.
   */
  fun resolveCustomFolderFromTreeUri(
    uri: Uri?,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
  ): GalleryFolder? {
    if (uri == null) return null
    if (uri.scheme.equals("file", ignoreCase = true)) {
      val path = uri.path ?: return null
      val file = File(path)
      val displayPath = formatDirectoryDisplayPath(file, userRoot)
      val name = file.name.ifBlank { displayPath.trim('/').substringAfterLast('/').ifBlank { "Custom" } }
      return GalleryFolder(
        folderName = name,
        displayPath = if (displayPath.startsWith("/")) displayPath else "/$displayPath",
        treeUri = uri.toString(),
        customAbsolutePath = file.absolutePath,
      )
    }

    val rawDocId = try {
      DocumentsContract.getTreeDocumentId(uri)
    } catch (_: Throwable) {
      null
    } ?: try {
      DocumentsContract.getDocumentId(uri)
    } catch (_: Throwable) {
      null
    } ?: run {
      val decoded = try {
        URLDecoder.decode(uri.toString(), "UTF-8")
      } catch (_: Throwable) {
        uri.toString()
      }
      decoded.substringAfterLast("/tree/", "").ifEmpty {
        decoded.substringAfterLast("/document/", "")
      }.ifEmpty {
        decoded
      }
    }

    val cleanedSubpath = rawDocId
      .substringAfter(':', rawDocId)
      .trim()
      .trim('/')
    if (cleanedSubpath.isEmpty()) {
      return GalleryDefaultFolder.DEFAULT.toGalleryFolder().copy(treeUri = uri.toString())
    }
    if (!cleanedSubpath.contains('/')) {
      GalleryDefaultFolder.fromPathOrName(cleanedSubpath)?.let { defaultFolder ->
        return defaultFolder.toGalleryFolder().copy(treeUri = uri.toString())
      }
    }
    val folderName = cleanedSubpath.substringAfterLast('/').ifBlank { cleanedSubpath }
    val displayPath = "/$cleanedSubpath"
    val resolvedFile = File(userRoot, cleanedSubpath)
    return GalleryFolder(
      folderName = folderName,
      displayPath = displayPath,
      treeUri = uri.toString(),
      customAbsolutePath = resolvedFile.absolutePath,
    )
  }

  /**
   * Moves the folder pill at [fromIndex] to [toIndex] in [folders], returning the new order.
   */
  fun reorderFolders(
    folders: List<GalleryFolder>,
    fromIndex: Int,
    toIndex: Int,
  ): List<GalleryFolder> {
    val base = if (folders.isEmpty()) DEFAULT_GALLERY_FOLDERS else folders
    if (fromIndex !in base.indices || toIndex !in base.indices || fromIndex == toIndex) {
      return base
    }
    val mutable = base.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)
    return mutable.toList()
  }

  /**
   * Reorders the full Gallery navigation pill list (where the `"Albums"` pill is always fixed at index `0`
   * at the front of the list). Attempting to move index `0` returns the list unchanged, and moving any
   * folder pill to index `<= 0` places it at index `1` right after `"Albums"`.
   */
  fun reorderNavigationPills(
    pills: List<String>,
    fromIndex: Int,
    toIndex: Int,
  ): List<String> {
    val folderNames = pills.filterNot { it.equals(GALLERY_ALBUMS_PILL_NAME, ignoreCase = true) }
    val normalized = listOf(GALLERY_ALBUMS_PILL_NAME) +
      (if (folderNames.isEmpty()) DEFAULT_GALLERY_FOLDER_NAMES else folderNames)
    if (fromIndex <= 0 || fromIndex !in normalized.indices) {
      return normalized
    }
    val clampedTarget = toIndex.coerceIn(1, normalized.lastIndex)
    if (fromIndex == clampedTarget) return normalized
    val mutable = normalized.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(clampedTarget, moved)
    return mutable.toList()
  }

  /**
   * Serializes an ordered list of [GalleryFolder] pills into a persistent string.
   * `Download` is excluded from navigation pills because it is displayed as an album in the Albums view.
   */
  fun serializeFolderPills(
    folders: List<GalleryFolder>,
  ): String {
    val defaultPills = DEFAULT_GALLERY_FOLDERS
    val seenPaths = mutableSetOf<String>()
    val deduplicated = mutableListOf<GalleryFolder>()
    for (folder in folders) {
      if (folder.defaultFolder == GalleryDefaultFolder.DOWNLOADS) continue
      val normKey = folder.displayPath.trim().lowercase(Locale.ROOT)
      if (normKey.isNotEmpty() && seenPaths.add(normKey)) {
        deduplicated.add(folder)
      }
    }
    for (defaultFolder in defaultPills) {
      val normKey = defaultFolder.displayPath.lowercase(Locale.ROOT)
      if (seenPaths.add(normKey)) {
        deduplicated.add(defaultFolder)
      }
    }
    return deduplicated.joinToString("\n") { folder ->
      listOf(
        folder.folderName.replace("\t", " ").replace("\n", " "),
        folder.displayPath.replace("\t", " ").replace("\n", " "),
        (folder.treeUri ?: "").replace("\t", " ").replace("\n", " "),
        (folder.customAbsolutePath ?: "").replace("\t", " ").replace("\n", " "),
      ).joinToString("\t")
    }
  }

  /**
   * Parses a serialized folder pills string into an ordered list of [GalleryFolder]s,
   * preserving the saved order and ensuring all default folder pills (`DCIM` and `Pictures`)
   * are included while excluding `Download` (which appears as an album in the Albums view).
   */
  fun parseFolderPills(
    rawString: String?,
  ): List<GalleryFolder> {
    val defaultPills = DEFAULT_GALLERY_FOLDERS
    if (rawString.isNullOrBlank()) return defaultPills
    val seenPaths = mutableSetOf<String>()
    val parsed = mutableListOf<GalleryFolder>()
    val lines = if (rawString.contains("\n") || rawString.contains("\t")) {
      rawString.lines()
    } else {
      rawString.split("|", ",")
    }
    for (line in lines) {
      val trimmed = line.trim()
      if (trimmed.isEmpty() || trimmed.equals(GALLERY_ALBUMS_PILL_NAME, ignoreCase = true)) continue
      val folder = if (trimmed.contains("\t")) {
        val parts = trimmed.split("\t")
        val name = parts.getOrNull(0)?.trim().orEmpty()
        val display = parts.getOrNull(1)?.trim().orEmpty()
        val uri = parts.getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() }
        val absPath = parts.getOrNull(3)?.trim()?.takeIf { it.isNotEmpty() }
        if (name.isNotEmpty() && display.isNotEmpty()) {
          GalleryFolder(
            folderName = name,
            displayPath = if (display.startsWith("/")) display else "/$display",
            treeUri = uri,
            customAbsolutePath = absPath,
          )
        } else {
          null
        }
      } else {
        GalleryDefaultFolder.fromPathOrName(trimmed)?.toGalleryFolder() ?: run {
          val cleanPath = "/" + trimmed.trim('/')
          val name = cleanPath.substringAfterLast('/')
          if (name.isNotEmpty()) GalleryFolder(folderName = name, displayPath = cleanPath) else null
        }
      }
      if (folder != null) {
        if (folder.defaultFolder == GalleryDefaultFolder.DOWNLOADS) {
          continue
        }
        val normKey = folder.displayPath.lowercase(Locale.ROOT)
        if (seenPaths.add(normKey)) {
          parsed.add(folder)
        }
      }
    }
    for (defaultFolder in defaultPills) {
      val normKey = defaultFolder.displayPath.lowercase(Locale.ROOT)
      if (seenPaths.add(normKey)) {
        parsed.add(defaultFolder)
      }
    }
    return if (parsed.isEmpty()) defaultPills else parsed
  }

  fun getFolderPills(
    context: Context,
    hasFullFilesPermission: Boolean = hasFullFilesPermission(context),
  ): List<GalleryFolder> {
    val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
    return parseFolderPills(
      rawString = prefs.getString(PREF_KEY_GALLERY_FOLDER_PILLS, null),
    )
  }

  fun setFolderPills(
    context: Context,
    folders: List<GalleryFolder>,
    hasFullFilesPermission: Boolean = hasFullFilesPermission(context),
  ) {
    val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putString(
      PREF_KEY_GALLERY_FOLDER_PILLS,
      serializeFolderPills(folders),
    ).apply()
  }

  /**
   * Removes [folderToRemove] from [folders] if it is a custom (non-default) folder, returning the
   * updated list of folder pills while always preserving the default folders (`DCIM`, `Pictures`, `Download`).
   */
  fun removeCustomFolder(
    folders: List<GalleryFolder>,
    folderToRemove: GalleryFolder,
  ): List<GalleryFolder> {
    if (folderToRemove.isDefault) return folders
    val filtered = folders.filterNot { folder ->
      !folder.isDefault && (
        folder.displayPath.equals(folderToRemove.displayPath, ignoreCase = true) ||
          folder.folderName.equals(folderToRemove.folderName, ignoreCase = true) ||
          (!folderToRemove.customAbsolutePath.isNullOrBlank() &&
            folder.customAbsolutePath.equals(folderToRemove.customAbsolutePath, ignoreCase = true))
        )
    }
    return if (filtered.isEmpty()) DEFAULT_GALLERY_FOLDERS else filtered
  }

  /**
   * Removes a custom [folderToRemove] from persisted folder pills and revokes its granted folder path
   * in preferences, returning the updated list of [GalleryFolder] pills.
   */
  fun removeCustomFolder(
    context: Context,
    folderToRemove: GalleryFolder,
  ): List<GalleryFolder> {
    val updatedPills = removeCustomFolder(getFolderPills(context), folderToRemove)
    setFolderPills(context, updatedPills)
    if (!folderToRemove.isDefault) {
      setFolderPathAccessGranted(context, folderToRemove.displayPath, false)
    }
    return updatedPills
  }

  /**
   * Parses a serialized string of granted folder display paths (and/or default folder names) into
   * a canonical set of display paths (e.g. `"/DCIM"`, `"/Pictures"`, `"/Download"`, `"/Vacation"`).
   */
  fun parseGrantedFolderPaths(rawString: String?): Set<String> {
    if (rawString.isNullOrBlank()) return emptySet()
    return rawString
      .split(",", "|", "\n")
      .mapNotNull { token ->
        val trimmed = token.trim()
        if (trimmed.isEmpty()) {
          null
        } else {
          val defaultMatch = if (trimmed.count { it == '/' } <= 1) {
            GalleryDefaultFolder.fromPathOrName(trimmed)
          } else {
            null
          }
          defaultMatch?.displayPath ?: ("/" + trimmed.trim('/'))
        }
      }
      .toSet()
  }

  fun serializeGrantedFolderPaths(paths: Set<String>): String {
    return paths
      .map { path ->
        val trimmed = path.trim()
        val defaultMatch = if (trimmed.count { it == '/' } <= 1) {
          GalleryDefaultFolder.fromPathOrName(trimmed)
        } else {
          null
        }
        defaultMatch?.displayPath ?: ("/" + trimmed.trim('/'))
      }
      .distinct()
      .joinToString("|")
  }

  fun getGrantedFolderPaths(context: Context): Set<String> {
    val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
    val fromPaths = parseGrantedFolderPaths(prefs.getString(PREF_KEY_GRANTED_GALLERY_FOLDER_PATHS, null))
    val fromDefaults = getGrantedFolders(context).map { it.displayPath }.toSet()
    return fromPaths + fromDefaults
  }

  fun setGrantedFolderPaths(context: Context, paths: Set<String>) {
    val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
    val defaultSet = paths.mapNotNull { path ->
      if (path.count { it == '/' } <= 1) GalleryDefaultFolder.fromPathOrName(path) else null
    }.toSet()
    prefs.edit()
      .putString(PREF_KEY_GRANTED_GALLERY_FOLDER_PATHS, serializeGrantedFolderPaths(paths))
      .putString(PREF_KEY_GRANTED_GALLERY_FOLDERS, serializeGrantedFolders(defaultSet))
      .apply()
  }

  fun setFolderPathAccessGranted(
    context: Context,
    displayPath: String,
    granted: Boolean = true,
  ): Set<String> {
    val normalized = GalleryDefaultFolder.fromPathOrName(displayPath)
      ?.takeIf { displayPath.count { ch -> ch == '/' } <= 1 }
      ?.displayPath
      ?: ("/" + displayPath.trim().trim('/'))
    val current = getGrantedFolderPaths(context).toMutableSet()
    if (granted) {
      current.add(normalized)
    } else {
      current.removeAll { it.equals(normalized, ignoreCase = true) }
    }
    setGrantedFolderPaths(context, current)
    return current.toSet()
  }

  /**
   * Finds the most recent photo inside [directory] (searching both direct photos and nested folders
   * up to [maxDepth]).
   *
   * Most recent is determined by `File.lastModified()` descending, with filename descending as a
   * deterministic tie-breaker.
   */
  fun findMostRecentPhoto(
    directory: File,
    maxDepth: Int = 8,
    bypassNoMedia: Boolean = false,
  ): File? {
    return findMostRecentPhoto(
      directories = listOf(directory),
      maxDepth = maxDepth,
      bypassNoMedia = bypassNoMedia,
    )
  }

  /**
   * Finds the most recent photo across all [directories] (searching both direct photos and nested
   * folders up to [maxDepth]).
   */
  fun findMostRecentPhoto(
    directories: List<File>,
    maxDepth: Int = 8,
    bypassNoMedia: Boolean = false,
  ): File? {
    var newestPhoto: File? = null
    var newestTime = Long.MIN_VALUE

    fun scan(currentDir: File, depth: Int) {
      if (depth > maxDepth) return
      if (!bypassNoMedia && hasNoMediaFile(currentDir)) return
      val children = try {
        currentDir.listFiles()
      } catch (_: Throwable) {
        null
      } ?: return

      for (child in children) {
        if (child.name.startsWith(".")) continue
        if (child.isFile && isPhotoFile(child)) {
          val modified = child.lastModified()
          val currentBest = newestPhoto
          if (currentBest == null ||
            modified > newestTime ||
            (modified == newestTime && child.name.compareTo(currentBest.name, ignoreCase = true) > 0)
          ) {
            newestPhoto = child
            newestTime = modified
          }
        } else if (child.isDirectory && depth < maxDepth) {
          scan(child, depth + 1)
        }
      }
    }

    for (dir in directories) {
      if (dir.exists() && dir.isDirectory) {
        scan(dir, 0)
      }
    }
    return newestPhoto
  }

  /**
   * Counts all photos recursively inside [directory] up to [maxDepth].
   */
  fun countTotalPhotos(
    directory: File,
    maxDepth: Int = 8,
    bypassNoMedia: Boolean = false,
  ): Int {
    return countTotalPhotos(
      directories = listOf(directory),
      maxDepth = maxDepth,
      bypassNoMedia = bypassNoMedia,
    )
  }

  /**
   * Counts all photos recursively across all [directories] up to [maxDepth].
   */
  fun countTotalPhotos(
    directories: List<File>,
    maxDepth: Int = 8,
    bypassNoMedia: Boolean = false,
  ): Int {
    val seenPaths = mutableSetOf<String>()

    fun scan(currentDir: File, depth: Int) {
      if (depth > maxDepth) return
      if (!bypassNoMedia && hasNoMediaFile(currentDir)) return
      val children = try {
        currentDir.listFiles()
      } catch (_: Throwable) {
        null
      } ?: return

      for (child in children) {
        if (child.name.startsWith(".")) continue
        if (child.isFile && isPhotoFile(child)) {
          seenPaths.add(child.absolutePath)
        } else if (child.isDirectory && depth < maxDepth) {
          scan(child, depth + 1)
        }
      }
    }

    for (dir in directories) {
      if (dir.exists() && dir.isDirectory) {
        scan(dir, 0)
      }
    }
    return seenPaths.size
  }

  /**
   * Checks whether [directory] is the `Downloads` (or Android `Download`) folder, which is treated
   * as a single album in the gallery rather than having its contents un-nested into the root view.
   */
  fun isDownloadsDirectory(directory: File): Boolean {
    val name = directory.name
    return name.equals("Downloads", ignoreCase = true) || name.equals("Download", ignoreCase = true)
  }

  /**
   * Collects all supported photo/video files recursively inside [directories] up to [maxDepth],
   * skipping dot-prefixed entries and `.nomedia` directories (unless [bypassNoMedia] is `true`).
   */
  private fun collectMediaFilesInDirectories(
    directories: List<File>,
    maxDepth: Int = 8,
    bypassNoMedia: Boolean = false,
  ): List<File> {
    val result = LinkedHashMap<String, File>()

    fun scan(currentDir: File, depth: Int) {
      if (depth > maxDepth) return
      if (!bypassNoMedia && hasNoMediaFile(currentDir)) return
      val children = try {
        currentDir.listFiles()
      } catch (_: Throwable) {
        null
      } ?: return

      for (child in children) {
        if (child.name.startsWith(".")) continue
        if (child.isFile && isPhotoFile(child)) {
          result.putIfAbsent(child.absolutePath, child)
        } else if (child.isDirectory && depth < maxDepth) {
          scan(child, depth + 1)
        }
      }
    }

    for (dir in directories) {
      if (dir.exists() && dir.isDirectory) {
        scan(dir, 0)
      }
    }
    return result.values.toList()
  }

  /**
   * Builds a single unified `"Download"` [GalleryAlbum] across [directories], flattening all media
   * inside `Download` into a single album (`subAlbumCount = 0`).
   */
  fun buildDownloadsAlbum(
    directories: List<File>,
    maxDepth: Int = 8,
    deferAlbumArt: Boolean = false,
    bypassNoMedia: Boolean = false,
  ): GalleryAlbum {
    val distinctDirs = mutableListOf<File>()
    for (dir in directories) {
      if (distinctDirs.none { it.absolutePath.equals(dir.absolutePath, ignoreCase = true) }) {
        distinctDirs.add(dir)
      }
    }
    val primaryDir = distinctDirs.firstOrNull() ?: File("Download")
    val mediaFiles = collectMediaFilesInDirectories(
      directories = distinctDirs,
      maxDepth = maxDepth,
      bypassNoMedia = bypassNoMedia,
    )
    val totalPhotos = mediaFiles.size
    val mostRecent = if (deferAlbumArt) {
      null
    } else {
      mediaFiles.maxWithOrNull(
        compareBy<File> { it.lastModified() }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      )
    }
    val lastMod = mostRecent?.lastModified()
      ?: distinctDirs.maxOfOrNull { if (it.exists()) it.lastModified() else 0L }
      ?: 0L

    return GalleryAlbum(
      directory = primaryDir,
      name = "Download",
      path = primaryDir.absolutePath,
      mostRecentPhoto = mostRecent,
      directPhotoCount = totalPhotos,
      totalPhotoCount = totalPhotos,
      subAlbumCount = 0,
      lastModifiedMs = lastMod,
      directories = distinctDirs,
      bypassNoMedia = bypassNoMedia,
    )
  }

  /**
   * Builds a [GalleryAlbum] model for [directory], resolving its most recent photo, direct photo count,
   * total photo count (including nested folders), and nested folder count.
   *
   * When [deferAlbumArt] is `true`, deep recursive scanning for [GalleryAlbum.mostRecentPhoto] is
   * skipped during initial folder listing so it can be resolved asynchronously in the background via
   * [resolveAlbumArtAsync].
   */
  fun buildAlbum(
    directory: File,
    maxDepth: Int = 8,
    deferAlbumArt: Boolean = false,
    bypassNoMedia: Boolean = false,
  ): GalleryAlbum {
    return buildMergedAlbum(
      directories = listOf(directory),
      maxDepth = maxDepth,
      deferAlbumArt = deferAlbumArt,
      bypassNoMedia = bypassNoMedia,
    )
  }

  /**
   * Builds a unified [GalleryAlbum] model across one or more [directories] (e.g. when same-named
   * subfolders in `DCIM`, `Pictures`, and `Photos` are merged as if they were in the same folder).
   * If all [directories] are `Downloads` folders, builds a single flat `"Downloads"` album.
   */
  fun buildMergedAlbum(
    directories: List<File>,
    maxDepth: Int = 8,
    deferAlbumArt: Boolean = false,
    bypassNoMedia: Boolean = false,
  ): GalleryAlbum {
    val distinctDirs = mutableListOf<File>()
    for (dir in directories) {
      if (distinctDirs.none { it.absolutePath.equals(dir.absolutePath, ignoreCase = true) }) {
        distinctDirs.add(dir)
      }
    }
    if (distinctDirs.isNotEmpty() && distinctDirs.all { isDownloadsDirectory(it) }) {
      return buildDownloadsAlbum(
        directories = distinctDirs,
        maxDepth = maxDepth,
        deferAlbumArt = deferAlbumArt,
        bypassNoMedia = bypassNoMedia,
      )
    }
    val primaryDir = distinctDirs.firstOrNull() ?: File("")

    val children = distinctDirs.flatMap { dir ->
      if (dir.exists() && dir.isDirectory && (bypassNoMedia || !hasNoMediaFile(dir))) {
        try {
          dir.listFiles()?.toList().orEmpty()
        } catch (_: Throwable) {
          emptyList()
        }
      } else {
        emptyList()
      }
    }

    val directPhotoFiles = children
      .filter { isPhotoFile(it) }
      .distinctBy { it.absolutePath }
    val directPhotos = directPhotoFiles.size
    val subAlbums = children
      .filter { isAlbumDirectory(it, bypassNoMedia = bypassNoMedia) }
      .map { it.name.lowercase(Locale.ROOT) }
      .distinct()
      .size

    val mostRecent = when {
      deferAlbumArt -> null
      subAlbums == 0 -> {
        directPhotoFiles.maxWithOrNull(
          compareBy<File> { it.lastModified() }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        )
      }
      else -> findMostRecentPhoto(distinctDirs, maxDepth = maxDepth, bypassNoMedia = bypassNoMedia)
    }

    val totalPhotos = if (subAlbums == 0 || deferAlbumArt) {
      directPhotos
    } else {
      countTotalPhotos(distinctDirs, maxDepth = maxDepth, bypassNoMedia = bypassNoMedia)
    }

    val lastMod = mostRecent?.lastModified()
      ?: distinctDirs.maxOfOrNull { if (it.exists()) it.lastModified() else 0L }
      ?: 0L

    return GalleryAlbum(
      directory = primaryDir,
      name = primaryDir.name.ifBlank { primaryDir.absolutePath },
      path = primaryDir.absolutePath,
      mostRecentPhoto = mostRecent,
      directPhotoCount = directPhotos,
      totalPhotoCount = totalPhotos,
      subAlbumCount = subAlbums,
      lastModifiedMs = lastMod,
      directories = distinctDirs,
      bypassNoMedia = bypassNoMedia,
    )
  }

  /**
   * Resolves an album's cover photo ([GalleryAlbum.mostRecentPhoto]), total photo count, and
   * pre-decodes its thumbnail bitmap on a background I/O thread ([Dispatchers.IO]).
   */
  suspend fun resolveAlbumArtAsync(
    album: GalleryAlbum,
    maxDepth: Int = 8,
    reqSizePx: Int = 360,
  ): GalleryAlbum = withContext(Dispatchers.IO) {
    ensureActive()
    val mostRecent = album.mostRecentPhoto ?: findMostRecentPhoto(
      directories = album.directories,
      maxDepth = maxDepth,
      bypassNoMedia = album.bypassNoMedia,
    )
    val totalPhotos = if (album.subAlbumCount == 0) {
      album.directPhotoCount
    } else if (album.totalPhotoCount > album.directPhotoCount) {
      album.totalPhotoCount
    } else {
      countTotalPhotos(
        directories = album.directories,
        maxDepth = maxDepth,
        bypassNoMedia = album.bypassNoMedia,
      )
    }
    ensureActive()
    if (mostRecent != null) {
      decodeThumbnailBitmap(mostRecent, reqSizePx = reqSizePx)
    }
    album.copy(
      mostRecentPhoto = mostRecent,
      totalPhotoCount = totalPhotos,
      lastModifiedMs = mostRecent?.lastModified() ?: album.lastModifiedMs,
    )
  }

  /**
   * Pre-decodes and caches album cover thumbnails in the background on a bounded I/O pool for [albums].
   */
  suspend fun prefetchAlbumArt(
    albums: List<GalleryAlbum>,
    reqSizePx: Int = 360,
  ) = withContext(thumbnailPrefetchDispatcher) {
    for (album in albums) {
      ensureActive()
      val coverFile = album.mostRecentPhoto ?: continue
      if (getCachedThumbnailBitmap(coverFile, reqSizePx, album.lastModifiedMs) == null) {
        decodeThumbnailBitmap(coverFile, reqSizePx = reqSizePx, lastModifiedMs = album.lastModifiedMs)
      }
    }
  }

  /**
   * Speculatively prefetches upcoming photo thumbnails on a low-concurrency background pool,
   * yielding whenever visible tiles are actively decoding.
   */
  suspend fun prefetchPhotoThumbnails(
    photos: List<GalleryPhoto>,
    reqSizePx: Int = 360,
  ) = withContext(thumbnailPrefetchDispatcher) {
    for (photo in photos) {
      ensureActive()
      if (isThumbnailDecodingActive()) {
        delay(80L)
        ensureActive()
      }
      if (getCachedThumbnailBitmap(photo.file, reqSizePx, photo.lastModifiedMs) == null) {
        decodeThumbnailBitmap(
          file = photo.file,
          reqSizePx = reqSizePx,
          lastModifiedMs = photo.lastModifiedMs,
        )
      }
    }
  }

  /**
   * Loads the root contents of the Gallery from the default folders (`DCIM` and `Pictures` under
   * scoped storage, plus `Downloads` when [hasFullFilesPermission] is `true`, plus any [additionalPaths]):
   * - `DCIM`, `Pictures`, and `Photos` (and non-Downloads folders) have their subdirectories un-nested
   *   as top-level albums (merging same-named subfolders) and their direct photo files combined at root.
   * - `Downloads` (including Android's `Download` folder) is treated as a single `"Downloads"` album
   *   in [AlbumContents.nestedAlbums].
   */
  fun loadRootContents(
    rootDirectory: File = FileManagerEngine.getUserRootDirectory(),
    folders: List<File>? = null,
    additionalPaths: List<String> = emptyList(),
    hasFullFilesPermission: Boolean = false,
  ): AlbumContents {
    val targetFolders = (
      folders ?: resolveGalleryFolders(
        rootDirectory = rootDirectory,
        additionalPaths = additionalPaths,
        hasFullFilesPermission = hasFullFilesPermission,
      )
      )
      .filterNot { isHiddenByNoMedia(it) }
    val downloadsFolders = targetFolders.filter { isDownloadsDirectory(it) && isAlbumDirectory(it) }
    val unNestedFolders = targetFolders.filterNot { isDownloadsDirectory(it) }

    val baseContents = loadMergedAlbumContents(unNestedFolders)
    val mergedNestedAlbums = if (downloadsFolders.isNotEmpty()) {
      val existingDownloadsAlbum = baseContents.nestedAlbums.find {
        it.name.equals("Downloads", ignoreCase = true) || it.name.equals("Download", ignoreCase = true)
      }
      val allDownloadsDirs = if (existingDownloadsAlbum != null) {
        downloadsFolders + existingDownloadsAlbum.directories
      } else {
        downloadsFolders
      }
      val downloadsAlbum = buildDownloadsAlbum(allDownloadsDirs)
      (
        baseContents.nestedAlbums.filterNot {
          it.name.equals("Downloads", ignoreCase = true) || it.name.equals("Download", ignoreCase = true)
        } + downloadsAlbum
      ).sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    } else {
      baseContents.nestedAlbums
    }

    return baseContents.copy(
      directory = targetFolders.firstOrNull() ?: baseContents.directory,
      nestedAlbums = mergedNestedAlbums,
      directories = targetFolders,
    )
  }

  /**
   * Loads the root-level albums for the Gallery (`DCIM` and `Pictures` un-nested, plus
   * `Downloads` treated as a single album when [hasFullFilesPermission] is `true`).
   */
  fun loadRootAlbums(
    rootDirectory: File = FileManagerEngine.getUserRootDirectory(),
    folders: List<File>? = null,
    additionalPaths: List<String> = emptyList(),
    hasFullFilesPermission: Boolean = false,
  ): List<GalleryAlbum> {
    return loadRootContents(
      rootDirectory = rootDirectory,
      folders = folders,
      additionalPaths = additionalPaths,
      hasFullFilesPermission = hasFullFilesPermission,
    ).nestedAlbums
  }

  /**
   * Loads the contents of [album] across all of its backing [GalleryAlbum.directories].
   */
  fun loadAlbumContents(
    album: GalleryAlbum,
    bypassNoMedia: Boolean = album.bypassNoMedia,
  ): AlbumContents {
    return loadMergedAlbumContents(album.directories, bypassNoMedia = bypassNoMedia)
  }

  /**
   * Loads the contents of [albumDirectory]:
   * - [AlbumContents.nestedAlbums]: Direct subdirectories inside [albumDirectory] (each with its own
   *   most recent photo and label), sorted alphabetically by folder name.
   * - [AlbumContents.photos]: Direct photo files inside [albumDirectory], sorted newest first.
   */
  fun loadAlbumContents(
    albumDirectory: File,
    bypassNoMedia: Boolean = false,
  ): AlbumContents {
    return loadMergedAlbumContents(listOf(albumDirectory), bypassNoMedia = bypassNoMedia)
  }

  /**
   * Loads the contents of a [GalleryFolder] navigation pill. Custom folders (`folder.isCustom == true`)
   * bypass `.nomedia` files so their photos and nested albums are visible when viewing the custom folder.
   */
  fun loadFolderPillContents(
    folder: GalleryFolder,
    rootDirectory: File = FileManagerEngine.getUserRootDirectory(),
  ): AlbumContents {
    val dir = resolveDirectoryForFolder(folder, rootDirectory)
    val dirs = if (folder.defaultFolder == GalleryDefaultFolder.DOWNLOADS) {
      val pluralDownloads = File(rootDirectory, "Downloads")
      if (pluralDownloads.exists() && pluralDownloads.isDirectory &&
        !pluralDownloads.absolutePath.equals(dir.absolutePath, ignoreCase = true)
      ) {
        listOf(dir, pluralDownloads)
      } else {
        listOf(dir)
      }
    } else {
      listOf(dir)
    }
    return loadMergedAlbumContents(
      directories = dirs,
      bypassNoMedia = folder.isCustom,
    )
  }

  /**
   * Loads and merges the contents of multiple [directories] as if they were the same folder:
   * - When [directories] represent the `Downloads` folder, treats `Downloads` as a single flat album
   *   with no nested sub-albums and all media files inside `Downloads` collected together.
   * - Otherwise, subdirectories across [directories] are un-nested to the top level, merging any
   *   subdirectories that share the same name (case-insensitively) into a single [GalleryAlbum],
   *   and direct photo files across [directories] are combined and sorted newest first.
   */
  fun loadMergedAlbumContents(
    directories: List<File>,
    bypassNoMedia: Boolean = false,
  ): AlbumContents {
    val distinctDirs = mutableListOf<File>()
    for (dir in directories) {
      if (distinctDirs.none { it.absolutePath.equals(dir.absolutePath, ignoreCase = true) }) {
        distinctDirs.add(dir)
      }
    }
    val primaryDir = distinctDirs.firstOrNull() ?: File("")

    if (distinctDirs.isNotEmpty() && distinctDirs.all { isDownloadsDirectory(it) }) {
      val photos = collectMediaFilesInDirectories(
        directories = distinctDirs,
        maxDepth = 8,
        bypassNoMedia = bypassNoMedia,
      )
        .sortedWith(
          compareByDescending<File> { it.lastModified() }
            .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
        )
        .map { file ->
          GalleryPhoto(
            file = file,
            name = file.name,
            path = file.absolutePath,
            sizeBytes = file.length(),
            lastModifiedMs = file.lastModified(),
            extension = file.extension.lowercase(Locale.ROOT),
          )
        }
      return AlbumContents(
        directory = primaryDir,
        nestedAlbums = emptyList(),
        photos = photos,
        directories = distinctDirs,
      )
    }

    val children = distinctDirs.flatMap { dir ->
      if (dir.exists() && dir.isDirectory && (bypassNoMedia || !hasNoMediaFile(dir))) {
        try {
          dir.listFiles()?.toList().orEmpty()
        } catch (_: Throwable) {
          emptyList()
        }
      } else {
        emptyList()
      }
    }

    val groupedSubDirs = LinkedHashMap<String, MutableList<File>>()
    for (child in children) {
      if (isAlbumDirectory(child, bypassNoMedia = bypassNoMedia)) {
        val key = child.name.lowercase(Locale.ROOT)
        groupedSubDirs.getOrPut(key) { mutableListOf() }.add(child)
      }
    }

    val nestedAlbums = groupedSubDirs.values
      .map { groupDirs -> buildMergedAlbum(groupDirs, bypassNoMedia = bypassNoMedia) }
      .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    val photos = children
      .filter { isPhotoFile(it) }
      .distinctBy { it.absolutePath }
      .sortedWith(
        compareByDescending<File> { it.lastModified() }
          .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      )
      .map { file ->
        GalleryPhoto(
          file = file,
          name = file.name,
          path = file.absolutePath,
          sizeBytes = file.length(),
          lastModifiedMs = file.lastModified(),
          extension = file.extension.lowercase(Locale.ROOT),
        )
      }

    return AlbumContents(
      directory = primaryDir,
      nestedAlbums = nestedAlbums,
      photos = photos,
      directories = distinctDirs,
    )
  }

  /**
   * Sorts [albums] according to [sortOrder].
   */
  fun sortAlbums(
    albums: List<GalleryAlbum>,
    sortOrder: GallerySortOrder,
    randomSeed: Long = 0L,
  ): List<GalleryAlbum> {
    if (albums.size <= 1) return albums.toList()
    if (sortOrder == GallerySortOrder.RANDOM) {
      val rng = if (randomSeed != 0L) kotlin.random.Random(randomSeed) else kotlin.random.Random.Default
      var shuffled = albums.shuffled(rng)
      if (albums.size > 1 && shuffled.map { it.path } == albums.map { it.path }) {
        shuffled = albums.drop(1) + albums.first()
      }
      return shuffled
    }
    val comparator: Comparator<GalleryAlbum> = when (sortOrder) {
      GallerySortOrder.DATE_DESC ->
        compareByDescending<GalleryAlbum> { it.lastModifiedMs }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.DATE_ASC ->
        compareBy<GalleryAlbum> { it.lastModifiedMs }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.NAME_ASC ->
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.NAME_DESC ->
        compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.SIZE_DESC ->
        compareByDescending<GalleryAlbum> { it.totalPhotoCount }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.SIZE_ASC ->
        compareBy<GalleryAlbum> { it.totalPhotoCount }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.RANDOM ->
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
    }
    return albums.sortedWith(comparator)
  }

  /**
   * Sorts [photos] according to [sortOrder].
   */
  fun sortPhotos(
    photos: List<GalleryPhoto>,
    sortOrder: GallerySortOrder,
    randomSeed: Long = 0L,
  ): List<GalleryPhoto> {
    if (photos.size <= 1) return photos.toList()
    if (sortOrder == GallerySortOrder.RANDOM) {
      val rng = if (randomSeed != 0L) kotlin.random.Random(randomSeed) else kotlin.random.Random.Default
      var shuffled = photos.shuffled(rng)
      if (photos.size > 1 && shuffled.map { it.path } == photos.map { it.path }) {
        shuffled = photos.drop(1) + photos.first()
      }
      return shuffled
    }
    val comparator: Comparator<GalleryPhoto> = when (sortOrder) {
      GallerySortOrder.DATE_DESC ->
        compareByDescending<GalleryPhoto> { it.lastModifiedMs }
          .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.DATE_ASC ->
        compareBy<GalleryPhoto> { it.lastModifiedMs }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.NAME_ASC ->
        compareBy<GalleryPhoto, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
          .thenByDescending { it.lastModifiedMs }
      GallerySortOrder.NAME_DESC ->
        compareByDescending<GalleryPhoto, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
          .thenByDescending { it.lastModifiedMs }
      GallerySortOrder.SIZE_DESC ->
        compareByDescending<GalleryPhoto> { it.sizeBytes }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.SIZE_ASC ->
        compareBy<GalleryPhoto> { it.sizeBytes }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      GallerySortOrder.RANDOM ->
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
    }
    return photos.sortedWith(comparator)
  }

  /**
   * Resolves the root folder group title (`"DCIM"`, `"Pictures"`, `"Download"`, etc.) for [file].
   */
  fun resolveDefaultFolderGroupTitle(file: File): String {
    var current: File? = file.absoluteFile
    while (current != null) {
      val name = current.name
      if (name.equals("DCIM", ignoreCase = true)) return "DCIM"
      if (name.equals("Pictures", ignoreCase = true)) return "Pictures"
      if (name.equals("Downloads", ignoreCase = true) || name.equals("Download", ignoreCase = true)) {
        return "Download"
      }
      current = current.parentFile
    }
    return "Pictures"
  }

  /**
   * Groups albums and photos by their root folders (`"DCIM"`, `"Pictures"`, and `"Download"`,
   * plus any custom loaded root folders) when [GalleryGroupOption.FOLDERS] is selected.
   */
  fun groupByDefaultFolders(
    rootDirectories: List<File>,
    currentAlbum: GalleryAlbum? = null,
    sortOrder: GallerySortOrder = GallerySortOrder.DATE_DESC,
    searchQuery: String = "",
    selectedTag: String? = null,
    indexMap: Map<String, GalleryPhotoIndexEntry> = emptyMap(),
    bypassNoMedia: Boolean = currentAlbum?.bypassNoMedia ?: false,
    randomSeed: Long = 0L,
  ): List<GalleryFolderGroup> {
    val sourceDirs = if (currentAlbum != null) {
      currentAlbum.directories
    } else if (bypassNoMedia) {
      rootDirectories
    } else {
      rootDirectories.filterNot { isHiddenByNoMedia(it) }
    }

    val dirsByGroupTitle = LinkedHashMap<String, MutableList<File>>()
    for (dir in sourceDirs) {
      val title = when {
        dir.name.equals("DCIM", ignoreCase = true) -> "DCIM"
        dir.name.equals("Pictures", ignoreCase = true) -> "Pictures"
        dir.name.equals("Downloads", ignoreCase = true) || dir.name.equals("Download", ignoreCase = true) -> "Download"
        currentAlbum == null && dir.name.isNotBlank() -> dir.name
        else -> resolveDefaultFolderGroupTitle(dir)
      }
      dirsByGroupTitle.getOrPut(title) { mutableListOf() }.add(dir)
    }

    val hasSearch = searchQuery.isNotBlank() || !selectedTag.isNullOrBlank()
    val groups = mutableListOf<GalleryFolderGroup>()

    for ((title, groupDirs) in dirsByGroupTitle) {
      val isRootDownloadsGroup = currentAlbum == null && (title.equals("Download", ignoreCase = true) || title.equals("Downloads", ignoreCase = true))
      val contents = if (isRootDownloadsGroup) {
        val validDownloadDirs = groupDirs.filter { isAlbumDirectory(it, bypassNoMedia = bypassNoMedia) }
        val downloadsAlbum = if (validDownloadDirs.isNotEmpty()) {
          buildDownloadsAlbum(validDownloadDirs, bypassNoMedia = bypassNoMedia)
        } else {
          null
        }
        AlbumContents(
          directory = groupDirs.firstOrNull() ?: File("Download"),
          nestedAlbums = if (downloadsAlbum != null && downloadsAlbum.totalPhotoCount > 0) {
            listOf(downloadsAlbum)
          } else {
            emptyList()
          },
          photos = emptyList(),
          directories = groupDirs,
        )
      } else {
        loadMergedAlbumContents(groupDirs, bypassNoMedia = bypassNoMedia)
      }
      if (hasSearch) {
        val scopeFiles = collectMediaFiles(contents.nestedAlbums, contents.photos)
        val scopePhotos = scopeFiles.map { file ->
          GalleryPhoto(
            file = file,
            name = file.name,
            path = file.absolutePath,
            sizeBytes = file.length(),
            lastModifiedMs = file.lastModified(),
            extension = file.extension.lowercase(Locale.ROOT),
          )
        }
        val searchRes = searchGallery(
          albums = contents.nestedAlbums,
          directPhotos = contents.photos,
          allScopePhotos = scopePhotos,
          indexMap = indexMap,
          searchQuery = searchQuery,
          selectedTag = selectedTag,
          sortOrder = sortOrder,
          randomSeed = randomSeed,
        )
        if (searchRes.matchingAlbums.isNotEmpty() || searchRes.matchingPhotos.isNotEmpty()) {
          groups.add(
            GalleryFolderGroup(
              title = title,
              albums = searchRes.matchingAlbums,
              photos = searchRes.matchingPhotos,
            )
          )
        }
      } else {
        val sortedAlbums = sortAlbums(contents.nestedAlbums, sortOrder, randomSeed)
        val sortedPhotos = sortPhotos(contents.photos, sortOrder, randomSeed)
        if (sortedAlbums.isNotEmpty() || sortedPhotos.isNotEmpty()) {
          groups.add(
            GalleryFolderGroup(
              title = title,
              albums = sortedAlbums,
              photos = sortedPhotos,
            )
          )
        }
      }
    }

    // Order standard default folders ("DCIM", "Pictures", "Download") consistently
    val folderPriority = listOf("DCIM", "Pictures", "Download")
    return groups.sortedWith(
      compareBy<GalleryFolderGroup> { group ->
        val idx = folderPriority.indexOfFirst { it.equals(group.title, ignoreCase = true) }
        if (idx >= 0) idx else 100
      }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    )
  }

  private var inMemoryDefaultSortGroupConfig = GallerySortGroupConfig()
  private val inMemoryFolderSortGroupMap = mutableMapOf<String, GallerySortGroupConfig>()

  fun clearSortGroupConfigs() {
    inMemoryDefaultSortGroupConfig = GallerySortGroupConfig()
    inMemoryFolderSortGroupMap.clear()
  }

  fun serializeSortGroupConfig(config: GallerySortGroupConfig): String {
    return "${config.groupOption.name}:${config.sortOrder.name}"
  }

  fun parseSortGroupConfig(raw: String?): GallerySortGroupConfig? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.split(":")
    if (parts.size != 2) return null
    return try {
      val group = GalleryGroupOption.valueOf(parts[0].trim())
      val sort = GallerySortOrder.valueOf(parts[1].trim())
      GallerySortGroupConfig(groupOption = group, sortOrder = sort)
    } catch (_: IllegalArgumentException) {
      null
    }
  }

  fun getDefaultSortGroupConfig(context: Context? = null): GallerySortGroupConfig {
    if (context == null) return inMemoryDefaultSortGroupConfig
    return try {
      val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
      val combined = parseSortGroupConfig(prefs.getString(PREF_KEY_GALLERY_DEFAULT_SORT_GROUP, null))
      if (combined != null) {
        combined
      } else {
        val savedGroup = prefs.getString(PREF_KEY_GALLERY_GROUP_OPTION, null)
        val savedSort = prefs.getString(PREF_KEY_GALLERY_SORT_ORDER, null)
        if (savedGroup != null || savedSort != null) {
          GallerySortGroupConfig(
            groupOption = GalleryGroupOption.fromNameOrDefault(savedGroup),
            sortOrder = GallerySortOrder.fromNameOrDefault(savedSort),
          )
        } else {
          GallerySortGroupConfig()
        }
      }
    } catch (_: Throwable) {
      inMemoryDefaultSortGroupConfig
    }
  }

  fun setDefaultSortGroupConfig(
    context: Context? = null,
    config: GallerySortGroupConfig,
  ) {
    inMemoryDefaultSortGroupConfig = config
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
      prefs.edit()
        .putString(PREF_KEY_GALLERY_DEFAULT_SORT_GROUP, serializeSortGroupConfig(config))
        .putString(PREF_KEY_GALLERY_GROUP_OPTION, config.groupOption.name)
        .putString(PREF_KEY_GALLERY_SORT_ORDER, config.sortOrder.name)
        .apply()
    } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
  }

  fun getFolderSortGroupConfig(
    context: Context? = null,
    folderKey: String,
  ): GallerySortGroupConfig? {
    if (context == null) return inMemoryFolderSortGroupMap[folderKey]
    return try {
      val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
      parseSortGroupConfig(prefs.getString(PREF_PREFIX_GALLERY_FOLDER_SORT_GROUP + folderKey, null))
    } catch (_: Throwable) {
      inMemoryFolderSortGroupMap[folderKey]
    }
  }

  fun getFolderSortGroupConfig(
    context: Context? = null,
    directory: File,
  ): GallerySortGroupConfig? = getFolderSortGroupConfig(context, directory.absolutePath)

  fun hasFolderSortGroupConfig(
    context: Context? = null,
    folderKey: String,
  ): Boolean {
    return getFolderSortGroupConfig(context, folderKey) != null
  }

  fun hasFolderSortGroupConfig(
    context: Context? = null,
    directory: File,
  ): Boolean = hasFolderSortGroupConfig(context, directory.absolutePath)

  fun setFolderSortGroupConfig(
    context: Context? = null,
    folderKey: String,
    config: GallerySortGroupConfig,
  ) {
    inMemoryFolderSortGroupMap[folderKey] = config
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
      prefs.edit()
        .putString(PREF_PREFIX_GALLERY_FOLDER_SORT_GROUP + folderKey, serializeSortGroupConfig(config))
        .apply()
    } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
  }

  fun setFolderSortGroupConfig(
    context: Context? = null,
    directory: File,
    config: GallerySortGroupConfig,
  ) = setFolderSortGroupConfig(context, directory.absolutePath, config)

  fun removeFolderSortGroupConfig(
    context: Context? = null,
    folderKey: String,
  ) {
    inMemoryFolderSortGroupMap.remove(folderKey)
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(GALLERY_PREFS_NAME, Context.MODE_PRIVATE)
      prefs.edit()
        .remove(PREF_PREFIX_GALLERY_FOLDER_SORT_GROUP + folderKey)
        .apply()
    } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
  }

  fun removeFolderSortGroupConfig(
    context: Context? = null,
    directory: File,
  ) = removeFolderSortGroupConfig(context, directory.absolutePath)

  fun resolveSortGroupConfig(
    context: Context? = null,
    folderKey: String,
  ): Pair<GallerySortGroupConfig, Boolean> {
    val folderConfig = getFolderSortGroupConfig(context, folderKey)
    return if (folderConfig != null) {
      folderConfig to true
    } else {
      getDefaultSortGroupConfig(context) to false
    }
  }

  /**
   * Groups [photos] according to [groupOption] and sorts items within each group according to [sortOrder].
   */
  fun groupPhotos(
    photos: List<GalleryPhoto>,
    groupOption: GalleryGroupOption,
    sortOrder: GallerySortOrder = GallerySortOrder.DATE_DESC,
    indexMap: Map<String, GalleryPhotoIndexEntry> = emptyMap(),
    nowMs: Long = System.currentTimeMillis(),
    randomSeed: Long = 0L,
  ): List<GalleryPhotoGroup> {
    val sorted = sortPhotos(photos.distinctBy { it.path }, sortOrder, randomSeed)
    if (sorted.isEmpty()) return emptyList()

    return when (groupOption) {
      GalleryGroupOption.FOLDERS,
      GalleryGroupOption.NONE -> {
        listOf(GalleryPhotoGroup(title = "", photos = sorted))
      }

      GalleryGroupOption.DATE -> {
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
        val todayCal = Calendar.getInstance().apply {
          timeInMillis = nowMs
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        val startOfTodayMs = todayCal.timeInMillis
        val startOfYesterdayMs = startOfTodayMs - 24L * 60L * 60L * 1000L
        val startOfWeekMs = startOfTodayMs - 6L * 24L * 60L * 60L * 1000L

        val buckets = LinkedHashMap<String, MutableList<GalleryPhoto>>()
        val dateOrderedPhotos = if (sortOrder == GallerySortOrder.DATE_ASC) {
          sorted.sortedWith(
            compareBy<GalleryPhoto> { it.lastModifiedMs }
              .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
          )
        } else {
          sorted.sortedWith(
            compareByDescending<GalleryPhoto> { it.lastModifiedMs }
              .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
          )
        }

        for (photo in dateOrderedPhotos) {
          val ts = photo.lastModifiedMs
          val label = when {
            ts >= startOfTodayMs -> "Today"
            ts >= startOfYesterdayMs -> "Yesterday"
            ts >= startOfWeekMs -> "This Week"
            else -> monthFormat.format(Date(ts))
          }
          buckets.getOrPut(label) { mutableListOf() }.add(photo)
        }

        buckets.map { (title, groupItems) ->
          GalleryPhotoGroup(
            title = title,
            photos = sortPhotos(groupItems, sortOrder, randomSeed),
          )
        }
      }

      GalleryGroupOption.MEDIA_TYPE -> {
        val photosBucket = mutableListOf<GalleryPhoto>()
        val videosBucket = mutableListOf<GalleryPhoto>()
        val gifsBucket = mutableListOf<GalleryPhoto>()
        val screenshotsBucket = mutableListOf<GalleryPhoto>()

        for (photo in sorted) {
          val entry = indexMap[photo.path]
          val lowerName = photo.name.lowercase(Locale.ROOT)
          val lowerParent = photo.file.parentFile?.name?.lowercase(Locale.ROOT).orEmpty()
          val isScreenshot = lowerName.contains("screenshot") ||
            lowerParent.contains("screenshot") ||
            entry?.autoTags?.any { it.equals("Screenshot", ignoreCase = true) } == true
          when {
            photo.isVideo -> videosBucket.add(photo)
            photo.extension.equals("gif", ignoreCase = true) -> gifsBucket.add(photo)
            isScreenshot -> screenshotsBucket.add(photo)
            else -> photosBucket.add(photo)
          }
        }

        buildList {
          if (photosBucket.isNotEmpty()) add(GalleryPhotoGroup("Photos", photosBucket))
          if (videosBucket.isNotEmpty()) add(GalleryPhotoGroup("Videos", videosBucket))
          if (gifsBucket.isNotEmpty()) add(GalleryPhotoGroup("GIFs", gifsBucket))
          if (screenshotsBucket.isNotEmpty()) add(GalleryPhotoGroup("Screenshots", screenshotsBucket))
        }
      }

      GalleryGroupOption.SMART_TAGS -> {
        val orderedTags = extractAvailableAutoTags(sorted, indexMap).map { it.first }
        val groups = mutableListOf<GalleryPhotoGroup>()
        for (tag in orderedTags) {
          val matching = sorted.filter { photo ->
            indexMap[photo.path]?.autoTags?.any { it.equals(tag, ignoreCase = true) } == true
          }
          if (matching.isNotEmpty()) {
            groups.add(GalleryPhotoGroup(title = tag, photos = matching))
          }
        }
        val untagged = sorted.filter { photo ->
          indexMap[photo.path]?.autoTags.isNullOrEmpty()
        }
        if (untagged.isNotEmpty()) {
          groups.add(GalleryPhotoGroup(title = "Untagged", photos = untagged))
        }
        groups
      }
    }
  }

  /**
   * Collects all distinct media [File]s across the selected [albums] (recursively up to [maxDepth])
   * and selected [photos].
   */
  fun collectMediaFiles(
    albums: List<GalleryAlbum>,
    photos: List<GalleryPhoto>,
    maxDepth: Int = 8,
  ): List<File> {
    val result = LinkedHashMap<String, File>()

    fun scan(dir: File, depth: Int, bypassNoMedia: Boolean) {
      if (depth > maxDepth) return
      if (!bypassNoMedia && hasNoMediaFile(dir)) return
      val children = try {
        dir.listFiles()
      } catch (_: Throwable) {
        null
      } ?: return

      for (child in children) {
        if (child.name.startsWith(".")) continue
        if (child.isFile && isPhotoFile(child)) {
          result.putIfAbsent(child.absolutePath, child)
        } else if (child.isDirectory && depth < maxDepth) {
          scan(child, depth + 1, bypassNoMedia)
        }
      }
    }

    for (album in albums) {
      for (dir in album.directories) {
        if (dir.exists() && dir.isDirectory) {
          scan(dir, 0, album.bypassNoMedia)
        }
      }
    }
    for (photo in photos) {
      if (photo.file.exists() && photo.file.isFile) {
        result.putIfAbsent(photo.file.absolutePath, photo.file)
      }
    }
    return result.values.toList()
  }

  /**
   * Computes aggregated size and count metadata for a multi-selection of [albums] and [photos].
   */
  fun getBulkSelectionInfo(
    albums: List<GalleryAlbum>,
    photos: List<GalleryPhoto>,
    maxDepth: Int = 8,
  ): GalleryBulkSelectionInfo {
    val mediaFiles = collectMediaFiles(albums, photos, maxDepth = maxDepth)
    val totalBytes = mediaFiles.sumOf { file ->
      try {
        file.length()
      } catch (_: Throwable) {
        0L
      }
    }
    return GalleryBulkSelectionInfo(
      albumCount = albums.size,
      photoCount = photos.size,
      totalMediaFileCount = mediaFiles.size,
      totalSizeBytes = totalBytes,
      formattedSize = FileManagerEngine.formatFileSize(totalBytes),
    )
  }

  /**
   * Deletes all selected [albums] (including all backing [GalleryAlbum.directories]) and [photos].
   * Returns the total number of selected items (albums + photos) deleted.
   */
  fun deleteSelectedItems(
    albums: List<GalleryAlbum>,
    photos: List<GalleryPhoto>,
  ): Int {
    var deletedCount = 0
    for (album in albums) {
      var anyDeleted = false
      for (dir in album.directories) {
        if (FileManagerEngine.deleteFileOrDirectory(dir)) {
          anyDeleted = true
        }
      }
      if (anyDeleted) deletedCount++
    }
    for (photo in photos) {
      if (FileManagerEngine.deleteFileOrDirectory(photo.file)) {
        deletedCount++
      }
    }
    return deletedCount
  }

  /**
   * Copies all selected [albums] and [photos] into [destinationDir].
   * Returns the total number of selected items (albums + photos) copied.
   */
  fun copySelectedItems(
    albums: List<GalleryAlbum>,
    photos: List<GalleryPhoto>,
    destinationDir: File,
  ): Int {
    if (!destinationDir.exists()) {
      destinationDir.mkdirs()
    }
    if (!destinationDir.isDirectory) return 0

    var copiedCount = 0
    for (album in albums) {
      val validDirs = album.directories.filter { it.exists() && it.isDirectory }
      if (validDirs.isEmpty()) continue
      if (validDirs.size == 1) {
        copiedCount += FileManagerEngine.copyMultipleFiles(validDirs, destinationDir)
      } else {
        try {
          var targetAlbumDir = File(destinationDir, album.name)
          if (targetAlbumDir.exists() && validDirs.none { it.absolutePath.equals(targetAlbumDir.absolutePath, ignoreCase = true) }) {
            var i = 1
            do {
              targetAlbumDir = File(destinationDir, "${album.name} (copy $i)")
              i++
            } while (targetAlbumDir.exists())
          }
          targetAlbumDir.mkdirs()
          for (srcDir in validDirs) {
            if (srcDir.absolutePath.equals(targetAlbumDir.absolutePath, ignoreCase = true)) continue
            val children = srcDir.listFiles().orEmpty().toList()
            FileManagerEngine.copyMultipleFiles(children, targetAlbumDir)
          }
          copiedCount++
        } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
      }
    }
    if (photos.isNotEmpty()) {
      copiedCount += FileManagerEngine.copyMultipleFiles(photos.map { it.file }, destinationDir)
    }
    return copiedCount
  }

  /**
   * Moves all selected [albums] and [photos] into [destinationDir].
   * Returns the total number of selected items (albums + photos) moved.
   */
  fun moveSelectedItems(
    albums: List<GalleryAlbum>,
    photos: List<GalleryPhoto>,
    destinationDir: File,
  ): Int {
    if (!destinationDir.exists()) {
      destinationDir.mkdirs()
    }
    if (!destinationDir.isDirectory) return 0

    var movedCount = 0
    for (album in albums) {
      val validDirs = album.directories.filter { it.exists() && it.isDirectory }
      if (validDirs.isEmpty()) continue
      if (validDirs.size == 1) {
        val singleDir = validDirs.first()
        if (singleDir.parentFile?.absolutePath.equals(destinationDir.absolutePath, ignoreCase = true)) {
          movedCount++
        } else {
          movedCount += FileManagerEngine.moveMultipleFiles(validDirs, destinationDir)
        }
      } else {
        try {
          if (validDirs.any { FileManagerEngine.isSameOrDescendant(destinationDir, it) }) {
            continue
          }
          val targetAlbumDir = File(destinationDir, album.name)
          targetAlbumDir.mkdirs()
          var allDirsMoved = true
          for (srcDir in validDirs) {
            if (srcDir.absolutePath.equals(targetAlbumDir.absolutePath, ignoreCase = true)) continue
            val children = srcDir.listFiles()?.toList()
            if (children == null) {
              allDirsMoved = false
              continue
            }
            val moved = FileManagerEngine.moveMultipleFiles(children, targetAlbumDir)
            val remaining = srcDir.listFiles()
            if (moved == children.size && remaining != null && remaining.isEmpty()) {
              if (!srcDir.delete()) {
                allDirsMoved = false
              }
            } else {
              allDirsMoved = false
            }
          }
          if (allDirsMoved) {
            movedCount++
          }
        } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
      }
    }
    if (photos.isNotEmpty()) {
      movedCount += FileManagerEngine.moveMultipleFiles(photos.map { it.file }, destinationDir)
    }
    return movedCount
  }

  /**
   * Asynchronously decodes a downsampled thumbnail [Bitmap] from [file] on a bounded background
   * decode pool, caching the result in memory and on disk for subsequent UI lookups.
   */
  suspend fun loadThumbnailBitmapAsync(
    file: File,
    reqSizePx: Int = 360,
    lastModifiedMs: Long = -1L,
  ): Bitmap? {
    getCachedThumbnailBitmap(file, reqSizePx, lastModifiedMs)?.let { return it }
    return withContext(thumbnailDecodeDispatcher) {
      ensureActive()
      activeThumbnailDecodeCount.incrementAndGet()
      try {
        decodeThumbnailBitmap(file, reqSizePx, lastModifiedMs)
      } finally {
        activeThumbnailDecodeCount.decrementAndGet()
      }
    }
  }

  private fun isOpaqueImageExtension(file: File): Boolean {
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext == "jpg" || ext == "jpeg" || ext == "bmp"
  }

  /**
   * Decodes a [Bitmap] from [file] (optionally downsampled so its longest edge is around
   * [maxDimensionPx] when `maxDimensionPx > 0`) and applies any EXIF rotation/flip matrix so that
   * portrait camera photos are always oriented upright for display, ML Kit Object Detection, OCR,
   * and coordinate mapping.
   */
  fun decodeOrientedBitmapFromFile(
    file: File,
    maxDimensionPx: Int = 0,
    preferRgb565: Boolean = false,
    precomputedOrientation: Int? = null,
  ): Bitmap? {
    if (!file.exists() || !file.isFile) return null
    val useRgb565 = preferRgb565 && isOpaqueImageExtension(file)
    return try {
      val decoded = if (maxDimensionPx <= 0) {
        BitmapFactory.decodeFile(file.absolutePath)
      } else {
        val boundsOptions = BitmapFactory.Options().apply {
          inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
        val width = boundsOptions.outWidth
        val height = boundsOptions.outHeight
        if (width <= 0 || height <= 0) {
          BitmapFactory.decodeFile(file.absolutePath)
        } else {
          var inSampleSize = 1
          val maxDim = maxOf(width, height)
          val upperThreshold = (maxDimensionPx * 1.4f).roundToInt().coerceAtLeast(maxDimensionPx)
          while ((maxDim / inSampleSize) > upperThreshold) {
            inSampleSize *= 2
          }
          val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inPreferredConfig = if (useRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
          }
          BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        }
      } ?: return null

      if (precomputedOrientation != null) {
        applyExifOrientationToBitmap(decoded, precomputedOrientation)
      } else {
        applyExifOrientationIfNeeded(file, decoded)
      }
    } catch (_: Throwable) {
      null
    }
  }

  data class ExifTransformSpec(
    val scaleX: Float,
    val scaleY: Float,
    val postRotateDegrees: Float,
  ) {
    val isIdentity: Boolean
      get() = scaleX == 1f && scaleY == 1f && postRotateDegrees == 0f
  }

  /**
   * Resolves the `(scaleX, scaleY)` pre-scale and clockwise `postRotateDegrees` for an EXIF
   * `TAG_ORIENTATION` value (`1..8`).
   */
  fun resolveExifTransformSpec(orientation: Int): ExifTransformSpec {
    return when (orientation) {
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> ExifTransformSpec(-1f, 1f, 0f)
      ExifInterface.ORIENTATION_ROTATE_180 -> ExifTransformSpec(1f, 1f, 180f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> ExifTransformSpec(1f, -1f, 0f)
      ExifInterface.ORIENTATION_TRANSPOSE -> ExifTransformSpec(-1f, 1f, 270f)
      ExifInterface.ORIENTATION_ROTATE_90 -> ExifTransformSpec(1f, 1f, 90f)
      ExifInterface.ORIENTATION_TRANSVERSE -> ExifTransformSpec(-1f, 1f, 90f)
      ExifInterface.ORIENTATION_ROTATE_270 -> ExifTransformSpec(1f, 1f, 270f)
      else -> ExifTransformSpec(1f, 1f, 0f)
    }
  }

  /**
   * Applies an EXIF `TAG_ORIENTATION` (`1..8`) pixel transformation directly to an ARGB [pixels]
   * buffer of size [width] × [height], returning `(outWidth, outHeight, outPixels)`.
   * Works identically in both Android runtime and pure JVM unit tests.
   */
  fun transformPixelsForExifOrientation(
    pixels: IntArray,
    width: Int,
    height: Int,
    orientation: Int,
  ): Triple<Int, Int, IntArray> {
    if (width <= 0 || height <= 0 || pixels.size < width * height) {
      return Triple(width.coerceAtLeast(0), height.coerceAtLeast(0), pixels)
    }
    val spec = resolveExifTransformSpec(orientation)
    if (spec.isIdentity) {
      return Triple(width, height, pixels.copyOf(width * height))
    }
    val rot = ((spec.postRotateDegrees.roundToInt() % 360) + 360) % 360
    val swapped = rot == 90 || rot == 270
    val outW = if (swapped) height else width
    val outH = if (swapped) width else height
    val out = IntArray(outW * outH)

    for (y in 0 until height) {
      val sy = if (spec.scaleY < 0f) (height - 1 - y) else y
      val srcRow = y * width
      for (x in 0 until width) {
        val sx = if (spec.scaleX < 0f) (width - 1 - x) else x
        val (dx, dy) = when (rot) {
          90 -> (height - 1 - sy) to sx
          180 -> (width - 1 - sx) to (height - 1 - sy)
          270 -> sy to (width - 1 - sx)
          else -> sx to sy
        }
        out[dy * outW + dx] = pixels[srcRow + x]
      }
    }
    return Triple(outW, outH, out)
  }

  fun applyExifOrientationToBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
    if (bitmap.width <= 0 || bitmap.height <= 0) return bitmap
    val spec = resolveExifTransformSpec(orientation)
    if (spec.isIdentity) return bitmap
    return try {
      val matrix = Matrix()
      if (spec.scaleX != 1f || spec.scaleY != 1f) {
        matrix.setScale(spec.scaleX, spec.scaleY)
      }
      if (spec.postRotateDegrees != 0f) {
        matrix.postRotate(spec.postRotateDegrees)
      }
      val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
      if (rotated != null && rotated !== bitmap) {
        try {
          bitmap.recycle()
        } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
        rotated
      } else {
        bitmap
      }
    } catch (_: Throwable) {
      bitmap
    }
  }

  fun applyExifOrientationIfNeeded(file: File, bitmap: Bitmap): Bitmap {
    if (bitmap.width <= 0 || bitmap.height <= 0) return bitmap
    val orientation = try {
      val exif = ExifInterface(file.absolutePath)
      exif.getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL,
      )
    } catch (_: Throwable) {
      ExifInterface.ORIENTATION_NORMAL
    }
    return applyExifOrientationToBitmap(bitmap, orientation)
  }

  fun applyExifOrientationIfNeeded(inputStream: InputStream, bitmap: Bitmap): Bitmap {
    if (bitmap.width <= 0 || bitmap.height <= 0) return bitmap
    val orientation = try {
      val exif = ExifInterface(inputStream)
      exif.getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL,
      )
    } catch (_: Throwable) {
      ExifInterface.ORIENTATION_NORMAL
    }
    return applyExifOrientationToBitmap(bitmap, orientation)
  }

  /**
   * Decodes a thumbnail [Bitmap] from [file] with downsampling to prevent OOM on large camera photos,
   * storing the decoded bitmap in both the in-memory byte-bounded LRU cache and the optional disk cache.
   */
  fun decodeThumbnailBitmap(
    file: File,
    reqSizePx: Int = 360,
    lastModifiedMs: Long = -1L,
  ): Bitmap? {
    if (!file.exists() || !file.isFile) return null
    val targetMaxPx = normalizeThumbnailSizePx(reqSizePx)
    val key = thumbnailCacheKey(file, targetMaxPx, lastModifiedMs)
    synchronized(thumbnailCacheLock) {
      thumbnailCache[key]?.let { return it }
    }

    val keyLock = inFlightDecodeLocks.computeIfAbsent(key) { Any() }
    return try {
      synchronized(keyLock) {
        synchronized(thumbnailCacheLock) {
          thumbnailCache[key]?.let { return it }
        }

        val isVideo = VideoEditorEngine.isVideoFile(file)
        val preferRgb565 = isVideo || isOpaqueImageExtension(file)

        // Fast path: check persistent disk thumbnail cache
        readThumbnailFromDiskCache(key, preferRgb565 = preferRgb565)?.let { diskBitmap ->
          putCachedThumbnailBitmap(key, diskBitmap)
          return diskBitmap
        }

        val decodedBitmap: Bitmap? = if (isVideo) {
          decodeVideoThumbnailBitmap(file, targetMaxPx)
        } else {
          decodeImageThumbnailBitmap(file, targetMaxPx)
        }

        if (decodedBitmap != null) {
          putCachedThumbnailBitmap(key, decodedBitmap)
          writeThumbnailToDiskCache(key, decodedBitmap)
        }
        decodedBitmap
      }
    } finally {
      inFlightDecodeLocks.remove(key, keyLock)
    }
  }

  private fun decodeImageThumbnailBitmap(file: File, targetMaxPx: Int): Bitmap? {
    return try {
      val ext = file.extension.lowercase(Locale.ROOT)
      var exifOrientation: Int? = null
      if (ext == "jpg" || ext == "jpeg") {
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
              val minAcceptablePx = (targetMaxPx * 0.6f).roundToInt().coerceAtLeast(160)
              if (maxOf(bounds.outWidth, bounds.outHeight) >= minAcceptablePx) {
                val opts = BitmapFactory.Options().apply {
                  inPreferredConfig = Bitmap.Config.RGB_565
                }
                val thumbBmp = BitmapFactory.decodeByteArray(thumbBytes, 0, thumbBytes.size, opts)
                if (thumbBmp != null) {
                  return applyExifOrientationToBitmap(thumbBmp, orientation)
                }
              }
            }
          }
        } catch (_: Throwable) {
          // Fall back to full-file downsampled decode below
        }
      }
      decodeOrientedBitmapFromFile(
        file = file,
        maxDimensionPx = targetMaxPx,
        preferRgb565 = true,
        precomputedOrientation = exifOrientation,
      )
    } catch (_: Throwable) {
      null
    }
  }

  private fun decodeVideoThumbnailBitmap(file: File, targetMaxPx: Int): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(file.absolutePath)
      val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        val metaW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val metaH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val metaRot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val (dispW, dispH) = resolveVideoDisplayDimensions(metaW, metaH, metaRot)
        val (dstW, dstH) = if (dispW > 0 && dispH > 0) {
          val maxEdge = maxOf(dispW, dispH)
          if (maxEdge > targetMaxPx) {
            val scale = targetMaxPx.toFloat() / maxEdge.toFloat()
            (dispW * scale).roundToInt().coerceAtLeast(32) to (dispH * scale).roundToInt().coerceAtLeast(32)
          } else {
            dispW to dispH
          }
        } else {
          targetMaxPx to targetMaxPx
        }
        retriever.getScaledFrameAtTime(
          0L,
          MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
          dstW,
          dstH,
        ) ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      } else {
        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      }

      if (rawFrame != null && maxOf(rawFrame.width, rawFrame.height) > targetMaxPx) {
        val scale = targetMaxPx.toFloat() / maxOf(rawFrame.width, rawFrame.height).toFloat()
        val sw = (rawFrame.width * scale).roundToInt().coerceAtLeast(32)
        val sh = (rawFrame.height * scale).roundToInt().coerceAtLeast(32)
        val scaled = Bitmap.createScaledBitmap(rawFrame, sw, sh, true)
        if (scaled != null && scaled !== rawFrame) {
          try {
            rawFrame.recycle()
          } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
          scaled
        } else {
          rawFrame
        }
      } else {
        rawFrame
      }
    } catch (_: Throwable) {
      null
    } finally {
      try {
        retriever.release()
      } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
    }
  }

  /**
   * Writes a valid 2-frame looping GIF89a animated image file to [outputFile] for deterministic
   * unit and instrumented testing.
   */
  fun writeSampleAnimatedGif(
    outputFile: File,
    lastModifiedMs: Long? = null,
  ): File {
    outputFile.parentFile?.mkdirs()
    // Valid 1x1 2-frame looping GIF89a (frame 1 = red, frame 2 = blue, 200ms delay per frame)
    val gifBytes = byteArrayOf(
      0x47, 0x49, 0x46, 0x38, 0x39, 0x61, // GIF89a
      0x01, 0x00, 0x01, 0x00,             // Logical screen 1x1
      0x80.toByte(), 0x00, 0x00,          // Global color table (2 colors)
      0xFF.toByte(), 0x00, 0x00,          // Color 0: Red
      0x00, 0x00, 0xFF.toByte(),          // Color 1: Blue
      // Netscape looping application extension
      0x21, 0xFF.toByte(), 0x0B,
      0x4E, 0x45, 0x54, 0x53, 0x43, 0x41, 0x50, 0x45, 0x32, 0x2E, 0x30,
      0x03, 0x01, 0x00, 0x00, 0x00,
      // Frame 1 GCE (200ms) + Image Descriptor + LZW data
      0x21, 0xF9.toByte(), 0x04, 0x00, 0x14, 0x00, 0x00, 0x00,
      0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
      0x02, 0x02, 0x44, 0x01, 0x00,
      // Frame 2 GCE (200ms) + Image Descriptor + LZW data
      0x21, 0xF9.toByte(), 0x04, 0x00, 0x14, 0x00, 0x00, 0x00,
      0x2C, 0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00,
      0x02, 0x02, 0x4C, 0x01, 0x00,
      0x3B, // Trailer
    )
    FileOutputStream(outputFile).use { fos ->
      fos.write(gifBytes)
      fos.flush()
    }
    if (lastModifiedMs != null) {
      outputFile.setLastModified(lastModifiedMs)
    }
    return outputFile
  }

  /**
   * Writes a valid, spec-compliant RGB PNG image file to [outputFile] using pure standard library
   * streams (so it works identically in both JVM unit tests and Android runtime/instrumented tests).
   */
  fun writeSolidColorPng(
    outputFile: File,
    red: Int = 0x8E,
    green: Int = 0x66,
    blue: Int = 0xA6,
    width: Int = 32,
    height: Int = 32,
    lastModifiedMs: Long? = null,
  ): File {
    outputFile.parentFile?.mkdirs()
    val w = width.coerceIn(1, 512)
    val h = height.coerceIn(1, 512)

    val out = ByteArrayOutputStream()
    // PNG signature
    out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))

    fun writeChunk(type: String, data: ByteArray) {
      val typeBytes = type.toByteArray(Charsets.US_ASCII)
      out.write(ByteBuffer.allocate(4).putInt(data.size).array())
      out.write(typeBytes)
      out.write(data)
      val crc = CRC32()
      crc.update(typeBytes)
      crc.update(data)
      out.write(ByteBuffer.allocate(4).putInt(crc.value.toInt()).array())
    }

    // IHDR chunk (13 bytes)
    val ihdr = ByteBuffer.allocate(13).apply {
      putInt(w)
      putInt(h)
      put(8.toByte()) // bit depth = 8
      put(2.toByte()) // color type = 2 (truecolor RGB)
      put(0.toByte()) // compression = 0
      put(0.toByte()) // filter = 0
      put(0.toByte()) // interlace = 0
    }.array()
    writeChunk("IHDR", ihdr)

    // Raw scanlines: 1 filter byte (0) + w * 3 RGB bytes per row
    val rowBytes = 1 + w * 3
    val rawPixels = ByteArray(rowBytes * h)
    val rByte = (red and 0xFF).toByte()
    val gByte = (green and 0xFF).toByte()
    val bByte = (blue and 0xFF).toByte()
    for (y in 0 until h) {
      val rowStart = y * rowBytes
      rawPixels[rowStart] = 0 // Filter type None
      for (x in 0 until w) {
        val pxOffset = rowStart + 1 + x * 3
        rawPixels[pxOffset] = rByte
        rawPixels[pxOffset + 1] = gByte
        rawPixels[pxOffset + 2] = bByte
      }
    }

    val deflater = Deflater()
    deflater.setInput(rawPixels)
    deflater.finish()
    val compressed = ByteArrayOutputStream()
    val buf = ByteArray(1024)
    while (!deflater.finished()) {
      val count = deflater.deflate(buf)
      if (count > 0) compressed.write(buf, 0, count)
    }
    deflater.end()
    writeChunk("IDAT", compressed.toByteArray())

    // IEND chunk
    writeChunk("IEND", ByteArray(0))

    FileOutputStream(outputFile).use { fos ->
      fos.write(out.toByteArray())
      fos.flush()
    }
    if (lastModifiedMs != null) {
      outputFile.setLastModified(lastModifiedMs)
    }
    return outputFile
  }

  // =========================================================================
  // Smart Gallery Indexer: Background OCR, QR/Barcode & Automatic Tagging
  // =========================================================================

  const val GALLERY_INDEX_CACHE_FILE_NAME = "gallery_smart_index_v2.json"
  const val DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD = 0.80f
  private const val PNG_TEXT_KEYWORD_OCR = "OCR_TEXT"
  private const val PNG_TEXT_KEYWORD_LABELS = "IMAGE_LABELS"

  private val photoIndexCacheLock = Any()
  private val photoIndexCache = LinkedHashMap<String, GalleryPhotoIndexEntry>()
  private var loadedIndexCachePath: String? = null

  /**
   * Returns the default persistent JSON cache file for Gallery OCR, barcode, and auto-tag indexing.
   */
  fun getDefaultIndexCacheFile(context: Context): File {
    return File(context.filesDir, GALLERY_INDEX_CACHE_FILE_NAME)
  }

  /**
   * Returns a cached [GalleryPhotoIndexEntry] for [file] if one exists in memory and its
   * `lastModified` + `sizeBytes` signature still matches [file].
   */
  fun getCachedPhotoIndex(file: File): GalleryPhotoIndexEntry? {
    val path = file.absolutePath
    synchronized(photoIndexCacheLock) {
      val cached = photoIndexCache[path] ?: return null
      return if (cached.matchesSignature(file)) cached else null
    }
  }

  /**
   * Returns a snapshot of all currently cached [GalleryPhotoIndexEntry] items keyed by file path.
   */
  fun getAllCachedPhotoIndices(): Map<String, GalleryPhotoIndexEntry> {
    synchronized(photoIndexCacheLock) {
      return LinkedHashMap(photoIndexCache)
    }
  }

  /**
   * Clears the in-memory photo recognition index cache.
   */
  fun clearPhotoIndexCache() {
    synchronized(photoIndexCacheLock) {
      photoIndexCache.clear()
      loadedIndexCachePath = null
    }
  }

  /**
   * Stores or updates [entry] in the in-memory photo recognition index cache.
   */
  fun putCachedPhotoIndex(entry: GalleryPhotoIndexEntry) {
    synchronized(photoIndexCacheLock) {
      photoIndexCache[entry.path] = entry
    }
  }

  private const val GALLERY_INDEX_CACHE_SCHEMA_VERSION = 4

  /**
   * Ensures [cacheFile] has been loaded into the in-memory [photoIndexCache] at least once,
   * returning a thread-safe snapshot of all cached entries.
   */
  fun ensureIndexCacheLoaded(cacheFile: File?): Map<String, GalleryPhotoIndexEntry> {
    synchronized(photoIndexCacheLock) {
      if (cacheFile != null && loadedIndexCachePath != cacheFile.absolutePath) {
        loadIndexCacheLocked(cacheFile)
      }
      return LinkedHashMap(photoIndexCache)
    }
  }

  private fun loadIndexCacheLocked(cacheFile: File?) {
    if (cacheFile == null) return
    loadedIndexCachePath = cacheFile.absolutePath
    if (!cacheFile.exists() || !cacheFile.isFile) return
    try {
      val raw = cacheFile.readText(Charsets.UTF_8)
      if (raw.isNotBlank()) {
        val root = JSONObject(raw)
        val version = root.optInt("version", 1)
        if (version != GALLERY_INDEX_CACHE_SCHEMA_VERSION) {
          return
        }
        val entriesArray = root.optJSONArray("entries")
        if (entriesArray != null) {
          for (i in 0 until entriesArray.length()) {
            val obj = entriesArray.optJSONObject(i) ?: continue
            val parsed = GalleryPhotoIndexEntry.fromJson(obj) ?: continue
            val file = File(parsed.path)
            if (file.exists() && file.isFile && parsed.matchesSignature(file)) {
              photoIndexCache[parsed.path] = parsed
            }
          }
        }
      }
    } catch (_: Throwable) {
      // Ignore corrupt cache file and rebuild on next pass
    }
  }

  /**
   * Loads persisted [GalleryPhotoIndexEntry] records from [cacheFile] on disk and merges them into
   * the in-memory cache, pruning entries whose files no longer exist, have modified signatures, or
   * were written by an older recognition pipeline schema version.
   */
  fun loadIndexCacheFromDisk(cacheFile: File?): Map<String, GalleryPhotoIndexEntry> {
    synchronized(photoIndexCacheLock) {
      loadIndexCacheLocked(cacheFile)
      return LinkedHashMap(photoIndexCache)
    }
  }

  /**
   * Thread-safely merges [entries] into the in-memory [photoIndexCache] and atomically persists
   * the merged index cache to [cacheFile] via a temporary `.tmp` file rename.
   */
  fun saveIndexCacheToDisk(
    cacheFile: File?,
    entries: Map<String, GalleryPhotoIndexEntry> = getAllCachedPhotoIndices(),
  ) {
    synchronized(photoIndexCacheLock) {
      for ((path, entry) in entries) {
        if (path.isNotBlank()) {
          photoIndexCache[path] = entry
        }
      }
      if (cacheFile == null) return
      var tmpFile: File? = null
      try {
        val parent = cacheFile.parentFile ?: File(".")
        parent.mkdirs()
        val arr = JSONArray()
        for (entry in photoIndexCache.values) {
          arr.put(entry.toJson())
        }
        val root = JSONObject().apply {
          put("version", GALLERY_INDEX_CACHE_SCHEMA_VERSION)
          put("entries", arr)
        }
        val jsonBytes = root.toString().toByteArray(Charsets.UTF_8)
        tmpFile = File(parent, "${cacheFile.name}.${Thread.currentThread().id}.${System.nanoTime()}.tmp")
        FileOutputStream(tmpFile).use { fos ->
          fos.write(jsonBytes)
          fos.flush()
          try {
            fos.fd.sync()
          } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
        }
        try {
          Files.move(
            tmpFile.toPath(),
            cacheFile.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE,
          )
        } catch (_: Throwable) {
          try {
            Files.move(
              tmpFile.toPath(),
              cacheFile.toPath(),
              StandardCopyOption.REPLACE_EXISTING,
            )
          } catch (_: Throwable) {
            if (!tmpFile.renameTo(cacheFile)) {
              tmpFile.copyTo(cacheFile, overwrite = true)
              tmpFile.delete()
            }
          }
        }
        loadedIndexCachePath = cacheFile.absolutePath
      } catch (_: Throwable) {
        // Best-effort persistence
        try {
          tmpFile?.delete()
        } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
      }
    }
  }

  /**
   * Writes a spec-compliant RGB PNG image file with embedded OCR text and/or visual labels in PNG
   * `tEXt` chunks (and renders the text onto the image when Android Canvas is available).
   * Useful for deterministic unit and instrumented testing as well as synthetic test documents.
   */
  fun writeTextDocumentPng(
    outputFile: File,
    ocrText: String,
    imageLabels: List<String> = emptyList(),
    red: Int = 0xFA,
    green: Int = 0xFA,
    blue: Int = 0xFC,
    width: Int = 64,
    height: Int = 64,
    lastModifiedMs: Long? = null,
  ): File {
    outputFile.parentFile?.mkdirs()
    val w = width.coerceIn(16, 512)
    val h = height.coerceIn(16, 512)

    val out = ByteArrayOutputStream()
    out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))

    fun writeChunk(type: String, data: ByteArray) {
      val typeBytes = type.toByteArray(Charsets.US_ASCII)
      out.write(ByteBuffer.allocate(4).putInt(data.size).array())
      out.write(typeBytes)
      out.write(data)
      val crc = CRC32()
      crc.update(typeBytes)
      crc.update(data)
      out.write(ByteBuffer.allocate(4).putInt(crc.value.toInt()).array())
    }

    val ihdr = ByteBuffer.allocate(13).apply {
      putInt(w)
      putInt(h)
      put(8.toByte())
      put(2.toByte())
      put(0.toByte())
      put(0.toByte())
      put(0.toByte())
    }.array()
    writeChunk("IHDR", ihdr)

    if (ocrText.isNotBlank()) {
      val keyBytes = PNG_TEXT_KEYWORD_OCR.toByteArray(Charsets.ISO_8859_1)
      val valBytes = ocrText.toByteArray(Charsets.UTF_8)
      val textChunk = ByteArray(keyBytes.size + 1 + valBytes.size)
      System.arraycopy(keyBytes, 0, textChunk, 0, keyBytes.size)
      textChunk[keyBytes.size] = 0
      System.arraycopy(valBytes, 0, textChunk, keyBytes.size + 1, valBytes.size)
      writeChunk("tEXt", textChunk)
    }

    if (imageLabels.isNotEmpty()) {
      val keyBytes = PNG_TEXT_KEYWORD_LABELS.toByteArray(Charsets.ISO_8859_1)
      val valBytes = imageLabels.joinToString("|").toByteArray(Charsets.UTF_8)
      val labelChunk = ByteArray(keyBytes.size + 1 + valBytes.size)
      System.arraycopy(keyBytes, 0, labelChunk, 0, keyBytes.size)
      labelChunk[keyBytes.size] = 0
      System.arraycopy(valBytes, 0, labelChunk, keyBytes.size + 1, valBytes.size)
      writeChunk("tEXt", labelChunk)
    }

    val rowBytes = 1 + w * 3
    val rawPixels = ByteArray(rowBytes * h)
    val rByte = (red and 0xFF).toByte()
    val gByte = (green and 0xFF).toByte()
    val bByte = (blue and 0xFF).toByte()
    for (y in 0 until h) {
      val rowStart = y * rowBytes
      rawPixels[rowStart] = 0
      for (x in 0 until w) {
        val pxOffset = rowStart + 1 + x * 3
        // Draw dark horizontal text-like bands on every 6th row when ocrText is non-blank
        val isTextBand = ocrText.isNotBlank() && (y in 10..(h - 10)) && (y % 6 == 0) && (x in 6..(w - 6))
        if (isTextBand) {
          rawPixels[pxOffset] = 0x20.toByte()
          rawPixels[pxOffset + 1] = 0x20.toByte()
          rawPixels[pxOffset + 2] = 0x24.toByte()
        } else {
          rawPixels[pxOffset] = rByte
          rawPixels[pxOffset + 1] = gByte
          rawPixels[pxOffset + 2] = bByte
        }
      }
    }

    val deflater = Deflater()
    deflater.setInput(rawPixels)
    deflater.finish()
    val compressed = ByteArrayOutputStream()
    val buf = ByteArray(1024)
    while (!deflater.finished()) {
      val count = deflater.deflate(buf)
      if (count > 0) compressed.write(buf, 0, count)
    }
    deflater.end()
    writeChunk("IDAT", compressed.toByteArray())
    writeChunk("IEND", ByteArray(0))

    FileOutputStream(outputFile).use { fos ->
      fos.write(out.toByteArray())
      fos.flush()
    }
    if (lastModifiedMs != null) {
      outputFile.setLastModified(lastModifiedMs)
    }
    return outputFile
  }

  /**
   * Reads embedded `tEXt` metadata chunks (`OCR_TEXT` and `IMAGE_LABELS`) from a PNG file if present.
   */
  fun readEmbeddedPngMetadata(file: File): Pair<String, List<String>> {
    if (!file.exists() || !file.isFile || file.length() < 24L) {
      return "" to emptyList()
    }
    return try {
      val bytes = file.readBytes()
      val pngSig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
      for (i in pngSig.indices) {
        if (bytes[i] != pngSig[i]) return "" to emptyList()
      }
      var offset = 8
      var ocrText = ""
      val labels = mutableListOf<String>()
      while (offset + 8 <= bytes.size) {
        val length = ByteBuffer.wrap(bytes, offset, 4).int
        val type = String(bytes, offset + 4, 4, Charsets.US_ASCII)
        val dataStart = offset + 8
        if (length < 0 || dataStart + length > bytes.size) break
        if (type == "tEXt" && length > 1) {
          var nullIdx = -1
          for (i in 0 until length) {
            if (bytes[dataStart + i].toInt() == 0) {
              nullIdx = i
              break
            }
          }
          if (nullIdx > 0) {
            val key = String(bytes, dataStart, nullIdx, Charsets.ISO_8859_1)
            val value = String(bytes, dataStart + nullIdx + 1, length - nullIdx - 1, Charsets.UTF_8)
            if (key == PNG_TEXT_KEYWORD_OCR && value.isNotBlank()) {
              ocrText = value.trim()
            } else if (key == PNG_TEXT_KEYWORD_LABELS && value.isNotBlank()) {
              value.split("|").map { it.trim() }.filter { it.isNotEmpty() }.forEach { labels.add(it) }
            }
          }
        } else if (type == "IEND") {
          break
        }
        offset = dataStart + length + 4
      }
      ocrText to labels.distinct()
    } catch (_: Throwable) {
      "" to emptyList()
    }
  }

  /**
   * Runs Google ML Kit on-device Object Detection + Image Labeling on [bitmap] and returns the top
   * confident, non-generic visual object/scene labels (e.g. `"Laptop"`, `"Coffee"`, `"Cat"`,
   * `"Plant"`, `"Building"`, `"Car"`).
   */
  suspend fun recognizeImageLabelsWithMlKit(
    bitmap: Bitmap,
    rotationDegrees: Int = 0,
    confidenceThreshold: Float = DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD,
    maxLabels: Int = 5,
  ): List<String> {
    if (bitmap.width <= 16 || bitmap.height <= 16) return emptyList()
    val effectiveThreshold = confidenceThreshold.coerceIn(MIN_VISION_CONFIDENCE_THRESHOLD, 0.98f)
    val visionResult = CameraEngine.recognizeVisionTagsFromBitmapWithMlKit(
      bitmap = bitmap,
      rotationDegrees = rotationDegrees,
      confidenceThreshold = effectiveThreshold,
      baseDetectorMinConfidence = effectiveThreshold,
      maxLabels = maxLabels,
      sourceDescription = "Gallery Image",
      streamMode = false,
    )
    if (visionResult != null && visionResult.tags.isNotEmpty()) {
      return visionResult.tags
        .filter { it.confidenceClamped >= effectiveThreshold }
        .map { it.label }
        .distinct()
        .take(maxLabels)
    }
    return emptyList()
  }

  /**
   * Returns `true` when [file] is clearly a screenshot, scan, receipt, or text-heavy document
   * where running COCO/ImageNet visual object classification tends to hallucinate noisy labels
   * (e.g. `"Web site"`, `"Monitor"`, `"Envelope"`, `"Scoreboard"`).
   */
  fun shouldSkipVisualTaggingForPhoto(
    file: File,
    ocrText: String,
  ): Boolean {
    val lowerName = file.name.lowercase(Locale.ROOT)
    val lowerParent = file.parentFile?.name?.lowercase(Locale.ROOT).orEmpty()
    if (lowerName.contains("screenshot") || lowerParent.contains("screenshot")) {
      return true
    }
    if (lowerName.startsWith("scan_") || lowerName.startsWith("ocr_") || lowerParent.contains("scan")) {
      return true
    }
    val trimmedOcr = ocrText.trim()
    if (trimmedOcr.isEmpty()) return false
    val lines = trimmedOcr.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val wordCount = trimmedOcr.split(Regex("\\s+")).count { token ->
      token.any { it.isLetterOrDigit() }
    }
    if (wordCount >= 24 || (lines.size >= 4 && wordCount >= 12)) {
      return true
    }
    val hasStrongReceiptKeywords = Regex(
      """\b(receipt|subtotal|invoice|amount\s+due|total\s+paid|grand\s+total|sales\s+tax)\b""",
      RegexOption.IGNORE_CASE,
    ).containsMatchIn(trimmedOcr)
    return hasStrongReceiptKeywords && lines.size >= 2
  }

  /**
   * Derives automatic smart tags for a gallery media [file] by combining:
   * 1. ML Kit visual scene/object labels ([imageLabels])
   * 2. Decoded QR code and 1D/2D barcode classifications ([scannedCodes])
   * 3. Recognized OCR text content ([ocrText] — e.g. Receipts, Documents, Notes/Checklists, Links)
   * 4. File & folder metadata heuristics (Screenshots, Camera, Scanned, Videos, GIFs)
   */
  fun deriveAutoTagsForPhoto(
    file: File,
    ocrText: String,
    scannedCodes: List<CameraScannedCode>,
    imageLabels: List<String> = emptyList(),
  ): List<String> {
    val tags = LinkedHashSet<String>()
    val lowerName = file.name.lowercase(Locale.ROOT)
    val lowerParent = file.parentFile?.name?.lowercase(Locale.ROOT).orEmpty()

    // 1. File / folder metadata tags
    if (isVideoFile(file)) {
      tags.add("Video")
    }
    if (file.extension.equals("gif", ignoreCase = true)) {
      tags.add("GIF")
    }
    if (lowerName.contains("screenshot") || lowerParent.contains("screenshot")) {
      tags.add("Screenshot")
    }
    if (lowerName.startsWith("scan_") || lowerName.startsWith("ocr_") || lowerParent.contains("scan")) {
      tags.add("Scanned")
    }
    if (lowerParent == "camera" || lowerParent == "dcim" || lowerName.startsWith("img_") || lowerName.startsWith("pxl_")) {
      tags.add("Camera")
    }

    // 2. QR & Barcode tags
    for (code in scannedCodes) {
      if (code.format.is2D) {
        tags.add("QR Code")
      } else {
        tags.add("Barcode")
      }
      when (code.payloadType) {
        CameraScanPayloadType.URL -> tags.add("Link")
        CameraScanPayloadType.WIFI -> tags.add("Wi-Fi")
        CameraScanPayloadType.CONTACT,
        CameraScanPayloadType.EMAIL,
        CameraScanPayloadType.PHONE,
        CameraScanPayloadType.SMS -> tags.add("Contact")
        CameraScanPayloadType.PRODUCT,
        CameraScanPayloadType.ISBN -> tags.add("Product")
        CameraScanPayloadType.CALENDAR -> tags.add("Calendar")
        CameraScanPayloadType.GEO -> tags.add("Location")
        else -> {}
      }
    }

    // 3. OCR Text & Document classification tags
    val trimmedOcr = ocrText.trim()
    val alphaNumCount = trimmedOcr.count { it.isLetterOrDigit() }
    if (alphaNumCount >= 4) {
      tags.add("Text")
      val lowerOcr = trimmedOcr.lowercase(Locale.ROOT)
      val lines = trimmedOcr.lines().map { it.trim() }.filter { it.isNotEmpty() }
      val wordCount = trimmedOcr.split(Regex("\\s+")).count { token ->
        token.any { it.isLetterOrDigit() }
      }

      val hasCurrencyAmount = Regex("""(\$|€|£)\s*\d+(\.\d{2})?""").containsMatchIn(trimmedOcr)
      val hasStrongReceiptKeywords = Regex(
        """\b(receipt|subtotal|invoice|amount\s+due|total\s+paid|grand\s+total|sales\s+tax)\b""",
        RegexOption.IGNORE_CASE,
      ).containsMatchIn(trimmedOcr)
      val hasTotalOrTaxWord = Regex("""\b(total|tax)\b""", RegexOption.IGNORE_CASE)
        .containsMatchIn(trimmedOcr)

      if (hasStrongReceiptKeywords || (hasCurrencyAmount && (hasTotalOrTaxWord || lines.size >= 3))) {
        tags.add("Receipt")
        tags.add("Document")
      } else if ((lines.size >= 4 && wordCount >= 12) || wordCount >= 24) {
        tags.add("Document")
      }

      val hasBulletOrNumberedLines = lines.count { line ->
        line.startsWith("- ") ||
          line.startsWith("* ") ||
          line.startsWith("• ") ||
          line.startsWith("[ ]") ||
          line.startsWith("[x]", ignoreCase = true) ||
          Regex("""^\d+\.\s+.*""").matches(line)
      } >= 2
      val hasNotesHeader = Regex(
        """\b(meeting\s+notes|checklist|to-do|todo)\b|^\s*notes\s*:""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
      ).containsMatchIn(trimmedOcr)
      if (hasBulletOrNumberedLines || hasNotesHeader) {
        tags.add("Notes")
      }

      if (lowerOcr.contains("http://") || lowerOcr.contains("https://") || lowerOcr.contains("www.")) {
        tags.add("Link")
      }
    }

    // 4. ML Kit Image Labeling visual scene & object tags
    for (rawLabel in imageLabels) {
      val clean = rawLabel.trim()
      if (clean.isNotEmpty()) {
        val formatted = clean.replaceFirstChar { ch ->
          if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
        }
        tags.add(formatted)
      }
    }

    return tags.toList()
  }

  /**
   * Indexes a single gallery media [file] on a background thread, extracting:
   * - QR codes & 1D/2D barcodes via ZXing
   * - Recognized text via Google ML Kit Text Recognition v2 (with embedded PNG metadata fallback)
   * - Visual scene & object labels via Google ML Kit Image Labeling
   * - Heuristic smart tags
   *
   * Results are cached in memory keyed by path + `lastModified` + `sizeBytes`.
   */
  suspend fun indexSinglePhoto(
    file: File,
    forceReindex: Boolean = false,
  ): GalleryPhotoIndexEntry = withContext(Dispatchers.Default) {
    if (!file.exists() || !file.isFile) {
      return@withContext GalleryPhotoIndexEntry(
        path = file.absolutePath,
        lastModifiedMs = 0L,
        sizeBytes = 0L,
      )
    }

    if (!forceReindex) {
      getCachedPhotoIndex(file)?.let { return@withContext it }
    }

    val lastMod = file.lastModified()
    val sizeBytes = file.length()

    if (isVideoFile(file)) {
      val videoTags = deriveAutoTagsForPhoto(
        file = file,
        ocrText = "",
        scannedCodes = emptyList(),
        imageLabels = emptyList(),
      )
      val entry = GalleryPhotoIndexEntry(
        path = file.absolutePath,
        lastModifiedMs = lastMod,
        sizeBytes = sizeBytes,
        ocrText = "",
        barcodePayloads = emptyList(),
        barcodeSummaries = emptyList(),
        autoTags = videoTags,
      )
      putCachedPhotoIndex(entry)
      return@withContext entry
    }

    ensureActive()

    // 1. Check embedded PNG metadata (fast & deterministic for synthetic/test images)
    val (embeddedOcr, embeddedLabels) = readEmbeddedPngMetadata(file)

    // 2. Decode EXIF-oriented bitmap downsampled to 1024px max edge for ML Kit Object Detection, OCR & ZXing
    val bitmap: Bitmap? = decodeOrientedBitmapFromFile(file, maxDimensionPx = 1024)

    ensureActive()

    // 3. Decode QR codes & barcodes (handles both Android Bitmap and pure-JVM PNG fallback)
    val scannedCodes = if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
      CameraEngine.decodeCodesFromBitmap(bitmap)
    } else {
      CameraEngine.decodeCodesFromImageFile(file)
    }

    ensureActive()

    // 4. Run adaptive multi-pass ML Kit Text Recognition v2 (OCR) at up to 1920px so small,
    // blurry, tilted, or rotated text retains crisp detail (reusing the 1024px bitmap when the
    // image was not downscaled).
    val mlKitOcrDoc = if (bitmap != null && bitmap.width > 16 && bitmap.height > 16) {
      val mayBeDownscaled = maxOf(bitmap.width, bitmap.height) >= 1020
      val hiResOcrBitmap = if (mayBeDownscaled) {
        decodeOrientedBitmapFromFile(file, maxDimensionPx = 1920)
      } else {
        null
      }
      val ocrTarget = hiResOcrBitmap ?: bitmap
      try {
        CameraEngine.recognizeTextFromBitmapWithMlKit(
          bitmap = ocrTarget,
          mode = OcrRecognitionMode.ADAPTIVE_FULL,
        )
      } finally {
        if (hiResOcrBitmap != null && hiResOcrBitmap !== bitmap) {
          hiResOcrBitmap.recycle()
        }
      }
    } else {
      null
    }
    val mlKitRawText = mlKitOcrDoc?.rawText.orEmpty()
    val finalOcrText = when {
      mlKitRawText.isNotBlank() && embeddedOcr.isNotBlank() -> {
        if (mlKitRawText.contains(embeddedOcr, ignoreCase = true)) {
          mlKitRawText
        } else {
          "$mlKitRawText\n$embeddedOcr"
        }
      }
      mlKitRawText.isNotBlank() -> mlKitRawText
      else -> embeddedOcr
    }

    ensureActive()

    // 5. Run MediaPipe EfficientDet-Lite2 + EfficientNet-Lite2 (single-image mode) for specific object tags & real bounding boxes.
    // Skip visual object classification on screenshots and text-heavy documents/receipts, where
    // COCO/ImageNet models frequently hallucinate noisy tags like "Web site", "Monitor", or "Menu".
    val shouldRunVisualObjectTagging = !shouldSkipVisualTaggingForPhoto(file = file, ocrText = finalOcrText)
    val mlKitVisionResult = if (shouldRunVisualObjectTagging && bitmap != null && bitmap.width > 16 && bitmap.height > 16) {
      CameraEngine.recognizeVisionTagsFromBitmapWithMlKit(
        bitmap = bitmap,
        confidenceThreshold = DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD,
        baseDetectorMinConfidence = DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD,
        maxLabels = 5,
        sourceDescription = file.name,
        streamMode = false,
      )
    } else {
      null
    }
    val mlKitVisionTags = mlKitVisionResult?.tags
      ?.filter { it.confidenceClamped >= DEFAULT_ML_KIT_LABEL_CONFIDENCE_THRESHOLD }
      .orEmpty()
    val mlKitLabels = mlKitVisionTags.map { it.label }
    val combinedVisualLabels = (embeddedLabels + mlKitLabels).distinct()

    val barcodePayloads = scannedCodes.map { it.rawValue.trim() }.filter { it.isNotEmpty() }.distinct()
    val barcodeSummaries = scannedCodes.map { "${it.format.displayName}: ${it.title}" }.distinct()
    val autoTags = deriveAutoTagsForPhoto(
      file = file,
      ocrText = finalOcrText,
      scannedCodes = scannedCodes,
      imageLabels = combinedVisualLabels,
    )

    val (tagBoundingBoxes, tagConfidences) = deriveTagBoundingBoxesForPhoto(
      file = file,
      bitmap = bitmap,
      autoTags = autoTags,
      ocrDoc = mlKitOcrDoc,
      ocrText = finalOcrText,
      scannedCodes = scannedCodes,
      mlKitVisionTags = mlKitVisionTags,
      visualLabels = combinedVisualLabels,
    )

    val entry = GalleryPhotoIndexEntry(
      path = file.absolutePath,
      lastModifiedMs = lastMod,
      sizeBytes = sizeBytes,
      ocrText = finalOcrText,
      barcodePayloads = barcodePayloads,
      barcodeSummaries = barcodeSummaries,
      autoTags = autoTags,
      tagBoundingBoxes = tagBoundingBoxes,
      tagConfidences = tagConfidences,
    )
    putCachedPhotoIndex(entry)
    entry
  }

  private fun coerceGalleryBoundingBox(box: CameraVisionBoundingBox): CameraVisionBoundingBox {
    val l = box.left.coerceIn(0.02f, 0.90f)
    val t = box.top.coerceIn(0.02f, 0.90f)
    val r = box.right.coerceIn(l + 0.08f, 0.98f)
    val b = box.bottom.coerceIn(t + 0.08f, 0.98f)
    return CameraVisionBoundingBox(left = l, top = t, right = r, bottom = b)
  }

  private fun computeBarcodeBoundingBox(code: CameraScannedCode): CameraVisionBoundingBox? {
    val pts = code.cornerPoints
    if (pts.isEmpty()) return null
    val minX = pts.minOf { it.first }
    val maxX = pts.maxOf { it.first }
    val minY = pts.minOf { it.second }
    val maxY = pts.maxOf { it.second }
    val padX = 0.04f
    val padY = if (maxY - minY < 0.08f) 0.08f else 0.04f
    return coerceGalleryBoundingBox(
      CameraVisionBoundingBox(
        left = minX - padX,
        top = minY - padY,
        right = maxX + padX,
        bottom = maxY + padY,
      )
    )
  }

  private fun computeOcrBlocksBoundingBox(
    blocks: List<CameraScannedTextBlock>,
    predicate: ((CameraScannedTextBlock) -> Boolean)? = null,
  ): CameraVisionBoundingBox? {
    val matching = if (predicate != null) blocks.filter(predicate) else blocks
    val pts = matching.flatMap { it.boundingBoxNormalized }
    if (pts.isEmpty()) return null
    val minX = pts.minOf { it.first }
    val maxX = pts.maxOf { it.first }
    val minY = pts.minOf { it.second }
    val maxY = pts.maxOf { it.second }
    return coerceGalleryBoundingBox(
      CameraVisionBoundingBox(
        left = minX - 0.02f,
        top = minY - 0.02f,
        right = maxX + 0.02f,
        bottom = maxY + 0.02f,
      )
    )
  }

  private fun extractSalientRegionsForFileOrBitmap(
    file: File?,
    bitmap: Bitmap?,
    maxRegions: Int = 5,
  ): List<CameraVisionBoundingBox> {
    if (bitmap != null && bitmap.width > 8 && bitmap.height > 8) {
      return CameraEngine.extractSalientRegionsFromBitmap(bitmap, maxRegions = maxRegions)
    }
    if (file != null && file.exists() && file.isFile) {
      val pngData = CameraEngine.readPngToArgbPixels(file)
      if (pngData != null && pngData.first > 8 && pngData.second > 8) {
        return CameraEngine.extractSalientRegionsFromArgbPixels(
          pixels = pngData.third,
          width = pngData.first,
          height = pngData.second,
          maxRegions = maxRegions,
        )
      }
    }
    return listOf(CameraEngine.defaultVisionBoundingBoxForRank(0))
  }

  private fun deriveTagBoundingBoxesForPhoto(
    file: File,
    bitmap: Bitmap?,
    autoTags: List<String>,
    ocrDoc: CameraScannedDocument?,
    ocrText: String,
    scannedCodes: List<CameraScannedCode>,
    mlKitVisionTags: List<CameraVisionTag>,
    visualLabels: List<String>,
  ): Pair<Map<String, CameraVisionBoundingBox>, Map<String, Float>> {
    if (autoTags.isEmpty()) return emptyMap<String, CameraVisionBoundingBox>() to emptyMap()

    val boxes = LinkedHashMap<String, CameraVisionBoundingBox>()
    val confidences = LinkedHashMap<String, Float>()
    val salientRegions = extractSalientRegionsForFileOrBitmap(file, bitmap, maxRegions = 5)
    val primarySalient = coerceGalleryBoundingBox(
      salientRegions.firstOrNull() ?: CameraEngine.defaultVisionBoundingBoxForRank(0)
    )

    val ocrUnionBox = ocrDoc?.let { computeOcrBlocksBoundingBox(it.blocks) }
      ?: if (ocrText.isNotBlank()) {
        CameraVisionBoundingBox(left = 0.08f, top = 0.14f, right = 0.92f, bottom = 0.86f)
      } else {
        null
      }
    val ocrUrlBox = ocrDoc?.let { doc ->
      computeOcrBlocksBoundingBox(doc.blocks) { block ->
        val lower = block.text.lowercase(Locale.ROOT)
        lower.contains("http://") || lower.contains("https://") || lower.contains("www.")
      }
    }

    val first2dCodeBox = scannedCodes.firstOrNull { it.format.is2D }?.let { computeBarcodeBoundingBox(it) }
    val first1dCodeBox = scannedCodes.firstOrNull { !it.format.is2D }?.let { computeBarcodeBoundingBox(it) }
    val anyCodeBox = first2dCodeBox ?: first1dCodeBox

    val mlKitByLower = mlKitVisionTags.associateBy { it.label.lowercase(Locale.US) }
    val visualSetLower = visualLabels.map { it.trim().lowercase(Locale.US) }.toSet()
    var visualRank = 0

    autoTags.forEachIndexed { tagIdx, tag ->
      val lowerTag = tag.lowercase(Locale.US)
      val mlMatch = mlKitByLower[lowerTag]
      if (mlMatch != null) {
        val rawBox = mlMatch.boundingBox
          ?: salientRegions.getOrElse(visualRank) { CameraEngine.defaultVisionBoundingBoxForRank(visualRank) }
        boxes[tag] = coerceGalleryBoundingBox(rawBox)
        confidences[tag] = mlMatch.confidenceClamped
        visualRank++
        return@forEachIndexed
      }

      val resolvedBox: CameraVisionBoundingBox = when (lowerTag) {
        "qr code" -> first2dCodeBox ?: anyCodeBox ?: primarySalient
        "barcode", "product" -> first1dCodeBox ?: anyCodeBox ?: primarySalient
        "wi-fi", "contact", "calendar", "location" -> anyCodeBox ?: primarySalient
        "link" -> {
          val urlCodeBox = scannedCodes
            .firstOrNull { it.payloadType == CameraScanPayloadType.URL }
            ?.let { computeBarcodeBoundingBox(it) }
          urlCodeBox ?: ocrUrlBox ?: ocrUnionBox ?: primarySalient
        }
        "text", "receipt", "document", "notes" -> ocrUnionBox ?: primarySalient
        "screenshot", "scanned", "camera", "video", "gif" -> primarySalient
        else -> {
          if (lowerTag in visualSetLower) {
            val candidate = if (visualRank < salientRegions.size) {
              salientRegions[visualRank]
            } else {
              CameraEngine.defaultVisionBoundingBoxForRank(visualRank)
            }
            visualRank++
            coerceGalleryBoundingBox(candidate)
          } else {
            val candidate = salientRegions.getOrElse(tagIdx) {
              CameraEngine.defaultVisionBoundingBoxForRank(tagIdx)
            }
            coerceGalleryBoundingBox(candidate)
          }
        }
      }
      boxes[tag] = coerceGalleryBoundingBox(resolvedBox)
    }

    return boxes to confidences
  }

  /**
   * Collects all distinct [GalleryPhoto] items across [rootContents] (including nested albums up to
   * [maxDepth]) so background indexing and global search cover the entire gallery.
   */
  fun collectAllGalleryPhotos(
    rootContents: AlbumContents,
    maxDepth: Int = 8,
  ): List<GalleryPhoto> {
    val allFiles = collectMediaFiles(
      albums = rootContents.nestedAlbums,
      photos = rootContents.photos,
      maxDepth = maxDepth,
    )
    return allFiles
      .sortedWith(
        compareByDescending<File> { it.lastModified() }
          .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      )
      .map { file ->
        GalleryPhoto(
          file = file,
          name = file.name,
          path = file.absolutePath,
          sizeBytes = file.length(),
          lastModifiedMs = file.lastModified(),
          extension = file.extension.lowercase(Locale.ROOT),
        )
      }
  }

  /**
   * Indexes a list of [photos] in the background, skipping any photo whose signature is already
   * cached. Invokes [onProgress] as unindexed photos are processed and saves the updated cache to
   * [cacheFile].
   */
  suspend fun indexPhotosInBackground(
    photos: List<GalleryPhoto>,
    cacheFile: File? = null,
    context: Context? = null,
    shouldPause: () -> Boolean = { false },
    onProgress: (indexedCount: Int, totalToIndex: Int, snapshot: Map<String, GalleryPhotoIndexEntry>) -> Unit = { _, _, _ -> },
  ): Map<String, GalleryPhotoIndexEntry> = withContext(Dispatchers.Default) {
    loadIndexCacheFromDisk(cacheFile)

    val unindexed = photos.filter { photo ->
      getCachedPhotoIndex(photo.file) == null
    }

    if (unindexed.isEmpty()) {
      val current = getAllCachedPhotoIndices()
      onProgress(0, 0, current)
      return@withContext current
    }

    val totalToIndex = unindexed.size
    onProgress(0, totalToIndex, getAllCachedPhotoIndices())

    val currentJob = coroutineContext[Job]
    var lastUiEmitMs = System.currentTimeMillis()
    BackgroundProcessManager.runTask(
      context = context,
      taskId = "gallery_photo_indexing",
      tool = Tool.GALLERY,
      title = "Indexing gallery photos",
      detail = "0 / $totalToIndex photos",
      progress = 0,
      maxProgress = totalToIndex,
      onCancel = currentJob?.let { job -> { job.cancel() } },
    ) { taskHandle ->
      unindexed.forEachIndexed { idx, photo ->
        ensureActive()
        while (shouldPause() || isThumbnailDecodingActive()) {
          ensureActive()
          delay(150L)
        }
        indexSinglePhoto(photo.file)
        val completed = idx + 1
        val nowMs = System.currentTimeMillis()
        val shouldEmitUi = completed == totalToIndex ||
          completed % 8 == 0 ||
          (nowMs - lastUiEmitMs) >= 500L
        if (shouldEmitUi) {
          lastUiEmitMs = nowMs
          val snapshot = getAllCachedPhotoIndices()
          onProgress(completed, totalToIndex, snapshot)
          taskHandle.update(
            detail = "$completed / $totalToIndex photos",
            progress = completed,
            maxProgress = totalToIndex,
          )
          saveIndexCacheToDisk(cacheFile, snapshot)
        }
      }
    }

    getAllCachedPhotoIndices()
  }

  /**
   * Extracts all available automatic tags across [photos] along with their frequency counts,
   * ordered with high-utility recognition tags first followed by count descending.
   */
  fun extractAvailableAutoTags(
    photos: List<GalleryPhoto>,
    indexMap: Map<String, GalleryPhotoIndexEntry>,
  ): List<Pair<String, Int>> {
    val counts = LinkedHashMap<String, Int>()
    for (photo in photos) {
      val entry = indexMap[photo.path] ?: continue
      for (tag in entry.autoTags) {
        counts[tag] = (counts[tag] ?: 0) + 1
      }
    }
    val priorityOrder = listOf(
      "Text",
      "Document",
      "Receipt",
      "Notes",
      "QR Code",
      "Barcode",
      "Link",
      "Wi-Fi",
      "Product",
      "Screenshot",
      "Scanned",
      "Camera",
      "Video",
    )
    return counts.entries
      .sortedWith(
        compareBy<Map.Entry<String, Int>> { entry ->
          val priorityIdx = priorityOrder.indexOfFirst { it.equals(entry.key, ignoreCase = true) }
          if (priorityIdx >= 0) priorityIdx else 100
        }
          .thenByDescending { it.value }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.key }
      )
      .map { it.key to it.value }
  }

  /**
   * Filters [availableTags] by [searchQuery] (matching the tag name case-insensitively), while
   * keeping any currently [selectedTag] visible even if its name does not match [searchQuery].
   */
  fun filterAutoTagsForSearch(
    availableTags: List<Pair<String, Int>>,
    searchQuery: String,
    selectedTag: String? = null,
  ): List<Pair<String, Int>> {
    val query = searchQuery.trim()
    if (query.isEmpty()) return availableTags
    val activeSelectedTag = selectedTag?.trim()?.takeIf { it.isNotEmpty() }
    return availableTags.filter { (tag, _) ->
      tag.contains(query, ignoreCase = true) ||
        (activeSelectedTag != null && tag.equals(activeSelectedTag, ignoreCase = true))
    }
  }

  /**
   * Filters and searches [albums] and [photos] by [searchQuery] (matching filenames, recognized OCR
   * text, decoded QR/barcode payloads, and automatic tags) and optional [selectedTag].
   *
   * When [searchQuery] or [selectedTag] is active and [allGalleryPhotos] is provided, searches across
   * all photos in the current scope (e.g., all gallery photos when at root, or all photos in the
   * current album subtree) and generates a concise match snippet for each matched photo.
   */
  fun searchGallery(
    albums: List<GalleryAlbum>,
    directPhotos: List<GalleryPhoto>,
    allScopePhotos: List<GalleryPhoto> = directPhotos,
    indexMap: Map<String, GalleryPhotoIndexEntry>,
    searchQuery: String,
    selectedTag: String? = null,
    sortOrder: GallerySortOrder = GallerySortOrder.DATE_DESC,
    randomSeed: Long = 0L,
  ): GallerySearchResult {
    val query = searchQuery.trim()
    val tagFilter = selectedTag?.trim()?.takeIf { it.isNotEmpty() }

    if (query.isEmpty() && tagFilter == null) {
      return GallerySearchResult(
        matchingAlbums = sortAlbums(albums, sortOrder, randomSeed),
        matchingPhotos = sortPhotos(directPhotos, sortOrder, randomSeed),
        matchSnippetsByPath = emptyMap(),
      )
    }

    val matchingAlbums = if (tagFilter != null) {
      emptyList()
    } else {
      sortAlbums(
        albums.filter { album ->
          album.name.contains(query, ignoreCase = true)
        },
        sortOrder,
        randomSeed,
      )
    }

    val candidatePhotos = if (allScopePhotos.isNotEmpty()) allScopePhotos else directPhotos
    val snippets = LinkedHashMap<String, String>()
    val matchedPhotos = mutableListOf<GalleryPhoto>()

    for (photo in candidatePhotos) {
      val entry = indexMap[photo.path]

      // 1. Check tag filter if selected
      if (tagFilter != null) {
        val hasTag = entry?.autoTags?.any { it.equals(tagFilter, ignoreCase = true) } == true
        if (!hasTag) continue
      }

      // 2. Check text query if non-empty
      if (query.isEmpty()) {
        matchedPhotos.add(photo)
        val snippet = buildMatchSnippetForTag(entry, tagFilter!!)
        if (snippet.isNotEmpty()) {
          snippets[photo.path] = snippet
        }
        continue
      }

      val nameMatch = photo.name.contains(query, ignoreCase = true)
      val ocrMatchLine = entry?.ocrText
        ?.lineSequence()
        ?.map { it.trim() }
        ?.firstOrNull { it.contains(query, ignoreCase = true) }
      val barcodeMatch = entry?.barcodePayloads
        ?.firstOrNull { it.contains(query, ignoreCase = true) }
        ?: entry?.barcodeSummaries?.firstOrNull { it.contains(query, ignoreCase = true) }
      val tagMatch = entry?.autoTags
        ?.firstOrNull { it.contains(query, ignoreCase = true) }

      if (nameMatch || ocrMatchLine != null || barcodeMatch != null || tagMatch != null) {
        matchedPhotos.add(photo)
        val snippet = when {
          ocrMatchLine != null -> "OCR: ${ocrMatchLine.take(64)}"
          barcodeMatch != null -> "Code: ${barcodeMatch.take(64)}"
          tagMatch != null && !nameMatch -> "Tag: $tagMatch"
          tagFilter != null -> buildMatchSnippetForTag(entry, tagFilter)
          else -> ""
        }
        if (snippet.isNotEmpty()) {
          snippets[photo.path] = snippet
        }
      }
    }

    return GallerySearchResult(
      matchingAlbums = matchingAlbums,
      matchingPhotos = sortPhotos(matchedPhotos, sortOrder, randomSeed),
      matchSnippetsByPath = snippets,
    )
  }

  private fun buildMatchSnippetForTag(
    entry: GalleryPhotoIndexEntry?,
    tag: String,
  ): String {
    if (entry == null) return ""
    return when {
      (tag.equals("QR Code", ignoreCase = true) || tag.equals("Barcode", ignoreCase = true) || tag.equals("Link", ignoreCase = true)) &&
        entry.barcodePayloads.isNotEmpty() -> {
        "Code: ${entry.barcodePayloads.first().take(60)}"
      }
      entry.ocrText.isNotBlank() -> {
        val firstLine = entry.ocrText.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        if (firstLine.isNotEmpty()) "OCR: ${firstLine.take(60)}" else "Tag: $tag"
      }
      else -> "Tag: $tag"
    }
  }

  /**
   * Resolves the normalized (`0f..1f`) spatial [CameraVisionBoundingBox] in image coordinates for
   * [tag] on a photo, using cached [GalleryPhotoIndexEntry.tagBoundingBoxes] when available or
   * computing salient foreground bounds on demand from [bitmap] / [file].
   */
  fun resolveTagBoundingBox(
    tag: String,
    indexEntry: GalleryPhotoIndexEntry? = null,
    bitmap: Bitmap? = null,
    file: File? = null,
  ): CameraVisionBoundingBox {
    val cleanTag = tag.trim()
    if (indexEntry != null && indexEntry.tagBoundingBoxes.isNotEmpty()) {
      indexEntry.tagBoundingBoxes[cleanTag]?.let { return coerceGalleryBoundingBox(it) }
      indexEntry.tagBoundingBoxes.entries
        .firstOrNull { it.key.equals(cleanTag, ignoreCase = true) }
        ?.value
        ?.let { return coerceGalleryBoundingBox(it) }
    }

    val tagRank = indexEntry?.autoTags
      ?.indexOfFirst { it.equals(cleanTag, ignoreCase = true) }
      ?.takeIf { it >= 0 } ?: 0

    val lowerTag = cleanTag.lowercase(Locale.US)
    if (lowerTag in setOf("text", "receipt", "document", "notes") && indexEntry?.hasOcrText == true) {
      return CameraVisionBoundingBox(left = 0.08f, top = 0.14f, right = 0.92f, bottom = 0.86f)
    }

    val salient = extractSalientRegionsForFileOrBitmap(file = file, bitmap = bitmap, maxRegions = 5)
    val chosen = salient.getOrElse(tagRank) { CameraEngine.defaultVisionBoundingBoxForRank(tagRank) }
    return coerceGalleryBoundingBox(chosen)
  }

  /**
   * Resolves the optional recognition confidence (`0f..1f`) for [tag] from [indexEntry], or `null`
   * if [tag] was derived from heuristic/OCR/barcode rules without an ML Kit confidence score.
   */
  fun resolveTagConfidence(
    tag: String,
    indexEntry: GalleryPhotoIndexEntry?,
  ): Float? {
    if (indexEntry == null || indexEntry.tagConfidences.isEmpty()) return null
    val cleanTag = tag.trim()
    indexEntry.tagConfidences[cleanTag]?.let { return it.coerceIn(0f, 1f) }
    return indexEntry.tagConfidences.entries
      .firstOrNull { it.key.equals(cleanTag, ignoreCase = true) }
      ?.value
      ?.coerceIn(0f, 1f)
  }

  /**
   * Maps a normalized image bounding box ([normBox], in `0f..1f` image coordinates) to pixel
   * coordinates `(left, top, right, bottom)` within a viewer container of size
   * ([containerWidth] x [containerHeight]) displaying an image of size ([imageWidth] x [imageHeight])
   * with `ContentScale.Fit`, [zoomScale], and translation ([panOffsetX], [panOffsetY]).
   */
  fun mapImageBoundingBoxToViewport(
    normBox: CameraVisionBoundingBox,
    containerWidth: Float,
    containerHeight: Float,
    imageWidth: Int,
    imageHeight: Int,
    zoomScale: Float = 1f,
    panOffsetX: Float = 0f,
    panOffsetY: Float = 0f,
    edgePaddingPx: Float = 12f,
  ): CameraVisionBoundingBox {
    val cw = containerWidth.coerceAtLeast(1f)
    val ch = containerHeight.coerceAtLeast(1f)
    val safeZoom = zoomScale.coerceAtLeast(0.1f)
    val coerced = coerceGalleryBoundingBox(normBox)

    val (imgLeft, imgTop, fitW, fitH) = if (imageWidth > 0 && imageHeight > 0) {
      val imgAspect = imageWidth.toFloat() / imageHeight.toFloat()
      val containerAspect = cw / ch
      val (w, h) = if (containerAspect > imgAspect) {
        (ch * imgAspect) to ch
      } else {
        cw to (cw / imgAspect)
      }
      Quadruple((cw - w) / 2f, (ch - h) / 2f, w, h)
    } else {
      val fallbackH = ch * 0.65f
      Quadruple(0f, (ch - fallbackH) / 2f, cw, fallbackH)
    }

    val unzoomedLeft = imgLeft + coerced.left * fitW
    val unzoomedRight = imgLeft + coerced.right * fitW
    val unzoomedTop = imgTop + coerced.top * fitH
    val unzoomedBottom = imgTop + coerced.bottom * fitH

    val centerX = cw / 2f
    val centerY = ch / 2f
    val rawLeft = centerX + (unzoomedLeft - centerX) * safeZoom + panOffsetX
    val rawRight = centerX + (unzoomedRight - centerX) * safeZoom + panOffsetX
    val rawTop = centerY + (unzoomedTop - centerY) * safeZoom + panOffsetY
    val rawBottom = centerY + (unzoomedBottom - centerY) * safeZoom + panOffsetY

    val pad = edgePaddingPx.coerceIn(0f, minOf(cw, ch) * 0.2f)
    val minBoxW = minOf(52f, (cw - pad * 2f).coerceAtLeast(16f))
    val minBoxH = minOf(44f, (ch - pad * 2f).coerceAtLeast(16f))
    val leftPx = rawLeft.coerceIn(pad, (cw - pad - minBoxW).coerceAtLeast(pad))
    val rightPx = rawRight.coerceIn(leftPx + minBoxW, (cw - pad).coerceAtLeast(leftPx + minBoxW))
    val topPx = rawTop.coerceIn(pad, (ch - pad - minBoxH).coerceAtLeast(pad))
    val bottomPx = rawBottom.coerceIn(topPx + minBoxH, (ch - pad).coerceAtLeast(topPx + minBoxH))

    return CameraVisionBoundingBox(
      left = leftPx,
      top = topPx,
      right = rightPx,
      bottom = bottomPx,
    )
  }

  private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
  )

  /**
   * Maps a viewport touch position ([viewportX], [viewportY]) inside a container of size
   * ([containerWidth] x [containerHeight]) to normalized `(0f..1f, 0f..1f)` coordinates within
   * an image of size ([imageWidth] x [imageHeight]) rendered with `ContentScale.Fit`,
   * [zoomScale], and translation ([panOffsetX], [panOffsetY]).
   */
  fun mapViewportPointToImageNormalized(
    viewportX: Float,
    viewportY: Float,
    containerWidth: Float,
    containerHeight: Float,
    imageWidth: Int,
    imageHeight: Int,
    zoomScale: Float = 1f,
    panOffsetX: Float = 0f,
    panOffsetY: Float = 0f,
  ): Pair<Float, Float> {
    val cw = containerWidth.coerceAtLeast(1f)
    val ch = containerHeight.coerceAtLeast(1f)
    val safeZoom = zoomScale.coerceAtLeast(0.1f)
    val centerX = cw / 2f
    val centerY = ch / 2f
    val unzoomedX = centerX + (viewportX - centerX - panOffsetX) / safeZoom
    val unzoomedY = centerY + (viewportY - centerY - panOffsetY) / safeZoom

    if (imageWidth <= 0 || imageHeight <= 0) {
      return (unzoomedX / cw).coerceIn(0f, 1f) to (unzoomedY / ch).coerceIn(0f, 1f)
    }

    val imgAspect = imageWidth.toFloat() / imageHeight.toFloat()
    val containerAspect = cw / ch
    val (fitW, fitH) = if (containerAspect > imgAspect) {
      (ch * imgAspect) to ch
    } else {
      cw to (cw / imgAspect)
    }
    val imgLeft = (cw - fitW) / 2f
    val imgTop = (ch - fitH) / 2f
    val normX = ((unzoomedX - imgLeft) / fitW.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val normY = ((unzoomedY - imgTop) / fitH.coerceAtLeast(1f)).coerceIn(0f, 1f)
    return normX to normY
  }

  /**
   * Samples the RGB color at normalized image coordinates ([normX], [normY]) in `0f..1f` from
   * [bitmap] (or directly from a PNG [file] when [bitmap] is unavailable, such as in JVM unit tests)
   * and returns an uppercase `#RRGGBB` hex string.
   */
  fun samplePhotoColorHex(
    file: File? = null,
    bitmap: Bitmap? = null,
    normX: Float = 0.5f,
    normY: Float = 0.5f,
    radiusPx: Int = 4,
  ): String {
    if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
      return CameraEngine.sampleCenterRadiusColorHexFromBitmap(
        bitmap = bitmap,
        normX = normX,
        normY = normY,
        radiusPx = radiusPx,
      )
    }
    if (file != null && file.exists() && file.isFile) {
      val pngHex = samplePngFileColorHex(file, normX, normY, radiusPx)
      if (pngHex != null) return pngHex
      val decoded = decodeOrientedBitmapFromFile(file, maxDimensionPx = 1024)
      if (decoded != null && decoded.width > 0 && decoded.height > 0) {
        return try {
          CameraEngine.sampleCenterRadiusColorHexFromBitmap(
            bitmap = decoded,
            normX = normX,
            normY = normY,
            radiusPx = radiusPx,
          )
        } finally {
          try {
            decoded.recycle()
          } catch (e: Throwable) { ToolboxLogger.w("GalleryEngine", "Suppressed Throwable", e) }
        }
      }
    }
    return CameraEngine.sampleSyntheticFocusColorHex(normX, normY)
  }

  private fun samplePngFileColorHex(
    file: File,
    normX: Float,
    normY: Float,
    radiusPx: Int,
  ): String? {
    return try {
      val bytes = file.readBytes()
      if (bytes.size < 33) return null
      val pngSig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
      for (i in pngSig.indices) {
        if (bytes[i] != pngSig[i]) return null
      }
      var offset = 8
      var width = 0
      var height = 0
      var bitDepth = 0
      var colorType = 0
      val idatOut = ByteArrayOutputStream()

      while (offset + 8 <= bytes.size) {
        val length = ByteBuffer.wrap(bytes, offset, 4).int
        val type = String(bytes, offset + 4, 4, Charsets.US_ASCII)
        val dataStart = offset + 8
        if (length < 0 || dataStart + length > bytes.size) break
        when (type) {
          "IHDR" -> {
            if (length >= 13) {
              val buf = ByteBuffer.wrap(bytes, dataStart, 13)
              width = buf.int
              height = buf.int
              bitDepth = buf.get().toInt() and 0xFF
              colorType = buf.get().toInt() and 0xFF
            }
          }
          "IDAT" -> {
            idatOut.write(bytes, dataStart, length)
          }
          "IEND" -> break
        }
        offset = dataStart + length + 4
      }

      if (width <= 0 || height <= 0 || bitDepth != 8 || (colorType != 2 && colorType != 6)) {
        return null
      }
      val channels = if (colorType == 6) 4 else 3
      val rowBytes = 1 + width * channels
      val expectedRawSize = rowBytes * height
      val inflater = Inflater()
      inflater.setInput(idatOut.toByteArray())
      val raw = ByteArray(expectedRawSize)
      var totalInflated = 0
      while (!inflater.finished() && totalInflated < expectedRawSize) {
        val count = inflater.inflate(raw, totalInflated, expectedRawSize - totalInflated)
        if (count <= 0) break
        totalInflated += count
      }
      inflater.end()
      if (totalInflated < expectedRawSize) return null

      // Only handle filter type 0 (None) directly here; other filter types fall back to BitmapFactory on Android
      for (y in 0 until height) {
        if ((raw[y * rowBytes].toInt() and 0xFF) != 0) return null
      }

      val pixels = IntArray(width * height)
      for (y in 0 until height) {
        val rowStart = y * rowBytes + 1
        val pixRow = y * width
        for (x in 0 until width) {
          val pOff = rowStart + x * channels
          val r = raw[pOff].toInt() and 0xFF
          val g = raw[pOff + 1].toInt() and 0xFF
          val b = raw[pOff + 2].toInt() and 0xFF
          pixels[pixRow + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
      }
      CameraEngine.sampleCenterRadiusColorHexFromArgbPixels(
        pixels = pixels,
        width = width,
        height = height,
        normX = normX,
        normY = normY,
        radiusPx = radiusPx,
      )
    } catch (_: Throwable) {
      null
    }
  }
}
