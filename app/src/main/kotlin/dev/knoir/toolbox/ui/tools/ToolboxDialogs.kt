package dev.knoir.toolbox.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import dev.knoir.toolbox.ui.theme.Button
import dev.knoir.toolbox.ui.theme.TextButton

/**
 * Standard Toolbox modal dialog conforming to `DESIGN_LANGUAGE.md` Section 5.2:
 * - `28.dp` rounded corners, `surfaceContainerHigh`, `6.dp` tonal elevation
 * - `44.dp` circular icon badge (`primaryContainer`/`primary` or `errorContainer`/`error` when [isDestructive])
 *   alongside `titleLarge` Bold title and optional `bodySmall` subtitle
 * - `CircleShape` (Hexagonify-aware) confirm and dismiss buttons
 */
@Composable
fun ToolboxAlertDialog(
  onDismissRequest: () -> Unit,
  icon: ImageVector,
  title: String,
  confirmText: String,
  onConfirm: () -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  isDestructive: Boolean = false,
  iconTint: Color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
  iconContainerColor: Color = if (isDestructive) {
    MaterialTheme.colorScheme.errorContainer
  } else {
    MaterialTheme.colorScheme.primaryContainer
  },
  confirmIcon: ImageVector? = null,
  confirmEnabled: Boolean = true,
  confirmTestTag: String? = null,
  dismissText: String? = "Cancel",
  onDismiss: () -> Unit = onDismissRequest,
  dismissTestTag: String? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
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
            .background(iconContainerColor),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
      )
    },
    confirmButton = {
      val confirmModifier = if (confirmTestTag != null) {
        Modifier.testTag(confirmTestTag)
      } else {
        Modifier
      }
      Button(
        onClick = onConfirm,
        enabled = confirmEnabled,
        shape = CircleShape,
        colors = if (isDestructive) {
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          )
        } else {
          ButtonDefaults.buttonColors()
        },
        modifier = confirmModifier,
      ) {
        if (confirmIcon != null) {
          Icon(confirmIcon, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
        }
        Text(confirmText)
      }
    },
    dismissButton = if (dismissText != null) {
      {
        val dismissModifier = if (dismissTestTag != null) {
          Modifier.testTag(dismissTestTag)
        } else {
          Modifier
        }
        TextButton(
          onClick = onDismiss,
          shape = CircleShape,
          modifier = dismissModifier,
        ) {
          Text(dismissText)
        }
      }
    } else {
      null
    },
  )
}

/**
 * Standard single-field input dialog built on [ToolboxAlertDialog] with autofocus, `14.dp` rounded
 * [OutlinedTextField], clear button, optional context preview slot, and inline error messaging.
 */
@Composable
fun ToolboxInputDialog(
  onDismissRequest: () -> Unit,
  icon: ImageVector,
  title: String,
  value: TextFieldValue,
  onValueChange: (TextFieldValue) -> Unit,
  label: String,
  confirmText: String,
  onConfirm: () -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  placeholder: String? = null,
  leadingIcon: ImageVector? = null,
  errorText: String? = null,
  confirmIcon: ImageVector? = null,
  confirmEnabled: Boolean = true,
  confirmTestTag: String? = null,
  inputTestTag: String? = null,
  dismissText: String? = "Cancel",
  autoFocus: Boolean = true,
  contextContent: (@Composable ColumnScope.() -> Unit)? = null,
  supportingContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
  val focusRequester = remember { FocusRequester() }
  if (autoFocus) {
    LaunchedEffect(Unit) {
      try {
        focusRequester.requestFocus()
      } catch (_: Throwable) {}
    }
  }

  ToolboxAlertDialog(
    onDismissRequest = onDismissRequest,
    icon = icon,
    title = title,
    subtitle = subtitle,
    confirmText = confirmText,
    confirmIcon = confirmIcon,
    confirmEnabled = confirmEnabled,
    confirmTestTag = confirmTestTag,
    dismissText = dismissText,
    onConfirm = onConfirm,
    modifier = modifier,
  ) {
    if (contextContent != null) {
      contextContent()
    }
    val fieldModifier = Modifier
      .fillMaxWidth()
      .focusRequester(focusRequester)
      .let { if (inputTestTag != null) it.testTag(inputTestTag) else it }
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      label = { Text(label) },
      placeholder = placeholder?.let { { Text(it) } },
      singleLine = true,
      isError = errorText != null,
      shape = RoundedCornerShape(14.dp),
      leadingIcon = leadingIcon?.let {
        { Icon(it, contentDescription = null, modifier = Modifier.size(20.dp)) }
      },
      trailingIcon = if (value.text.isNotEmpty()) {
        {
          IconButton(onClick = { onValueChange(TextFieldValue("")) }) {
            Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
          }
        }
      } else {
        null
      },
      supportingText = errorText?.let { err ->
        {
          Text(
            text = err,
            color = MaterialTheme.colorScheme.error,
          )
        }
      },
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
      keyboardActions = KeyboardActions(
        onDone = { if (confirmEnabled) onConfirm() },
      ),
      modifier = fieldModifier,
    )
    if (supportingContent != null) {
      supportingContent()
    }
  }
}
