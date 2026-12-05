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
import androidx.compose.material3.Card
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
import androidx.compose.material3.OutlinedCard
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


fun filterErrorLogs(
  logs: List<ErrorLogEntry>,
  query: String,
): List<ErrorLogEntry> {
  val trimmed = query.trim()
  if (trimmed.isEmpty()) return logs
  return logs.filter { entry ->
    entry.message.contains(trimmed, ignoreCase = true) ||
      entry.source.contains(trimmed, ignoreCase = true) ||
      entry.details.contains(trimmed, ignoreCase = true) ||
      entry.formattedTimestamp.contains(trimmed, ignoreCase = true)
  }
}

fun highlightErrorLogText(
  text: String,
  query: String,
  highlightBackground: Color,
  highlightContent: Color,
): AnnotatedString {
  val trimmed = query.trim()
  if (trimmed.isEmpty() || text.isEmpty()) {
    return AnnotatedString(text)
  }
  return buildAnnotatedString {
    append(text)
    var searchStart = 0
    while (searchStart < text.length) {
      val matchIndex = text.indexOf(trimmed, startIndex = searchStart, ignoreCase = true)
      if (matchIndex < 0) break
      val matchEnd = (matchIndex + trimmed.length).coerceAtMost(text.length)
      addStyle(
        style = SpanStyle(
          background = highlightBackground,
          color = highlightContent,
          fontWeight = FontWeight.Bold,
        ),
        start = matchIndex,
        end = matchEnd,
      )
      searchStart = matchEnd
    }
  }
}

fun copyErrorLogEntryToClipboard(context: Context, entry: ErrorLogEntry): String {
  val formatted = entry.toFormattedText()
  try {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Toolbox Error Log", formatted))
    Toast.makeText(context, "Error copied to clipboard", Toast.LENGTH_SHORT).show()
  } catch (_: Exception) {}
  return formatted
}

@Composable
fun ErrorLogsFullScreenView(
  errorLogs: List<ErrorLogEntry>,
  onNavigateBack: () -> Unit,
  onClearErrorLogs: () -> Unit,
  modifier: Modifier = Modifier,
  onCopyEntry: ((ErrorLogEntry, String) -> Unit)? = null,
) {
  val context = LocalContext.current
  var isSearchActive by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }

  val recentErrorLogs = remember(errorLogs) {
    errorLogs.takeLast(MAX_ERROR_LOG_ENTRIES).asReversed()
  }
  val filteredErrorLogs = remember(recentErrorLogs, searchQuery) {
    filterErrorLogs(recentErrorLogs, searchQuery)
  }

  BackHandler {
    if (isSearchActive) {
      isSearchActive = false
      searchQuery = ""
    } else {
      onNavigateBack()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("error_logs_screen"),
  ) {
    ToolboxTopBar(
      title = "Error Logs",
      subtext = if (searchQuery.isNotBlank()) {
        "${filteredErrorLogs.size} of ${recentErrorLogs.size} errors matching"
      } else {
        "${recentErrorLogs.size} of $MAX_ERROR_LOG_ENTRIES errors recorded"
      },
      icon = Icons.Default.BugReport,
      onNavigateBack = {
        isSearchActive = false
        searchQuery = ""
        onNavigateBack()
      },
      backContentDescription = "Back",
      backButtonTestTag = "action_navigate_back",
      additionalBackButtonTestTag = "error_logs_back_button",
      titleTestTag = "error_logs_title",
      subtextTestTag = "error_logs_count_text",
      searchState = ToolboxTopBarSearchState(
        isActive = isSearchActive,
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onOpenSearch = { isSearchActive = true },
        onCloseSearch = {
          isSearchActive = false
          searchQuery = ""
        },
        onClearQuery = { searchQuery = "" },
        placeholder = "Search error logs...",
      ),
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .testTag("error_logs_list"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (filteredErrorLogs.isEmpty()) {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("error_logs_empty_state"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = if (recentErrorLogs.isEmpty()) "No errors logged" else "No matching errors",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (recentErrorLogs.isEmpty()) {
                "Up to the last $MAX_ERROR_LOG_ENTRIES errors encountered in Toolbox will appear here."
              } else {
                "No error logs match \"${searchQuery.trim()}\"."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        val highlightBackground = MaterialTheme.colorScheme.primaryContainer
        val highlightContent = MaterialTheme.colorScheme.onPrimaryContainer

        filteredErrorLogs.forEachIndexed { index, entry ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("error_log_card_$index"),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = BorderStroke(
              1.dp,
              MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .testTag("error_log_entry_$index"),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                ) {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                  ) {
                    Text(
                      text = entry.source,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                  Text(
                    text = entry.formattedTimestamp,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                OutlinedButton(
                  onClick = {
                    val copiedText = copyErrorLogEntryToClipboard(context, entry)
                    onCopyEntry?.invoke(entry, copiedText)
                  },
                  shape = CircleShape,
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  modifier = Modifier
                    .height(30.dp)
                    .testTag("copy_error_log_button_$index"),
                ) {
                  Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy error",
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Copy",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }

              SelectionContainer(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("error_log_selectable_text_$index"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = highlightErrorLogText(
                      text = entry.message,
                      query = searchQuery,
                      highlightBackground = highlightBackground,
                      highlightContent = highlightContent,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("error_log_message_$index"),
                  )
                  if (entry.details.isNotBlank()) {
                    Text(
                      text = highlightErrorLogText(
                        text = entry.details,
                        query = searchQuery,
                        highlightBackground = highlightBackground,
                        highlightContent = highlightContent,
                      ),
                      style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                      fontFamily = FontFamily.Monospace,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.testTag("error_log_details_$index"),
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (recentErrorLogs.isNotEmpty()) {
        OutlinedButton(
          onClick = onClearErrorLogs,
          shape = CircleShape,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("clear_error_logs_button"),
        ) {
          Icon(
            imageVector = Icons.Default.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Clear Error Logs")
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}


