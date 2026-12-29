package dev.knoir.toolbox.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.ErrorLogManager
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.PermissionToolUsageStat
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.formatPermissionUsageTimestamp
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.OutlinedCard
import dev.knoir.toolbox.ui.theme.currentBackgroundTexture
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import dev.knoir.toolbox.ui.tools.ToolboxTopBar

/**
 * Opens the most relevant Android system settings screen for [permission].
 * Decoupled from any feature engine; uses [onOpenNotificationListenerSettings] if provided,
 * falling back to Android's standard `ACTION_NOTIFICATION_LISTENER_SETTINGS`.
 */
fun openPermissionSystemSettings(
  context: Context,
  permission: AppPermission,
  onOpenNotificationListenerSettings: ((Context) -> Unit)? = null,
) {
  try {
    when (permission) {
      AppPermission.NOTIFICATION_LISTENER -> {
        if (onOpenNotificationListenerSettings != null) {
          onOpenNotificationListenerSettings(context)
        } else {
          val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          context.startActivity(intent)
        }
        return
      }
      AppPermission.STORAGE -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          val perAppIntent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          try {
            context.startActivity(perAppIntent)
            return
          } catch (_: Throwable) {
            val allAppsIntent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(allAppsIntent)
            return
          }
        }
      }
      AppPermission.SCHEDULE_EXACT_ALARM -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          context.startActivity(intent)
          return
        }
      }
      AppPermission.POST_NOTIFICATIONS -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          context.startActivity(intent)
          return
        }
      }
      else -> {}
    }
    val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.parse("package:${context.packageName}")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(appDetailsIntent)
  } catch (e: Throwable) {
    ErrorLogManager.logError(
      throwable = e,
      source = "Settings",
      customMessage = "Unable to open system permission settings for ${permission.title}",
      context = context,
    )
    Toast.makeText(context, "Unable to open system permission settings", Toast.LENGTH_SHORT).show()
  }
}

/**
 * Full-screen **Permissions** sub-page scoped strictly to `config.permissions`.
 * In single-tool apps, per-tool breakdown rows are omitted to avoid clutter.
 */
