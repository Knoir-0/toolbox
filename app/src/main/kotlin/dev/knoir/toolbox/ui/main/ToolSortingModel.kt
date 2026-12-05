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

val DEFAULT_HIDDEN_TOOLS: Set<Tool> = setOf(
  Tool.UNIT_CONVERTER,
  Tool.DECIBEL_METER,
  Tool.ELEMENTS,
  Tool.FILE_CONVERTER,
  Tool.PDF_VIEWER,
  Tool.ARCHIVE,
  Tool.IMAGE,
  Tool.IMAGE_EDITOR,
  Tool.VIDEO_EDITOR,
  Tool.SCREEN_RECORDER,
  Tool.COLOR_PICKER,
  Tool.AUDIO_EDITOR,
  Tool.METRONOME,
  Tool.BLUETOOTH_GAMEPAD,
  Tool.OBD2_SCANNER,
  Tool.STARS,
  Tool.TERMINAL,
)


/**
 * Options for organizing tools in the Toolbox navigation panel.
 */
enum class ToolSortingOption(
  val displayName: String,
) {
  USER_CHOICE(displayName = "Manual"),
  TOOL_CATEGORIES(displayName = "Tool categories"),
  USAGE(displayName = "Usage"),
  ALPHABETICAL(displayName = "Alphabetical"),
}

/**
 * Options for ordering tools alphabetically (Ascending A-Z or Descending Z-A).
 */
enum class ToolSortOrder(
  val displayName: String,
) {
  ASCENDING(displayName = "Ascending"),
  DESCENDING(displayName = "Descending"),
}

/**
 * Options for ordering tool categories in the Toolbox navigation panel.
 */
enum class CategorySortingOption(
  val displayName: String,
) {
  MANUAL(displayName = "Manual"),
  ALPHABETICAL(displayName = "Alpha"),
  USAGE(displayName = "Usage"),
}

/**
 * Options for ordering tools within categories in the Toolbox navigation panel.
 */
enum class CategoryToolSortingOption(
  val displayName: String,
) {
  MANUAL(displayName = "Manual"),
  ALPHABETICAL(displayName = "Alpha"),
  USAGE(displayName = "Usage"),
}

/**
 * Represents a group of tools that share a common [ToolCategory].
 */
data class CategoryGroup(
  val category: ToolCategory,
  val tools: List<Tool>,
)

/**
 * Parses a comma-separated list of tool names into a list of [Tool] enums.
 *
 * Preserves the stored order, discards invalid/unknown tool names, removes duplicates,
 * appends any [Tool] entries that were not present in the saved preference,
 * and ensures that [Tool.SETTINGS] is ALWAYS the very last tool.
 */
fun parseToolOrder(rawString: String?): List<Tool> {
  val nonSettingsTools = Tool.entries.filter { it != Tool.SETTINGS }
  if (rawString.isNullOrBlank()) {
    return nonSettingsTools + Tool.SETTINGS
  }
  val names = rawString.split(",").map { it.trim() }.filter { it.isNotEmpty() }
  val savedTools = names.mapNotNull { name ->
    try {
      Tool.valueOf(name)
    } catch (_: IllegalArgumentException) {
      null
    }
  }.filter { it != Tool.SETTINGS }.distinct()

  val missingTools = nonSettingsTools.filter { it !in savedTools }
  return savedTools + missingTools + Tool.SETTINGS
}

/**
 * Serializes a list of [Tool] enums into a comma-separated string of names.
 */
fun serializeToolOrder(tools: List<Tool>): String {
  return tools.joinToString(",") { it.name }
}

/**
 * Parses a comma-separated list of tool names into a set of hidden [Tool] enums.
 * When [rawString] is `null` (no saved preference), returns [DEFAULT_HIDDEN_TOOLS].
 * [Tool.SETTINGS] can never be hidden and is always removed.
 */
fun parseHiddenTools(rawString: String?): Set<Tool> {
  if (rawString == null) {
    return DEFAULT_HIDDEN_TOOLS
  }
  if (rawString.isBlank()) {
    return emptySet()
  }
  val names = rawString.split(",").map { it.trim() }.filter { it.isNotEmpty() }
  return names.mapNotNull { name ->
    try {
      Tool.valueOf(name)
    } catch (_: IllegalArgumentException) {
      null
    }
  }.filter { it != Tool.SETTINGS }.toSet()
}

/**
 * Serializes a set of hidden [Tool] enums into a comma-separated string of names,
 * stripping [Tool.SETTINGS] so settings is never persisted as hidden.
 */
fun serializeHiddenTools(tools: Set<Tool>): String {
  return tools.filter { it != Tool.SETTINGS }.joinToString(",") { it.name }
}

/**
 * Parses a comma-separated key:value string into a map of [Tool] to usage counts.
 */
