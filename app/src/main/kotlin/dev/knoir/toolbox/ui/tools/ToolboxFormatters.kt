package dev.knoir.toolbox.ui.tools

import java.io.File
import java.util.Locale

/**
 * Shared formatting utilities consolidated across Toolbox engines and screens.
 */
object ToolboxFormatters {

  /**
   * Formats a duration in milliseconds as `MM:SS` (or `H:MM:SS` when >= 1 hour).
   */
  fun formatDurationMs(durationMs: Long): String {
    val clamped = durationMs.coerceAtLeast(0L)
    val totalSeconds = clamped / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
  }

  /**
   * Formats a millisecond timestamp as an SRT subtitle timestamp (`HH:MM:SS,mmm`).
   */
  fun formatSrtTimestamp(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val hours = safeMs / 3_600_000L
    val minutes = (safeMs % 3_600_000L) / 60_000L
    val seconds = (safeMs % 60_000L) / 1_000L
    val millis = safeMs % 1_000L
    return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
  }

  /**
   * Resolves a user-friendly display path for [directory] relative to [userRoot] (e.g., `/Audio`),
   * optionally consulting [fallback] before returning [File.getAbsolutePath].
   */
  fun formatDirectoryDisplayPath(
    directory: File,
    userRoot: File = FileManagerEngine.getUserRootDirectory(),
    fallback: (File) -> String? = { null },
  ): String {
    val absPath = directory.absolutePath
    val rootPath = userRoot.absolutePath.trimEnd('/')
    if (absPath == rootPath) return "/"
    if (absPath.startsWith("$rootPath/")) {
      return absPath.removePrefix(rootPath)
    }
    fallback(directory)?.let { return it }
    return absPath
  }
}
