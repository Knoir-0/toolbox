package dev.knoir.toolbox.ui.tools

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Data model representing a file or directory for display and management.
 */
data class FileItem(
  val file: File,
  val name: String,
  val path: String,
  val isDirectory: Boolean,
  val sizeBytes: Long,
  val lastModifiedMs: Long,
  val extension: String,
  val mimeType: String,
  val childCount: Int? = null,
)

/**
 * Available sorting orders for file listing.
 */
enum class FileSortOrder(val displayName: String) {
  NAME_ASC("Name (A to Z)"),
  NAME_DESC("Name (Z to A)"),
  DATE_DESC("Date (Newest first)"),
  DATE_ASC("Date (Oldest first)"),
  SIZE_DESC("Size (Largest first)"),
  SIZE_ASC("Size (Smallest first)"),
  TYPE_ASC("Type"),
}

/**
 * Available grouping options for file presentation.
 */
enum class FileGroupOption(val displayName: String) {
  TYPE("Type"),
  DATE("Date Modified"),
  SIZE("Size"),
  NAME("Alphabetical"),
  NONE("None"),
}

/**
 * Holds a combined group-by and sort-by configuration for a folder or default preference.
 */
data class FolderSortGroupConfig(
  val groupOption: FileGroupOption = FileGroupOption.TYPE,
  val sortOrder: FileSortOrder = FileSortOrder.NAME_ASC,
)

/**
 * Represents a group of files under a common header/section.
 */
data class FileGroup(
  val title: String,
  val items: List<FileItem>,
)

/**
 * View presentation mode: List or Grid.
 */
enum class FileViewMode {
  LIST,
  GRID,
}

const val MIN_FILES_GRID_COLUMNS = 2
const val MAX_FILES_GRID_COLUMNS = 6
const val DEFAULT_FILES_GRID_COLUMNS = 2
const val FILES_GRID_HIDE_INFO_MIN_COLUMNS = 4

/**
 * Represents a storage volume or device (Root / Internal Storage, SD Card, USB OTG, etc.).
 */
data class StorageVolumeInfo(
  val id: String,
  val name: String,
  val file: File,
  val isPrimary: Boolean,
  val isRemovable: Boolean = false,
)

/**
 * Holds device storage space statistics (total, free, used).
 */
data class StorageSpaceInfo(
  val totalBytes: Long,
  val freeBytes: Long,
  val usedBytes: Long,
) {
  val usedFormatted: String get() = FileManagerEngine.formatFileSize(usedBytes)
  val totalFormatted: String get() = FileManagerEngine.formatFileSize(totalBytes)
  val freeFormatted: String get() = FileManagerEngine.formatFileSize(freeBytes)
  val percentageUsed: Int get() = if (totalBytes > 0) ((usedBytes * 100) / totalBytes).toInt() else 0
  val displayText: String get() = "$usedFormatted used of $totalFormatted"
}

/**
 * Full file details for the inspection dialog.
 */
data class FileDetails(
  val name: String,
  val fullPath: String,
  val parentPath: String,
  val isDirectory: Boolean,
  val sizeFormatted: String,
  val sizeBytes: Long,
  val lastModifiedFormatted: String,
  val lastModifiedMs: Long,
  val mimeType: String,
  val extension: String,
  val canRead: Boolean,
  val canWrite: Boolean,
  val isHidden: Boolean,
  val childCount: Int? = null,
  val lineCount: Int? = null,
  val md5Checksum: String? = null,
)

/**
 * Summary information for a collection of selected files.
 */
data class BulkStorageInfo(
  val totalItems: Int,
  val folderCount: Int,
  val fileCount: Int,
  val totalSizeBytes: Long,
  val formattedSize: String,
)

enum class ClipboardOperation {
  COPY, CUT, MOVE
}

data class ClipboardState(
  val operation: ClipboardOperation,
  val items: List<FileItem>,
)

object FileManagerEngine {

  private val MIME_MAP = mapOf(
    "txt" to "text/plain",
    "text" to "text/plain",
    "md" to "text/markdown",
    "json" to "application/json",
    "xml" to "application/xml",
    "csv" to "text/csv",
    "html" to "text/html",
    "htm" to "text/html",
    "css" to "text/css",
    "js" to "application/javascript",
    "ts" to "application/typescript",
    "kt" to "text/x-kotlin",
    "java" to "text/x-java-source",
    "py" to "text/x-python",
    "c" to "text/x-c",
    "cpp" to "text/x-c++",
    "h" to "text/x-c",
    "sh" to "application/x-sh",
    "log" to "text/plain",
    "properties" to "text/plain",
    "yaml" to "text/yaml",
    "yml" to "text/yaml",
    "toml" to "text/plain",
    "ini" to "text/plain",
    "pdf" to "application/pdf",
    "png" to "image/png",
    "jpg" to "image/jpeg",
    "jpeg" to "image/jpeg",
    "jpe" to "image/jpeg",
    "jfif" to "image/jpeg",
    "webp" to "image/webp",
    "gif" to "image/gif",
    "bmp" to "image/bmp",
    "dib" to "image/bmp",
    "heic" to "image/heic",
    "heif" to "image/heif",
    "avif" to "image/avif",
    "tiff" to "image/tiff",
    "tif" to "image/tiff",
    "ico" to "image/x-icon",
    "svg" to "image/svg+xml",
    "mp3" to "audio/mpeg",
    "wav" to "audio/wav",
    "ogg" to "audio/ogg",
    "m4a" to "audio/mp4",
    "flac" to "audio/flac",
    "aac" to "audio/aac",
    "mp4" to "video/mp4",
    "m4v" to "video/mp4",
    "mkv" to "video/x-matroska",
    "webm" to "video/webm",
    "avi" to "video/x-msvideo",
    "mov" to "video/quicktime",
    "qt" to "video/quicktime",
    "3gp" to "video/3gpp",
    "3gpp" to "video/3gpp",
    "flv" to "video/x-flv",
    "mpeg" to "video/mpeg",
    "mpg" to "video/mpeg",
    "ts" to "video/mp2t",
    "mts" to "video/mp2t",
    "m2ts" to "video/mp2t",
    "zip" to "application/zip",
    "tar" to "application/x-tar",
    "gz" to "application/gzip",
    "7z" to "application/x-7z-compressed",
    "rar" to "application/vnd.rar",
    "apk" to "application/vnd.android.package-archive",
    "doc" to "application/msword",
    "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "xls" to "application/vnd.ms-excel",
    "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "ppt" to "application/vnd.ms-powerpoint",
    "pptx" to "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "epub" to "application/epub+zip",
    "rtf" to "application/rtf",
    "odt" to "application/vnd.oasis.opendocument.text",
    "ods" to "application/vnd.oasis.opendocument.spreadsheet",
    "odp" to "application/vnd.oasis.opendocument.presentation",
  )

  /**
   * Formats a byte count into a human-readable string.
   */
  fun formatFileSize(bytes: Long): String {
    if (bytes < 0) return "0 B"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
  }

