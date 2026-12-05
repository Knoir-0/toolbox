package dev.knoir.toolbox.ui.tools

import dev.knoir.toolbox.ui.main.Tool

import dev.knoir.toolbox.ui.theme.toolboxScreenBackground

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import dev.knoir.toolbox.ui.theme.CircleShape
import dev.knoir.toolbox.ui.theme.HorizontalHexagonShape
import dev.knoir.toolbox.ui.theme.currentHexagonIconButtons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import dev.knoir.toolbox.ui.theme.ActionButtonShape
import dev.knoir.toolbox.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.knoir.toolbox.ui.theme.FilledTonalButton
import dev.knoir.toolbox.ui.theme.FilledTonalIconToggleButton
import dev.knoir.toolbox.ui.theme.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import dev.knoir.toolbox.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import dev.knoir.toolbox.ui.theme.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import dev.knoir.toolbox.ui.theme.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import dev.knoir.toolbox.ui.theme.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.knoir.toolbox.ui.theme.ToolboxTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// =================================================================================================
// Input actions abstraction (keeps the UI previewable and decoupled from the ViewModel)
// =================================================================================================

/** All input the remote UI can emit. Implemented by [BluetoothRemoteViewModel] in production. */
interface RemoteInputActions {
  fun keyDown(keyCode: Int)
  fun keyUp()
  fun tapKey(keyCode: Int)
  fun consumerDown(key: ConsumerKey)
  fun consumerUp()
  fun typeText(text: String, backspaces: Int)
  fun moveMouse(dx: Float, dy: Float)
  fun scroll(amount: Float)
  fun mouseButton(button: Int, pressed: Boolean)
  fun mouseClick()
}

private class ViewModelRemoteActions(private val vm: BluetoothRemoteViewModel) : RemoteInputActions {
  override fun keyDown(keyCode: Int) = vm.keyDown(keyCode)
  override fun keyUp() = vm.keyUp()
  override fun tapKey(keyCode: Int) = vm.tapKey(keyCode)
  override fun consumerDown(key: ConsumerKey) = vm.consumerDown(key)
  override fun consumerUp() = vm.consumerUp()
  override fun typeText(text: String, backspaces: Int) = vm.typeText(text, backspaces)
  override fun moveMouse(dx: Float, dy: Float) = vm.moveMouse(dx, dy)
  override fun scroll(amount: Float) = vm.scroll(amount)
  override fun mouseButton(button: Int, pressed: Boolean) = vm.mouseButton(button, pressed)
  override fun mouseClick() = vm.mouseClick()
}

private object NoOpRemoteActions : RemoteInputActions {
  override fun keyDown(keyCode: Int) = Unit
  override fun keyUp() = Unit
  override fun tapKey(keyCode: Int) = Unit
  override fun consumerDown(key: ConsumerKey) = Unit
  override fun consumerUp() = Unit
  override fun typeText(text: String, backspaces: Int) = Unit
  override fun moveMouse(dx: Float, dy: Float) = Unit
  override fun scroll(amount: Float) = Unit
  override fun mouseButton(button: Int, pressed: Boolean) = Unit
  override fun mouseClick() = Unit
}

/** Runtime permissions needed for discovery, pairing and acting as a HID device. */
internal fun requiredBluetoothPermissions(): Array<String> =
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    arrayOf(
      Manifest.permission.BLUETOOTH_CONNECT,
      Manifest.permission.BLUETOOTH_SCAN,
      Manifest.permission.BLUETOOTH_ADVERTISE,
    )
  } else {
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
  }

internal fun hasAllPermissions(context: Context): Boolean =
  requiredBluetoothPermissions().all {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
  }

// =================================================================================================
// Shared Top Toolbar (matching Obd2ScannerScreen & DESIGN_LANGUAGE.md Section 5.1)
// =================================================================================================

@Composable
internal fun BluetoothToolToolbar(
  title: String,
  subtitle: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  actions: @Composable RowScope.() -> Unit = {},
) {
  Column(modifier = modifier.fillMaxWidth()) {
    ToolboxTopBar(
      title = title,
      subtext = subtitle,
      icon = icon,
      actions = actions,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
  }
}

@Composable
internal fun BluetoothConnectedToolbarActions(
  isDemo: Boolean,
  onDisconnect: () -> Unit,
  extraActions: @Composable () -> Unit = {},
) {
  Surface(
    shape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    modifier = Modifier.testTag("bt_connection_mode_pill"),
  ) {
    Text(
      text = if (isDemo) "Simulator" else "HID Active",
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }

  extraActions()

  IconButton(
    onClick = onDisconnect,
    modifier = Modifier.testTag("bt_disconnect"),
  ) {
    Icon(
      imageVector = Icons.Default.LinkOff,
      contentDescription = "Disconnect",
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

// =================================================================================================
// Entry point
// =================================================================================================

@Composable
fun BluetoothRemoteScreen(modifier: Modifier = Modifier) {
  val haptic = LocalHapticFeedback.current
  if (LocalInspectionMode.current) {
    var previewDemoConnected by remember { mutableStateOf(false) }
    Column(
      modifier = modifier
        .fillMaxSize()
        .toolboxScreenBackground(MaterialTheme.colorScheme.background)
        .testTag("bt_remote_screen"),
    ) {
      BluetoothToolToolbar(
        title = Tool.BLUETOOTH_REMOTE.title,
        subtitle = if (previewDemoConnected) {
          "Connected • Demo Remote (HID Simulator)"
        } else {
          "Select a paired device or tap + to add"
        },
        icon = Icons.Default.SettingsRemote,
        actions = {
          if (previewDemoConnected) {
            BluetoothConnectedToolbarActions(
              isDemo = true,
              onDisconnect = { previewDemoConnected = false },
            )
          }
        },
      )
      if (previewDemoConnected) {
        RemoteControlContent(
          deviceName = "Demo Remote (HID Simulator)",
          actions = NoOpRemoteActions,
          onDisconnect = { previewDemoConnected = false },
          isDemo = true,
          showToolbar = false,
          modifier = Modifier.weight(1f),
        )
      } else {
        DeviceListContent(
          state = BluetoothRemoteUiState(
            isBluetoothEnabled = true,
            isHidRegistered = true,
            devices = previewDevices,
          ),
          hasPermissions = true,
          onRequestPermissions = {},
          onEnableBluetooth = {},
          onMakeDiscoverable = {},
          onScan = {},
          onStopScan = {},
          onConnect = {},
          onCancelConnect = {},
          onDismissMessage = {},
          onStartDemo = { previewDemoConnected = true },
          showToolbar = false,
          modifier = Modifier.weight(1f),
        )
      }
    }
    return
  }

  val context = LocalContext.current
  val application = context.applicationContext as Application
  val viewModel: BluetoothRemoteViewModel = viewModel { BluetoothRemoteViewModel(application) }
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val actions = remember(viewModel) { ViewModelRemoteActions(viewModel) }

  var hasPermissions by remember { mutableStateOf(hasAllPermissions(context)) }
  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    hasPermissions = results.values.all { it } && hasAllPermissions(context)
  }
  val enableBluetoothLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
  ) { viewModel.refreshDevices() }
  val discoverableLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
  ) { }

  LaunchedEffect(hasPermissions) {
    if (hasPermissions) viewModel.start()
  }

  LifecycleResumeEffect(Unit) {
    hasPermissions = hasAllPermissions(context)
    if (hasPermissions) viewModel.refreshDevices()
    onPauseOrDispose { }
  }

  val connection = state.connection
  val connectedState = connection as? RemoteConnection.Connected

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background)
      .testTag("bt_remote_screen"),
  ) {
    BluetoothToolToolbar(
      title = Tool.BLUETOOTH_REMOTE.title,
      subtitle = if (connectedState != null) {
        "Connected • ${connectedState.device.name}"
      } else {
        "Select a paired device or tap + to add"
      },
      icon = Icons.Default.SettingsRemote,
      actions = {
        if (connectedState != null) {
          BluetoothConnectedToolbarActions(
            isDemo = connectedState.isDemo,
            onDisconnect = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              viewModel.disconnect()
            },
          )
        }
      },
    )

    AnimatedContent(
      targetState = connectedState != null,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      modifier = Modifier
        .fillMaxSize()
        .weight(1f),
      label = "remote_screen",
    ) { connected ->
      val currentConnected = state.connection as? RemoteConnection.Connected
      if (connected && currentConnected != null) {
        RemoteControlContent(
          deviceName = currentConnected.device.name,
          actions = actions,
          onDisconnect = viewModel::disconnect,
          isDemo = currentConnected.isDemo,
          showToolbar = false,
        )
      } else {
        DeviceListContent(
          state = state,
          hasPermissions = hasPermissions,
          onRequestPermissions = { permissionLauncher.launch(requiredBluetoothPermissions()) },
          onEnableBluetooth = {
            runCatching { enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
          },
          onMakeDiscoverable = {
            runCatching {
              discoverableLauncher.launch(
                Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                  .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120),
              )
            }
          },
          onScan = viewModel::startScan,
          onStopScan = viewModel::stopScan,
          onConnect = { viewModel.connect(it.address) },
          onCancelConnect = viewModel::disconnect,
          onDismissMessage = viewModel::dismissMessage,
          onStartDemo = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.startDemoMode(
              deviceName = "Demo Remote (HID Simulator)",
              kind = BtDeviceKind.TV,
            )
          },
          showToolbar = false,
        )
      }
    }
  }
}

