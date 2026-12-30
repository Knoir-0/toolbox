package dev.knoir.toolbox.ui.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.DEFAULT_DATA_BACKUP_FILENAME
import dev.knoir.toolbox.ui.main.DEFAULT_SETTINGS_BACKUP_FILENAME
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.createToolboxToolStorageProvider
import dev.knoir.toolbox.ui.main.exportDataToJson
import dev.knoir.toolbox.ui.main.importDataFromJson
import dev.knoir.toolbox.ui.settings.AppSettingsConfig
import dev.knoir.toolbox.ui.settings.SettingsBackupProvider
import dev.knoir.toolbox.ui.settings.SettingsSupportLinks
import dev.knoir.toolbox.ui.settings.StarSignThemeSource
import dev.knoir.toolbox.ui.settings.SystemMediaSwatch
import dev.knoir.toolbox.ui.settings.SystemMediaThemeSource
import dev.knoir.toolbox.ui.theme.MusicPlayerColorOption
import dev.knoir.toolbox.ui.theme.resolveStarsSignThemeColor

/**
 * Full-Toolbox [AppSettingsConfig] wiring optional feature-module providers
 * ([StarsEngine], [MusicPlayerEngine], [exportDataToJson]/[importDataFromJson], and
 * [GOOD_POSITIVE_MESSAGES]) into the module-agnostic [dev.knoir.toolbox.ui.settings] package.
 *
 * Individual `:apps:*` modules build their own config via [AppSettingsConfig.forAppModule]
 * without referencing any feature engines they don't depend on.
 */
fun createToolboxAppSettingsConfig(): AppSettingsConfig = AppSettingsConfig(
  appName = "Toolbox",
  availableTools = Tool.entries.filter { it != Tool.SETTINGS },
  permissions = AppPermission.entries.toList(),
  attributions = OpenSourceAttributions.all,
  starSignThemeProvider = { rememberToolboxStarSignThemeSource() },
  systemMediaThemeProvider = { rememberToolboxSystemMediaThemeSource() },
  backupProvider = SettingsBackupProvider(
    settingsBackupFilename = DEFAULT_SETTINGS_BACKUP_FILENAME,
    dataBackupSupported = true,
    dataBackupFilename = DEFAULT_DATA_BACKUP_FILENAME,
    dataBackupDescription = "Save your tool data (notes, tasks, calendar events, custom recipes, plant schedule, saved dice rolls, saved codes, custom tunings, progressions, and music playlists/favorites/stats) to a JSON file, or restore from either a full backup or a single-tool backup.",
    exportData = { context -> exportDataToJson(context) },
    importData = { json, context -> importDataFromJson(json, context) },
  ),
  toolStorageProvider = createToolboxToolStorageProvider(),
  supportLinks = SettingsSupportLinks(
    reportBugUrl = GITHUB_REPORT_BUG_URL,
    requestFeatureUrl = GITHUB_REQUEST_FEATURE_URL,
    donateUrl = DONATE_URL,
    donatePositiveMessages = GOOD_POSITIVE_MESSAGES,
  ),
  licenseTitle = TOOLBOX_LICENSE_TITLE,
  licenseText = TOOLBOX_LICENSE_TEXT,
  onOpenNotificationListenerSettings = { context ->
    MusicPlayerEngine.openSystemMediaListenerSettings(context)
  },
)

@Composable
fun rememberToolboxStarSignThemeSource(): StarSignThemeSource {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val lifecycleOwner = LocalLifecycleOwner.current

  LaunchedEffect(context, isInspection) {
    if (!isInspection) {
      StarsEngine.resolveCurrentSign(context = context)
    }
  }
  DisposableEffect(lifecycleOwner, context, isInspection) {
    if (isInspection) {
      onDispose {}
    } else {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          StarsEngine.resolveCurrentSign(context = context)
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }
  }

  val sign = StarsEngine.activeSignState
  val color = remember(sign) { resolveStarsSignThemeColor(sign) }
  return remember(sign, color, context, isInspection) {
    StarSignThemeSource(
      displayName = sign.displayName,
      glyph = sign.glyph,
      powerColorName = sign.powerColorName,
      powerColorHex = sign.powerColorHex,
      dateRange = sign.dateRange,
      resolvedColor = color,
      onRefresh = {
        if (!isInspection) {
          StarsEngine.resolveCurrentSign(context = context)
        }
      },
    )
  }
}

@Composable
fun rememberToolboxSystemMediaThemeSource(): SystemMediaThemeSource {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var isListenerEnabled by remember(context, isInspection) {
    mutableStateOf(
      if (isInspection) true else MusicPlayerEngine.isSystemMediaListenerEnabled(context),
    )
  }

  LaunchedEffect(context, isInspection) {
    if (!isInspection) {
      isListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(context)
      MusicPlayerEngine.syncExternalSystemMediaSessions(context)
    }
  }

  DisposableEffect(lifecycleOwner, context, isInspection) {
    if (isInspection) {
      onDispose {}
    } else {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          isListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(context)
          MusicPlayerEngine.syncExternalSystemMediaSessions(context)
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }
  }

  val palette = MusicPlayerEngine.activeTrackPalette
  val track = MusicPlayerEngine.activeTrack
  val externalInfo = MusicPlayerEngine.activeSystemMediaInfo
  val isPlaying = MusicPlayerEngine.isMusicPlaying

  val swatches = remember(palette) {
    MusicPlayerColorOption.entries.map { option ->
      SystemMediaSwatch(
        option = option,
        color = option.resolveColor(palette),
        hex = option.resolveHex(palette),
      )
    }
  }

  val activeTrackSummary = remember(externalInfo, track) {
    when {
      externalInfo != null && externalInfo.isExternalApp -> {
        val artistOrApp = externalInfo.artist.ifBlank { externalInfo.sourceAppName }
        if (artistOrApp.isNotBlank()) "${externalInfo.title} • $artistOrApp" else externalInfo.title
      }
      track != null -> "${track.title} • ${track.artist}"
      else -> null
    }
  }

  val playingStatusSummary = remember(isPlaying, externalInfo, track) {
    when {
      isPlaying && externalInfo != null && externalInfo.isExternalApp -> {
        val sourceSuffix = externalInfo.sourceAppName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
        "Playing ${externalInfo.title}$sourceSuffix"
      }
      isPlaying && track != null -> "Playing ${track.title}"
      isPlaying -> "Active while system media is playing"
      else -> null
    }
  }

  return SystemMediaThemeSource(
    isPlaying = isPlaying,
    isListenerEnabled = isListenerEnabled,
    isExternalMediaApp = externalInfo?.isExternalApp == true,
    activeTrackSummary = activeTrackSummary,
    playingStatusSummary = playingStatusSummary,
    swatches = swatches,
    onSync = {
      if (!isInspection) {
        isListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(context)
        MusicPlayerEngine.syncExternalSystemMediaSessions(context)
      }
    },
    onOpenListenerSettings = { ctx ->
      MusicPlayerEngine.openSystemMediaListenerSettings(ctx)
    },
  )
}