fun parseToolUsage(rawString: String?): Map<Tool, Int> {
  if (rawString.isNullOrBlank()) return emptyMap()
  val result = mutableMapOf<Tool, Int>()
  rawString.split(",").forEach { entry ->
    val parts = entry.split(":")
    if (parts.size == 2) {
      val toolName = parts[0].trim()
      val count = parts[1].trim().toIntOrNull() ?: 0
      try {
        val tool = Tool.valueOf(toolName)
        if (count > 0) {
          result[tool] = count
        }
      } catch (_: IllegalArgumentException) {}
    }
  }
  return result
}

/**
 * Serializes a map of [Tool] usage counts into a comma-separated key:value string.
 */
fun serializeToolUsage(usage: Map<Tool, Int>): String {
  return usage.filter { it.value > 0 }
    .map { "${it.key.name}:${it.value}" }
    .joinToString(",")
}


/**
 * Sorts tools in descending order of usage counts while guaranteeing [Tool.SETTINGS] is last.
 */
fun sortToolsByUsage(
  tools: List<Tool>,
  usageCounts: Map<Tool, Int>,
): List<Tool> {
  val nonSettings = tools.filter { it != Tool.SETTINGS }
  val sorted = nonSettings.sortedWith(
    compareByDescending<Tool> { usageCounts[it] ?: 0 }
      .thenBy { tools.indexOf(it) }
  )
  return if (tools.contains(Tool.SETTINGS)) {
    sorted + Tool.SETTINGS
  } else {
    sorted
  }
}

/**
 * Sorts tools alphabetically by tool title in either ascending or descending order,
 * while guaranteeing [Tool.SETTINGS] is always last.
 */
fun sortToolsAlphabetically(
  tools: List<Tool>,
  sortOrder: ToolSortOrder = ToolSortOrder.ASCENDING,
): List<Tool> {
  val nonSettings = tools.filter { it != Tool.SETTINGS }
  val baseComparator = compareBy<Tool, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy { it.name }
  val comparator = if (sortOrder == ToolSortOrder.ASCENDING) {
    baseComparator
  } else {
    baseComparator.reversed()
  }
  val sorted = nonSettings.sortedWith(comparator)
  return if (tools.contains(Tool.SETTINGS)) {
    sorted + Tool.SETTINGS
  } else {
    sorted
  }
}

/**
 * Sorts tools within a category by manual, alphabetical, or usage ordering.
 * [Tool.SETTINGS] is always guaranteed to be placed last.
 */
fun sortToolsWithinCategory(
  tools: List<Tool>,
  toolSorting: CategoryToolSortingOption,
  usageCounts: Map<Tool, Int> = emptyMap(),
): List<Tool> {
  val nonSettings = tools.filter { it != Tool.SETTINGS }
  val settingsTool = tools.filter { it == Tool.SETTINGS }

  val sorted = when (toolSorting) {
    CategoryToolSortingOption.MANUAL -> nonSettings
    CategoryToolSortingOption.ALPHABETICAL -> {
      nonSettings.sortedWith(
        compareBy<Tool, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy { it.name }
      )
    }
    CategoryToolSortingOption.USAGE -> {
      nonSettings.sortedWith(
        compareByDescending<Tool> { usageCounts[it] ?: 0 }.thenBy { tools.indexOf(it) }
      )
    }
  }

  return sorted + settingsTool
}

/**
 * Sorts category groups and the tools within them by manual, alphabetical, or usage ordering.
 * [ToolCategory.SYSTEM] is always guaranteed to be placed last.
 */
fun sortCategoryGroups(
  groups: List<CategoryGroup>,
  categorySorting: CategorySortingOption,
  categoryToolSorting: CategoryToolSortingOption = CategoryToolSortingOption.MANUAL,
  usageCounts: Map<Tool, Int> = emptyMap(),
): List<CategoryGroup> {
  val groupsWithSortedTools = groups.map { group ->
    group.copy(tools = sortToolsWithinCategory(group.tools, categoryToolSorting, usageCounts))
  }

  val nonSystem = groupsWithSortedTools.filter { it.category != ToolCategory.SYSTEM }
  val systemGroup = groupsWithSortedTools.filter { it.category == ToolCategory.SYSTEM }

  val sorted = when (categorySorting) {
    CategorySortingOption.MANUAL -> {
      nonSystem.sortedBy { ToolCategory.entries.indexOf(it.category) }
    }
    CategorySortingOption.ALPHABETICAL -> {
      nonSystem.sortedWith(
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.category.title }
      )
    }
    CategorySortingOption.USAGE -> {
      nonSystem.sortedWith(
        compareByDescending<CategoryGroup> { group ->
          group.tools.sumOf { usageCounts[it] ?: 0 }
        }.thenBy { ToolCategory.entries.indexOf(it.category) }
      )
    }
  }

  return sorted + systemGroup
}