// =================================================================================================
// Screen 1: device list
// =================================================================================================

@Composable
internal fun DeviceListContent(
  state: BluetoothRemoteUiState,
  hasPermissions: Boolean,
  onRequestPermissions: () -> Unit,
  onEnableBluetooth: () -> Unit,
  onMakeDiscoverable: () -> Unit,
  onScan: () -> Unit,
  onStopScan: () -> Unit,
  onConnect: (BtDeviceInfo) -> Unit,
  onCancelConnect: () -> Unit,
  onDismissMessage: () -> Unit,
  modifier: Modifier = Modifier,
  title: String = "Bluetooth Remote",
  icon: ImageVector = Icons.Default.SettingsRemote,
  onStartDemo: () -> Unit = {},
  demoTitle: String = if (title.contains("Gamepad", ignoreCase = true)) {
    "Demo Gamepad (HID Simulator)"
  } else {
    "Demo Remote (HID Simulator)"
  },
  demoSubtitle: String = if (title.contains("Gamepad", ignoreCase = true)) {
    "Simulated Game Console • Test 8-way D-pad, analog sticks & buttons"
  } else {
    "Simulated Smart TV • Test D-pad, media, keyboard & air mouse"
  },
  demoButtonTag: String = if (title.contains("Gamepad", ignoreCase = true)) {
    "bt_gamepad_start_demo_button"
  } else {
    "bt_remote_start_demo_button"
  },
  showToolbar: Boolean = true,
) {
  val coroutineScope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  var scanTargetExpanded by rememberSaveable { mutableStateOf(false) }
  val scanExpandAnimatable = remember { Animatable(if (scanTargetExpanded) 1f else 0f) }
  val scanFraction = scanExpandAnimatable.value.coerceIn(0f, 1f)
  val isScanExpanded = scanTargetExpanded || scanFraction > 0.5f

  fun animateScanTo(expanded: Boolean) {
    if (expanded) {
      when {
        !hasPermissions -> {
          onRequestPermissions()
          return
        }
        !state.isBluetoothEnabled -> {
          onEnableBluetooth()
          return
        }
      }
    }
    if (scanTargetExpanded != expanded) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    scanTargetExpanded = expanded
    coroutineScope.launch {
      scanExpandAnimatable.animateTo(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioNoBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
  }

  fun toggleScanPanel() {
    animateScanTo(!scanTargetExpanded)
  }

  var hasScannedOnce by remember { mutableStateOf(false) }
  LaunchedEffect(isScanExpanded) {
    if (isScanExpanded && hasPermissions && state.isBluetoothEnabled) {
      hasScannedOnce = true
      onScan()
    } else if (!isScanExpanded && hasScannedOnce) {
      onStopScan()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      if (hasScannedOnce) {
        onStopScan()
      }
    }
  }

  BackHandler(enabled = isScanExpanded) {
    animateScanTo(false)
  }

  val defaultDragRangePx = with(density) { 280.dp.toPx() }
  val collapsedHandleBottomPaddingPx = with(density) { 4.dp.toPx() }
  var maxPairedZoneHeightPx by remember { mutableFloatStateOf(0f) }
  var settledScanPanelHeightPx by remember { mutableIntStateOf(0) }
  val scanDragRangePx = when {
    maxPairedZoneHeightPx > 80f -> maxPairedZoneHeightPx + collapsedHandleBottomPaddingPx
    settledScanPanelHeightPx > 80 -> settledScanPanelHeightPx.toFloat()
    else -> defaultDragRangePx
  }
  val currentScanDragRangePx by rememberUpdatedState(scanDragRangePx)
  val targetScanPanelHeightPx = when {
    settledScanPanelHeightPx > 0 -> settledScanPanelHeightPx
    maxPairedZoneHeightPx > 0f -> (maxPairedZoneHeightPx + collapsedHandleBottomPaddingPx).roundToInt()
    else -> 0
  }

  val connecting = state.connection as? RemoteConnection.Connecting
  val paired = state.devices.filter { it.isBonded }
  val nearby = state.devices.filterNot { it.isBonded }

  val showPairedZone = scanFraction < 0.999f
  val showScanPanel = scanFraction > 0.001f
  val pairedWeight = (1f - scanFraction).coerceAtLeast(0.0001f)
  val scanWeight = scanFraction.coerceAtLeast(0.0001f)
  val targetPairedHeightPx = maxPairedZoneHeightPx.roundToInt()

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background),
  ) {
    if (showToolbar) {
      BluetoothToolToolbar(
        title = title,
        subtitle = "Select a paired device or pull up to scan",
        icon = icon,
      )
    }

    // 1. Upper Flexible Zone: Paired Devices + Offline Simulator
    if (showPairedZone) {
      val pairedVisibilityFraction = (1f - scanFraction).coerceIn(0f, 1f)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(pairedWeight)
          .onSizeChanged { size ->
            if (scanFraction <= 0.001f && size.height > 0) {
              maxPairedZoneHeightPx = size.height.toFloat()
            }
          }
          .clipToBounds()
          .graphicsLayer {
            alpha = (1f - scanFraction * 1.15f).coerceIn(0f, 1f)
            val collapseScale = 0.96f + 0.04f * pairedVisibilityFraction
            scaleX = collapseScale
            scaleY = collapseScale
          }
          .layout { measurable, constraints ->
            val hasBoundedHeight = constraints.hasBoundedHeight
            val boxHeight = if (hasBoundedHeight) constraints.maxHeight else 0
            val desiredHeight = if (hasBoundedHeight && targetPairedHeightPx > 0 && scanFraction > 0.001f) {
              targetPairedHeightPx.coerceAtLeast(boxHeight)
            } else {
              boxHeight
            }
            val childConstraints = if (hasBoundedHeight) {
              constraints.copy(
                minHeight = desiredHeight.coerceAtLeast(0),
                maxHeight = desiredHeight.coerceAtLeast(0),
              )
            } else {
              constraints
            }
            val placeable = measurable.measure(childConstraints)
            val layoutHeight = if (hasBoundedHeight) boxHeight else placeable.height
            layout(placeable.width, layoutHeight) {
              placeable.placeRelative(0, 0)
            }
          },
      ) {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .testTag("bt_device_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val hasDeviceError = state.message != null &&
            state.messageDeviceAddress != null &&
            paired.any { it.address == state.messageDeviceAddress }
          if (state.message != null && !hasDeviceError) {
            item {
              MessageCard(message = state.message, onDismiss = onDismissMessage)
            }
          }

          when {
            state.support == BluetoothSupport.API_TOO_OLD -> item {
              StatusCard(
                icon = Icons.Default.BluetoothDisabled,
                title = "Android 9 or newer required",
                body = "Acting as a Bluetooth HID device requires Android 9 (Pie) or newer. You can still test the controls using the offline simulator below.",
              )
            }

            state.support == BluetoothSupport.NO_ADAPTER -> item {
              StatusCard(
                icon = Icons.Default.BluetoothDisabled,
                title = "Bluetooth unavailable",
                body = "This device doesn't have a Bluetooth adapter. You can still test the controls using the offline simulator below.",
              )
            }

            !hasPermissions -> item {
              StatusCard(
                icon = Icons.Default.Bluetooth,
                title = "Allow Nearby devices",
                body = "Bluetooth permission is needed to find, pair with and control your TV or console.",
                actionLabel = "Grant permission",
                onAction = onRequestPermissions,
              )
            }

            !state.isBluetoothEnabled -> item {
              StatusCard(
                icon = Icons.Default.BluetoothDisabled,
                title = "Bluetooth is off",
                body = "Turn on Bluetooth to connect to a TV or console.",
                actionLabel = "Turn on",
                onAction = onEnableBluetooth,
              )
            }

            else -> {
              val isConnectingPaired = connecting != null && paired.any { it.address == connecting.device.address }
              if (connecting != null && !isConnectingPaired) {
                item {
                  ConnectingCard(connecting = connecting, onCancel = onCancelConnect)
                }
              }

              item {
                Text(
                  text = "Paired devices",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
              }

              if (paired.isEmpty()) {
                item {
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 4.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .size(56.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = Icons.Default.Tv,
                          contentDescription = null,
                          modifier = Modifier.size(28.dp),
                          tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                      }
                      Text(
                        text = "No paired devices",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = "Pull up Scan Devices below or tap + to scan for and connect an Android TV or media device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
              } else {
                items(paired, key = { "paired_${it.address}" }) { device ->
                  DeviceRow(
                    device = device,
                    connecting = if (connecting?.device?.address == device.address) connecting else null,
                    errorMessage = if (state.messageDeviceAddress == device.address) state.message else null,
                    enabled = connecting == null,
                    onClick = { onConnect(device) },
                    onCancelConnect = onCancelConnect,
                    onDismissError = onDismissMessage,
                  )
                }
              }
            }
          }

          // Offline Demo Simulator item (matching Obd2ScannerScreen's Demo Vehicle)
          item {
            Text(
              text = "Offline simulator",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(top = 12.dp, start = 4.dp),
            )
          }

          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag(demoButtonTag),
            ) {
              ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable(enabled = connecting == null, onClick = onStartDemo),
                leadingContent = {
                  Box(
                    modifier = Modifier
                      .size(40.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                },
                headlineContent = {
                  Text(demoTitle, fontWeight = FontWeight.Medium)
                },
                supportingContent = {
                  Text(
                    text = demoSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                  )
                },
                trailingContent = {
                  Icon(Icons.Default.ChevronRight, contentDescription = "Start $demoTitle")
                },
              )
            }
          }
        }

        // Single + button at the bottom right (expands the pull-up scanner panel)
        if (!isScanExpanded) {
          FloatingActionButton(
            onClick = { animateScanTo(true) },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(end = 16.dp, bottom = 12.dp)
              .testTag("bt_add_device_fab"),
          ) {
            Icon(Icons.Default.Add, contentDescription = "Add device", modifier = Modifier.size(28.dp))
          }
        }
      }
    }

    // 2. Integrated Nearby Device Scanner Grab-Handle Bar
    val scanArrowRotation by animateFloatAsState(
      targetValue = if (isScanExpanded) 180f else 0f,
      label = "BtScanChevronRotation",
    )
    var scanHandleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(
          start = 16.dp,
          end = 16.dp,
          bottom = ((1f - scanFraction) * 4f).dp,
        )
        .onGloballyPositioned { scanHandleCoords = it }
        .pointerInput(hasPermissions, state.isBluetoothEnabled) {
          if (hasPermissions && state.isBluetoothEnabled) {
            var dragStartFraction = 0f
            var dragStartRootY = 0f
            var totalRootDragY = 0f
            var lastStepRootDeltaY = 0f
            detectVerticalDragGestures(
              onDragStart = { startOffset ->
                dragStartFraction = scanExpandAnimatable.value
                dragStartRootY = scanHandleCoords?.localToRoot(startOffset)?.y ?: startOffset.y
                totalRootDragY = 0f
                lastStepRootDeltaY = 0f
                coroutineScope.launch {
                  scanExpandAnimatable.stop()
                }
              },
              onVerticalDrag = { change, dragAmount ->
                change.consume()
                val currentRootY = scanHandleCoords?.localToRoot(change.position)?.y
                val newTotalRootDragY = if (currentRootY != null) {
                  currentRootY - dragStartRootY
                } else {
                  totalRootDragY + dragAmount
                }
                val stepDelta = newTotalRootDragY - totalRootDragY
                if (abs(stepDelta) > 0.5f) {
                  lastStepRootDeltaY = stepDelta
                }
                totalRootDragY = newTotalRootDragY
                val rangePx = currentScanDragRangePx.coerceAtLeast(1f)
                val nextFraction = (dragStartFraction - (totalRootDragY / rangePx)).coerceIn(0f, 1f)
                coroutineScope.launch {
                  scanExpandAnimatable.snapTo(nextFraction)
                }
              },
              onDragEnd = {
                val cur = scanExpandAnimatable.value
                val shouldExpand = when {
                  lastStepRootDeltaY < -6f || (totalRootDragY < -24f && lastStepRootDeltaY <= 0f) -> true
                  lastStepRootDeltaY > 6f || (totalRootDragY > 24f && lastStepRootDeltaY >= 0f) -> false
                  else -> cur >= 0.5f
                }
                animateScanTo(shouldExpand)
              },
              onDragCancel = {
                animateScanTo(scanExpandAnimatable.value >= 0.5f)
              },
            )
          }
        }
        .pointerInput(hasPermissions, state.isBluetoothEnabled) {
          detectTapGestures(onTap = { toggleScanPanel() })
        }
        .semantics {
          contentDescription = if (isScanExpanded) {
            "Collapse device scanner"
          } else {
            "Expand device scanner"
          }
          onClick {
            toggleScanPanel()
            true
          }
        }
        .testTag("bt_scan_panel_toggle"),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 8.dp)
          .heightIn(min = 22.dp),
        contentAlignment = Alignment.Center,
      ) {
        Row(
          modifier = Modifier.align(Alignment.CenterStart),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Bluetooth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Scan Devices",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Box(
          modifier = Modifier
            .align(Alignment.Center)
            .width(36.dp)
            .height(4.dp)
            .background(
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
              shape = CircleShape,
            )
            .testTag("bt_scan_drag_handle"),
        )

        Row(
          modifier = Modifier.align(Alignment.CenterEnd),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = if (state.isScanning) {
              "Scanning…"
            } else {
              "${nearby.size} nearby"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 120.dp),
          )
          Icon(
            imageVector = Icons.Default.KeyboardArrowUp,
            contentDescription = "Toggle device scanner",
            modifier = Modifier
              .size(18.dp)
              .rotate(scanArrowRotation),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 3. Lower Flexible Zone: Integrated Slide-Up Nearby Device Scanner Panel
    if (showScanPanel) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(scanWeight)
          .onSizeChanged { size ->
            if (scanFraction >= 0.999f && size.height > 0) {
              settledScanPanelHeightPx = size.height
            }
          }
          .clipToBounds()
          .graphicsLayer {
            alpha = (scanFraction * 1.35f).coerceIn(0f, 1f)
          }
          .layout { measurable, constraints ->
            val hasBoundedHeight = constraints.hasBoundedHeight
            val boxHeight = if (hasBoundedHeight) constraints.maxHeight else 0
            val desiredHeight = if (hasBoundedHeight && targetScanPanelHeightPx > 0 && scanFraction < 0.999f) {
              targetScanPanelHeightPx.coerceAtLeast(boxHeight)
            } else {
              boxHeight
            }
            val childConstraints = if (hasBoundedHeight) {
              constraints.copy(
                minHeight = desiredHeight.coerceAtLeast(0),
                maxHeight = desiredHeight.coerceAtLeast(0),
              )
            } else {
              constraints
            }
            val placeable = measurable.measure(childConstraints)
            val layoutHeight = if (hasBoundedHeight) boxHeight else placeable.height
            layout(placeable.width, layoutHeight) {
              placeable.placeRelative(0, 0)
            }
          },
      ) {
        ScanDevicePanelContent(
          state = state,
          nearbyDevices = nearby,
          connecting = connecting,
          onScan = onScan,
          onStopScan = onStopScan,
          onMakeDiscoverable = onMakeDiscoverable,
          onConnect = { device ->
            onConnect(device)
            animateScanTo(false)
          },
          onCancelConnect = onCancelConnect,
          onDismissMessage = onDismissMessage,
          onDismiss = {
            animateScanTo(false)
          },
        )
      }
    }
  }
}

