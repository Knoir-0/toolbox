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
import dev.knoir.toolbox.ui.tools.ToolboxWidgetPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.WeakHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

const val NAVIGATION_PREFERENCES_NAME = "navigation_preferences"
const val PREF_KEY_TOOLS_PER_ROW = "tools_per_row"
const val PREF_KEY_TOOL_ORDER = "tool_order"
const val PREF_KEY_THEME_MODE = "theme_mode"
const val PREF_KEY_THEME_COLOR = "theme_color"
const val PREF_KEY_MUSIC_PLAYER_THEME_ENABLED = "music_player_theme_enabled"
const val PREF_KEY_MUSIC_PLAYER_COLOR_OPTION = "music_player_color_option"
const val PREF_KEY_HIDDEN_TOOLS = "hidden_tools"
const val PREF_KEY_TOOL_SORTING = "tool_sorting"
const val PREF_KEY_TOOL_SORT_ORDER = "tool_sort_order"
const val PREF_KEY_CATEGORY_SORTING = "category_sorting"
const val PREF_KEY_CATEGORY_TOOL_SORTING = "category_tool_sorting"
const val PREF_KEY_TOOL_USAGE = "tool_usage"
const val PREF_KEY_PERMISSION_STATES = "permission_states"
const val PREF_KEY_PERMISSION_USAGE = "permission_usage"
const val PREF_KEY_LAST_OPENED_TOOL = "last_opened_tool"
const val PREF_KEY_ERROR_LOGS = "error_logs"
const val PREF_KEY_BACKGROUND_TEXTURE = "background_texture"
const val PREF_KEY_HEXAGON_ICON_BUTTONS = "hexagon_icon_buttons"
const val PREF_KEY_DONATE_EASTER_EGG_LAST_TRIGGERED_MS = "donate_easter_egg_last_triggered_ms"
const val PREF_KEY_FEEDBACK_DEVIL_ANGEL_LAST_TRIGGERED_MS = "feedback_devil_angel_last_triggered_ms"
const val DEFAULT_HEXAGON_ICON_BUTTONS = false
const val MAX_ERROR_LOG_ENTRIES = 100

const val DEFAULT_THEME_COLOR_SYSTEM = "SYSTEM"
const val FALLBACK_THEME_COLOR_HEX = "#8E66A6"
const val DEFAULT_ACCENT_COLOR_AUTO = "AUTO"
const val ACCENT_COLOR_AUTO_COMPLEMENTARY = "AUTO_COMPLEMENTARY"
const val ACCENT_COLOR_AUTO_ANALOGOUS = "AUTO_ANALOGOUS"
const val ACCENT_COLOR_AUTO_ANALOGOUS_MINUS_30 = "AUTO_ANALOGOUS_MINUS_30"
const val ACCENT_COLOR_AUTO_TRIADIC = "AUTO_TRIADIC"
const val ACCENT_COLOR_AUTO_TRIADIC_240 = "AUTO_TRIADIC_240"
const val ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY = "AUTO_SPLIT_COMPLEMENTARY"
const val ACCENT_COLOR_AUTO_SPLIT_COMPLEMENTARY_210 = "AUTO_SPLIT_COMPLEMENTARY_210"
const val ACCENT_COLOR_AUTO_SHADES = "AUTO_SHADES"
const val ACCENT_COLOR_AUTO_TINT_LIGHT = "AUTO_TINT_LIGHT"
const val ACCENT_COLOR_AUTO_MONOCHROMATIC = "AUTO_MONOCHROMATIC"
const val ACCENT_COLOR_AUTO_SHADE_MID = "AUTO_SHADE_MID"
const val ACCENT_COLOR_AUTO_SHADE_DEEP = "AUTO_SHADE_DEEP"
const val THEME_COLOR_MUSIC_PLAYER = "MUSIC_PLAYER"
const val THEME_COLOR_MUSIC_DOMINANT = "MUSIC_PLAYER_DOMINANT"
const val THEME_COLOR_MUSIC_SECONDARY = "MUSIC_PLAYER_SECONDARY"
const val THEME_COLOR_MUSIC_ACCENT = "MUSIC_PLAYER_ACCENT"
const val THEME_COLOR_STARS_SIGN = "STARS_CURRENT_SIGN"
const val DEFAULT_MUSIC_PLAYER_THEME_ENABLED = true
const val DEFAULT_MUSIC_PLAYER_COLOR_OPTION = THEME_COLOR_MUSIC_PLAYER
const val ACCENT_COLOR_MUSIC_PLAYER = THEME_COLOR_MUSIC_PLAYER
const val ACCENT_COLOR_MUSIC_DOMINANT = THEME_COLOR_MUSIC_DOMINANT
const val ACCENT_COLOR_MUSIC_SECONDARY = THEME_COLOR_MUSIC_SECONDARY
const val ACCENT_COLOR_MUSIC_ACCENT = THEME_COLOR_MUSIC_ACCENT
const val PREF_KEY_ACCENT_COLOR = "accent_color"

/**
 * Atomic, immutable snapshot of all user-configurable theme, color, background texture, and
 * button-shape preferences so multi-field updates emit once rather than cascading per property.
 */
@Immutable
data class ToolboxThemeSettings(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val themeColor: String = DEFAULT_THEME_COLOR_SYSTEM,
  val accentColor: String = DEFAULT_ACCENT_COLOR_AUTO,
  val musicPlayerThemeEnabled: Boolean = DEFAULT_MUSIC_PLAYER_THEME_ENABLED,
  val musicPlayerColorOption: String = DEFAULT_MUSIC_PLAYER_COLOR_OPTION,
  val backgroundTexture: BackgroundTexture = DEFAULT_BACKGROUND_TEXTURE,
  val hexagonIconButtons: Boolean = DEFAULT_HEXAGON_ICON_BUTTONS,
)

fun sanitizeMusicPlayerColorOption(option: String?): String {
  return if (
    option == THEME_COLOR_MUSIC_PLAYER ||
    option == THEME_COLOR_MUSIC_SECONDARY ||
    option == THEME_COLOR_MUSIC_ACCENT
  ) {
    option
  } else {
    DEFAULT_MUSIC_PLAYER_COLOR_OPTION
  }
}

fun isExplicitMusicThemeColorOption(color: String?): Boolean {
  return color == THEME_COLOR_MUSIC_PLAYER ||
    color == THEME_COLOR_MUSIC_SECONDARY ||
    color == THEME_COLOR_MUSIC_ACCENT
}

/**
 * Observable bridge state for Music Player theme and App Permission settings so
 * [dev.knoir.toolbox.ui.theme.ToolboxTheme] and tool screens stay synchronized.
 */
object NavigationPreferencesBridge {
  var themeSettings by mutableStateOf(ToolboxThemeSettings())

  var themeMode: ThemeMode
    get() = themeSettings.themeMode
    set(value) {
      if (themeSettings.themeMode != value) {
        themeSettings = themeSettings.copy(themeMode = value)
      }
    }

  var themeColor: String
    get() = themeSettings.themeColor
    set(value) {
      if (themeSettings.themeColor != value) {
        themeSettings = themeSettings.copy(themeColor = value)
      }
    }

  var accentColor: String
    get() = themeSettings.accentColor
    set(value) {
      if (themeSettings.accentColor != value) {
        themeSettings = themeSettings.copy(accentColor = value)
      }
    }

  var musicPlayerThemeEnabled: Boolean
    get() = themeSettings.musicPlayerThemeEnabled
    set(value) {
      if (themeSettings.musicPlayerThemeEnabled != value) {
        themeSettings = themeSettings.copy(musicPlayerThemeEnabled = value)
      }
    }

  var musicPlayerColorOption: String
    get() = themeSettings.musicPlayerColorOption
    set(value) {
      val sanitized = sanitizeMusicPlayerColorOption(value)
      if (themeSettings.musicPlayerColorOption != sanitized) {
        themeSettings = themeSettings.copy(musicPlayerColorOption = sanitized)
      }
    }

  var backgroundTexture: BackgroundTexture
    get() = themeSettings.backgroundTexture
    set(value) {
      if (themeSettings.backgroundTexture != value) {
        themeSettings = themeSettings.copy(backgroundTexture = value)
      }
    }

  var hexagonIconButtons: Boolean
    get() = themeSettings.hexagonIconButtons
    set(value) {
      if (themeSettings.hexagonIconButtons != value) {
        themeSettings = themeSettings.copy(hexagonIconButtons = value)
      }
    }

  var permissionGrantStates by mutableStateOf(AppPermission.entries.associateWith { true })
  var errorLogs by mutableStateOf<List<ErrorLogEntry>>(emptyList())
  var activeRepository: NavigationPreferencesRepository? = null

  private const val WIDGET_REFRESH_DEBOUNCE_MS = 120L

  private val widgetRefreshLock = Any()
  private val widgetRefreshScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var pendingWidgetRefreshJob: Job? = null

  @Volatile
  internal var lastRefreshedWidgetPalette: ToolboxWidgetPalette? = null

  fun isPermissionGranted(permission: AppPermission): Boolean =
    permissionGrantStates[permission] != false

