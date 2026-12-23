package dev.knoir.toolbox.ui.tools

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.main.Tool
import dev.knoir.toolbox.ui.theme.FilterChip
import dev.knoir.toolbox.ui.theme.toolboxScreenBackground
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Standalone **Codes** tool for generating, saving, displaying, and decoding QR codes,
 * 2D matrix codes, and 1D linear barcodes.
 */
@Composable
fun CodesScreen(
  initialDirectory: File? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val isInspection = LocalInspectionMode.current
  val coroutineScope = rememberCoroutineScope()

  val outputDirectory = remember(initialDirectory, context) {
    initialDirectory?.takeIf { it.isDirectory } ?: CodesEngine.defaultCodesOutputDirectory(context)
  }

  var activeTab by rememberSaveable { mutableStateOf(CodesTab.CREATE) }
  var selectedFormat by rememberSaveable { mutableStateOf(CameraBarcodeFormat.QR_CODE) }
  var qrTemplate by rememberSaveable { mutableStateOf(QrPayloadTemplate.TEXT_URL) }

  // Raw text/URL input + optional custom label
  var rawInput by rememberSaveable { mutableStateOf(CameraBarcodeFormat.QR_CODE.defaultSamplePayload) }
  var customLabel by rememberSaveable { mutableStateOf("") }

  // Structured QR template inputs
  var wifiSsid by rememberSaveable { mutableStateOf("") }
  var wifiPassword by rememberSaveable { mutableStateOf("") }
  var wifiSecurity by rememberSaveable { mutableStateOf(QrWifiSecurity.WPA) }
  var wifiHidden by rememberSaveable { mutableStateOf(false) }

  var contactName by rememberSaveable { mutableStateOf("") }
  var contactPhone by rememberSaveable { mutableStateOf("") }
  var contactEmail by rememberSaveable { mutableStateOf("") }
  var contactOrg by rememberSaveable { mutableStateOf("") }

  var emailAddress by rememberSaveable { mutableStateOf("") }
  var emailSubject by rememberSaveable { mutableStateOf("") }
  var emailBody by rememberSaveable { mutableStateOf("") }

  var phoneInput by rememberSaveable { mutableStateOf("") }

  var smsNumber by rememberSaveable { mutableStateOf("") }
  var smsMessage by rememberSaveable { mutableStateOf("") }

  // Saved codes & search
  var savedCodes by remember {
    mutableStateOf(if (isInspection) emptyList() else CodesEngine.loadSavedCodes(context))
  }
  var savedFilter by rememberSaveable { mutableStateOf(SavedCodesFilter.ALL) }
  var isSearchActive by rememberSaveable { mutableStateOf(false) }
  var searchQuery by rememberSaveable { mutableStateOf("") }

  // Fullscreen high-contrast display state
  var fullscreenCode by remember { mutableStateOf<SavedCodeItem?>(null) }

  val effectivePayload = remember(
    selectedFormat,
    qrTemplate,
    rawInput,
    wifiSsid,
    wifiPassword,
    wifiSecurity,
    wifiHidden,
    contactName,
    contactPhone,
    contactEmail,
    contactOrg,
    emailAddress,
    emailSubject,
    emailBody,
    phoneInput,
    smsNumber,
    smsMessage,
  ) {
    if (selectedFormat != CameraBarcodeFormat.QR_CODE) {
      rawInput
    } else {
      when (qrTemplate) {
        QrPayloadTemplate.TEXT_URL -> rawInput
        QrPayloadTemplate.WIFI -> CodesEngine.buildWifiQrPayload(
          ssid = wifiSsid,
          password = wifiPassword,
          security = wifiSecurity,
          hidden = wifiHidden,
        )
        QrPayloadTemplate.CONTACT -> CodesEngine.buildContactQrPayload(
          fullName = contactName,
          phone = contactPhone,
          email = contactEmail,
          organization = contactOrg,
        )
        QrPayloadTemplate.EMAIL -> CodesEngine.buildEmailQrPayload(
          address = emailAddress,
          subject = emailSubject,
          body = emailBody,
        )
        QrPayloadTemplate.PHONE -> CodesEngine.buildPhoneQrPayload(phoneInput)
        QrPayloadTemplate.SMS -> CodesEngine.buildSmsQrPayload(smsNumber, smsMessage)
      }
    }
  }

  val validationError = remember(effectivePayload, selectedFormat) {
    CameraEngine.validateBarcodeInput(effectivePayload, selectedFormat)
  }
  val isPayloadValid = validationError == null && effectivePayload.isNotBlank()

  // Pick an image from Gallery/Files and decode any QR/barcode in it
  val imagePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent(),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    coroutineScope.launch {
      val decoded = withContext(Dispatchers.Default) {
        try {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            val bmp = BitmapFactory.decodeStream(stream)
            if (bmp != null) {
              try {
                CameraEngine.decodeCodesFromBitmap(bmp, filter = CameraScanFilter.ALL).firstOrNull()
              } finally {
                bmp.recycle()
              }
            } else {
              null
            }
          }
        } catch (_: Throwable) {
          null
        }
      }
      if (decoded != null) {
        selectedFormat = decoded.format
        qrTemplate = QrPayloadTemplate.TEXT_URL
        rawInput = decoded.rawValue
        customLabel = decoded.title
        activeTab = CodesTab.CREATE
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!isInspection) {
          Toast.makeText(
            context,
            "Decoded ${decoded.format.shortBadge}: ${decoded.title}",
            Toast.LENGTH_SHORT,
          ).show()
        }
      } else if (!isInspection) {
        Toast.makeText(context, "No QR code or barcode found in image", Toast.LENGTH_SHORT).show()
      }
    }
  }

  fun copyPayloadToClipboard(label: String, text: String) {
    if (!isInspection) {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
      clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
      Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
  }

  fun exportCodePng(content: String, format: CameraBarcodeFormat) {
    coroutineScope.launch {
      val normalized = CameraEngine.normalizeBarcodeInputForEncoding(content, format)
      val outFile = withContext(Dispatchers.IO) {
        if (!outputDirectory.exists()) outputDirectory.mkdirs()
        val file = CameraEngine.createTimestampedBarcodeFile(
          directory = outputDirectory,
          format = format,
        )
        CameraEngine.saveBarcodeImageFile(
          outputFile = file,
          content = normalized,
          format = format,
        )
        file
      }
      if (outFile.exists() && outFile.length() > 0L) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (!isInspection) {
          Toast.makeText(context, "Saved ${outFile.name}", Toast.LENGTH_SHORT).show()
        }
      } else if (!isInspection) {
        Toast.makeText(context, "Unable to encode ${format.displayName}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val activeFullscreen = fullscreenCode
  if (activeFullscreen != null) {
    FullscreenCodeDisplayView(
      item = activeFullscreen,
      onCopy = { copyPayloadToClipboard(activeFullscreen.label, activeFullscreen.content) },
      onExportPng = { exportCodePng(activeFullscreen.content, activeFullscreen.format) },
      onNavigateBack = { fullscreenCode = null },
      modifier = modifier,
    )
    return
  }

  val subtext = remember(selectedFormat, savedCodes.size, activeTab) {
    val savedSummary = if (savedCodes.size == 1) "1 saved" else "${savedCodes.size} saved"
    if (activeTab == CodesTab.CREATE) {
      "${selectedFormat.displayName} • $savedSummary"
    } else {
      "$savedSummary • QR & Barcodes"
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground()
      .imePadding()
      .testTag("codes_screen"),
  ) {
    ToolboxTopBar(
      title = Tool.CODES.title,
      subtext = subtext,
      icon = Tool.CODES.icon,
      showSettingsAction = true,
      actions = {
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            imagePickerLauncher.launch("image/*")
          },
          modifier = Modifier
            .size(36.dp)
            .testTag("codes_decode_image_button"),
        ) {
          Icon(
            imageVector = Icons.Default.ImageSearch,
            contentDescription = "Decode code from image",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      },
      searchState = ToolboxTopBarSearchState(
        isActive = isSearchActive,
        query = searchQuery,
        onQueryChange = {
          searchQuery = it
          if (it.isNotBlank() && activeTab != CodesTab.SAVED) {
            activeTab = CodesTab.SAVED
          }
        },
        onOpenSearch = {
          isSearchActive = true
          activeTab = CodesTab.SAVED
        },
        onCloseSearch = {
          isSearchActive = false
          searchQuery = ""
        },
        placeholder = "Search saved codes...",
      ),
    )

    ToolboxPillNavigationBar(
      barTestTag = "codes_tab_bar",
    ) {
      ToolboxPillNavigationItem(
        selected = activeTab == CodesTab.CREATE,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          activeTab = CodesTab.CREATE
        },
        label = CodesTab.CREATE.displayName,
        leadingIcon = Icons.Default.QrCode2,
        testTag = "codes_tab_CREATE",
      )
      ToolboxPillNavigationItem(
        selected = activeTab == CodesTab.SAVED,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          activeTab = CodesTab.SAVED
        },
        label = if (savedCodes.isEmpty()) {
          CodesTab.SAVED.displayName
        } else {
          "${CodesTab.SAVED.displayName} (${savedCodes.size})"
        },
        leadingIcon = Icons.Default.Bookmarks,
        testTag = "codes_tab_SAVED",
      )
    }

    ToolboxPillHorizontalPager(
      items = CodesTab.entries,
      selectedItem = activeTab,
      onSelectItem = { activeTab = it },
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) { tab ->
      when (tab) {
        CodesTab.CREATE -> {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // High-Contrast Live Preview Card
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              ),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isPayloadValid) {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  fullscreenCode = SavedCodeItem(
                    label = customLabel.trim().ifBlank {
                      CodesEngine.suggestDefaultLabel(effectivePayload, selectedFormat)
                    },
                    content = CameraEngine.normalizeBarcodeInputForEncoding(effectivePayload, selectedFormat),
                    format = selectedFormat,
                  )
                }
                .testTag("codes_preview_card"),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  BarcodeBitMatrixPreviewCanvas(
                    content = if (isPayloadValid) effectivePayload else "",
                    format = selectedFormat,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(if (selectedFormat.is2D) 184.dp else 108.dp)
                      .testTag("codes_preview_canvas"),
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${selectedFormat.displayName} • ${if (selectedFormat.is2D) "2D Matrix" else "1D Barcode"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (isPayloadValid) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "Tap to expand",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
              }
            }

            // Primary Action Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Button(
                onClick = {
                  val normalized = CameraEngine.normalizeBarcodeInputForEncoding(effectivePayload, selectedFormat)
                  savedCodes = CodesEngine.saveCode(
                    context = context,
                    label = customLabel,
                    content = normalized,
                    format = selectedFormat,
                  )
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  if (!isInspection) {
                    Toast.makeText(context, "Saved to Codes", Toast.LENGTH_SHORT).show()
                  }
                },
                enabled = isPayloadValid,
                shape = CircleShape,
                modifier = Modifier
                  .weight(1f)
                  .testTag("codes_save_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.BookmarkAdd,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save")
              }

              FilledTonalButton(
                onClick = { exportCodePng(effectivePayload, selectedFormat) },
                enabled = isPayloadValid,
                shape = CircleShape,
                modifier = Modifier.testTag("codes_export_png_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.Download,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("PNG")
              }

              IconButton(
                onClick = {
                  copyPayloadToClipboard(
                    label = selectedFormat.displayName,
                    text = CameraEngine.normalizeBarcodeInputForEncoding(effectivePayload, selectedFormat),
                  )
                },
                enabled = isPayloadValid,
                modifier = Modifier.testTag("codes_copy_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = "Copy payload",
                )
              }
            }

            // Format Selector Row
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Format",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                CameraBarcodeFormat.entries.forEach { fmt ->
                  val selected = fmt == selectedFormat
                  FilterChip(
                    selected = selected,
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedFormat = fmt
                      if (rawInput.isBlank() ||
                        CameraBarcodeFormat.entries.any { it.defaultSamplePayload == rawInput }
                      ) {
                        rawInput = fmt.defaultSamplePayload
                      }
                    },
                    label = { Text(fmt.shortBadge) },
                    leadingIcon = if (selected) {
                      {
                        Icon(
                          imageVector = if (fmt.is2D) Icons.Default.QrCode2 else Icons.Default.ViewWeek,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    } else {
                      null
                    },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("codes_format_chip_${fmt.name}"),
                  )
                }
              }
            }

            // QR Template Selector Row (only for QR_CODE)
            AnimatedVisibility(
              visible = selectedFormat == CameraBarcodeFormat.QR_CODE,
              enter = fadeIn(),
              exit = fadeOut(),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "Template",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  QrPayloadTemplate.entries.forEach { tmpl ->
                    val selected = tmpl == qrTemplate
                    FilterChip(
                      selected = selected,
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        qrTemplate = tmpl
                      },
                      label = { Text(tmpl.displayName) },
                      leadingIcon = {
                        Icon(
                          imageVector = when (tmpl) {
                            QrPayloadTemplate.TEXT_URL -> Icons.Default.Link
                            QrPayloadTemplate.WIFI -> Icons.Default.Wifi
                            QrPayloadTemplate.CONTACT -> Icons.Default.Person
                            QrPayloadTemplate.EMAIL -> Icons.Default.Email
                            QrPayloadTemplate.PHONE -> Icons.Default.Phone
                            QrPayloadTemplate.SMS -> Icons.Default.Sms
                          },
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      },
                      shape = RoundedCornerShape(20.dp),
                      modifier = Modifier.testTag("codes_template_chip_${tmpl.name}"),
                    )
                  }
                }
              }
            }

            // Optional Label Input
            OutlinedTextField(
              value = customLabel,
              onValueChange = { customLabel = it },
              label = { Text("Label (optional)") },
              placeholder = { Text("e.g., Home Wi-Fi, Loyalty Card") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              trailingIcon = if (customLabel.isNotEmpty()) {
                {
                  IconButton(onClick = { customLabel = "" }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear label")
                  }
                }
              } else {
                null
              },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("codes_label_input"),
            )

            // Payload Input Fields
            if (selectedFormat != CameraBarcodeFormat.QR_CODE || qrTemplate == QrPayloadTemplate.TEXT_URL) {
              OutlinedTextField(
                value = rawInput,
                onValueChange = { rawInput = it },
                label = {
                  Text(if (selectedFormat.is2D) "Content / URL / Text" else "${selectedFormat.displayName} Value")
                },
                isError = validationError != null,
                supportingText = validationError?.let { err ->
                  { Text(err, color = MaterialTheme.colorScheme.error) }
                },
                shape = RoundedCornerShape(14.dp),
                maxLines = if (selectedFormat.is2D) 4 else 1,
                singleLine = !selectedFormat.is2D,
                trailingIcon = if (rawInput.isNotEmpty()) {
                  {
                    IconButton(onClick = { rawInput = "" }) {
                      Icon(Icons.Default.Clear, contentDescription = "Clear content")
                    }
                  }
                } else {
                  null
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("codes_content_input"),
              )
            } else {
              when (qrTemplate) {
                QrPayloadTemplate.WIFI -> {
                  OutlinedTextField(
                    value = wifiSsid,
                    onValueChange = { wifiSsid = it },
                    label = { Text("Network Name (SSID)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    QrWifiSecurity.entries.forEach { sec ->
                      FilterChip(
                        selected = wifiSecurity == sec,
                        onClick = { wifiSecurity = sec },
                        label = { Text(sec.displayName) },
                        shape = RoundedCornerShape(20.dp),
                      )
                    }
                  }
                  if (wifiSecurity != QrWifiSecurity.NONE) {
                    OutlinedTextField(
                      value = wifiPassword,
                      onValueChange = { wifiPassword = it },
                      label = { Text("Password") },
                      singleLine = true,
                      shape = RoundedCornerShape(14.dp),
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Hidden network",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(
                      checked = wifiHidden,
                      onCheckedChange = { wifiHidden = it },
                    )
                  }
                }

                QrPayloadTemplate.CONTACT -> {
                  OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Phone") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    label = { Text("Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = contactOrg,
                    onValueChange = { contactOrg = it },
                    label = { Text("Organization (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }

                QrPayloadTemplate.EMAIL -> {
                  OutlinedTextField(
                    value = emailAddress,
                    onValueChange = { emailAddress = it },
                    label = { Text("Recipient Email") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = emailSubject,
                    onValueChange = { emailSubject = it },
                    label = { Text("Subject (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = emailBody,
                    onValueChange = { emailBody = it },
                    label = { Text("Body (optional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }

                QrPayloadTemplate.PHONE -> {
                  OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("Phone Number") },
                    placeholder = { Text("+1 555 010 9999") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }

                QrPayloadTemplate.SMS -> {
                  OutlinedTextField(
                    value = smsNumber,
                    onValueChange = { smsNumber = it },
                    label = { Text("Recipient Number") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedTextField(
                    value = smsMessage,
                    onValueChange = { smsMessage = it },
                    label = { Text("Message (optional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }

                QrPayloadTemplate.TEXT_URL -> Unit
              }
            }

            Spacer(modifier = Modifier.height(16.dp))
          }
        }

        CodesTab.SAVED -> {
          val filteredSaved = remember(savedCodes, savedFilter, searchQuery) {
            CodesEngine.filterSavedCodes(
              items = savedCodes,
              filter = savedFilter,
              query = searchQuery,
            )
          }

          Column(modifier = Modifier.fillMaxSize()) {
            ToolboxPillNavigationBar(
              verticalPadding = 4.dp,
            ) {
              SavedCodesFilter.entries.forEach { filterOption ->
                ToolboxPillNavigationItem(
                  selected = savedFilter == filterOption,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    savedFilter = filterOption
                  },
                  label = filterOption.displayName,
                  leadingIcon = when (filterOption) {
                    SavedCodesFilter.ALL -> null
                    SavedCodesFilter.FAVORITES -> Icons.Default.Star
                    SavedCodesFilter.TWO_D -> Icons.Default.QrCode2
                    SavedCodesFilter.ONE_D -> Icons.Default.ViewWeek
                  },
                  testTag = "codes_saved_filter_${filterOption.name}",
                )
              }
            }

            if (filteredSaved.isEmpty()) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Card(
                  shape = RoundedCornerShape(14.dp),
                  colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                  ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.BookmarkBorder,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(36.dp),
                    )
                    Text(
                      text = if (savedCodes.isEmpty()) "No saved codes yet" else "No matching codes",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = if (savedCodes.isEmpty()) {
                        "Create a QR code or barcode and tap Save to keep Wi-Fi credentials, links, or loyalty cards handy."
                      } else {
                        "Try a different filter or search query."
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(filteredSaved, key = { it.id }) { item ->
                  SavedCodeCard(
                    item = item,
                    onOpenFullscreen = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      fullscreenCode = item
                    },
                    onEdit = {
                      selectedFormat = item.format
                      qrTemplate = QrPayloadTemplate.TEXT_URL
                      rawInput = item.content
                      customLabel = item.label
                      activeTab = CodesTab.CREATE
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onToggleFavorite = {
                      savedCodes = CodesEngine.toggleFavorite(context, item.id)
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onCopy = { copyPayloadToClipboard(item.label, item.content) },
                    onDelete = {
                      savedCodes = CodesEngine.deleteCode(context, item.id)
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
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

@Composable
private fun SavedCodeCard(
  item: SavedCodeItem,
  onOpenFullscreen: () -> Unit,
  onEdit: () -> Unit,
  onToggleFavorite: () -> Unit,
  onCopy: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenFullscreen)
      .testTag("saved_code_card_${item.id}"),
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
          .size(64.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(Color.White)
          .padding(4.dp),
        contentAlignment = Alignment.Center,
      ) {
        BarcodeBitMatrixPreviewCanvas(
          content = item.content,
          format = item.format,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = item.label,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = item.format.shortBadge,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = item.content.replace('\n', ' '),
          style = MaterialTheme.typography.bodySmall,
          fontFamily = FontFamily.Monospace,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = if (item.isFavorite) "Remove favorite" else "Favorite code",
            tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onEdit,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = "Edit code",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onCopy,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy payload",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Delete code",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun FullscreenCodeDisplayView(
  item: SavedCodeItem,
  onCopy: () -> Unit,
  onExportPng: () -> Unit,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onNavigateBack)

  // Temporarily boost screen brightness so another device can scan the code cleanly
  val context = LocalContext.current
  DisposableEffect(context) {
    val activity = context.findHostActivity()
    val window = activity?.window
    val previousBrightness = window?.attributes?.screenBrightness
    if (window != null) {
      val lp = window.attributes
      lp.screenBrightness = 1.0f
      window.attributes = lp
    }
    onDispose {
      if (window != null && previousBrightness != null) {
        val lp = window.attributes
        lp.screenBrightness = previousBrightness
        window.attributes = lp
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground()
      .testTag("codes_fullscreen_view"),
  ) {
    ToolboxTopBar(
      title = item.label,
      subtext = item.format.displayName,
      icon = Tool.CODES.icon,
      onNavigateBack = onNavigateBack,
      showSettingsAction = false,
      actions = {
        IconButton(
          onClick = onCopy,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy payload",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onExportPng,
          modifier = Modifier.size(36.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Download,
            contentDescription = "Save PNG",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          BarcodeBitMatrixPreviewCanvas(
            content = item.content,
            format = item.format,
            modifier = Modifier
              .fillMaxWidth()
              .height(if (item.format.is2D) 280.dp else 148.dp),
          )
          Text(
            text = item.content,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF1F1F1F),
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

private tailrec fun Context.findHostActivity(): Activity? {
  return when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
  }
}
