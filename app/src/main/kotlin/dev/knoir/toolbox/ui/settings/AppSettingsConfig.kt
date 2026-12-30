package dev.knoir.toolbox.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.DEFAULT_SETTINGS_BACKUP_FILENAME
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import dev.knoir.toolbox.ui.theme.MusicPlayerColorOption
import dev.knoir.toolbox.ui.tools.DONATE_URL
import dev.knoir.toolbox.ui.tools.GITHUB_REPORT_BUG_URL
import dev.knoir.toolbox.ui.tools.GITHUB_REQUEST_FEATURE_URL
import dev.knoir.toolbox.ui.tools.OpenSourceAttribution
import dev.knoir.toolbox.ui.tools.OpenSourceAttributions
import dev.knoir.toolbox.ui.tools.TOOLBOX_LICENSE_TEXT
import dev.knoir.toolbox.ui.tools.TOOLBOX_LICENSE_TITLE
import java.util.Locale

/**
 * Full-screen drill-down destinations reachable from the Settings hub.
 */
enum class SettingsSubpage {
  APPEARANCE,
  NAVIGATION_AND_TOOLS,
  PERMISSIONS,
  BACKUP_AND_RESTORE,
  ERROR_LOGS,
  LICENSE,
}

/**
 * Capability snapshot for the optional "Current Star Sign" theme color source.
 * Provided only by app modules that include the Stars tool (e.g. full Toolbox or a future Stars app).
 */
@Immutable
data class StarSignThemeSource(
  val displayName: String,
  val glyph: String,
  val powerColorName: String,
  val powerColorHex: String,
  val dateRange: String,
  val resolvedColor: Color,
  val onRefresh: (() -> Unit)? = null,
)

/**
 * Single swatch entry exposed by [SystemMediaThemeSource].
 */
@Immutable
data class SystemMediaSwatch(
  val option: MusicPlayerColorOption,
  val color: Color,
  val hex: String,
)

/**
 * Capability snapshot for the optional "System Media Colors" dynamic album-art theme source.
 * Provided only by app modules that opt into Music / NotificationListener theming
 * (e.g. full Toolbox and standalone Music).
 */
@Immutable
data class SystemMediaThemeSource(
  val isPlaying: Boolean,
  val isListenerEnabled: Boolean,
  val isExternalMediaApp: Boolean,
  val activeTrackSummary: String?,
  val playingStatusSummary: String?,
  val swatches: List<SystemMediaSwatch>,
  val onSync: () -> Unit = {},
  val onOpenListenerSettings: (Context) -> Unit = { context ->
    runCatching {
      context.startActivity(
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
      )
    }
  },
) {
  fun colorFor(option: MusicPlayerColorOption): Color =
    swatches.firstOrNull { it.option == option }?.color ?: Color(0xFF8E66A6)
}

/**
 * Describes the storage, cache, backup/restore, and reset capabilities of a single [Tool].
 */
@Immutable
data class ToolStorageDescriptor(
  val tool: Tool,
  val hasCache: Boolean = false,
  val cacheDescription: String = "",
  val hasDataBackup: Boolean = false,
  val backupFilename: String = "",
  val backupDescription: String = "",
  val hasReset: Boolean = false,
  val resetTitle: String = "Reset ${tool.title}?",
  val resetButtonLabel: String = "Reset ${tool.title}",
  val resetWarning: String = "",
  val resetSafeNote: String? = null,
) {
  val hasAnyAction: Boolean
    get() = hasCache || hasDataBackup || hasReset
}

/**
 * Identifies whether a per-tool restore came from a single-tool backup file or was extracted
 * from a full-app `toolbox_data_backup.json`.
 */
enum class ToolDataImportSource {
  SINGLE_TOOL_BACKUP,
  FULL_APP_BACKUP,
}

/**
 * Outcome of importing a JSON backup for a single [Tool].
 */
sealed interface ToolDataImportResult {
  data class Success(val source: ToolDataImportSource) : ToolDataImportResult
  data object MissingToolSection : ToolDataImportResult
  data object Invalid : ToolDataImportResult
}

/**
 * Pluggable per-tool storage, cache, backup/restore, and reset provider wired into
 * [AppSettingsConfig] so both full Toolbox and standalone `:apps:*` modules can expose
 * capability-scoped inline tool maintenance controls.
 */
