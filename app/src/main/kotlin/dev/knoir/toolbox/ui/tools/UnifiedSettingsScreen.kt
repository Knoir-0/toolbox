package dev.knoir.toolbox.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.addToolToHomeScreen
import dev.knoir.toolbox.ui.main.rememberNavigationPreferencesRepository
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.currentBackgroundTexture
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

enum class UnifiedSettingsTab {
  TOOL,
  GLOBAL,
}

/**
 * Unified two-tab Settings view accessible from every tool's top-right Settings gear button.
 *
 * - **Tool Settings** tab: Displays any tool-specific settings registered via [RegisterToolSettings]
 *   plus per-tool controls (visibility in the pull-up panel, usage stats, and home screen shortcut).
 * - **Global Settings** tab: Displays the full Toolbox [SettingsScreen] (theme, colors, style,
 *   tool sorting/visibility, permissions, backup/restore, and about).
 */
@Composable
fun ToolboxUnifiedSettingsScreen(
  tool: Tool,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  initialTab: UnifiedSettingsTab = UnifiedSettingsTab.TOOL,
  toolSettingsContent: (@Composable () -> Unit)? = null,
  preferencesRepository: NavigationPreferencesRepository = rememberNavigationPreferencesRepository(),
  onSelectTool: ((Tool) -> Unit)? = null,
) {
  BackHandler(enabled = true) {
    onDismiss()
  }

  val haptic = LocalHapticFeedback.current
  val backgroundTexture = currentBackgroundTexture()
  var selectedTab by rememberSaveable(tool, initialTab) { mutableStateOf(initialTab) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
      .testTag("unified_settings_screen"),
  ) {
    ToolboxTopBar(
      title = "Settings",
      subtext = when (selectedTab) {
        UnifiedSettingsTab.TOOL -> "${tool.title} settings & options"
        UnifiedSettingsTab.GLOBAL -> "Global theme, layout & tools"
      },
      icon = Icons.Default.Settings,
      onNavigateBack = onDismiss,
      backContentDescription = "Close Settings",
      backButtonTestTag = "action_close_unified_settings",
      showSettingsAction = false,
    )

    ToolboxPillNavigationBar(
      barTestTag = "unified_settings_tab_bar",
    ) {
      ToolboxPillNavigationItem(
        selected = selectedTab == UnifiedSettingsTab.TOOL,
        onClick = {
          if (selectedTab != UnifiedSettingsTab.TOOL) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedTab = UnifiedSettingsTab.TOOL
          }
        },
        label = "${tool.title} Settings",
        leadingIcon = tool.icon,
        testTag = "unified_settings_tab_tool",
      )
      ToolboxPillNavigationItem(
        selected = selectedTab == UnifiedSettingsTab.GLOBAL,
        onClick = {
          if (selectedTab != UnifiedSettingsTab.GLOBAL) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectedTab = UnifiedSettingsTab.GLOBAL
          }
        },
        label = "Global Settings",
        leadingIcon = Icons.Default.Settings,
        testTag = "unified_settings_tab_global",
      )
    }

    ToolboxPillHorizontalPager(
      items = UnifiedSettingsTab.entries,
      selectedItem = selectedTab,
      onSelectItem = { selectedTab = it },
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) { tab ->
      when (tab) {
        UnifiedSettingsTab.TOOL -> {
          ToolSettingsTabContent(
            tool = tool,
            toolSettingsContent = toolSettingsContent,
            preferencesRepository = preferencesRepository,
            onSwitchToGlobal = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              selectedTab = UnifiedSettingsTab.GLOBAL
            },
          )
        }

        UnifiedSettingsTab.GLOBAL -> {
          SettingsScreen(
            preferencesRepository = preferencesRepository,
            onSelectTool = if (onSelectTool != null) {
              { target ->
                onDismiss()
                onSelectTool(target)
              }
            } else {
              null
            },
            showTopBar = false,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }
  }
}

@Composable
private fun ToolSettingsTabContent(
  tool: Tool,
  toolSettingsContent: (@Composable () -> Unit)?,
  preferencesRepository: NavigationPreferencesRepository,
  onSwitchToGlobal: () -> Unit,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val hiddenTools by preferencesRepository.hiddenToolsFlow.collectAsState()
  val toolUsageCounts by preferencesRepository.toolUsageCountsFlow.collectAsState()

  val isVisibleInPanel = tool !in hiddenTools
  val usageCount = toolUsageCounts[tool] ?: 0
  val usesLabel = if (usageCount == 1) "1 use" else "$usageCount uses"

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 16.dp)
      .testTag("unified_tool_settings_page"),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (toolSettingsContent != null) {
      toolSettingsContent()
    }

    // Per-tool general controls (Visibility, Usage, Home Screen Shortcut)
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("tool_settings_overview_card"),
      shape = RoundedCornerShape(14.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = tool.icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = tool.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${tool.category.title} • $usesLabel",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = if (isVisibleInPanel) Icons.Default.Visibility else Icons.Default.VisibilityOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Show in Tool Panel",
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (isVisibleInPanel) {
                "Visible in the pull-up navigation panel"
              } else {
                "Hidden from the pull-up navigation panel"
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = isVisibleInPanel,
            onCheckedChange = { shouldShow ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              val updated = if (shouldShow) hiddenTools - tool else hiddenTools + tool
              preferencesRepository.setHiddenTools(updated)
            },
            modifier = Modifier.testTag("tool_settings_visibility_switch"),
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        FilledTonalButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            addToolToHomeScreen(context, tool)
          },
          shape = CircleShape,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_settings_add_shortcut_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Add ${tool.title} to Home Screen",
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }

    ToolAttributionsCard(tool = tool)

    if (toolSettingsContent == null) {
      Card(
        onClick = onSwitchToGlobal,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tool_settings_jump_to_global_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "No extra tool-specific settings",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Swipe left or tap Global Settings to customize themes, colors, and Toolbox layout.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
