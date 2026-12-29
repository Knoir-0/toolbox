package dev.knoir.toolbox.ui.tools

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import dev.knoir.toolbox.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.theme.CircleShape

/**
 * Describes an open-source library, model, or open dataset used by Toolbox.
 */
data class OpenSourceAttribution(
  val id: String,
  val name: String,
  val version: String? = null,
  val licenseName: String,
  val author: String,
  val description: String,
  val url: String,
  val noticeText: String? = null,
  val tools: Set<Tool> = emptySet(),
  val isCoreAppWide: Boolean = false,
)

/**
 * Central registry of all open-source software, on-device ML models, and open datasets
 * used across Toolbox, mapped to their respective tools for contextual display in
 * `<Tool> Settings` and rolled up in Global Settings → License → Attributions.
 */
object OpenSourceAttributions {
  val all: List<OpenSourceAttribution> = listOf(
    OpenSourceAttribution(
      id = "onnxruntime",
      name = "ONNX Runtime Android",
      version = "1.32.0",
      licenseName = "MIT",
      author = "Microsoft Corporation",
      description = "On-device neural network inference runtime powering offline OCR, object detection, and image classification.",
      url = "https://github.com/microsoft/onnxruntime",
      tools = setOf(
        Tool.CAMERA,
        Tool.GALLERY,
        Tool.PDF_VIEWER,
        Tool.FILE_CONVERTER,
        Tool.IMAGE,
      ),
    ),
    OpenSourceAttribution(
      id = "paddleocr",
      name = "PaddleOCR (PP-OCRv5) & RapidOCR",
      version = "PP-OCRv5 / v3.10.0",
      licenseName = "Apache-2.0",
      author = "PaddlePaddle & RapidAI Contributors",
      description = "On-device text detection (ppocrv5_det_mobile) and English/Latin recognition (ppocrv5_rec_latin_mobile) models.",
      url = "https://github.com/PaddlePaddle/PaddleOCR",
      tools = setOf(
        Tool.CAMERA,
        Tool.GALLERY,
        Tool.PDF_VIEWER,
        Tool.FILE_CONVERTER,
        Tool.IMAGE,
      ),
    ),
    OpenSourceAttribution(
      id = "yolox",
      name = "YOLOX (YOLOX-Tiny)",
      version = "0.1.1rc0",
      licenseName = "Apache-2.0",
      author = "Megvii BaseDetection",
      description = "On-device COCO 80-class object detection model (yolox_tiny.onnx) executed via ONNX Runtime.",
      url = "https://github.com/Megvii-BaseDetection/YOLOX",
      tools = setOf(
        Tool.CAMERA,
        Tool.GALLERY,
      ),
    ),
    OpenSourceAttribution(
      id = "mobilenetv4",
      name = "MobileNetV4 (Conv-Medium)",
      version = "e500_r256_in1k",
      licenseName = "Apache-2.0",
      author = "Google / timm & onnx-community",
      description = "On-device ImageNet-1K 1,000-class image classification model (mobilenetv4_conv_medium_quantized.onnx) executed via ONNX Runtime.",
      url = "https://huggingface.co/onnx-community/mobilenetv4_conv_medium.e500_r256_in1k",
      tools = setOf(
        Tool.CAMERA,
        Tool.GALLERY,
      ),
    ),
    OpenSourceAttribution(
      id = "zxing",
      name = "ZXing (Zebra Crossing)",
      version = "3.5.3",
      licenseName = "Apache-2.0",
      author = "ZXing Authors",
      description = "Offline QR code and 1D/2D barcode scanning and generation.",
      url = "https://github.com/zxing/zxing",
      tools = setOf(
        Tool.CAMERA,
        Tool.GALLERY,
        Tool.IMAGE,
      ),
    ),
    OpenSourceAttribution(
      id = "ffmpeg",
      name = "FFmpeg & FFmpegKit (16 KB)",
      version = "6.1.1",
      licenseName = "LGPL-3.0 / GPL-3.0",
      author = "FFmpeg Developers & FFmpegKit Contributors",
      description = "Offline audio, video, and image transcoding, editing, and media processing.",
      url = "https://ffmpeg.org",
      tools = setOf(
        Tool.FILE_CONVERTER,
        Tool.VIDEO_EDITOR,
        Tool.AUDIO_EDITOR,
        Tool.AUDIO_RECORDER,
        Tool.MUSIC,
      ),
    ),
    OpenSourceAttribution(
      id = "whisper_cpp",
      name = "whisper.cpp & whisper-android",
      version = "1.0.0 (ggml-base-q5_1)",
      licenseName = "MIT",
      author = "Georgi Gerganov & whisper.cpp Contributors",
      description = "On-device offline speech-to-text transcription using OpenAI Whisper weights.",
      url = "https://github.com/ggml-org/whisper.cpp",
      tools = setOf(
        Tool.FILE_CONVERTER,
        Tool.AUDIO_RECORDER,
      ),
    ),
    OpenSourceAttribution(
      id = "androidx_media3",
      name = "AndroidX Media3",
      version = "1.11.1",
      licenseName = "Apache-2.0",
      author = "The Android Open Source Project",
      description = "Hardware-accelerated media playback and audio/video transformation.",
      url = "https://github.com/androidx/media",
      tools = setOf(
        Tool.VIDEO_EDITOR,
        Tool.AUDIO_EDITOR,
        Tool.FILE_CONVERTER,
        Tool.GALLERY,
        Tool.MUSIC,
      ),
    ),
    OpenSourceAttribution(
      id = "srd_5_2_1",
      name = "System Reference Document 5.2.1",
      version = "SRD 5.2.1",
      licenseName = "CC-BY-4.0",
      author = "Wizards of the Coast LLC",
      description = "5E tabletop RPG spells and weapons reference catalog for the Dice roller.",
      url = "https://www.dndbeyond.com/srd",
      noticeText = DndSpellCatalog.SRD_ATTRIBUTION_TEXT,
      tools = setOf(Tool.DICE_ROLLER),
    ),
    OpenSourceAttribution(
      id = "kotlin_stdlib",
      name = "Kotlin & kotlinx.serialization / Coroutines",
      version = "2.3.20 / 1.8.1",
      licenseName = "Apache-2.0",
      author = "JetBrains s.r.o. & Contributors",
      description = "Kotlin standard library, coroutines, and JSON serialization used across Toolbox.",
      url = "https://github.com/JetBrains/kotlin",
      isCoreAppWide = true,
    ),
    OpenSourceAttribution(
      id = "androidx_compose",
      name = "AndroidX & Jetpack Compose Material 3",
      version = "BOM 2026.03.01",
      licenseName = "Apache-2.0",
      author = "The Android Open Source Project",
      description = "Declarative UI toolkit, Material 3 components, and Material Icons powering every screen.",
      url = "https://developer.android.com/jetpack/compose",
      isCoreAppWide = true,
    ),
  )