@Immutable
data class ToolStorageProvider(
  val descriptorFor: (Tool) -> ToolStorageDescriptor? = { null },
  val measureCacheBytes: (Tool, Context) -> Long = { _, _ -> 0L },
  val clearCache: (Tool, Context) -> Long = { _, _ -> 0L },
  val exportToolData: (Tool, Context) -> String? = { _, _ -> null },
  val importToolData: (Tool, String, Context) -> ToolDataImportResult = { _, _, _ ->
    ToolDataImportResult.Invalid
  },
  val resetToolData: (Tool, Context) -> Boolean = { _, _ -> false },
  val relatedToolsAffectedByChange: (Tool) -> List<Tool> = { listOf(it) },
)

/**
 * Pluggable backup & restore configuration for an app module.
 */
@Immutable
data class SettingsBackupProvider(
  val settingsBackupFilename: String = DEFAULT_SETTINGS_BACKUP_FILENAME,
  val dataBackupSupported: Boolean = false,
  val dataBackupFilename: String = "app_data_backup.json",
  val dataBackupDescription: String = "",
  val exportData: ((Context) -> String)? = null,
  val importData: ((String, Context) -> Boolean)? = null,
) {
  val canBackupData: Boolean
    get() = dataBackupSupported && exportData != null && importData != null
}

/**
 * Support, feedback, and donation link configuration for an app module.
 */
@Immutable
data class SettingsSupportLinks(
  val reportBugUrl: String? = GITHUB_REPORT_BUG_URL,
  val requestFeatureUrl: String? = GITHUB_REQUEST_FEATURE_URL,
  val donateUrl: String? = DONATE_URL,
  val donatePositiveMessages: List<String> = emptyList(),
)

/**
 * Module-agnostic configuration that drives the entire Settings UI across Toolbox and all
 * planned individual app modules (multi-tool bundles and 1-tool standalone apps).
 *
 * Every section automatically adapts based on the capabilities declared here:
 * - **1-tool standalone apps** (`isSingleTool == true`): omit drawer sorting, tool visibility,
 *   Home-screen shortcut buttons, and per-tool permission breakdowns.
 * - **Single-category bundles** (`supportsCategorySorting == false`): omit the `Categories` sort
 *   mode and render a clean flat tool list instead of nested category accordions.
 * - **Capability-driven dynamic themes**: Star Sign and System Media Colors appear only when their
 *   respective providers are supplied.
 * - **Scoped Permissions, Backup & Attributions**: strictly filtered to what this app module ships.
 */
