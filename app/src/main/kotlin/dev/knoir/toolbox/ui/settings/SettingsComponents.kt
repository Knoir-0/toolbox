package dev.knoir.toolbox.ui.settings

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.main.BackgroundTexture
import dev.knoir.toolbox.ui.main.DEFAULT_THEME_COLOR_SYSTEM
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.addToolToHomeScreen
import dev.knoir.toolbox.ui.main.formatToolCacheSize
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.Card
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.SegmentedButton
import dev.knoir.toolbox.ui.theme.SingleChoiceSegmentedButtonRow
import dev.knoir.toolbox.ui.theme.TextButton
import dev.knoir.toolbox.ui.theme.ToolboxFallbackPurple
import dev.knoir.toolbox.ui.theme.isMusicPlayerThemeColorSetting
import dev.knoir.toolbox.ui.theme.isStarsSignThemeColorSetting
import dev.knoir.toolbox.ui.theme.parseHexColor
import dev.knoir.toolbox.ui.tools.PRESET_COLORS
import dev.knoir.toolbox.ui.tools.ToolAttributionsCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = title.uppercase(),
    style = MaterialTheme.typography.labelSmall.copy(
      letterSpacing = 0.8.sp,
      fontWeight = FontWeight.Bold,
    ),
    color = MaterialTheme.colorScheme.primary,
    modifier = modifier.padding(start = 6.dp, bottom = 2.dp),
  )
}

@Composable
fun SettingsGroupCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      content = content,
    )
  }
}

@Composable
fun SettingsRowDivider() {
  HorizontalDivider(
    modifier = Modifier.padding(horizontal = 16.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
  )
}

/**
 * Clean Option B hub drill-down row with a `40.dp` circular `primaryContainer` badge,
 * bold title, secondary summary, optional trailing pill or dual color swatches, and chevron.
 */
@Composable
fun SettingsHubRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  trailingPillText: String? = null,
  swatchPair: Pair<Color, Color>? = null,
  iconTint: Color = MaterialTheme.colorScheme.primary,
  badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  subtitleTestTag: String? = null,
) {
  val haptic = LocalHapticFeedback.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clickable {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      }
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(badgeContainerColor),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(20.dp),
      )
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = if (subtitleTestTag != null) Modifier.testTag(subtitleTestTag) else Modifier,
      )
    }

    if (swatchPair != null) {
      Box(
        modifier = Modifier.width(30.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(swatchPair.first)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        )
        Box(
          modifier = Modifier
            .offset(x = 12.dp)
            .size(18.dp)
            .clip(CircleShape)
            .background(swatchPair.second)
            .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape),
        )
      }
    }

    if (!trailingPillText.isNullOrBlank()) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      ) {
        Text(
          text = trailingPillText,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }

    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(20.dp),
    )
  }
}

/**
 * 1-tap inline Theme Mode selector (`System` | `Light` | `Dark`) embedded at the top of the
 * Personalization hub card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsInlineThemeModeControl(
  themeMode: ThemeMode,
  onSelectThemeMode: (ThemeMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = when (themeMode) {
          ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
          ThemeMode.LIGHT -> Icons.Default.LightMode
          ThemeMode.DARK -> Icons.Default.DarkMode
        },
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Theme Mode",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    SingleChoiceSegmentedButtonRow(
      modifier = Modifier.fillMaxWidth(),
    ) {
      val modes = listOf(
        Triple(ThemeMode.SYSTEM, "System", Icons.Default.BrightnessAuto),
        Triple(ThemeMode.LIGHT, "Light", Icons.Default.LightMode),
        Triple(ThemeMode.DARK, "Dark", Icons.Default.DarkMode),
      )
      modes.forEachIndexed { index, (mode, label, icon) ->
        SegmentedButton(
          selected = themeMode == mode,
          onClick = {
            if (themeMode != mode) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectThemeMode(mode)
            }
          },
          shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
          icon = {},
          modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

/**
 * Inline Active Tool section shown at the top of the Settings hub whenever a concrete tool opened
 * Settings:
 * - Renders custom tool controls registered via `RegisterToolSettings` when present.
 * - In multi-tool apps (`config.isMultiTool`), includes a compact quick bar for Show/Hide in the
 *   pull-up panel, usage stats, and `+ Home` shortcut pinning.
 * - In single-tool apps (`config.isSingleTool`), omits the panel visibility and Home shortcut
 *   controls completely so standalone apps stay clean and uncluttered.
 */
