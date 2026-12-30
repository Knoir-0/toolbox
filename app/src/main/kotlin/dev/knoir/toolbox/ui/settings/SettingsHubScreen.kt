package dev.knoir.toolbox.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolCategory
import dev.knoir.toolbox.ui.main.rememberNavigationPreferencesRepository
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import dev.knoir.toolbox.ui.tools.ErrorLogsFullScreenView
import dev.knoir.toolbox.ui.tools.LicenseFullScreenView
import dev.knoir.toolbox.ui.tools.SettingsDonateButton
import dev.knoir.toolbox.ui.tools.ToolboxTopBar
import dev.knoir.toolbox.ui.tools.openExternalUrl
import dev.knoir.toolbox.ui.tools.resolveReportBugButtonIcon
import dev.knoir.toolbox.ui.tools.resolveRequestFeatureButtonIcon
import dev.knoir.toolbox.ui.tools.shouldMoveDonateButtonToTop
import dev.knoir.toolbox.ui.tools.tryTriggerDevilAndAngelFeedbackIcons
import kotlin.random.Random

/**
 * Reusable, capability-driven **Grouped Quick-Hub** Settings screen shared by full Toolbox
 * and every planned individual `:apps:*` module (both multi-tool bundles and 1-tool standalone apps).
 *
 * Structure:
 * 1. **Inline Active Tool** (when [activeTool] is provided): custom controls registered via
 *    `RegisterToolSettings` + compact Show/Hide & `+ Home` bar in multi-tool apps.
 * 2. **Personalization**: 1-tap `System | Light | Dark` mode inline, followed by **Colors & Style**
 *    (with live dual swatches) and **Navigation & Tools** *(multi-tool apps only)* drill-down rows.
 * 3. **Privacy & Data**: **Permissions** *(scoped to [config.permissions])* and **Backup & Restore**
 *    *(settings + optional app data + reset to defaults)*.
 * 4. **Diagnostics & Legal**: **Error Logs** and **License & Attributions** *(scoped to [config.attributions])*.
 * 5. **Feedback & Donate**: Report a Bug, Request a Feature, and Donate buttons.
 */
