package dev.knoir.toolbox.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import dev.knoir.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import dev.knoir.toolbox.ui.main.ToolCategory
import dev.knoir.toolbox.ui.main.addToolToHomeScreen
import androidx.compose.material3.AlertDialog
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import dev.knoir.toolbox.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.knoir.toolbox.ui.theme.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.OutlinedCard
import dev.knoir.toolbox.ui.theme.resolveCardShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import dev.knoir.toolbox.ui.theme.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import dev.knoir.toolbox.ui.theme.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.main.ACCENT_COLOR_MUSIC_PLAYER
import dev.knoir.toolbox.ui.main.AppPermission
import dev.knoir.toolbox.ui.main.BackgroundTexture
import dev.knoir.toolbox.ui.main.CategorySortingOption
import dev.knoir.toolbox.ui.main.CategoryToolSortingOption
import dev.knoir.toolbox.ui.main.DEFAULT_ACCENT_COLOR_AUTO
import dev.knoir.toolbox.ui.main.DEFAULT_BACKGROUND_TEXTURE
import dev.knoir.toolbox.ui.main.DEFAULT_DATA_BACKUP_FILENAME
import dev.knoir.toolbox.ui.main.DEFAULT_SETTINGS_BACKUP_FILENAME
import dev.knoir.toolbox.ui.main.DEFAULT_THEME_COLOR_SYSTEM
import dev.knoir.toolbox.ui.main.ErrorLogEntry
import dev.knoir.toolbox.ui.main.ErrorLogManager
import dev.knoir.toolbox.ui.main.FALLBACK_THEME_COLOR_HEX
import dev.knoir.toolbox.ui.main.InMemoryNavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.MAX_ERROR_LOG_ENTRIES
import dev.knoir.toolbox.ui.main.MAX_TOOLS_PER_ROW
import dev.knoir.toolbox.ui.main.MIN_TOOLS_PER_ROW
import dev.knoir.toolbox.ui.main.NavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.PermissionToolUsageStat
import dev.knoir.toolbox.ui.main.THEME_COLOR_STARS_SIGN
import dev.knoir.toolbox.ui.main.ThemeMode
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.main.ToolSortOrder
import dev.knoir.toolbox.ui.main.ToolSortingOption
import dev.knoir.toolbox.ui.main.coerceToolsPerRow
import dev.knoir.toolbox.ui.main.exportDataToJson
import dev.knoir.toolbox.ui.main.exportSettingsToJson
import dev.knoir.toolbox.ui.main.formatPermissionUsageTimestamp
import dev.knoir.toolbox.ui.main.importDataFromJson
import dev.knoir.toolbox.ui.main.importSettingsFromJson
import dev.knoir.toolbox.ui.main.rememberNavigationPreferencesRepository
import dev.knoir.toolbox.ui.main.resetAllSettingsToDefaults
import dev.knoir.toolbox.ui.theme.AccentHarmonyOption
import dev.knoir.toolbox.ui.theme.BackgroundTexturePreviewBox
import dev.knoir.toolbox.ui.theme.HexagonShape
import dev.knoir.toolbox.ui.theme.MusicPlayerColorOption
import dev.knoir.toolbox.ui.theme.calculateAccentHarmonyColor
import dev.knoir.toolbox.ui.theme.colorToHexString
import dev.knoir.toolbox.ui.theme.isAutoAccentColorSetting
import dev.knoir.toolbox.ui.theme.isMusicPlayerThemeColorSetting
import dev.knoir.toolbox.ui.theme.isStarsSignThemeColorSetting
import dev.knoir.toolbox.ui.theme.parseHexColor
import dev.knoir.toolbox.ui.theme.resolveStarsSignThemeColor
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay
data class ColorPreset(
  val name: String,
  val hex: String,
  val color: Color,
  val isFallbackDefault: Boolean = false,
)