  /**
   * Returns all third-party open-source attributions specifically used by [tool].
   */
  fun forTool(tool: Tool): List<OpenSourceAttribution> =
    all.filter { tool in it.tools }

  /**
   * Returns all open-source attributions relevant to an app module containing [availableTools]:
   * all core app-wide attributions plus any component used by at least one tool in [availableTools].
   */
  fun forAvailableTools(availableTools: Collection<Tool>): List<OpenSourceAttribution> {
    val toolSet = availableTools.toSet()
    return all.filter { it.isCoreAppWide || it.tools.any { t -> t in toolSet } }
  }

  /**
   * Filters [items] attributions by [query] (matching name, license, author, description, or tool titles).
   */
  fun search(
    query: String,
    items: List<OpenSourceAttribution> = all,
  ): List<OpenSourceAttribution> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return items
    return items.filter { item ->
      item.name.contains(trimmed, ignoreCase = true) ||
        item.licenseName.contains(trimmed, ignoreCase = true) ||
        item.author.contains(trimmed, ignoreCase = true) ||
        item.description.contains(trimmed, ignoreCase = true) ||
        item.tools.any { it.title.contains(trimmed, ignoreCase = true) }
    }
  }
}

internal fun openAttributionUrl(context: Context, url: String) {
  try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  } catch (_: Throwable) {
    Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
  }
}

/**
 * Contextual "Open Source Attributions" card rendered inside `<Tool> Settings` for any tool that
 * uses third-party open-source libraries, on-device ML models, or open datasets.
 */
@Composable
fun ToolAttributionsCard(
  tool: Tool,
  modifier: Modifier = Modifier,
) {
  val items = OpenSourceAttributions.forTool(tool)
  if (items.isEmpty()) return

  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  var isExpanded by rememberSaveable(tool) { mutableStateOf(false) }

  val countLabel = if (items.size == 1) "1 open-source component" else "${items.size} open-source components"

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("tool_settings_attributions_card"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            isExpanded = !isExpanded
          }
          .padding(16.dp)
          .testTag("tool_settings_attributions_header"),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Code,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Open Source Attributions",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = if (isExpanded) "Collapse attributions" else "Expand attributions",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }

      AnimatedVisibility(visible = isExpanded) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .testTag("tool_settings_attributions_list"),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
          items.forEachIndexed { index, item ->
            AttributionEntryRow(
              item = item,
              showToolsSummary = false,
              onOpenUrl = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                openAttributionUrl(context, item.url)
              },
            )
            if (index < items.lastIndex) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun AttributionEntryRow(
  item: OpenSourceAttribution,
  showToolsSummary: Boolean,
  onOpenUrl: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("attribution_entry_${item.id}"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(top = 2.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ) {
            Text(
              text = item.licenseName,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          if (!item.version.isNullOrBlank()) {
            Text(
              text = item.version,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Spacer(modifier = Modifier.width(4.dp))
      IconButton(
        onClick = onOpenUrl,
        modifier = Modifier.size(36.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = "Open ${item.name} project page",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Text(
      text = item.description,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Text(
      text = item.author,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
    )

    if (showToolsSummary) {
      val scopeLabel = if (item.isCoreAppWide) {
        "Used across all tools"
      } else {
        "Used in: ${item.tools.joinToString(", ") { it.title }}"
      }
      Text(
        text = scopeLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    if (!item.noticeText.isNullOrBlank()) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = item.noticeText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(10.dp),
        )
      }
    }
  }
}
