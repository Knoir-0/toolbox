package dev.knoir.toolbox.ui.main

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import dev.knoir.toolbox.ui.tools.AudioRecorderWidgets
import dev.knoir.toolbox.ui.tools.BackgroundTextureWidgets
import dev.knoir.toolbox.ui.tools.CalendarWidgets
import dev.knoir.toolbox.ui.tools.CameraWidgets
import dev.knoir.toolbox.ui.tools.DiceRollerWidgets
import dev.knoir.toolbox.ui.tools.ElementsWidgets
import dev.knoir.toolbox.ui.tools.GoodWidgets
import dev.knoir.toolbox.ui.tools.GuitarTunerWidgets
import dev.knoir.toolbox.ui.tools.GuitarTuningPreset
import dev.knoir.toolbox.ui.tools.MusicPlayerWidgets
import dev.knoir.toolbox.ui.tools.NotesWidgets
import dev.knoir.toolbox.ui.tools.PlantScheduleWidgets
import dev.knoir.toolbox.ui.tools.RecipeBookWidgets
import dev.knoir.toolbox.ui.tools.ScreenRecorderWidgets
import dev.knoir.toolbox.ui.tools.StarsWidgets
import dev.knoir.toolbox.ui.tools.TodoListWidgets
import dev.knoir.toolbox.ui.tools.TodoWidgetPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.WeakHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * Represents each Android permission (or permission group) declared and used by Toolbox,
 * along with its human-readable metadata and the [Tool]s that use it.
 */