@Immutable
data class AppSettingsConfig(
  val appName: String = "Toolbox",
  val availableTools: List<Tool> = Tool.entries.filter { it != Tool.SETTINGS },
  val permissions: List<AppPermission> = derivePermissionsForTools(
    availableTools = availableTools,
    includeSystemMediaListener = false,
  ),
  val attributions: List<OpenSourceAttribution> = OpenSourceAttributions.forAvailableTools(availableTools),
  val starSignThemeProvider: (@Composable () -> StarSignThemeSource)? = null,
  val systemMediaThemeProvider: (@Composable () -> SystemMediaThemeSource)? = null,
  val backupProvider: SettingsBackupProvider = SettingsBackupProvider(),
  val toolStorageProvider: ToolStorageProvider = ToolStorageProvider(),
  val supportLinks: SettingsSupportLinks = SettingsSupportLinks(),
  val licenseTitle: String = TOOLBOX_LICENSE_TITLE,
  val licenseText: String = TOOLBOX_LICENSE_TEXT,
  val onOpenNotificationListenerSettings: ((Context) -> Unit)? = null,
) {
  /** Tools selectable in navigation (always excludes [Tool.SETTINGS]). */
  val configurableTools: List<Tool>
    get() = availableTools.filter { it != Tool.SETTINGS }

  /** True when the app contains at most one tool and therefore hides the pull-up tool drawer. */
  val isSingleTool: Boolean
    get() = configurableTools.size <= 1

  /** True when the app hosts multiple tools in a pull-up navigation drawer. */
  val isMultiTool: Boolean
    get() = configurableTools.size > 1

  /** Distinct categories represented by [configurableTools], sorted alphabetically. */
  val availableCategories: List<ToolCategory>
    get() = configurableTools.map { it.category }.distinct().sortedBy { it.title }

  /** Category-based sorting and category accordions only apply when 2+ categories exist. */
  val supportsCategorySorting: Boolean
    get() = availableCategories.size > 1

  /** Drawer sorting, tools-per-row, and tool visibility only apply to multi-tool apps. */
  val supportsNavigationAndTools: Boolean
    get() = isMultiTool

  val supportsStarSignTheme: Boolean
    get() = starSignThemeProvider != null

  val supportsSystemMediaTheme: Boolean
    get() = systemMediaThemeProvider != null

  val supportsPermissions: Boolean
    get() = permissions.isNotEmpty()

  /**
   * Returns the subset of tools in this app module that use [permission].
   * Empty in single-tool apps where a per-tool breakdown is redundant.
   */
  fun toolsUsingPermission(permission: AppPermission): List<Tool> {
    if (isSingleTool) return emptyList()
    val allowed = configurableTools.toSet()
    return permission.toolsUsingPermission.filter { tool ->
      tool in allowed || (tool == Tool.SETTINGS && permission == AppPermission.NOTIFICATION_LISTENER && supportsSystemMediaTheme)
    }
  }

  /**
   * Resolves whether [subpage] is supported by this app module; returns null if unsupported.
   */
  fun coerceSubpage(subpage: SettingsSubpage?): SettingsSubpage? = when (subpage) {
    SettingsSubpage.NAVIGATION_AND_TOOLS -> if (supportsNavigationAndTools) subpage else null
    SettingsSubpage.PERMISSIONS -> if (supportsPermissions) subpage else null
    else -> subpage
  }

  companion object {
    /**
     * Derives the exact [AppPermission] set required by [availableTools], optionally including
     * [AppPermission.NOTIFICATION_LISTENER] when system media album-art theming is enabled.
     */
    fun derivePermissionsForTools(
      availableTools: Collection<Tool>,
      includeSystemMediaListener: Boolean = false,
    ): List<AppPermission> {
      val toolSet = availableTools.filter { it != Tool.SETTINGS }.toSet()
      return AppPermission.entries.filter { permission ->
        if (permission == AppPermission.NOTIFICATION_LISTENER) {
          includeSystemMediaListener || permission.toolsUsingPermission.any { it in toolSet }
        } else {
          permission.toolsUsingPermission.any { it in toolSet }
        }
      }
    }

    /**
     * Convenience factory for any standalone app or multi-tool bundle (e.g. Productivity,
     * Guitarist Studio, Camera, Music, Board Games, Math & Measure, Terminal).
     */
    fun forAppModule(
      appName: String,
      availableTools: List<Tool>,
      permissions: List<AppPermission>? = null,
      attributions: List<OpenSourceAttribution>? = null,
      starSignThemeProvider: (@Composable () -> StarSignThemeSource)? = null,
      systemMediaThemeProvider: (@Composable () -> SystemMediaThemeSource)? = null,
      backupProvider: SettingsBackupProvider? = null,
      toolStorageProvider: ToolStorageProvider = ToolStorageProvider(),
      supportLinks: SettingsSupportLinks = SettingsSupportLinks(),
      licenseTitle: String = TOOLBOX_LICENSE_TITLE,
      licenseText: String = TOOLBOX_LICENSE_TEXT,
      onOpenNotificationListenerSettings: ((Context) -> Unit)? = null,
    ): AppSettingsConfig {
      val slug = appName
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "app" }
      val cleanedTools = availableTools.filter { it != Tool.SETTINGS }.distinct()
      val resolvedPermissions = permissions ?: derivePermissionsForTools(
        availableTools = cleanedTools,
        includeSystemMediaListener = systemMediaThemeProvider != null,
      )
      val resolvedAttributions = attributions ?: OpenSourceAttributions.forAvailableTools(cleanedTools)
      val resolvedBackup = backupProvider ?: SettingsBackupProvider(
        settingsBackupFilename = "${slug}_settings_backup.json",
        dataBackupSupported = false,
        dataBackupFilename = "${slug}_data_backup.json",
      )
      return AppSettingsConfig(
        appName = appName,
        availableTools = cleanedTools,
        permissions = resolvedPermissions,
        attributions = resolvedAttributions,
        starSignThemeProvider = starSignThemeProvider,
        systemMediaThemeProvider = systemMediaThemeProvider,
        backupProvider = resolvedBackup,
        toolStorageProvider = toolStorageProvider,
        supportLinks = supportLinks,
        licenseTitle = licenseTitle,
        licenseText = licenseText,
        onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
      )
    }
  }
}

/**
 * CompositionLocal supplying the active [AppSettingsConfig] for the running app module.
 * Each `:apps:*` entry point provides its own module-scoped config at the root.
 */
val LocalAppSettingsConfig = staticCompositionLocalOf<AppSettingsConfig?> { null }