  /**
   * Refreshes all pinned Home Screen AppWidgets only when the resolved [ToolboxWidgetPalette]
   * (colors, background texture, or Hexagonify state) has actually changed since the last refresh,
   * coalescing widget Bitmap rendering and AppWidgetManager IPC onto a debounced background coroutine.
   */
  fun refreshAllWidgetsIfThemeChanged(context: Context?) {
    val ctx = context?.applicationContext ?: context ?: return
    val currentPalette = try {
      TodoListWidgets.resolveWidgetPalette(ctx)
    } catch (_: Throwable) {
      null
    }
    synchronized(widgetRefreshLock) {
      if (currentPalette != null && currentPalette == lastRefreshedWidgetPalette) {
        return
      }
      if (currentPalette != null) {
        lastRefreshedWidgetPalette = currentPalette
        dev.knoir.toolbox.ui.tools.MusicPlayerEngine.lastSyncedMediaWidgetPalette = currentPalette
      }
      dispatchAllWidgetsRefreshLocked(ctx)
    }
  }

  /**
   * Refreshes all pinned Home Screen AppWidgets across every Toolbox tool so theme mode,
   * theme color, accent color, dynamic system media palette, Star Sign color, background texture,
   * and Hexagonify changes stay synchronized on the home screen.
   */
  fun refreshAllWidgets(context: Context?) {
    val ctx = context?.applicationContext ?: context ?: return
    val resolved = try {
      TodoListWidgets.resolveWidgetPalette(ctx)
    } catch (_: Throwable) {
      null
    }
    synchronized(widgetRefreshLock) {
      if (resolved != null) {
        lastRefreshedWidgetPalette = resolved
        dev.knoir.toolbox.ui.tools.MusicPlayerEngine.lastSyncedMediaWidgetPalette = resolved
      }
      dispatchAllWidgetsRefreshLocked(ctx)
    }
  }

  private fun dispatchAllWidgetsRefreshLocked(ctx: Context) {
    pendingWidgetRefreshJob?.cancel()
    pendingWidgetRefreshJob = widgetRefreshScope.launch {
      delay(WIDGET_REFRESH_DEBOUNCE_MS)
      ensureActive()
      MusicPlayerWidgets.updateAllWidgets(ctx)
      ensureActive()
      TodoListWidgets.updateAllWidgets(ctx)
      ensureActive()
      NotesWidgets.updateAllWidgets(ctx)
      ensureActive()
      AudioRecorderWidgets.updateAllWidgets(ctx)
      ensureActive()
      ScreenRecorderWidgets.updateAllWidgets(ctx)
      ensureActive()
      PlantScheduleWidgets.updateAllWidgets(ctx)
      ensureActive()
      CameraWidgets.updateAllWidgets(ctx)
      ensureActive()
      DiceRollerWidgets.updateAllWidgets(ctx)
      ensureActive()
      BackgroundTextureWidgets.updateAllWidgets(ctx)
      ensureActive()
      GoodWidgets.updateAllWidgets(ctx)
      ensureActive()
      StarsWidgets.updateAllWidgets(ctx)
      ensureActive()
      CalendarWidgets.updateAllWidgets(ctx)
      ensureActive()
      ElementsWidgets.updateAllWidgets(ctx)
      ensureActive()
      GuitarTunerWidgets.updateAllWidgets(ctx)
      ensureActive()
      RecipeBookWidgets.updateAllWidgets(ctx)
    }
  }
}

/**
 * Options for the application theme mode.
 */
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

/**
 * Procedural background texture presets applied across all tool screens.
 * Defaults to [NONE].
 */
enum class BackgroundTexture(
  val displayName: String,
  val subtitle: String,
) {
  NONE(
    displayName = "None",
    subtitle = "Clean solid surface with no overlay texture",
  ),
  FUZZY(
    displayName = "Fuzzy",
    subtitle = "Tactile film grain & fine organic static",
  ),
  FADE(
    displayName = "Fade",
    subtitle = "Smooth ambient gradient wash from primary to accent",
  ),
  CONCENTRIC(
    displayName = "Concentric",
    subtitle = "Expanding geometric rings & ripples",
  ),
  HALFTONE(
    displayName = "Halftone",
    subtitle = "Retro comic-book dot matrix wave",
  ),
  TOPOGRAPHY(
    displayName = "Topography",
    subtitle = "Flowing elevation contour lines",
  ),
  AURORA(
    displayName = "Aurora",
    subtitle = "Luminous northern lights ribbons & glow",
  ),
  STARFIELD(
    displayName = "Starfield",
    subtitle = "Cosmic nebula wash with twinkling stars",
  ),
  SUNBURST(
    displayName = "Sunburst",
    subtitle = "Radiating vintage horizon beams",
  ),
  HEXAGONS(
    displayName = "Honeycomb",
    subtitle = "Tessellated hexagonal geometric lattice",
  ),
  BLUEPRINT(
    displayName = "Blueprint",
    subtitle = "Drafting grid with technical crosshairs",
  ),
  WAVES(
    displayName = "Waves",
    subtitle = "Layered ocean sine waves & interference",
  ),
  CONFETTI(
    displayName = "Confetti",
    subtitle = "Playful scattered shapes & sparkles",
  ),
  CIRCUIT(
    displayName = "Circuit",
    subtitle = "Cybernetic PCB traces & solder nodes",
  );

  companion object {
    val presets: List<BackgroundTexture>
      get() = entries.filter { it != NONE }

    fun fromPrefValue(raw: String?): BackgroundTexture {
      val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return NONE
      entries.firstOrNull {
        it.name.equals(trimmed, ignoreCase = true) ||
          it.displayName.equals(trimmed, ignoreCase = true)
      }?.let { return it }
      return NONE
    }
  }
}

val DEFAULT_BACKGROUND_TEXTURE: BackgroundTexture = BackgroundTexture.NONE

/**
 * Repository interface for persisting user navigation preferences (tools per row, tool order,
 * theme mode, theme color, and tool visibility).
 */
interface NavigationPreferencesRepository {
  fun getToolsPerRow(): Int
  fun setToolsPerRow(count: Int)
  val toolsPerRowFlow: StateFlow<Int>

  fun getToolOrder(): List<Tool>
  fun setToolOrder(tools: List<Tool>)
  val toolOrderFlow: StateFlow<List<Tool>>

  fun getThemeMode(): ThemeMode
  fun setThemeMode(mode: ThemeMode)
  val themeModeFlow: StateFlow<ThemeMode>

  fun getThemeColor(): String
  fun setThemeColor(color: String)
  val themeColorFlow: StateFlow<String>

  fun getMusicPlayerThemeEnabled(): Boolean = DEFAULT_MUSIC_PLAYER_THEME_ENABLED
  fun setMusicPlayerThemeEnabled(enabled: Boolean) {}
  val musicPlayerThemeEnabledFlow: StateFlow<Boolean>
    get() = MutableStateFlow(getMusicPlayerThemeEnabled()).asStateFlow()

  fun getMusicPlayerColorOption(): String = DEFAULT_MUSIC_PLAYER_COLOR_OPTION
  fun setMusicPlayerColorOption(option: String) {}
  val musicPlayerColorOptionFlow: StateFlow<String>
    get() = MutableStateFlow(getMusicPlayerColorOption()).asStateFlow()

  fun getAccentColor(): String
  fun setAccentColor(color: String)
  val accentColorFlow: StateFlow<String>

  fun getBackgroundTexture(): BackgroundTexture = DEFAULT_BACKGROUND_TEXTURE
  fun setBackgroundTexture(texture: BackgroundTexture) {}
  val backgroundTextureFlow: StateFlow<BackgroundTexture>
    get() = MutableStateFlow(getBackgroundTexture()).asStateFlow()

  fun getHexagonIconButtons(): Boolean = DEFAULT_HEXAGON_ICON_BUTTONS
  fun setHexagonIconButtons(enabled: Boolean) {}
  val hexagonIconButtonsFlow: StateFlow<Boolean>
    get() = MutableStateFlow(getHexagonIconButtons()).asStateFlow()

  fun getThemeSettings(): ToolboxThemeSettings = ToolboxThemeSettings(
    themeMode = getThemeMode(),
    themeColor = getThemeColor(),
    accentColor = getAccentColor(),
    musicPlayerThemeEnabled = getMusicPlayerThemeEnabled(),
    musicPlayerColorOption = sanitizeMusicPlayerColorOption(getMusicPlayerColorOption()),
    backgroundTexture = getBackgroundTexture(),
    hexagonIconButtons = getHexagonIconButtons(),
  )

  fun updateThemeSettings(transform: (ToolboxThemeSettings) -> ToolboxThemeSettings) {
    val current = getThemeSettings()
    val next = transform(current)
    if (next == current) return
    if (next.themeMode != current.themeMode) setThemeMode(next.themeMode)
    if (next.themeColor != current.themeColor) setThemeColor(next.themeColor)
    if (next.musicPlayerThemeEnabled != getMusicPlayerThemeEnabled()) {
      setMusicPlayerThemeEnabled(next.musicPlayerThemeEnabled)
    }
    val targetMusicOption = sanitizeMusicPlayerColorOption(next.musicPlayerColorOption)
    if (targetMusicOption != getMusicPlayerColorOption()) {
      setMusicPlayerColorOption(targetMusicOption)
    }
    if (next.accentColor != current.accentColor) setAccentColor(next.accentColor)
    if (next.backgroundTexture != current.backgroundTexture) {
      setBackgroundTexture(next.backgroundTexture)
    }
    if (next.hexagonIconButtons != current.hexagonIconButtons) {
      setHexagonIconButtons(next.hexagonIconButtons)
    }
  }