@Composable
fun SettingsInlineActiveToolSection(
  tool: Tool,
  toolSettingsContent: (@Composable () -> Unit)?,
  config: AppSettingsConfig,
  preferencesRepository: NavigationPreferencesRepository,
  modifier: Modifier = Modifier,
  onToolDataChanged: ((List<Tool>) -> Unit)? = null,
) {
  val storageProvider = config.toolStorageProvider
  val storageDescriptor = remember(tool, storageProvider) {
    storageProvider.descriptorFor(tool)?.takeIf { it.hasAnyAction }
  }
  val showMultiToolBar = config.isMultiTool && tool != Tool.SETTINGS
  val showToolAttributions = config.isSingleTool && config.attributions.any { tool in it.tools }
  if (toolSettingsContent == null && !showMultiToolBar && !showToolAttributions && storageDescriptor == null) {
    return
  }

  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val isInspection = LocalInspectionMode.current
  val scope = rememberCoroutineScope()
  val hiddenTools by preferencesRepository.hiddenToolsFlow.collectAsState()
  val toolUsageCounts by preferencesRepository.toolUsageCountsFlow.collectAsState()

  val isVisibleInPanel = tool !in hiddenTools
  val usageCount = toolUsageCounts[tool] ?: 0
  val usesLabel = if (usageCount == 1) "1 use" else "$usageCount uses"

  var cacheSizeBytes by remember(tool) { mutableLongStateOf(0L) }
  var isBusy by remember(tool) { mutableStateOf(false) }
  var statusMessage by rememberSaveable(tool.name) { mutableStateOf<String?>(null) }
  var statusIsError by rememberSaveable(tool.name) { mutableStateOf(false) }
  var showResetConfirmDialog by rememberSaveable(tool.name) { mutableStateOf(false) }

  LaunchedEffect(tool, storageDescriptor, isInspection) {
    if (!isInspection && storageDescriptor?.hasCache == true) {
      cacheSizeBytes = withContext(Dispatchers.IO) {
        runCatching { storageProvider.measureCacheBytes(tool, context) }.getOrDefault(0L)
      }
    } else {
      cacheSizeBytes = 0L
    }
  }

  val backupToolLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null && storageDescriptor?.hasDataBackup == true) {
      isBusy = true
      scope.launch {
        try {
          val jsonContent = withContext(Dispatchers.IO) {
            storageProvider.exportToolData(tool, context)
          }
          if (jsonContent != null) {
            withContext(Dispatchers.IO) {
              context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(jsonContent.toByteArray(Charsets.UTF_8))
              }
            }
            statusIsError = false
            statusMessage = "${tool.title} data backed up successfully."
            Toast.makeText(context, "${tool.title} backed up to file", Toast.LENGTH_SHORT).show()
          } else {
            statusIsError = true
            statusMessage = "Failed to export ${tool.title} data."
            Toast.makeText(context, "Failed to backup ${tool.title}", Toast.LENGTH_SHORT).show()
          }
        } catch (e: Exception) {
          preferencesRepository.logError(
            throwable = e,
            source = "Settings",
            customMessage = "Failed to export ${tool.title} data to file.",
          )
          statusIsError = true
          statusMessage = "Failed to export ${tool.title} data."
          Toast.makeText(context, "Failed to backup ${tool.title}", Toast.LENGTH_SHORT).show()
        } finally {
          isBusy = false
        }
      }
    }
  }

  val restoreToolLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null && storageDescriptor?.hasDataBackup == true) {
      isBusy = true
      scope.launch {
        try {
          val jsonContent = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
              inputStream.bufferedReader(Charsets.UTF_8).readText()
            } ?: ""
          }
          val result = withContext(Dispatchers.IO) {
            storageProvider.importToolData(tool, jsonContent, context)
          }
          when (result) {
            is ToolDataImportResult.Success -> {
              statusIsError = false
              statusMessage = when (result.source) {
                ToolDataImportSource.SINGLE_TOOL_BACKUP ->
                  "${tool.title} data restored from backup."
                ToolDataImportSource.FULL_APP_BACKUP ->
                  "Restored ${tool.title} from full ${config.appName} backup."
              }
              Toast.makeText(context, "${tool.title} data restored", Toast.LENGTH_SHORT).show()
              onToolDataChanged?.invoke(storageProvider.relatedToolsAffectedByChange(tool))
            }
            ToolDataImportResult.MissingToolSection -> {
              statusIsError = true
              statusMessage = "Backup file does not contain ${tool.title} data."
              Toast.makeText(context, "No ${tool.title} data in backup file", Toast.LENGTH_SHORT).show()
            }
            ToolDataImportResult.Invalid -> {
              preferencesRepository.logError(
                message = "Invalid or unrecognized ${tool.title} backup file.",
                source = "Settings",
              )
              statusIsError = true
              statusMessage = "Invalid or unrecognized backup file."
              Toast.makeText(context, "Invalid backup file", Toast.LENGTH_SHORT).show()
            }
          }
        } catch (e: Exception) {
          preferencesRepository.logError(
            throwable = e,
            source = "Settings",
            customMessage = "Failed to restore ${tool.title} data from file.",
          )
          statusIsError = true
          statusMessage = "Failed to read backup file."
          Toast.makeText(context, "Failed to restore ${tool.title}", Toast.LENGTH_SHORT).show()
        } finally {
          isBusy = false
        }
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("active_tool_settings_section"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    SettingsSectionHeader(title = tool.title)

    if (toolSettingsContent != null) {
      toolSettingsContent()
    }

    if (showMultiToolBar || storageDescriptor != null) {
      SettingsGroupCard(
        modifier = Modifier.testTag("tool_settings_overview_card"),
      ) {
        if (showMultiToolBar) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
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

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = tool.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = buildString {
                  append(if (isVisibleInPanel) "Shown in panel" else "Hidden from panel")
                  append(" • ")
                  append(usesLabel)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val updated = if (isVisibleInPanel) hiddenTools + tool else hiddenTools - tool
                preferencesRepository.setHiddenTools(updated)
              },
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                  if (isVisibleInPanel) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant
                  },
                )
                .testTag("tool_settings_visibility_switch"),
            ) {
              Icon(
                imageVector = if (isVisibleInPanel) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = if (isVisibleInPanel) {
                  "Hide ${tool.title} from panel"
                } else {
                  "Show ${tool.title} in panel"
                },
                tint = if (isVisibleInPanel) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
              )
            }

            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                addToolToHomeScreen(context, tool)
              },
              shape = CircleShape,
              color = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.testTag("tool_settings_add_shortcut_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                  contentDescription = "Add ${tool.title} to Home Screen",
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = "Home",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        if (storageDescriptor != null) {
          if (showMultiToolBar) {
            SettingsRowDivider()
          }

          SettingsInlineToolStorageStrip(
            descriptor = storageDescriptor,
            cacheSizeBytes = cacheSizeBytes,
            isBusy = isBusy,
            statusMessage = statusMessage,
            statusIsError = statusIsError,
            onClearCache = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              isBusy = true
              scope.launch {
                val freedBytes = withContext(Dispatchers.IO) {
                  runCatching { storageProvider.clearCache(tool, context) }.getOrDefault(0L)
                }
                val remaining = withContext(Dispatchers.IO) {
                  runCatching { storageProvider.measureCacheBytes(tool, context) }.getOrDefault(0L)
                }
                cacheSizeBytes = remaining
                statusIsError = false
                statusMessage = if (freedBytes > 0L) {
                  "Cleared ${formatToolCacheSize(freedBytes)} of ${tool.title} cache."
                } else {
                  "${tool.title} cache cleared."
                }
                isBusy = false
                onToolDataChanged?.invoke(listOf(tool))
              }
            },
            onBackup = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              val filename = storageDescriptor.backupFilename.ifBlank {
                "${tool.name.lowercase()}_backup.json"
              }
              backupToolLauncher.launch(filename)
            },
            onRestore = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              restoreToolLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
            },
            onRequestReset = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              showResetConfirmDialog = true
            },
          )
        }
      }
    }

    if (showToolAttributions) {
      ToolAttributionsCard(tool = tool)
    }
  }

  if (showResetConfirmDialog && storageDescriptor != null && storageDescriptor.hasReset) {
    val affectedTools = remember(tool, storageProvider) {
      storageProvider.relatedToolsAffectedByChange(tool)
    }
    val subtext = if (affectedTools.size > 1) {
      "Affects ${affectedTools.joinToString(" & ") { it.title }}"
    } else {
      "Only affects ${tool.title}"
    }

    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      shape = RoundedCornerShape(28.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      modifier = Modifier.testTag("tool_reset_confirm_dialog"),
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.RestartAlt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(24.dp),
            )
          }
          Column {
            Text(
              text = storageDescriptor.resetTitle,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = subtext,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = storageDescriptor.resetWarning.ifBlank {
              "Are you sure you want to reset ${tool.title} back to its defaults?"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          storageDescriptor.resetSafeNote?.takeIf { it.isNotBlank() }?.let { note ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            showResetConfirmDialog = false
            isBusy = true
            scope.launch {
              val success = withContext(Dispatchers.IO) {
                runCatching { storageProvider.resetToolData(tool, context) }.getOrDefault(false)
              }
              if (storageDescriptor.hasCache) {
                cacheSizeBytes = withContext(Dispatchers.IO) {
                  runCatching { storageProvider.measureCacheBytes(tool, context) }.getOrDefault(0L)
                }
              }
              statusIsError = !success
              statusMessage = if (success) {
                "${tool.title} reset to defaults."
              } else {
                "Failed to reset ${tool.title}."
              }
              isBusy = false
              if (success) {
                Toast.makeText(context, "${tool.title} reset to defaults", Toast.LENGTH_SHORT).show()
                onToolDataChanged?.invoke(affectedTools)
              }
            }
          },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("confirm_tool_reset_button"),
        ) {
          Text("Reset")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showResetConfirmDialog = false },
          shape = CircleShape,
          modifier = Modifier.testTag("cancel_tool_reset_button"),
        ) {
          Text("Cancel")
        }
      },
    )
  }
}

