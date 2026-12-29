package dev.knoir.toolbox.ui.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.ErrorLogManager
import dev.knoir.toolbox.ui.main.FALLBACK_THEME_COLOR_HEX
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import dev.knoir.toolbox.ui.main.rememberNavigationPreferencesRepository
import dev.knoir.toolbox.ui.settings.AppSettingsConfig
import dev.knoir.toolbox.ui.settings.LocalAppSettingsConfig
import dev.knoir.toolbox.ui.settings.ModularSettingsScreen
import dev.knoir.toolbox.ui.settings.SettingsSubpage
import dev.knoir.toolbox.ui.settings.openPermissionSystemSettings
import dev.knoir.toolbox.ui.theme.ToolboxFallbackPurple
import dev.knoir.toolbox.ui.theme.parseHexColor
import kotlin.random.Random

data class ColorPreset(
  val name: String,
  val hex: String,
  val color: Color,
  val isFallbackDefault: Boolean = false,
)

val PRESET_COLORS = listOf(
  ColorPreset("Purple (Default)", FALLBACK_THEME_COLOR_HEX, ToolboxFallbackPurple, isFallbackDefault = true),
  ColorPreset("Ocean Blue", "#00668B", Color(0xFF00668B)),
  ColorPreset("Forest Green", "#386A20", Color(0xFF386A20)),
  ColorPreset("Amber Orange", "#E65100", Color(0xFFE65100)),
  ColorPreset("Crimson Red", "#B3261E", Color(0xFFB3261E)),
  ColorPreset("Teal", "#006A60", Color(0xFF006A60)),
  ColorPreset("Rose Pink", "#984061", Color(0xFF984061)),
  ColorPreset("Indigo", "#3F51B5", Color(0xFF3F51B5)),
)

val ACCENT_PRESET_COLORS = listOf(
  ColorPreset("Amber Orange", "#E65100", Color(0xFFE65100)),
  ColorPreset("Ocean Blue", "#00668B", Color(0xFF00668B)),
  ColorPreset("Forest Green", "#386A20", Color(0xFF386A20)),
  ColorPreset("Crimson Red", "#B3261E", Color(0xFFB3261E)),
  ColorPreset("Teal", "#006A60", Color(0xFF006A60)),
  ColorPreset("Rose Pink", "#984061", Color(0xFF984061)),
  ColorPreset("Purple", FALLBACK_THEME_COLOR_HEX, ToolboxFallbackPurple),
  ColorPreset("Indigo", "#3F51B5", Color(0xFF3F51B5)),
  ColorPreset("Coral", "#FF6B57", Color(0xFFFF6B57)),
  ColorPreset("Gold", "#FFA000", Color(0xFFFFA000)),
)

internal fun resolveInitialCustomHexInput(pref: String?): String {
  if (pref.isNullOrBlank()) return ""
  return if (parseHexColor(pref) != null) pref else ""
}

internal fun sanitizeCustomHexFieldInput(input: String): String {
  if (input.isEmpty()) return ""
  return if (input.startsWith("#")) input else "#$input"
}

const val GITHUB_NEW_ISSUE_URL = "https://github.com/Knoir-0/toolbox/issues/new"
const val GITHUB_REPORT_BUG_URL = GITHUB_NEW_ISSUE_URL
const val GITHUB_REQUEST_FEATURE_URL = GITHUB_NEW_ISSUE_URL
const val DONATE_URL = "https://buymeacoffee.com/knoir.0"

fun openExternalUrl(context: Context, url: String) {
  try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  } catch (e: Exception) {
    ErrorLogManager.logError(
      throwable = e,
      source = "Settings",
      customMessage = "Unable to open external link: $url",
      context = context,
    )
    Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
  }
}

fun openAppPermissionSystemSettings(context: Context, permission: AppPermission) {
  openPermissionSystemSettings(
    context = context,
    permission = permission,
    onOpenNotificationListenerSettings = { ctx ->
      MusicPlayerEngine.openSystemMediaListenerSettings(ctx)
    },
  )
}

/**
 * Root Settings entry point delegating to the modular [ModularSettingsScreen] hub.
 *
 * Legacy `initial*Expanded` flags automatically route to the corresponding full-screen
 * [SettingsSubpage] so existing call sites and UI tests continue to work seamlessly.
 */
@Composable
fun SettingsScreen(
  modifier: Modifier = Modifier,
  config: AppSettingsConfig = LocalAppSettingsConfig.current ?: remember { createToolboxAppSettingsConfig() },
  preferencesRepository: NavigationPreferencesRepository = rememberNavigationPreferencesRepository(),
  initialSubpage: SettingsSubpage? = null,
  initialSortingExpanded: Boolean = false,
  initialVisibilityExpanded: Boolean = false,
  initialCollapsedCategories: Set<ToolCategory> = remember(config) { config.availableCategories.toSet() },
  initialThemeColorExpanded: Boolean = false,
  initialAccentColorExpanded: Boolean = false,
  initialBackgroundTextureExpanded: Boolean = false,
  initialPermissionsExpanded: Boolean = false,
  initialBackupRestoreExpanded: Boolean = false,
  initialErrorLogsDialogVisible: Boolean = false,
  initialLicenseDialogVisible: Boolean = false,
  feedbackIconsRandom: Random = Random.Default,
  donatePositionRandom: Random = Random.Default,
  donateIconRandom: Random = Random.Default,
  donateEasterEggRandom: Random = Random.Default,
  nowTimestampProvider: () -> Long = { System.currentTimeMillis() },
  onOpenUrl: ((String) -> Unit)? = null,
  onSelectTool: ((Tool) -> Unit)? = null,
  showTopBar: Boolean = true,
) {
  val resolvedInitialSubpage = initialSubpage ?: when {
    initialErrorLogsDialogVisible -> SettingsSubpage.ERROR_LOGS
    initialLicenseDialogVisible -> SettingsSubpage.LICENSE
    initialThemeColorExpanded || initialAccentColorExpanded || initialBackgroundTextureExpanded ->
      SettingsSubpage.APPEARANCE
    initialSortingExpanded || initialVisibilityExpanded ->
      SettingsSubpage.NAVIGATION_AND_TOOLS
    initialPermissionsExpanded -> SettingsSubpage.PERMISSIONS
    initialBackupRestoreExpanded -> SettingsSubpage.BACKUP_AND_RESTORE
    else -> null
  }

  ModularSettingsScreen(
    modifier = modifier,
    config = config,
    activeTool = null,
    toolSettingsContent = null,
    onDismiss = null,
    preferencesRepository = preferencesRepository,
    initialSubpage = resolvedInitialSubpage,
    initialCollapsedCategories = initialCollapsedCategories,
    feedbackIconsRandom = feedbackIconsRandom,
    donatePositionRandom = donatePositionRandom,
    donateIconRandom = donateIconRandom,
    donateEasterEggRandom = donateEasterEggRandom,
    nowTimestampProvider = nowTimestampProvider,
    onOpenUrl = onOpenUrl,
    onSelectTool = onSelectTool,
    showTopBar = showTopBar,
  )
}