enum class AppPermission(
  val title: String,
  val manifestPermission: String,
  val manifestPermissions: List<String>,
  val description: String,
  val toolsUsingPermission: List<Tool>,
) {
  CAMERA(
    title = "Camera",
    manifestPermission = "android.permission.CAMERA",
    manifestPermissions = listOf("android.permission.CAMERA"),
    description = "Capture photos, record video, sample live camera colors, and overlay Night Sky constellations",
    toolsUsingPermission = listOf(
      Tool.CAMERA,
      Tool.COLOR_PICKER,
      Tool.STARS,
    ),
  ),
  RECORD_AUDIO(
    title = "Microphone",
    manifestPermission = "android.permission.RECORD_AUDIO",
    manifestPermissions = listOf("android.permission.RECORD_AUDIO"),
    description = "Record voice memos, video audio, guitar pitch, and sound pressure levels",
    toolsUsingPermission = listOf(
      Tool.AUDIO_RECORDER,
      Tool.CAMERA,
      Tool.SCREEN_RECORDER,
      Tool.GUITAR_TUNER,
      Tool.DECIBEL_METER,
    ),
  ),
  CALENDAR(
    title = "Calendar",
    manifestPermission = "android.permission.READ_CALENDAR",
    manifestPermissions = listOf(
      "android.permission.READ_CALENDAR",
      "android.permission.WRITE_CALENDAR",
    ),
    description = "Read, filter, create, edit, and delete events across synced and local device calendars",
    toolsUsingPermission = listOf(
      Tool.CALENDAR,
      Tool.SEARCH,
    ),
  ),
  STORAGE(
    title = "Files & Storage",
    manifestPermission = "android.permission.MANAGE_EXTERNAL_STORAGE",
    manifestPermissions = listOf(
      "android.permission.MANAGE_EXTERNAL_STORAGE",
      "android.permission.READ_EXTERNAL_STORAGE",
      "android.permission.WRITE_EXTERNAL_STORAGE",
    ),
    description = "Browse and manage all device files in the Files tool, and unlock the /Download folder in Gallery, Audio Recorder, and Music Player",
    toolsUsingPermission = listOf(
      Tool.FILES,
      Tool.GALLERY,
      Tool.AUDIO_RECORDER,
      Tool.MUSIC,
    ),
  ),
  BLUETOOTH(
    title = "Bluetooth & Nearby Devices",
    manifestPermission = "android.permission.BLUETOOTH_CONNECT",
    manifestPermissions = listOf(
      "android.permission.BLUETOOTH_CONNECT",
      "android.permission.BLUETOOTH_SCAN",
      "android.permission.BLUETOOTH_ADVERTISE",
      "android.permission.BLUETOOTH",
      "android.permission.BLUETOOTH_ADMIN",
      "android.permission.ACCESS_FINE_LOCATION",
    ),
    description = "Discover, pair, and connect to Bluetooth HID remotes, gamepads, and OBD2 scanners",
    toolsUsingPermission = listOf(
      Tool.BLUETOOTH_REMOTE,
      Tool.BLUETOOTH_GAMEPAD,
      Tool.OBD2_SCANNER,
      Tool.MUSIC,
    ),
  ),
  POST_NOTIFICATIONS(
    title = "Notifications",
    manifestPermission = "android.permission.POST_NOTIFICATIONS",
    manifestPermissions = listOf("android.permission.POST_NOTIFICATIONS"),
    description = "Display task reminders, calendar event alerts, screen recording & widget guitar tuner status, media playback controls, and ongoing background processing progress",
    toolsUsingPermission = listOf(
      Tool.TODO_LIST,
      Tool.CALENDAR,
      Tool.MUSIC,
      Tool.GALLERY,
      Tool.FILE_CONVERTER,
      Tool.VIDEO_EDITOR,
      Tool.AUDIO_EDITOR,
      Tool.ARCHIVE,
      Tool.SCREEN_RECORDER,
      Tool.GUITAR_TUNER,
    ),
  ),
  SCHEDULE_EXACT_ALARM(
    title = "Exact Alarms",
    manifestPermission = "android.permission.SCHEDULE_EXACT_ALARM",
    manifestPermissions = listOf(
      "android.permission.SCHEDULE_EXACT_ALARM",
      "android.permission.USE_EXACT_ALARM",
    ),
    description = "Schedule exact-time reminders for tasks and calendar events",
    toolsUsingPermission = listOf(
      Tool.TODO_LIST,
      Tool.CALENDAR,
    ),
  ),
  NOTIFICATION_LISTENER(
    title = "System Media Access",
    manifestPermission = "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
    manifestPermissions = listOf("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"),
    description = "Observe active Android system media player sessions for dynamic theme colors",
    toolsUsingPermission = listOf(
      Tool.SETTINGS,
      Tool.MUSIC,
    ),
  ),
  VIBRATE(
    title = "Vibration & Haptics",
    manifestPermission = "android.permission.VIBRATE",
    manifestPermissions = listOf("android.permission.VIBRATE"),
    description = "Provide haptic feedback for metronome beats, dice rolls, controllers, and alerts",
    toolsUsingPermission = listOf(
      Tool.METRONOME,
      Tool.DICE_ROLLER,
      Tool.BLUETOOTH_REMOTE,
      Tool.BLUETOOTH_GAMEPAD,
      Tool.TODO_LIST,
      Tool.CALENDAR,
    ),
  ),
  RECEIVE_BOOT_COMPLETED(
    title = "Run at Startup",
    manifestPermission = "android.permission.RECEIVE_BOOT_COMPLETED",
    manifestPermissions = listOf("android.permission.RECEIVE_BOOT_COMPLETED"),
    description = "Reschedule active task and calendar event reminders automatically after device reboot",
    toolsUsingPermission = listOf(
      Tool.TODO_LIST,
      Tool.CALENDAR,
    ),
  );

  companion object {
    fun permissionsForTool(tool: Tool): List<AppPermission> =
      entries.filter { tool in it.toolsUsingPermission }
  }
}

/**
 * Formats a permission usage timestamp (`lastUsedTimestampMs`) in `yyyy-MM-dd HH:mm` format,
 * or `"Never"` if `<= 0L`.
 */
fun formatPermissionUsageTimestamp(timestampMs: Long): String {
  if (timestampMs <= 0L) return "Never"
  val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
  return sdf.format(Date(timestampMs))
}

/**
 * Tracks how many times a specific [Tool] has used a given [AppPermission] and the last
 * timestamp (`lastUsedTimestampMs`) when it was used.
 */
data class PermissionToolUsageStat(
  val permission: AppPermission,
  val tool: Tool,
  val useCount: Int = 0,
  val lastUsedTimestampMs: Long = 0L,
) {
  val hasBeenUsed: Boolean
    get() = useCount > 0 && lastUsedTimestampMs > 0L

  val lastUsedFormatted: String
    get() = formatPermissionUsageTimestamp(lastUsedTimestampMs)
}