@Composable
private fun ScanDevicePanelContent(
  state: BluetoothRemoteUiState,
  nearbyDevices: List<BtDeviceInfo>,
  connecting: RemoteConnection.Connecting?,
  onScan: () -> Unit,
  onStopScan: () -> Unit,
  onMakeDiscoverable: () -> Unit,
  onConnect: (BtDeviceInfo) -> Unit,
  onCancelConnect: () -> Unit,
  onDismissMessage: () -> Unit,
  onDismiss: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .testTag("bt_scan_panel"),
  ) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Add new device",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Make sure your TV or accessory is in pairing mode",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (state.isScanning) {
            OutlinedButton(
              onClick = onStopScan,
              modifier = Modifier.weight(1f),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              Spacer(Modifier.width(8.dp))
              Text("Stop")
            }
          } else {
            Button(
              onClick = onScan,
              modifier = Modifier
                .weight(1f)
                .testTag("bt_scan_button"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Scan again")
            }
          }
          FilledTonalButton(
            onClick = onMakeDiscoverable,
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Discoverable")
          }
        }
      }

      item { PairingTipCard() }

      val isConnectingNearby = connecting != null && nearbyDevices.any { it.address == connecting.device.address }
      if (connecting != null && !isConnectingNearby) {
        item {
          ConnectingCard(connecting = connecting, onCancel = onCancelConnect)
        }
      }

      item {
        Text(
          text = "Nearby devices",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 4.dp, start = 4.dp),
        )
      }

      if (nearbyDevices.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (state.isScanning) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.height(4.dp))
                Text(
                  "Searching for nearby Bluetooth devices…",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else {
                Icon(
                  Icons.Default.Devices,
                  contentDescription = null,
                  modifier = Modifier.size(36.dp),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  "No nearby devices found",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      } else {
        items(nearbyDevices, key = { "modal_nearby_${it.address}" }) { device ->
          DeviceRow(
            device = device,
            connecting = if (connecting?.device?.address == device.address) connecting else null,
            errorMessage = if (state.messageDeviceAddress == device.address) state.message else null,
            enabled = connecting == null,
            onClick = { onConnect(device) },
            onCancelConnect = onCancelConnect,
            onDismissError = onDismissMessage,
          )
        }
      }
    }
  }
}