  /**
   * Formats an epoch millisecond timestamp to a human-readable date.
   */
  fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0) return "Unknown"
    val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(epochMs))
  }

  /**
   * Resolves the MIME type of a file by extension with built-in fallbacks.
   */
  fun getMimeType(file: File): String {
    if (file.isDirectory) return "inode/directory"
    val ext = file.extension.lowercase(Locale.ROOT)
    MIME_MAP[ext]?.let { return it }

    try {
      val mimeMapClass = Class.forName("android.webkit.MimeTypeMap")
      val getSingleton = mimeMapClass.getMethod("getSingleton")
      val instance = getSingleton.invoke(null)
      val getMimeTypeFromExtension =
        mimeMapClass.getMethod("getMimeTypeFromExtension", String::class.java)
      val res = getMimeTypeFromExtension.invoke(instance, ext) as? String
      if (!res.isNullOrBlank()) return res
    } catch (_: Throwable) {
      // Fallback if Android framework is not initialized
    }
    return "application/octet-stream"
  }

  fun isTextFile(file: File): Boolean {
    if (file.isDirectory) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    val mime = getMimeType(file)
    if (mime.startsWith("text/")) return true
    val textExts = setOf(
      "txt", "text", "md", "json", "xml", "csv", "html", "htm", "css",
      "js", "ts", "kt", "java", "py", "c", "cpp", "h", "sh",
      "log", "properties", "yaml", "yml", "toml", "ini", "svg", "sql", "gradle", "kts",
    )
    return ext in textExts
  }

  fun isImageFile(file: File): Boolean {
    if (file.isDirectory) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in GalleryEngine.SUPPORTED_IMAGE_EXTENSIONS
  }

  fun isAudioFile(file: File): Boolean {
    if (file.isDirectory) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in AudioRecorderEngine.SUPPORTED_AUDIO_EXTENSIONS
  }

  fun isVideoFile(file: File): Boolean {
    if (file.isDirectory) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in setOf(
      "mp4", "m4v", "mkv", "mov", "qt", "webm", "avi",
      "3gp", "3gpp", "flv", "mpeg", "mpg", "ts", "mts", "m2ts",
    )
  }

  fun isArchiveFile(file: File): Boolean {
    if (file.isDirectory) return false
    if (ArchiveEngine.isSupportedArchive(file)) return true
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in setOf("zip", "tar", "gz", "tgz", "7z", "rar", "jar", "apk", "cbz")
  }

  fun isSupportedArchiveFile(file: File): Boolean {
    return ArchiveEngine.isSupportedArchive(file)
  }

  fun isPdfFile(file: File): Boolean {
    if (file.isDirectory) return false
    return file.extension.lowercase(Locale.ROOT) == "pdf"
  }

  fun isDocumentViewerFile(file: File): Boolean {
    if (file.isDirectory) return false
    return DocumentViewerEngine.isSupportedDocumentFile(file)
  }

  fun isApkFile(file: File): Boolean {
    if (file.isDirectory) return false
    return file.extension.lowercase(Locale.ROOT) == "apk"
  }

  fun isCodeFile(file: File): Boolean {
    if (file.isDirectory) return false
    val ext = file.extension.lowercase(Locale.ROOT)
    return ext in setOf(
      "json", "xml", "html", "htm", "css", "js", "ts", "kt",
      "java", "py", "c", "cpp", "h", "sh", "sql", "kts", "gradle",
    )
  }

  fun isConvertibleFile(file: File): Boolean {
    return FileConverterEngine.isSupportedFile(file)
  }

  @Suppress("NewApi")
  private fun isSymbolicLinkSafe(file: File): Boolean {
    return try {
      Files.isSymbolicLink(file.toPath())
    } catch (_: Throwable) {
      try {
        file.canonicalPath != file.absoluteFile.normalize().path
      } catch (_: Throwable) {
        false
      }
    }
  }

  private fun resolveSafeCanonicalPath(file: File): String {
    return try {
      file.canonicalFile.path
    } catch (_: Exception) {
      file.absoluteFile.normalize().path
    }
  }

  /**
   * Splits a file or folder [name] into `(stem, extensionWithDot)`.
   * Directories and hidden dotfiles without a secondary extension (e.g. `.gitignore`) return `(name, "")`.
   */
  fun splitFileStemAndExtension(name: String, isDirectory: Boolean = false): Pair<String, String> {
    if (isDirectory) return name to ""
    val dotIndex = name.lastIndexOf('.')
    if (dotIndex <= 0 || dotIndex == name.lastIndex) {
      return name to ""
    }
    return name.substring(0, dotIndex) to name.substring(dotIndex)
  }

  /**
   * Computes total size in bytes of files within [directory].
   * Traverses up to [maxDepth] and [maxFiles] to ensure smooth performance, skipping symlink cycles.
   */
  fun computeFolderSize(directory: File, maxDepth: Int = 4, maxFiles: Int = 1000): Long {
    if (!directory.exists() || !directory.isDirectory) return 0L
    var totalBytes = 0L
    var count = 0
    val visitedDirs = HashSet<String>()
    try {
      directory.walkTopDown()
        .maxDepth(maxDepth)
        .onEnter { dir ->
          if (count >= maxFiles) return@onEnter false
          if (dir != directory && isSymbolicLinkSafe(dir)) return@onEnter false
          visitedDirs.add(resolveSafeCanonicalPath(dir))
        }
        .forEach { file ->
          if (file != directory && isSymbolicLinkSafe(file)) return@forEach
          if (!file.isDirectory) {
            totalBytes += file.length()
            count++
            if (count >= maxFiles) return totalBytes
          }
        }
    } catch (_: Exception) {
      // Ignore permission or IO errors
    }
    return totalBytes
  }

  /**
   * Converts a [File] into a UI-friendly [FileItem].
   */
  fun toFileItem(file: File): FileItem {
    val isDir = file.isDirectory
    val childCount = if (isDir) {
      file.listFiles()?.size ?: 0
    } else null
    val sizeBytes = if (isDir) {
      computeFolderSize(file)
    } else {
      file.length()
    }

    return FileItem(
      file = file,
      name = file.name,
      path = file.absolutePath,
      isDirectory = isDir,
      sizeBytes = sizeBytes,
      lastModifiedMs = file.lastModified(),
      extension = file.extension,
      mimeType = getMimeType(file),
      childCount = childCount,
    )
  }

  /**
   * Lists the contents of a directory converted to [FileItem]s.
   */
  fun listDirectoryContents(directory: File): List<FileItem> {
    if (!directory.exists() || !directory.isDirectory) return emptyList()
    val files = directory.listFiles() ?: return emptyList()
    return files.map { toFileItem(it) }
  }

  /**
   * Sorts a list of [FileItem]s according to [sortOrder], maintaining directories first.
   */
  fun sortFiles(items: List<FileItem>, sortOrder: FileSortOrder): List<FileItem> {
    val dirs = items.filter { it.isDirectory }
    val regularFiles = items.filter { !it.isDirectory }

    val comparator: Comparator<FileItem> = when (sortOrder) {
      FileSortOrder.NAME_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      FileSortOrder.NAME_DESC -> compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      FileSortOrder.DATE_DESC -> compareByDescending<FileItem> { it.lastModifiedMs }.thenBy { it.name }
      FileSortOrder.DATE_ASC -> compareBy<FileItem> { it.lastModifiedMs }.thenBy { it.name }
      FileSortOrder.SIZE_DESC -> compareByDescending<FileItem> { it.sizeBytes }.thenBy { it.name }
      FileSortOrder.SIZE_ASC -> compareBy<FileItem> { it.sizeBytes }.thenBy { it.name }
      FileSortOrder.TYPE_ASC -> compareBy<FileItem> { it.extension.lowercase(Locale.ROOT) }.thenBy { it.name }
    }

    return dirs.sortedWith(comparator) + regularFiles.sortedWith(comparator)
  }

  private fun getTypeCategoryTitle(item: FileItem): String {
    val file = item.file
    return when {
      item.isDirectory -> "Folders"
      isImageFile(file) -> "Images"
      isAudioFile(file) -> "Audio"
      isVideoFile(file) -> "Videos"
      isArchiveFile(file) -> "Archives"
      isCodeFile(file) -> "Code"
      isTextFile(file) -> "Documents"
      file.extension.lowercase(Locale.ROOT) in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "epub", "rtf", "odt") -> "Documents"
      else -> "Other"
    }
  }

  /**
   * Groups and sorts a list of [FileItem]s according to [groupOption] and [sortOrder].
   * Returns a list of [FileGroup]s, where empty groups are omitted.
   */
  fun groupAndSortFiles(
    items: List<FileItem>,
    groupOption: FileGroupOption,
    sortOrder: FileSortOrder,
  ): List<FileGroup> {
    if (items.isEmpty()) return emptyList()

    val comparator: Comparator<FileItem> = when (sortOrder) {
      FileSortOrder.NAME_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
      FileSortOrder.NAME_DESC -> compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name }
      FileSortOrder.DATE_DESC -> compareByDescending<FileItem> { it.lastModifiedMs }.thenBy { it.name }
      FileSortOrder.DATE_ASC -> compareBy<FileItem> { it.lastModifiedMs }.thenBy { it.name }
      FileSortOrder.SIZE_DESC -> compareByDescending<FileItem> { it.sizeBytes }.thenBy { it.name }
      FileSortOrder.SIZE_ASC -> compareBy<FileItem> { it.sizeBytes }.thenBy { it.name }
      FileSortOrder.TYPE_ASC -> compareBy<FileItem> { it.extension.lowercase(Locale.ROOT) }.thenBy { it.name }
    }

    return when (groupOption) {
      FileGroupOption.NONE -> {
        listOf(FileGroup(title = "", items = sortFiles(items, sortOrder)))
      }
      FileGroupOption.TYPE -> {
        val typeOrder = listOf("Folders", "Images", "Videos", "Audio", "Documents", "Archives", "Code", "Other")
        val grouped = items.groupBy { getTypeCategoryTitle(it) }
        typeOrder.mapNotNull { title ->
          grouped[title]?.takeIf { it.isNotEmpty() }?.let { groupItems ->
            FileGroup(title = title, items = groupItems.sortedWith(comparator))
          }
        }
      }
      FileGroupOption.DATE -> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val todayStart = calendar.timeInMillis
        val yesterdayStart = todayStart - 24L * 60 * 60 * 1000
        val sevenDaysAgo = todayStart - 6L * 24 * 60 * 60 * 1000
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        val monthStart = calendar.timeInMillis

        val today = mutableListOf<FileItem>()
        val yesterday = mutableListOf<FileItem>()
        val last7Days = mutableListOf<FileItem>()
        val thisMonth = mutableListOf<FileItem>()
        val older = mutableListOf<FileItem>()

        items.forEach { item ->
          val time = item.lastModifiedMs
          when {
            time >= todayStart -> today.add(item)
            time >= yesterdayStart -> yesterday.add(item)
            time >= sevenDaysAgo -> last7Days.add(item)
            time >= monthStart -> thisMonth.add(item)
            else -> older.add(item)
          }
        }

        val groups = mutableListOf<FileGroup>()
        if (today.isNotEmpty()) groups.add(FileGroup("Today", today.sortedWith(comparator)))
        if (yesterday.isNotEmpty()) groups.add(FileGroup("Yesterday", yesterday.sortedWith(comparator)))
        if (last7Days.isNotEmpty()) groups.add(FileGroup("Last 7 Days", last7Days.sortedWith(comparator)))
        if (thisMonth.isNotEmpty()) groups.add(FileGroup("This Month", thisMonth.sortedWith(comparator)))
        if (older.isNotEmpty()) groups.add(FileGroup("Older", older.sortedWith(comparator)))
        groups
      }
      FileGroupOption.SIZE -> {
        val groups = mutableListOf<FileGroup>()
        val dirs = items.filter { it.isDirectory }.sortedWith(comparator)
        if (dirs.isNotEmpty()) groups.add(FileGroup("Folders", dirs))

        val regularFiles = items.filter { !it.isDirectory }
        val huge = regularFiles.filter { it.sizeBytes >= 100L * 1024 * 1024 }.sortedWith(comparator)
        val large = regularFiles.filter { it.sizeBytes in (10L * 1024 * 1024) until (100L * 1024 * 1024) }.sortedWith(comparator)
        val medium = regularFiles.filter { it.sizeBytes in (1024L * 1024) until (10L * 1024 * 1024) }.sortedWith(comparator)
        val small = regularFiles.filter { it.sizeBytes < 1024L * 1024 }.sortedWith(comparator)

        if (huge.isNotEmpty()) groups.add(FileGroup("Huge (> 100 MB)", huge))
        if (large.isNotEmpty()) groups.add(FileGroup("Large (10 – 100 MB)", large))
        if (medium.isNotEmpty()) groups.add(FileGroup("Medium (1 – 10 MB)", medium))
        if (small.isNotEmpty()) groups.add(FileGroup("Small (< 1 MB)", small))
        groups
      }
      FileGroupOption.NAME -> {
        val groups = mutableListOf<FileGroup>()
        val dirs = items.filter { it.isDirectory }.sortedWith(comparator)
        if (dirs.isNotEmpty()) groups.add(FileGroup("Folders", dirs))

        val regularFiles = items.filter { !it.isDirectory }
        val aToF = mutableListOf<FileItem>()
        val gToL = mutableListOf<FileItem>()
        val mToR = mutableListOf<FileItem>()
        val sToZ = mutableListOf<FileItem>()
        val other = mutableListOf<FileItem>()

        regularFiles.forEach { item ->
          val firstChar = item.name.firstOrNull()?.uppercaseChar() ?: ' '
          when (firstChar) {
            in 'A'..'F' -> aToF.add(item)
            in 'G'..'L' -> gToL.add(item)
            in 'M'..'R' -> mToR.add(item)
            in 'S'..'Z' -> sToZ.add(item)
            else -> other.add(item)
          }
        }

        if (aToF.isNotEmpty()) groups.add(FileGroup("A – F", aToF.sortedWith(comparator)))
        if (gToL.isNotEmpty()) groups.add(FileGroup("G – L", gToL.sortedWith(comparator)))
        if (mToR.isNotEmpty()) groups.add(FileGroup("M – R", mToR.sortedWith(comparator)))
        if (sToZ.isNotEmpty()) groups.add(FileGroup("S – Z", sToZ.sortedWith(comparator)))
        if (other.isNotEmpty()) groups.add(FileGroup("# (Other)", other.sortedWith(comparator)))
        groups
      }
    }
  }

  /**
   * Filters a list of [FileItem]s by a search query string.
   */
  fun filterFiles(items: List<FileItem>, query: String): List<FileItem> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return items
    return items.filter { it.name.contains(trimmed, ignoreCase = true) }
  }

  /**
   * Validates a candidate file or folder name.
   * Returns an error description string, or null if valid.
   */
  @Suppress("NewApi")
  fun validateFileName(
    name: String,
    parentDir: File? = null,
    existingFile: File? = null,
  ): String? {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) {
      return "Name cannot be empty"
    }
    if (trimmed.length > 255) {
      return "Name cannot exceed 255 characters"
    }
    val invalidChars = listOf('/', '\\', ':', '*', '?', '"', '<', '>', '|', '\u0000')
    if (trimmed.any { it in invalidChars }) {
      return "Name contains invalid characters: / \\ : * ? \" < > |"
    }
    if (trimmed == "." || trimmed == "..") {
      return "Reserved file name"
    }
    if (parentDir != null) {
      val candidate = File(parentDir, trimmed)
      if (candidate.exists()) {
        val isCaseOnlySameFile = existingFile != null &&
          trimmed != existingFile.name &&
          (
            try {
              candidate.canonicalFile == existingFile.canonicalFile
            } catch (_: Exception) {
              false
            } || try {
              Files.isSameFile(candidate.toPath(), existingFile.toPath())
            } catch (_: Throwable) {
              false
            }
          )
        if (!isCaseOnlySameFile) {
          return "An item with this name already exists"
        }
      }
    }
    return null
  }

  /**
   * Creates a new directory in [parentDir] with [name].
   */
  fun createFolder(parentDir: File, name: String): Result<File> {
    val error = validateFileName(name, parentDir)
    if (error != null) {
      return Result.failure(IllegalArgumentException(error))
    }
    val newDir = File(parentDir, name.trim())
    return if (newDir.mkdirs() || newDir.isDirectory) {
      Result.success(newDir)
    } else {
      Result.failure(IllegalStateException("Failed to create folder"))
    }
  }

  /**
   * Creates a new file in [parentDir] with [name] and optional [initialContent].
   */
  fun createFile(parentDir: File, name: String, initialContent: String = ""): Result<File> {
    val error = validateFileName(name, parentDir)
    if (error != null) {
      return Result.failure(IllegalArgumentException(error))
    }
    val newFile = File(parentDir, name.trim())
    return try {
      parentDir.mkdirs()
      if (newFile.createNewFile()) {
        if (initialContent.isNotEmpty()) {
          newFile.writeText(initialContent)
        }
        Result.success(newFile)
      } else {
        Result.failure(IllegalStateException("File could not be created"))
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  /**
   * Renames [file] to [newName], supporting case-only renames on case-insensitive filesystems.
   */
  fun renameFile(file: File, newName: String): Result<File> {
    val parent = file.parentFile ?: return Result.failure(IllegalArgumentException("File has no parent directory"))
    val trimmed = newName.trim()
    val error = validateFileName(trimmed, parent, existingFile = file)
    if (error != null) {
      return Result.failure(IllegalArgumentException(error))
    }
    val destination = File(parent, trimmed)
    if (trimmed.equals(file.name, ignoreCase = true) && trimmed != file.name && destination.exists()) {
      val tempSibling = File(parent, ".rename_tmp_${System.nanoTime()}_${file.name}")
      if (file.renameTo(tempSibling)) {
        return if (tempSibling.renameTo(destination)) {
          Result.success(destination)
        } else {
          tempSibling.renameTo(file)
          Result.failure(IllegalStateException("Failed to rename file"))
        }
      }
    }
    return if (file.renameTo(destination)) {
      Result.success(destination)
    } else {
      Result.failure(IllegalStateException("Failed to rename file"))
    }
  }

  /**
   * Duplicates [file] in the same directory with an incremented copy suffix.
   */
  fun duplicateFile(file: File): Result<File> {
    if (!file.exists()) return Result.failure(IllegalArgumentException("File does not exist"))
    val parent = file.parentFile ?: return Result.failure(IllegalArgumentException("File has no parent directory"))

    val (baseName, ext) = splitFileStemAndExtension(file.name, file.isDirectory)

    var counter = 1
    var candidate: File
    do {
      val suffix = if (counter == 1) " (copy)" else " (copy $counter)"
      candidate = File(parent, "$baseName$suffix$ext")
      counter++
    } while (candidate.exists())

    return try {
      if (file.isDirectory) {
        file.copyRecursively(candidate, overwrite = false)
      } else {
        file.copyTo(candidate, overwrite = false)
      }
      Result.success(candidate)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  /**
   * Recursively deletes a file or directory without following symlinks into external targets,
   * while allowing broken symlinks and directory symlinks themselves to be deleted.
   */
  @Suppress("NewApi")
  fun deleteFileOrDirectory(file: File): Boolean {
    return try {
      val path = file.toPath()
      if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) return true
      if (Files.isSymbolicLink(path) || !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
        Files.deleteIfExists(path)
        !Files.exists(path, LinkOption.NOFOLLOW_LINKS)
      } else {
        var allDeleted = true
        Files.newDirectoryStream(path).use { stream ->
          for (child in stream) {
            if (!deleteFileOrDirectory(child.toFile())) {
              allDeleted = false
            }
          }
        }
        if (allDeleted) {
          Files.deleteIfExists(path)
        }
        !Files.exists(path, LinkOption.NOFOLLOW_LINKS)
      }
    } catch (_: LinkageError) {
      if (!file.exists()) return true
      if (isSymbolicLinkSafe(file)) return file.delete()
      file.deleteRecursively()
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Recursively deletes multiple files or directories. Returns count of successfully deleted items.
   */
  fun deleteMultipleFiles(files: List<File>): Int {
    var count = 0
    for (f in files) {
      if (deleteFileOrDirectory(f)) {
        count++
      }
    }
    return count
  }

  /**
   * Copies multiple files/folders into [destinationDir].
   */
  fun copyMultipleFiles(sources: List<File>, destinationDir: File): Int {
    if (!destinationDir.exists() || !destinationDir.isDirectory) return 0
    var count = 0
    for (src in sources) {
      try {
        if (!src.exists()) continue
        if (src.isDirectory && isSameOrDescendant(destinationDir, src)) continue
        var dest = File(destinationDir, src.name)
        if (dest.exists()) {
          val (base, ext) = splitFileStemAndExtension(src.name, src.isDirectory)
          var i = 1
          do {
            dest = File(destinationDir, "$base (copy $i)$ext")
            i++
          } while (dest.exists())
        }
        if (src.isDirectory) {
          if (src.copyRecursively(dest, overwrite = false)) {
            count++
          }
        } else {
          src.copyTo(dest, overwrite = false)
          count++
        }
      } catch (e: Exception) { ToolboxLogger.w("FileManagerEngine", "Suppressed Exception", e) }
    }
    return count
  }

  /**
   * Moves multiple files/folders into [destinationDir].
   */
  fun moveMultipleFiles(sources: List<File>, destinationDir: File): Int {
    if (!destinationDir.exists() || !destinationDir.isDirectory) return 0
    var count = 0
    for (src in sources) {
      try {
        if (!src.exists() && !isSymbolicLinkSafe(src)) continue
        if (src.isDirectory && isSameOrDescendant(destinationDir, src)) continue
        var dest = File(destinationDir, src.name)
        val isSameTarget = try {
          src.canonicalFile == dest.canonicalFile
        } catch (_: IOException) {
          src.absoluteFile.normalize() == dest.absoluteFile.normalize()
        }
        if (isSameTarget) {
          continue
        }
        if (dest.exists()) {
          val (base, ext) = splitFileStemAndExtension(src.name, src.isDirectory)
          var i = 1
          do {
            dest = File(destinationDir, "$base (moved $i)$ext")
            i++
          } while (dest.exists())
        }
        if (src.renameTo(dest)) {
          count++
        } else {
          val copiedOk = if (src.isDirectory) {
            src.copyRecursively(dest, overwrite = true) && dest.exists() && dest.isDirectory
          } else {
            src.copyTo(dest, overwrite = true)
            dest.exists() && dest.length() == src.length()
          }
          if (copiedOk && deleteFileOrDirectory(src)) {
            count++
          } else if (!copiedOk && dest.exists()) {
            deleteFileOrDirectory(dest)
          }
        }
      } catch (e: Exception) { ToolboxLogger.w("FileManagerEngine", "Suppressed Exception", e) }
    }
    return count
  }

  /**
   * Gathers aggregated storage and type information for a collection of items.
   */
  fun getBulkStorageInfo(items: List<FileItem>): BulkStorageInfo {
    val folderCount = items.count { it.isDirectory }
    val fileCount = items.count { !it.isDirectory }
    val totalBytes = items.sumOf { it.sizeBytes }
    return BulkStorageInfo(
      totalItems = items.size,
      folderCount = folderCount,
      fileCount = fileCount,
      totalSizeBytes = totalBytes,
      formattedSize = formatFileSize(totalBytes),
    )
  }

  const val MAX_TEXT_PREVIEW_BYTES: Long = 2L * 1024L * 1024L

  /**
   * Returns true if [file] exceeds [maxBytes] and would be truncated when opened in the text previewer.
   */
  fun isTextFileTruncated(file: File, maxBytes: Long = MAX_TEXT_PREVIEW_BYTES): Boolean {
    return file.exists() && !file.isDirectory && file.length() > maxBytes
  }

  /**
   * Reads text content from [file] up to [maxBytes] to avoid OOM.
   */
  fun readTextContent(file: File, maxBytes: Long = MAX_TEXT_PREVIEW_BYTES): String? {
    if (!file.exists() || file.isDirectory) return null
    return try {
      if (file.length() > maxBytes) {
        val cap = maxBytes.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        if (cap == 0) {
          return "... [Truncated: File exceeds 2MB preview limit]"
        }
        val bytes = ByteArray(cap)
        FileInputStream(file).use { input ->
          var totalRead = 0
          while (totalRead < cap) {
            val read = input.read(bytes, totalRead, cap - totalRead)
            if (read <= 0) break
            totalRead += read
          }
          val prefix = if (totalRead <= 0) "" else String(bytes, 0, totalRead, Charsets.UTF_8)
          return prefix + "\n\n... [Truncated: File exceeds 2MB preview limit]"
        }
      }
      file.readText()
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Writes text content into [file].
   */
  fun writeTextContent(file: File, content: String): Boolean {
    return try {
      file.writeText(content)
      true
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Computes the MD5 hex string of [file], or null on error.
   */
  fun calculateMd5(file: File): String? {
    if (!file.exists() || file.isDirectory) return null
    return try {
      val digest = MessageDigest.getInstance("MD5")
      FileInputStream(file).use { input ->
        val buffer = ByteArray(8192)
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
          digest.update(buffer, 0, read)
        }
      }
      digest.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Retrieves full details for a file item.
   */
  fun getFileDetails(file: File): FileDetails {
    val isDir = file.isDirectory
    val childCount = if (isDir) file.listFiles()?.size ?: 0 else null
    val sizeBytes = if (isDir) computeFolderSize(file) else file.length()
    val lineCount = if (!isDir && isTextFile(file) && file.length() < 2 * 1024 * 1024) {
      try {
        file.useLines { it.count() }
      } catch (_: Exception) {
        null
      }
    } else null

    val md5 = if (!isDir && file.length() < 50 * 1024 * 1024) {
      calculateMd5(file)
    } else null

    return FileDetails(
      name = file.name,
      fullPath = file.absolutePath,
      parentPath = file.parentFile?.absolutePath ?: "/",
      isDirectory = isDir,
      sizeFormatted = if (isDir) "$childCount items • ${formatFileSize(sizeBytes)}" else formatFileSize(sizeBytes),
      sizeBytes = sizeBytes,
      lastModifiedFormatted = formatTimestamp(file.lastModified()),
      lastModifiedMs = file.lastModified(),
      mimeType = getMimeType(file),
      extension = file.extension,
      canRead = file.canRead(),
      canWrite = file.canWrite(),
      isHidden = file.isHidden,
      childCount = childCount,
      lineCount = lineCount,
      md5Checksum = md5,
    )
  }

  /**
   * Calculates total size and item count in [directory].
   * Runs in [Dispatchers.IO] and supports cooperative cancellation when the coroutine is cancelled.
   */
  suspend fun getStorageSummary(directory: File): Pair<Long, Int> = withContext(Dispatchers.IO) {
    if (!directory.exists() || !directory.isDirectory) return@withContext 0L to 0
    var totalBytes = 0L
    var count = 0
    val visitedDirs = HashSet<String>()
    try {
      directory.walkTopDown()
        .onEnter { dir ->
          coroutineContext.ensureActive()
          if (!dir.canRead()) return@onEnter false
          if (dir != directory && isSymbolicLinkSafe(dir)) return@onEnter false
          visitedDirs.add(resolveSafeCanonicalPath(dir))
        }
        .forEach { file ->
          coroutineContext.ensureActive()
          if (file != directory && isSymbolicLinkSafe(file)) return@forEach
          if (!file.isDirectory) {
            totalBytes += file.length()
            count++
          }
        }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Ignore permission or IO errors during traversal
    }
    totalBytes to count
  }

  /**
   * Synchronous / blocking version of [getStorageSummary] for testing or non-coroutine callers.
   */
  fun getStorageSummaryBlocking(directory: File): Pair<Long, Int> {
    if (!directory.exists() || !directory.isDirectory) return 0L to 0
    var totalBytes = 0L
    var count = 0
    val visitedDirs = HashSet<String>()
    try {
      directory.walkTopDown()
        .onEnter { dir ->
          if (!dir.canRead()) return@onEnter false
          if (dir != directory && isSymbolicLinkSafe(dir)) return@onEnter false
          visitedDirs.add(resolveSafeCanonicalPath(dir))
        }
        .forEach { file ->
          if (file != directory && isSymbolicLinkSafe(file)) return@forEach
          if (!file.isDirectory) {
            totalBytes += file.length()
            count++
          }
        }
    } catch (_: Exception) {
      // Ignore permission or IO errors during traversal
    }
    return totalBytes to count
  }

  /**
   * Resolves the primary root directory for user storage (storage/emulated/0).
   */
  fun getUserRootDirectory(): File {
    val emulatedZero = File("/storage/emulated/0")
    if (emulatedZero.exists()) return emulatedZero
    return try {
      val ext = android.os.Environment.getExternalStorageDirectory()
      if (ext != null && ext.exists()) ext else emulatedZero
    } catch (_: Throwable) {
      emulatedZero
    }
  }

  /**
   * Returns true if [file] is the same directory as [rootDir] or a descendant inside [rootDir].
   */
  fun isSameOrDescendant(file: File, rootDir: File): Boolean {
    val filePath = try {
      file.canonicalFile.path
    } catch (_: IOException) {
      file.absoluteFile.normalize().path
    }
    val rootPath = try {
      rootDir.canonicalFile.path
    } catch (_: IOException) {
      rootDir.absoluteFile.normalize().path
    }
    if (filePath == rootPath) return true
    val prefix = if (rootPath.endsWith(File.separator)) rootPath else rootPath + File.separator
    return filePath.startsWith(prefix)
  }

  /**
   * Returns true if [currentDirectory] is at (or above) [rootDirectory], meaning it is at the root
   * and cannot navigate up a folder.
   */
  fun isAtRootDirectory(currentDirectory: File, rootDirectory: File): Boolean {
    val currentNormalized = currentDirectory.absoluteFile.normalize()
    val rootNormalized = rootDirectory.absoluteFile.normalize()
    if (currentNormalized.path == rootNormalized.path) return true
    if (currentNormalized.parentFile == null) return true
    val currentPrefix = if (currentNormalized.path.endsWith(File.separator)) {
      currentNormalized.path
    } else {
      currentNormalized.path + File.separator
    }
    if (rootNormalized.path.startsWith(currentPrefix)) return true
    return false
  }

  /**
   * Returns true if the file manager can navigate up a folder from [currentDirectory] towards [rootDirectory].
   */
  fun canNavigateUp(currentDirectory: File, rootDirectory: File): Boolean {
    return !isAtRootDirectory(currentDirectory, rootDirectory)
  }

  /**
   * Returns the parent directory to navigate up to from [currentDirectory], or null if already at [rootDirectory].
   */
  fun navigateUpDirectory(currentDirectory: File, rootDirectory: File): File? {
    if (!canNavigateUp(currentDirectory, rootDirectory)) return null
    return currentDirectory.absoluteFile.normalize().parentFile
  }

  const val SAMPLES_VOLUME_ID = "samples_root"
  const val SAMPLES_FOLDER_NAME = "Samples"

  /**
   * Resolves the dedicated Samples directory where all sample files in the app are stored.
   */
  fun getSamplesDirectory(context: android.content.Context? = null): File {
    val baseDir = try {
      context?.filesDir
    } catch (_: Throwable) {
      null
    } ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp", "toolbox_samples")
    return File(baseDir, SAMPLES_FOLDER_NAME)
  }

  /**
   * Orders discovered storage volumes so that the built-in Samples folder always appears last,
   * after the primary storage and all connected external / removable storage devices.
   */
  fun orderStorageVolumes(volumes: List<StorageVolumeInfo>): List<StorageVolumeInfo> {
    val (samples, storageDevices) = volumes.partition { it.id == SAMPLES_VOLUME_ID }
    return storageDevices + samples
  }

  /**
   * Returns true if the given Android storage volume state represents a currently mounted volume.
   */
  fun isVolumeMountedState(state: String?): Boolean {
    return state == android.os.Environment.MEDIA_MOUNTED ||
      state == android.os.Environment.MEDIA_MOUNTED_READ_ONLY
  }

  /**
   * Checks whether [currentDirectory] still belongs to one of the currently mounted [storageVolumes].
   * If the drive containing [currentDirectory] was unmounted (no longer present in [storageVolumes]),
   * returns the home (primary) volume root directory to revert to; otherwise returns null.
   */
  fun resolveFallbackDirectoryOnUnmount(
    currentDirectory: File,
    storageVolumes: List<StorageVolumeInfo>,
    homeDirectory: File = getUserRootDirectory(),
  ): File? {
    val isStillMounted = storageVolumes.any { vol ->
      isSameOrDescendant(currentDirectory, vol.file)
    }
    if (isStillMounted) return null
    return storageVolumes.firstOrNull { it.isPrimary }?.file ?: homeDirectory
  }

  /**
   * Returns the home (primary) volume root if [currentDirectory] is inside [unmountedDirectory],
   * or null if [currentDirectory] is unaffected.
   */
  fun resolveFallbackDirectoryForUnmountedPath(
    currentDirectory: File,
    unmountedDirectory: File,
    storageVolumes: List<StorageVolumeInfo>,
    homeDirectory: File = getUserRootDirectory(),
  ): File? {
    if (!isSameOrDescendant(currentDirectory, unmountedDirectory)) return null
    return storageVolumes.firstOrNull { it.isPrimary }?.file ?: homeDirectory
  }

  /**
   * Opens Android's System Storage settings so the user can safely unmount/eject a removable drive.
   * Android restricts direct programmatic unmounting (`MOUNT_UNMOUNT_FILESYSTEMS`) to system apps.
   */
  fun openUnmountStorageSettings(context: android.content.Context): Boolean {
    val actions = listOf(
      android.provider.Settings.ACTION_MEMORY_CARD_SETTINGS,
      android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
      android.provider.Settings.ACTION_SETTINGS,
    )
    for (action in actions) {
      val intent = android.content.Intent(action).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      try {
        context.startActivity(intent)
        return true
      } catch (_: Throwable) {
        continue
      }
    }
    return false
  }

  /**
   * Discovers all available storage volumes on the device:
   * 1. Primary root folder (storage/emulated/0)
   * 2. Connected external / removable storage devices (SD cards, USB OTG drives)
   * 3. Samples folder (built-in sample files across all tools), always placed last.
   */
  fun getStorageVolumes(context: android.content.Context?): List<StorageVolumeInfo> {
    val primaryRoot = getUserRootDirectory()
    val samplesRoot = getSamplesDirectory(context)
    val volumes = mutableListOf(
      StorageVolumeInfo(
        id = "primary_root",
        name = "Home",
        file = primaryRoot,
        isPrimary = true,
        isRemovable = false,
      ),
    )

    if (context == null) {
      volumes.add(
        StorageVolumeInfo(
          id = SAMPLES_VOLUME_ID,
          name = SAMPLES_FOLDER_NAME,
          file = samplesRoot,
          isPrimary = false,
          isRemovable = false,
        ),
      )
      return orderStorageVolumes(volumes)
    }

    try {
      val unmountedPaths = mutableSetOf<String>()

      // 1. Android StorageManager StorageVolumes (API 24+)
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
        val storageManager = context.getSystemService(android.content.Context.STORAGE_SERVICE) as? android.os.storage.StorageManager
        val sysVolumes = storageManager?.storageVolumes ?: emptyList()
        for (vol in sysVolumes) {
          if (vol.isPrimary) continue
          val dir: File? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            vol.directory
          } else {
            try {
              val getPath = vol.javaClass.getMethod("getPath")
              (getPath.invoke(vol) as? String)?.let { File(it) }
            } catch (_: Throwable) {
              null
            }
          }
          if (!isVolumeMountedState(vol.state)) {
            if (dir != null) unmountedPaths.add(dir.absolutePath)
            continue
          }
          val desc = vol.getDescription(context)
          val name = if (!desc.isNullOrBlank()) desc else "SD Card"
          if (dir != null && dir.exists()) {
            if (volumes.none { it.file.absolutePath == dir.absolutePath }) {
              volumes.add(
                StorageVolumeInfo(
                  id = dir.absolutePath,
                  name = name,
                  file = dir,
                  isPrimary = false,
                  isRemovable = true,
                )
              )
            }
          }
        }
      }

      // 2. Secondary directories from getExternalFilesDirs (SD Cards / Removable USB)
      val extDirs = context.getExternalFilesDirs(null)
      if (extDirs != null) {
        for (i in 1 until extDirs.size) {
          val extDir = extDirs[i] ?: continue
          if (!extDir.exists()) continue
          val segments = extDir.absolutePath.split("/").filter { it.isNotEmpty() }
          if (segments.size >= 2 && segments[0] == "storage" && segments[1] != "emulated" && segments[1] != "self") {
            val volRoot = File("/storage/${segments[1]}")
            val state = try {
              android.os.Environment.getExternalStorageState(volRoot)
            } catch (_: Throwable) {
              android.os.Environment.MEDIA_UNKNOWN
            }
            val isStateMounted = isVolumeMountedState(state) ||
              (state == android.os.Environment.MEDIA_UNKNOWN && volRoot.canRead())
            if (
              volRoot.exists() &&
              volRoot.absolutePath !in unmountedPaths &&
              isStateMounted &&
              volumes.none { it.file.absolutePath == volRoot.absolutePath }
            ) {
              volumes.add(
                StorageVolumeInfo(
                  id = volRoot.absolutePath,
                  name = "SD Card (${segments[1]})",
                  file = volRoot,
                  isPrimary = false,
                  isRemovable = true,
                )
              )
            }
          }
        }
      }

      // 3. Scan /storage directory for additional mounted volumes (USB drives, etc.)
      val storageDir = File("/storage")
      if (storageDir.exists() && storageDir.isDirectory) {
        storageDir.listFiles()?.forEach { file ->
          if (
            file.isDirectory &&
            file.name != "emulated" &&
            file.name != "self" &&
            file.name != "knox" &&
            file.absolutePath !in unmountedPaths
          ) {
            val state = try {
              android.os.Environment.getExternalStorageState(file)
            } catch (_: Throwable) {
              android.os.Environment.MEDIA_UNKNOWN
            }
            val isStateMounted = isVolumeMountedState(state) ||
              (state == android.os.Environment.MEDIA_UNKNOWN && file.canRead() && file.listFiles() != null)
            if (isStateMounted && volumes.none { it.file.absolutePath == file.absolutePath }) {
              val deviceName = if (file.name.matches(Regex("[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}"))) {
                "SD Card (${file.name})"
              } else {
                file.name
              }
              volumes.add(
                StorageVolumeInfo(
                  id = file.absolutePath,
                  name = deviceName,
                  file = file,
                  isPrimary = false,
                  isRemovable = true,
                )
              )
            }
          }
        }
      }
    } catch (_: Throwable) {
      // In tests or headless environments, return the primary volume
    }

    if (volumes.none { it.file.absolutePath == samplesRoot.absolutePath }) {
      volumes.add(
        StorageVolumeInfo(
          id = SAMPLES_VOLUME_ID,
          name = SAMPLES_FOLDER_NAME,
          file = samplesRoot,
          isPrimary = false,
          isRemovable = false,
        ),
      )
    }

    return orderStorageVolumes(volumes)
  }

  /**
   * Checks whether the app has storage access permissions for browsing external directories.
   */
  fun hasStoragePermission(context: android.content.Context): Boolean {
    return try {
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        android.os.Environment.isExternalStorageManager()
      } else {
        androidx.core.content.ContextCompat.checkSelfPermission(
          context,
          android.Manifest.permission.READ_EXTERNAL_STORAGE,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
      }
    } catch (_: Throwable) {
      true
    }
  }

  /**
   * Retrieves storage space information (total, free, used bytes) for the given file or volume root.
   */
  fun getDeviceStorageSpace(file: File?): StorageSpaceInfo? {
    val target = file ?: getUserRootDirectory()
    return try {
      val stat = android.os.StatFs(target.absolutePath)
      val total = stat.totalBytes
      val free = stat.availableBytes
      val used = (total - free).coerceAtLeast(0L)
      if (total > 0) {
        StorageSpaceInfo(totalBytes = total, freeBytes = free, usedBytes = used)
      } else {
        null
      }
    } catch (_: Throwable) {
      null
    }
  }

  const val APK_MIME_TYPE = "application/vnd.android.package-archive"

  /**
   * Optional test override for [canInstallApks]. When non-null, [canInstallApks] returns this value.
   */
  var canInstallApksOverrideForTest: Boolean? = null

  /**
   * Optional test callback invoked when [openUnknownAppSourcesSettings] is triggered.
   * When non-null, intercepts the system settings intent launch and returns its result.
   */
  var unknownAppSourcesSettingsLauncherForTest: ((android.content.Intent) -> Boolean)? = null

  /**
   * Optional test callback invoked when [installApk] launches the package installer for an APK file.
   * When non-null, intercepts the package installer intent launch and returns its result.
   */
  var apkInstallerLauncherForTest: ((File, android.content.Intent) -> Boolean)? = null

  /**
   * Resets any APK installation test overrides and interceptors.
   */
  fun resetApkInstallTestOverrides() {
    canInstallApksOverrideForTest = null
    unknownAppSourcesSettingsLauncherForTest = null
    apkInstallerLauncherForTest = null
  }

  /**
   * Checks whether Toolbox currently has permission to install unknown applications
   * (`PackageManager.canRequestPackageInstalls()` on Android 8.0+).
   */
  fun canInstallApks(context: android.content.Context): Boolean {
    canInstallApksOverrideForTest?.let { return it }
    return try {
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
      } else {
        true
      }
    } catch (_: Throwable) {
      true
    }
  }

  /**
   * Creates an [android.content.Intent] to open the system setting that lets the user turn on
   * the ability for [packageName] to install unknown applications
   * (`Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` with `package:<packageName>`).
   */
  fun createManageUnknownAppSourcesIntent(packageName: String): android.content.Intent {
    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
      android.content.Intent(
        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        android.net.Uri.parse("package:$packageName"),
      )
    } else {
      android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
    }
  }

  /**
   * Brings the user to the system setting to turn on the ability to let Toolbox install applications.
   */
  fun openUnknownAppSourcesSettings(
    context: android.content.Context,
    launcher: ((android.content.Intent) -> Unit)? = null,
  ): Boolean {
    val newTaskFlag = if (context !is android.app.Activity && launcher == null) {
      android.content.Intent.FLAG_ACTIVITY_NEW_TASK
    } else {
      0
    }
    val primaryIntent = createManageUnknownAppSourcesIntent(context.packageName).apply {
      if (newTaskFlag != 0) addFlags(newTaskFlag)
    }
    unknownAppSourcesSettingsLauncherForTest?.let { interceptor ->
      return interceptor(primaryIntent)
    }
    return try {
      if (launcher != null) {
        launcher(primaryIntent)
      } else {
        context.startActivity(primaryIntent)
      }
      true
    } catch (_: Exception) {
      try {
        val fallbackAction = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
          android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
        } else {
          android.provider.Settings.ACTION_SECURITY_SETTINGS
        }
        val fallbackIntent = android.content.Intent(fallbackAction).apply {
          if (newTaskFlag != 0) addFlags(newTaskFlag)
        }
        if (launcher != null) {
          launcher(fallbackIntent)
        } else {
          context.startActivity(fallbackIntent)
        }
        true
      } catch (_: Exception) {
        try {
          val securityIntent = android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).apply {
            if (newTaskFlag != 0) addFlags(newTaskFlag)
          }
          if (launcher != null) {
            launcher(securityIntent)
          } else {
            context.startActivity(securityIntent)
          }
          true
        } catch (_: Exception) {
          android.widget.Toast.makeText(
            context,
            "Please allow installing unknown apps in System Settings",
            android.widget.Toast.LENGTH_SHORT,
          ).show()
          false
        }
      }
    }
  }

  /**
   * Creates an [android.content.Intent] to launch the system package installer for [contentUri].
   */
  fun createInstallApkIntentForUri(
    contentUri: android.net.Uri,
    isActivityContext: Boolean = true,
  ): android.content.Intent {
    val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
      if (!isActivityContext) android.content.Intent.FLAG_ACTIVITY_NEW_TASK else 0
    return android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, APK_MIME_TYPE)
      putExtra(android.content.Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
      addFlags(flags)
    }
  }

  /**
   * Creates an [android.content.Intent] backed by `FileProvider` to install the given APK [file].
   */
  fun createInstallApkIntent(
    context: android.content.Context,
    file: File,
  ): android.content.Intent {
    val contentUri = androidx.core.content.FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
    return createInstallApkIntentForUri(
      contentUri = contentUri,
      isActivityContext = context is android.app.Activity,
    )
  }

  /**
   * Handles tapping on an APK [file] in the File Manager:
   * - If Toolbox is not yet allowed to install applications ([canInstallApks] is `false`),
   *   brings the user to the system setting (`Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES`) so
   *   the user can turn it on.
   * - If Toolbox is allowed to install applications ([canInstallApks] is `true`), launches the
   *   system package installer for [file] so the user can install the APK.
   */
  fun installApk(
    context: android.content.Context,
    file: File,
    settingsLauncher: ((android.content.Intent) -> Unit)? = null,
  ): Boolean {
    if (file.isDirectory || !file.exists() || !isApkFile(file)) return false
    if (!canInstallApks(context)) {
      return openUnknownAppSourcesSettings(context, settingsLauncher)
    }
    return try {
      val installIntent = createInstallApkIntent(context, file)
      apkInstallerLauncherForTest?.let { interceptor ->
        return interceptor(file, installIntent)
      }
      context.startActivity(installIntent)
      true
    } catch (_: android.content.ActivityNotFoundException) {
      try {
        val contentUri = androidx.core.content.FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          file,
        )
        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
          if (context !is android.app.Activity) android.content.Intent.FLAG_ACTIVITY_NEW_TASK else 0
        @Suppress("DEPRECATION")
        val fallbackInstallIntent = android.content.Intent(android.content.Intent.ACTION_INSTALL_PACKAGE).apply {
          setDataAndType(contentUri, APK_MIME_TYPE)
          putExtra(android.content.Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
          addFlags(flags)
        }
        context.startActivity(fallbackInstallIntent)
        true
      } catch (_: Exception) {
        android.widget.Toast.makeText(
          context,
          "No package installer found to install ${file.name}",
          android.widget.Toast.LENGTH_SHORT,
        ).show()
        false
      }
    } catch (_: Exception) {
      android.widget.Toast.makeText(
        context,
        "Could not install ${file.name}",
        android.widget.Toast.LENGTH_SHORT,
      ).show()
      false
    }
  }

  /**
   * Resolves the MIME type to use when launching an `ACTION_VIEW` intent for [file].
   * When [chooseApp] is true and the resolved MIME type is generic (`application/octet-stream`),
   * returns a wildcard MIME type so that the system app chooser presents all available handler apps.
   */
  fun resolveOpenMimeType(file: File, chooseApp: Boolean = false): String {
    val mime = getMimeType(file)
    return if (chooseApp && mime == "application/octet-stream") "*/*" else mime
  }

  /**
   * Opens [file] using an Android `ACTION_VIEW` intent backed by `FileProvider`.
   * When [file] is an APK and [chooseApp] is `false`, checks whether Toolbox has permission to
   * install applications: if not, brings the user to the system setting to enable it; if enabled,
   * launches the system package installer for the APK.
   * When [chooseApp] is `false` for non-APK files, opens the file directly with the default app (or system resolver).
   * When [chooseApp] is `true`, wraps the intent in `Intent.createChooser` so the user can choose
   * a specific app to open the file with.
   */
  fun openFile(
    context: android.content.Context,
    file: File,
    chooseApp: Boolean = false,
    unknownSourcesSettingsLauncher: ((android.content.Intent) -> Unit)? = null,
  ): Boolean {
    if (file.isDirectory || !file.exists()) return false
    if (isApkFile(file) && !chooseApp) {
      return installApk(
        context = context,
        file = file,
        settingsLauncher = unknownSourcesSettingsLauncher,
      )
    }
    return try {
      val contentUri = androidx.core.content.FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
      )
      val mime = resolveOpenMimeType(file, chooseApp)
      val baseFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
        if (context !is android.app.Activity) android.content.Intent.FLAG_ACTIVITY_NEW_TASK else 0

      val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, mime)
        addFlags(baseFlags)
      }

      if (chooseApp) {
        val chooserIntent = android.content.Intent.createChooser(
          viewIntent,
          "Open ${file.name} with",
        ).apply {
          if (context !is android.app.Activity) {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        }
        context.startActivity(chooserIntent)
        true
      } else {
        try {
          context.startActivity(viewIntent)
          true
        } catch (_: android.content.ActivityNotFoundException) {
          val fallbackIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "*/*")
            addFlags(baseFlags)
          }
          val chooserIntent = android.content.Intent.createChooser(
            fallbackIntent,
            "Open ${file.name} with",
          ).apply {
            if (context !is android.app.Activity) {
              addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          }
          context.startActivity(chooserIntent)
          true
        }
      }
    } catch (e: Exception) {
      android.widget.Toast.makeText(
        context,
        "No app found to open ${file.name}",
        android.widget.Toast.LENGTH_SHORT,
      ).show()
      false
    }
  }

  const val FILES_PREFS_NAME = "files_tool_preferences"
  private const val PREF_KEY_DEFAULT_SORT_GROUP = "default_sort_group"
  private const val PREF_PREFIX_FOLDER_SORT_GROUP = "folder_sort_group_"

  private var inMemoryDefaultSortGroupConfig = FolderSortGroupConfig()
  private val inMemoryFolderSortGroupMap = mutableMapOf<String, FolderSortGroupConfig>()

  /**
   * Serializes a [FolderSortGroupConfig] into `"GROUP:SORT"` format.
   */
  fun serializeSortGroupConfig(config: FolderSortGroupConfig): String {
    return "${config.groupOption.name}:${config.sortOrder.name}"
  }

  /**
   * Parses a `"GROUP:SORT"` string into a [FolderSortGroupConfig], or returns null if invalid.
   */
  fun parseSortGroupConfig(raw: String?): FolderSortGroupConfig? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.split(":")
    if (parts.size != 2) return null
    return try {
      val group = FileGroupOption.valueOf(parts[0].trim())
      val sort = FileSortOrder.valueOf(parts[1].trim())
      FolderSortGroupConfig(groupOption = group, sortOrder = sort)
    } catch (_: IllegalArgumentException) {
      null
    }
  }

  /**
   * Returns the global/default [FolderSortGroupConfig] used for folders without a custom override.
   */
  fun getDefaultSortGroupConfig(context: android.content.Context? = null): FolderSortGroupConfig {
    if (context == null) return inMemoryDefaultSortGroupConfig
    return try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      parseSortGroupConfig(prefs.getString(PREF_KEY_DEFAULT_SORT_GROUP, null))
        ?: inMemoryDefaultSortGroupConfig
    } catch (_: Throwable) {
      inMemoryDefaultSortGroupConfig
    }
  }

  /**
   * Persists the global/default [FolderSortGroupConfig] used for folders without a custom override.
   */
  fun setDefaultSortGroupConfig(
    context: android.content.Context? = null,
    config: FolderSortGroupConfig,
  ) {
    inMemoryDefaultSortGroupConfig = config
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      prefs.edit().putString(PREF_KEY_DEFAULT_SORT_GROUP, serializeSortGroupConfig(config)).apply()
    } catch (e: Throwable) { ToolboxLogger.w("FileManagerEngine", "Suppressed Throwable", e) }
  }

  private const val PREF_KEY_GRID_COLUMNS_PER_ROW = "files_grid_columns_per_row"
  private var inMemoryGridColumnsPerRow: Int = DEFAULT_FILES_GRID_COLUMNS

  fun coerceGridColumnsPerRow(columns: Int): Int {
    return columns.coerceIn(MIN_FILES_GRID_COLUMNS, MAX_FILES_GRID_COLUMNS)
  }

  fun shouldShowGridItemInfo(columns: Int): Boolean {
    return coerceGridColumnsPerRow(columns) < FILES_GRID_HIDE_INFO_MIN_COLUMNS
  }

  fun getGridColumnsPerRow(context: android.content.Context? = null): Int {
    if (context == null) return inMemoryGridColumnsPerRow
    return try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      coerceGridColumnsPerRow(prefs.getInt(PREF_KEY_GRID_COLUMNS_PER_ROW, inMemoryGridColumnsPerRow))
    } catch (_: Throwable) {
      inMemoryGridColumnsPerRow
    }
  }

  fun setGridColumnsPerRow(
    context: android.content.Context? = null,
    columns: Int,
  ) {
    val coerced = coerceGridColumnsPerRow(columns)
    inMemoryGridColumnsPerRow = coerced
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      prefs.edit().putInt(PREF_KEY_GRID_COLUMNS_PER_ROW, coerced).apply()
    } catch (e: Throwable) { ToolboxLogger.w("FileManagerEngine", "Suppressed Throwable", e) }
  }

  /**
   * Returns the saved [FolderSortGroupConfig] for [directory], or null if none is saved for that folder.
   */
  fun getFolderSortGroupConfig(
    context: android.content.Context? = null,
    directory: File,
  ): FolderSortGroupConfig? {
    val pathKey = directory.absolutePath
    if (context == null) return inMemoryFolderSortGroupMap[pathKey]
    return try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      parseSortGroupConfig(prefs.getString(PREF_PREFIX_FOLDER_SORT_GROUP + pathKey, null))
        ?: inMemoryFolderSortGroupMap[pathKey]
    } catch (_: Throwable) {
      inMemoryFolderSortGroupMap[pathKey]
    }
  }

  /**
   * Returns whether [directory] has a saved folder-specific sort/group configuration.
   */
  fun hasFolderSortGroupConfig(
    context: android.content.Context? = null,
    directory: File,
  ): Boolean {
    return getFolderSortGroupConfig(context, directory) != null
  }

  /**
   * Saves a folder-specific [FolderSortGroupConfig] for [directory].
   */
  fun setFolderSortGroupConfig(
    context: android.content.Context? = null,
    directory: File,
    config: FolderSortGroupConfig,
  ) {
    val pathKey = directory.absolutePath
    inMemoryFolderSortGroupMap[pathKey] = config
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      prefs.edit()
        .putString(PREF_PREFIX_FOLDER_SORT_GROUP + pathKey, serializeSortGroupConfig(config))
        .apply()
    } catch (e: Throwable) { ToolboxLogger.w("FileManagerEngine", "Suppressed Throwable", e) }
  }

  /**
   * Removes any saved folder-specific [FolderSortGroupConfig] for [directory].
   */
  fun removeFolderSortGroupConfig(
    context: android.content.Context? = null,
    directory: File,
  ) {
    val pathKey = directory.absolutePath
    inMemoryFolderSortGroupMap.remove(pathKey)
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      prefs.edit().remove(PREF_PREFIX_FOLDER_SORT_GROUP + pathKey).apply()
    } catch (e: Throwable) { ToolboxLogger.w("FileManagerEngine", "Suppressed Throwable", e) }
  }

  /**
   * Resolves the active [FolderSortGroupConfig] for [directory] along with a boolean flag
   * indicating whether the configuration is specifically saved for [directory].
   */
  fun resolveSortGroupConfig(
    context: android.content.Context? = null,
    directory: File,
  ): Pair<FolderSortGroupConfig, Boolean> {
    val folderSpecific = getFolderSortGroupConfig(context, directory)
    return if (folderSpecific != null) {
      folderSpecific to true
    } else {
      getDefaultSortGroupConfig(context) to false
    }
  }

  /**
   * Clears all in-memory and persisted folder sort/group configurations and resets the default.
   */
  fun clearAllSortGroupConfigs(context: android.content.Context? = null) {
    inMemoryDefaultSortGroupConfig = FolderSortGroupConfig()
    inMemoryFolderSortGroupMap.clear()
    if (context == null) return
    try {
      val prefs = context.getSharedPreferences(FILES_PREFS_NAME, android.content.Context.MODE_PRIVATE)
      prefs.edit().clear().apply()
    } catch (e: Throwable) { ToolboxLogger.w("FileManagerEngine", "Suppressed Throwable", e) }
  }

  /**
   * Returns (and creates if missing) the sample PNG image inside `<samplesRoot>/Images/sample_image.png`.
   */
  fun getOrCreateSampleImageFile(
    context: android.content.Context? = null,
    samplesRoot: File = getSamplesDirectory(context),
  ): File {
    val imagesDir = File(samplesRoot, "Images").apply { mkdirs() }
    val targetFile = File(imagesDir, "sample_image.png")
    if (targetFile.exists() && targetFile.length() > 64L) {
      return targetFile
    }
    try {
      val bmp = BitmapOperations.createSampleBitmap()
      java.io.FileOutputStream(targetFile).use { out ->
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
      }
    } catch (e: Throwable) { ToolboxLogger.w("FileManagerEngine", "Suppressed Throwable", e) }
    if (!targetFile.exists() || targetFile.length() == 0L) {
      GalleryEngine.writeSolidColorPng(
        outputFile = targetFile,
        red = 0x8E,
        green = 0x66,
        blue = 0xA6,
        width = 128,
        height = 128,
      )
    }
    return targetFile
  }

  /**
   * Returns (and creates if missing) the sample WAV audio clip inside `<samplesRoot>/Audio/sample_chord_arpeggio.wav`.
   */
  fun getOrCreateSampleAudioFile(
    context: android.content.Context? = null,
    samplesRoot: File = getSamplesDirectory(context),
  ): File {
    val audioDir = File(samplesRoot, "Audio").apply { mkdirs() }
    val targetFile = File(audioDir, "sample_chord_arpeggio.wav")
    if (targetFile.exists() && targetFile.length() > 44L) {
      return targetFile
    }
    val buffer = AudioEditorEngine.createSampleAudioBuffer()
    AudioEditorEngine.writeWavFile(buffer, targetFile)
    return targetFile
  }

  /**
   * Returns (and creates if missing) a playable sample music track inside `<samplesRoot>/Music/<Artist> - <Title>.wav`.
   */
  fun getOrCreateSampleMusicFile(
    track: MusicTrack,
    context: android.content.Context? = null,
    samplesRoot: File = getSamplesDirectory(context),
  ): File {
    val musicDir = File(samplesRoot, "Music").apply { mkdirs() }
    val fileName = "${track.artist} - ${track.title}.wav"
    return MusicPlayerEngine.ensurePlayableSampleWavFile(
      cacheDir = musicDir,
      track = track,
      targetDir = musicDir,
      fileName = fileName,
    )
  }

  /**
   * Returns (and creates if missing) the sample PDF document inside `<samplesRoot>/Documents/sample_document.pdf`.
   */
  fun getOrCreateSamplePdfFile(
    context: android.content.Context? = null,
    samplesRoot: File = getSamplesDirectory(context),
  ): File {
    val docsDir = File(samplesRoot, "Documents").apply { mkdirs() }
    val targetFile = File(docsDir, "sample_document.pdf")
    if (targetFile.exists() && targetFile.length() > 32L) {
      return targetFile
    }
    try {
      DocumentViewerEngine.generateSamplePdfFile(targetFile)
    } catch (e: Throwable) { ToolboxLogger.w("FileManagerEngine", "Suppressed Throwable", e) }
    if (!targetFile.exists() || targetFile.length() == 0L) {
      targetFile.writeText(
        """
        %PDF-1.4
        1 0 obj
        << /Type /Catalog /Pages 2 0 R >>
        endobj
        2 0 obj
        << /Type /Pages /Kids [3 0 R] /Count 1 >>
        endobj
        3 0 obj
        << /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] >>
        endobj
        trailer
        << /Root 1 0 R >>
        %%EOF
        """.trimIndent()
      )
    }
    return targetFile
  }

  /**
   * Returns (and creates if missing) the sample ZIP archive inside `<samplesRoot>/Archives/sample_project_bundle.zip`.
   */
  fun getOrCreateSampleArchiveFile(
    context: android.content.Context? = null,
    samplesRoot: File = getSamplesDirectory(context),
  ): File {
    val archivesDir = File(samplesRoot, "Archives").apply { mkdirs() }
    val targetFile = File(archivesDir, "sample_project_bundle.zip")
    if (targetFile.exists() && targetFile.length() > 64L) {
      return targetFile
    }
    return ArchiveEngine.generateSampleArchive(archivesDir, "sample_project_bundle.zip")
  }

  /**
   * Returns the target file path for the sample MP4 video inside `<samplesRoot>/Videos/sample_clip.mp4`.
   */
  fun getSampleVideoFile(
    context: android.content.Context? = null,
    samplesRoot: File = getSamplesDirectory(context),
  ): File {
    val videosDir = File(samplesRoot, "Videos").apply { mkdirs() }
    return File(videosDir, "sample_clip.mp4")
  }

  /**
   * Seeds default sample files and directories in [baseDir], organizing all sample files across
   * the app into categorized subfolders (`Documents/`, `Notes/`, `Images/`, `Audio/`, `Music/`,
   * `Videos/`, and `Archives/`).
   */
  fun populateDefaultSampleFiles(
    baseDir: File,
    context: android.content.Context? = null,
  ) {
    if (!baseDir.exists()) baseDir.mkdirs()

    val welcomeFile = File(baseDir, "Welcome.txt")
    if (!welcomeFile.exists()) {
      welcomeFile.writeText(
        """
        Welcome to the Toolbox Samples Folder!
        ======================================
        
        All sample files across Toolbox are organized here:
        - Documents/  — Sample PDF document, Markdown notes, and JSON config
        - Notes/      — Sample plain-text checklists
        - Images/     — Sample PNG artwork for Image Editor & Converter
        - Videos/     — Sample MP4 clip for Video Editor
        - Audio/      — Sample WAV chord arpeggio for Audio Editor
        - Music/      — Sample synthesized music tracks for Music Player
        - Archives/   — Sample ZIP project bundle for Archive
        
        Tap any file or open its context menu to preview, edit, or convert it!
        """.trimIndent()
      )
    }

    val docsDir = File(baseDir, "Documents").apply { mkdirs() }
    val quickNotesFile = File(docsDir, "QuickNotes.md")
    if (!quickNotesFile.exists()) {
      quickNotesFile.writeText(
        """
        # Quick Notes
        
        - [x] Integrate Files tool into Toolbox
        - [x] Support text viewing and editing
        - [x] Add image preview and MD5 calculation
        - [x] Centralize all app samples into the Samples folder
        """.trimIndent()
      )
    }
    val configFile = File(docsDir, "Config.json")
    if (!configFile.exists()) {
      configFile.writeText(
        """
        {
          "appName": "Toolbox",
          "version": "1.0",
          "features": ["Calculator", "Unit Converter", "Dice Roller", "Files"]
        }
        """.trimIndent()
      )
    }
    getOrCreateSamplePdfFile(context = context, samplesRoot = baseDir)

    val notesDir = File(baseDir, "Notes").apply { mkdirs() }
    val shoppingListFile = File(notesDir, "ShoppingList.txt")
    if (!shoppingListFile.exists()) {
      shoppingListFile.writeText(
        """
        - Apples
        - Coffee beans
        - Notebook
        - USB-C cable
        """.trimIndent()
      )
    }

    getOrCreateSampleImageFile(context = context, samplesRoot = baseDir)
    getOrCreateSampleAudioFile(context = context, samplesRoot = baseDir)
    getOrCreateSampleArchiveFile(context = context, samplesRoot = baseDir)
    File(baseDir, "Videos").mkdirs()

    val musicDir = File(baseDir, "Music").apply { mkdirs() }
    MusicPlayerEngine.DEFAULT_SAMPLE_TRACKS.forEach { track ->
      getOrCreateSampleMusicFile(track = track, context = context, samplesRoot = baseDir)
    }
  }

  // =========================================================================
  // Cross-Tool Unifier Helpers (Notes, To-Do List, Colors & Bulk Share)
  // =========================================================================

  private val CHECKBOX_LINE_REGEX = Regex("""^\s*(?:[-*•]|\d+\.)?\s*\[([ xX])]\s*(.+)$""")
  private val TEXT_CHECKED_LINE_REGEX = Regex("""^\s*\+\s+(.+)$""")
  private val BULLET_LINE_REGEX = Regex("""^\s*(?:[-*•]|\d+\.)\s+(.+)$""")

  /**
   * Parses a text/markdown/`.text` [file] into a [NoteItem] suitable for saving in the Notes tool.
   * - Extracts a `# Heading` title if present; otherwise uses the filename without extension.
   * - Automatically converts `.text` checklists (`- item` / `+ item`) and Markdown checklists
   *   (`- [ ]` / `- [x]`) into a checklist [NoteItem].
   * - Tags the imported note with the `"Files"` label.
   */
  fun parseFileToNoteItem(
    file: File,
    nowMs: Long = System.currentTimeMillis(),
  ): NoteItem? {
    if (!file.exists() || !file.isFile) return null
    val rawContent = readTextContent(file) ?: return null
    val lines = rawContent.lines()

    val firstNonBlankIdx = lines.indexOfFirst { it.isNotBlank() }
    if (firstNonBlankIdx == -1) return null
    val lastNonBlankIdx = lines.indexOfLast { it.isNotBlank() }
    val trailingTextLabels = NotesEngine.parseLabelsFromTextLine(lines[lastNonBlankIdx])
    val contentLines = if (trailingTextLabels != null) {
      lines.subList(0, lastNonBlankIdx)
    } else {
      lines
    }
    val importedLabels = (trailingTextLabels.orEmpty() + "Files")
      .map { NotesEngine.normalizeLabelName(it) }
      .filter { it.isNotEmpty() }
      .distinct()

    val firstContentNonBlankIdx = contentLines.indexOfFirst { it.isNotBlank() }
    val defaultTitle = file.nameWithoutExtension.ifBlank { file.name }
    val title: String
    val bodyLines: List<String>

    if (firstContentNonBlankIdx >= 0 && contentLines[firstContentNonBlankIdx].trim().startsWith("# ")) {
      title = contentLines[firstContentNonBlankIdx].trim().removePrefix("# ").trim().ifBlank { defaultTitle }
      bodyLines = contentLines.drop(firstContentNonBlankIdx + 1)
    } else {
      title = defaultTitle
      bodyLines = contentLines
    }

    val isTextFile = file.extension.equals(NOTES_FILE_EXTENSION, ignoreCase = true)
    val nonBlankBody = bodyLines.map { it.trim() }.filter { it.isNotEmpty() }
    val hasCheckboxLines = nonBlankBody.any {
      CHECKBOX_LINE_REGEX.matches(it) || TEXT_CHECKED_LINE_REGEX.matches(it)
    } || (isTextFile && nonBlankBody.isNotEmpty() && nonBlankBody.all {
      BULLET_LINE_REGEX.matches(it) || TEXT_CHECKED_LINE_REGEX.matches(it)
    })
    val allChecklistCompatible = nonBlankBody.isNotEmpty() && nonBlankBody.all { line ->
      CHECKBOX_LINE_REGEX.matches(line) || TEXT_CHECKED_LINE_REGEX.matches(line) || BULLET_LINE_REGEX.matches(line)
    }

    return if (hasCheckboxLines && allChecklistCompatible) {
      val checklistItems = bodyLines.filter { it.isNotBlank() }.mapIndexed { idx, rawLine ->
        val indentLevel = NotesEngine.parseTextIndentLevel(rawLine)
        val line = rawLine.trim()
        val textCheckedMatch = TEXT_CHECKED_LINE_REGEX.matchEntire(line)
        val checkboxMatch = if (textCheckedMatch == null) CHECKBOX_LINE_REGEX.matchEntire(line) else null
        when {
          textCheckedMatch != null -> {
            NoteChecklistItem(
              id = "file_chk_${nowMs}_$idx",
              text = textCheckedMatch.groupValues[1].trim(),
              isChecked = true,
              indentLevel = indentLevel,
            )
          }
          checkboxMatch != null -> {
            val isChecked = checkboxMatch.groupValues[1].equals("x", ignoreCase = true)
            val itemText = checkboxMatch.groupValues[2].trim()
            NoteChecklistItem(
              id = "file_chk_${nowMs}_$idx",
              text = itemText,
              isChecked = isChecked,
              indentLevel = indentLevel,
            )
          }
          else -> {
            val bulletMatch = BULLET_LINE_REGEX.matchEntire(line)
            val itemText = bulletMatch?.groupValues?.get(1)?.trim() ?: line
            NoteChecklistItem(
              id = "file_chk_${nowMs}_$idx",
              text = itemText,
              isChecked = false,
              indentLevel = indentLevel,
            )
          }
        }
      }
      NoteItem(
        id = "note_from_file_${nowMs}_${file.name.hashCode()}",
        title = title,
        content = "",
        isChecklist = true,
        checklistItems = checklistItems,
        labels = importedLabels,
        createdAt = nowMs,
        updatedAt = nowMs,
      )
    } else {
      val bodyText = bodyLines.joinToString("\n").trim()
      if (title.isBlank() && bodyText.isBlank()) return null
      NoteItem(
        id = "note_from_file_${nowMs}_${file.name.hashCode()}",
        title = title,
        content = bodyText,
        isChecklist = false,
        checklistItems = emptyList(),
        labels = importedLabels,
        createdAt = nowMs,
        updatedAt = nowMs,
      )
    }
  }

  /**
   * Imports a text/markdown [file] into [repository] as a new [NoteItem] and ensures the `"Files"`
   * label (and any labels parsed from a `.text` file) are registered.
   */
  fun importFileToNotes(
    file: File,
    repository: NotesRepository,
    nowMs: Long = System.currentTimeMillis(),
  ): NoteItem? {
    val note = parseFileToNoteItem(file, nowMs) ?: return null
    val updatedNotes = NotesEngine.saveOrDiscardNote(repository.loadNotes(), note, nowMs)
    repository.saveNotes(updatedNotes)
    val existingLabels = repository.loadLabels()
    val mergedLabels = (existingLabels + note.labels)
      .map { NotesEngine.normalizeLabelName(it) }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
      .sorted()
    if (mergedLabels != existingLabels) {
      repository.saveLabels(mergedLabels)
    }
    return note
  }

  /**
   * Parses a text/markdown [file] into a [TodoItem] with [TodoSubTask] items suitable for the To Do tool.
   * - Extracts a `# Heading` title if present; otherwise uses the filename without extension.
   * - Converts checklist lines (`- [ ]`, `- [x]`), bullet lines (`- `, `* `, `• `), or multi-line
   *   lists into interactive [TodoSubTask]s.
   */
  fun parseFileToTodoItem(
    file: File,
    nowMs: Long = System.currentTimeMillis(),
  ): TodoItem? {
    if (!file.exists() || !file.isFile) return null
    val rawContent = readTextContent(file) ?: return null
    val lines = rawContent.lines()

    val firstNonBlankIdx = lines.indexOfFirst { it.isNotBlank() }
    if (firstNonBlankIdx == -1) return null
    val lastNonBlankIdx = lines.indexOfLast { it.isNotBlank() }
    val trailingTextLabels = NotesEngine.parseLabelsFromTextLine(lines[lastNonBlankIdx])
    val contentLines = if (trailingTextLabels != null) {
      lines.subList(0, lastNonBlankIdx)
    } else {
      lines
    }
    val importedLabels = (trailingTextLabels.orEmpty() + "Files")
      .map { NotesEngine.normalizeLabelName(it) }
      .filter { it.isNotEmpty() }
      .distinct()

    val firstContentNonBlankIdx = contentLines.indexOfFirst { it.isNotBlank() }
    val defaultTitle = file.nameWithoutExtension.ifBlank { file.name }
    val title: String
    val bodyLines: List<String>

    if (firstContentNonBlankIdx >= 0 && contentLines[firstContentNonBlankIdx].trim().startsWith("# ")) {
      title = contentLines[firstContentNonBlankIdx].trim().removePrefix("# ").trim().ifBlank { defaultTitle }
      bodyLines = contentLines.drop(firstContentNonBlankIdx + 1)
    } else {
      title = defaultTitle
      bodyLines = contentLines
    }

    val nonBlankBody = bodyLines.map { it.trim() }.filter { it.isNotEmpty() }
    if (title.isBlank() && nonBlankBody.isEmpty()) return null

    val hasStructuredList = nonBlankBody.any {
      CHECKBOX_LINE_REGEX.matches(it) || TEXT_CHECKED_LINE_REGEX.matches(it) || BULLET_LINE_REGEX.matches(it)
    }

    val subtasks: List<TodoSubTask>
    val notes: String

    if (hasStructuredList || nonBlankBody.size > 1) {
      val hasNestedTextLines = bodyLines.any { rawLine ->
        val leadingSpaces = rawLine.takeWhile { it == ' ' || it == '\t' }.replace("\t", "  ").length
        leadingSpaces >= 2 && (rawLine.trimStart().startsWith("- ") || rawLine.trimStart().startsWith("+ "))
      }
      if (hasNestedTextLines) {
        val parsed = TodoListEngine.parseTaskFromText(
          rawText = "# ${title.ifBlank { "Imported Task" }}\n\n${bodyLines.joinToString("\n")}",
          id = "todo_from_file_${nowMs}_${file.name.hashCode()}",
          nowMs = nowMs,
        )
        subtasks = parsed.subtasks
      } else {
        subtasks = nonBlankBody.mapIndexedNotNull { idx, line ->
          val cleanLine = line.removePrefix("#").trim()
          if (cleanLine.isEmpty()) return@mapIndexedNotNull null
          val textCheckedMatch = TEXT_CHECKED_LINE_REGEX.matchEntire(line)
          val checkboxMatch = if (textCheckedMatch == null) CHECKBOX_LINE_REGEX.matchEntire(line) else null
          when {
            textCheckedMatch != null -> {
              TodoSubTask(
                id = "todo_sub_${nowMs}_$idx",
                title = textCheckedMatch.groupValues[1].trim(),
                isCompleted = true,
              )
            }
            checkboxMatch != null -> {
              TodoSubTask(
                id = "todo_sub_${nowMs}_$idx",
                title = checkboxMatch.groupValues[2].trim(),
                isCompleted = checkboxMatch.groupValues[1].equals("x", ignoreCase = true),
              )
            }
            else -> {
              val bulletMatch = BULLET_LINE_REGEX.matchEntire(line)
              val itemText = bulletMatch?.groupValues?.get(1)?.trim() ?: line
              TodoSubTask(
                id = "todo_sub_${nowMs}_$idx",
                title = itemText,
                isCompleted = false,
              )
            }
          }
        }
      }
      notes = "Imported from ${file.name}"
    } else if (nonBlankBody.size == 1) {
      subtasks = emptyList()
      notes = nonBlankBody.first()
    } else {
      subtasks = emptyList()
      notes = "Imported from ${file.name}"
    }

    return TodoItem(
      id = "todo_from_file_${nowMs}_${file.name.hashCode()}",
      title = title.ifBlank { "Imported Task" },
      notes = notes,
      subtasks = subtasks,
      createdAt = nowMs,
    )
  }

  /**
   * Imports a text/markdown [file] into [repository] as a new [TodoItem].
   */
  fun importFileToTodoList(
    file: File,
    repository: TodoListRepository,
    nowMs: Long = System.currentTimeMillis(),
  ): TodoItem? {
    val todo = parseFileToTodoItem(file, nowMs) ?: return null
    val existing = repository.loadTasks()
    repository.saveTasks(listOf(todo) + existing)
    return todo
  }

  /**
   * Extracts the dominant `#RRGGBB` hex color from an image [file] for opening in the Colors tool.
   * Uses Android [android.graphics.BitmapFactory] + [MusicPlayerEngine.extractPaletteFromBitmap]
   * at runtime, with a pure-JVM PNG `IDAT` scanline inflater fallback so unit tests and headless
   * environments work identically.
   */
  fun extractDominantColorHex(file: File): String? {
    if (!file.exists() || !file.isFile || !isImageFile(file)) return null

    // 1. Try Android BitmapFactory + MusicPlayerEngine palette extractor
    val bitmap = try {
      val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
      android.graphics.BitmapFactory.decodeFile(file.absolutePath, bounds)
      var sampleSize = 1
      val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
      while (maxDim / sampleSize > 256) {
        sampleSize *= 2
      }
      val opts = android.graphics.BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
      }
      android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)
    } catch (_: Throwable) {
      null
    }

    if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
      return MusicPlayerEngine.extractPaletteFromBitmap(bitmap).dominantHex
    }

    // 2. Pure-JVM fallback: parse PNG IHDR + IDAT scanline bytes
    extractColorHexFromPngBytes(file)?.let { return it }

    return null
  }

  private fun extractColorHexFromPngBytes(file: File): String? {
    if (file.length() < 33L) return null
    return try {
      val bytes = file.readBytes()
      val pngSig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
      for (i in pngSig.indices) {
        if (bytes[i] != pngSig[i]) return null
      }
      var offset = 8
      var width = 0
      var height = 0
      var colorType = 2
      val idatStream = java.io.ByteArrayOutputStream()

      while (offset + 8 <= bytes.size) {
        val length = java.nio.ByteBuffer.wrap(bytes, offset, 4).int
        val type = String(bytes, offset + 4, 4, Charsets.US_ASCII)
        val dataStart = offset + 8
        if (length < 0 || dataStart + length > bytes.size) break
        when (type) {
          "IHDR" -> {
            if (length >= 10) {
              val buf = java.nio.ByteBuffer.wrap(bytes, dataStart, length)
              width = buf.int
              height = buf.int
              buf.get() // bit depth
              colorType = buf.get().toInt() and 0xFF
            }
          }
          "IDAT" -> {
            if (length > 0) {
              idatStream.write(bytes, dataStart, length)
            }
          }
          "IEND" -> break
        }
        offset = dataStart + length + 4
      }

      val compressed = idatStream.toByteArray()
      if (compressed.isEmpty() || width <= 0 || height <= 0) return null

      val channels = when (colorType) {
        2 -> 3 // RGB
        6 -> 4 // RGBA
        else -> return null
      }
      val inflater = java.util.zip.Inflater()
      inflater.setInput(compressed)
      val rowBytes = 1 + width * channels
      val outBuf = ByteArray(rowBytes)
      val count = inflater.inflate(outBuf)
      inflater.end()
      if (count >= 1 + channels) {
        val r = outBuf[1].toInt() and 0xFF
        val g = outBuf[2].toInt() and 0xFF
        val b = outBuf[3].toInt() and 0xFF
        String.format(Locale.US, "#%02X%02X%02X", r, g, b)
      } else {
        null
      }
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Collects all regular files from [items] (expanding directories recursively up to [maxDepth])
   * for bulk sharing via `Intent.ACTION_SEND_MULTIPLE`.
   */
  fun collectShareableFiles(
    items: List<File>,
    maxDepth: Int = 6,
  ): List<File> {
    val result = LinkedHashMap<String, File>()
    val visitedDirs = HashSet<String>()

    fun scan(current: File, depth: Int) {
      if (depth > maxDepth || !current.exists()) return
      if (current.name.startsWith(".")) return
      if (depth > 0 && isSymbolicLinkSafe(current)) return
      if (current.isFile) {
        result.putIfAbsent(current.absolutePath, current)
      } else if (current.isDirectory) {
        if (!visitedDirs.add(resolveSafeCanonicalPath(current))) return
        val children = try {
          current.listFiles()
        } catch (_: Throwable) {
          null
        } ?: return
        children
          .sortedBy { it.name.lowercase(Locale.ROOT) }
          .forEach { child -> scan(child, depth + 1) }
      }
    }

    items.forEach { scan(it, 0) }
    return result.values.toList()
  }
}