/**
 * Option B inline per-tool storage action strip rendered inside the active tool card in Settings:
 * shows live Cache + Clear (when applicable), Backup + Restore JSON (when applicable), and
 * Reset Tool (when applicable), plus concise inline status feedback.
 */
@Composable
private fun SettingsInlineToolStorageStrip(
  descriptor: ToolStorageDescriptor,
  cacheSizeBytes: Long,
  isBusy: Boolean,
  statusMessage: String?,
  statusIsError: Boolean,
  onClearCache: () -> Unit,
  onBackup: () -> Unit,
  onRestore: () -> Unit,
  onRequestReset: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 12.dp)
      .testTag("tool_storage_inline_strip"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (descriptor.hasCache) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tool_cache_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "Cache",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (cacheSizeBytes > 0L) {
              "${formatToolCacheSize(cacheSizeBytes)} stored"
            } else {
              "0 B • Cache empty"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("tool_cache_size_text"),
          )
        }

        OutlinedButton(
          onClick = onClearCache,
          enabled = cacheSizeBytes > 0L && !isBusy,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.testTag("tool_clear_cache_button"),
        ) {
          Icon(
            imageVector = Icons.Default.CleaningServices,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (cacheSizeBytes > 0L) "Clear" else "Cleared",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }

    if (descriptor.hasDataBackup) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onBackup,
          enabled = !isBusy,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("tool_backup_data_button"),
        ) {
          Icon(
            imageVector = Icons.Default.FileUpload,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Backup",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = onRestore,
          enabled = !isBusy,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("tool_restore_data_button"),
        ) {
          Icon(
            imageVector = Icons.Default.FileDownload,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Restore",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    if (descriptor.hasReset) {
      OutlinedButton(
        onClick = onRequestReset,
        enabled = !isBusy,
        shape = CircleShape,
        colors = ButtonDefaults.outlinedButtonColors(
          contentColor = MaterialTheme.colorScheme.error,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("tool_reset_data_button"),
      ) {
        Icon(
          imageVector = Icons.Default.RestartAlt,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = descriptor.resetButtonLabel,
          style = MaterialTheme.typography.labelMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    statusMessage?.let { msg ->
      Text(
        text = msg,
        style = MaterialTheme.typography.bodySmall,
        color = if (statusIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("tool_storage_status_text"),
      )
    }
  }
}

/**
 * Formats the concise summary line shown on the **Colors & Style** hub row.
 */
@Composable
internal fun buildAppearanceHubSummary(
  themeColor: String,
  backgroundTexture: BackgroundTexture,
  hexagonIconButtons: Boolean,
  musicPlayerThemeEnabled: Boolean,
  starSignTheme: StarSignThemeSource?,
  systemMediaTheme: SystemMediaThemeSource?,
): Pair<String, Color> {
  val isStarsSelected = starSignTheme != null && isStarsSignThemeColorSetting(themeColor)
  val isMusicActive = systemMediaTheme != null && musicPlayerThemeEnabled && systemMediaTheme.isPlaying
  val activePreset = PRESET_COLORS.find { it.hex.equals(themeColor, ignoreCase = true) }

  val colorName = when {
    isStarsSelected -> starSignTheme.displayName
    themeColor == DEFAULT_THEME_COLOR_SYSTEM || isMusicPlayerThemeColorSetting(themeColor) -> "System"
    activePreset != null -> activePreset.name.substringBefore(" (")
    else -> themeColor
  }

  val parts = buildList {
    add(colorName)
    if (backgroundTexture != BackgroundTexture.NONE) {
      add(backgroundTexture.displayName)
    }
    if (hexagonIconButtons) {
      add("Hexagonify")
    }
    if (systemMediaTheme != null && musicPlayerThemeEnabled) {
      add(if (isMusicActive) "Media Live" else "Media")
    }
  }

  val badgeColor = when {
    isStarsSelected -> starSignTheme.resolvedColor
    themeColor == DEFAULT_THEME_COLOR_SYSTEM || isMusicPlayerThemeColorSetting(themeColor) -> {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MaterialTheme.colorScheme.primary
      } else {
        ToolboxFallbackPurple
      }
    }
    else -> parseHexColor(themeColor) ?: MaterialTheme.colorScheme.primary
  }

  return parts.joinToString(" • ") to badgeColor
}