@Composable
private fun DeviceRow(
  device: BtDeviceInfo,
  connecting: RemoteConnection.Connecting? = null,
  errorMessage: String? = null,
  enabled: Boolean = true,
  onClick: () -> Unit = {},
  onCancelConnect: () -> Unit = {},
  onDismissError: () -> Unit = {},
) {
  val isConnecting = connecting != null
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = when {
        errorMessage != null -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
        isConnecting -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
      },
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("bt_device_${device.address}"),
  ) {
    Column {
      ListItem(
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = if (connecting != null || errorMessage != null) 0.dp else 16.dp, bottomEnd = if (connecting != null || errorMessage != null) 0.dp else 16.dp))
          .clickable(enabled = enabled && !isConnecting, onClick = onClick),
        leadingContent = {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(
                if (device.kind == BtDeviceKind.TV) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = device.kind.icon(),
              contentDescription = null,
              tint = if (device.kind == BtDeviceKind.TV) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        headlineContent = { Text(device.name, fontWeight = FontWeight.Medium) },
        supportingContent = {
          val parts = buildList {
            add(if (device.isBonded) "Paired" else "Not paired")
            device.rssi?.let { add(signalLabel(it)) }
            add(device.address)
          }
          Text(parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
        },
        trailingContent = {
          if (isConnecting) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Default.ChevronRight, contentDescription = "Connect")
          }
        },
      )

      if (connecting != null) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          Spacer(Modifier.width(12.dp))
          Column(Modifier.weight(1f)) {
            Text(
              text = if (connecting.pairing) "Pairing with ${connecting.device.name}…" else "Connecting to ${connecting.device.name}…",
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = if (connecting.pairing) "Accept the pairing request on both devices." else "This can take a few seconds.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          TextButton(onClick = onCancelConnect) {
            Text("Cancel")
          }
        }
      }

      if (errorMessage != null) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onDismissError) {
            Icon(
              Icons.Default.Close,
              contentDescription = "Dismiss",
              tint = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ConnectingCard(connecting: RemoteConnection.Connecting, onCancel: () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
      Spacer(Modifier.width(16.dp))
      Column(Modifier.weight(1f)) {
        Text(
          if (connecting.pairing) "Pairing with ${connecting.device.name}…" else "Connecting to ${connecting.device.name}…",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          if (connecting.pairing) "Accept the pairing request on both devices." else "This can take a few seconds.",
          style = MaterialTheme.typography.bodySmall,
        )
      }
      TextButton(onClick = onCancel) { Text("Cancel") }
    }
  }
}

