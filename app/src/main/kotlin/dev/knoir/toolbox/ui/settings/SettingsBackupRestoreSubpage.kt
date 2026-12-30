package dev.knoir.toolbox.ui.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.exportSettingsToJson
import dev.knoir.toolbox.ui.main.importSettingsFromJson
import dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.Card
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.TextButton
import dev.knoir.toolbox.ui.theme.currentBackgroundTexture
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import dev.knoir.toolbox.ui.tools.ToolboxTopBar

/**
 * Full-screen **Backup & Restore** sub-page:
 * - Settings JSON export & import (all app modules).
 * - App Data JSON export & import (only rendered when `config.backupProvider.canBackupData`).
 * - Reset All Settings to Defaults button with Material 3 confirmation dialog.
 */
@Composable
fun SettingsBackupRestoreSubpage(
  config: AppSettingsConfig,
  preferencesRepository: NavigationPreferencesRepository,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
  onSettingsReset: (() -> Unit)? = null,
  onDataRestored: (() -> Unit)? = null,
) {
  BackHandler { onNavigateBack() }

  val context = LocalContext.current
  val backgroundTexture = currentBackgroundTexture()
  val backupProvider = config.backupProvider

  var backupRestoreStatus by rememberSaveable { mutableStateOf<String?>(null) }
  var dataBackupRestoreStatus by rememberSaveable { mutableStateOf<String?>(null) }
  var showResetConfirmDialog by rememberSaveable { mutableStateOf(false) }

  val backupDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      try {
        val jsonContent = exportSettingsToJson(preferencesRepository)
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
          outputStream.write(jsonContent.toByteArray(Charsets.UTF_8))
        }
        backupRestoreStatus = "Settings backed up successfully."
        Toast.makeText(context, "Settings backed up to file", Toast.LENGTH_SHORT).show()
      } catch (e: Exception) {
        preferencesRepository.logError(
          throwable = e,
          source = "Settings",
          customMessage = "Failed to export settings to file.",
        )
        backupRestoreStatus = "Failed to export settings to file."
        Toast.makeText(context, "Failed to backup settings", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val restoreDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      try {
        val jsonContent = context.contentResolver.openInputStream(uri)?.use { inputStream ->
          inputStream.bufferedReader(Charsets.UTF_8).readText()
        } ?: ""
        val imported = importSettingsFromJson(jsonContent, preferencesRepository)
        if (imported) {
          backupRestoreStatus = "Settings restored successfully."
          Toast.makeText(context, "Settings restored from file", Toast.LENGTH_SHORT).show()
        } else {
          preferencesRepository.logError(
            message = "Invalid or unrecognized settings backup file.",
            source = "Settings",
          )
          backupRestoreStatus = "Invalid or unrecognized settings backup file."
          Toast.makeText(context, "Invalid settings backup file", Toast.LENGTH_SHORT).show()
        }
      } catch (e: Exception) {
        preferencesRepository.logError(
          throwable = e,
          source = "Settings",
          customMessage = "Failed to read settings backup file.",
        )
        backupRestoreStatus = "Failed to read settings backup file."
        Toast.makeText(context, "Failed to restore settings", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val backupDataDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    val exporter = backupProvider.exportData
    if (uri != null && exporter != null) {
      try {
        val jsonContent = exporter(context)
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
          outputStream.write(jsonContent.toByteArray(Charsets.UTF_8))
        }
        dataBackupRestoreStatus = "Data backed up successfully."
        Toast.makeText(context, "Data backed up to file", Toast.LENGTH_SHORT).show()
      } catch (e: Exception) {
        preferencesRepository.logError(
          throwable = e,
          source = "Settings",
          customMessage = "Failed to export data to file.",
        )
        dataBackupRestoreStatus = "Failed to export data to file."
        Toast.makeText(context, "Failed to backup data", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val restoreDataDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    val importer = backupProvider.importData
    if (uri != null && importer != null) {
      try {
        val jsonContent = context.contentResolver.openInputStream(uri)?.use { inputStream ->
          inputStream.bufferedReader(Charsets.UTF_8).readText()
        } ?: ""
        val imported = importer(jsonContent, context)
        if (imported) {
          dataBackupRestoreStatus = "Data restored successfully."
          Toast.makeText(context, "Data restored from file", Toast.LENGTH_SHORT).show()
          onDataRestored?.invoke()
        } else {
          preferencesRepository.logError(
            message = "Invalid or unrecognized data backup file.",
            source = "Settings",
          )
          dataBackupRestoreStatus = "Invalid or unrecognized data backup file."
          Toast.makeText(context, "Invalid data backup file", Toast.LENGTH_SHORT).show()
        }
      } catch (e: Exception) {
        preferencesRepository.logError(
          throwable = e,
          source = "Settings",
          customMessage = "Failed to read data backup file.",
        )
        dataBackupRestoreStatus = "Failed to read data backup file."
        Toast.makeText(context, "Failed to restore data", Toast.LENGTH_SHORT).show()
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
      .testTag("settings_backup_restore_subpage"),
  ) {
    ToolboxTopBar(
      title = "Backup & Restore",
      subtext = "${config.appName} JSON export, import & reset",
      icon = Icons.Default.SaveAlt,
      onNavigateBack = onNavigateBack,
      backContentDescription = "Back to Settings",
      backButtonTestTag = "action_navigate_back",
      showSettingsAction = false,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. Settings JSON Backup Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("settings_backup_restore_card")
          .testTag("backup_restore_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "${config.appName} Settings",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (config.isSingleTool) {
              "Save your theme, colors, and style preferences to a JSON file or restore them from a previous backup."
            } else {
              "Save your current settings (theme, colors, style, and tool layout) to a JSON file or restore settings from a previous backup."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = { backupDocumentLauncher.launch(backupProvider.settingsBackupFilename) },
              modifier = Modifier
                .weight(1f)
                .testTag("backup_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Default.FileUpload,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Backup")
            }

            OutlinedButton(
              onClick = { restoreDocumentLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
              modifier = Modifier
                .weight(1f)
                .testTag("restore_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Default.FileDownload,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Restore")
            }
          }

          backupRestoreStatus?.let { statusMessage ->
            Text(
              text = statusMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("backup_restore_status"),
            )
          }
        }
      }

      // 2. App Data JSON Backup Card (only when module supports data backup)
      if (backupProvider.canBackupData) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("data_backup_restore_card"),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
          shape = RoundedCornerShape(16.dp),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "App Data",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (backupProvider.dataBackupDescription.isNotBlank()) {
              Text(
                text = backupProvider.dataBackupDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = { backupDataDocumentLauncher.launch(backupProvider.dataBackupFilename) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("backup_data_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.FileUpload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Backup")
              }

              OutlinedButton(
                onClick = { restoreDataDocumentLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("restore_data_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.FileDownload,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore")
              }
            }

            dataBackupRestoreStatus?.let { statusMessage ->
              Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("data_backup_restore_status"),
              )
            }
          }
        }
      }

      // 3. Reset All Settings to Defaults
      OutlinedButton(
        onClick = { showResetConfirmDialog = true },
        shape = CircleShape,
        colors = ButtonDefaults.outlinedButtonColors(
          contentColor = MaterialTheme.colorScheme.error,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("reset_defaults_button"),
      ) {
        Icon(
          imageVector = Icons.Default.RestartAlt,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Reset All Settings to Defaults")
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  if (showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      shape = RoundedCornerShape(28.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      modifier = Modifier.testTag("reset_settings_confirm_dialog"),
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
              text = "Reset All Settings?",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Restore defaults across ${config.appName}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      text = {
        Text(
          text = if (config.isSingleTool) {
            "Are you sure you want to reset all ${config.appName} settings (theme, colors, style, and permissions) back to their defaults?"
          } else {
            "Are you sure you want to reset all ${config.appName} settings (theme, colors, tool order, visibility, and usage stats) back to their defaults?"
          },
        )
      },
      confirmButton = {
        Button(
          onClick = {
            resetAllSettingsToDefaults(preferencesRepository)
            backupRestoreStatus = null
            dataBackupRestoreStatus = null
            showResetConfirmDialog = false
            onSettingsReset?.invoke()
          },
          shape = CircleShape,
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
          modifier = Modifier.testTag("confirm_reset_settings_button"),
        ) {
          Text("Reset")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showResetConfirmDialog = false },
          shape = CircleShape,
          modifier = Modifier.testTag("cancel_reset_settings_button"),
        ) {
          Text("Cancel")
        }
      },
    )
  }
}
