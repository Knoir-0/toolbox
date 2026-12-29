package dev.knoir.toolbox.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.main.ErrorLogEntry
import dev.knoir.toolbox.ui.main.MAX_ERROR_LOG_ENTRIES
import dev.knoir.toolbox.ui.theme.Card
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.currentBackgroundTexture
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground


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

fun copyErrorLogEntryToClipboard(
  context: Context,
  entry: ErrorLogEntry,
  appName: String = "Toolbox",
): String {
  val formatted = entry.toFormattedText()
  try {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("$appName Error Log", formatted))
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
  appName: String = "Toolbox",
  onCopyEntry: ((ErrorLogEntry, String) -> Unit)? = null,
) {
  val context = LocalContext.current
  val backgroundTexture = currentBackgroundTexture()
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
      .toolboxScreenBackground(MaterialTheme.colorScheme.background, texture = backgroundTexture)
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
                "Up to the last $MAX_ERROR_LOG_ENTRIES errors encountered in $appName will appear here."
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
                    val copiedText = copyErrorLogEntryToClipboard(context, entry, appName = appName)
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