@Composable
private fun PairingTipCard() {
  var expanded by rememberSaveable { mutableStateOf(false) }
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    modifier = Modifier
      .fillMaxWidth()
      .clip(CardDefaults.shape)
      .clickable { expanded = !expanded },
  ) {
    Column(Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text("Connecting to a TV for the first time?", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Icon(
          if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
          contentDescription = if (expanded) "Collapse" else "Expand",
        )
      }
      AnimatedVisibility(visible = expanded) {
        Text(
          text = "1. Tap Discoverable so the TV can see this phone.\n" +
            "2. On the TV, open Settings → Remotes & Accessories → Pair remote or accessory.\n" +
            "3. Select this phone and confirm the pairing code.\n\n" +
            "The remote opens automatically once the TV connects. Next time, just tap the TV in Paired devices.",
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(top = 8.dp),
        )
      }
    }
  }
}

@Composable
private fun StatusCard(
  icon: ImageVector,
  title: String,
  body: String,
  actionLabel: String? = null,
  onAction: () -> Unit = {},
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      }
      Spacer(Modifier.height(6.dp))
      Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (actionLabel != null) {
        Spacer(Modifier.height(12.dp))
        Button(onClick = onAction) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
private fun MessageCard(message: String, onDismiss: () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.weight(1f),
      )
      IconButton(onClick = onDismiss) {
        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = MaterialTheme.colorScheme.onErrorContainer)
      }
    }
  }
}

private fun BtDeviceKind.icon(): ImageVector = when (this) {
  BtDeviceKind.TV -> Icons.Default.Tv
  BtDeviceKind.COMPUTER -> Icons.Default.Computer
  BtDeviceKind.PHONE -> Icons.Default.PhoneAndroid
  BtDeviceKind.AUDIO -> Icons.Default.Headphones
  BtDeviceKind.OTHER -> Icons.Default.Devices
}

private fun signalLabel(rssi: Int): String = when {
  rssi >= -60 -> "Strong signal"
  rssi >= -75 -> "Good signal"
  else -> "Weak signal"
}

// =================================================================================================
// Screen 2: remote control
// =================================================================================================

private enum class PointerMode { TOUCHPAD, GYRO }

@Composable
internal fun RemoteControlContent(
  deviceName: String,
  actions: RemoteInputActions,
  onDisconnect: () -> Unit,
  modifier: Modifier = Modifier,
  isDemo: Boolean = false,
  showToolbar: Boolean = true,
) {
  var keyboardOpen by rememberSaveable { mutableStateOf(false) }
  var mouseMode by rememberSaveable { mutableStateOf(false) }

  BackHandler {
    when {
      keyboardOpen -> keyboardOpen = false
      mouseMode -> mouseMode = false
      else -> onDisconnect()
    }
  }

  // Keep the display awake while the remote is in use.
  if (!LocalInspectionMode.current) {
    val view = LocalView.current
    DisposableEffect(view) {
      view.keepScreenOn = true
      onDispose { view.keepScreenOn = false }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .toolboxScreenBackground(MaterialTheme.colorScheme.background),
  ) {
    if (showToolbar) {
      BluetoothToolToolbar(
        title = Tool.BLUETOOTH_REMOTE.title,
        subtitle = "Connected • $deviceName",
        icon = Icons.Default.SettingsRemote,
        actions = {
          BluetoothConnectedToolbarActions(
            isDemo = isDemo,
            onDisconnect = onDisconnect,
          )
        },
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .weight(1f)
        .verticalScroll(rememberScrollState(), enabled = !mouseMode)
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .testTag("bt_remote_view"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // ---- Top row: power / keyboard / mouse ----
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ConsumerButton(
          key = ConsumerKey.POWER,
          icon = Icons.Default.PowerSettingsNew,
          label = "Power",
          actions = actions,
          containerColor = MaterialTheme.colorScheme.errorContainer,
          contentColor = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.testTag("bt_power"),
        )
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalIconToggleButton(
          checked = keyboardOpen,
          onCheckedChange = { keyboardOpen = it },
          modifier = Modifier
            .size(56.dp)
            .testTag("bt_keyboard_toggle"),
        ) {
          Icon(Icons.Default.Keyboard, contentDescription = "Keyboard")
        }
        FilledTonalIconToggleButton(
          checked = mouseMode,
          onCheckedChange = { mouseMode = it },
          modifier = Modifier
            .size(56.dp)
            .testTag("bt_mouse_toggle"),
        ) {
          Icon(Icons.Default.Mouse, contentDescription = "Mouse cursor")
        }
      }
    }

    AnimatedVisibility(visible = keyboardOpen) {
      KeyboardPanel(actions = actions, onClose = { keyboardOpen = false })
    }

    // ---- Main control surface ----
    AnimatedContent(
      targetState = mouseMode,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "remote_main_surface",
    ) { mouse ->
      if (mouse) {
        MousePanel(actions = actions)
      } else {
        DPad(actions = actions)
      }
    }

    // ---- Navigation row ----
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ConsumerButton(
        key = ConsumerKey.BACK,
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        label = "Back",
        actions = actions,
        size = 64.dp,
        modifier = Modifier.testTag("bt_nav_back"),
      )
      ConsumerButton(
        key = ConsumerKey.HOME,
        icon = Icons.Default.Home,
        label = "Home",
        actions = actions,
        size = 64.dp,
        modifier = Modifier.testTag("bt_nav_home"),
      )
      ConsumerButton(
        key = ConsumerKey.MENU,
        icon = Icons.Default.Menu,
        label = "Menu",
        actions = actions,
        size = 64.dp,
        modifier = Modifier.testTag("bt_nav_menu"),
      )
    }

    // ---- Media bar (rewind, play/pause, fast forward) ----
    MediaBar(actions = actions)

    // ---- Volume bar (volume down, mute, volume up) ----
    VolumeBar(actions = actions)
    Spacer(Modifier.height(8.dp))
    }
  }
}

// ---- D-pad ----

internal fun dpadKeyForOffset(offset: Offset, sizePx: Float): ConsumerKey? {
  val cx = sizePx / 2f
  val cy = sizePx / 2f
  val dx = offset.x - cx
  val dy = offset.y - cy
  val dist = sqrt(dx * dx + dy * dy)
  val radius = sizePx / 2f
  if (dist > radius) return null

  // 96dp out of 248dp is ~0.387 ratio of diameter (or 48dp radius)
  val centerRadius = radius * (96f / 248f)
  if (dist <= centerRadius) {
    return ConsumerKey.DPAD_CENTER
  }

  return if (abs(dx) <= abs(dy)) {
    if (dy < 0f) ConsumerKey.DPAD_UP else ConsumerKey.DPAD_DOWN
  } else {
    if (dx < 0f) ConsumerKey.DPAD_LEFT else ConsumerKey.DPAD_RIGHT
  }
}