  val themeSettingsFlow: StateFlow<ToolboxThemeSettings>
    get() = MutableStateFlow(getThemeSettings()).asStateFlow()

  fun getHiddenTools(): Set<Tool>
  fun setHiddenTools(tools: Set<Tool>)
  val hiddenToolsFlow: StateFlow<Set<Tool>>

  fun getToolSorting(): ToolSortingOption
  fun setToolSorting(sorting: ToolSortingOption)
  val toolSortingFlow: StateFlow<ToolSortingOption>

  fun getToolSortOrder(): ToolSortOrder
  fun setToolSortOrder(order: ToolSortOrder)
  val toolSortOrderFlow: StateFlow<ToolSortOrder>

  fun getCategorySorting(): CategorySortingOption
  fun setCategorySorting(sorting: CategorySortingOption)
  val categorySortingFlow: StateFlow<CategorySortingOption>

  fun getCategoryToolSorting(): CategoryToolSortingOption
  fun setCategoryToolSorting(sorting: CategoryToolSortingOption)
  val categoryToolSortingFlow: StateFlow<CategoryToolSortingOption>

  fun getToolUsageCounts(): Map<Tool, Int>
  fun setToolUsageCounts(usageCounts: Map<Tool, Int>) {
    resetToolUsage()
    usageCounts.forEach { (tool, count) ->
      repeat(count.coerceAtLeast(0)) {
        incrementToolUsage(tool)
      }
    }
  }
  fun incrementToolUsage(tool: Tool)
  fun resetToolUsage()
  val toolUsageCountsFlow: StateFlow<Map<Tool, Int>>

  fun getPermissionGrantStates(): Map<AppPermission, Boolean> =
    AppPermission.entries.associateWith { true }
  fun isPermissionGranted(permission: AppPermission): Boolean =
    getPermissionGrantStates()[permission] != false
  fun setPermissionGranted(permission: AppPermission, granted: Boolean) {}
  fun grantPermission(permission: AppPermission) = setPermissionGranted(permission, true)
  fun revokePermission(permission: AppPermission) = setPermissionGranted(permission, false)
  fun setPermissionGrantStates(states: Map<AppPermission, Boolean>) {
    AppPermission.entries.forEach { perm ->
      setPermissionGranted(perm, states[perm] != false)
    }
  }
  fun grantAllPermissions() {
    setPermissionGrantStates(AppPermission.entries.associateWith { true })
  }
  fun revokeAllPermissions() {
    setPermissionGrantStates(AppPermission.entries.associateWith { false })
  }
  val permissionGrantStatesFlow: StateFlow<Map<AppPermission, Boolean>>
    get() = MutableStateFlow(getPermissionGrantStates()).asStateFlow()

  fun getPermissionUsageStats(): Map<AppPermission, Map<Tool, PermissionToolUsageStat>> = emptyMap()
  fun setPermissionUsageStats(stats: Map<AppPermission, Map<Tool, PermissionToolUsageStat>>) {}
  fun getPermissionUsageForTool(permission: AppPermission, tool: Tool): PermissionToolUsageStat =
    getPermissionUsageStats()[permission]?.get(tool)
      ?: PermissionToolUsageStat(permission = permission, tool = tool)
  fun getTotalPermissionUsageCount(permission: AppPermission): Int =
    getPermissionUsageStats()[permission]?.values?.sumOf { it.useCount } ?: 0
  fun getLastPermissionUsedTimestamp(permission: AppPermission): Long =
    getPermissionUsageStats()[permission]?.values?.maxOfOrNull { it.lastUsedTimestampMs } ?: 0L
  fun recordPermissionUsage(
    permission: AppPermission,
    tool: Tool,
    timestampMs: Long = System.currentTimeMillis(),
  ) {}
  fun resetPermissionUsage() {}
  val permissionUsageStatsFlow: StateFlow<Map<AppPermission, Map<Tool, PermissionToolUsageStat>>>
    get() = MutableStateFlow(getPermissionUsageStats()).asStateFlow()

  fun getLastOpenedTool(): Tool? = null
  fun setLastOpenedTool(tool: Tool?) {}
  val lastOpenedToolFlow: StateFlow<Tool?>
    get() = MutableStateFlow(getLastOpenedTool()).asStateFlow()

  fun getErrorLogs(): List<ErrorLogEntry> = emptyList()
  fun setErrorLogs(logs: List<ErrorLogEntry>) {}
  fun logError(
    message: String,
    source: String = "Toolbox",
    details: String = "",
    timestampMs: Long = System.currentTimeMillis(),
  ) {
    if (message.isBlank()) return
    logError(
      ErrorLogEntry(
        timestampMs = timestampMs,
        message = message,
        source = source.ifBlank { "Toolbox" },
        details = details,
      )
    )
  }
  fun logError(entry: ErrorLogEntry) {
    if (entry.message.isBlank()) return
    setErrorLogs((getErrorLogs() + entry).takeLast(MAX_ERROR_LOG_ENTRIES))
  }
  fun logError(
    throwable: Throwable,
    source: String = "Toolbox",
    customMessage: String? = null,
    timestampMs: Long = System.currentTimeMillis(),
  ) {
    logError(
      ErrorLogEntry.fromThrowable(
        throwable = throwable,
        source = source.ifBlank { "Toolbox" },
        customMessage = customMessage,
        timestampMs = timestampMs,
      )
    )
  }
  fun clearErrorLogs() {
    setErrorLogs(emptyList())
  }
  val errorLogsFlow: StateFlow<List<ErrorLogEntry>>
    get() = MutableStateFlow(getErrorLogs()).asStateFlow()

  fun getDonateEasterEggLastTriggeredMs(): Long = 0L
  fun setDonateEasterEggLastTriggeredMs(timestampMs: Long) {}
  val donateEasterEggLastTriggeredMsFlow: StateFlow<Long>
    get() = MutableStateFlow(getDonateEasterEggLastTriggeredMs()).asStateFlow()

  fun getFeedbackDevilAngelLastTriggeredMs(): Long = 0L
  fun setFeedbackDevilAngelLastTriggeredMs(timestampMs: Long) {}
  val feedbackDevilAngelLastTriggeredMsFlow: StateFlow<Long>
    get() = MutableStateFlow(getFeedbackDevilAngelLastTriggeredMs()).asStateFlow()
}

/**
 * Android [SharedPreferences]-backed implementation of [NavigationPreferencesRepository].
 */
