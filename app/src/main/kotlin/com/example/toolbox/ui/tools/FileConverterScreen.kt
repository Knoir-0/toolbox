package com.example.toolbox.ui.tools

import com.example.toolbox.ui.theme.toolboxScreenBackground

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import com.example.toolbox.ui.theme.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoFile
import com.example.toolbox.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.toolbox.ui.theme.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.toolbox.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.toolbox.ui.theme.ToolboxTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class PendingConverterSaveRequest(
  val sourceFile: File,
  val sourceFormat: ConvertibleFormat?,
  val targetFormat: ConvertibleFormat,
  val desiredStem: String,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FileConverterScreen(
  modifier: Modifier = Modifier,
  initialFile: File? = null,
  initialDirectory: File? = null,
  onNavigateBack: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val haptic = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()

  // Full-screen capability map state
  var showCapabilityMap by rememberSaveable { mutableStateOf(false) }

  BackHandler(enabled = onNavigateBack != null && !showCapabilityMap) {
    onNavigateBack?.invoke()
  }

  // Selected source file & detected format
  var selectedFile by remember(initialFile) { mutableStateOf(initialFile) }
  var sourceFormat by remember(selectedFile) {
    mutableStateOf(FileConverterEngine.detectFormat(selectedFile))
  }

  // Available routes for the selected source format
  val availableRoutes = remember(sourceFormat) {
    sourceFormat?.let { FileConverterEngine.getAvailableRoutes(it) } ?: emptyList()
  }

  // Category filter when selecting target format
  val availableCategories = remember(availableRoutes) {
    availableRoutes.map { it.target.category }.distinct()
  }
  var selectedCategoryFilter by remember(sourceFormat, availableCategories) {
    mutableStateOf(
      sourceFormat?.category?.takeIf { it in availableCategories }
        ?: availableCategories.firstOrNull()
    )
  }

  val filteredRoutes = remember(availableRoutes, selectedCategoryFilter) {
    if (selectedCategoryFilter == null) {
      availableRoutes
    } else {
      availableRoutes.filter { it.target.category == selectedCategoryFilter }
    }
  }

  // Selected target format
  var selectedTargetFormat by remember(sourceFormat) {
    mutableStateOf(filteredRoutes.firstOrNull()?.target ?: availableRoutes.firstOrNull()?.target)
  }

  LaunchedEffect(filteredRoutes) {
    if (selectedTargetFormat == null || availableRoutes.none { it.target == selectedTargetFormat }) {
      selectedTargetFormat = filteredRoutes.firstOrNull()?.target ?: availableRoutes.firstOrNull()?.target
    }
  }

  val activeRoute = remember(sourceFormat, selectedTargetFormat) {
    val src = sourceFormat
    val dst = selectedTargetFormat
    if (src != null && dst != null) FileConverterEngine.getRoute(src, dst) else null
  }

  // Conversion execution state
  var isConverting by remember { mutableStateOf(false) }
  var lastResult by remember { mutableStateOf<ConversionResult?>(null) }
  val recentConversions = remember { mutableStateListOf<ConvertedFileHistoryItem>() }
  var pendingSaveRequest by remember { mutableStateOf<PendingConverterSaveRequest?>(null) }

  // System SAF save-as picker used when no writable folder is available
  val saveDocumentLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { activityResult ->
    val request = pendingSaveRequest
    pendingSaveRequest = null
    if (activityResult.resultCode == Activity.RESULT_OK) {
      val destinationUri = activityResult.data?.data
      if (destinationUri != null && request != null) {
        isConverting = true
        lastResult = null
        coroutineScope.launch {
          try {
            val result = convertFileToDocumentUri(
              context = context,
              sourceFile = request.sourceFile,
              sourceFormat = request.sourceFormat,
              targetFormat = request.targetFormat,
              defaultStem = request.desiredStem,
              destinationUri = destinationUri,
            )
            lastResult = result
            val outFile = result.outputFile
            if (result.success && outFile != null && outFile.exists()) {
              recentConversions.add(
                0,
                ConvertedFileHistoryItem(
                  sourceName = request.sourceFile.name,
                  outputFile = outFile,
                  sourceFormat = result.sourceFormat,
                  targetFormat = result.targetFormat,
                  backendUsed = result.backendUsed,
                  usedFallback = result.usedFallback,
                  sizeBytes = outFile.length(),
                  durationMs = result.durationMs,
                  timestampMs = System.currentTimeMillis(),
                )
              )
            }
          } finally {
            isConverting = false
          }
        }
      }
    }
  }

  // System SAF document picker
  val documentPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) {
      val imported = copyUriToTempSourceFile(context, uri)
      if (imported != null) {
        selectedFile = imported
        sourceFormat = FileConverterEngine.detectFormat(imported)
        lastResult = null
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      } else {
        Toast.makeText(context, "Could not read selected file", Toast.LENGTH_SHORT).show()
      }
    }
  }

  if (showCapabilityMap) {
    ConversionCapabilityMapFullScreenView(
      onDismiss = { showCapabilityMap = false },
      modifier = modifier,
    )
  } else {
  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("file_converter_screen"),
  ) {
    // Top Toolbar Header (matching DESIGN_LANGUAGE.md Section 5.1)
    ToolboxTopBar(
      title = "Convert",
      subtext = if (selectedFile != null && sourceFormat != null) {
        val formatWord = if (availableRoutes.size == 1) "target format" else "target formats"
        "${sourceFormat!!.displayName} • ${availableRoutes.size} $formatWord"
      } else {
        "Convert images, audio, video & docs"
      },
      icon = Icons.Default.SwapHoriz,
      onNavigateBack = onNavigateBack,
      backButtonTestTag = "action_navigate_back",
      actions = {
        IconButton(
          onClick = { showCapabilityMap = true },
          modifier = Modifier
            .size(36.dp)
            .testTag("open_capability_map_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Hub,
            contentDescription = "Supported Conversions Map",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    val currentFile = selectedFile
    if (currentFile == null) {
      // ======================================================================
      // EMPTY STATE: Aligned with Image & Video Editors (OpenFileInitialView)
      // ======================================================================
      OpenFileInitialView(
        onOpenFile = { documentPickerLauncher.launch(arrayOf("*/*")) },
        onUseSample = {
          val sampleFile = FileManagerEngine.getOrCreateSampleImageFile(context)
          selectedFile = sampleFile
          sourceFormat = FileConverterEngine.detectFormat(sampleFile)
          lastResult = null
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        },
        sampleButtonText = "or try sample file",
        sampleButtonIcon = Icons.Default.SwapHoriz,
        sampleButtonTestTag = "open_sample_file_button",
        openButtonTestTag = "browse_storage_files_button",
        modifier = Modifier.weight(1f),
      )
    } else {
      // ======================================================================
      // ACTIVE STATE: Selected File Card + Target Format Grid + Convert Action
      // ======================================================================
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Unified Selected File Card (tapping the card changes the file)
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { documentPickerLauncher.launch(arrayOf("*/*")) }
              .testTag("selected_source_file_card"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = categoryIcon(sourceFormat?.category),
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(22.dp),
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = currentFile.name,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val sizeText = FileManagerEngine.formatFileSize(currentFile.length())
                val formatLabel = sourceFormat?.displayName ?: "Unsupported format"
                Text(
                  text = "$formatLabel • $sizeText • Tap to change",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              IconButton(
                onClick = {
                  selectedFile = null
                  sourceFormat = null
                  selectedTargetFormat = null
                  lastResult = null
                },
                modifier = Modifier.testTag("clear_selected_file_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Clear selected file",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          if (sourceFormat == null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Unrecognized file extension. Tap the card above to pick another file.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }
        }

        // 2. Target Format Selection (Clean format pills without redundant engine sub-badges)
        if (sourceFormat != null) {
          item {
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("converter_step_2_card"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = "Convert to",
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )

                // Category filter chips when cross-category conversions exist (e.g., Video -> Video / Audio / Image)
                if (availableCategories.size > 1) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    for (category in availableCategories) {
                      val isSelected = selectedCategoryFilter == category
                      FilterChip(
                        selected = isSelected,
                        onClick = {
                          selectedCategoryFilter = category
                          val firstInCat = availableRoutes.firstOrNull { it.target.category == category }?.target
                          if (firstInCat != null) {
                            selectedTargetFormat = firstInCat
                          }
                        },
                        label = { Text(category.displayName) },
                        leadingIcon = {
                          Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                          )
                        },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("target_category_chip_${category.name}"),
                      )
                    }
                  }
                }

                // Clean uniform format chips showing only the format name
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  for (route in filteredRoutes) {
                    val target = route.target
                    val isSelected = selectedTargetFormat == target

                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                      } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                      },
                      border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        },
                      ),
                      modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                          selectedTargetFormat = target
                          lastResult = null
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        .testTag("target_format_option_${target.name}"),
                    ) {
                      Text(
                        text = target.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                          MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                          MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                      )
                    }
                  }
                }
              }
            }
          }

          // 3. Convert Action + Automatic Output Path Summary
          item {
            val dstFormat = selectedTargetFormat
            val stem = FileConverterEngine.extractFileStem(currentFile.name)
            val targetDir = remember(context, currentFile, initialDirectory, isInspection) {
              resolveAvailableOutputDirectory(
                cacheDir = context.cacheDir,
                sourceFile = currentFile,
                initialDirectory = initialDirectory,
                isInspection = isInspection,
              )
            }
            val previewOutputName = if (dstFormat != null) {
              if (targetDir != null) {
                FileConverterEngine.resolveOutputFile(
                  outputDir = targetDir,
                  desiredStem = stem,
                  targetFormat = dstFormat,
                  sourceFile = currentFile,
                ).name
              } else {
                "$stem.${dstFormat.extension}"
              }
            } else {
              currentFile.name
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("converter_step_3_card"),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              // Subtle one-line summary showing default save filename, folder, and active engine
              if (activeRoute != null && dstFormat != null) {
                val engineSummary = buildString {
                  when {
                    activeRoute.usesSpeechToText -> {
                      append("Engine: Whisper STT (${activeRoute.preferredBackend.displayName}")
                      if (activeRoute.fallbackBackend != null) {
                        append(" + ${activeRoute.fallbackBackend.displayName} backup")
                      }
                      append(")")
                    }
                    activeRoute.usesOcr -> {
                      append("Engine: ML Kit OCR (${activeRoute.preferredBackend.displayName}")
                      if (activeRoute.fallbackBackend != null) {
                        append(" + ${activeRoute.fallbackBackend.displayName} backup")
                      }
                      append(")")
                    }
                    else -> {
                      append("Engine: ${activeRoute.preferredBackend.displayName}")
                      if (activeRoute.fallbackBackend != null) {
                        append(" (${activeRoute.fallbackBackend.displayName} backup)")
                      }
                    }
                  }
                }
                val saveLocationSummary = if (targetDir != null) {
                  "Saves as $previewOutputName in ${targetDir.name.ifEmpty { "/" }}"
                } else {
                  "Saves as $previewOutputName • Choose location on save"
                }
                Text(
                  text = "$saveLocationSummary • $engineSummary",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .testTag("active_route_info_card"),
                )
              }

              if (isConverting) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  LinearProgressIndicator(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp)),
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                    )
                    Text(
                      text = "Converting to ${dstFormat?.displayName ?: ""}...",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              Button(
                onClick = {
                  val targetFmt = selectedTargetFormat ?: return@Button
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  val outputDir = targetDir
                  if (outputDir != null) {
                    isConverting = true
                    lastResult = null
                    coroutineScope.launch {
                      try {
                        val result = FileConverterEngine.convertFile(
                          context = context,
                          sourceFile = currentFile,
                          targetFormat = targetFmt,
                          outputDir = outputDir,
                          desiredStem = stem,
                          sourceFormatOverride = sourceFormat,
                        )
                        lastResult = result
                        val outFile = result.outputFile
                        if (result.success && outFile != null && outFile.exists()) {
                          recentConversions.add(
                            0,
                            ConvertedFileHistoryItem(
                              sourceName = currentFile.name,
                              outputFile = outFile,
                              sourceFormat = result.sourceFormat,
                              targetFormat = result.targetFormat,
                              backendUsed = result.backendUsed,
                              usedFallback = result.usedFallback,
                              sizeBytes = outFile.length(),
                              durationMs = result.durationMs,
                              timestampMs = System.currentTimeMillis(),
                            )
                          )
                        }
                      } finally {
                        isConverting = false
                      }
                    }
                  } else {
                    pendingSaveRequest = PendingConverterSaveRequest(
                      sourceFile = currentFile,
                      sourceFormat = sourceFormat,
                      targetFormat = targetFmt,
                      desiredStem = stem,
                    )
                    val createIntent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                      addCategory(Intent.CATEGORY_OPENABLE)
                      type = targetFmt.mimeType
                      putExtra(Intent.EXTRA_TITLE, "$stem.${targetFmt.extension}")
                    }
                    try {
                      saveDocumentLauncher.launch(createIntent)
                    } catch (_: Throwable) {
                      pendingSaveRequest = null
                      Toast.makeText(context, "Could not open save picker", Toast.LENGTH_SHORT).show()
                    }
                  }
                },
                enabled = dstFormat != null && !isConverting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("convert_and_save_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (dstFormat != null) {
                    "Convert to ${dstFormat.displayName} & Save"
                  } else {
                    "Convert & Save"
                  },
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                )
              }

              // Result Feedback Banner
              AnimatedVisibility(
                visible = lastResult != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                val res = lastResult
                if (res != null) {
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (res.success) {
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    } else {
                      MaterialTheme.colorScheme.errorContainer
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("conversion_result_banner"),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Icon(
                        imageVector = if (res.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = if (res.success) {
                          MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                          MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.size(24.dp),
                      )
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = res.message,
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = FontWeight.SemiBold,
                          color = if (res.success) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                          } else {
                            MaterialTheme.colorScheme.onErrorContainer
                          },
                        )
                        val out = res.outputFile
                        if (res.success && out != null) {
                          Text(
                            text = "${out.name} • ${FileManagerEngine.formatFileSize(out.length())} • ${res.durationMs} ms",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          val displayedPath = if (isConverterTempCacheDirectory(context.cacheDir, out.parentFile)) {
                            "Saved to chosen location"
                          } else {
                            out.absolutePath
                          }
                          Text(
                            text = displayedPath,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                      if (res.success && res.outputFile != null) {
                        IconButton(
                          onClick = { shareConvertedFile(context, res.outputFile, res.targetFormat.mimeType) },
                        ) {
                          Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share converted file",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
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

        // Recent conversions history (only shown when conversions have been performed)
        if (recentConversions.isNotEmpty()) {
          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Recent Conversions (${recentConversions.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              TextButton(onClick = { recentConversions.clear() }) {
                Text("Clear")
              }
            }
          }

          items(recentConversions, key = { it.outputFile.absolutePath + it.timestampMs }) { item ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("converted_history_item_${item.outputFile.name}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = categoryIcon(item.targetFormat.category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.outputFile.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val backendLabel = if (item.usedFallback) {
                    "${item.backendUsed.displayName} (Backup)"
                  } else {
                    item.backendUsed.displayName
                  }
                  Text(
                    text = "${item.sourceFormat.displayName} → ${item.targetFormat.displayName} • $backendLabel • ${item.sizeFormatted}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                IconButton(
                  onClick = {
                    if (item.outputFile.exists()) {
                      selectedFile = item.outputFile
                      sourceFormat = item.targetFormat
                      lastResult = null
                    }
                  },
                ) {
                  Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Convert this file again",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }

                IconButton(
                  onClick = {
                    shareConvertedFile(context, item.outputFile, item.targetFormat.mimeType)
                  },
                ) {
                  Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                IconButton(
                  onClick = {
                    item.outputFile.delete()
                    recentConversions.remove(item)
                  },
                ) {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete converted file",
                    tint = MaterialTheme.colorScheme.error,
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

/**
 * Full-screen view displaying the complete dynamic conversion capability map across all formats and backends.
 */
@Composable
private fun ConversionCapabilityMapFullScreenView(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var selectedCategory by rememberSaveable { mutableStateOf<ConversionMediaCategory?>(null) }
  var isSearchActive by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }

  BackHandler {
    if (isSearchActive) {
      isSearchActive = false
      searchQuery = ""
    } else {
      onDismiss()
    }
  }

  val formats = remember(selectedCategory, searchQuery) {
    val q = searchQuery.trim()
    ConvertibleFormat.entries.filter { fmt ->
      val matchesCategory = selectedCategory == null || fmt.category == selectedCategory
      if (!matchesCategory) {
        false
      } else if (q.isEmpty()) {
        true
      } else {
        val routes = FileConverterEngine.getAvailableRoutes(fmt)
        fmt.displayName.contains(q, ignoreCase = true) ||
          fmt.extension.contains(q, ignoreCase = true) ||
          fmt.name.contains(q, ignoreCase = true) ||
          routes.any { route ->
            route.target.displayName.contains(q, ignoreCase = true) ||
              route.target.extension.contains(q, ignoreCase = true)
          }
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .imePadding()
      .testTag("capability_map_dialog"),
  ) {
    ToolboxTopBar(
      title = "Supported Conversions",
      subtext = "${formats.size} ${if (formats.size == 1) "format" else "formats"} supported offline",
      icon = Icons.Default.Hub,
      onNavigateBack = {
        isSearchActive = false
        searchQuery = ""
        onDismiss()
      },
      searchState = ToolboxTopBarSearchState(
        isActive = isSearchActive,
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onOpenSearch = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          isSearchActive = true
        },
        onCloseSearch = {
          isSearchActive = false
          searchQuery = ""
        },
        placeholder = "Search formats or conversion targets...",
      ),
    )

    ToolboxPillNavigationBar {
      ToolboxPillNavigationItem(
        selected = selectedCategory == null,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          selectedCategory = null
        },
        label = "All (${ConvertibleFormat.entries.size})",
      )
      for (cat in ConversionMediaCategory.entries) {
        ToolboxPillNavigationItem(
          selected = selectedCategory == cat,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            selectedCategory = cat
          },
          label = cat.displayName,
          leadingIcon = categoryIcon(cat),
        )
      }
    }

    LazyColumn(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (formats.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "No matching conversion formats",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Try searching for another file extension, format name, or conversion target.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        items(formats, key = { it.name }) { fmt ->
          val routes = FileConverterEngine.getAvailableRoutes(fmt)
          val nativeTargets = routes
            .filter { !it.usesOcr && !it.usesSpeechToText && it.preferredBackend == ConverterBackend.NATIVE }
            .map { it.target.displayName }
          val ffmpegTargets = routes
            .filter { !it.usesOcr && !it.usesSpeechToText && it.preferredBackend == ConverterBackend.FFMPEG }
            .map { it.target.displayName }
          val ocrTargets = routes
            .filter { it.usesOcr }
            .map { it.target.displayName }
          val sttTargets = routes
            .filter { it.usesSpeechToText }
            .map { it.target.displayName }

          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "${fmt.displayName} (.${fmt.extension})",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${routes.size} targets",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              if (nativeTargets.isNotEmpty()) {
                Text(
                  text = "Native: ${nativeTargets.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (ffmpegTargets.isNotEmpty()) {
                Text(
                  text = "FFmpeg: ${ffmpegTargets.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (ocrTargets.isNotEmpty()) {
                Text(
                  text = "OCR: ${ocrTargets.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (sttTargets.isNotEmpty()) {
                Text(
                  text = "Whisper Speech-to-Text: ${sttTargets.joinToString(", ")}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun categoryIcon(category: ConversionMediaCategory?): ImageVector {
  return when (category) {
    ConversionMediaCategory.IMAGE -> Icons.Default.Image
    ConversionMediaCategory.AUDIO -> Icons.Default.AudioFile
    ConversionMediaCategory.VIDEO -> Icons.Default.VideoFile
    ConversionMediaCategory.DOCUMENT -> Icons.Default.Description
    ConversionMediaCategory.ARCHIVE -> Icons.Default.Archive
    null -> Icons.Default.Description
  }
}

/**
 * Resolves the underlying real filesystem [File] for a `file://` or `content://` [uri] when possible.
 */
internal fun resolveRealFileFromUri(context: Context, uri: Uri): File? {
  try {
    if ("file".equals(uri.scheme, ignoreCase = true)) {
      val path = uri.path
      if (!path.isNullOrBlank()) {
        val f = File(path)
        if (f.exists() && f.isFile) return f
      }
    }

    ToolboxFileProvider.resolveFileFromUri(context, uri)?.let { providerFile ->
      if (providerFile.exists() && providerFile.isFile) return providerFile
    }

    val contentResolver = context.contentResolver
    val rootDir = FileManagerEngine.getUserRootDirectory()

    // 1. DocumentsContract URI resolution
    if (DocumentsContract.isDocumentUri(context, uri)) {
      val docId = DocumentsContract.getDocumentId(uri)
      when (uri.authority) {
        "com.android.externalstorage.documents" -> {
          val split = docId.split(":", limit = 2)
          val type = split.getOrNull(0).orEmpty()
          val rel = split.getOrNull(1).orEmpty()
          if ("primary".equals(type, ignoreCase = true)) {
            val candidate = File(rootDir, rel)
            if (candidate.exists() && candidate.isFile) return candidate
          } else if (type.isNotEmpty()) {
            val secondary = File("/storage/$type", rel)
            if (secondary.exists() && secondary.isFile) return secondary
          }
        }
        "com.android.providers.downloads.documents" -> {
          if (docId.startsWith("raw:")) {
            val rawFile = File(docId.removePrefix("raw:"))
            if (rawFile.exists() && rawFile.isFile) return rawFile
          }
          val idLong = docId.removePrefix("msf:").toLongOrNull()
          if (idLong != null) {
            val publicDownloads = listOf(
              "content://downloads/public_downloads",
              "content://downloads/my_downloads",
            )
            for (base in publicDownloads) {
              try {
                val downloadUri = ContentUris.withAppendedId(Uri.parse(base), idLong)
                @Suppress("DEPRECATION")
                contentResolver.query(
                  downloadUri,
                  arrayOf(MediaStore.MediaColumns.DATA),
                  null,
                  null,
                  null,
                )?.use { c ->
                  if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (idx >= 0) {
                      val dataPath = c.getString(idx)
                      if (!dataPath.isNullOrBlank()) {
                        val f = File(dataPath)
                        if (f.exists() && f.isFile) return f
                      }
                    }
                  }
                }
              } catch (_: Throwable) {}
            }
          }
        }
        "com.android.providers.media.documents" -> {
          val split = docId.split(":", limit = 2)
          val type = split.getOrNull(0).orEmpty()
          val idStr = split.getOrNull(1).orEmpty()
          val contentUri: Uri? = when (type) {
            "image" -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            "video" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            "audio" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
              MediaStore.Files.getContentUri("external")
            }
          }
          if (contentUri != null && idStr.isNotEmpty()) {
            @Suppress("DEPRECATION")
            val projection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              arrayOf(
                MediaStore.MediaColumns.DATA,
                MediaStore.MediaColumns.RELATIVE_PATH,
                MediaStore.MediaColumns.DISPLAY_NAME,
              )
            } else {
              arrayOf(
                MediaStore.MediaColumns.DATA,
                MediaStore.MediaColumns.DISPLAY_NAME,
              )
            }
            contentResolver.query(
              contentUri,
              projection,
              "${MediaStore.MediaColumns._ID}=?",
              arrayOf(idStr),
              null,
            )?.use { c ->
              if (c.moveToFirst()) {
                @Suppress("DEPRECATION")
                val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
                if (dataIdx >= 0) {
                  val dataPath = c.getString(dataIdx)
                  if (!dataPath.isNullOrBlank()) {
                    val f = File(dataPath)
                    if (f.exists() && f.isFile) return f
                  }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                  val relIdx = c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                  val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                  val relPath = if (relIdx >= 0) c.getString(relIdx) else null
                  val dispName = if (nameIdx >= 0) c.getString(nameIdx) else null
                  if (!relPath.isNullOrBlank() && !dispName.isNullOrBlank()) {
                    val f = File(File(rootDir, relPath), dispName)
                    if (f.exists() && f.isFile) return f
                  }
                }
              }
            }
          }
        }
      }
    }

    // 2. Direct MediaStore / ContentProvider query for DATA or RELATIVE_PATH + DISPLAY_NAME
    @Suppress("DEPRECATION")
    val projection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      arrayOf(
        MediaStore.MediaColumns.DATA,
        MediaStore.MediaColumns.RELATIVE_PATH,
        MediaStore.MediaColumns.DISPLAY_NAME,
      )
    } else {
      arrayOf(
        MediaStore.MediaColumns.DATA,
        MediaStore.MediaColumns.DISPLAY_NAME,
      )
    }
    var displayName: String? = null
    try {
      contentResolver.query(uri, projection, null, null, null)?.use { c ->
        if (c.moveToFirst()) {
          @Suppress("DEPRECATION")
          val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
          if (dataIdx >= 0) {
            val dataPath = c.getString(dataIdx)
            if (!dataPath.isNullOrBlank()) {
              val f = File(dataPath)
              if (f.exists() && f.isFile) return f
            }
          }
          val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
          if (nameIdx >= 0) {
            displayName = c.getString(nameIdx)
          }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relIdx = c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            val relPath = if (relIdx >= 0) c.getString(relIdx) else null
            val dispName = displayName
            if (!relPath.isNullOrBlank() && !dispName.isNullOrBlank()) {
              val f = File(File(rootDir, relPath), dispName)
              if (f.exists() && f.isFile) return f
            }
          }
        }
      }
    } catch (_: Throwable) {}

    // 3. Fallback: inspect URI path segments for embedded storage paths (e.g. FileProvider or raw path)
    val rawPath = uri.path.orEmpty()
    if (rawPath.contains("/storage/emulated/0/")) {
      val sub = rawPath.substringAfter("/storage/emulated/0/")
      val candidate = File(rootDir, sub)
      if (candidate.exists() && candidate.isFile) return candidate
    }
    if (rawPath.contains("primary:")) {
      val sub = rawPath.substringAfter("primary:")
      val candidate = File(rootDir, sub)
      if (candidate.exists() && candidate.isFile) return candidate
    }

    // 4. If we at least got a displayName, check common user directories for an exact match
    if (displayName.isNullOrBlank()) {
      contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
          val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) displayName = c.getString(idx)
        }
      }
    }
    val targetName = displayName?.substringAfterLast('/')?.trim()
    if (!targetName.isNullOrBlank()) {
      val commonFolders = listOf(
        Environment.DIRECTORY_DOWNLOADS,
        Environment.DIRECTORY_PICTURES,
        Environment.DIRECTORY_DCIM,
        "DCIM/Camera",
        Environment.DIRECTORY_MOVIES,
        Environment.DIRECTORY_MUSIC,
        "Audio",
        Environment.DIRECTORY_DOCUMENTS,
      )
      for (folder in commonFolders) {
        val candidate = File(File(rootDir, folder), targetName)
        if (candidate.exists() && candidate.isFile) return candidate
      }
    }
  } catch (_: Throwable) {}
  return null
}

internal fun inferExtensionFromMimeType(mimeType: String?): String? {
  val clean = mimeType?.trim()?.lowercase(java.util.Locale.ROOT)?.substringBefore(';')?.takeIf { it.isNotEmpty() && !it.endsWith("/*") }
    ?: return null
  return when (clean) {
    "application/pdf" -> "pdf"
    "image/jpeg", "image/jpg" -> "jpg"
    "image/png" -> "png"
    "image/webp" -> "webp"
    "image/gif" -> "gif"
    "image/bmp", "image/x-ms-bmp" -> "bmp"
    "image/heic" -> "heic"
    "image/heif" -> "heif"
    "image/svg+xml" -> "svg"
    "audio/mpeg", "audio/mp3" -> "mp3"
    "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
    "audio/ogg", "application/ogg" -> "ogg"
    "audio/flac", "audio/x-flac" -> "flac"
    "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
    "audio/aac" -> "aac"
    "video/mp4" -> "mp4"
    "video/x-matroska" -> "mkv"
    "video/webm" -> "webm"
    "video/quicktime" -> "mov"
    "video/x-msvideo" -> "avi"
    "application/zip", "application/x-zip-compressed" -> "zip"
    "application/x-tar" -> "tar"
    "application/gzip", "application/x-gzip" -> "gz"
    "application/x-tgz" -> "tgz"
    "application/x-bzip2" -> "bz2"
    "application/x-xz" -> "xz"
    "application/x-7z-compressed" -> "7z"
    "application/x-rar-compressed", "application/vnd.rar" -> "rar"
    "text/plain" -> "txt"
    "text/markdown", "text/x-markdown" -> "md"
    "text/html" -> "html"
    "application/rtf", "text/rtf" -> "rtf"
    "application/msword" -> "doc"
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
    "application/vnd.ms-excel" -> "xls"
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> "xlsx"
    "application/vnd.ms-powerpoint" -> "ppt"
    "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> "pptx"
    "application/vnd.oasis.opendocument.text" -> "odt"
    "application/vnd.oasis.opendocument.spreadsheet" -> "ods"
    "application/vnd.oasis.opendocument.presentation" -> "odp"
    "text/csv" -> "csv"
    "application/json" -> "json"
    "application/xml", "text/xml" -> "xml"
    "application/x-subrip", "text/srt" -> "srt"
    else -> android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(clean)
  }
}

internal fun copyUriToTempSourceFile(
  context: Context,
  uri: Uri,
  fallbackMimeType: String? = null,
): File? {
  // First try resolving the real underlying file on storage so edits/conversions save back to its original location
  resolveRealFileFromUri(context, uri)?.let { realFile ->
    if (realFile.canRead()) {
      return realFile
    }
  }
  var createdImportDir: File? = null
  var createdDstFile: File? = null
  return try {
    val contentResolver = context.contentResolver
    var displayName: String? = null
    try {
      contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) displayName = cursor.getString(idx)
        }
      }
    } catch (_: Throwable) {}
    val baseName = (displayName ?: uri.lastPathSegment ?: "imported_file")
      .substringAfterLast('/')
      .replace(Regex("[\\\\/:*?\"<>|]"), "_")
      .ifBlank { "imported_file" }
    val safeName = if (baseName.contains('.')) {
      baseName
    } else {
      val mime = try {
        contentResolver.getType(uri)
      } catch (_: Throwable) {
        null
      } ?: fallbackMimeType
      val ext = inferExtensionFromMimeType(mime)
      if (!ext.isNullOrBlank()) "$baseName.$ext" else baseName
    }
    val baseImportDir = File(context.cacheDir, "converter_imports")
    val uniqueBucket = "${Integer.toUnsignedString(uri.toString().hashCode(), 16)}_${System.nanoTime()}"
    val importDir = File(baseImportDir, uniqueBucket).apply { mkdirs() }
    createdImportDir = importDir
    val dstFile = File(importDir, safeName)
    createdDstFile = dstFile
    contentResolver.openInputStream(uri)?.use { input ->
      FileOutputStream(dstFile).use { output ->
        input.copyTo(output)
      }
    } ?: run {
      dstFile.delete()
      importDir.delete()
      return null
    }
    dstFile.takeIf { it.exists() }
  } catch (_: Exception) {
    createdDstFile?.delete()
    createdImportDir?.delete()
    null
  }
}

internal fun isConverterTempCacheDirectory(cacheDir: File, dir: File?): Boolean {
  if (dir == null) return false
  val candidatePath = dir.absoluteFile.normalize().path
  val tempFolderNames = listOf("converter_imports", "converter_exports", "converter_staging")
  return tempFolderNames.any { folderName ->
    val rootPath = File(cacheDir, folderName).absoluteFile.normalize().path
    candidatePath == rootPath || candidatePath.startsWith(rootPath + File.separator)
  }
}

internal fun resolveAvailableOutputDirectory(
  cacheDir: File,
  sourceFile: File?,
  initialDirectory: File?,
  isInspection: Boolean = false,
): File? {
  fun File?.usableUserDirectory(): File? {
    val dir = this ?: return null
    if (isConverterTempCacheDirectory(cacheDir, dir)) return null
    return dir.takeIf { (it.exists() && it.isDirectory && it.canWrite()) || isInspection }
  }
  return sourceFile?.parentFile.usableUserDirectory()
    ?: initialDirectory.usableUserDirectory()
}

private suspend fun convertFileToDocumentUri(
  context: Context,
  sourceFile: File,
  sourceFormat: ConvertibleFormat?,
  targetFormat: ConvertibleFormat,
  defaultStem: String,
  destinationUri: Uri,
): ConversionResult = withContext(Dispatchers.IO) {
  val contentResolver = context.contentResolver
  var chosenDisplayName: String? = null
  try {
    contentResolver.query(destinationUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) chosenDisplayName = cursor.getString(idx)
      }
    }
  } catch (_: Throwable) {}

  val fallbackFileName = "$defaultStem.${targetFormat.extension}"
  val sanitizedFileName = (chosenDisplayName ?: fallbackFileName)
    .substringAfterLast('/')
    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
    .ifBlank { fallbackFileName }
  val chosenStem = FileConverterEngine.extractFileStem(sanitizedFileName).ifBlank { defaultStem }

  val stagingDir = File(context.cacheDir, "converter_staging/${System.nanoTime()}").apply { mkdirs() }
  val stagedResult = try {
    FileConverterEngine.convertFile(
      context = context,
      sourceFile = sourceFile,
      targetFormat = targetFormat,
      outputDir = stagingDir,
      desiredStem = chosenStem,
      sourceFormatOverride = sourceFormat,
    )
  } catch (e: CancellationException) {
    stagingDir.deleteRecursively()
    try {
      DocumentsContract.deleteDocument(contentResolver, destinationUri)
    } catch (_: Throwable) {}
    throw e
  }

  val stagedOut = stagedResult.outputFile
  if (!stagedResult.success || stagedOut == null || !stagedOut.exists()) {
    stagingDir.deleteRecursively()
    try {
      DocumentsContract.deleteDocument(contentResolver, destinationUri)
    } catch (_: Throwable) {}
    return@withContext stagedResult
  }

  val copiedToUri = try {
    val outStream = contentResolver.openOutputStream(destinationUri, "wt")
      ?: contentResolver.openOutputStream(destinationUri)
    if (outStream != null) {
      outStream.use { output ->
        stagedOut.inputStream().use { input ->
          input.copyTo(output)
        }
      }
      true
    } else {
      false
    }
  } catch (_: Throwable) {
    false
  }

  if (!copiedToUri) {
    stagingDir.deleteRecursively()
    try {
      DocumentsContract.deleteDocument(contentResolver, destinationUri)
    } catch (_: Throwable) {}
    return@withContext stagedResult.copy(
      success = false,
      outputFile = null,
      message = "Could not write converted file to the selected location.",
    )
  }

  val resolvedRealFile = resolveRealFileFromUri(context, destinationUri)
  if (resolvedRealFile != null && resolvedRealFile.exists() && resolvedRealFile.length() > 0L) {
    stagingDir.deleteRecursively()
    return@withContext stagedResult.copy(outputFile = resolvedRealFile)
  }

  val exportBucket = File(context.cacheDir, "converter_exports/${System.nanoTime()}").apply { mkdirs() }
  val finalName = if (sanitizedFileName.contains('.')) {
    sanitizedFileName
  } else {
    "$sanitizedFileName.${targetFormat.extension}"
  }
  val exportedCacheCopy = File(exportBucket, finalName)
  return@withContext try {
    stagedOut.copyTo(exportedCacheCopy, overwrite = true)
    stagingDir.deleteRecursively()
    stagedResult.copy(outputFile = exportedCacheCopy)
  } catch (_: Throwable) {
    stagingDir.deleteRecursively()
    stagedResult
  }
}

internal fun shareConvertedFile(context: Context, file: File, mimeType: String) {
  CrossToolActions.shareFile(
    context = context,
    file = file,
    mimeTypeOverride = mimeType,
    chooserTitle = "Share ${file.name}",
  )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FileConverterScreenEmptyPreview() {
  ToolboxTheme {
    FileConverterScreen()
  }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FileConverterScreenSelectedPreview() {
  ToolboxTheme {
    FileConverterScreen(
      initialFile = File("/storage/emulated/0/Pictures/sample_photo.png"),
    )
  }
}