@Composable
private fun DPad(actions: RemoteInputActions, modifier: Modifier = Modifier) {
  val ringColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val haptics = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  val currentActions by rememberUpdatedState(actions)
  var activeKey by remember { mutableStateOf<ConsumerKey?>(null) }
  val heldKeyRef = remember { arrayOfNulls<ConsumerKey>(1) }

  DisposableEffect(Unit) {
    onDispose {
      if (heldKeyRef[0] != null) {
        heldKeyRef[0] = null
        currentActions.consumerUp()
      }
    }
  }

  Box(
    modifier = modifier
      .size(248.dp)
      .clip(CircleShape)
      .background(ringColor)
      .testTag("bt_dpad")
      .pointerInput(Unit) {
        var delayedReleaseJob: Job? = null
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          down.consume()
          delayedReleaseJob?.cancel()
          delayedReleaseJob = null
          val sizePx = size.width.toFloat()
          val initialKey = dpadKeyForOffset(down.position, sizePx)
          if (initialKey != null) {
            if (heldKeyRef[0] != null) {
              heldKeyRef[0] = null
              currentActions.consumerUp()
            }
            var currentKey: ConsumerKey? = initialKey
            heldKeyRef[0] = initialKey
            activeKey = initialKey
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
            currentActions.consumerDown(initialKey)
            val pressStartTime = System.currentTimeMillis()
            var isRepeating = false

            fun startRepeatIfDirectional(key: ConsumerKey) =
              if (key != ConsumerKey.DPAD_CENTER) {
                coroutineScope.launch {
                  delay(350L)
                  isRepeating = true
                  while (isActive) {
                    heldKeyRef[0] = null
                    currentActions.consumerUp()
                    delay(30L)
                    if (!isActive) break
                    heldKeyRef[0] = key
                    currentActions.consumerDown(key)
                    haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    delay(100L)
                  }
                }
              } else {
                null
              }

            var repeatJob: Job? = null
            var completedNormally = false
            try {
              repeatJob = startRepeatIfDirectional(initialKey)

              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  change.consume()
                  break
                }
                change.consume()
                val newKey = dpadKeyForOffset(change.position, sizePx)
                if (newKey != currentKey) {
                  repeatJob?.cancel()
                  repeatJob = null
                  if (heldKeyRef[0] != null) {
                    heldKeyRef[0] = null
                    currentActions.consumerUp()
                  }
                  currentKey = newKey
                  activeKey = newKey
                  if (newKey != null) {
                    haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    heldKeyRef[0] = newKey
                    currentActions.consumerDown(newKey)
                    repeatJob = startRepeatIfDirectional(newKey)
                  }
                }
              }
              completedNormally = true
            } finally {
              repeatJob?.cancel()
              if (currentKey != null && heldKeyRef[0] != null) {
                val elapsed = System.currentTimeMillis() - pressStartTime
                if (completedNormally && !isRepeating && elapsed < 45L && coroutineScope.isActive) {
                  // No try/finally: a new gesture releases heldKeyRef synchronously after cancelling
                  // this job, and DisposableEffect releases on dispose. A finally block would run
                  // after the next press and release the newly held key.
                  delayedReleaseJob = coroutineScope.launch {
                    delay(45L - elapsed)
                    activeKey = null
                    if (heldKeyRef[0] != null) {
                      heldKeyRef[0] = null
                      currentActions.consumerUp()
                    }
                  }
                } else {
                  activeKey = null
                  heldKeyRef[0] = null
                  currentActions.consumerUp()
                }
              } else {
                activeKey = null
              }
            }
          }
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    DPadArrow(
      icon = Icons.Default.KeyboardArrowUp,
      label = "Up",
      key = ConsumerKey.DPAD_UP,
      isPressed = activeKey == ConsumerKey.DPAD_UP,
      actions = actions,
      alignment = Alignment.TopCenter,
      tag = "bt_dpad_up",
    )
    DPadArrow(
      icon = Icons.Default.KeyboardArrowDown,
      label = "Down",
      key = ConsumerKey.DPAD_DOWN,
      isPressed = activeKey == ConsumerKey.DPAD_DOWN,
      actions = actions,
      alignment = Alignment.BottomCenter,
      tag = "bt_dpad_down",
    )
    DPadArrow(
      icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
      label = "Left",
      key = ConsumerKey.DPAD_LEFT,
      isPressed = activeKey == ConsumerKey.DPAD_LEFT,
      actions = actions,
      alignment = Alignment.CenterStart,
      tag = "bt_dpad_left",
    )
    DPadArrow(
      icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      label = "Right",
      key = ConsumerKey.DPAD_RIGHT,
      isPressed = activeKey == ConsumerKey.DPAD_RIGHT,
      actions = actions,
      alignment = Alignment.CenterEnd,
      tag = "bt_dpad_right",
    )
    DPadCenterButton(
      isPressed = activeKey == ConsumerKey.DPAD_CENTER,
      actions = actions,
    )
  }
}

@Composable
private fun BoxScope.DPadArrow(
  icon: ImageVector,
  label: String,
  key: ConsumerKey,
  isPressed: Boolean,
  actions: RemoteInputActions,
  alignment: Alignment,
  tag: String,
) {
  val contentColor = MaterialTheme.colorScheme.onSurface
  val pressedOverlay = contentColor.copy(alpha = 0.16f)
  Box(
    modifier = Modifier
      .align(alignment)
      .padding(4.dp)
      .size(72.dp)
      .clip(CircleShape)
      .background(if (isPressed) pressedOverlay else Color.Transparent)
      .semantics {
        role = Role.Button
        contentDescription = label
        onClick {
          actions.consumerDown(key)
          actions.consumerUp()
          true
        }
      }
      .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = contentColor,
      modifier = Modifier.size(40.dp),
    )
  }
}

@Composable
private fun DPadCenterButton(
  isPressed: Boolean,
  actions: RemoteInputActions,
) {
  val containerColor = MaterialTheme.colorScheme.primaryContainer
  val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
  val pressedOverlay = contentColor.copy(alpha = 0.16f)
  Box(
    modifier = Modifier
      .size(96.dp)
      .clip(CircleShape)
      .background(containerColor)
      .semantics {
        role = Role.Button
        contentDescription = "OK"
        onClick {
          actions.consumerDown(ConsumerKey.DPAD_CENTER)
          actions.consumerUp()
          true
        }
      }
      .testTag("bt_dpad_ok"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(if (isPressed) pressedOverlay else Color.Transparent),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .size(20.dp)
          .clip(CircleShape)
          .background(contentColor),
      )
    }
  }
}

// ---- Media bar ----

@Composable
private fun MediaBar(
  actions: RemoteInputActions,
  modifier: Modifier = Modifier,
) {
  val barShape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(32.dp)
  Surface(
    shape = barShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = modifier.testTag("bt_media_bar"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      PressableButton(
        onPress = { actions.consumerDown(ConsumerKey.REWIND) },
        onRelease = { actions.consumerUp() },
        contentDescription = "Rewind",
        size = 64.dp,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        repeatOnHold = true,
        modifier = Modifier.testTag("bt_media_rewind"),
      ) {
        Icon(Icons.Default.FastRewind, contentDescription = null)
      }
      PressableButton(
        onPress = { actions.consumerDown(ConsumerKey.PLAY_PAUSE) },
        onRelease = { actions.consumerUp() },
        contentDescription = "Play/Pause",
        size = 64.dp,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("bt_media_play_pause"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
          Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(20.dp))
        }
      }
      PressableButton(
        onPress = { actions.consumerDown(ConsumerKey.FAST_FORWARD) },
        onRelease = { actions.consumerUp() },
        contentDescription = "Fast forward",
        size = 64.dp,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        repeatOnHold = true,
        modifier = Modifier.testTag("bt_media_fast_forward"),
      ) {
        Icon(Icons.Default.FastForward, contentDescription = null)
      }
    }
  }
}

// ---- Volume bar ----

