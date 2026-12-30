package dev.knoir.toolbox.ui.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.rememberNavigationPreferencesRepository
import dev.knoir.toolbox.ui.settings.AppSettingsConfig
import dev.knoir.toolbox.ui.settings.LocalAppSettingsConfig
import dev.knoir.toolbox.ui.settings.ModularSettingsScreen
import dev.knoir.toolbox.ui.settings.SettingsSubpage

@Deprecated(
  message = "The unified Settings overlay now uses a single Grouped Quick-Hub without tabs.",
)
enum class UnifiedSettingsTab {
  TOOL,
  GLOBAL,
}

/**
 * Unified Settings overlay accessible from every tool's top-right Settings gear button.
 *
 * Delegates to the module-agnostic [ModularSettingsScreen] (Grouped Quick-Hub), displaying
 * [tool]'s inline controls & quick panel bar at the top, 1-tap Theme Mode inline, and clean
 * categorized drill-down rows scoped to [config].
 */
@Composable
fun ToolboxUnifiedSettingsScreen(
  tool: Tool,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  config: AppSettingsConfig = LocalAppSettingsConfig.current ?: remember { createToolboxAppSettingsConfig() },
  @Suppress("DEPRECATION", "UNUSED_PARAMETER")
  initialTab: UnifiedSettingsTab = UnifiedSettingsTab.TOOL,
  initialSubpage: SettingsSubpage? = null,
  toolSettingsContent: (@Composable () -> Unit)? = null,
  preferencesRepository: NavigationPreferencesRepository = rememberNavigationPreferencesRepository(),
  onSelectTool: ((Tool) -> Unit)? = null,
  onToolDataChanged: ((List<Tool>) -> Unit)? = null,
) {
  val settingsController = LocalToolboxSettingsController.current
  val effectiveOnToolDataChanged: ((List<Tool>) -> Unit)? = onToolDataChanged
    ?: settingsController?.let { controller ->
      { tools -> controller.notifyToolsDataChanged(tools) }
    }
  ModularSettingsScreen(
    modifier = modifier,
    config = config,
    activeTool = tool,
    toolSettingsContent = toolSettingsContent,
    onDismiss = onDismiss,
    preferencesRepository = preferencesRepository,
    initialSubpage = initialSubpage,
    onSelectTool = onSelectTool,
    onToolDataChanged = effectiveOnToolDataChanged,
    showTopBar = true,
  )
}