/**
 * Formats an error log timestamp (`timestampMs`) in `yyyy-MM-dd HH:mm:ss` format,
 * or `"Unknown"` if `<= 0L`.
 */
fun formatErrorLogTimestamp(timestampMs: Long): String {
  if (timestampMs <= 0L) return "Unknown"
  val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
  return sdf.format(Date(timestampMs))
}

/**
 * Represents a single recorded application or tool error in the Toolbox error log.
 * Up to [MAX_ERROR_LOG_ENTRIES] (100) recent errors are retained.
 */
data class ErrorLogEntry(
  val id: String = UUID.randomUUID().toString(),
  val timestampMs: Long = System.currentTimeMillis(),
  val message: String,
  val source: String = "Toolbox",
  val details: String = "",
) {
  val formattedTimestamp: String
    get() = formatErrorLogTimestamp(timestampMs)

  fun toFormattedText(): String = buildString {
    append("[$formattedTimestamp] [$source] $message")
    if (details.isNotBlank()) {
      append("\n")
      append(details.trim())
    }
  }

  fun toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("timestamp_ms", timestampMs)
    put("message", message)
    put("source", source)
    put("details", details)
  }

  companion object {
    fun fromJson(json: JSONObject): ErrorLogEntry {
      return ErrorLogEntry(
        id = json.optString("id", "").ifBlank { UUID.randomUUID().toString() },
        timestampMs = json.optLong("timestamp_ms", 0L),
        message = json.optString("message", ""),
        source = json.optString("source", "Toolbox").ifBlank { "Toolbox" },
        details = json.optString("details", ""),
      )
    }

    fun fromThrowable(
      throwable: Throwable,
      source: String = "Toolbox",
      customMessage: String? = null,
      timestampMs: Long = System.currentTimeMillis(),
    ): ErrorLogEntry {
      val msg = customMessage?.takeIf { it.isNotBlank() }
        ?: throwable.message?.takeIf { it.isNotBlank() }
        ?: throwable::class.java.simpleName.ifBlank { "Unexpected error" }
      val stackSummary = throwable.stackTraceToString().lineSequence().take(12).joinToString("\n")
      return ErrorLogEntry(
        timestampMs = timestampMs,
        message = msg,
        source = source,
        details = stackSummary,
      )
    }
  }
}

/**
 * Parses a JSON array string into a list of [ErrorLogEntry] items, keeping up to the last
 * [MAX_ERROR_LOG_ENTRIES] (100) entries.
 */
fun parseErrorLogs(rawString: String?): List<ErrorLogEntry> {
  if (rawString.isNullOrBlank()) return emptyList()
  return try {
    val array = JSONArray(rawString)
    val logs = mutableListOf<ErrorLogEntry>()
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val entry = ErrorLogEntry.fromJson(obj)
      if (entry.message.isNotBlank()) {
        logs.add(entry)
      }
    }
    logs.takeLast(MAX_ERROR_LOG_ENTRIES)
  } catch (_: Exception) {
    emptyList()
  }
}

/**
 * Serializes a list of [ErrorLogEntry] items into a JSON array string, keeping up to the last
 * [MAX_ERROR_LOG_ENTRIES] (100) entries.
 */
fun serializeErrorLogs(logs: List<ErrorLogEntry>): String {
  val trimmed = logs.takeLast(MAX_ERROR_LOG_ENTRIES)
  val array = JSONArray()
  trimmed.forEach { entry ->
    array.put(entry.toJson())
  }
  return array.toString()
}


/**
 * Global helper for recording errors across the application while keeping up to the last
 * [MAX_ERROR_LOG_ENTRIES] (100) errors.
 */
object ErrorLogManager {
  fun logError(
    message: String,
    source: String = "Toolbox",
    details: String = "",
    timestampMs: Long = System.currentTimeMillis(),
    context: Context? = null,
  ) {
    val entry = ErrorLogEntry(
      timestampMs = timestampMs,
      message = message,
      source = source,
      details = details,
    )
    logError(entry, context)
  }

  fun logError(
    throwable: Throwable,
    source: String = "Toolbox",
    customMessage: String? = null,
    timestampMs: Long = System.currentTimeMillis(),
    context: Context? = null,
  ) {
    val entry = ErrorLogEntry.fromThrowable(
      throwable = throwable,
      source = source,
      customMessage = customMessage,
      timestampMs = timestampMs,
    )
    logError(entry, context)
  }