@Composable
private fun VolumeBar(
  actions: RemoteInputActions,
  modifier: Modifier = Modifier,
) {
  val barShape = if (currentHexagonIconButtons()) HorizontalHexagonShape else RoundedCornerShape(32.dp)
  Surface(
    shape = barShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = modifier.testTag("bt_volume_bar"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      PressableButton(
        onPress = { actions.consumerDown(ConsumerKey.VOLUME_DOWN) },
        onRelease = { actions.consumerUp() },
        contentDescription = "Volume down",
        size = 64.dp,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        repeatOnHold = true,
        modifier = Modifier.testTag("bt_volume_down"),
      ) {
        Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = null)
      }
      PressableButton(
        onPress = { actions.consumerDown(ConsumerKey.MUTE) },
        onRelease = { actions.consumerUp() },
        contentDescription = "Mute",
        size = 64.dp,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("bt_volume_mute"),
      ) {
        Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null)
      }
      PressableButton(
        onPress = { actions.consumerDown(ConsumerKey.VOLUME_UP) },
        onRelease = { actions.consumerUp() },
        contentDescription = "Volume up",
        size = 64.dp,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        repeatOnHold = true,
        modifier = Modifier.testTag("bt_volume_up"),
      ) {
        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
      }
    }
  }
}

// ---- Keyboard ----

@Composable
private fun KeyboardPanel(actions: RemoteInputActions, onClose: () -> Unit) {
  var value by remember { mutableStateOf(TextFieldValue("")) }
  val focusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
    keyboardController?.show()
  }

  Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = value,
      onValueChange = { newValue ->
        val filteredText = buildString(newValue.text.length) {
          for (ch in newValue.text) {
            if (HidKeyMap.strokeFor(ch) != null) append(ch)
          }
        }
        val clampedSelEnd = newValue.selection.end.coerceIn(0, newValue.text.length)
        val filteredCursor = newValue.text.take(clampedSelEnd).count { HidKeyMap.strokeFor(it) != null }
        val (backspaces, added) = HidKeyMap.diff(value.text, filteredText)
        if (backspaces > 0 || added.isNotEmpty()) {
          actions.typeText(added, backspaces)
        }
        value = TextFieldValue(
          text = filteredText,
          selection = androidx.compose.ui.text.TextRange(filteredCursor),
        )
      },
      label = { Text("Type on TV") },
      placeholder = { Text("Text is sent as you type") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Text,
        imeAction = ImeAction.Send,
      ),
      keyboardActions = KeyboardActions(
        onSend = {
          actions.tapKey(HidKey.ENTER)
          value = TextFieldValue("")
        },
      ),
      trailingIcon = {
        IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close keyboard") }
      },
      modifier = Modifier
        .fillMaxWidth()
        .focusRequester(focusRequester)
        .testTag("bt_keyboard_field"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedButton(
        onClick = {
          // Delete on the TV; mirror it locally so live-typing diffs stay in sync.
          actions.tapKey(HidKey.BACKSPACE)
          if (value.text.isNotEmpty()) {
            val trimmed = value.text.dropLast(1)
            value = TextFieldValue(trimmed, selection = androidx.compose.ui.text.TextRange(trimmed.length))
          }
        },
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Delete")
      }
      OutlinedButton(
        onClick = { value = TextFieldValue("") },
        modifier = Modifier.weight(1f),
      ) { Text("Clear field") }
      Button(
        onClick = {
          actions.tapKey(HidKey.ENTER)
          value = TextFieldValue("")
        },
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.AutoMirrored.Filled.KeyboardReturn, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Enter")
      }
    }
  }
}

// ---- Mouse ----

