package dev.knoir.toolbox.ui.tools

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.FilledIconButton
import dev.knoir.toolbox.ui.theme.OutlinedButton
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen Text Editor tool matching the Image/Video/Audio Editor pattern:
 * - Standalone mode opens with [OpenFileInitialView] ("tap to open file")
 * - Cross-tool mode opens directly into the provided [initialFile]
 * - Supports Undo/Redo history, Find & Replace with live match highlighting,
 *   read-only safety for >2 MB files, discard confirmation, and auto-back on save.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorScreen(
  modifier: Modifier = Modifier,
  initialFile: File? = null,
  initialDirectory: File? = null,
  onNavigateBack: (() -> Unit)? = null,
  onSaved: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()

  var activeFile by remember(initialFile?.absolutePath) { mutableStateOf(initialFile) }
  var pickedContentUri by remember(initialFile?.absolutePath) { mutableStateOf<Uri?>(null) }
  var isLoadingFile by remember { mutableStateOf(false) }

  val isTruncatedPreview = remember(activeFile?.absolutePath) {
    activeFile?.let { FileManagerEngine.isTextFileTruncated(it) } ?: false
  }
  val loadedInitialText = remember(activeFile?.absolutePath) {
    activeFile?.let { FileManagerEngine.readTextContent(it) ?: "" } ?: ""
  }

  var textFieldValue by remember(activeFile?.absolutePath) {
    mutableStateOf(TextFieldValue(text = loadedInitialText, selection = TextRange(0)))
  }
  var originalContent by remember(activeFile?.absolutePath) {
    mutableStateOf(loadedInitialText)
  }

  val history = remember(activeFile?.absolutePath) { TextEditorHistory() }
  var historyVersion by remember(activeFile?.absolutePath) { mutableIntStateOf(0) }
  var lastUndoPushMs by remember(activeFile?.absolutePath) { mutableLongStateOf(0L) }

  var isSaving by remember(activeFile?.absolutePath) { mutableStateOf(false) }
  var showDiscardConfirmDialog by remember(activeFile?.absolutePath) { mutableStateOf(false) }

  // Find & Replace state
  var showFindReplace by remember(activeFile?.absolutePath) { mutableStateOf(false) }
  var findQuery by remember(activeFile?.absolutePath) { mutableStateOf("") }
  var replaceQuery by remember(activeFile?.absolutePath) { mutableStateOf("") }
  var matchCase by remember(activeFile?.absolutePath) { mutableStateOf(false) }
  var activeMatchIndex by remember(activeFile?.absolutePath) { mutableIntStateOf(-1) }
  val findFocusRequester = remember { FocusRequester() }

  val textContent = textFieldValue.text
  val hasChanges = activeFile != null && !isTruncatedPreview && textContent != originalContent
  val canUndo = remember(historyVersion) { history.canUndo }
  val canRedo = remember(historyVersion) { history.canRedo }

  val matches = remember(showFindReplace, textContent, findQuery, matchCase) {
    if (showFindReplace && findQuery.isNotEmpty()) {
      TextEditorEngine.findMatches(text = textContent, query = findQuery, matchCase = matchCase)
    } else {
      emptyList()
    }
  }

  // Keep activeMatchIndex valid whenever matches change
  LaunchedEffect(matches) {
    activeMatchIndex = when {
      matches.isEmpty() -> -1
      activeMatchIndex in matches.indices -> activeMatchIndex
      else -> TextEditorEngine.nearestMatchIndexAtOrAfter(matches, textFieldValue.selection.start)
    }
  }

  LaunchedEffect(showFindReplace) {
    if (showFindReplace) {
      try {
        findFocusRequester.requestFocus()
      } catch (_: Throwable) {}
    }
  }

  fun closeActiveFile() {
    activeFile = null
    pickedContentUri = null
    showFindReplace = false
    findQuery = ""
    replaceQuery = ""
    activeMatchIndex = -1
    history.clear()
    historyVersion++
  }

  fun navigateBackAfterSaveOrClose() {
    if (onNavigateBack != null) {
      onNavigateBack()
    } else {
      closeActiveFile()
    }
  }

  fun requestClose() {
    if (hasChanges) {
      showDiscardConfirmDialog = true
    } else {
      navigateBackAfterSaveOrClose()
    }
  }

  fun jumpToMatch(index: Int) {
    val target = matches.getOrNull(index) ?: return
    activeMatchIndex = index
    textFieldValue = textFieldValue.copy(
      selection = TextRange(target.start, target.endExclusive),
    )
  }

  fun pushExplicitUndoSnapshot() {
    history.push(
      TextEditorSnapshot(
        text = textFieldValue.text,
        selectionStart = textFieldValue.selection.start,
        selectionEnd = textFieldValue.selection.end,
      ),
    )
    lastUndoPushMs = 0L
    historyVersion++
  }

  // File picker launcher for standalone mode
  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      coroutineScope.launch {
        isLoadingFile = true
        val resolved = withContext(Dispatchers.IO) {
          val direct = resolveRealFileFromUri(context, uri)
          if (direct != null && direct.exists() && direct.canRead()) {
            direct to null
          } else {
            val copied = copyUriToTempSourceFile(context, uri)
            copied to uri
          }
        }
        isLoadingFile = false
        val (file, contentUri) = resolved
        if (file != null && file.exists()) {
          pickedContentUri = contentUri
          activeFile = file
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
          Toast.makeText(context, "Could not open selected file", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  // Close Find & Replace first on back press, then close/exit editor
  BackHandler(enabled = showFindReplace) {
    showFindReplace = false
  }
  BackHandler(enabled = !showFindReplace && (onNavigateBack != null || activeFile != null)) {
    requestClose()
  }

  val currentFile = activeFile
  if (showDiscardConfirmDialog && currentFile != null) {
    AlertDialog(
      onDismissRequest = { showDiscardConfirmDialog = false },
      shape = RoundedCornerShape(28.dp),
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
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
              imageVector = Icons.Default.Warning,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Discard Unsaved Changes?",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = currentFile.name,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      },
      text = {
        Text("You have uncommitted modifications that will be lost.")
      },
      confirmButton = {
        Button(
          onClick = {
            showDiscardConfirmDialog = false
            navigateBackAfterSaveOrClose()
          },
          shape = CircleShape,
        ) {
          Text("Discard")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showDiscardConfirmDialog = false },
          shape = CircleShape,
        ) {
          Text("Keep Editing")
        }
      },
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .imePadding()
      .testTag(if (currentFile != null) "text_editor_modal" else "text_editor_screen"),
  ) {
    if (currentFile == null) {
      ToolboxTopBar(
        title = Tool.TEXT_EDITOR.title,
        subtext = "Edit text & code files with find & replace",
        icon = Icons.Default.EditNote,
        onNavigateBack = onNavigateBack,
        backButtonTestTag = "action_navigate_back",
      )
      OpenFileInitialView(
        onOpenFile = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          filePickerLauncher.launch(
            arrayOf("text/*", "application/json", "application/xml", "application/javascript", "*/*"),
          )
        },
        openButtonTestTag = "open_text_file_button",
        isLoading = isLoadingFile,
        modifier = Modifier.weight(1f),
      )
    } else {
      val formatBadge = remember(currentFile.name) {
        val (_, ext) = FileManagerEngine.splitFileStemAndExtension(currentFile.name, isDirectory = false)
        ext.removePrefix(".").uppercase(Locale.ROOT).ifEmpty { "TXT" }
      }
      val sizeFormatted = remember(currentFile.absolutePath, textContent, hasChanges) {
        val byteCount = if (currentFile.exists() && !hasChanges) {
          currentFile.length()
        } else {
          textContent.toByteArray(Charsets.UTF_8).size.toLong()
        }
        FileManagerEngine.formatFileSize(byteCount)
      }
      val statusText = when {
        isTruncatedPreview -> "Read-only (>2 MB preview)"
        hasChanges -> "Unsaved changes*"
        else -> "Saved"
      }
      val lines = textContent.lines().size
      val chars = textContent.length
      val lineWord = if (lines == 1) "line" else "lines"
      val charWord = if (chars == 1) "char" else "chars"
      val canSave = !isTruncatedPreview && hasChanges && !isSaving

      ToolboxTopBar(
        title = currentFile.name,
        subtext = "$statusText • $formatBadge • $sizeFormatted • $lines $lineWord • $chars $charWord",
        subtextColor = if (hasChanges) {
          MaterialTheme.colorScheme.primary
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
        icon = if (FileManagerEngine.isCodeFile(currentFile)) Icons.Default.Code else Icons.Default.EditNote,
        onNavigateBack = { requestClose() },
        backButtonTestTag = "action_navigate_back",
        additionalBackButtonTestTag = "text_editor_close_button",
        titleTestTag = "text_editor_modal_title",
        subtextTestTag = "text_editor_modal_subtitle",
        actions = {
          IconButton(
            onClick = {
              val prev = history.undo(
                TextEditorSnapshot(
                  text = textFieldValue.text,
                  selectionStart = textFieldValue.selection.start,
                  selectionEnd = textFieldValue.selection.end,
                ),
              )
              if (prev != null) {
                textFieldValue = TextFieldValue(
                  text = prev.text,
                  selection = TextRange(prev.selectionStart, prev.selectionEnd),
                )
                lastUndoPushMs = 0L
                historyVersion++
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            },
            enabled = canUndo && !isTruncatedPreview,
            modifier = Modifier
              .size(36.dp)
              .testTag("text_editor_undo_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Undo,
              contentDescription = "Undo",
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = {
              val next = history.redo(
                TextEditorSnapshot(
                  text = textFieldValue.text,
                  selectionStart = textFieldValue.selection.start,
                  selectionEnd = textFieldValue.selection.end,
                ),
              )
              if (next != null) {
                textFieldValue = TextFieldValue(
                  text = next.text,
                  selection = TextRange(next.selectionStart, next.selectionEnd),
                )
                lastUndoPushMs = 0L
                historyVersion++
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              }
            },
            enabled = canRedo && !isTruncatedPreview,
            modifier = Modifier
              .size(36.dp)
              .testTag("text_editor_redo_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Redo,
              contentDescription = "Redo",
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = {
              showFindReplace = !showFindReplace
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            modifier = Modifier
              .size(36.dp)
              .testTag("text_editor_find_replace_button"),
          ) {
            Icon(
              imageVector = Icons.Default.FindReplace,
              contentDescription = "Find and replace",
              tint = if (showFindReplace) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(20.dp),
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          FilledIconButton(
            onClick = {
              if (isTruncatedPreview || FileManagerEngine.isTextFileTruncated(currentFile)) return@FilledIconButton
              isSaving = true
              val fileSaved = FileManagerEngine.writeTextContent(currentFile, textContent)
              val uriToWrite = pickedContentUri
              val uriSaved = if (fileSaved && uriToWrite != null) {
                try {
                  context.contentResolver.openOutputStream(uriToWrite, "wt")?.use { out ->
                    out.write(textContent.toByteArray(Charsets.UTF_8))
                    out.flush()
                  }
                  true
                } catch (_: Throwable) {
                  true
                }
              } else {
                fileSaved
              }
              isSaving = false
              if (fileSaved && uriSaved) {
                originalContent = textContent
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSaved?.invoke()
                Toast.makeText(context, "Saved ${currentFile.name}", Toast.LENGTH_SHORT).show()
                navigateBackAfterSaveOrClose()
              } else {
                Toast.makeText(context, "Error saving file", Toast.LENGTH_SHORT).show()
              }
            },
            enabled = canSave,
            shape = CircleShape,
            modifier = Modifier
              .size(36.dp)
              .testTag("text_editor_save_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Save,
              contentDescription = "Save",
              modifier = Modifier.size(18.dp),
            )
          }
        },
      )

      // Expandable Find & Replace Panel
      AnimatedVisibility(
        visible = showFindReplace,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
      ) {
        TextEditorFindReplaceBar(
          findQuery = findQuery,
          replaceQuery = replaceQuery,
          matchCase = matchCase,
          isReadOnly = isTruncatedPreview,
          matchCount = matches.size,
          activeMatchIndex = activeMatchIndex,
          findFocusRequester = findFocusRequester,
          onFindQueryChange = { newQuery ->
            findQuery = newQuery
            if (newQuery.isNotEmpty()) {
              val nextMatches = TextEditorEngine.findMatches(textContent, newQuery, matchCase)
              val idx = TextEditorEngine.nearestMatchIndexAtOrAfter(nextMatches, textFieldValue.selection.start)
              activeMatchIndex = idx
              nextMatches.getOrNull(idx)?.let { m ->
                textFieldValue = textFieldValue.copy(selection = TextRange(m.start, m.endExclusive))
              }
            } else {
              activeMatchIndex = -1
            }
          },
          onReplaceQueryChange = { replaceQuery = it },
          onToggleMatchCase = {
            matchCase = !matchCase
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          },
          onFindPrevious = {
            val prevIdx = TextEditorEngine.previousMatchIndex(matches, activeMatchIndex)
            if (prevIdx >= 0) {
              jumpToMatch(prevIdx)
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
          },
          onFindNext = {
            val nextIdx = TextEditorEngine.nextMatchIndex(matches, activeMatchIndex)
            if (nextIdx >= 0) {
              jumpToMatch(nextIdx)
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
          },
          onReplaceOne = {
            val targetIdx = if (activeMatchIndex in matches.indices) activeMatchIndex else 0
            val match = matches.getOrNull(targetIdx) ?: return@TextEditorFindReplaceBar
            pushExplicitUndoSnapshot()
            val (updatedText, newCursor) = TextEditorEngine.replaceMatch(textContent, match, replaceQuery)
            val updatedMatches = TextEditorEngine.findMatches(updatedText, findQuery, matchCase)
            val nextIdx = TextEditorEngine.nearestMatchIndexAtOrAfter(updatedMatches, newCursor)
            activeMatchIndex = nextIdx
            val nextSelection = updatedMatches.getOrNull(nextIdx)
              ?.let { TextRange(it.start, it.endExclusive) }
              ?: TextRange(newCursor)
            textFieldValue = TextFieldValue(text = updatedText, selection = nextSelection)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          },
          onReplaceAll = {
            if (matches.isEmpty()) return@TextEditorFindReplaceBar
            pushExplicitUndoSnapshot()
            val (updatedText, count) = TextEditorEngine.replaceAll(
              text = textContent,
              query = findQuery,
              replacement = replaceQuery,
              matchCase = matchCase,
            )
            if (count > 0) {
              textFieldValue = TextFieldValue(
                text = updatedText,
                selection = TextRange(textFieldValue.selection.start.coerceIn(0, updatedText.length)),
              )
              activeMatchIndex = -1
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              val label = if (count == 1) "occurrence" else "occurrences"
              Toast.makeText(context, "Replaced $count $label", Toast.LENGTH_SHORT).show()
            }
          },
          onClose = { showFindReplace = false },
        )
      }

      if (isTruncatedPreview) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Read-only preview: file exceeds 2 MB limit, so saving is disabled to prevent data loss.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }

      val matchBgColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
      val activeMatchBgColor = MaterialTheme.colorScheme.primaryContainer
      val activeMatchFgColor = MaterialTheme.colorScheme.onPrimaryContainer
      val highlightTransformation = remember(
        showFindReplace,
        matches,
        activeMatchIndex,
        matchBgColor,
        activeMatchBgColor,
        activeMatchFgColor,
      ) {
        if (!showFindReplace || matches.isEmpty()) {
          VisualTransformation.None
        } else {
          FindMatchHighlightTransformation(
            matches = matches,
            activeMatchIndex = activeMatchIndex,
            matchBackground = matchBgColor,
            activeMatchBackground = activeMatchBgColor,
            activeMatchForeground = activeMatchFgColor,
          )
        }
      }

      OutlinedTextField(
        value = textFieldValue,
        onValueChange = { updated ->
          if (isTruncatedPreview) return@OutlinedTextField
          if (updated.text != textFieldValue.text) {
            val nowMs = System.currentTimeMillis()
            if (
              TextEditorEngine.shouldPushNewUndoSnapshot(
                previousText = textFieldValue.text,
                newText = updated.text,
                lastPushTimestampMs = lastUndoPushMs,
                nowMs = nowMs,
                hasPendingHistory = history.canUndo,
              )
            ) {
              history.push(
                TextEditorSnapshot(
                  text = textFieldValue.text,
                  selectionStart = textFieldValue.selection.start,
                  selectionEnd = textFieldValue.selection.end,
                ),
              )
              lastUndoPushMs = nowMs
              historyVersion++
            }
          }
          textFieldValue = updated
        },
        readOnly = isTruncatedPreview,
        visualTransformation = highlightTransformation,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(horizontal = 16.dp, vertical = 10.dp)
          .testTag("text_editor_input"),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
          fontFamily = FontFamily.Monospace,
        ),
        placeholder = { Text("Enter text here...") },
      )
    }
  }
}

@Composable
private fun TextEditorFindReplaceBar(
  findQuery: String,
  replaceQuery: String,
  matchCase: Boolean,
  isReadOnly: Boolean,
  matchCount: Int,
  activeMatchIndex: Int,
  findFocusRequester: FocusRequester,
  onFindQueryChange: (String) -> Unit,
  onReplaceQueryChange: (String) -> Unit,
  onToggleMatchCase: () -> Unit,
  onFindPrevious: () -> Unit,
  onFindNext: () -> Unit,
  onReplaceOne: () -> Unit,
  onReplaceAll: () -> Unit,
  onClose: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp)
      .testTag("text_editor_find_replace_panel"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Find Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        OutlinedTextField(
          value = findQuery,
          onValueChange = onFindQueryChange,
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          placeholder = { Text("Find...", maxLines = 1) },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (findQuery.isNotEmpty()) {
                val displayIdx = if (matchCount > 0 && activeMatchIndex >= 0) activeMatchIndex + 1 else 0
                Text(
                  text = "$displayIdx/$matchCount",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (matchCount > 0) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.error
                  },
                  modifier = Modifier
                    .padding(end = 2.dp)
                    .testTag("text_editor_find_count"),
                )
                IconButton(
                  onClick = { onFindQueryChange("") },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear find",
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { onFindNext() }),
          textStyle = MaterialTheme.typography.bodyMedium,
          modifier = Modifier
            .weight(1f)
            .focusRequester(findFocusRequester)
            .testTag("text_editor_find_input"),
        )

        Surface(
          onClick = onToggleMatchCase,
          shape = CircleShape,
          color = if (matchCase) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
          },
          modifier = Modifier
            .size(34.dp)
            .testTag("text_editor_match_case_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "Aa",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = if (matchCase) FontWeight.Bold else FontWeight.Medium,
              color = if (matchCase) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }

        IconButton(
          onClick = onFindPrevious,
          enabled = matchCount > 0,
          modifier = Modifier
            .size(34.dp)
            .testTag("text_editor_find_prev_button"),
        ) {
          Icon(
            imageVector = Icons.Default.KeyboardArrowUp,
            contentDescription = "Previous match",
            modifier = Modifier.size(20.dp),
          )
        }

        IconButton(
          onClick = onFindNext,
          enabled = matchCount > 0,
          modifier = Modifier
            .size(34.dp)
            .testTag("text_editor_find_next_button"),
        ) {
          Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Next match",
            modifier = Modifier.size(20.dp),
          )
        }

        IconButton(
          onClick = onClose,
          modifier = Modifier
            .size(34.dp)
            .testTag("text_editor_find_close_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close find and replace",
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Replace Row
      if (!isReadOnly) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedTextField(
            value = replaceQuery,
            onValueChange = onReplaceQueryChange,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("Replace with...", maxLines = 1) },
            trailingIcon = if (replaceQuery.isNotEmpty()) {
              {
                IconButton(
                  onClick = { onReplaceQueryChange("") },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear replace",
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            } else {
              null
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onReplaceOne() }),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
              .weight(1f)
              .testTag("text_editor_replace_input"),
          )

          OutlinedButton(
            onClick = onReplaceOne,
            enabled = matchCount > 0,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("text_editor_replace_one_button"),
          ) {
            Text("Replace", style = MaterialTheme.typography.labelMedium)
          }

          Button(
            onClick = onReplaceAll,
            enabled = matchCount > 0,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("text_editor_replace_all_button"),
          ) {
            Text("All", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

private class FindMatchHighlightTransformation(
  private val matches: List<TextSearchMatch>,
  private val activeMatchIndex: Int,
  private val matchBackground: Color,
  private val activeMatchBackground: Color,
  private val activeMatchForeground: Color,
) : VisualTransformation {
  override fun filter(text: AnnotatedString): TransformedText {
    val raw = text.text
    val annotated = buildAnnotatedString {
      append(raw)
      matches.forEachIndexed { index, match ->
        val start = match.start.coerceIn(0, raw.length)
        val end = match.endExclusive.coerceIn(start, raw.length)
        if (end > start) {
          if (index == activeMatchIndex) {
            addStyle(
              style = SpanStyle(
                background = activeMatchBackground,
                color = activeMatchForeground,
                fontWeight = FontWeight.Bold,
              ),
              start = start,
              end = end,
            )
          } else {
            addStyle(
              style = SpanStyle(background = matchBackground),
              start = start,
              end = end,
            )
          }
        }
      }
    }
    return TransformedText(annotated, OffsetMapping.Identity)
  }
}