class DefaultNavigationPreferencesRepository(
  private val sharedPreferences: SharedPreferences,
  private val appContext: Context? = null,
) : NavigationPreferencesRepository {

  constructor(context: Context) : this(
    sharedPreferences = context.getSharedPreferences(NAVIGATION_PREFERENCES_NAME, Context.MODE_PRIVATE),
    appContext = context.applicationContext ?: context,
  )

  private fun refreshHomeScreenWidgets() {
    NavigationPreferencesBridge.refreshAllWidgetsIfThemeChanged(appContext)
  }

  private fun readThemeSettingsFromPrefs(): ToolboxThemeSettings {
    val rawMode = sharedPreferences.getString(PREF_KEY_THEME_MODE, null)
    val parsedMode = if (rawMode == null) {
      ThemeMode.SYSTEM
    } else {
      try {
        ThemeMode.valueOf(rawMode)
      } catch (_: IllegalArgumentException) {
        ThemeMode.SYSTEM
      }
    }
    val rawThemeColor = sharedPreferences.getString(PREF_KEY_THEME_COLOR, DEFAULT_THEME_COLOR_SYSTEM)
      ?: DEFAULT_THEME_COLOR_SYSTEM
    val rawMusicEnabled = sharedPreferences.getBoolean(
      PREF_KEY_MUSIC_PLAYER_THEME_ENABLED,
      DEFAULT_MUSIC_PLAYER_THEME_ENABLED,
    )
    val rawMusicOption = sanitizeMusicPlayerColorOption(
      sharedPreferences.getString(PREF_KEY_MUSIC_PLAYER_COLOR_OPTION, null),
    )
    val rawAccent = sharedPreferences.getString(PREF_KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR_AUTO)
      ?: DEFAULT_ACCENT_COLOR_AUTO
    val rawTexture = BackgroundTexture.fromPrefValue(
      sharedPreferences.getString(PREF_KEY_BACKGROUND_TEXTURE, null),
    )
    val rawHexagon = sharedPreferences.getBoolean(
      PREF_KEY_HEXAGON_ICON_BUTTONS,
      DEFAULT_HEXAGON_ICON_BUTTONS,
    )
    return ToolboxThemeSettings(
      themeMode = parsedMode,
      themeColor = rawThemeColor,
      accentColor = rawAccent,
      musicPlayerThemeEnabled = rawMusicEnabled,
      musicPlayerColorOption = rawMusicOption,
      backgroundTexture = rawTexture,
      hexagonIconButtons = rawHexagon,
    )
  }

  @Volatile
  private var isApplyingThemePreferencesBatch = false

  private val _toolsPerRowFlow = MutableStateFlow(getToolsPerRow())
  override val toolsPerRowFlow: StateFlow<Int> = _toolsPerRowFlow.asStateFlow()

  private val _toolOrderFlow = MutableStateFlow(getToolOrder())
  override val toolOrderFlow: StateFlow<List<Tool>> = _toolOrderFlow.asStateFlow()

  private val _themeSettingsFlow = MutableStateFlow(readThemeSettingsFromPrefs())
  override val themeSettingsFlow: StateFlow<ToolboxThemeSettings> = _themeSettingsFlow.asStateFlow()

  private val _themeModeFlow = MutableStateFlow(_themeSettingsFlow.value.themeMode)
  override val themeModeFlow: StateFlow<ThemeMode> = _themeModeFlow.asStateFlow()

  private val _themeColorFlow = MutableStateFlow(_themeSettingsFlow.value.themeColor)
  override val themeColorFlow: StateFlow<String> = _themeColorFlow.asStateFlow()

  private val _musicPlayerThemeEnabledFlow = MutableStateFlow(_themeSettingsFlow.value.musicPlayerThemeEnabled)
  override val musicPlayerThemeEnabledFlow: StateFlow<Boolean> = _musicPlayerThemeEnabledFlow.asStateFlow()

  private val _musicPlayerColorOptionFlow = MutableStateFlow(_themeSettingsFlow.value.musicPlayerColorOption)
  override val musicPlayerColorOptionFlow: StateFlow<String> = _musicPlayerColorOptionFlow.asStateFlow()

  private val _accentColorFlow = MutableStateFlow(_themeSettingsFlow.value.accentColor)
  override val accentColorFlow: StateFlow<String> = _accentColorFlow.asStateFlow()

  private val _backgroundTextureFlow = MutableStateFlow(_themeSettingsFlow.value.backgroundTexture)
  override val backgroundTextureFlow: StateFlow<BackgroundTexture> = _backgroundTextureFlow.asStateFlow()

  private val _hexagonIconButtonsFlow = MutableStateFlow(_themeSettingsFlow.value.hexagonIconButtons)
  override val hexagonIconButtonsFlow: StateFlow<Boolean> = _hexagonIconButtonsFlow.asStateFlow()

  private fun applyThemeSettingsSnapshot(
    target: ToolboxThemeSettings,
    persistToPrefs: Boolean,
    refreshWidgets: Boolean,
  ) {
    val sanitized = target.copy(
      musicPlayerColorOption = sanitizeMusicPlayerColorOption(target.musicPlayerColorOption),
    )
    val previous = _themeSettingsFlow.value
    val changed = sanitized != previous

    if (persistToPrefs && changed) {
      isApplyingThemePreferencesBatch = true
      try {
        val editor = sharedPreferences.edit()
        if (sanitized.themeMode != previous.themeMode) {
          editor.putString(PREF_KEY_THEME_MODE, sanitized.themeMode.name)
        }
        if (sanitized.themeColor != previous.themeColor) {
          editor.putString(PREF_KEY_THEME_COLOR, sanitized.themeColor)
        }
        if (sanitized.musicPlayerThemeEnabled != previous.musicPlayerThemeEnabled) {
          editor.putBoolean(PREF_KEY_MUSIC_PLAYER_THEME_ENABLED, sanitized.musicPlayerThemeEnabled)
        }
        if (sanitized.musicPlayerColorOption != previous.musicPlayerColorOption) {
          editor.putString(PREF_KEY_MUSIC_PLAYER_COLOR_OPTION, sanitized.musicPlayerColorOption)
        }
        if (sanitized.accentColor != previous.accentColor) {
          editor.putString(PREF_KEY_ACCENT_COLOR, sanitized.accentColor)
        }
        if (sanitized.backgroundTexture != previous.backgroundTexture) {
          editor.putString(PREF_KEY_BACKGROUND_TEXTURE, sanitized.backgroundTexture.name)
        }
        if (sanitized.hexagonIconButtons != previous.hexagonIconButtons) {
          editor.putBoolean(PREF_KEY_HEXAGON_ICON_BUTTONS, sanitized.hexagonIconButtons)
        }
        editor.apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }

    if (changed || NavigationPreferencesBridge.themeSettings != sanitized) {
      Snapshot.withMutableSnapshot {
        NavigationPreferencesBridge.themeSettings = sanitized
      }
      _themeSettingsFlow.value = sanitized
      if (_themeModeFlow.value != sanitized.themeMode) _themeModeFlow.value = sanitized.themeMode
      if (_themeColorFlow.value != sanitized.themeColor) _themeColorFlow.value = sanitized.themeColor
      if (_musicPlayerThemeEnabledFlow.value != sanitized.musicPlayerThemeEnabled) {
        _musicPlayerThemeEnabledFlow.value = sanitized.musicPlayerThemeEnabled
      }
      if (_musicPlayerColorOptionFlow.value != sanitized.musicPlayerColorOption) {
        _musicPlayerColorOptionFlow.value = sanitized.musicPlayerColorOption
      }
      if (_accentColorFlow.value != sanitized.accentColor) _accentColorFlow.value = sanitized.accentColor
      if (_backgroundTextureFlow.value != sanitized.backgroundTexture) {
        _backgroundTextureFlow.value = sanitized.backgroundTexture
      }
      if (_hexagonIconButtonsFlow.value != sanitized.hexagonIconButtons) {
        _hexagonIconButtonsFlow.value = sanitized.hexagonIconButtons
      }
      if (refreshWidgets) {
        refreshHomeScreenWidgets()
      }
    }
  }

  private val sharedPreferenceChangeListener =
    SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
      when (key) {
        PREF_KEY_TOOLS_PER_ROW -> _toolsPerRowFlow.value = getToolsPerRow()
        PREF_KEY_TOOL_ORDER -> _toolOrderFlow.value = getToolOrder()
        PREF_KEY_THEME_MODE,
        PREF_KEY_THEME_COLOR,
        PREF_KEY_MUSIC_PLAYER_THEME_ENABLED,
        PREF_KEY_MUSIC_PLAYER_COLOR_OPTION,
        PREF_KEY_ACCENT_COLOR,
        PREF_KEY_BACKGROUND_TEXTURE,
        PREF_KEY_HEXAGON_ICON_BUTTONS -> {
          if (!isApplyingThemePreferencesBatch) {
            applyThemeSettingsSnapshot(
              target = readThemeSettingsFromPrefs(),
              persistToPrefs = false,
              refreshWidgets = false,
            )
          }
        }
      }
    }

  init {
    NavigationPreferencesBridge.themeSettings = _themeSettingsFlow.value
    try {
      sharedPreferences.registerOnSharedPreferenceChangeListener(sharedPreferenceChangeListener)
    } catch (_: Throwable) {}
  }

  private val _hiddenToolsFlow = MutableStateFlow(getHiddenTools())
  override val hiddenToolsFlow: StateFlow<Set<Tool>> = _hiddenToolsFlow.asStateFlow()

  private val _toolSortingFlow = MutableStateFlow(getToolSorting())
  override val toolSortingFlow: StateFlow<ToolSortingOption> = _toolSortingFlow.asStateFlow()

  private val _toolSortOrderFlow = MutableStateFlow(getToolSortOrder())
  override val toolSortOrderFlow: StateFlow<ToolSortOrder> = _toolSortOrderFlow.asStateFlow()

  private val _categorySortingFlow = MutableStateFlow(getCategorySorting())
  override val categorySortingFlow: StateFlow<CategorySortingOption> = _categorySortingFlow.asStateFlow()

  private val _categoryToolSortingFlow = MutableStateFlow(getCategoryToolSorting())
  override val categoryToolSortingFlow: StateFlow<CategoryToolSortingOption> = _categoryToolSortingFlow.asStateFlow()

  private val _toolUsageCountsFlow = MutableStateFlow(getToolUsageCounts())
  override val toolUsageCountsFlow: StateFlow<Map<Tool, Int>> = _toolUsageCountsFlow.asStateFlow()

  private val _permissionGrantStatesFlow = MutableStateFlow(getPermissionGrantStates())
  override val permissionGrantStatesFlow: StateFlow<Map<AppPermission, Boolean>> =
    _permissionGrantStatesFlow.asStateFlow()

  private val _permissionUsageStatsFlow = MutableStateFlow(getPermissionUsageStats())
  override val permissionUsageStatsFlow: StateFlow<Map<AppPermission, Map<Tool, PermissionToolUsageStat>>> =
    _permissionUsageStatsFlow.asStateFlow()

  private val _lastOpenedToolFlow = MutableStateFlow(getLastOpenedTool())
  override val lastOpenedToolFlow: StateFlow<Tool?> = _lastOpenedToolFlow.asStateFlow()

  private val _errorLogsFlow = MutableStateFlow(getErrorLogs())
  override val errorLogsFlow: StateFlow<List<ErrorLogEntry>> = _errorLogsFlow.asStateFlow()

  private val _donateEasterEggLastTriggeredMsFlow = MutableStateFlow(getDonateEasterEggLastTriggeredMs())
  override val donateEasterEggLastTriggeredMsFlow: StateFlow<Long> =
    _donateEasterEggLastTriggeredMsFlow.asStateFlow()

  private val _feedbackDevilAngelLastTriggeredMsFlow =
    MutableStateFlow(getFeedbackDevilAngelLastTriggeredMs())
  override val feedbackDevilAngelLastTriggeredMsFlow: StateFlow<Long> =
    _feedbackDevilAngelLastTriggeredMsFlow.asStateFlow()

  init {
    NavigationPreferencesBridge.permissionGrantStates = _permissionGrantStatesFlow.value
    NavigationPreferencesBridge.errorLogs = _errorLogsFlow.value
    NavigationPreferencesBridge.activeRepository = this
  }

  override fun getToolsPerRow(): Int {
    val count = sharedPreferences.getInt(PREF_KEY_TOOLS_PER_ROW, DEFAULT_TOOLS_PER_ROW)
    return coerceToolsPerRow(count)
  }

  override fun setToolsPerRow(count: Int) {
    val coerced = coerceToolsPerRow(count)
    sharedPreferences.edit().putInt(PREF_KEY_TOOLS_PER_ROW, coerced).apply()
    _toolsPerRowFlow.value = coerced
  }

  override fun getToolOrder(): List<Tool> {
    val raw = sharedPreferences.getString(PREF_KEY_TOOL_ORDER, null)
    return parseToolOrder(raw)
  }

  override fun setToolOrder(tools: List<Tool>) {
    val sanitized = tools.filter { it != Tool.SETTINGS } + Tool.SETTINGS
    val serialized = serializeToolOrder(sanitized)
    sharedPreferences.edit().putString(PREF_KEY_TOOL_ORDER, serialized).apply()
    _toolOrderFlow.value = sanitized
  }

  override fun getThemeSettings(): ToolboxThemeSettings = _themeSettingsFlow.value

  override fun updateThemeSettings(transform: (ToolboxThemeSettings) -> ToolboxThemeSettings) {
    val current = _themeSettingsFlow.value
    val next = transform(current)
    applyThemeSettingsSnapshot(
      target = next,
      persistToPrefs = true,
      refreshWidgets = true,
    )
  }

  override fun getThemeMode(): ThemeMode {
    val raw = sharedPreferences.getString(PREF_KEY_THEME_MODE, null) ?: return ThemeMode.SYSTEM
    return try {
      ThemeMode.valueOf(raw)
    } catch (_: IllegalArgumentException) {
      ThemeMode.SYSTEM
    }
  }

  override fun setThemeMode(mode: ThemeMode) {
    // Persist key even if equal to default on first write, while batching state/widget updates
    if (!sharedPreferences.contains(PREF_KEY_THEME_MODE) && _themeSettingsFlow.value.themeMode == mode) {
      isApplyingThemePreferencesBatch = true
      try {
        sharedPreferences.edit().putString(PREF_KEY_THEME_MODE, mode.name).apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }
    updateThemeSettings { it.copy(themeMode = mode) }
  }

  override fun getThemeColor(): String {
    return sharedPreferences.getString(PREF_KEY_THEME_COLOR, DEFAULT_THEME_COLOR_SYSTEM)
      ?: DEFAULT_THEME_COLOR_SYSTEM
  }

  override fun setThemeColor(color: String) {
    if (!sharedPreferences.contains(PREF_KEY_THEME_COLOR) && _themeSettingsFlow.value.themeColor == color) {
      isApplyingThemePreferencesBatch = true
      try {
        sharedPreferences.edit().putString(PREF_KEY_THEME_COLOR, color).apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }
    updateThemeSettings { current ->
      if (isExplicitMusicThemeColorOption(color)) {
        current.copy(
          themeColor = color,
          musicPlayerColorOption = color,
          musicPlayerThemeEnabled = true,
        )
      } else {
        current.copy(themeColor = color)
      }
    }
  }

  override fun getMusicPlayerThemeEnabled(): Boolean {
    return sharedPreferences.getBoolean(
      PREF_KEY_MUSIC_PLAYER_THEME_ENABLED,
      DEFAULT_MUSIC_PLAYER_THEME_ENABLED
    )
  }

  override fun setMusicPlayerThemeEnabled(enabled: Boolean) {
    if (!sharedPreferences.contains(PREF_KEY_MUSIC_PLAYER_THEME_ENABLED) && _themeSettingsFlow.value.musicPlayerThemeEnabled == enabled) {
      isApplyingThemePreferencesBatch = true
      try {
        sharedPreferences.edit().putBoolean(PREF_KEY_MUSIC_PLAYER_THEME_ENABLED, enabled).apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }
    updateThemeSettings { it.copy(musicPlayerThemeEnabled = enabled) }
  }

  override fun getMusicPlayerColorOption(): String {
    return sanitizeMusicPlayerColorOption(
      sharedPreferences.getString(PREF_KEY_MUSIC_PLAYER_COLOR_OPTION, null),
    )
  }

  override fun setMusicPlayerColorOption(option: String) {
    val sanitized = sanitizeMusicPlayerColorOption(option)
    if (!sharedPreferences.contains(PREF_KEY_MUSIC_PLAYER_COLOR_OPTION) && _themeSettingsFlow.value.musicPlayerColorOption == sanitized) {
      isApplyingThemePreferencesBatch = true
      try {
        sharedPreferences.edit().putString(PREF_KEY_MUSIC_PLAYER_COLOR_OPTION, sanitized).apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }
    updateThemeSettings { it.copy(musicPlayerColorOption = sanitized) }
  }

  override fun getAccentColor(): String {
    return sharedPreferences.getString(PREF_KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR_AUTO)
      ?: DEFAULT_ACCENT_COLOR_AUTO
  }

  override fun setAccentColor(color: String) {
    if (!sharedPreferences.contains(PREF_KEY_ACCENT_COLOR) && _themeSettingsFlow.value.accentColor == color) {
      isApplyingThemePreferencesBatch = true
      try {
        sharedPreferences.edit().putString(PREF_KEY_ACCENT_COLOR, color).apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }
    updateThemeSettings { it.copy(accentColor = color) }
  }

  override fun getBackgroundTexture(): BackgroundTexture {
    val raw = sharedPreferences.getString(PREF_KEY_BACKGROUND_TEXTURE, null)
    return BackgroundTexture.fromPrefValue(raw)
  }

  override fun setBackgroundTexture(texture: BackgroundTexture) {
    if (!sharedPreferences.contains(PREF_KEY_BACKGROUND_TEXTURE) && _themeSettingsFlow.value.backgroundTexture == texture) {
      isApplyingThemePreferencesBatch = true
      try {
        sharedPreferences.edit().putString(PREF_KEY_BACKGROUND_TEXTURE, texture.name).apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }
    updateThemeSettings { it.copy(backgroundTexture = texture) }
  }

  override fun getHexagonIconButtons(): Boolean {
    return sharedPreferences.getBoolean(PREF_KEY_HEXAGON_ICON_BUTTONS, DEFAULT_HEXAGON_ICON_BUTTONS)
  }

  override fun setHexagonIconButtons(enabled: Boolean) {
    if (!sharedPreferences.contains(PREF_KEY_HEXAGON_ICON_BUTTONS) && _themeSettingsFlow.value.hexagonIconButtons == enabled) {
      isApplyingThemePreferencesBatch = true
      try {
        sharedPreferences.edit().putBoolean(PREF_KEY_HEXAGON_ICON_BUTTONS, enabled).apply()
      } finally {
        isApplyingThemePreferencesBatch = false
      }
    }
    updateThemeSettings { it.copy(hexagonIconButtons = enabled) }
  }

  override fun getHiddenTools(): Set<Tool> {
    val raw = sharedPreferences.getString(PREF_KEY_HIDDEN_TOOLS, null)
    return parseHiddenTools(raw)
  }

  override fun setHiddenTools(tools: Set<Tool>) {
    val sanitized = tools.filter { it != Tool.SETTINGS }.toSet()
    val serialized = serializeHiddenTools(sanitized)
    sharedPreferences.edit()
      .putString(PREF_KEY_HIDDEN_TOOLS, serialized)
      .apply()
    _hiddenToolsFlow.value = sanitized
  }

  override fun getToolSorting(): ToolSortingOption {
    val raw = sharedPreferences.getString(PREF_KEY_TOOL_SORTING, null) ?: return ToolSortingOption.USER_CHOICE
    return try {
      ToolSortingOption.valueOf(raw)
    } catch (_: IllegalArgumentException) {
      ToolSortingOption.USER_CHOICE
    }
  }

  override fun setToolSorting(sorting: ToolSortingOption) {
    sharedPreferences.edit().putString(PREF_KEY_TOOL_SORTING, sorting.name).apply()
    _toolSortingFlow.value = sorting
  }

  override fun getToolSortOrder(): ToolSortOrder {
    val raw = sharedPreferences.getString(PREF_KEY_TOOL_SORT_ORDER, null) ?: return ToolSortOrder.ASCENDING
    return try {
      ToolSortOrder.valueOf(raw)
    } catch (_: IllegalArgumentException) {
      ToolSortOrder.ASCENDING
    }
  }

  override fun setToolSortOrder(order: ToolSortOrder) {
    sharedPreferences.edit().putString(PREF_KEY_TOOL_SORT_ORDER, order.name).apply()
    _toolSortOrderFlow.value = order
  }

  override fun getCategorySorting(): CategorySortingOption {
    val raw = sharedPreferences.getString(PREF_KEY_CATEGORY_SORTING, null) ?: return CategorySortingOption.MANUAL
    return try {
      CategorySortingOption.valueOf(raw)
    } catch (_: IllegalArgumentException) {
      CategorySortingOption.MANUAL
    }
  }

  override fun setCategorySorting(sorting: CategorySortingOption) {
    sharedPreferences.edit().putString(PREF_KEY_CATEGORY_SORTING, sorting.name).apply()
    _categorySortingFlow.value = sorting
  }

  override fun getCategoryToolSorting(): CategoryToolSortingOption {
    val raw = sharedPreferences.getString(PREF_KEY_CATEGORY_TOOL_SORTING, null) ?: return CategoryToolSortingOption.MANUAL
    return try {
      CategoryToolSortingOption.valueOf(raw)
    } catch (_: IllegalArgumentException) {
      CategoryToolSortingOption.MANUAL
    }
  }

  override fun setCategoryToolSorting(sorting: CategoryToolSortingOption) {
    sharedPreferences.edit().putString(PREF_KEY_CATEGORY_TOOL_SORTING, sorting.name).apply()
    _categoryToolSortingFlow.value = sorting
  }

  override fun getToolUsageCounts(): Map<Tool, Int> {
    val raw = sharedPreferences.getString(PREF_KEY_TOOL_USAGE, null)
    return parseToolUsage(raw)
  }

  override fun setToolUsageCounts(usageCounts: Map<Tool, Int>) {
    val sanitized = usageCounts.filter { it.value > 0 }
    if (sanitized.isEmpty()) {
      sharedPreferences.edit().remove(PREF_KEY_TOOL_USAGE).apply()
    } else {
      sharedPreferences.edit().putString(PREF_KEY_TOOL_USAGE, serializeToolUsage(sanitized)).apply()
    }
    _toolUsageCountsFlow.value = sanitized
  }

  override fun incrementToolUsage(tool: Tool) {
    val current = getToolUsageCounts().toMutableMap()
    val updated = (current[tool] ?: 0) + 1
    current[tool] = updated
    sharedPreferences.edit().putString(PREF_KEY_TOOL_USAGE, serializeToolUsage(current)).apply()
    _toolUsageCountsFlow.value = current
    val now = System.currentTimeMillis()
    AppPermission.permissionsForTool(tool).forEach { perm ->
      if (isPermissionGranted(perm)) {
        recordPermissionUsage(perm, tool, now)
      }
    }
  }

  override fun resetToolUsage() {
    sharedPreferences.edit().remove(PREF_KEY_TOOL_USAGE).apply()
    _toolUsageCountsFlow.value = emptyMap()
  }

  override fun getPermissionGrantStates(): Map<AppPermission, Boolean> {
    val raw = sharedPreferences.getString(PREF_KEY_PERMISSION_STATES, null)
    return parsePermissionStates(raw)
  }

  override fun setPermissionGranted(permission: AppPermission, granted: Boolean) {
    val updated = getPermissionGrantStates().toMutableMap()
    updated[permission] = granted
    sharedPreferences.edit()
      .putString(PREF_KEY_PERMISSION_STATES, serializePermissionStates(updated))
      .apply()
    _permissionGrantStatesFlow.value = updated
    NavigationPreferencesBridge.permissionGrantStates = updated
  }

  override fun setPermissionGrantStates(states: Map<AppPermission, Boolean>) {
    val normalized = AppPermission.entries.associateWith { states[it] != false }
    sharedPreferences.edit()
      .putString(PREF_KEY_PERMISSION_STATES, serializePermissionStates(normalized))
      .apply()
    _permissionGrantStatesFlow.value = normalized
    NavigationPreferencesBridge.permissionGrantStates = normalized
  }

  override fun getPermissionUsageStats(): Map<AppPermission, Map<Tool, PermissionToolUsageStat>> {
    val raw = sharedPreferences.getString(PREF_KEY_PERMISSION_USAGE, null)
    return parsePermissionUsage(raw)
  }

  override fun setPermissionUsageStats(stats: Map<AppPermission, Map<Tool, PermissionToolUsageStat>>) {
    val serialized = serializePermissionUsage(stats)
    if (serialized.isEmpty()) {
      sharedPreferences.edit().remove(PREF_KEY_PERMISSION_USAGE).apply()
    } else {
      sharedPreferences.edit().putString(PREF_KEY_PERMISSION_USAGE, serialized).apply()
    }
    _permissionUsageStatsFlow.value = parsePermissionUsage(serialized)
  }

  override fun recordPermissionUsage(
    permission: AppPermission,
    tool: Tool,
    timestampMs: Long,
  ) {
    if (!isPermissionGranted(permission)) return
    val current = getPermissionUsageStats().mapValues { it.value.toMutableMap() }.toMutableMap()
    val toolMap = current.getOrPut(permission) { mutableMapOf() }
    val existing = toolMap[tool]
    val newCount = (existing?.useCount ?: 0) + 1
    val newTimestamp = maxOf(existing?.lastUsedTimestampMs ?: 0L, timestampMs)
    toolMap[tool] = PermissionToolUsageStat(
      permission = permission,
      tool = tool,
      useCount = newCount,
      lastUsedTimestampMs = newTimestamp,
    )
    val ImmutableCopy = current.mapValues { it.value.toMap() }
    sharedPreferences.edit()
      .putString(PREF_KEY_PERMISSION_USAGE, serializePermissionUsage(ImmutableCopy))
      .apply()
    _permissionUsageStatsFlow.value = ImmutableCopy
  }

  override fun resetPermissionUsage() {
    sharedPreferences.edit().remove(PREF_KEY_PERMISSION_USAGE).apply()
    _permissionUsageStatsFlow.value = emptyMap()
  }

  override fun getLastOpenedTool(): Tool? {
    val raw = sharedPreferences.getString(PREF_KEY_LAST_OPENED_TOOL, null)
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
      ?: return null
    return try {
      Tool.valueOf(raw)
    } catch (_: IllegalArgumentException) {
      null
    }
  }

  override fun setLastOpenedTool(tool: Tool?) {
    if (tool == null) {
      sharedPreferences.edit().remove(PREF_KEY_LAST_OPENED_TOOL).apply()
    } else {
      sharedPreferences.edit().putString(PREF_KEY_LAST_OPENED_TOOL, tool.name).apply()
    }
    _lastOpenedToolFlow.value = tool
  }

  override fun getErrorLogs(): List<ErrorLogEntry> {
    val raw = sharedPreferences.getString(PREF_KEY_ERROR_LOGS, null)
    return parseErrorLogs(raw)
  }

  override fun setErrorLogs(logs: List<ErrorLogEntry>) {
    val trimmed = logs.filter { it.message.isNotBlank() }.takeLast(MAX_ERROR_LOG_ENTRIES)
    if (trimmed.isEmpty()) {
      sharedPreferences.edit().remove(PREF_KEY_ERROR_LOGS).apply()
    } else {
      sharedPreferences.edit().putString(PREF_KEY_ERROR_LOGS, serializeErrorLogs(trimmed)).apply()
    }
    _errorLogsFlow.value = trimmed
    NavigationPreferencesBridge.errorLogs = trimmed
  }

  override fun clearErrorLogs() {
    sharedPreferences.edit().remove(PREF_KEY_ERROR_LOGS).apply()
    _errorLogsFlow.value = emptyList()
    NavigationPreferencesBridge.errorLogs = emptyList()
  }

  override fun getDonateEasterEggLastTriggeredMs(): Long {
    return sharedPreferences.getLong(PREF_KEY_DONATE_EASTER_EGG_LAST_TRIGGERED_MS, 0L)
      .coerceAtLeast(0L)
  }

  override fun setDonateEasterEggLastTriggeredMs(timestampMs: Long) {
    val sanitized = timestampMs.coerceAtLeast(0L)
    if (sanitized == 0L) {
      sharedPreferences.edit().remove(PREF_KEY_DONATE_EASTER_EGG_LAST_TRIGGERED_MS).apply()
    } else {
      sharedPreferences.edit().putLong(PREF_KEY_DONATE_EASTER_EGG_LAST_TRIGGERED_MS, sanitized).apply()
    }
    _donateEasterEggLastTriggeredMsFlow.value = sanitized
  }

  override fun getFeedbackDevilAngelLastTriggeredMs(): Long {
    return sharedPreferences.getLong(PREF_KEY_FEEDBACK_DEVIL_ANGEL_LAST_TRIGGERED_MS, 0L)
      .coerceAtLeast(0L)
  }

  override fun setFeedbackDevilAngelLastTriggeredMs(timestampMs: Long) {
    val sanitized = timestampMs.coerceAtLeast(0L)
    if (sanitized == 0L) {
      sharedPreferences.edit().remove(PREF_KEY_FEEDBACK_DEVIL_ANGEL_LAST_TRIGGERED_MS).apply()
    } else {
      sharedPreferences.edit().putLong(PREF_KEY_FEEDBACK_DEVIL_ANGEL_LAST_TRIGGERED_MS, sanitized).apply()
    }
    _feedbackDevilAngelLastTriggeredMsFlow.value = sanitized
  }

  companion object {
    private val instancesLock = Any()
    private val instancesByContext = WeakHashMap<Context, DefaultNavigationPreferencesRepository>()

    fun getInstance(context: Context): DefaultNavigationPreferencesRepository {
      val appCtx = context.applicationContext ?: context
      synchronized(instancesLock) {
        return instancesByContext.getOrPut(appCtx) {
          DefaultNavigationPreferencesRepository(appCtx)
        }
      }
    }
  }
}

/**
 * In-memory implementation of [NavigationPreferencesRepository] useful for testing and Compose Previews.
 */
class InMemoryNavigationPreferencesRepository(
  initialToolsPerRow: Int = DEFAULT_TOOLS_PER_ROW,
  initialToolOrder: List<Tool> = Tool.entries.filter { it != Tool.SETTINGS } + Tool.SETTINGS,
  initialThemeMode: ThemeMode = ThemeMode.SYSTEM,
  initialThemeColor: String = DEFAULT_THEME_COLOR_SYSTEM,
  initialMusicPlayerThemeEnabled: Boolean = DEFAULT_MUSIC_PLAYER_THEME_ENABLED,
  initialMusicPlayerColorOption: String = if (
    initialThemeColor == THEME_COLOR_MUSIC_PLAYER ||
    initialThemeColor == THEME_COLOR_MUSIC_SECONDARY ||
    initialThemeColor == THEME_COLOR_MUSIC_ACCENT
  ) {
    initialThemeColor
  } else {
    DEFAULT_MUSIC_PLAYER_COLOR_OPTION
  },
  initialAccentColor: String = DEFAULT_ACCENT_COLOR_AUTO,
  initialBackgroundTexture: BackgroundTexture = DEFAULT_BACKGROUND_TEXTURE,
  initialHexagonIconButtons: Boolean = DEFAULT_HEXAGON_ICON_BUTTONS,
  initialHiddenTools: Set<Tool> = DEFAULT_HIDDEN_TOOLS,
  initialToolSorting: ToolSortingOption = ToolSortingOption.USER_CHOICE,
  initialToolSortOrder: ToolSortOrder = ToolSortOrder.ASCENDING,
  initialCategorySorting: CategorySortingOption = CategorySortingOption.MANUAL,
  initialCategoryToolSorting: CategoryToolSortingOption = CategoryToolSortingOption.MANUAL,
  initialToolUsage: Map<Tool, Int> = emptyMap(),
  initialPermissionStates: Map<AppPermission, Boolean> = AppPermission.entries.associateWith { true },
  initialPermissionUsage: Map<AppPermission, Map<Tool, PermissionToolUsageStat>> = emptyMap(),
  initialLastOpenedTool: Tool? = null,
  initialErrorLogs: List<ErrorLogEntry> = emptyList(),
  initialDonateEasterEggLastTriggeredMs: Long = 0L,
  initialFeedbackDevilAngelLastTriggeredMs: Long = 0L,
) : NavigationPreferencesRepository {
  private val _toolsPerRowFlow = MutableStateFlow(coerceToolsPerRow(initialToolsPerRow))
  override val toolsPerRowFlow: StateFlow<Int> = _toolsPerRowFlow.asStateFlow()

  private val _toolOrderFlow = MutableStateFlow(
    initialToolOrder.filter { it != Tool.SETTINGS } + Tool.SETTINGS
  )
  override val toolOrderFlow: StateFlow<List<Tool>> = _toolOrderFlow.asStateFlow()

  private val _themeSettingsFlow = MutableStateFlow(
    ToolboxThemeSettings(
      themeMode = initialThemeMode,
      themeColor = initialThemeColor,
      accentColor = initialAccentColor,
      musicPlayerThemeEnabled = initialMusicPlayerThemeEnabled,
      musicPlayerColorOption = sanitizeMusicPlayerColorOption(initialMusicPlayerColorOption),
      backgroundTexture = initialBackgroundTexture,
      hexagonIconButtons = initialHexagonIconButtons,
    )
  )
  override val themeSettingsFlow: StateFlow<ToolboxThemeSettings> = _themeSettingsFlow.asStateFlow()

  private val _themeModeFlow = MutableStateFlow(_themeSettingsFlow.value.themeMode)
  override val themeModeFlow: StateFlow<ThemeMode> = _themeModeFlow.asStateFlow()

  private val _themeColorFlow = MutableStateFlow(_themeSettingsFlow.value.themeColor)
  override val themeColorFlow: StateFlow<String> = _themeColorFlow.asStateFlow()

  private val _musicPlayerThemeEnabledFlow = MutableStateFlow(_themeSettingsFlow.value.musicPlayerThemeEnabled)
  override val musicPlayerThemeEnabledFlow: StateFlow<Boolean> = _musicPlayerThemeEnabledFlow.asStateFlow()

  private val _musicPlayerColorOptionFlow = MutableStateFlow(_themeSettingsFlow.value.musicPlayerColorOption)
  override val musicPlayerColorOptionFlow: StateFlow<String> = _musicPlayerColorOptionFlow.asStateFlow()

  private val _accentColorFlow = MutableStateFlow(_themeSettingsFlow.value.accentColor)
  override val accentColorFlow: StateFlow<String> = _accentColorFlow.asStateFlow()

  private val _backgroundTextureFlow = MutableStateFlow(_themeSettingsFlow.value.backgroundTexture)
  override val backgroundTextureFlow: StateFlow<BackgroundTexture> = _backgroundTextureFlow.asStateFlow()

  private val _hexagonIconButtonsFlow = MutableStateFlow(_themeSettingsFlow.value.hexagonIconButtons)
  override val hexagonIconButtonsFlow: StateFlow<Boolean> = _hexagonIconButtonsFlow.asStateFlow()

  init {
    NavigationPreferencesBridge.themeSettings = _themeSettingsFlow.value
  }

  private val _hiddenToolsFlow = MutableStateFlow(initialHiddenTools.filter { it != Tool.SETTINGS }.toSet())
  override val hiddenToolsFlow: StateFlow<Set<Tool>> = _hiddenToolsFlow.asStateFlow()

  private val _toolSortingFlow = MutableStateFlow(initialToolSorting)
  override val toolSortingFlow: StateFlow<ToolSortingOption> = _toolSortingFlow.asStateFlow()

  private val _toolSortOrderFlow = MutableStateFlow(initialToolSortOrder)
  override val toolSortOrderFlow: StateFlow<ToolSortOrder> = _toolSortOrderFlow.asStateFlow()

  private val _categorySortingFlow = MutableStateFlow(initialCategorySorting)
  override val categorySortingFlow: StateFlow<CategorySortingOption> = _categorySortingFlow.asStateFlow()

  private val _categoryToolSortingFlow = MutableStateFlow(initialCategoryToolSorting)
  override val categoryToolSortingFlow: StateFlow<CategoryToolSortingOption> = _categoryToolSortingFlow.asStateFlow()

  private val _toolUsageCountsFlow = MutableStateFlow(initialToolUsage)
  override val toolUsageCountsFlow: StateFlow<Map<Tool, Int>> = _toolUsageCountsFlow.asStateFlow()

  private val _permissionGrantStatesFlow = MutableStateFlow(
    AppPermission.entries.associateWith { initialPermissionStates[it] != false }
  )
  override val permissionGrantStatesFlow: StateFlow<Map<AppPermission, Boolean>> =
    _permissionGrantStatesFlow.asStateFlow()

  private val _permissionUsageStatsFlow = MutableStateFlow(initialPermissionUsage)
  override val permissionUsageStatsFlow: StateFlow<Map<AppPermission, Map<Tool, PermissionToolUsageStat>>> =
    _permissionUsageStatsFlow.asStateFlow()

  private val _lastOpenedToolFlow = MutableStateFlow(initialLastOpenedTool)
  override val lastOpenedToolFlow: StateFlow<Tool?> = _lastOpenedToolFlow.asStateFlow()

  private val _errorLogsFlow = MutableStateFlow(
    initialErrorLogs.filter { it.message.isNotBlank() }.takeLast(MAX_ERROR_LOG_ENTRIES)
  )
  override val errorLogsFlow: StateFlow<List<ErrorLogEntry>> = _errorLogsFlow.asStateFlow()

  private val _donateEasterEggLastTriggeredMsFlow = MutableStateFlow(
    initialDonateEasterEggLastTriggeredMs.coerceAtLeast(0L)
  )
  override val donateEasterEggLastTriggeredMsFlow: StateFlow<Long> =
    _donateEasterEggLastTriggeredMsFlow.asStateFlow()

  private val _feedbackDevilAngelLastTriggeredMsFlow = MutableStateFlow(
    initialFeedbackDevilAngelLastTriggeredMs.coerceAtLeast(0L)
  )
  override val feedbackDevilAngelLastTriggeredMsFlow: StateFlow<Long> =
    _feedbackDevilAngelLastTriggeredMsFlow.asStateFlow()

  init {
    NavigationPreferencesBridge.permissionGrantStates = _permissionGrantStatesFlow.value
    NavigationPreferencesBridge.errorLogs = _errorLogsFlow.value
    NavigationPreferencesBridge.activeRepository = this
  }

  override fun getToolsPerRow(): Int = _toolsPerRowFlow.value

  override fun setToolsPerRow(count: Int) {
    _toolsPerRowFlow.value = coerceToolsPerRow(count)
  }

  override fun getToolOrder(): List<Tool> = _toolOrderFlow.value

  override fun setToolOrder(tools: List<Tool>) {
    _toolOrderFlow.value = tools.filter { it != Tool.SETTINGS } + Tool.SETTINGS
  }

  override fun getThemeSettings(): ToolboxThemeSettings = _themeSettingsFlow.value

  override fun updateThemeSettings(transform: (ToolboxThemeSettings) -> ToolboxThemeSettings) {
    val current = _themeSettingsFlow.value
    val next = transform(current)
    val sanitized = next.copy(
      musicPlayerColorOption = sanitizeMusicPlayerColorOption(next.musicPlayerColorOption),
    )
    if (sanitized == current && NavigationPreferencesBridge.themeSettings == sanitized) return
    Snapshot.withMutableSnapshot {
      NavigationPreferencesBridge.themeSettings = sanitized
    }
    _themeSettingsFlow.value = sanitized
    if (_themeModeFlow.value != sanitized.themeMode) _themeModeFlow.value = sanitized.themeMode
    if (_themeColorFlow.value != sanitized.themeColor) _themeColorFlow.value = sanitized.themeColor
    if (_musicPlayerThemeEnabledFlow.value != sanitized.musicPlayerThemeEnabled) {
      _musicPlayerThemeEnabledFlow.value = sanitized.musicPlayerThemeEnabled
    }
    if (_musicPlayerColorOptionFlow.value != sanitized.musicPlayerColorOption) {
      _musicPlayerColorOptionFlow.value = sanitized.musicPlayerColorOption
    }
    if (_accentColorFlow.value != sanitized.accentColor) _accentColorFlow.value = sanitized.accentColor
    if (_backgroundTextureFlow.value != sanitized.backgroundTexture) {
      _backgroundTextureFlow.value = sanitized.backgroundTexture
    }
    if (_hexagonIconButtonsFlow.value != sanitized.hexagonIconButtons) {
      _hexagonIconButtonsFlow.value = sanitized.hexagonIconButtons
    }
  }

  override fun getThemeMode(): ThemeMode = _themeSettingsFlow.value.themeMode

  override fun setThemeMode(mode: ThemeMode) {
    updateThemeSettings { it.copy(themeMode = mode) }
  }

  override fun getThemeColor(): String = _themeSettingsFlow.value.themeColor

  override fun setThemeColor(color: String) {
    updateThemeSettings { current ->
      if (isExplicitMusicThemeColorOption(color)) {
        current.copy(
          themeColor = color,
          musicPlayerColorOption = color,
          musicPlayerThemeEnabled = true,
        )
      } else {
        current.copy(themeColor = color)
      }
    }
  }

  override fun getMusicPlayerThemeEnabled(): Boolean = _themeSettingsFlow.value.musicPlayerThemeEnabled

  override fun setMusicPlayerThemeEnabled(enabled: Boolean) {
    updateThemeSettings { it.copy(musicPlayerThemeEnabled = enabled) }
  }

  override fun getMusicPlayerColorOption(): String = _themeSettingsFlow.value.musicPlayerColorOption

  override fun setMusicPlayerColorOption(option: String) {
    val sanitized = sanitizeMusicPlayerColorOption(option)
    updateThemeSettings { it.copy(musicPlayerColorOption = sanitized) }
  }

  override fun getAccentColor(): String = _themeSettingsFlow.value.accentColor

  override fun setAccentColor(color: String) {
    updateThemeSettings { it.copy(accentColor = color) }
  }

  override fun getBackgroundTexture(): BackgroundTexture = _themeSettingsFlow.value.backgroundTexture

  override fun setBackgroundTexture(texture: BackgroundTexture) {
    updateThemeSettings { it.copy(backgroundTexture = texture) }
  }

  override fun getHexagonIconButtons(): Boolean = _themeSettingsFlow.value.hexagonIconButtons

  override fun setHexagonIconButtons(enabled: Boolean) {
    updateThemeSettings { it.copy(hexagonIconButtons = enabled) }
  }

  override fun getHiddenTools(): Set<Tool> = _hiddenToolsFlow.value

  override fun setHiddenTools(tools: Set<Tool>) {
    _hiddenToolsFlow.value = tools.filter { it != Tool.SETTINGS }.toSet()
  }

  override fun getToolSorting(): ToolSortingOption = _toolSortingFlow.value

  override fun setToolSorting(sorting: ToolSortingOption) {
    _toolSortingFlow.value = sorting
  }

  override fun getToolSortOrder(): ToolSortOrder = _toolSortOrderFlow.value

  override fun setToolSortOrder(order: ToolSortOrder) {
    _toolSortOrderFlow.value = order
  }

  override fun getCategorySorting(): CategorySortingOption = _categorySortingFlow.value

  override fun setCategorySorting(sorting: CategorySortingOption) {
    _categorySortingFlow.value = sorting
  }

  override fun getCategoryToolSorting(): CategoryToolSortingOption = _categoryToolSortingFlow.value

  override fun setCategoryToolSorting(sorting: CategoryToolSortingOption) {
    _categoryToolSortingFlow.value = sorting
  }

  override fun getToolUsageCounts(): Map<Tool, Int> = _toolUsageCountsFlow.value

  override fun setToolUsageCounts(usageCounts: Map<Tool, Int>) {
    _toolUsageCountsFlow.value = usageCounts.filter { it.value > 0 }
  }

  override fun incrementToolUsage(tool: Tool) {
    val current = _toolUsageCountsFlow.value.toMutableMap()
    current[tool] = (current[tool] ?: 0) + 1
    _toolUsageCountsFlow.value = current
    val now = System.currentTimeMillis()
    AppPermission.permissionsForTool(tool).forEach { perm ->
      if (isPermissionGranted(perm)) {
        recordPermissionUsage(perm, tool, now)
      }
    }
  }

  override fun resetToolUsage() {
    _toolUsageCountsFlow.value = emptyMap()
  }

  override fun getPermissionGrantStates(): Map<AppPermission, Boolean> =
    _permissionGrantStatesFlow.value

  override fun setPermissionGranted(permission: AppPermission, granted: Boolean) {
    val updated = _permissionGrantStatesFlow.value.toMutableMap()
    updated[permission] = granted
    _permissionGrantStatesFlow.value = updated
    NavigationPreferencesBridge.permissionGrantStates = updated
  }

  override fun setPermissionGrantStates(states: Map<AppPermission, Boolean>) {
    val normalized = AppPermission.entries.associateWith { states[it] != false }
    _permissionGrantStatesFlow.value = normalized
    NavigationPreferencesBridge.permissionGrantStates = normalized
  }

  override fun getPermissionUsageStats(): Map<AppPermission, Map<Tool, PermissionToolUsageStat>> =
    _permissionUsageStatsFlow.value

  override fun setPermissionUsageStats(stats: Map<AppPermission, Map<Tool, PermissionToolUsageStat>>) {
    _permissionUsageStatsFlow.value = stats
  }

  override fun recordPermissionUsage(
    permission: AppPermission,
    tool: Tool,
    timestampMs: Long,
  ) {
    if (!isPermissionGranted(permission)) return
    val current = _permissionUsageStatsFlow.value.mapValues { it.value.toMutableMap() }.toMutableMap()
    val toolMap = current.getOrPut(permission) { mutableMapOf() }
    val existing = toolMap[tool]
    val newCount = (existing?.useCount ?: 0) + 1
    val newTimestamp = maxOf(existing?.lastUsedTimestampMs ?: 0L, timestampMs)
    toolMap[tool] = PermissionToolUsageStat(
      permission = permission,
      tool = tool,
      useCount = newCount,
      lastUsedTimestampMs = newTimestamp,
    )
    _permissionUsageStatsFlow.value = current.mapValues { it.value.toMap() }
  }

  override fun resetPermissionUsage() {
    _permissionUsageStatsFlow.value = emptyMap()
  }

  override fun getLastOpenedTool(): Tool? = _lastOpenedToolFlow.value

  override fun setLastOpenedTool(tool: Tool?) {
    _lastOpenedToolFlow.value = tool
  }

  override fun getErrorLogs(): List<ErrorLogEntry> = _errorLogsFlow.value

  override fun setErrorLogs(logs: List<ErrorLogEntry>) {
    val trimmed = logs.filter { it.message.isNotBlank() }.takeLast(MAX_ERROR_LOG_ENTRIES)
    _errorLogsFlow.value = trimmed
    NavigationPreferencesBridge.errorLogs = trimmed
  }

  override fun clearErrorLogs() {
    _errorLogsFlow.value = emptyList()
    NavigationPreferencesBridge.errorLogs = emptyList()
  }

  override fun getDonateEasterEggLastTriggeredMs(): Long = _donateEasterEggLastTriggeredMsFlow.value

  override fun setDonateEasterEggLastTriggeredMs(timestampMs: Long) {
    _donateEasterEggLastTriggeredMsFlow.value = timestampMs.coerceAtLeast(0L)
  }

  override fun getFeedbackDevilAngelLastTriggeredMs(): Long =
    _feedbackDevilAngelLastTriggeredMsFlow.value

  override fun setFeedbackDevilAngelLastTriggeredMs(timestampMs: Long) {
    _feedbackDevilAngelLastTriggeredMsFlow.value = timestampMs.coerceAtLeast(0L)
  }
}

/**
 * Remembers a [NavigationPreferencesRepository] instance scoped to the current composition.
 * Returns an [InMemoryNavigationPreferencesRepository] in inspection mode (Compose preview).
 */
@Composable
fun rememberNavigationPreferencesRepository(): NavigationPreferencesRepository {
  val isInspection = LocalInspectionMode.current
  val context = LocalContext.current
  return remember(isInspection, context) {
    if (isInspection) {
      InMemoryNavigationPreferencesRepository()
    } else {
      DefaultNavigationPreferencesRepository.getInstance(context)
    }
  }
}