@Composable
private fun MousePanel(actions: RemoteInputActions, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val isPreview = LocalInspectionMode.current
  val hasGyro = remember {
    !isPreview && (context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)
      ?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
  }
  var pointerMode by rememberSaveable { mutableStateOf(if (hasGyro) PointerMode.GYRO else PointerMode.TOUCHPAD) }
  var sensitivity by rememberSaveable { mutableFloatStateOf(1f) }
  var gyroPaused by rememberSaveable { mutableStateOf(false) }

  if (pointerMode == PointerMode.GYRO && hasGyro && !gyroPaused) {
    GyroPointerEffect(sensitivity = sensitivity, onMove = actions::moveMouse)
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
      SegmentedButton(
        selected = pointerMode == PointerMode.TOUCHPAD,
        onClick = { pointerMode = PointerMode.TOUCHPAD },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        icon = { Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp)) },
      ) { Text("Touchpad") }
      SegmentedButton(
        selected = pointerMode == PointerMode.GYRO,
        onClick = { pointerMode = PointerMode.GYRO },
        enabled = hasGyro,
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        icon = { Icon(Icons.Default.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp)) },
      ) { Text(if (hasGyro) "Gyroscope" else "No gyroscope") }
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(240.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TrackSurface(
        pointerMode = pointerMode,
        gyroPaused = gyroPaused,
        sensitivity = sensitivity,
        actions = actions,
        modifier = Modifier.weight(1f),
      )
      ScrollStrip(actions = actions)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      MouseClickButton(
        label = "Click",
        actions = actions,
        modifier = Modifier.weight(2f),
      )
      if (pointerMode == PointerMode.GYRO) {
        FilledTonalIconToggleButton(
          checked = gyroPaused,
          onCheckedChange = { gyroPaused = it },
          modifier = Modifier.size(56.dp),
        ) {
          Icon(
            if (gyroPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
            contentDescription = if (gyroPaused) "Resume pointer" else "Pause pointer",
          )
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      Text("Speed", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(48.dp))
      SlimDotSlider(
        value = sensitivity,
        onValueChange = { sensitivity = it },
        valueRange = 0.3f..3f,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun TrackSurface(
  pointerMode: PointerMode,
  gyroPaused: Boolean,
  sensitivity: Float,
  actions: RemoteInputActions,
  modifier: Modifier = Modifier,
) {
  val currentSensitivity by rememberUpdatedState(sensitivity)
  val haptics = LocalHapticFeedback.current
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    modifier = modifier
      .fillMaxHeight()
      .testTag("bt_touchpad")
      .pointerInput(pointerMode) {
        detectTapGestures(
          onTap = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            actions.mouseClick()
          },
        )
      }
      .pointerInput(pointerMode) {
        if (pointerMode == PointerMode.TOUCHPAD) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            actions.moveMouse(
              dragAmount.x * TOUCHPAD_SPEED * currentSensitivity,
              dragAmount.y * TOUCHPAD_SPEED * currentSensitivity,
            )
          }
        }
      },
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(16.dp),
    ) {
      Icon(
        if (pointerMode == PointerMode.GYRO) Icons.Default.ScreenRotation else Icons.Default.TouchApp,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(36.dp),
      )
      Spacer(Modifier.height(8.dp))
      Text(
        text = when {
          pointerMode == PointerMode.TOUCHPAD -> "Drag to move the cursor\nTap to click"
          gyroPaused -> "Pointer paused\nTap to click"
          else -> "Point your phone at the TV and move it to steer the cursor\nTap here to click"
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun ScrollStrip(actions: RemoteInputActions) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier
      .width(48.dp)
      .fillMaxHeight()
      .semantics { contentDescription = "Scroll" }
      .pointerInput(Unit) {
        detectVerticalDragGestures { change, dragAmount ->
          change.consume()
          // Dragging down scrolls content down (wheel negative), like a laptop touchpad.
          actions.scroll(-dragAmount / SCROLL_PX_PER_STEP)
        }
      },
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.padding(vertical = 12.dp),
    ) {
      Icon(Icons.Default.KeyboardArrowUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("SCROLL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun MouseClickButton(label: String, actions: RemoteInputActions, modifier: Modifier = Modifier) {
  PressableSurface(
    onPress = { actions.mouseButton(HidProtocol.MOUSE_BUTTON_LEFT, true) },
    onRelease = { actions.mouseButton(HidProtocol.MOUSE_BUTTON_LEFT, false) },
    contentDescription = label,
    shape = ActionButtonShape,
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    modifier = modifier.height(56.dp),
  ) {
    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
  }
}

/** Streams gyroscope rotation into cursor movement while composed and the app is resumed. */
@Composable
private fun GyroPointerEffect(sensitivity: Float, onMove: (Float, Float) -> Unit) {
  val context = LocalContext.current
  val currentSensitivity by rememberUpdatedState(sensitivity)
  val currentOnMove by rememberUpdatedState(onMove)

  LifecycleResumeEffect(Unit) {
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val gyro = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
      ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val up = floatArrayOf(0f, 0f, 0f)
    var lastTimestamp = 0L

    val listener = object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
          Sensor.TYPE_GRAVITY -> event.values.copyInto(up, endIndex = 3)
          Sensor.TYPE_ACCELEROMETER -> for (i in 0..2) {
            // Low-pass filter to isolate gravity from hand movement.
            up[i] = up[i] * 0.9f + event.values[i] * 0.1f
          }
          Sensor.TYPE_GYROSCOPE -> {
            val ts = event.timestamp
            if (lastTimestamp != 0L) {
              val dt = ((ts - lastTimestamp) / 1_000_000_000f).coerceIn(0f, 0.1f)
              val yaw = GyroMouseMath.yawRate(
                event.values[0], event.values[1], event.values[2],
                up[0], up[1], up[2],
              )
              val (dx, dy) = GyroMouseMath.delta(yaw, event.values[0], dt, currentSensitivity)
              if (dx != 0f || dy != 0f) currentOnMove(dx, dy)
            }
            lastTimestamp = ts
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    if (sensorManager != null && gyro != null) {
      gravitySensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
      sensorManager.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_GAME)
    }
    onPauseOrDispose {
      sensorManager?.unregisterListener(listener)
    }
  }
}

// ---- Reusable press-and-hold buttons ----

@Composable
private fun ConsumerButton(
  key: ConsumerKey,
  icon: ImageVector,
  label: String,
  actions: RemoteInputActions,
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
  containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
  contentColor: Color = MaterialTheme.colorScheme.onSurface,
  repeatOnHold: Boolean = false,
) {
  PressableButton(
    onPress = { actions.consumerDown(key) },
    onRelease = { actions.consumerUp() },
    contentDescription = label,
    size = size,
    containerColor = containerColor,
    contentColor = contentColor,
    modifier = modifier,
    repeatOnHold = repeatOnHold,
  ) {
    Icon(icon, contentDescription = null)
  }
}

@Composable
internal fun PressableButton(
  onPress: () -> Unit,
  onRelease: () -> Unit,
  contentDescription: String,
  size: Dp,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  repeatOnHold: Boolean = false,
  content: @Composable RowScope.() -> Unit,
) {
  PressableSurface(
    onPress = onPress,
    onRelease = onRelease,
    contentDescription = contentDescription,
    shape = CircleShape,
    containerColor = containerColor,
    contentColor = contentColor,
    modifier = modifier.size(size),
    repeatOnHold = repeatOnHold,
    content = content,
  )
}

/**
 * A surface that reports press and release separately, with optional auto-repeat on hold,
 * safe touch consumption (preventing scroll interference), and minimum assertion duration.
 */
@Composable
internal fun PressableSurface(
  onPress: () -> Unit,
  onRelease: () -> Unit,
  contentDescription: String,
  shape: Shape,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  repeatOnHold: Boolean = false,
  content: @Composable RowScope.() -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  val currentOnPress by rememberUpdatedState(onPress)
  val currentOnRelease by rememberUpdatedState(onRelease)
  var pressed by remember { mutableStateOf(false) }
  val isHeldRef = remember { booleanArrayOf(false) }
  val pressedOverlay = contentColor.copy(alpha = 0.16f)
  val interactionSource = remember { MutableInteractionSource() }

  DisposableEffect(Unit) {
    onDispose {
      if (isHeldRef[0]) {
        isHeldRef[0] = false
        currentOnRelease()
      }
    }
  }

  Surface(
    shape = shape,
    color = containerColor,
    contentColor = contentColor,
    modifier = modifier
      .clip(shape)
      .semantics {
        role = Role.Button
        this.contentDescription = contentDescription
        onClick {
          currentOnPress()
          currentOnRelease()
          true
        }
      }
      .pointerInput(interactionSource, repeatOnHold) {
        var delayedReleaseJob: Job? = null
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          down.consume()
          delayedReleaseJob?.cancel()
          delayedReleaseJob = null
          pressed = true
          haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
          if (isHeldRef[0]) {
            // A previous tap's deferred release was cancelled; release it now so this tap is distinct.
            isHeldRef[0] = false
            currentOnRelease()
          }
          isHeldRef[0] = true
          currentOnPress()
          val pressStartTime = System.currentTimeMillis()

          var isRepeating = false
          var repeatJob: Job? = null
          var completedNormally = false
          var cancelled = false
          try {
            repeatJob = if (repeatOnHold) {
              coroutineScope.launch {
                delay(350L)
                isRepeating = true
                while (isActive) {
                  isHeldRef[0] = false
                  currentOnRelease()
                  delay(30L)
                  if (!isActive) break
                  isHeldRef[0] = true
                  currentOnPress()
                  haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                  delay(100L)
                }
              }
            } else null

            val marginPx = 48.dp.toPx()
            val minX = -marginPx
            val maxX = size.width + marginPx
            val minY = -marginPx
            val maxY = size.height + marginPx

            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              if (!change.pressed) {
                change.consume()
                break
              }
              if (change.position.x !in minX..maxX || change.position.y !in minY..maxY) {
                cancelled = true
                break
              }
              change.consume()
            }
            completedNormally = !cancelled
          } finally {
            repeatJob?.cancel()
            val elapsed = System.currentTimeMillis() - pressStartTime
            if (completedNormally && !isRepeating && elapsed < 45L && coroutineScope.isActive) {
              // No try/finally: the next gesture releases synchronously after cancelling this job,
              // and DisposableEffect releases on dispose; a late finally would release the next press.
              delayedReleaseJob = coroutineScope.launch {
                delay(45L - elapsed)
                pressed = false
                if (isHeldRef[0]) {
                  isHeldRef[0] = false
                  currentOnRelease()
                }
              }
            } else {
              pressed = false
              if (isHeldRef[0]) {
                isHeldRef[0] = false
                currentOnRelease()
              }
            }
          }
        }
      },
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .background(if (pressed) pressedOverlay else Color.Transparent),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

private const val TOUCHPAD_SPEED = 1.6f
private const val SCROLL_PX_PER_STEP = 40f

// =================================================================================================
// Previews
// =================================================================================================

internal val previewDevices = listOf(
  BtDeviceInfo("AA:BB:CC:DD:EE:01", "Living Room TV", isBonded = true, kind = BtDeviceKind.TV),
  BtDeviceInfo("AA:BB:CC:DD:EE:02", "Pixel Buds Pro", isBonded = true, kind = BtDeviceKind.AUDIO),
  BtDeviceInfo("AA:BB:CC:DD:EE:03", "SHIELD", isBonded = false, kind = BtDeviceKind.TV, rssi = -58),
  BtDeviceInfo("AA:BB:CC:DD:EE:04", "Work Laptop", isBonded = false, kind = BtDeviceKind.COMPUTER, rssi = -80),
)

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun BluetoothDeviceListPreview() {
  ToolboxTheme {
    BluetoothRemoteScreen()
  }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun BluetoothRemoteControlPreview() {
  ToolboxTheme {
    Surface {
      RemoteControlContent(deviceName = "Living Room TV", actions = NoOpRemoteActions, onDisconnect = {})
    }
  }
}