val PRESET_COLORS = listOf(
  ColorPreset("Purple (Default)", FALLBACK_THEME_COLOR_HEX, dev.knoir.toolbox.ui.theme.ToolboxFallbackPurple, isFallbackDefault = true),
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
  ColorPreset("Purple", FALLBACK_THEME_COLOR_HEX, dev.knoir.toolbox.ui.theme.ToolboxFallbackPurple),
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
  try {
    when (permission) {
      AppPermission.NOTIFICATION_LISTENER -> {
        MusicPlayerEngine.openSystemMediaListenerSettings(context)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  modifier: Modifier = Modifier,
  preferencesRepository: NavigationPreferencesRepository = rememberNavigationPreferencesRepository(),
  initialSortingExpanded: Boolean = false,
  initialVisibilityExpanded: Boolean = false,
  initialCollapsedCategories: Set<ToolCategory> = remember { ToolCategory.entries.toSet() },
  initialThemeColorExpanded: Boolean = false,
  initialAccentColorExpanded: Boolean = false,
  initialBackgroundTextureExpanded: Boolean = false,
  initialPermissionsExpanded: Boolean = false,
  initialBackupRestoreExpanded: Boolean = false,
  initialErrorLogsDialogVisible: Boolean = false,
  initialLicenseDialogVisible: Boolean = false,
  feedbackIconsRandom: Random = Random.Default,
  donatePositionRandom: Random = Random.Default,
  donateEasterEggRandom: Random = Random.Default,
  nowTimestampProvider: () -> Long = { System.currentTimeMillis() },
  onOpenUrl: ((String) -> Unit)? = null,
  onSelectTool: ((Tool) -> Unit)? = null,
  showTopBar: Boolean = true,
) {
  val themeSettings by preferencesRepository.themeSettingsFlow.collectAsState()
  val (
    themeMode,
    themeColor,
    accentColor,
    musicPlayerThemeEnabled,
    musicPlayerColorOption,
    backgroundTexture,
    hexagonIconButtons,
  ) = themeSettings
  val hiddenTools by preferencesRepository.hiddenToolsFlow.collectAsState()
  val toolSorting by preferencesRepository.toolSortingFlow.collectAsState()
  val toolSortOrder by preferencesRepository.toolSortOrderFlow.collectAsState()
  val categorySorting by preferencesRepository.categorySortingFlow.collectAsState()
  val categoryToolSorting by preferencesRepository.categoryToolSortingFlow.collectAsState()
  val toolUsageCounts by preferencesRepository.toolUsageCountsFlow.collectAsState()
  val toolsPerRow by preferencesRepository.toolsPerRowFlow.collectAsState()
  val permissionGrantStates by preferencesRepository.permissionGrantStatesFlow.collectAsState()
  val permissionUsageStats by preferencesRepository.permissionUsageStatsFlow.collectAsState()
  val errorLogs by preferencesRepository.errorLogsFlow.collectAsState()

  var isSortingExpanded by rememberSaveable { mutableStateOf(initialSortingExpanded) }
  var isThemeColorExpanded by rememberSaveable { mutableStateOf(initialThemeColorExpanded) }
  var isAccentColorExpanded by rememberSaveable { mutableStateOf(initialAccentColorExpanded) }
  var isBackgroundTextureExpanded by rememberSaveable { mutableStateOf(initialBackgroundTextureExpanded) }
  var isPermissionsExpanded by rememberSaveable { mutableStateOf(initialPermissionsExpanded) }
  var isBackupRestoreExpanded by rememberSaveable { mutableStateOf(initialBackupRestoreExpanded) }
  var showErrorLogsDialog by rememberSaveable { mutableStateOf(initialErrorLogsDialogVisible) }
  var showLicenseDialog by rememberSaveable { mutableStateOf(initialLicenseDialogVisible) }
  val moveDonateButtonToTop = rememberSaveable {
    shouldMoveDonateButtonToTop(donatePositionRandom)
  }
  val haptic = LocalHapticFeedback.current
  val context = LocalContext.current

  if (showErrorLogsDialog) {
    ErrorLogsFullScreenView(
      errorLogs = errorLogs,
      onNavigateBack = { showErrorLogsDialog = false },
      onClearErrorLogs = { preferencesRepository.clearErrorLogs() },
      modifier = modifier,
    )
    return
  }

  if (showLicenseDialog) {
    LicenseFullScreenView(
      onNavigateBack = { showLicenseDialog = false },
      modifier = modifier,
    )
    return
  }

  var customHexInput by rememberSaveable(themeColor) {
    mutableStateOf(resolveInitialCustomHexInput(themeColor))
  }

  var customAccentHexInput by rememberSaveable(accentColor) {
    mutableStateOf(resolveInitialCustomHexInput(accentColor))
  }

  val scrollState = rememberScrollState()

  Column(
    modifier = modifier
      .fillMaxSize()
      .then(
        if (showTopBar) {
          Modifier.toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
        } else {
          Modifier
        },
      ),
  ) {
    if (showTopBar) {
      // Standard Tool Header Bar (DESIGN_LANGUAGE.md Section 5.1)
      ToolboxTopBar(
        title = "Settings",
        subtext = "Customize theme, colors, and toolbox tools",
        icon = Icons.Default.Settings,
        showSettingsAction = false,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .testTag("settings_screen"),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      if (moveDonateButtonToTop) {
        SettingsDonateButton(
          preferencesRepository = preferencesRepository,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onOpenUrl?.invoke(DONATE_URL) ?: openExternalUrl(context, DONATE_URL)
          },
          donateEasterEggRandom = donateEasterEggRandom,
          nowTimestampProvider = nowTimestampProvider,
          modifier = Modifier.testTag("donate_button_top"),
        )
      }

      // Section 1: Toolbox Default Sorting (Collapsible)
      val sortingSummary = remember(toolSorting, toolSortOrder, categorySorting, categoryToolSorting, toolsPerRow) {
        val sortModeLabel = when (toolSorting) {
          ToolSortingOption.USER_CHOICE -> "Manual"
          ToolSortingOption.TOOL_CATEGORIES -> {
            val catOrder = when (categorySorting) {
              CategorySortingOption.MANUAL -> "Manual"
              CategorySortingOption.ALPHABETICAL -> "Alpha"
              CategorySortingOption.USAGE -> "Usage"
            }
            "Categories ($catOrder)"
          }
          ToolSortingOption.USAGE -> "Usage"
          ToolSortingOption.ALPHABETICAL -> {
            val dir = if (toolSortOrder == ToolSortOrder.ASCENDING) "A–Z" else "Z–A"
            "Alphabetical ($dir)"
          }
        }
        "$sortModeLabel • $toolsPerRow per row"
      }

      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("toolbox_sorting_card"),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Collapsible Header Row
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .clickable { isSortingExpanded = !isSortingExpanded }
              .testTag("toolbox_sorting_toggle")
              .testTag("default_sorting_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = "Default Sorting",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = sortingSummary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.testTag("default_sorting_summary"),
                )
              }
            }

            val sortingRotationAngle by animateFloatAsState(
              targetValue = if (isSortingExpanded) 180f else 0f,
              label = "default_sorting_chevron",
            )

            IconButton(
              onClick = { isSortingExpanded = !isSortingExpanded },
            ) {
              Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = if (isSortingExpanded) "Collapse default sorting" else "Expand default sorting",
                modifier = Modifier.rotate(sortingRotationAngle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          AnimatedVisibility(
            visible = isSortingExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = "Choose how tools are ordered and paginated in the navigation panel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth(),
              ) {
                val sortingOptions = listOf(
                  Triple(ToolSortingOption.USER_CHOICE, "Manual", Icons.Default.TouchApp),
                  Triple(ToolSortingOption.TOOL_CATEGORIES, "Categories", Icons.Default.Category),
                  Triple(ToolSortingOption.USAGE, "Usage", Icons.AutoMirrored.Filled.TrendingUp),
                  Triple(ToolSortingOption.ALPHABETICAL, "Alpha", Icons.Default.SortByAlpha),
                )

                sortingOptions.forEachIndexed { index, (option, label, icon) ->
                  SegmentedButton(
                    selected = toolSorting == option,
                    onClick = { preferencesRepository.setToolSorting(option) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = sortingOptions.size),
                    icon = {},
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    modifier = Modifier
                      .testTag("sorting_option_${option.name.lowercase()}")
                      .then(if (option == ToolSortingOption.ALPHABETICAL) Modifier.testTag("sorting_option_alpha") else Modifier),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        maxLines = 1,
                      )
                    }
                  }
                }
              }

              AnimatedVisibility(
                visible = toolSorting == ToolSortingOption.TOOL_CATEGORIES,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  // Category Order Pill Selector
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "Category order",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    SingleChoiceSegmentedButtonRow(
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_sorting_selector"),
                    ) {
                      val categoryOptions = listOf(
                        Triple(CategorySortingOption.MANUAL, "Manual", Icons.Default.TouchApp),
                        Triple(CategorySortingOption.ALPHABETICAL, "Alpha", Icons.Default.SortByAlpha),
                        Triple(CategorySortingOption.USAGE, "Usage", Icons.AutoMirrored.Filled.TrendingUp),
                      )

                      categoryOptions.forEachIndexed { index, (option, label, icon) ->
                        SegmentedButton(
                          selected = categorySorting == option,
                          onClick = { preferencesRepository.setCategorySorting(option) },
                          shape = SegmentedButtonDefaults.itemShape(index = index, count = categoryOptions.size),
                          icon = {},
                          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                          modifier = Modifier
                            .testTag("category_sorting_${option.name.lowercase()}")
                            .then(if (option == CategorySortingOption.ALPHABETICAL) Modifier.testTag("category_sorting_alpha") else Modifier),
                        ) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                          ) {
                            Icon(
                              imageVector = icon,
                              contentDescription = null,
                              modifier = Modifier.size(14.dp),
                            )
                            Text(
                              text = label,
                              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                              maxLines = 1,
                            )
                          }
                        }
                      }
                    }

                    Text(
                      text = when (categorySorting) {
                        CategorySortingOption.MANUAL -> "Categories appear in standard predefined order."
                        CategorySortingOption.ALPHABETICAL -> "Categories appear alphabetically from A to Z."
                        CategorySortingOption.USAGE -> "Categories appear with your most frequently used categories first."
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }

                  // Tools Within Categories Order Pill Selector
                  Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "Tools within categories",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    SingleChoiceSegmentedButtonRow(
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_tool_sorting_selector"),
                    ) {
                      val toolOptions = listOf(
                        Triple(CategoryToolSortingOption.MANUAL, "Manual", Icons.Default.TouchApp),
                        Triple(CategoryToolSortingOption.ALPHABETICAL, "Alpha", Icons.Default.SortByAlpha),
                        Triple(CategoryToolSortingOption.USAGE, "Usage", Icons.AutoMirrored.Filled.TrendingUp),
                      )

                      toolOptions.forEachIndexed { index, (option, label, icon) ->
                        SegmentedButton(
                          selected = categoryToolSorting == option,
                          onClick = { preferencesRepository.setCategoryToolSorting(option) },
                          shape = SegmentedButtonDefaults.itemShape(index = index, count = toolOptions.size),
                          icon = {},
                          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                          modifier = Modifier
                            .testTag("category_tool_sorting_${option.name.lowercase()}")
                            .then(if (option == CategoryToolSortingOption.ALPHABETICAL) Modifier.testTag("category_tool_sorting_alpha") else Modifier),
                        ) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                          ) {
                            Icon(
                              imageVector = icon,
                              contentDescription = null,
                              modifier = Modifier.size(14.dp),
                            )
                            Text(
                              text = label,
                              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                              maxLines = 1,
                            )
                          }
                        }
                      }
                    }

                    Text(
                      text = when (categoryToolSorting) {
                        CategoryToolSortingOption.MANUAL -> "Tools within each category appear in manual order. Touch and hold a tool to drag and drop it within its category."
                        CategoryToolSortingOption.ALPHABETICAL -> "Tools within each category appear alphabetically from A to Z."
                        CategoryToolSortingOption.USAGE -> "Tools within each category appear with your most used tools first."
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }

              AnimatedVisibility(
                visible = toolSorting == ToolSortingOption.ALPHABETICAL,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("alphabetical_sort_order_selector"),
                  ) {
                    val sortOrders = listOf(
                      Triple(ToolSortOrder.ASCENDING, "Ascending", Icons.Default.ArrowUpward),
                      Triple(ToolSortOrder.DESCENDING, "Descending", Icons.Default.ArrowDownward),
                    )

                    sortOrders.forEachIndexed { index, (order, label, icon) ->
                      SegmentedButton(
                        selected = toolSortOrder == order,
                        onClick = { preferencesRepository.setToolSortOrder(order) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = sortOrders.size),
                        icon = {},
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("sort_order_${order.name.lowercase()}"),
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                          )
                          Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            maxLines = 1,
                          )
                        }
                      }
                    }
                  }

                  Text(
                    text = if (toolSortOrder == ToolSortOrder.ASCENDING) {
                      "Tools will appear alphabetically from A to Z."
                    } else {
                      "Tools will appear reverse alphabetically from Z to A."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }

              if (toolSorting == ToolSortingOption.USAGE) {
                Text(
                  text = "Tools will appear with your most frequently used tools first.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = "Tools per row",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                Text(
                  text = "$toolsPerRow",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("settings_tools_per_row_count"),
                )
              }

              Text(
                text = if (toolSorting == ToolSortingOption.TOOL_CATEGORIES) {
                  "Small categories will share a single row when their combined tool count fits within this setting."
                } else {
                  "Number of tool icons displayed per row in the toolbox panel."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              val coercedToolsPerRow = coerceToolsPerRow(toolsPerRow)
              val stops = (MIN_TOOLS_PER_ROW..MAX_TOOLS_PER_ROW).toList()
              val activeColor = MaterialTheme.colorScheme.primary
              SteppedStopSlider(
                value = coercedToolsPerRow,
                minValue = MIN_TOOLS_PER_ROW,
                maxValue = MAX_TOOLS_PER_ROW,
                onValueChange = { newValue ->
                  preferencesRepository.setToolsPerRow(coerceToolsPerRow(newValue))
                },
                modifier = Modifier.testTag("settings_tools_per_row_slider"),
              )
            }
          }
        }
      }

    // Section 2: Theme Mode
    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Theme Mode",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Text(
          text = "Choose light, dark, or follow system theme",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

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
              onClick = { preferencesRepository.setThemeMode(mode) },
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

    // Section 3: Theme Color (Collapsible)
    val localContext = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isSystemMediaListenerEnabled by remember(localContext) {
      mutableStateOf(
        if (isInspection) true else MusicPlayerEngine.isSystemMediaListenerEnabled(localContext)
      )
    }
    val currentMusicPalette = MusicPlayerEngine.activeTrackPalette
    val currentMusicTrack = MusicPlayerEngine.activeTrack
    val activeSystemMediaInfo = MusicPlayerEngine.activeSystemMediaInfo
    val isMusicPlaying = MusicPlayerEngine.isMusicPlaying
    LaunchedEffect(localContext, isThemeColorExpanded, musicPlayerThemeEnabled, themeColor) {
      if (!isInspection) {
        isSystemMediaListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(localContext)
        MusicPlayerEngine.syncExternalSystemMediaSessions(localContext)
        StarsEngine.resolveCurrentSign(context = localContext)
      }
    }
    DisposableEffect(lifecycleOwner, localContext, isInspection) {
      if (isInspection) {
        onDispose {}
      } else {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            isSystemMediaListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(localContext)
            MusicPlayerEngine.syncExternalSystemMediaSessions(localContext)
            StarsEngine.resolveCurrentSign(context = localContext)
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
          lifecycleOwner.lifecycle.removeObserver(observer)
        }
      }
    }
    val selectedMusicColorOption = remember(themeColor, musicPlayerColorOption) {
      MusicPlayerColorOption.fromPrefValue(themeColor)
        ?: MusicPlayerColorOption.fromPrefValue(musicPlayerColorOption)
        ?: MusicPlayerColorOption.DOMINANT
    }
    val activeMusicThemeColor = remember(currentMusicPalette, selectedMusicColorOption) {
      selectedMusicColorOption.resolveColor(currentMusicPalette)
    }
    val currentStarsSign = StarsEngine.activeSignState
    val currentStarsSignColor = remember(currentStarsSign) {
      resolveStarsSignThemeColor(currentStarsSign)
    }
    val isStarsSignSelected = isStarsSignThemeColorSetting(themeColor)
    val isMusicThemeCurrentlyActive = musicPlayerThemeEnabled && isMusicPlaying
    val activeThemeColorPreset = PRESET_COLORS.find { it.hex.equals(themeColor, ignoreCase = true) }
    val fallbackThemeColorSummary = when {
      themeColor == DEFAULT_THEME_COLOR_SYSTEM || isMusicPlayerThemeColorSetting(themeColor) -> "System Preset"
      isStarsSignSelected -> "Current Star Sign (${currentStarsSign.displayName})"
      activeThemeColorPreset != null -> "${activeThemeColorPreset.name} (${activeThemeColorPreset.hex})"
      else -> "Custom ($themeColor)"
    }
    val themeColorSummary = if (isMusicThemeCurrentlyActive) {
      "${selectedMusicColorOption.label} • Fallback: $fallbackThemeColorSummary"
    } else {
      fallbackThemeColorSummary
    }
    val activeThemeColorBadge = when {
      isMusicThemeCurrentlyActive -> activeMusicThemeColor
      isStarsSignSelected -> currentStarsSignColor
      themeColor == DEFAULT_THEME_COLOR_SYSTEM || isMusicPlayerThemeColorSetting(themeColor) -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          MaterialTheme.colorScheme.primary
        } else {
          dev.knoir.toolbox.ui.theme.ToolboxFallbackPurple
        }
      }
      else -> parseHexColor(themeColor) ?: MaterialTheme.colorScheme.primary
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("theme_color_card"),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Collapsible Header Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isThemeColorExpanded = !isThemeColorExpanded }
            .testTag("theme_color_toggle"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.Palette,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Theme Color",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = themeColorSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(activeThemeColorBadge)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )

            val rotationAngle by animateFloatAsState(
              targetValue = if (isThemeColorExpanded) 180f else 0f,
              label = "theme_color_chevron",
            )

            IconButton(
              onClick = { isThemeColorExpanded = !isThemeColorExpanded },
            ) {
              Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = if (isThemeColorExpanded) "Collapse theme color" else "Expand theme color",
                modifier = Modifier.rotate(rotationAngle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        AnimatedVisibility(
          visible = isThemeColorExpanded,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "Default uses system preset (Material You on Android 12+, #8E66A6 fallback on older Android versions).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // System Preset Option Card
            val isSystemSelected =
              themeColor == DEFAULT_THEME_COLOR_SYSTEM || isMusicPlayerThemeColorSetting(themeColor)
            OutlinedCard(
              onClick = {
                preferencesRepository.setThemeColor(DEFAULT_THEME_COLOR_SYSTEM)
                customHexInput = ""
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("color_preset_system"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(
                  if (isSystemSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (isSystemSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          dev.knoir.toolbox.ui.theme.ToolboxFallbackPurple
                        }
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isSystemSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Column {
                    Text(
                      text = "System Preset",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Material You dynamic colors"
                      } else {
                        "Toolbox Purple (#8E66A6) fallback"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                if (isSystemSelected) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ) {
                    Text(
                      text = "Active",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }

            // Current Stars Sign Option Card (directly under System Preset)
            OutlinedCard(
              onClick = {
                if (!isInspection) {
                  StarsEngine.resolveCurrentSign(context = localContext)
                }
                preferencesRepository.setThemeColor(THEME_COLOR_STARS_SIGN)
                customHexInput = ""
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("color_preset_stars_sign"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(
                  if (isStarsSignSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (isStarsSignSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(currentStarsSignColor),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isStarsSignSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    } else {
                      Text(
                        text = currentStarsSign.glyph,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                  Column {
                    Text(
                      text = "Current Star Sign (${currentStarsSign.displayName})",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${currentStarsSign.powerColorName} (${currentStarsSign.powerColorHex}) • ${currentStarsSign.dateRange}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                if (isStarsSignSelected) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ) {
                    Text(
                      text = "Active",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }

            // Music Player Colors Option Card (Checkbox, checked by default) & Swatches
            val isMusicThemeSelected = musicPlayerThemeEnabled
            OutlinedCard(
              modifier = Modifier
                .fillMaxWidth()
                .clip(resolveCardShape(RoundedCornerShape(12.dp)))
                .toggleable(
                  value = isMusicThemeSelected,
                  role = Role.Checkbox,
                  onValueChange = { checked ->
                    preferencesRepository.setMusicPlayerThemeEnabled(checked)
                    if (checked && !isInspection) {
                      isSystemMediaListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(localContext)
                      MusicPlayerEngine.syncExternalSystemMediaSessions(localContext)
                    }
                  },
                )
                .testTag("color_preset_music_player"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(
                  if (isMusicThemeSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (isMusicThemeSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Checkbox(
                    checked = isMusicThemeSelected,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                      checkedColor = MaterialTheme.colorScheme.primary,
                      uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  )
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(activeMusicThemeColor),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Default.MusicNote,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(15.dp),
                    )
                  }
                  Column {
                    Text(
                      text = if (isMusicThemeSelected) {
                        selectedMusicColorOption.label
                      } else {
                        "System Media Colors"
                      },
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = when {
                        !isMusicThemeSelected ->
                          "When checked, themes app from the active Android system media player (falls back to selected theme color)"
                        isMusicPlaying && activeSystemMediaInfo != null && activeSystemMediaInfo.isExternalApp -> {
                          val sourceSuffix = activeSystemMediaInfo.sourceAppName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                          "Playing ${activeSystemMediaInfo.title}$sourceSuffix (${selectedMusicColorOption.swatchLabel})"
                        }
                        isMusicPlaying && currentMusicTrack != null ->
                          "Playing ${currentMusicTrack.title} (${selectedMusicColorOption.swatchLabel})"
                        isMusicPlaying ->
                          "Active while system media is playing (${selectedMusicColorOption.swatchLabel})"
                        else ->
                          "Follows Android system media player • Fallback: $fallbackThemeColorSummary"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                if (isMusicThemeCurrentlyActive) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ) {
                    Text(
                      text = "Playing",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_music_player_swatches_section"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "System Media Palette",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = when {
                    activeSystemMediaInfo != null && activeSystemMediaInfo.isExternalApp -> {
                      val artistOrApp = activeSystemMediaInfo.artist.ifBlank { activeSystemMediaInfo.sourceAppName }
                      if (artistOrApp.isNotBlank()) "${activeSystemMediaInfo.title} • $artistOrApp" else activeSystemMediaInfo.title
                    }
                    currentMusicTrack != null -> "${currentMusicTrack.title} • ${currentMusicTrack.artist}"
                    else -> "Follows Android system media player"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MusicPlayerColorOption.entries.forEach { musicOption ->
                  val swatchColor = musicOption.resolveColor(currentMusicPalette)
                  val swatchHex = musicOption.resolveHex(currentMusicPalette)
                  val isSwatchSelected = isMusicThemeSelected && selectedMusicColorOption == musicOption

                  Surface(
                    onClick = {
                      preferencesRepository.setMusicPlayerColorOption(musicOption.prefValue)
                      preferencesRepository.setMusicPlayerThemeEnabled(true)
                      if (!isInspection) {
                        isSystemMediaListenerEnabled = MusicPlayerEngine.isSystemMediaListenerEnabled(localContext)
                        MusicPlayerEngine.syncExternalSystemMediaSessions(localContext)
                      }
                    },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("theme_music_swatch_${musicOption.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSwatchSelected) {
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                      width = if (isSwatchSelected) 2.dp else 1.dp,
                      color = if (isSwatchSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                      },
                    ),
                  ) {
                    Column(
                      modifier = Modifier.padding(8.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(40.dp)
                          .background(swatchColor, RoundedCornerShape(10.dp))
                          .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                          ),
                        contentAlignment = Alignment.Center,
                      ) {
                        if (isSwatchSelected) {
                          Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected ${musicOption.label}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                      }
                      Text(
                        text = musicOption.swatchLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSwatchSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSwatchSelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = swatchHex,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }

              if (!isSystemMediaListenerEnabled && activeSystemMediaInfo?.isExternalApp != true) {
                Surface(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("system_media_listener_permission_banner"),
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                  border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                  ),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "Grant Notification Access so Toolbox can read artwork & track colors from external media apps.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    )
                    OutlinedButton(
                      onClick = {
                        MusicPlayerEngine.openSystemMediaListenerSettings(localContext)
                      },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                      modifier = Modifier.testTag("grant_system_media_access_button"),
                    ) {
                      Text(
                        text = "Grant Access",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }
                }
              }
            }

            // Color Swatches
            Text(
              text = "Preset Colors",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PRESET_COLORS.forEach { preset ->
                val isSelected = themeColor.equals(preset.hex, ignoreCase = true)
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      preferencesRepository.setThemeColor(preset.hex)
                      customHexInput = preset.hex
                    }
                    .padding(4.dp)
                    .testTag("color_swatch_${preset.hex}"),
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(preset.color)
                      .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected ${preset.name}",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  Text(
                    text = if (preset.isFallbackDefault) "#8E66A6" else preset.name.split(" ").first(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  )
                }
              }
            }

            // Custom Hex Color Input
            Text(
              text = "Custom Color",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )

            val parsedCustomColor = remember(customHexInput) { parseHexColor(customHexInput) }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = customHexInput,
                onValueChange = { input ->
                  val sanitized = sanitizeCustomHexFieldInput(input)
                  customHexInput = sanitized
                  val parsed = parseHexColor(sanitized)
                  if (parsed != null) {
                    preferencesRepository.setThemeColor(sanitized.uppercase())
                  }
                },
                label = { Text("Hex Color (e.g. #8E66A6)") },
                placeholder = { Text("#8E66A6") },
                singleLine = true,
                leadingIcon = {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(parsedCustomColor ?: Color.Gray)
                      .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                  )
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("custom_color_input"),
                colors = OutlinedTextFieldDefaults.colors(),
              )

              if (parsedCustomColor != null) {
                Button(
                  onClick = {
                    preferencesRepository.setThemeColor(customHexInput.uppercase())
                  },
                  modifier = Modifier.testTag("apply_custom_color_button"),
                ) {
                  Text("Apply")
                }
              }
            }
          }
        }
      }
    }

    // Section 4: Accent Color (Collapsible)
    val currentPrimary = MaterialTheme.colorScheme.primary
    val themeBackgroundIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isDarkTheme = when (themeMode) {
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
      ThemeMode.SYSTEM -> themeBackgroundIsDark
    }
    val defaultAutoHarmony = remember(isDarkTheme) {
      AccentHarmonyOption.defaultForTheme(isDarkTheme)
    }
    val defaultAutoAccentColor = remember(currentPrimary, defaultAutoHarmony) {
      calculateAccentHarmonyColor(currentPrimary, defaultAutoHarmony)
    }
    val activeAutoHarmony = remember(accentColor, isDarkTheme) {
      AccentHarmonyOption.fromPrefValue(accentColor, darkTheme = isDarkTheme)
    }
    var selectedHarmonyMode by rememberSaveable {
      mutableStateOf(activeAutoHarmony?.harmonyMode ?: HarmonyMode.ANALOGOUS)
    }
    LaunchedEffect(activeAutoHarmony) {
      if (activeAutoHarmony != null && activeAutoHarmony != AccentHarmonyOption.MONOCHROMATIC) {
        selectedHarmonyMode = activeAutoHarmony.harmonyMode
      }
    }
    val activeAutoHarmonyColor = remember(currentPrimary, activeAutoHarmony, defaultAutoAccentColor) {
      if (activeAutoHarmony != null) {
        calculateAccentHarmonyColor(currentPrimary, activeAutoHarmony)
      } else {
        defaultAutoAccentColor
      }
    }
    val activeMusicAccentOption = remember(accentColor) {
      MusicPlayerColorOption.fromPrefValue(accentColor)
    }
    val activeAccentPreset = ACCENT_PRESET_COLORS.find { it.hex.equals(accentColor, ignoreCase = true) }
    val accentColorSummary = when {
      activeAutoHarmony != null -> activeAutoHarmony.label
      activeMusicAccentOption != null -> activeMusicAccentOption.label
      activeAccentPreset != null -> "${activeAccentPreset.name} (${activeAccentPreset.hex})"
      else -> "Custom ($accentColor)"
    }
    val activeAccentColorBadge = when {
      activeAutoHarmony != null -> activeAutoHarmonyColor
      activeMusicAccentOption != null -> activeMusicAccentOption.resolveColor(currentMusicPalette)
      else -> parseHexColor(accentColor) ?: defaultAutoAccentColor
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("accent_color_card"),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Collapsible Header Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isAccentColorExpanded = !isAccentColorExpanded }
            .testTag("accent_color_toggle"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.Brush,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Accent Color",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = accentColorSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(activeAccentColorBadge)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            )

            val rotationAngle by animateFloatAsState(
              targetValue = if (isAccentColorExpanded) 180f else 0f,
              label = "accent_color_chevron",
            )

            IconButton(
              onClick = { isAccentColorExpanded = !isAccentColorExpanded },
            ) {
              Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = if (isAccentColorExpanded) "Collapse accent color" else "Expand accent color",
                modifier = Modifier.rotate(rotationAngle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        AnimatedVisibility(
          visible = isAccentColorExpanded,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "Accent color used for key tool highlights (action keys, tuning needle, metronome downbeat, calipers). Defaults to Analogous (+30°) of the main theme color.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val isAutoAccentSelected = activeAutoHarmony != null

            // Auto Option Card
            OutlinedCard(
              onClick = {
                selectedHarmonyMode = HarmonyMode.ANALOGOUS
                preferencesRepository.setAccentColor(DEFAULT_ACCENT_COLOR_AUTO)
                customAccentHexInput = ""
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("accent_preset_auto"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(
                  if (isAutoAccentSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (isAutoAccentSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(activeAutoHarmonyColor),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isAutoAccentSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Column {
                    Text(
                      text = (activeAutoHarmony ?: defaultAutoHarmony).label,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = (activeAutoHarmony ?: defaultAutoHarmony).description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                if (isAutoAccentSelected) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ) {
                    Text(
                      text = "Active",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }

            // Color Harmonies (Auto) Section inspired by Colors tool
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("accent_color_harmonies_section"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Color Harmonies (Auto)",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Tap harmony to auto-track theme",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                HarmonyMode.entries.forEach { mode ->
                  val defaultOption = AccentHarmonyOption.defaultForMode(mode, isDarkTheme)
                  val isModeSelected = selectedHarmonyMode == mode && isAutoAccentSelected
                  FilterChip(
                    selected = isModeSelected,
                    onClick = {
                      selectedHarmonyMode = mode
                      preferencesRepository.setAccentColor(defaultOption.prefValue)
                      customAccentHexInput = ""
                    },
                    shape = CircleShape,
                    label = {
                      Text(
                        text = mode.label,
                        fontWeight = if (isModeSelected) FontWeight.Bold else FontWeight.Medium,
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("accent_harmony_mode_${mode.name.lowercase()}"),
                  )
                }
              }

              val harmonySwatches = remember(selectedHarmonyMode) {
                AccentHarmonyOption.swatchesForMode(selectedHarmonyMode)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                harmonySwatches.forEach { swatchOption ->
                  val swatchColor = remember(currentPrimary, swatchOption) {
                    calculateAccentHarmonyColor(currentPrimary, swatchOption)
                  }
                  val swatchHex = remember(swatchColor) {
                    colorToHexString(swatchColor)
                  }
                  val isSwatchSelected = activeAutoHarmony == swatchOption

                  Surface(
                    onClick = {
                      preferencesRepository.setAccentColor(swatchOption.prefValue)
                      customAccentHexInput = ""
                    },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("accent_harmony_swatch_${swatchOption.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSwatchSelected) {
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                      MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                      width = if (isSwatchSelected) 2.dp else 1.dp,
                      color = if (isSwatchSelected) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                      },
                    ),
                  ) {
                    Column(
                      modifier = Modifier.padding(8.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(40.dp)
                          .background(swatchColor, RoundedCornerShape(10.dp))
                          .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                          ),
                        contentAlignment = Alignment.Center,
                      ) {
                        if (isSwatchSelected) {
                          Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected ${swatchOption.label}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                      }
                      Text(
                        text = swatchOption.swatchLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSwatchSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSwatchSelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = swatchHex,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }

            // Preset Accent Swatches
            Text(
              text = "Preset Accent Colors",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ACCENT_PRESET_COLORS.forEach { preset ->
                val isSelected = accentColor.equals(preset.hex, ignoreCase = true)
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      preferencesRepository.setAccentColor(preset.hex)
                      customAccentHexInput = preset.hex
                    }
                    .padding(4.dp)
                    .testTag("accent_preset_${preset.hex.removePrefix("#").lowercase()}"),
                ) {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(preset.color)
                      .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                      )
                      .testTag("accent_swatch_${preset.hex}"),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected ${preset.name}",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  Text(
                    text = preset.name.split(" ").first(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                  )
                }
              }
            }

            // Custom Hex Accent Input
            Text(
              text = "Custom Accent Color",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )

            val parsedCustomAccent = remember(customAccentHexInput) { parseHexColor(customAccentHexInput) }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = customAccentHexInput,
                onValueChange = { input ->
                  val sanitized = sanitizeCustomHexFieldInput(input)
                  customAccentHexInput = sanitized
                  val parsed = parseHexColor(sanitized)
                  if (parsed != null) {
                    preferencesRepository.setAccentColor(sanitized.uppercase())
                  }
                },
                label = { Text("Accent Hex (e.g. #E65100)") },
                placeholder = { Text("#E65100") },
                singleLine = true,
                leadingIcon = {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(parsedCustomAccent ?: Color.Gray)
                      .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                  )
                },
                modifier = Modifier
                  .weight(1f)
                  .testTag("custom_accent_color_input"),
                colors = OutlinedTextFieldDefaults.colors(),
              )

              if (parsedCustomAccent != null) {
                Button(
                  onClick = {
                    preferencesRepository.setAccentColor(customAccentHexInput.uppercase())
                  },
                  modifier = Modifier.testTag("apply_custom_accent_color_button"),
                ) {
                  Text("Apply")
                }
              }
            }
          }
        }
      }
    }

    // Section 5: Style (Collapsible)
    val backgroundTextureSummary = remember(backgroundTexture, hexagonIconButtons) {
      val base = if (backgroundTexture == BackgroundTexture.NONE) {
        "None (Default)"
      } else {
        "${backgroundTexture.displayName} • ${backgroundTexture.subtitle}"
      }
      if (hexagonIconButtons) {
        "$base • Hexagonify"
      } else {
        base
      }
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("background_texture_card"),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Collapsible Header Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isBackgroundTextureExpanded = !isBackgroundTextureExpanded }
            .testTag("background_texture_toggle"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.Texture,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Style",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = backgroundTextureSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("background_texture_summary"),
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            BackgroundTexturePreviewBox(
              texture = backgroundTexture,
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .testTag("background_texture_badge"),
            )

            val textureRotationAngle by animateFloatAsState(
              targetValue = if (isBackgroundTextureExpanded) 180f else 0f,
              label = "background_texture_chevron",
            )

            IconButton(
              onClick = { isBackgroundTextureExpanded = !isBackgroundTextureExpanded },
            ) {
              Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = if (isBackgroundTextureExpanded) {
                  "Collapse background texture"
                } else {
                  "Expand background texture"
                },
                modifier = Modifier.rotate(textureRotationAngle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        AnimatedVisibility(
          visible = isBackgroundTextureExpanded,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Apply a procedural background texture across all tool screens. Uses your active theme and accent colors.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Default "None" Option Card
            val isNoneTextureSelected = backgroundTexture == BackgroundTexture.NONE
            OutlinedCard(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                preferencesRepository.setBackgroundTexture(BackgroundTexture.NONE)
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("background_texture_option_none"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = SolidColor(
                  if (isNoneTextureSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (isNoneTextureSelected) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(28.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.background)
                      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isNoneTextureSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                  Column {
                    Text(
                      text = "None (Default)",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = BackgroundTexture.NONE.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                if (isNoneTextureSelected) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ) {
                    Text(
                      text = "Active",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }

            // Hexagonify Toggle Card (Vertical left and right sides)
            OutlinedCard(
              modifier = Modifier
                .fillMaxWidth()
                .clip(resolveCardShape(RoundedCornerShape(12.dp)))
                .toggleable(
                  value = hexagonIconButtons,
                  role = Role.Checkbox,
                  onValueChange = { checked ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    preferencesRepository.setHexagonIconButtons(checked)
                  },
                )
                .testTag("hexagon_icon_buttons_toggle"),
              shape = RoundedCornerShape(12.dp),
              border = CardDefaults.outlinedCardBorder().copy(
                brush = SolidColor(
                  if (hexagonIconButtons) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant
                ),
              ),
              colors = CardDefaults.outlinedCardColors(
                containerColor = if (hexagonIconButtons) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                  Color.Transparent
                },
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Checkbox(
                    checked = hexagonIconButtons,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                      checkedColor = MaterialTheme.colorScheme.primary,
                      uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  )
                  Box(
                    modifier = Modifier
                      .size(28.dp)
                      .clip(HexagonShape)
                      .background(MaterialTheme.colorScheme.primaryContainer)
                      .border(1.dp, MaterialTheme.colorScheme.primary, HexagonShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = if (hexagonIconButtons) Icons.Default.Check else Icons.Default.Texture,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  Column {
                    Text(
                      text = "Hexagonify",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "Hexagons are the bestagons",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                if (hexagonIconButtons) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ) {
                    Text(
                      text = "Active",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
            }

            // Fun Presets Header
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Texture Presets",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${BackgroundTexture.presets.size} presets",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            // 2-column grid of live texture preset cards
            val presetRows = remember { BackgroundTexture.presets.chunked(2) }
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              presetRows.forEach { rowPresets ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  rowPresets.forEach { preset ->
                    val isPresetSelected = backgroundTexture == preset
                    Surface(
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        preferencesRepository.setBackgroundTexture(preset)
                      },
                      modifier = Modifier
                        .weight(1f)
                        .testTag("background_texture_option_${preset.name.lowercase()}"),
                      shape = RoundedCornerShape(14.dp),
                      color = if (isPresetSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                      } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                      },
                      border = BorderStroke(
                        width = if (isPresetSelected) 2.dp else 1.dp,
                        color = if (isPresetSelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        },
                      ),
                    ) {
                      Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Box(
                          modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                              width = 1.dp,
                              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                              shape = RoundedCornerShape(10.dp),
                            ),
                        ) {
                          BackgroundTexturePreviewBox(
                            texture = preset,
                            modifier = Modifier.fillMaxSize(),
                          )

                          if (isPresetSelected) {
                            Box(
                              modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                              contentAlignment = Alignment.Center,
                            ) {
                              Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected ${preset.displayName}",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                              )
                            }
                          }
                        }

                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isPresetSelected) {
                              MaterialTheme.colorScheme.primary
                            } else {
                              MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          if (isPresetSelected) {
                            Surface(
                              shape = CircleShape,
                              color = MaterialTheme.colorScheme.primary,
                              contentColor = MaterialTheme.colorScheme.onPrimary,
                            ) {
                              Text(
                                text = "Active",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                              )
                            }
                          }
                        }

                        Text(
                          text = preset.subtitle,
                          style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 2,
                          minLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                  if (rowPresets.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }
    }

    // Section 6: Tool Settings (Collapsible Panel with Collapsible Categories)
    var isToolSettingsExpanded by rememberSaveable { mutableStateOf(initialVisibilityExpanded) }
    val configurableTools = remember { Tool.entries.filter { it != Tool.SETTINGS } }
    val hiddenCount = configurableTools.count { it in hiddenTools }
    val visibleCount = configurableTools.size - hiddenCount
    val totalToolUses = toolUsageCounts.values.sum()
    val sortedCategories = remember { ToolCategory.entries.sortedBy { it.title } }
    var collapsedCategories by rememberSaveable { mutableStateOf(initialCollapsedCategories) }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("tool_settings_card")
        .testTag("tool_visibility_card"),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Collapsible Header Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isToolSettingsExpanded = !isToolSettingsExpanded }
            .testTag("tool_settings_toggle")
            .testTag("tool_visibility_toggle"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Tool Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (hiddenCount == 0) "All tools visible • Add to Home screen" else "$hiddenCount hidden • $visibleCount visible • Add to Home screen",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          val rotationAngle by animateFloatAsState(
            targetValue = if (isToolSettingsExpanded) 180f else 0f,
            label = "tool_settings_chevron",
          )

          IconButton(
            onClick = { isToolSettingsExpanded = !isToolSettingsExpanded },
          ) {
            Icon(
              imageVector = Icons.Default.ExpandMore,
              contentDescription = if (isToolSettingsExpanded) "Collapse tool settings" else "Expand tool settings",
              modifier = Modifier.rotate(rotationAngle),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        AnimatedVisibility(
          visible = isToolSettingsExpanded,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Manage tool visibility in navigation and add standalone shortcuts to your Home screen. Settings is always visible in navigation.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Tool List grouped by category (alphabetical) with collapsible categories
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              sortedCategories.forEach { category ->
                val categoryTools = remember(category) {
                  Tool.entries.filter { it.category == category }.sortedBy { it.title }
                }
                val categoryHiddenCount = categoryTools.count { it != Tool.SETTINGS && it in hiddenTools }
                val isCatCollapsed = category in collapsedCategories
                val catRotationAngle by animateFloatAsState(
                  targetValue = if (isCatCollapsed) 0f else 180f,
                  label = "category_${category.name}_chevron",
                )

                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  // Collapsible Category Header
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                      .clickable {
                        collapsedCategories = if (isCatCollapsed) {
                          collapsedCategories - category
                        } else {
                          collapsedCategories + category
                        }
                      }
                      .padding(horizontal = 12.dp, vertical = 8.dp)
                      .testTag("category_header_${category.name.lowercase()}")
                      .testTag("tool_settings_category_${category.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                      )
                      Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.testTag("category_tool_count_${category.name.lowercase()}"),
                      ) {
                        Text(
                          text = "${categoryTools.size}",
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                      Surface(
                        shape = CircleShape,
                        color = if (categoryHiddenCount > 0) {
                          MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                          MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (categoryHiddenCount > 0) {
                          MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                          MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("category_hidden_count_${category.name.lowercase()}"),
                      ) {
                        Text(
                          text = "$categoryHiddenCount hidden",
                          style = MaterialTheme.typography.labelSmall,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }

                    Icon(
                      imageVector = Icons.Default.ExpandMore,
                      contentDescription = if (isCatCollapsed) "Expand ${category.title}" else "Collapse ${category.title}",
                      modifier = Modifier
                        .size(20.dp)
                        .rotate(catRotationAngle),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }

                  // Tools in Category
                  AnimatedVisibility(
                    visible = !isCatCollapsed,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 2.dp, bottom = 6.dp),
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      categoryTools.forEach { tool ->
                        val isSettings = tool == Tool.SETTINGS
                        val isVisible = tool !in hiddenTools || isSettings

                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("tool_visibility_row_${tool.name}")
                            .testTag("tool_settings_row_${tool.name}"),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          if (isSettings) {
                            Spacer(modifier = Modifier.size(48.dp))
                          } else {
                            val eyeColor by animateColorAsState(
                              targetValue = if (isVisible) {
                                MaterialTheme.colorScheme.primary
                              } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                              },
                              animationSpec = tween(200),
                              label = "eye_color_${tool.name}",
                            )

                            IconButton(
                              onClick = {
                                val updated = if (isVisible) {
                                  hiddenTools + tool
                                } else {
                                  hiddenTools - tool
                                }
                                preferencesRepository.setHiddenTools(updated)
                              },
                              modifier = Modifier
                                .testTag("tool_visibility_checkbox_${tool.name}")
                                .testTag("tool_settings_checkbox_${tool.name}")
                                .testTag("tool_visibility_eye_${tool.name}"),
                            ) {
                              AnimatedContent(
                                targetState = isVisible,
                                transitionSpec = {
                                  (expandVertically(
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    expandFrom = Alignment.CenterVertically,
                                  ) + fadeIn(animationSpec = tween(220)) + scaleIn(
                                    initialScale = 0.8f,
                                    animationSpec = tween(220),
                                  )).togetherWith(
                                    shrinkVertically(
                                      animationSpec = tween(180, easing = FastOutSlowInEasing),
                                      shrinkTowards = Alignment.CenterVertically,
                                    ) + fadeOut(animationSpec = tween(180)) + scaleOut(
                                      targetScale = 0.8f,
                                      animationSpec = tween(180),
                                    )
                                  )
                                },
                                label = "eye_toggle_${tool.name}",
                              ) { visible ->
                                Icon(
                                  imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                  contentDescription = if (visible) {
                                    "Hide ${tool.title} from navigation"
                                  } else {
                                    "Show ${tool.title} in navigation"
                                  },
                                  tint = eyeColor,
                                  modifier = Modifier.size(24.dp),
                                )
                              }
                            }
                          }

                          Surface(
                            modifier = Modifier
                              .size(32.dp)
                              .clip(CircleShape)
                              .clickable { onSelectTool?.invoke(tool) }
                              .testTag("tool_settings_icon_${tool.name}"),
                            shape = CircleShape,
                            color = if (isVisible) {
                              MaterialTheme.colorScheme.primaryContainer
                            } else {
                              MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (isVisible) {
                              MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                              MaterialTheme.colorScheme.onSurfaceVariant
                            },
                          ) {
                            Box(contentAlignment = Alignment.Center) {
                              Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                              )
                            }
                          }

                          Column(
                            modifier = Modifier
                              .weight(1f)
                              .clip(RoundedCornerShape(8.dp))
                              .clickable { onSelectTool?.invoke(tool) }
                              .padding(vertical = 6.dp, horizontal = 4.dp)
                              .testTag("tool_settings_text_${tool.name}"),
                          ) {
                            Text(
                              text = tool.title,
                              style = MaterialTheme.typography.bodyMedium,
                              fontWeight = if (isVisible) FontWeight.Medium else FontWeight.Normal,
                              color = if (isVisible) {
                                MaterialTheme.colorScheme.onSurface
                              } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                              },
                            )
                          }

                          val usage = toolUsageCounts[tool] ?: 0
                          if (usage > 0) {
                            Surface(
                              shape = CircleShape,
                              color = MaterialTheme.colorScheme.secondaryContainer,
                              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ) {
                              Text(
                                text = "$usage ${if (usage == 1) "use" else "uses"}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                              )
                            }
                          }

                          IconButton(
                            onClick = {
                              addToolToHomeScreen(context, tool)
                            },
                            modifier = Modifier.testTag("add_to_home_${tool.name}"),
                          ) {
                            Icon(
                              imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                              contentDescription = "Add ${tool.title} to Home screen",
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(20.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Total tool uses: $totalToolUses",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("tool_settings_total_uses_text"),
              )

              OutlinedButton(
                onClick = { preferencesRepository.resetToolUsage() },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                  .testTag("tool_settings_reset_stats_button")
                  .testTag("reset_tool_usage_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.RestartAlt,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "Reset Stats",
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }
        }
      }
    }

    // Section 6: App Permissions & Tool Usage Statistics
    val totalPermissionsCount = AppPermission.entries.size
    val grantedPermissionsCount = AppPermission.entries.count { perm ->
      permissionGrantStates[perm] != false
    }
    val totalPermissionUseEvents = AppPermission.entries.sumOf { perm ->
      permissionUsageStats[perm]?.values?.sumOf { it.useCount } ?: 0
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("permissions_card")
        .testTag("settings_permissions_card"),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Collapsible Header Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isPermissionsExpanded = !isPermissionsExpanded }
            .testTag("permissions_toggle")
            .testTag("settings_permissions_toggle"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Permissions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "$grantedPermissionsCount of $totalPermissionsCount granted • $totalPermissionUseEvents total uses",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("permissions_header_summary"),
              )
            }
          }

          val permissionsChevronAngle by animateFloatAsState(
            targetValue = if (isPermissionsExpanded) 180f else 0f,
            label = "permissions_chevron",
          )

          IconButton(
            onClick = { isPermissionsExpanded = !isPermissionsExpanded },
          ) {
            Icon(
              imageVector = Icons.Default.ExpandMore,
              contentDescription = if (isPermissionsExpanded) "Collapse permissions" else "Expand permissions",
              modifier = Modifier.rotate(permissionsChevronAngle),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        AnimatedVisibility(
          visible = isPermissionsExpanded,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "All permissions used by Toolbox, with per-tool usage counts, last used timestamps, and controls to grant or revoke each permission.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { preferencesRepository.grantAllPermissions() },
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
                onClick = { preferencesRepository.revokeAllPermissions() },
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
              AppPermission.entries.forEach { permission ->
                val isGranted = permissionGrantStates[permission] != false
                val permToolStatsMap = permissionUsageStats[permission].orEmpty()
                val totalPermUses = permToolStatsMap.values.sumOf { it.useCount }
                val lastPermTimestampMs = permToolStatsMap.values.maxOfOrNull { it.lastUsedTimestampMs } ?: 0L
                val lastPermFormatted = formatPermissionUsageTimestamp(lastPermTimestampMs)
                val permKey = permission.name.lowercase()

                OutlinedCard(
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("permission_card_$permKey"),
                  shape = RoundedCornerShape(12.dp),
                  border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(
                      if (isGranted) {
                        MaterialTheme.colorScheme.outlineVariant
                      } else {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                      }
                    ),
                  ),
                  colors = CardDefaults.outlinedCardColors(
                    containerColor = if (isGranted) {
                      MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                      MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.14f)
                    },
                  ),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(12.dp),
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
                              openAppPermissionSystemSettings(context, permission)
                            }
                          },
                          modifier = Modifier
                            .size(32.dp)
                            .testTag("permission_system_settings_$permKey"),
                        ) {
                          Icon(
                            imageVector = Icons.Default.OpenInNew,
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
                            onClick = {
                              preferencesRepository.grantPermission(permission)
                            },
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(
                      modifier = Modifier.fillMaxWidth(),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      permission.toolsUsingPermission.forEach { tool ->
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
        }
      }
    }

    // Section 7: Backup & Restore Settings and Data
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
            val restoredThemeColor = preferencesRepository.getThemeColor()
            val restoredAccentColor = preferencesRepository.getAccentColor()
            customHexInput = resolveInitialCustomHexInput(restoredThemeColor)
            customAccentHexInput = resolveInitialCustomHexInput(restoredAccentColor)
            AccentHarmonyOption.fromPrefValue(restoredAccentColor, darkTheme = isDarkTheme)?.let { restoredHarmony ->
              selectedHarmonyMode = restoredHarmony.harmonyMode
            }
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
      if (uri != null) {
        try {
          val jsonContent = exportDataToJson(context)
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
      if (uri != null) {
        try {
          val jsonContent = context.contentResolver.openInputStream(uri)?.use { inputStream ->
            inputStream.bufferedReader(Charsets.UTF_8).readText()
          } ?: ""
          val imported = importDataFromJson(jsonContent, context)
          if (imported) {
            dataBackupRestoreStatus = "Data restored successfully."
            Toast.makeText(context, "Data restored from file", Toast.LENGTH_SHORT).show()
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

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("settings_backup_restore_card")
        .testTag("backup_restore_card"),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Collapsible Header Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isBackupRestoreExpanded = !isBackupRestoreExpanded }
            .testTag("settings_backup_restore_toggle")
            .testTag("backup_restore_toggle"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.SaveAlt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Column {
              Text(
                text = "Backup & Restore",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Export or import settings and tool data as JSON",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("backup_restore_summary"),
              )
            }
          }

          val backupRestoreRotationAngle by animateFloatAsState(
            targetValue = if (isBackupRestoreExpanded) 180f else 0f,
            label = "backup_restore_chevron",
          )

          IconButton(
            onClick = { isBackupRestoreExpanded = !isBackupRestoreExpanded },
          ) {
            Icon(
              imageVector = Icons.Default.ExpandMore,
              contentDescription = if (isBackupRestoreExpanded) "Collapse backup and restore" else "Expand backup and restore",
              modifier = Modifier.rotate(backupRestoreRotationAngle),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        AnimatedVisibility(
          visible = isBackupRestoreExpanded,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Settings Backup & Restore
            Text(
              text = "Settings",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
              text = "Save your current settings to a JSON file or restore settings from a previous backup.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = {
                  backupDocumentLauncher.launch(DEFAULT_SETTINGS_BACKUP_FILENAME)
                },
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
                onClick = {
                  restoreDocumentLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                },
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Data Backup & Restore
            Text(
              text = "Data",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
              text = "Save your tool data (notes, tasks, custom recipes, plant schedule, saved dice rolls, custom tunings, progressions, and music playlists/favorites/stats) to a JSON file or restore data from a previous backup.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = {
                  backupDataDocumentLauncher.launch(DEFAULT_DATA_BACKUP_FILENAME)
                },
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
                onClick = {
                  restoreDataDocumentLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                },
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
    }

    // Reset to defaults
    OutlinedButton(
      onClick = {
        showResetConfirmDialog = true
      },
      shape = CircleShape,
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

    // Report a Bug & Request a Feature (side-by-side rounded buttons, 15% chance for devil & angel icons with 3-hour cooldown)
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
      OutlinedButton(
        onClick = {
          onOpenUrl?.invoke(GITHUB_REPORT_BUG_URL) ?: openExternalUrl(context, GITHUB_REPORT_BUG_URL)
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

      OutlinedButton(
        onClick = {
          onOpenUrl?.invoke(GITHUB_REQUEST_FEATURE_URL) ?: openExternalUrl(context, GITHUB_REQUEST_FEATURE_URL)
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

    // Error Logs & License (side-by-side rounded buttons)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("error_logs_license_buttons_row"),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = {
          showErrorLogsDialog = true
        },
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("error_logs_button"),
      ) {
        Icon(
          imageVector = Icons.Default.BugReport,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Error Logs",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      OutlinedButton(
        onClick = {
          showLicenseDialog = true
        },
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("license_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Gavel,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "License",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    // Donate button at the very bottom of Settings (unless the 5% top-position easter egg moved it to the top)
    if (!moveDonateButtonToTop) {
      SettingsDonateButton(
        preferencesRepository = preferencesRepository,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onOpenUrl?.invoke(DONATE_URL) ?: openExternalUrl(context, DONATE_URL)
        },
        donateEasterEggRandom = donateEasterEggRandom,
        nowTimestampProvider = nowTimestampProvider,
        modifier = Modifier.testTag("donate_button_bottom"),
      )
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
                text = "Restore defaults across all tools",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        text = {
          Text(
            text = "Are you sure you want to reset all settings (theme, colors, tool order, visibility, and usage stats) back to their defaults?",
          )
        },
        confirmButton = {
          Button(
            onClick = {
              resetAllSettingsToDefaults(preferencesRepository)
              customHexInput = ""
              customAccentHexInput = ""
              selectedHarmonyMode = HarmonyMode.ANALOGOUS
              collapsedCategories = ToolCategory.entries.toSet()
              isSortingExpanded = false
              isToolSettingsExpanded = false
              isPermissionsExpanded = false
              isThemeColorExpanded = false
              isAccentColorExpanded = false
              isBackgroundTextureExpanded = false
              isBackupRestoreExpanded = false
              backupRestoreStatus = null
              dataBackupRestoreStatus = null
              showResetConfirmDialog = false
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

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}
