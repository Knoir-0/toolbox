package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import dev.knoir.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material3.AlertDialog
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import dev.knoir.toolbox.ui.theme.FilterChip
import dev.knoir.toolbox.ui.theme.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import dev.knoir.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import dev.knoir.toolbox.ui.theme.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import dev.knoir.toolbox.ui.main.Tool
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CreateZipArchiveFullScreenView(
  initialDirectory: File,
  initialSelectedFiles: List<File> = emptyList(),
  onDismiss: () -> Unit,
  onCreateArchive: (
    sourceFiles: List<File>,
    outputFile: File,
    format: ArchiveFormat,
    compressionLevel: ArchiveCompressionLevel,
    password: String?,
    encryptionMethod: ArchiveEncryptionMethod,
  ) -> Unit,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  val rootDir = remember { FileManagerEngine.getUserRootDirectory() }
  val outputDir = remember(initialDirectory, context) {
    when {
      initialDirectory.exists() && initialDirectory.isDirectory && initialDirectory.canWrite() ->
        initialDirectory
      rootDir.exists() && rootDir.isDirectory && rootDir.canWrite() -> rootDir
      else -> File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
        "Archives",
      ).apply { mkdirs() }
    }
  }
  var selectedFiles by remember {
    mutableStateOf(initialSelectedFiles.filter { it.exists() }.distinctBy { it.absolutePath })
  }
  var selectedFormat by rememberSaveable { mutableStateOf(ArchiveFormat.ZIP) }
  var compressionLevel by rememberSaveable { mutableStateOf(ArchiveCompressionLevel.BALANCED) }

  // Password protection state
  var encryptWithPassword by rememberSaveable { mutableStateOf(false) }
  var encryptionMethod by rememberSaveable { mutableStateOf(ArchiveEncryptionMethod.AES_256) }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var confirmPasswordInput by rememberSaveable { mutableStateOf("") }
  var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
  val passwordFocusRequester = remember { FocusRequester() }
  val confirmFocusRequester = remember { FocusRequester() }

  LaunchedEffect(encryptWithPassword) {
    if (encryptWithPassword) {
      runCatching { passwordFocusRequester.requestFocus() }
    }
  }

  val passwordMismatchError = remember(encryptWithPassword, passwordInput, confirmPasswordInput) {
    if (encryptWithPassword && confirmPasswordInput.isNotEmpty() && passwordInput != confirmPasswordInput) {
      "Passwords do not match"
    } else {
      null
    }
  }
  val isPasswordConfigValid = !encryptWithPassword ||
    (passwordInput.isNotEmpty() && passwordInput == confirmPasswordInput)

  val defaultStem = remember(initialSelectedFiles) {
    if (initialSelectedFiles.size == 1) {
      val single = initialSelectedFiles.first()
      if (single.isDirectory) {
        single.name.ifEmpty { "archive" }
      } else {
        FileConverterEngine.extractFileStem(single.name)
      }
    } else {
      "archive_${System.currentTimeMillis() / 1000L % 10000}"
    }
  }
  var archiveNameInput by rememberSaveable { mutableStateOf(defaultStem) }

  val pickFilesForZipLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenMultipleDocuments(),
  ) { uris: List<Uri> ->
    if (uris.isNotEmpty()) {
      coroutineScope.launch {
        val imported = withContext(Dispatchers.IO) {
          uris.mapNotNull { uri -> copyUriToTempSourceFile(context, uri) }
        }
        if (imported.isNotEmpty()) {
          selectedFiles = (selectedFiles + imported).distinctBy { it.absolutePath }
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
          Toast.makeText(context, "Could not load selected files", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  val writableFormats = remember {
    listOf(ArchiveFormat.ZIP, ArchiveFormat.TAR, ArchiveFormat.TAR_GZ)
  }

  val sanitizedStem = archiveNameInput.trim()
    .removeSuffix(".${selectedFormat.extension}")
    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
    .ifEmpty { "archive" }
  val outputFile = File(outputDir, "$sanitizedStem.${selectedFormat.extension}")

  BackHandler(onBack = onDismiss)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .imePadding()
      .testTag("create_zip_dialog"),
  ) {
    val canCreateArchive = selectedFiles.isNotEmpty() && sanitizedStem.isNotEmpty() && isPasswordConfigValid
    ToolboxTopBar(
      title = "Create Archive",
      subtext = buildString {
        append("${outputDir.name.ifEmpty { outputDir.absolutePath }}/${outputFile.name}")
        append(" • ${selectedFiles.size} ${if (selectedFiles.size == 1) "item" else "items"}")
        if (encryptWithPassword && selectedFormat.supportsPasswordEncryption) {
          append(" • ${encryptionMethod.shortLabel}")
        }
      },
      icon = if (encryptWithPassword) Icons.Default.Lock else Icons.Default.FolderZip,
      onNavigateBack = onDismiss,
      backContentDescription = "Close create archive",
      actions = {
        IconButton(
          onClick = {
            onCreateArchive(
              selectedFiles,
              outputFile,
              selectedFormat,
              compressionLevel,
              if (encryptWithPassword && selectedFormat.supportsPasswordEncryption) passwordInput else null,
              if (encryptWithPassword && selectedFormat.supportsPasswordEncryption) encryptionMethod else ArchiveEncryptionMethod.NONE,
            )
          },
          enabled = canCreateArchive,
          modifier = Modifier
            .size(36.dp)
            .testTag("confirm_create_zip_button"),
        ) {
          Icon(
            imageVector = if (encryptWithPassword) Icons.Default.Lock else Icons.Default.Check,
            contentDescription = if (encryptWithPassword) {
              "Encrypt & Zip (${selectedFiles.size})"
            } else {
              "Zip (${selectedFiles.size})"
            },
            tint = if (canCreateArchive) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // 1. Archive filename input
      item(key = "zip_name_field") {
        OutlinedTextField(
          value = archiveNameInput,
          onValueChange = { archiveNameInput = it },
          label = { Text("Archive name (.${selectedFormat.extension})") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.FolderZip,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          trailingIcon = if (archiveNameInput.isNotEmpty()) {
            {
              IconButton(
                onClick = { archiveNameInput = "" },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Clear,
                  contentDescription = "Clear archive name",
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          } else {
            null
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("zip_name_input"),
        )
      }

      // 2. Format & Compression Chips
      item(key = "zip_format_and_compression") {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (fmt in writableFormats) {
              FilterChip(
                selected = selectedFormat == fmt,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedFormat = fmt
                  if (!fmt.supportsPasswordEncryption && encryptWithPassword) {
                    encryptWithPassword = false
                  }
                },
                label = { Text(fmt.displayName) },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("zip_format_chip_${fmt.name}"),
              )
            }
          }

          if (selectedFormat == ArchiveFormat.ZIP) {
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              for (level in ArchiveCompressionLevel.entries) {
                FilterChip(
                  selected = compressionLevel == level,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    compressionLevel = level
                  },
                  label = { Text(level.shortLabel, fontSize = 12.sp) },
                  shape = RoundedCornerShape(20.dp),
                )
              }
            }
          }
        }
      }

      // 2b. Password Encryption Toggle & Fields
      item(key = "zip_password_card") {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (encryptWithPassword) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val next = !encryptWithPassword
                  encryptWithPassword = next
                  if (next && !selectedFormat.supportsPasswordEncryption) {
                    selectedFormat = ArchiveFormat.ZIP
                  }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("zip_encrypt_toggle"),
            ) {
              Icon(
                imageVector = if (encryptWithPassword) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = null,
                tint = if (encryptWithPassword) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Encrypt with password",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (selectedFormat.supportsPasswordEncryption) {
                    "AES-256 or ZipCrypto password protection"
                  } else {
                    "Switches format to .zip for password protection"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Checkbox(
                checked = encryptWithPassword,
                onCheckedChange = { checked ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  encryptWithPassword = checked
                  if (checked && !selectedFormat.supportsPasswordEncryption) {
                    selectedFormat = ArchiveFormat.ZIP
                  }
                },
              )
            }

            AnimatedVisibility(
              visible = encryptWithPassword && selectedFormat.supportsPasswordEncryption,
              enter = expandVertically() + fadeIn(),
              exit = shrinkVertically() + fadeOut(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  for (method in ArchiveEncryptionMethod.creatableMethods) {
                    FilterChip(
                      selected = encryptionMethod == method,
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        encryptionMethod = method
                      },
                      label = { Text(method.displayName, fontSize = 12.sp) },
                      shape = RoundedCornerShape(20.dp),
                      modifier = Modifier.testTag("zip_encryption_chip_${method.name}"),
                    )
                  }
                }

                OutlinedTextField(
                  value = passwordInput,
                  onValueChange = { passwordInput = it },
                  label = { Text("Password") },
                  leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                  },
                  trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      if (passwordInput.isNotEmpty()) {
                        IconButton(
                          onClick = {
                            passwordInput = ""
                            confirmPasswordInput = ""
                          },
                          modifier = Modifier.size(32.dp),
                        ) {
                          Icon(Icons.Default.Clear, contentDescription = "Clear password", modifier = Modifier.size(16.dp))
                        }
                      }
                      IconButton(
                        onClick = { isPasswordVisible = !isPasswordVisible },
                        modifier = Modifier.size(32.dp),
                      ) {
                        Icon(
                          imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                          contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  },
                  visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                  ),
                  keyboardActions = KeyboardActions(
                    onNext = { runCatching { confirmFocusRequester.requestFocus() } },
                  ),
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(passwordFocusRequester)
                    .testTag("zip_password_input"),
                )

                OutlinedTextField(
                  value = confirmPasswordInput,
                  onValueChange = { confirmPasswordInput = it },
                  label = { Text("Confirm password") },
                  leadingIcon = {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                  },
                  visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                  keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                  ),
                  isError = passwordMismatchError != null,
                  supportingText = passwordMismatchError?.let { err ->
                    { Text(err, color = MaterialTheme.colorScheme.error) }
                  },
                  singleLine = true,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(confirmFocusRequester)
                    .testTag("zip_confirm_password_input"),
                )
              }
            }
          }
        }
      }

      item(key = "zip_files_divider") {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      }

      // 3. System File Picker header & selected files list
      item(key = "zip_files_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Files to include",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          TextButton(
            onClick = { pickFilesForZipLauncher.launch(arrayOf("*/*")) },
            shape = CircleShape,
            modifier = Modifier.testTag("zip_pick_files_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Pick Files", fontSize = 12.sp)
          }
        }
      }

      if (selectedFiles.isEmpty()) {
        item(key = "zip_files_empty") {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(96.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { pickFilesForZipLauncher.launch(arrayOf("*/*")) },
          ) {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Tap to pick files",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(
          items = selectedFiles,
          key = { it.absolutePath },
        ) { item ->
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .testTag("zip_pick_item_${item.name}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                contentDescription = null,
                tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (item.isDirectory) "Folder" else FileManagerEngine.formatFileSize(item.length()),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedFiles = selectedFiles.filterNot { it.absolutePath == item.absolutePath }
                },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Remove ${item.name}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun UnlockArchivePasswordDialog(
  archiveInfo: ArchiveInfo,
  onDismiss: () -> Unit,
  onUnlocked: (String) -> Unit,
) {
  val coroutineScope = rememberCoroutineScope()
  val focusRequester = remember { FocusRequester() }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
  var isVerifying by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  fun submitPassword() {
    if (passwordInput.isEmpty() || isVerifying) return
    isVerifying = true
    errorMessage = null
    val candidate = passwordInput
    coroutineScope.launch {
      val checkResult = withContext(Dispatchers.IO) {
        ArchiveEngine.verifyArchivePassword(archiveInfo.file, candidate)
      }
      isVerifying = false
      checkResult.fold(
        onSuccess = { valid ->
          if (valid) {
            onUnlocked(candidate)
          } else {
            errorMessage = "Incorrect password — please try again"
          }
        },
        onFailure = { err ->
          errorMessage = err.message ?: "Could not verify archive password"
        },
      )
    }
  }

  AlertDialog(
    onDismissRequest = { if (!isVerifying) onDismiss() },
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("unlock_archive_password_dialog"),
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
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Password Required",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Enter password to unlock & extract entries",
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
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Default.FolderZip,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = archiveInfo.file.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${archiveInfo.encryptionMethod.displayName} • ${archiveInfo.totalFileCount} ${if (archiveInfo.totalFileCount == 1) "file" else "files"} • ${FileManagerEngine.formatFileSize(archiveInfo.archiveFileSizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        OutlinedTextField(
          value = passwordInput,
          onValueChange = {
            passwordInput = it
            if (errorMessage != null) errorMessage = null
          },
          label = { Text("Archive password") },
          leadingIcon = {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (passwordInput.isNotEmpty()) {
                IconButton(
                  onClick = {
                    passwordInput = ""
                    errorMessage = null
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
              }
              IconButton(
                onClick = { isPasswordVisible = !isPasswordVisible },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = { submitPassword() },
          ),
          isError = errorMessage != null,
          supportingText = errorMessage?.let { err ->
            { Text(err, color = MaterialTheme.colorScheme.error) }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("unlock_archive_password_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { submitPassword() },
        enabled = passwordInput.isNotEmpty() && !isVerifying,
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_unlock_archive_button"),
      ) {
        if (isVerifying) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text("Unlock")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isVerifying,
        shape = CircleShape,
      ) {
        Text("Cancel")
      }
    },
  )
}

@Composable
internal fun ManageArchivePasswordDialog(
  archiveInfo: ArchiveInfo,
  currentUnlockedPassword: String?,
  onDismiss: () -> Unit,
  onApplyPasswordChange: (
    currentPassword: String?,
    newPassword: String?,
    encryptionMethod: ArchiveEncryptionMethod,
  ) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val focusRequester = remember { FocusRequester() }
  var selectedMethod by rememberSaveable {
    mutableStateOf(
      if (archiveInfo.encryptionMethod in ArchiveEncryptionMethod.creatableMethods) {
        archiveInfo.encryptionMethod
      } else {
        ArchiveEncryptionMethod.AES_256
      }
    )
  }
  var newPassword by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var isPasswordVisible by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
  }

  val mismatchError = remember(newPassword, confirmPassword) {
    if (confirmPassword.isNotEmpty() && newPassword != confirmPassword) {
      "Passwords do not match"
    } else {
      null
    }
  }
  val canSaveNewPassword = newPassword.isNotEmpty() && newPassword == confirmPassword

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("manage_archive_password_dialog"),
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
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (archiveInfo.isEncrypted) "Password Protection" else "Encrypt Archive",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (archiveInfo.isEncrypted) {
              "Update password or remove encryption"
            } else {
              "Protect this .zip archive with a password"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (archiveInfo.isEncrypted) Icons.Default.Lock else Icons.Default.FolderZip,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = archiveInfo.file.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (archiveInfo.isEncrypted) {
                  "Protected • ${archiveInfo.encryptionMethod.displayName}"
                } else {
                  "Unencrypted • ${archiveInfo.totalFileCount} ${if (archiveInfo.totalFileCount == 1) "file" else "files"}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          for (method in ArchiveEncryptionMethod.creatableMethods) {
            FilterChip(
              selected = selectedMethod == method,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedMethod = method
              },
              label = { Text(method.displayName, fontSize = 12.sp) },
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier.testTag("manage_encryption_chip_${method.name}"),
            )
          }
        }

        OutlinedTextField(
          value = newPassword,
          onValueChange = { newPassword = it },
          label = { Text(if (archiveInfo.isEncrypted) "New password" else "Password") },
          leadingIcon = {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (newPassword.isNotEmpty()) {
                IconButton(
                  onClick = {
                    newPassword = ""
                    confirmPassword = ""
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                }
              }
              IconButton(
                onClick = { isPasswordVisible = !isPasswordVisible },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Next,
          ),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("manage_archive_password_input"),
        )

        OutlinedTextField(
          value = confirmPassword,
          onValueChange = { confirmPassword = it },
          label = { Text("Confirm password") },
          leadingIcon = {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
          },
          visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
          ),
          isError = mismatchError != null,
          supportingText = mismatchError?.let { err ->
            { Text(err, color = MaterialTheme.colorScheme.error) }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("manage_archive_confirm_password_input"),
        )

        if (archiveInfo.isEncrypted) {
          OutlinedButton(
            onClick = {
              onApplyPasswordChange(currentUnlockedPassword, null, ArchiveEncryptionMethod.NONE)
            },
            shape = CircleShape,
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("remove_archive_password_button"),
          ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Remove Password Protection")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onApplyPasswordChange(currentUnlockedPassword, newPassword, selectedMethod)
        },
        enabled = canSaveNewPassword,
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_manage_password_button"),
      ) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (archiveInfo.isEncrypted) "Update Password" else "Encrypt")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
internal fun CreateArchiveFolderDialog(
  onDismiss: () -> Unit,
  onCreate: (String) -> Unit,
) {
  var folderName by remember { mutableStateOf("") }
  val error = remember(folderName) {
    if (folderName.isEmpty()) null else FileManagerEngine.validateFileName(folderName)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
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
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.CreateNewFolder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "New Folder in Archive",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    },
    text = {
      OutlinedTextField(
        value = folderName,
        onValueChange = { folderName = it },
        label = { Text("Folder name") },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("archive_new_folder_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onCreate(folderName.trim()) },
        enabled = folderName.isNotBlank() && error == null,
        shape = CircleShape,
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
internal fun RenameArchiveEntryDialog(
  item: ArchiveEntryItem,
  onDismiss: () -> Unit,
  onRename: (String) -> Unit,
) {
  var nameInput by remember(item.name) { mutableStateOf(item.name) }
  val error = remember(nameInput) {
    if (nameInput.isEmpty()) null else FileManagerEngine.validateFileName(nameInput)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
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
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Rename Entry",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = item.name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    },
    text = {
      OutlinedTextField(
        value = nameInput,
        onValueChange = { nameInput = it },
        label = { Text("New name") },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("archive_rename_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onRename(nameInput.trim()) },
        enabled = nameInput.isNotBlank() && error == null,
        shape = CircleShape,
      ) {
        Text("Rename")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
internal fun DeleteArchiveEntriesDialog(
  itemNames: List<String>,
  onDismiss: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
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
            imageVector = Icons.Default.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = if (itemNames.size == 1) "Delete Entry?" else "Delete ${itemNames.size} Entries?",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    },
    text = {
      Text(
        text = if (itemNames.size == 1) {
          "Remove \"${itemNames.first()}\" from this archive?"
        } else {
          "Remove ${itemNames.size} selected items from this archive?"
        },
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmDelete,
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.error,
        ),
        shape = CircleShape,
        modifier = Modifier.testTag("confirm_delete_archive_entry"),
      ) {
        Text("Delete")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Cancel")
      }
    },
  )
}

@Composable
internal fun ArchiveEntryDetailsDialog(
  item: ArchiveEntryItem,
  archiveFile: File,
  onDismiss: () -> Unit,
  onExtract: () -> Unit,
  onPreviewText: (() -> Unit)? = null,
  onPreviewImage: (() -> Unit)? = null,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    modifier = Modifier.testTag("archive_entry_details_dialog"),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        ArchiveEntryIconBox(item = item, size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (item.isDirectory) "Archive Folder" else item.mimeType,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ArchiveDetailRow("Path in archive", item.archivePath)
        ArchiveDetailRow("Archive file", archiveFile.name)
        if (item.isDirectory) {
          ArchiveDetailRow("Direct items", "${item.childCount ?: 0}")
        }
        ArchiveDetailRow(
          "Uncompressed size",
          "${FileManagerEngine.formatFileSize(item.sizeBytes)} (${item.sizeBytes} B)",
        )
        ArchiveDetailRow(
          "Compressed size",
          "${FileManagerEngine.formatFileSize(item.compressedSizeBytes)} (${item.compressedSizeBytes} B)",
        )
        if (!item.isDirectory) {
          ArchiveDetailRow(
            "Encryption",
            if (item.isEncrypted) "Password Protected (${item.encryptionMethod.displayName})" else "None",
          )
          ArchiveDetailRow("Space saved", "${item.compressionRatioPercent}%")
          if (item.crc32 != 0L) {
            ArchiveDetailRow("CRC-32", item.crc32.toString(16).uppercase(Locale.ROOT).padStart(8, '0'))
          }
        }
        ArchiveDetailRow("Modified", FileManagerEngine.formatTimestamp(item.lastModifiedMs))

        if (onPreviewText != null || onPreviewImage != null) {
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedButton(
            onClick = { onPreviewText?.invoke() ?: onPreviewImage?.invoke() },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = if (onPreviewText != null) Icons.Default.Description else Icons.Default.Image,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (onPreviewText != null) "View Text Content" else "Preview Image")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onExtract,
        shape = CircleShape,
      ) {
        Icon(Icons.Default.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Extract…")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Close")
      }
    },
  )
}

@Composable
internal fun ArchiveBulkInfoDialog(
  items: List<ArchiveEntryItem>,
  onDismiss: () -> Unit,
) {
  val info = remember(items) { ArchiveEngine.getBulkEntryInfo(items) }

  AlertDialog(
    onDismissRequest = onDismiss,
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
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column {
          Text(
            text = "Selection Info (${info.totalItems} items)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${info.fileCount} files • ${info.folderCount} folders",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ArchiveDetailRow("Files", "${info.fileCount}")
        ArchiveDetailRow("Folders", "${info.folderCount}")
        ArchiveDetailRow("Uncompressed size", info.formattedUncompressedSize)
        ArchiveDetailRow("Compressed size", info.formattedCompressedSize)
      }
    },
    confirmButton = {
      Button(onClick = onDismiss, shape = CircleShape) {
        Text("Done")
      }
    },
  )
}

@Composable
internal fun ArchiveContainerInfoDialog(
  archiveInfo: ArchiveInfo,
  isLocked: Boolean = false,
  onDismiss: () -> Unit,
  onManagePassword: (() -> Unit)? = null,
  onShareArchive: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (archiveInfo.isEncrypted) Icons.Default.Lock else Icons.Default.FolderZip,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = archiveInfo.file.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = buildString {
              append("${archiveInfo.format.displayName} Archive")
              if (archiveInfo.isEncrypted) {
                append(" • ${archiveInfo.encryptionMethod.shortLabel}")
              }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ArchiveDetailRow("Location", archiveInfo.file.absolutePath)
        ArchiveDetailRow("Format", "${archiveInfo.format.displayName} (.${archiveInfo.format.extension})")
        ArchiveDetailRow(
          "Encryption",
          if (archiveInfo.isEncrypted) {
            "Password Protected (${archiveInfo.encryptionMethod.displayName}) • ${if (isLocked) "Locked" else "Unlocked"}"
          } else {
            "None (Unencrypted)"
          },
        )
        ArchiveDetailRow("Total files", "${archiveInfo.totalFileCount}")
        ArchiveDetailRow("Total folders", "${archiveInfo.totalFolderCount}")
        ArchiveDetailRow(
          "Archive file size",
          FileManagerEngine.formatFileSize(archiveInfo.archiveFileSizeBytes),
        )
        ArchiveDetailRow(
          "Uncompressed size",
          FileManagerEngine.formatFileSize(archiveInfo.totalUncompressedBytes),
        )
        ArchiveDetailRow("Overall compression", "${archiveInfo.overallCompressionPercent}% saved")

        if (onManagePassword != null) {
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedButton(
            onClick = onManagePassword,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = if (archiveInfo.isEncrypted && isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              when {
                archiveInfo.isEncrypted && isLocked -> "Unlock Archive"
                archiveInfo.isEncrypted -> "Change or Remove Password"
                else -> "Encrypt with Password"
              }
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onShareArchive, shape = CircleShape) {
        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Share")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shape = CircleShape) {
        Text("Close")
      }
    },
  )
}

@Composable
private fun ArchiveDetailRow(label: String, value: String) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        RoundedCornerShape(10.dp),
      )
      .padding(horizontal = 12.dp, vertical = 8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
internal fun ArchiveTextPreviewFullScreenView(
  archiveFile: File,
  entry: ArchiveEntryItem,
  password: String? = null,
  onDismiss: () -> Unit,
  onExtract: () -> Unit,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  var loadedTextContent by remember(archiveFile.absolutePath, entry.archivePath, password) {
    mutableStateOf<String?>(null)
  }
  var isSearchActive by rememberSaveable(archiveFile.absolutePath, entry.archivePath) {
    mutableStateOf(false)
  }
  var searchQuery by rememberSaveable(archiveFile.absolutePath, entry.archivePath) {
    mutableStateOf("")
  }

  LaunchedEffect(archiveFile.absolutePath, entry.archivePath, password) {
    loadedTextContent = withContext(Dispatchers.IO) {
      ArchiveEngine.readEntryText(archiveFile, entry.archivePath, password = password) ?: ""
    }
  }
  val textContent = loadedTextContent.orEmpty()

  val lineCount = remember(textContent) {
    if (textContent.isEmpty()) 0 else textContent.count { it == '\n' } + 1
  }
  val charCount = textContent.length

  val highlightBackground = MaterialTheme.colorScheme.tertiaryContainer
  val highlightForeground = MaterialTheme.colorScheme.onTertiaryContainer
  val (highlightedText, matchCount) = remember(
    textContent,
    searchQuery,
    highlightBackground,
    highlightForeground,
  ) {
    val needle = searchQuery.trim()
    if (needle.isEmpty() || textContent.isEmpty()) {
      buildAnnotatedString { append(textContent) } to 0
    } else {
      var count = 0
      val annotated = buildAnnotatedString {
        var cursor = 0
        while (cursor < textContent.length) {
          val foundIdx = textContent.indexOf(needle, startIndex = cursor, ignoreCase = true)
          if (foundIdx < 0) {
            append(textContent.substring(cursor))
            break
          }
          if (foundIdx > cursor) {
            append(textContent.substring(cursor, foundIdx))
          }
          val endIdx = foundIdx + needle.length
          if (count < 2000) {
            withStyle(
              SpanStyle(
                background = highlightBackground,
                color = highlightForeground,
                fontWeight = FontWeight.Bold,
              )
            ) {
              append(textContent.substring(foundIdx, endIdx))
            }
          } else {
            append(textContent.substring(foundIdx, endIdx))
          }
          count++
          cursor = endIdx
        }
      }
      annotated to count
    }
  }

  BackHandler {
    if (isSearchActive) {
      isSearchActive = false
      searchQuery = ""
    } else {
      onDismiss()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .imePadding()
      .testTag("archive_text_preview_screen"),
  ) {
    ToolboxTopBar(
      title = entry.name,
      subtext = buildString {
        append("$lineCount ${if (lineCount == 1) "line" else "lines"}")
        append(" • ")
        append("$charCount ${if (charCount == 1) "char" else "chars"}")
        if (searchQuery.trim().isNotEmpty()) {
          append(" • ")
          append("$matchCount ${if (matchCount == 1) "match" else "matches"}")
        }
        append(" • ")
        append(FileManagerEngine.formatFileSize(entry.sizeBytes))
      },
      icon = Icons.Default.Description,
      onNavigateBack = onDismiss,
      backContentDescription = "Close text preview",
      actions = {
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(entry.name, textContent))
            Toast.makeText(context, "Copied text to clipboard", Toast.LENGTH_SHORT).show()
          },
          enabled = loadedTextContent != null,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy text",
            tint = if (loadedTextContent != null) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onExtract,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Unarchive,
            contentDescription = "Extract file",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      },
      searchState = ToolboxTopBarSearchState(
        isActive = isSearchActive,
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onOpenSearch = { isSearchActive = true },
        onCloseSearch = {
          isSearchActive = false
          searchQuery = ""
        },
        placeholder = "Find in file...",
      ),
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    if (loadedTextContent == null) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
    } else if (textContent.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Empty file",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      ) {
        SelectionContainer(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = highlightedText,
            style = MaterialTheme.typography.bodyMedium.copy(
              fontFamily = FontFamily.Monospace,
            ),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
internal fun ArchiveImagePreviewFullScreenView(
  archiveFile: File,
  entry: ArchiveEntryItem,
  password: String? = null,
  onDismiss: () -> Unit,
  onExtract: () -> Unit,
  onShare: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  var loadedBitmap by remember(archiveFile.absolutePath, entry.archivePath, password) {
    mutableStateOf<android.graphics.Bitmap?>(null)
  }
  var isLoadingPreview by remember(archiveFile.absolutePath, entry.archivePath, password) {
    mutableStateOf(true)
  }
  var zoomScale by remember(archiveFile.absolutePath, entry.archivePath) {
    mutableFloatStateOf(1f)
  }
  var panOffset by remember(archiveFile.absolutePath, entry.archivePath) {
    mutableStateOf(Offset.Zero)
  }
  var viewportSize by remember { mutableStateOf(IntSize.Zero) }

  LaunchedEffect(archiveFile.absolutePath, entry.archivePath, password) {
    isLoadingPreview = true
    loadedBitmap = withContext(Dispatchers.IO) {
      try {
        val bytes = ArchiveEngine.readEntryBytes(archiveFile, entry.archivePath, password = password)
        if (bytes != null && bytes.isNotEmpty()) {
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } else {
          null
        }
      } catch (_: Exception) {
        null
      }
    }
    isLoadingPreview = false
  }
  val bitmap = loadedBitmap

  val dimensionsAndSizeSubtext = buildString {
    if (bitmap != null) {
      append("${bitmap.width}×${bitmap.height} px • ")
    }
    append(FileManagerEngine.formatFileSize(entry.sizeBytes))
  }

  BackHandler(onBack = onDismiss)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("archive_image_preview_screen"),
  ) {
    ToolboxTopBar(
      title = entry.name,
      subtext = dimensionsAndSizeSubtext,
      icon = Icons.Default.Image,
      onNavigateBack = onDismiss,
      backContentDescription = "Close image preview",
      actions = {
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onShare()
          },
          enabled = bitmap != null,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Share,
            contentDescription = "Share image",
            tint = if (bitmap != null) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onExtract,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Unarchive,
            contentDescription = "Extract image",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .clipToBounds()
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
        .onSizeChanged { viewportSize = it }
        .pointerInput(archiveFile.absolutePath, entry.archivePath, bitmap != null) {
          if (bitmap == null) return@pointerInput
          detectTapGestures(
            onDoubleTap = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              if (zoomScale > 1.05f) {
                zoomScale = 1f
                panOffset = Offset.Zero
              } else {
                zoomScale = 2.5f
                panOffset = Offset.Zero
              }
            },
          )
        }
        .pointerInput(archiveFile.absolutePath, entry.archivePath, bitmap != null) {
          if (bitmap == null) return@pointerInput
          detectTransformGestures { _, pan, zoom, _ ->
            val nextScale = (zoomScale * zoom).coerceIn(1f, 5f)
            zoomScale = nextScale
            if (nextScale <= 1.01f) {
              zoomScale = 1f
              panOffset = Offset.Zero
            } else {
              val maxPanX = (viewportSize.width * (nextScale - 1f)) / 2f
              val maxPanY = (viewportSize.height * (nextScale - 1f)) / 2f
              panOffset = Offset(
                x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY),
              )
            }
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      if (isLoadingPreview) {
        CircularProgressIndicator()
      } else if (bitmap != null) {
        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
        Image(
          bitmap = imageBitmap,
          contentDescription = entry.name,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .graphicsLayer {
              scaleX = zoomScale
              scaleY = zoomScale
              translationX = panOffset.x
              translationY = panOffset.y
            },
        )
      } else {
        Text(
          text = "Unable to decode image from archive",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      if (zoomScale > 1.02f) {
        OutlinedButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            zoomScale = 1f
            panOffset = Offset.Zero
          },
          shape = CircleShape,
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.ZoomInMap,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "${(zoomScale * 100).toInt()}% • Reset",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }
  }
}

// ============================================================================
// PREVIEW SAMPLE HELPERS
// ============================================================================

internal fun getPreviewSampleArchiveInfo(file: File): ArchiveInfo {
  val now = System.currentTimeMillis()
  val entries = listOf(
    ArchiveEntryItem(
      name = "Documents",
      archivePath = "Documents",
      parentArchivePath = "",
      isDirectory = true,
      sizeBytes = 28_400L,
      compressedSizeBytes = 11_200L,
      lastModifiedMs = now - 3600_000L,
      extension = "",
      mimeType = "inode/directory",
      childCount = 2,
    ),
    ArchiveEntryItem(
      name = "Images",
      archivePath = "Images",
      parentArchivePath = "",
      isDirectory = true,
      sizeBytes = 64_200L,
      compressedSizeBytes = 48_100L,
      lastModifiedMs = now - 7200_000L,
      extension = "",
      mimeType = "inode/directory",
      childCount = 1,
    ),
    ArchiveEntryItem(
      name = "README.md",
      archivePath = "README.md",
      parentArchivePath = "",
      isDirectory = false,
      sizeBytes = 2_450L,
      compressedSizeBytes = 1_120L,
      lastModifiedMs = now - 1800_000L,
      extension = "md",
      mimeType = "text/markdown",
    ),
    ArchiveEntryItem(
      name = "config.json",
      archivePath = "config.json",
      parentArchivePath = "",
      isDirectory = false,
      sizeBytes = 980L,
      compressedSizeBytes = 420L,
      lastModifiedMs = now - 900_000L,
      extension = "json",
      mimeType = "application/json",
    ),
  )
  return ArchiveInfo(
    file = file,
    format = ArchiveFormat.ZIP,
    allEntries = entries,
    totalFileCount = 2,
    totalFolderCount = 2,
    totalUncompressedBytes = 96_030L,
    totalCompressedBytes = 60_840L,
    archiveFileSizeBytes = 60_840L,
  )
}