  fun logError(
    entry: ErrorLogEntry,
    context: Context? = null,
  ) {
    val repo = NavigationPreferencesBridge.activeRepository
      ?: context?.let { DefaultNavigationPreferencesRepository(it.applicationContext ?: it) }
    if (repo != null) {
      repo.logError(entry)
    } else {
      NavigationPreferencesBridge.errorLogs =
        (NavigationPreferencesBridge.errorLogs + entry).takeLast(MAX_ERROR_LOG_ENTRIES)
    }
  }

  fun getErrorLogs(context: Context? = null): List<ErrorLogEntry> {
    val repo = NavigationPreferencesBridge.activeRepository
      ?: context?.let { DefaultNavigationPreferencesRepository(it.applicationContext ?: it) }
    return repo?.getErrorLogs() ?: NavigationPreferencesBridge.errorLogs
  }

  fun clearErrorLogs(context: Context? = null) {
    val repo = NavigationPreferencesBridge.activeRepository
      ?: context?.let { DefaultNavigationPreferencesRepository(it.applicationContext ?: it) }
    if (repo != null) {
      repo.clearErrorLogs()
    } else {
      NavigationPreferencesBridge.errorLogs = emptyList()
    }
  }
}

/**
 * Parses a comma-separated `PERMISSION:true/false` string into a map of [AppPermission] grant states.
 * Permissions not present in [rawString] default to `true` (granted).
 */
fun parsePermissionStates(rawString: String?): Map<AppPermission, Boolean> {
  val result = AppPermission.entries.associateWith { true }.toMutableMap()
  if (rawString.isNullOrBlank()) return result
  rawString.split(",").forEach { entry ->
    val parts = entry.split(":")
    if (parts.size == 2) {
      val permName = parts[0].trim()
      val granted = parts[1].trim().equals("true", ignoreCase = true)
      try {
        val perm = AppPermission.valueOf(permName)
        result[perm] = granted
      } catch (_: IllegalArgumentException) {}
    }
  }
  return result
}

/**
 * Serializes a map of [AppPermission] grant states into a comma-separated `PERMISSION:true/false` string.
 */
fun serializePermissionStates(states: Map<AppPermission, Boolean>): String {
  return AppPermission.entries.joinToString(",") { perm ->
    val granted = states[perm] != false
    "${perm.name}:$granted"
  }
}

/**
 * Parses a semicolon-separated `PERMISSION|TOOL|COUNT|TIMESTAMP` string into nested permission usage maps.
 */
fun parsePermissionUsage(
  rawString: String?,
): Map<AppPermission, Map<Tool, PermissionToolUsageStat>> {
  if (rawString.isNullOrBlank()) return emptyMap()
  val result = mutableMapOf<AppPermission, MutableMap<Tool, PermissionToolUsageStat>>()
  rawString.split(";").forEach { entry ->
    val parts = entry.split("|")
    if (parts.size == 4) {
      val permName = parts[0].trim()
      val toolName = parts[1].trim()
      val count = parts[2].trim().toIntOrNull() ?: 0
      val timestamp = parts[3].trim().toLongOrNull() ?: 0L
      if (count > 0) {
        try {
          val perm = AppPermission.valueOf(permName)
          val tool = Tool.valueOf(toolName)
          val toolMap = result.getOrPut(perm) { mutableMapOf() }
          toolMap[tool] = PermissionToolUsageStat(
            permission = perm,
            tool = tool,
            useCount = count,
            lastUsedTimestampMs = timestamp,
          )
        } catch (_: IllegalArgumentException) {}
      }
    }
  }
  return result
}

/**
 * Serializes nested permission usage maps into a semicolon-separated `PERMISSION|TOOL|COUNT|TIMESTAMP` string.
 */
fun serializePermissionUsage(
  stats: Map<AppPermission, Map<Tool, PermissionToolUsageStat>>,
): String {
  val entries = mutableListOf<String>()
  stats.forEach { (perm, toolMap) ->
    toolMap.forEach { (tool, stat) ->
      if (stat.useCount > 0) {
        entries.add("${perm.name}|${tool.name}|${stat.useCount}|${stat.lastUsedTimestampMs}")
      }
    }
  }
  return entries.joinToString(";")
}