@Composable
fun SettingsPermissionsSubpage(
  config: AppSettingsConfig,
  preferencesRepository: NavigationPreferencesRepository,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  onSelectTool: ((Tool) -> Unit)? = null,
) {
  BackHandler { onNavigateBack() }

  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val backgroundTexture = currentBackgroundTexture()

  val permissionGrantStates by preferencesRepository.permissionGrantStatesFlow.collectAsState()
  val permissionUsageStats by preferencesRepository.permissionUsageStatsFlow.collectAsState()

  val scopedPermissions = config.permissions
  val totalPermissionsCount = scopedPermissions.size
  val grantedPermissionsCount = scopedPermissions.count { perm ->
    permissionGrantStates[perm] != false
  }
  val totalPermissionUseEvents = scopedPermissions.sumOf { perm ->
    val allowedTools = config.toolsUsingPermission(perm)
    val toolMap = permissionUsageStats[perm].orEmpty()
    if (config.isSingleTool) {
      toolMap.values.sumOf { it.useCount }
    } else {
      allowedTools.sumOf { toolMap[it]?.useCount ?: 0 }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
      .testTag("settings_permissions_subpage"),
  ) {
    ToolboxTopBar(
      title = "Permissions",
      subtext = "$grantedPermissionsCount of $totalPermissionsCount granted • $totalPermissionUseEvents total uses",
      icon = Icons.Default.Lock,
      onNavigateBack = onNavigateBack,
      backContentDescription = "Back to Settings",
      backButtonTestTag = "action_navigate_back",
      subtextTestTag = "permissions_header_summary",
      showSettingsAction = false,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .testTag("permissions_card")
        .testTag("settings_permissions_card"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (config.isSingleTool) {
          "Permissions used by ${config.appName}, with usage counts, last used timestamps, and controls to grant or revoke each permission."
        } else {
          "Permissions used by ${config.appName}, with per-tool usage counts, last used timestamps, and controls to grant or revoke each permission."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            scopedPermissions.forEach { preferencesRepository.grantPermission(it) }
          },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("permissions_grant_all_button"),
        ) {
          Text(
            text = "Grant All",
            style = MaterialTheme.typography.labelMedium,
          )
        }
        OutlinedButton(
          onClick = {
            scopedPermissions.forEach { preferencesRepository.revokePermission(it) }
          },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("permissions_revoke_all_button"),
        ) {
          Text(
            text = "Revoke All",
            style = MaterialTheme.typography.labelMedium,
          )
        }
        OutlinedButton(
          onClick = { preferencesRepository.resetPermissionUsage() },
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("permissions_reset_stats_button"),
        ) {
          Text(
            text = "Reset Stats",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        scopedPermissions.forEach { permission ->
          val isGranted = permissionGrantStates[permission] != false
          val permToolStatsMap = permissionUsageStats[permission].orEmpty()
          val toolsForPerm = config.toolsUsingPermission(permission)
          val relevantStats = if (config.isSingleTool) {
            permToolStatsMap.values
          } else {
            toolsForPerm.mapNotNull { permToolStatsMap[it] }
          }
          val totalPermUses = relevantStats.sumOf { it.useCount }
          val lastPermTimestampMs = relevantStats.maxOfOrNull { it.lastUsedTimestampMs } ?: 0L
          val lastPermFormatted = formatPermissionUsageTimestamp(lastPermTimestampMs)
          val permKey = permission.name.lowercase()

          OutlinedCard(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("permission_card_$permKey"),
            shape = RoundedCornerShape(14.dp),
            border = CardDefaults.outlinedCardBorder().copy(
              brush = SolidColor(
                if (isGranted) {
                  MaterialTheme.colorScheme.outlineVariant
                } else {
                  MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                },
              ),
            ),
            colors = CardDefaults.outlinedCardColors(
              containerColor = if (isGranted) {
                MaterialTheme.colorScheme.surfaceContainerLow
              } else {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.14f)
              },
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = permission.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                      shape = CircleShape,
                      color = if (isGranted) {
                        MaterialTheme.colorScheme.primaryContainer
                      } else {
                        MaterialTheme.colorScheme.errorContainer
                      },
                      contentColor = if (isGranted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                      } else {
                        MaterialTheme.colorScheme.onErrorContainer
                      },
                      modifier = Modifier.testTag("permission_status_$permKey"),
                    ) {
                      Text(
                        text = if (isGranted) "Granted" else "Revoked",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }

                  Text(
                    text = permission.manifestPermission,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  IconButton(
                    onClick = {
                      if (!isInspection) {
                        openPermissionSystemSettings(
                          context = context,
                          permission = permission,
                          onOpenNotificationListenerSettings = config.onOpenNotificationListenerSettings,
                        )
                      }
                    },
                    modifier = Modifier
                      .size(32.dp)
                      .testTag("permission_system_settings_$permKey"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                      contentDescription = "Open system settings for ${permission.title}",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                  }

                  if (isGranted) {
                    OutlinedButton(
                      onClick = {
                        preferencesRepository.revokePermission(permission)
                        if (!isInspection && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                          try {
                            context.revokeSelfPermissionsOnKill(permission.manifestPermissions)
                          } catch (_: Throwable) {}
                        }
                      },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                      modifier = Modifier
                        .testTag("permission_toggle_$permKey")
                        .testTag("permission_revoke_$permKey"),
                    ) {
                      Text(
                        text = "Revoke",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  } else {
                    Button(
                      onClick = { preferencesRepository.grantPermission(permission) },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                      modifier = Modifier
                        .testTag("permission_toggle_$permKey")
                        .testTag("permission_grant_$permKey"),
                    ) {
                      Text(
                        text = "Grant",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }

              Text(
                text = permission.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Text(
                text = "Total uses: $totalPermUses • Last used: $lastPermFormatted",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("permission_summary_$permKey"),
              )

              if (toolsForPerm.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  toolsForPerm.forEach { tool ->
                    val toolStat = permToolStatsMap[tool]
                      ?: PermissionToolUsageStat(permission = permission, tool = tool)
                    val toolKey = tool.name.lowercase()

                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSelectTool?.invoke(tool) }
                        .padding(vertical = 3.dp, horizontal = 4.dp)
                        .testTag("permission_tool_row_${permKey}_$toolKey"),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Icon(
                          imageVector = tool.icon,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(15.dp),
                        )
                        Text(
                          text = tool.title,
                          style = MaterialTheme.typography.bodySmall,
                          fontWeight = FontWeight.Medium,
                          color = MaterialTheme.colorScheme.onSurface,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }

                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        Surface(
                          shape = CircleShape,
                          color = if (toolStat.useCount > 0) {
                            MaterialTheme.colorScheme.secondaryContainer
                          } else {
                            MaterialTheme.colorScheme.surfaceVariant
                          },
                          contentColor = if (toolStat.useCount > 0) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                          } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                          },
                        ) {
                          Text(
                            text = "${toolStat.useCount} ${if (toolStat.useCount == 1) "use" else "uses"}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                              .padding(horizontal = 6.dp, vertical = 1.dp)
                              .testTag("permission_tool_count_${permKey}_$toolKey"),
                          )
                        }

                        Text(
                          text = "Last: ${toolStat.lastUsedFormatted}",
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                          fontFamily = FontFamily.Monospace,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.testTag("permission_tool_timestamp_${permKey}_$toolKey"),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