@Composable
fun ModularSettingsScreen(
  modifier: Modifier = Modifier,
  config: AppSettingsConfig = LocalAppSettingsConfig.current ?: remember { AppSettingsConfig() },
  activeTool: Tool? = null,
  toolSettingsContent: (@Composable () -> Unit)? = null,
  onDismiss: (() -> Unit)? = null,
  preferencesRepository: NavigationPreferencesRepository = rememberNavigationPreferencesRepository(),
  initialSubpage: SettingsSubpage? = null,
  initialCollapsedCategories: Set<ToolCategory> = remember(config) {
    config.availableCategories.toSet()
  },
  feedbackIconsRandom: Random = Random.Default,
  donatePositionRandom: Random = Random.Default,
  donateIconRandom: Random = Random.Default,
  donateEasterEggRandom: Random = Random.Default,
  nowTimestampProvider: () -> Long = { System.currentTimeMillis() },
  onOpenUrl: ((String) -> Unit)? = null,
  onSelectTool: ((Tool) -> Unit)? = null,
  onToolDataChanged: ((List<Tool>) -> Unit)? = null,
  showTopBar: Boolean = true,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current

  val themeSettings by preferencesRepository.themeSettingsFlow.collectAsState()
  val (
    themeMode,
    themeColor,
    _,
    musicPlayerThemeEnabled,
    _,
    backgroundTexture,
    hexagonIconButtons,
  ) = themeSettings

  val toolSorting by preferencesRepository.toolSortingFlow.collectAsState()
  val toolSortOrder by preferencesRepository.toolSortOrderFlow.collectAsState()
  val categorySorting by preferencesRepository.categorySortingFlow.collectAsState()
  val toolsPerRow by preferencesRepository.toolsPerRowFlow.collectAsState()
  val permissionGrantStates by preferencesRepository.permissionGrantStatesFlow.collectAsState()
  val errorLogs by preferencesRepository.errorLogsFlow.collectAsState()

  var activeSubpage by rememberSaveable(config.appName, initialSubpage) {
    mutableStateOf(config.coerceSubpage(initialSubpage))
  }

  val moveDonateButtonToTop = rememberSaveable {
    shouldMoveDonateButtonToTop(donatePositionRandom)
  }

  BackHandler(enabled = activeSubpage != null || onDismiss != null) {
    if (activeSubpage != null) {
      activeSubpage = null
    } else {
      onDismiss?.invoke()
    }
  }

  // Full-screen drill-down sub-pages
  when (activeSubpage) {
    SettingsSubpage.APPEARANCE -> {
      SettingsAppearanceSubpage(
        config = config,
        preferencesRepository = preferencesRepository,
        onNavigateBack = { activeSubpage = null },
        modifier = modifier,
      )
      return
    }

    SettingsSubpage.NAVIGATION_AND_TOOLS -> {
      if (config.supportsNavigationAndTools) {
        SettingsNavigationToolsSubpage(
          config = config,
          preferencesRepository = preferencesRepository,
          onNavigateBack = { activeSubpage = null },
          initialCollapsedCategories = initialCollapsedCategories,
          onSelectTool = if (onSelectTool != null) {
            { target ->
              activeSubpage = null
              onDismiss?.invoke()
              onSelectTool(target)
            }
          } else {
            null
          },
          modifier = modifier,
        )
        return
      } else {
        activeSubpage = null
      }
    }

    SettingsSubpage.PERMISSIONS -> {
      if (config.supportsPermissions) {
        SettingsPermissionsSubpage(
          config = config,
          preferencesRepository = preferencesRepository,
          onNavigateBack = { activeSubpage = null },
          onSelectTool = if (onSelectTool != null) {
            { target ->
              activeSubpage = null
              onDismiss?.invoke()
              onSelectTool(target)
            }
          } else {
            null
          },
          modifier = modifier,
        )
        return
      } else {
        activeSubpage = null
      }
    }

    SettingsSubpage.BACKUP_AND_RESTORE -> {
      SettingsBackupRestoreSubpage(
        config = config,
        preferencesRepository = preferencesRepository,
        onNavigateBack = { activeSubpage = null },
        onDataRestored = {
          onToolDataChanged?.invoke(config.configurableTools)
        },
        modifier = modifier,
      )
      return
    }

    SettingsSubpage.ERROR_LOGS -> {
      ErrorLogsFullScreenView(
        errorLogs = errorLogs,
        onNavigateBack = { activeSubpage = null },
        onClearErrorLogs = { preferencesRepository.clearErrorLogs() },
        appName = config.appName,
        modifier = modifier,
      )
      return
    }

    SettingsSubpage.LICENSE -> {
      LicenseFullScreenView(
        onNavigateBack = { activeSubpage = null },
        appName = config.appName,
        licenseTitle = config.licenseTitle,
        licenseText = config.licenseText,
        attributions = config.attributions,
        showToolsSummaryInAttributions = config.isMultiTool,
        modifier = modifier,
      )
      return
    }

    null -> Unit
  }

  // Root Grouped Quick-Hub
  val starSignTheme = config.starSignThemeProvider?.invoke()
  val systemMediaTheme = config.systemMediaThemeProvider?.invoke()

  val (appearanceSummary, themeColorBadge) = buildAppearanceHubSummary(
    themeColor = themeColor,
    backgroundTexture = backgroundTexture,
    hexagonIconButtons = hexagonIconButtons,
    musicPlayerThemeEnabled = musicPlayerThemeEnabled,
    starSignTheme = starSignTheme,
    systemMediaTheme = systemMediaTheme,
  )

  val navigationSummary = remember(config, toolSorting, toolSortOrder, categorySorting, toolsPerRow) {
    buildNavigationToolsHubSummary(
      config = config,
      toolSorting = toolSorting,
      toolSortOrder = toolSortOrder,
      categorySorting = categorySorting,
      toolsPerRow = toolsPerRow,
    )
  }

  val grantedPermissionsCount = config.permissions.count { perm ->
    permissionGrantStates[perm] != false
  }
  val totalPermissionsCount = config.permissions.size

  val topBarSubtext = remember(config.appName, config.isSingleTool, activeTool) {
    when {
      config.isSingleTool -> "${config.appName} preferences"
      activeTool != null && activeTool != Tool.SETTINGS -> "${config.appName} • ${activeTool.title}"
      else -> "${config.appName} theme, tools & privacy"
    }
  }

  val supportLinks = config.supportLinks
  val donateUrl = supportLinks.donateUrl?.takeIf { it.isNotBlank() }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
      .testTag("unified_settings_screen"),
  ) {
    if (showTopBar) {
      ToolboxTopBar(
        title = "Settings",
        subtext = topBarSubtext,
        icon = Icons.Default.Settings,
        onNavigateBack = onDismiss,
        backContentDescription = "Close Settings",
        backButtonTestTag = "action_close_unified_settings",
        showSettingsAction = false,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .testTag("settings_screen"),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      if (moveDonateButtonToTop && donateUrl != null) {
        SettingsDonateButton(
          preferencesRepository = preferencesRepository,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onOpenUrl?.invoke(donateUrl) ?: openExternalUrl(context, donateUrl)
          },
          donateIconRandom = donateIconRandom,
          donateEasterEggRandom = donateEasterEggRandom,
          nowTimestampProvider = nowTimestampProvider,
          positiveMessages = supportLinks.donatePositiveMessages,
          modifier = Modifier.testTag("donate_button_top"),
        )
      }

      // 1. Inline Active Tool Section (custom controls + multi-tool quick bar + data/cache strip)
      if (activeTool != null) {
        SettingsInlineActiveToolSection(
          tool = activeTool,
          toolSettingsContent = toolSettingsContent,
          config = config,
          preferencesRepository = preferencesRepository,
          onToolDataChanged = onToolDataChanged,
        )
      }

      // 2. Personalization Section (Inline Theme Mode + Colors & Style + Navigation & Tools)
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SettingsSectionHeader(title = "Personalization")
        SettingsGroupCard(
          modifier = Modifier.testTag("settings_personalization_card"),
        ) {
          SettingsInlineThemeModeControl(
            themeMode = themeMode,
            onSelectThemeMode = { preferencesRepository.setThemeMode(it) },
          )

          SettingsRowDivider()

          SettingsHubRow(
            icon = Icons.Default.Palette,
            title = "Colors & Style",
            subtitle = appearanceSummary,
            swatchPair = themeColorBadge to MaterialTheme.colorScheme.tertiary,
            onClick = { activeSubpage = SettingsSubpage.APPEARANCE },
            subtitleTestTag = "appearance_hub_summary",
            modifier = Modifier.testTag("settings_hub_appearance"),
          )

          if (config.supportsNavigationAndTools) {
            SettingsRowDivider()

            SettingsHubRow(
              icon = Icons.Default.Tune,
              title = "Navigation & Tools",
              subtitle = navigationSummary,
              trailingPillText = "${config.configurableTools.size}",
              onClick = { activeSubpage = SettingsSubpage.NAVIGATION_AND_TOOLS },
              subtitleTestTag = "default_sorting_summary",
              modifier = Modifier
                .testTag("settings_hub_navigation_tools")
                .testTag("toolbox_sorting_card"),
            )
          }
        }
      }

      // 3. Privacy & Data Section (Permissions + Backup & Restore)
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SettingsSectionHeader(title = "Privacy & Data")
        SettingsGroupCard(
          modifier = Modifier.testTag("settings_privacy_data_card"),
        ) {
          if (config.supportsPermissions) {
            SettingsHubRow(
              icon = Icons.Default.Lock,
              title = "Permissions",
              subtitle = "Permissions used by ${config.appName}",
              trailingPillText = "$grantedPermissionsCount/$totalPermissionsCount",
              onClick = { activeSubpage = SettingsSubpage.PERMISSIONS },
              subtitleTestTag = "permissions_hub_summary",
              modifier = Modifier
                .testTag("settings_hub_permissions")
                .testTag("permissions_card"),
            )

            SettingsRowDivider()
          }

          SettingsHubRow(
            icon = Icons.Default.SaveAlt,
            title = "Backup & Restore",
            subtitle = if (config.backupProvider.canBackupData) {
              "Export settings & app data JSON, or reset"
            } else {
              "Export settings JSON, or reset to defaults"
            },
            onClick = { activeSubpage = SettingsSubpage.BACKUP_AND_RESTORE },
            subtitleTestTag = "backup_restore_summary",
            modifier = Modifier
              .testTag("settings_hub_backup_restore")
              .testTag("settings_backup_restore_card"),
          )
        }
      }

      // 4. Diagnostics & Legal Section (Error Logs + License & Attributions)
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SettingsSectionHeader(title = "Diagnostics & Legal")
        SettingsGroupCard(
          modifier = Modifier.testTag("settings_diagnostics_legal_card"),
        ) {
          SettingsHubRow(
            icon = Icons.Default.BugReport,
            title = "Error Logs",
            subtitle = if (errorLogs.isEmpty()) {
              "No errors recorded in ${config.appName}"
            } else {
              "${errorLogs.size} recent ${if (errorLogs.size == 1) "error" else "errors"} recorded"
            },
            trailingPillText = if (errorLogs.isNotEmpty()) "${errorLogs.size}" else null,
            onClick = { activeSubpage = SettingsSubpage.ERROR_LOGS },
            modifier = Modifier
              .testTag("settings_hub_error_logs")
              .testTag("error_logs_button"),
          )

          SettingsRowDivider()

          SettingsHubRow(
            icon = Icons.Default.Gavel,
            title = "License & Attributions",
            subtitle = "GPL v3.0 • ${config.attributions.size} open-source components",
            onClick = { activeSubpage = SettingsSubpage.LICENSE },
            modifier = Modifier
              .testTag("settings_hub_license")
              .testTag("license_button"),
          )
        }
      }

      // 5. Feedback & Support Footer (Report a Bug, Request a Feature, Donate)
      val reportBugUrl = supportLinks.reportBugUrl?.takeIf { it.isNotBlank() }
      val requestFeatureUrl = supportLinks.requestFeatureUrl?.takeIf { it.isNotBlank() }
      if (reportBugUrl != null || requestFeatureUrl != null) {
        val useDevilAndAngelIcons = rememberSaveable {
          tryTriggerDevilAndAngelFeedbackIcons(
            preferencesRepository = preferencesRepository,
            nowTimestampMs = nowTimestampProvider(),
            random = feedbackIconsRandom,
          )
        }
        val reportBugIcon = remember(useDevilAndAngelIcons) {
          resolveReportBugButtonIcon(useDevilAndAngelIcons)
        }
        val requestFeatureIcon = remember(useDevilAndAngelIcons) {
          resolveRequestFeatureButtonIcon(useDevilAndAngelIcons)
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("github_feedback_buttons_row"),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (reportBugUrl != null) {
            OutlinedButton(
              onClick = {
                onOpenUrl?.invoke(reportBugUrl) ?: openExternalUrl(context, reportBugUrl)
              },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("report_bug_button"),
            ) {
              Icon(
                imageVector = reportBugIcon,
                contentDescription = null,
                modifier = Modifier
                  .size(18.dp)
                  .testTag(if (useDevilAndAngelIcons) "report_bug_devil_icon" else "report_bug_default_icon"),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Report a Bug",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (requestFeatureUrl != null) {
            OutlinedButton(
              onClick = {
                onOpenUrl?.invoke(requestFeatureUrl) ?: openExternalUrl(context, requestFeatureUrl)
              },
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("request_feature_button"),
            ) {
              Icon(
                imageVector = requestFeatureIcon,
                contentDescription = null,
                modifier = Modifier
                  .size(18.dp)
                  .testTag(if (useDevilAndAngelIcons) "request_feature_angel_icon" else "request_feature_default_icon"),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Request a Feature",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      if (!moveDonateButtonToTop && donateUrl != null) {
        SettingsDonateButton(
          preferencesRepository = preferencesRepository,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onOpenUrl?.invoke(donateUrl) ?: openExternalUrl(context, donateUrl)
          },
          donateIconRandom = donateIconRandom,
          donateEasterEggRandom = donateEasterEggRandom,
          nowTimestampProvider = nowTimestampProvider,
          positiveMessages = supportLinks.donatePositiveMessages,
          modifier = Modifier.testTag("donate_button_bottom"),
        )
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
